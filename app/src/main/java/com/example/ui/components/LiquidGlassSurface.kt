package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassDesignTokens
import com.example.ui.theme.LightAuroraPalette
import com.example.ui.theme.LocalGlassDesignConfig
import com.example.ui.theme.auroraHazeStyle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect

@Composable
fun LiquidGlassSurface(
  modifier: Modifier = Modifier,
  hazeState: HazeState? = null,
  cornerRadius: Dp = GlassDesignTokens.RadiusCard,
  tintColor: Color = Color.White,
  surfaceAlpha: Float = 0.56f,
  blurRadius: Dp = GlassDesignTokens.BlurCard,
  elevation: Dp = GlassDesignTokens.ElevationCard,
  selected: Boolean = false,
  accentBorderColor: Color? = null,
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val config = LocalGlassDesignConfig.current
  val shape: Shape = RoundedCornerShape(cornerRadius)
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val scale by
    animateFloatAsState(
      targetValue = if (onClick != null && isPressed && !config.reduceMotion) 0.98f else 1f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "glass_press_scale",
    )

  val animatedElevation by
    animateDpAsState(
      targetValue =
        when {
          config.highContrast -> 2.dp
          selected -> elevation + 4.dp
          else -> elevation
        },
      label = "glass_elevation",
    )

  val borderBrush =
    LightAuroraPalette.reflectiveBorderBrush(
      highContrast = config.highContrast,
      selected = selected,
      accentColor = accentBorderColor,
    )

  val baseFillColor by
    animateColorAsState(
      targetValue =
        if (config.highContrast) {
          LightAuroraPalette.HighContrastSurface
        } else {
          tintColor.copy(
            alpha = if (selected) (surfaceAlpha + 0.10f).coerceAtMost(0.84f) else surfaceAlpha
          )
        },
      label = "glass_tint",
    )

  val blurModifier =
    if (hazeState != null && config.supportsBackdropBlur) {
      Modifier.hazeEffect(
        state = hazeState,
        style =
          auroraHazeStyle(
            fillColor = baseFillColor,
            surfaceAlpha = surfaceAlpha,
            blurRadius = blurRadius,
          ),
      )
    } else {
      Modifier.background(
        brush =
          Brush.linearGradient(
            colors =
              if (config.highContrast) {
                listOf(
                  LightAuroraPalette.HighContrastSurface,
                  LightAuroraPalette.HighContrastSurface,
                )
              } else {
                listOf(
                  baseFillColor.copy(alpha = (surfaceAlpha + 0.22f).coerceAtMost(0.86f)),
                  LightAuroraPalette.AuroraIceBlue.copy(
                    alpha = (surfaceAlpha * 0.55f).coerceAtLeast(0.28f)
                  ),
                  baseFillColor.copy(alpha = (surfaceAlpha + 0.12f).coerceAtMost(0.80f)),
                )
              }
          )
      )
    }

  val clickModifier =
    if (onClick != null) {
      Modifier.clickable(
        interactionSource = interactionSource,
        indication = ripple(bounded = true),
        onClick = onClick,
      )
    } else {
      Modifier
    }

  Box(
    modifier =
      modifier
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .shadow(
          elevation = animatedElevation,
          shape = shape,
          ambientColor = LightAuroraPalette.GlassShadowTint,
          spotColor = LightAuroraPalette.GlassShadowTint,
        )
        .clip(shape)
        .then(blurModifier)
        .then(
          if (!config.highContrast) {
            Modifier.drawBehind {
              drawRect(brush = LightAuroraPalette.SpecularSheenBrush)
            }
          } else {
            Modifier
          }
        )
        .border(
          border =
            BorderStroke(
              if (config.highContrast) GlassDesignTokens.BorderHighContrast
              else GlassDesignTokens.BorderStandard,
              borderBrush,
            ),
          shape = shape,
        )
        .then(clickModifier),
    content = content,
  )
}
