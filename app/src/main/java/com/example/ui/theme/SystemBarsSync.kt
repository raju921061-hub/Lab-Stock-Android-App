package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Keeps edge-to-edge system status and navigation bar icon contrast synchronized with the active
 * Light/Dark theme and disables Android's forced 3-button navigation contrast scrim on API 29+.
 */
@Composable
fun SystemBarsSync(isDarkTheme: Boolean) {
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window ?: return@SideEffect
      val controller = WindowCompat.getInsetsController(window, view)
      controller.isAppearanceLightStatusBars = !isDarkTheme
      controller.isAppearanceLightNavigationBars = !isDarkTheme
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        window.isNavigationBarContrastEnforced = false
      }
    }
  }
}
