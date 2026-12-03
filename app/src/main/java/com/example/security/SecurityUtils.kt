package com.example.security

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.view.WindowManager
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.BuildConfig
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class SecurityWarningType {
  DEBUGGER_ATTACHED,
  DEBUGGABLE_RELEASE_MANIFEST,
  SIGNATURE_TAMPERED,
}

data class SecurityIntegrityReport(
  val isDebuggerAttached: Boolean = false,
  val isManifestDebuggableInRelease: Boolean = false,
  val isSignatureTampered: Boolean = false,
  val signingSha256: String? = null,
) {
  val hasWarnings: Boolean
    get() = isDebuggerAttached || isManifestDebuggableInRelease || isSignatureTampered

  val warnings: List<SecurityWarningType>
    get() =
      buildList {
        if (isDebuggerAttached) add(SecurityWarningType.DEBUGGER_ATTACHED)
        if (isManifestDebuggableInRelease) add(SecurityWarningType.DEBUGGABLE_RELEASE_MANIFEST)
        if (isSignatureTampered) add(SecurityWarningType.SIGNATURE_TAMPERED)
      }
}

object SecurityUtils {
  private const val ANDROID_KEYSTORE = "AndroidKeyStore"
  private const val DB_KEY_ALIAS = "labstock_db_aes256_key"
  private const val ENCRYPTED_KEY_PREFS = "labstock_secure_keys"
  private const val ENCRYPTED_SETTINGS_PREFS = "labstock_secure_prefs"
  private const val KEY_WRAPPED_PASSPHRASE = "wrapped_db_passphrase"
  private const val KEY_WRAPPED_IV = "wrapped_db_iv"
  private const val KEY_TRUSTED_SIGNER_SHA256 = "trusted_signer_sha256"
  private const val GCM_TAG_BITS = 128

  @Volatile private var sqlCipherLoaded = false

  fun isRobolectricEnvironment(): Boolean =
    "robolectric".equals(Build.FINGERPRINT, ignoreCase = true)

  fun isSqlCipherNativeAvailable(): Boolean {
    if (isRobolectricEnvironment()) return false
    if (!sqlCipherLoaded) {
      synchronized(this) {
        if (!sqlCipherLoaded) {
          System.loadLibrary("sqlcipher")
          sqlCipherLoaded = true
        }
      }
    }
    return true
  }

  fun openEncryptedSettingsPrefs(context: Context): SharedPreferences? {
    val appCtx = context.applicationContext
    return runCatching {
        val masterKey =
          MasterKey.Builder(appCtx)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
          appCtx,
          ENCRYPTED_SETTINGS_PREFS,
          masterKey,
          EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
          EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
      }
      .getOrNull()
  }

  private fun openEncryptedKeyPrefs(context: Context): SharedPreferences {
    val appCtx = context.applicationContext
    return try {
      val masterKey =
        MasterKey.Builder(appCtx)
          .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
          .build()
      EncryptedSharedPreferences.create(
        appCtx,
        ENCRYPTED_KEY_PREFS,
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
      )
    } catch (e: Exception) {
      if (isRobolectricEnvironment()) {
        appCtx.getSharedPreferences(ENCRYPTED_KEY_PREFS, Context.MODE_PRIVATE)
      } else {
        throw SecurityException("Hardware-backed encrypted preferences initialization failed", e)
      }
    }
  }

  private fun getOrCreateKeystoreSecretKey(): SecretKey {
    val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    val existing = keyStore.getKey(DB_KEY_ALIAS, null) as? SecretKey
    if (existing != null) return existing

    val keyGenerator =
      KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
    val spec =
      KeyGenParameterSpec.Builder(
          DB_KEY_ALIAS,
          KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .setRandomizedEncryptionRequired(true)
        .build()
    keyGenerator.init(spec)
    return keyGenerator.generateKey()
  }

  /**
   * Returns a 256-bit random passphrase wrapped by an Android Keystore AES-256-GCM key
   * and stored inside EncryptedSharedPreferences. Never uses hardcoded secrets.
   */
  fun getOrCreateDatabasePassphrase(context: Context): ByteArray {
    val prefs = openEncryptedKeyPrefs(context)
    val existingCipherB64 = prefs.getString(KEY_WRAPPED_PASSPHRASE, null)
    val existingIvB64 = prefs.getString(KEY_WRAPPED_IV, null)

    if (!existingCipherB64.isNullOrBlank() && !existingIvB64.isNullOrBlank()) {
      return runCatching {
          val key = getOrCreateKeystoreSecretKey()
          val cipher = Cipher.getInstance("AES/GCM/NoPadding")
          val iv = Base64.decode(existingIvB64, Base64.NO_WRAP)
          val ciphertext = Base64.decode(existingCipherB64, Base64.NO_WRAP)
          cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
          cipher.doFinal(ciphertext)
        }
        .getOrElse {
          if (isRobolectricEnvironment()) {
            Base64.decode(existingCipherB64, Base64.NO_WRAP)
          } else {
            throw SecurityException("Unable to unwrap database key from Android Keystore", it)
          }
        }
    }

    val rawSecret = ByteArray(32)
    SecureRandom().nextBytes(rawSecret)
    val hexPassphrase = rawSecret.joinToString("") { "%02x".format(it) }.toByteArray(Charsets.UTF_8)
    rawSecret.fill(0)

    try {
      val key = getOrCreateKeystoreSecretKey()
      val cipher = Cipher.getInstance("AES/GCM/NoPadding")
      cipher.init(Cipher.ENCRYPT_MODE, key)
      val iv = cipher.iv
      val wrapped = cipher.doFinal(hexPassphrase)
      prefs
        .edit()
        .putString(KEY_WRAPPED_PASSPHRASE, Base64.encodeToString(wrapped, Base64.NO_WRAP))
        .putString(KEY_WRAPPED_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
        .apply()
    } catch (e: Exception) {
      if (isRobolectricEnvironment()) {
        prefs
          .edit()
          .putString(KEY_WRAPPED_PASSPHRASE, Base64.encodeToString(hexPassphrase, Base64.NO_WRAP))
          .putString(KEY_WRAPPED_IV, "robolectric")
          .apply()
      } else {
        hexPassphrase.fill(0)
        throw SecurityException("Unable to protect database key with Android Keystore", e)
      }
    }
    return hexPassphrase
  }

  /**
   * Migrates a pre-existing plaintext SQLite file to a SQLCipher-encrypted database in place.
   */
  fun migratePlaintextDatabaseIfNeeded(
    dbFile: File,
    passphraseBytes: ByteArray,
  ) {
    if (!dbFile.exists() || dbFile.length() < 16L) return
    val header = ByteArray(16)
    val read = runCatching { dbFile.inputStream().use { it.read(header) } }.getOrDefault(0)
    val isPlaintextSqlite =
      read == 16 && String(header, 0, 15, Charsets.US_ASCII) == "SQLite format 3"
    if (!isPlaintextSqlite) return

    val encryptedTemp = File(dbFile.parentFile, "${dbFile.name}.sqlcipher_migrating")
    if (encryptedTemp.exists()) encryptedTemp.delete()

    val passString = String(passphraseBytes, Charsets.UTF_8)
    try {
      val plainDb =
        net.zetetic.database.sqlcipher.SQLiteDatabase.openDatabase(
          dbFile.absolutePath,
          "",
          null,
          net.zetetic.database.sqlcipher.SQLiteDatabase.OPEN_READWRITE,
          null,
        )
      plainDb.use { db ->
        db.rawExecSQL("PRAGMA wal_checkpoint(TRUNCATE);")
        val escapedPath = encryptedTemp.absolutePath.replace("'", "''")
        val escapedKey = passString.replace("'", "''")
        db.rawExecSQL("ATTACH DATABASE '$escapedPath' AS encrypted KEY '$escapedKey';")
        db.rawExecSQL("SELECT sqlcipher_export('encrypted');")
        db.rawExecSQL("DETACH DATABASE encrypted;")
      }
      if (encryptedTemp.exists() && encryptedTemp.length() > 0L) {
        File("${dbFile.absolutePath}-wal").delete()
        File("${dbFile.absolutePath}-shm").delete()
        File("${dbFile.absolutePath}-journal").delete()
        if (!dbFile.delete()) {
          throw SecurityException("Failed to replace legacy plaintext database")
        }
        if (!encryptedTemp.renameTo(dbFile)) {
          throw SecurityException("Failed to finalize encrypted database migration")
        }
      }
    } finally {
      if (encryptedTemp.exists()) encryptedTemp.delete()
    }
  }

  fun sanitizeInternalMediaPath(context: Context?, rawPath: String?): String? {
    val path = rawPath?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (path.contains('\u0000') || path.contains("..")) return null
    if (context == null) {
      return if (path.contains("ref_photos/") || path.contains("return_photos/")) path else null
    }
    return runCatching {
        val canonicalFilesDir = context.filesDir.canonicalFile
        val candidate = File(path).canonicalFile
        val inAllowedSubdir =
          candidate.path.startsWith(File(canonicalFilesDir, "ref_photos").canonicalPath) ||
            candidate.path.startsWith(File(canonicalFilesDir, "return_photos").canonicalPath)
        if (inAllowedSubdir) candidate.path else null
      }
      .getOrNull()
  }

  fun assessRuntimeIntegrity(context: Context): SecurityIntegrityReport {
    val debuggerConnected =
      try {
        Debug.isDebuggerConnected() || Debug.waitingForDebugger()
      } catch (_: Throwable) {
        false
      }
    val flagDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val manifestTamperedInRelease = !BuildConfig.DEBUG && flagDebuggable

    val signerSha256 = computePrimarySignerSha256(context)
    val signatureTampered =
      if (isRobolectricEnvironment()) {
        false
      } else if (signerSha256 == null) {
        true
      } else {
        val securePrefs = openEncryptedSettingsPrefs(context)
        val pinned = securePrefs?.getString(KEY_TRUSTED_SIGNER_SHA256, null)
        if (pinned == null) {
          securePrefs?.edit()?.putString(KEY_TRUSTED_SIGNER_SHA256, signerSha256)?.apply()
          false
        } else {
          !pinned.equals(signerSha256, ignoreCase = true)
        }
      }

    return SecurityIntegrityReport(
      isDebuggerAttached = debuggerConnected,
      isManifestDebuggableInRelease = manifestTamperedInRelease,
      isSignatureTampered = signatureTampered,
      signingSha256 = signerSha256,
    )
  }

  @Suppress("DEPRECATION")
  fun computePrimarySignerSha256(context: Context): String? {
    return runCatching {
        val pm = context.packageManager
        val pkgName = context.packageName
        val certBytes: ByteArray? =
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo ?: return null
            val signers =
              if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners
              else signingInfo.signingCertificateHistory
            signers?.firstOrNull()?.toByteArray()
          } else {
            val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNATURES)
            info.signatures?.firstOrNull()?.toByteArray()
          }
        certBytes?.let { bytes ->
          MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        }
      }
      .getOrNull()
  }
}

object BiometricAuthHelper {
  private const val ALLOWED_AUTHENTICATORS =
    BiometricManager.Authenticators.BIOMETRIC_STRONG or
      BiometricManager.Authenticators.DEVICE_CREDENTIAL

  fun canAuthenticate(context: Context): Boolean {
    val status = BiometricManager.from(context).canAuthenticate(ALLOWED_AUTHENTICATORS)
    return status == BiometricManager.BIOMETRIC_SUCCESS
  }

  fun authenticateTeacher(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    unavailableMessage: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
  ) {
    val status = BiometricManager.from(activity).canAuthenticate(ALLOWED_AUTHENTICATORS)
    if (status != BiometricManager.BIOMETRIC_SUCCESS) {
      onError(unavailableMessage)
      return
    }

    val executor = ContextCompat.getMainExecutor(activity)
    val prompt =
      BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
          override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            onSuccess()
          }

          override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            if (
              errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                errorCode != BiometricPrompt.ERROR_CANCELED
            ) {
              onError(errString.toString())
            }
          }
        },
      )

    val info =
      BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
        .build()

    prompt.authenticate(info)
  }
}

@Composable
fun SecureWindowEffect(enabled: Boolean = true) {
  val context = LocalContext.current
  DisposableEffect(context, enabled) {
    val window = (context as? Activity)?.window
    if (window != null) {
      if (enabled) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
      } else {
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
      }
    }
    onDispose {
      if (enabled && window != null) {
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
      }
    }
  }
}
