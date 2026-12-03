# LabStock Release R8 / ProGuard Hardening Rules
# Obfuscate application classes while preserving Room, Serialization, Coroutines, SQLCipher, Biometric, ML Kit & ZXing.

-repackageclasses 'o'
-renamesourcefileattribute SourceFile
-keepattributes SourceFile,LineNumberTable

# Strip all verbose, debug, and info logs in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Room Database, Entities & DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *
-keepclassmembers class * {
    @androidx.room.* <methods>;
}
-keep class com.example.data.database.LabStockDatabase_Impl { *; }
-keep class com.example.data.dao.*_Impl { *; }
-keep class com.example.data.dao.JoinedHoldingRow { *; }
-keep class com.example.data.dao.JoinedLogRow { *; }

# Kotlinx Serialization (navigation routes + backup DTOs)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.example.presentation.navigation.**$$serializer { *; }
-keep,includedescriptorclasses class com.example.domain.models.Backup*$$serializer { *; }
-keepclassmembers class com.example.presentation.navigation.** {
    *** Companion;
}
-keepclassmembers class com.example.domain.models.Backup* {
    *** Companion;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}

# Kotlin Coroutines
-dontwarn kotlinx.coroutines.**
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# SQLCipher & AndroidX Security Crypto
-keep class net.zetetic.database.** { *; }
-dontwarn net.zetetic.**
-keep class androidx.security.crypto.** { *; }

# BiometricPrompt
-keep class androidx.biometric.** { *; }

# CameraX, ML Kit & ZXing
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**
