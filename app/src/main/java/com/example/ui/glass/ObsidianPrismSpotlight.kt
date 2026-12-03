package com.example.ui.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import com.example.ui.theme.LocalGlassDesignConfig

/**
 * Pure geometry and intensity calculations for the dark-mode top ambient spotlight cone.
 */
object ObsidianPrismSpotlightSpec {
  fun effectiveIntensity(
    isDark: Boolean,
    highContrast: Boolean,
    spotlightIntensity: Float,
  ): Float =
    if (!isDark || highContrast) 0f
    else spotlightIntensity.coerceIn(0.5f, 1.5f)

  fun topCenterOrigin(width: Float, height: Float): Offset =
    Offset(x = width * 0.5f, y = -height * 0.04f)
}

/**
 * Top-level overlay modifier on the main Scaffold rendering a soft, warm-neutral ambient spotlight
 * cone using [RadialGradientShader] from top-center specifically when Dark Mode is active.
 */
fun Modifier.obsidianPrismSpotlightOverlay(
  isDark: Boolean? = null,
  spotlightIntensity: Float? = null,
  highContrast: Boolean? = null,
  reduceMotion: Boolean? = null,
): Modifier = composed {
  val config = LocalGlassDesignConfig.current
  val resolvedDark = isDark ?: config.isDark
  val resolvedHighContrast = highContrast ?: config.highContrast
  val resolvedIntensity = spotlightIntensity ?: config.spotlightIntensity
  val resolvedReduceMotion = reduceMotion ?: config.reduceMotion

  val targetAlphaScale =
    ObsidianPrismSpotlightSpec.effectiveIntensity(
      isDark = resolvedDark,
      highContrast = resolvedHighContrast,
      spotlightIntensity = resolvedIntensity,
    )

  val animatedIntensity by
    animateFloatAsState(
      targetValue = targetAlphaScale,
      animationSpec = tween(durationMillis = if (resolvedReduceMotion) 0 else 420),
      label = "obsidian_spotlight_intensity",
    )

  if (animatedIntensity <= 0.001f) {
    this
  } else {
    this.drawWithCache {
      val w = size.width
      val h = size.height
      val origin = ObsidianPrismSpotlightSpec.topCenterOrigin(w, h)
      val coneRadius = maxOf(w * 1.02f, h * 0.56f).coerceAtLeast(1f)
      val beamRadius = maxOf(w * 0.78f, h * 0.46f).coerceAtLeast(1f)

      // Soft warm-neutral white spotlight cone (Color(0x26FFFFFF) -> Color.Transparent)
      val coreAlpha = (0.15f * animatedIntensity).coerceIn(0f, 0.24f)
      val midAlpha = (0.075f * animatedIntensity).coerceIn(0f, 0.13f)
      val edgeAlpha = (0.025f * animatedIntensity).coerceIn(0f, 0.05f)

      val ambientShader =
        RadialGradientShader(
          center = origin,
          radius = coneRadius,
          colors =
            listOf(
              Color(0xFFFFFFFF).copy(alpha = coreAlpha),
              Color(0xFFF3F4F6).copy(alpha = midAlpha),
              Color(0xFFE5E7EB).copy(alpha = edgeAlpha),
              Color.Transparent,
            ),
          colorStops = listOf(0.0f, 0.30f, 0.64f, 1.0f),
          tileMode = TileMode.Clamp,
        )
      val ambientBrush = ShaderBrush(ambientShader)

      val coneBeamShader =
        RadialGradientShader(
          center = origin,
          radius = beamRadius,
          colors =
            listOf(
              Color(0xFFFFFFFF).copy(alpha = (coreAlpha * 0.78f).coerceIn(0f, 0.18f)),
              Color(0xFFF5F5F4).copy(alpha = (midAlpha * 0.65f).coerceIn(0f, 0.09f)),
              Color.Transparent,
            ),
          colorStops = listOf(0.0f, 0.36f, 1.0f),
          tileMode = TileMode.Clamp,
        )
      val coneBeamBrush = ShaderBrush(coneBeamShader)

      val conePath =
        Path().apply {
          moveTo(w * 0.34f, 0f)
          lineTo(w * 0.66f, 0f)
          lineTo(w * 0.98f, h * 0.56f)
          lineTo(w * 0.02f, h * 0.56f)
          close()
        }

      onDrawWithContent {
        drawContent()
        drawRect(brush = ambientBrush, blendMode = BlendMode.Screen)
        drawPath(path = conePath, brush = coneBeamBrush, blendMode = BlendMode.Screen)
      }
    }
  }
}

@Composable
fun ObsidianPrismSpotlightOverlay(modifier: Modifier = Modifier) {
  Box(modifier = modifier.fillMaxSize().obsidianPrismSpotlightOverlay())
}
