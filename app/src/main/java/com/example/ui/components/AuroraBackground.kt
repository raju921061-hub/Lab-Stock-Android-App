package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LocalGlassDesignConfig
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.NeumorphicDarkPalette
import com.example.ui.theme.NeumorphicLightPalette

/**
 * Unified Soft-Matte hardware canvas backdrop:
 * - Light Mode: Warm alabaster matte stone (#EAE9E5 -> #E4E3DF) with ultra-fine matte grain.
 * - Dark Mode: Deep matte obsidian slate (#1C1E22 -> #181A1E) with warm-neutral overhead ambient glow.
 */
@Composable
fun AuroraBackground(
  modifier: Modifier = Modifier,
  @Suppress("UNUSED_PARAMETER") touchFocalOffset: Offset = Offset.Zero,
) {
  val glassConfig = LocalGlassDesignConfig.current
  val colors = LocalLabStockColors.current
  val animDuration = if (glassConfig.reduceMotion) 0 else 360

  val topColor by
    animateColorAsState(
      targetValue =
        when {
          glassConfig.highContrast -> colors.canvasBase
          glassConfig.isDark -> NeumorphicDarkPalette.CanvasBase
          else -> NeumorphicLightPalette.CanvasTop
        },
      animationSpec = tween(durationMillis = animDuration),
      label = "canvas_top",
    )

  val bottomColor by
    animateColorAsState(
      targetValue =
        when {
          glassConfig.highContrast -> colors.canvasBase
          glassConfig.isDark -> NeumorphicDarkPalette.CanvasDeep
          else -> NeumorphicLightPalette.CanvasBottom
        },
      animationSpec = tween(durationMillis = animDuration),
      label = "canvas_bottom",
    )

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(Brush.verticalGradient(colors = listOf(topColor, bottomColor)))
        .then(
          if (!glassConfig.highContrast) {
            Modifier.drawWithCache {
              val w = size.width
              val h = size.height
              val intensity = glassConfig.spotlightIntensity.coerceIn(0.5f, 1.5f)
              val spotCenter = Offset(x = w * 0.5f, y = -h * 0.06f)
              val spotRadius = maxOf(w * 1.10f, h * 0.55f).coerceAtLeast(1f)
              val darkSpotBrush =
                Brush.radialGradient(
                  colorStops =
                    arrayOf(
                      0.0f to Color(0x26FFFFFF).copy(alpha = (0.15f * intensity).coerceIn(0.06f, 0.22f)),
                      0.46f to Color(0x12FFFFFF).copy(alpha = (0.06f * intensity).coerceIn(0.02f, 0.10f)),
                      1.0f to Color.Transparent,
                    ),
                  center = spotCenter,
                  radius = spotRadius,
                )

              // Deterministic subtle matte paper/anodized grain points (lightweight, cached per size)
              val stepPx = 14f
              val grainLight =
                if (glassConfig.isDark) Color.White.copy(alpha = 0.018f)
                else Color.White.copy(alpha = 0.22f)
              val grainDark =
                if (glassConfig.isDark) Color.Black.copy(alpha = 0.08f)
                else Color(0xFF9C9A93).copy(alpha = 0.045f)

              val lightDots = mutableListOf<Offset>()
              val darkDots = mutableListOf<Offset>()
              var seed = 1337
              var y = 6f
              while (y < h && lightDots.size < 1600) {
                var x = 6f
                while (x < w && lightDots.size < 1600) {
                  seed = (seed * 1664525 + 1013904223)
                  val jx = ((seed ushr 16) and 0x7) - 3.5f
                  val jy = ((seed ushr 8) and 0x7) - 3.5f
                  val pt = Offset((x + jx).coerceIn(0f, w), (y + jy).coerceIn(0f, h))
                  if ((seed and 1) == 0) lightDots.add(pt) else darkDots.add(pt)
                  x += stepPx
                }
                y += stepPx
              }

              onDrawBehind {
                if (glassConfig.isDark) {
                  drawRect(brush = darkSpotBrush)
                }
                for (pt in lightDots) {
                  drawCircle(color = grainLight, radius = 0.75f, center = pt)
                }
                for (pt in darkDots) {
                  drawCircle(color = grainDark, radius = 0.75f, center = pt)
                }
              }
            }
          } else {
            Modifier
          }
        )
  )
}
