package com.example.ui.glass

import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.data.preferences.GlassQualityTier

/**
 * Hardware-adaptive rendering tiers for Liquid Glass optics:
 * - HIGH_AGSL: Android 13+ (API 33+) GPU RuntimeShader + TORIC meniscus refraction & RGB dispersion.
 * - BALANCED_BLUR: Android 12+ (API 32+, or API 31 non-scroll-critical surfaces) Haze blur + Canvas iridescent rim.
 * - COMPAT_FROST: Android 7-11 (API 24-30), Power Save mode, or High Contrast fallback.
 */
enum class ResolvedGlassTier {
  HIGH_AGSL,
  BALANCED_BLUR,
  COMPAT_FROST,
}

fun resolveGlassRenderTier(
  requestedTier: GlassQualityTier,
  highContrast: Boolean,
  isPowerSaveMode: Boolean,
  sdkInt: Int = Build.VERSION.SDK_INT,
): ResolvedGlassTier {
  if (highContrast || isPowerSaveMode) {
    return ResolvedGlassTier.COMPAT_FROST
  }
  return when (requestedTier) {
    GlassQualityTier.COMPAT_FROST -> ResolvedGlassTier.COMPAT_FROST
    GlassQualityTier.BALANCED_BLUR ->
      if (sdkInt >= Build.VERSION_CODES.S) ResolvedGlassTier.BALANCED_BLUR
      else ResolvedGlassTier.COMPAT_FROST
    GlassQualityTier.HIGH_AGSL ->
      when {
        sdkInt >= Build.VERSION_CODES.TIRAMISU -> ResolvedGlassTier.HIGH_AGSL
        sdkInt >= Build.VERSION_CODES.S -> ResolvedGlassTier.BALANCED_BLUR
        else -> ResolvedGlassTier.COMPAT_FROST
      }
    GlassQualityTier.AUTO ->
      when {
        sdkInt >= Build.VERSION_CODES.TIRAMISU -> ResolvedGlassTier.HIGH_AGSL
        sdkInt >= Build.VERSION_CODES.S -> ResolvedGlassTier.BALANCED_BLUR
        else -> ResolvedGlassTier.COMPAT_FROST
      }
  }
}

@Composable
fun rememberResolvedGlassTier(
  requestedTier: GlassQualityTier,
  highContrast: Boolean,
): ResolvedGlassTier {
  val context = LocalContext.current
  val isPowerSave =
    remember(context) {
      runCatching {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isPowerSaveMode == true
      }.getOrDefault(false)
    }
  return remember(requestedTier, highContrast, isPowerSave) {
    resolveGlassRenderTier(
      requestedTier = requestedTier,
      highContrast = highContrast,
      isPowerSaveMode = isPowerSave,
    )
  }
}

/**
 * Haze Issue #77 guard: Android 12 (API 31) can experience frozen RenderNode blur on rapidly
 * scrolling lists (fixed in Android 12L / API 32). Keep live backdrop blur enabled on API 32+,
 * and reserve API 31 blur for non-scrolling chrome or static backdrops.
 */
fun supportsLiveScrollingBlur(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
  sdkInt >= Build.VERSION_CODES.S_V2
