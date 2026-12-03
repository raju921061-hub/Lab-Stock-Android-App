package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassDesignTokens
import com.example.ui.theme.LocalGlassDesignConfig
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.NeumorphicDarkPalette
import com.example.ui.theme.NeumorphicLightPalette
import com.example.ui.theme.neumorphicExtruded
import dev.chrisbanes.haze.HazeState

@Composable
fun GlassPrimaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  icon: ImageVector? = null,
  containerColor: Color? = null,
) {
  val config = LocalGlassDesignConfig.current
  val colors = LocalLabStockColors.current
  val resolvedContainer =
    when {
      !enabled -> colors.neutralPillBg
      containerColor != null -> containerColor
      else -> colors.cerulean
    }
  val resolvedContent = if (enabled) Color.White else colors.inkMuted
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val pressedProgress by
    animateFloatAsState(
      targetValue = if (enabled && isPressed) 1f else 0f,
      animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
      label = "primary_btn_press",
    )
  val scale by
    animateFloatAsState(
      targetValue = if (enabled && isPressed && !config.reduceMotion) 0.975f else 1f,
      animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
      label = "primary_btn_scale",
    )

  val shape = RoundedCornerShape(GlassDesignTokens.RadiusButton)

  Box(
    modifier =
      modifier
        .heightIn(min = 50.dp)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .neumorphicExtruded(
          cornerRadius = GlassDesignTokens.RadiusButton,
          surfaceColor = resolvedContainer,
          pressedProgress = pressedProgress,
          shadowScale = if (enabled) 0.95f else 0.4f,
          accentBorderColor = if (enabled) resolvedContainer else null,
        )
        .clip(shape)
        .clickable(
          enabled = enabled,
          interactionSource = interactionSource,
          indication = ripple(bounded = true, color = Color.White),
          role = Role.Button,
          onClick = onClick,
        )
        .padding(horizontal = 18.dp, vertical = 14.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = resolvedContent,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = resolvedContent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun GlassSecondaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  contentColor: Color? = null,
) {
  val config = LocalGlassDesignConfig.current
  val colors = LocalLabStockColors.current
  val resolvedContent =
    contentColor ?: if (colors.isDark) colors.inkPrimary else NeumorphicLightPalette.IconSlate
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val pressedProgress by
    animateFloatAsState(
      targetValue = if (isPressed) 1f else 0f,
      animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
      label = "secondary_btn_press",
    )
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed && !config.reduceMotion) 0.975f else 1f,
      animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
      label = "secondary_btn_scale",
    )

  val shape = RoundedCornerShape(GlassDesignTokens.RadiusButton)

  Box(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .neumorphicExtruded(
          cornerRadius = GlassDesignTokens.RadiusButton,
          surfaceColor = colors.glassFill,
          pressedProgress = pressedProgress,
          shadowScale = 0.85f,
        )
        .clip(shape)
        .clickable(
          interactionSource = interactionSource,
          indication = ripple(bounded = true),
          role = Role.Button,
          onClick = onClick,
        )
        .padding(horizontal = 16.dp, vertical = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = resolvedContent,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = resolvedContent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun SectionHeaderRow(
  title: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onActionClick: (() -> Unit)? = null,
) {
  val colors = LocalLabStockColors.current
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = colors.inkPrimary,
    )
    if (actionLabel != null && onActionClick != null) {
      TextButton(onClick = onActionClick) {
        Text(
          text = actionLabel,
          style = MaterialTheme.typography.labelLarge,
          color = colors.cerulean,
        )
      }
    }
  }
}

@Composable
fun EmptyStateGlassCard(
  @DrawableRes imageRes: Int,
  title: String,
  subtitle: String,
  hazeState: HazeState,
  modifier: Modifier = Modifier,
  primaryActionLabel: String? = null,
  onPrimaryAction: (() -> Unit)? = null,
  secondaryActionLabel: String? = null,
  onSecondaryAction: (() -> Unit)? = null,
) {
  val colors = LocalLabStockColors.current
  LiquidGlassSurface(
    hazeState = hazeState,
    cornerRadius = 24.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(166.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(
              width = 1.dp,
              brush =
                Brush.linearGradient(
                  colors =
                    if (colors.isDark) {
                      listOf(
                        NeumorphicDarkPalette.BevelTopLeft,
                        NeumorphicDarkPalette.BevelBottomRight,
                      )
                    } else {
                      listOf(
                        NeumorphicLightPalette.BevelTopLeft,
                        NeumorphicLightPalette.BevelBottomRight,
                      )
                    }
                ),
              shape = RoundedCornerShape(18.dp),
            )
      ) {
        Image(
          painter = painterResource(id = imageRes),
          contentDescription = title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxWidth().height(166.dp),
        )
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(166.dp)
              .background(
                Brush.verticalGradient(
                  colors =
                    listOf(
                      Color.Transparent,
                      if (colors.isDark) Color(0x441C1E22) else Color(0x18EAE9E5),
                    )
                )
              )
        )
      }
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = colors.inkPrimary,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.inkSecondary,
        textAlign = TextAlign.Center,
      )
      if (primaryActionLabel != null && onPrimaryAction != null) {
        Spacer(modifier = Modifier.height(16.dp))
        GlassPrimaryButton(
          text = primaryActionLabel,
          onClick = onPrimaryAction,
          modifier = Modifier.fillMaxWidth(),
        )
      }
      if (secondaryActionLabel != null && onSecondaryAction != null) {
        Spacer(modifier = Modifier.height(8.dp))
        GlassSecondaryButton(
          text = secondaryActionLabel,
          onClick = onSecondaryAction,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}

@Composable
fun SuccessFeedbackBanner(
  visible: Boolean,
  message: String,
  modifier: Modifier = Modifier,
) {
  val colors = LocalLabStockColors.current
  AnimatedVisibility(
    visible = visible,
    enter = fadeIn() + scaleIn(initialScale = 0.92f),
    exit = fadeOut() + scaleOut(targetScale = 0.94f),
    modifier = modifier,
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .background(colors.mintSoft)
          .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.size(34.dp).clip(CircleShape).background(colors.mint),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.CheckCircle,
          contentDescription = "Success",
          tint = Color.White,
          modifier = Modifier.size(20.dp),
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = colors.inkPrimary,
      )
    }
  }
}
