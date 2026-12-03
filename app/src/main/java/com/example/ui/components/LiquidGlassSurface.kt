package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import com.example.ui.theme.GlassDesignTokens
import com.example.ui.theme.LocalGlassDesignConfig
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.neumorphicExtruded
import dev.chrisbanes.haze.HazeState

/**
 * Tactile Soft-Matte Extruded 3D Neumorphic card & pill container.
 * Uses dual-shadow depth (#FFFFFF@85% top-left, #C4C2BC@75% bottom-right in Light Mode;
 * #2F333A / #121316 in Dark Mode) with 1dp bevel edge and micro press-inset animation.
 */
@Composable
fun LiquidGlassSurface(
  modifier: Modifier = Modifier,
  @Suppress("UNUSED_PARAMETER") hazeState: HazeState? = null,
  cornerRadius: Dp = GlassDesignTokens.RadiusCard,
  tintColor: Color? = null,
  @Suppress("UNUSED_PARAMETER") surfaceAlpha: Float? = null,
  @Suppress("UNUSED_PARAMETER") blurRadius: Dp = GlassDesignTokens.BlurCard,
  elevation: Dp = GlassDesignTokens.ElevationCard,
  selected: Boolean = false,
  accentBorderColor: Color? = null,
  @Suppress("UNUSED_PARAMETER") rainbowEdge: Boolean = false,
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val config = LocalGlassDesignConfig.current
  val colors = LocalLabStockColors.current
  val shape = RoundedCornerShape(cornerRadius)
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val pressedProgress by
    animateFloatAsState(
      targetValue = if (onClick != null && isPressed) 1f else 0f,
      animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
      label = "neumorphic_press_progress",
    )

  val scale by
    animateFloatAsState(
      targetValue = if (onClick != null && isPressed && !config.reduceMotion) 0.985f else 1f,
      animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
      label = "neumorphic_press_scale",
    )

  val shadowScale = (elevation.value / GlassDesignTokens.ElevationCard.value).coerceIn(0.65f, 1.25f)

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
        .neumorphicExtruded(
          cornerRadius = cornerRadius,
          surfaceColor = tintColor ?: colors.glassFill,
          pressedProgress = pressedProgress,
          shadowScale = shadowScale,
          selected = selected,
          accentBorderColor = accentBorderColor,
        )
        .clip(shape)
        .then(clickModifier),
    content = content,
  )
}
