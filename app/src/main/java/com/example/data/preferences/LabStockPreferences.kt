package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.security.SecurityUtils
import com.example.ui.theme.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "labstock_settings")

enum class ThemeMode(val code: String) {
  LIGHT("light"),
  DARK("dark"),
  SYSTEM("system"),
}

enum class GlassQualityTier(val code: String) {
  AUTO("auto"),
  HIGH_AGSL("high_agsl"),
  BALANCED_BLUR("balanced"),
  COMPAT_FROST("compat"),
}

data class AppSettings(
  val appName: String = "LABSTOCK",
  val language: AppLanguage = AppLanguage.HINDI,
  val defaultLowStockThreshold: Int = 2,
  val highContrastMode: Boolean = false,
  val reduceMotion: Boolean = false,
  val recentSearches: List<String> = emptyList(),
  val themeMode: ThemeMode = ThemeMode.LIGHT,
  val spotlightIntensity: Float = 1.0f,
  val glassQualityTier: GlassQualityTier = GlassQualityTier.AUTO,
  val teacherLockEnabled: Boolean = false,
)

class LabStockPreferences(private val context: Context) {
  private val securePrefs by lazy { SecurityUtils.openEncryptedSettingsPrefs(context) }

  private object Keys {
    val APP_NAME = stringPreferencesKey("app_name")
    val LANGUAGE = stringPreferencesKey("app_language")
    val DEFAULT_LOW_STOCK_THRESHOLD = intPreferencesKey("default_low_stock_threshold")
    val HIGH_CONTRAST_MODE = booleanPreferencesKey("high_contrast_mode")
    val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
    val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val SPOTLIGHT_INTENSITY = floatPreferencesKey("spotlight_intensity")
    val GLASS_QUALITY_TIER = stringPreferencesKey("glass_quality_tier")
    val TEACHER_LOCK_ENABLED = booleanPreferencesKey("teacher_lock_enabled")
  }

  val settingsFlow: Flow<AppSettings> =
    context.dataStore.data.map { prefs ->
      val rawSearches = prefs[Keys.RECENT_SEARCHES].orEmpty()
      val searches =
        if (rawSearches.isBlank()) emptyList()
        else rawSearches.split("\u001F").filter { it.isNotBlank() }

      val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.HINDI.code
      val language =
        AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.HINDI

      val themeCode = prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.code
      val themeMode = ThemeMode.entries.firstOrNull { it.code == themeCode } ?: ThemeMode.LIGHT

      val tierCode = prefs[Keys.GLASS_QUALITY_TIER] ?: GlassQualityTier.AUTO.code
      val glassTier =
        GlassQualityTier.entries.firstOrNull { it.code == tierCode } ?: GlassQualityTier.AUTO

      val dsLock = prefs[Keys.TEACHER_LOCK_ENABLED] ?: false
      val encryptedLock =
        securePrefs?.let { sp ->
          if (sp.contains("teacher_lock_enabled")) sp.getBoolean("teacher_lock_enabled", dsLock)
          else dsLock
        } ?: dsLock

      AppSettings(
        appName = prefs[Keys.APP_NAME]?.takeIf { it.isNotBlank() } ?: "LABSTOCK",
        language = language,
        defaultLowStockThreshold = (prefs[Keys.DEFAULT_LOW_STOCK_THRESHOLD] ?: 2).coerceIn(0, 100),
        highContrastMode = prefs[Keys.HIGH_CONTRAST_MODE] ?: false,
        reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
        recentSearches = searches,
        themeMode = themeMode,
        spotlightIntensity = (prefs[Keys.SPOTLIGHT_INTENSITY] ?: 1.0f).coerceIn(0.5f, 1.5f),
        glassQualityTier = glassTier,
        teacherLockEnabled = encryptedLock,
      )
    }

  suspend fun updateAppName(name: String) {
    val cleaned = name.trim().ifBlank { "LABSTOCK" }
    context.dataStore.edit { it[Keys.APP_NAME] = cleaned }
  }

  suspend fun updateLanguage(language: AppLanguage) {
    context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
  }

  suspend fun updateDefaultLowStockThreshold(threshold: Int) {
    context.dataStore.edit { it[Keys.DEFAULT_LOW_STOCK_THRESHOLD] = threshold.coerceIn(0, 100) }
  }

  suspend fun updateHighContrastMode(enabled: Boolean) {
    context.dataStore.edit { it[Keys.HIGH_CONTRAST_MODE] = enabled }
  }

  suspend fun updateReduceMotion(enabled: Boolean) {
    context.dataStore.edit { it[Keys.REDUCE_MOTION] = enabled }
  }

  suspend fun updateThemeMode(themeMode: ThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = themeMode.code }
  }

  suspend fun updateSpotlightIntensity(intensity: Float) {
    context.dataStore.edit { it[Keys.SPOTLIGHT_INTENSITY] = intensity.coerceIn(0.5f, 1.5f) }
  }

  suspend fun updateGlassQualityTier(tier: GlassQualityTier) {
    context.dataStore.edit { it[Keys.GLASS_QUALITY_TIER] = tier.code }
  }

  suspend fun updateTeacherLockEnabled(enabled: Boolean) {
    securePrefs?.edit()?.putBoolean("teacher_lock_enabled", enabled)?.apply()
    context.dataStore.edit { it[Keys.TEACHER_LOCK_ENABLED] = enabled }
  }

  suspend fun addSearchHistory(query: String) {
    val trimmed = query.trim()
    if (trimmed.length < 2) return
    context.dataStore.edit { prefs ->
      val current =
        prefs[Keys.RECENT_SEARCHES]
          ?.split("\u001F")
          ?.filter { it.isNotBlank() && !it.equals(trimmed, ignoreCase = true) }
          ?: emptyList()
      val updated = (listOf(trimmed) + current).take(6)
      prefs[Keys.RECENT_SEARCHES] = updated.joinToString("\u001F")
    }
  }

  suspend fun clearSearchHistory() {
    context.dataStore.edit { it.remove(Keys.RECENT_SEARCHES) }
  }
}
