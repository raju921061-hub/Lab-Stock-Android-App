package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "labstock_settings")

data class AppSettings(
  val appName: String = "LABSTOCK",
  val language: AppLanguage = AppLanguage.HINDI,
  val defaultLowStockThreshold: Int = 2,
  val highContrastMode: Boolean = false,
  val reduceMotion: Boolean = false,
  val recentSearches: List<String> = emptyList(),
)

class LabStockPreferences(private val context: Context) {
  private object Keys {
    val APP_NAME = stringPreferencesKey("app_name")
    val LANGUAGE = stringPreferencesKey("app_language")
    val DEFAULT_LOW_STOCK_THRESHOLD = intPreferencesKey("default_low_stock_threshold")
    val HIGH_CONTRAST_MODE = booleanPreferencesKey("high_contrast_mode")
    val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
    val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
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

      AppSettings(
        appName = prefs[Keys.APP_NAME]?.takeIf { it.isNotBlank() } ?: "LABSTOCK",
        language = language,
        defaultLowStockThreshold = (prefs[Keys.DEFAULT_LOW_STOCK_THRESHOLD] ?: 2).coerceIn(0, 100),
        highContrastMode = prefs[Keys.HIGH_CONTRAST_MODE] ?: false,
        reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
        recentSearches = searches,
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
