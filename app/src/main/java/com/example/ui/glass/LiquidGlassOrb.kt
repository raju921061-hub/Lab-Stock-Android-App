package com.example.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassDesignConfig
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.NeumorphicDarkPalette
import com.example.ui.theme.NeumorphicLightPalette
import com.example.ui.theme.neumorphicDebossed
import com.example.ui.theme.neumorphicExtruded

/**
 * Muted mineral hardware icon badge tones replacing bright glossy neon orbs.
 */
@Immutable
data class OrbJewelTone(
  val topColor: Color,
  val midColor: Color,
  val rimColor: Color,
  val onOrbColor: Color,
  val glowColor: Color,
  val isRainbow: Boolean = false,
)

object OrbJewelPalette {
  val RoyalBlue =
    OrbJewelTone(
      topColor = NeumorphicLightPalette.CobaltSoft,
      midColor = NeumorphicLightPalette.PrimaryCobalt,
      rimColor = NeumorphicLightPalette.BevelBottomRight,
      onOrbColor = NeumorphicLightPalette.PrimaryCobalt,
      glowColor = NeumorphicLightPalette.PrimaryCobalt,
    )

  val CoralRed =
    OrbJewelTone(
      topColor = NeumorphicLightPalette.MineralTerracottaSoft,
      midColor = NeumorphicLightPalette.MineralTerracotta,
      rimColor = NeumorphicLightPalette.BevelBottomRight,
      onOrbColor = NeumorphicLightPalette.MineralTerracotta,
      glowColor = NeumorphicLightPalette.MineralTerracotta,
    )

  val EmeraldMint =
    OrbJewelTone(
      topColor = NeumorphicLightPalette.MineralSageSoft,
      midColor = NeumorphicLightPalette.MineralSage,
      rimColor = NeumorphicLightPalette.BevelBottomRight,
      onOrbColor = NeumorphicLightPalette.MineralSage,
      glowColor = NeumorphicLightPalette.MineralSage,
    )

  val AmberGold =
    OrbJewelTone(
      topColor = NeumorphicLightPalette.MineralAmberSoft,
      midColor = NeumorphicLightPalette.MineralAmber,
      rimColor = NeumorphicLightPalette.BevelBottomRight,
      onOrbColor = NeumorphicLightPalette.MineralAmber,
      glowColor = NeumorphicLightPalette.MineralAmber,
    )

  val VioletIris =
    OrbJewelTone(
      topColor = NeumorphicLightPalette.MineralIndigoSoft,
      midColor = NeumorphicLightPalette.MineralIndigo,
      rimColor = NeumorphicLightPalette.BevelBottomRight,
      onOrbColor = NeumorphicLightPalette.MineralIndigo,
      glowColor = NeumorphicLightPalette.MineralIndigo,
    )

  val RainbowPrism =
    OrbJewelTone(
      topColor = NeumorphicLightPalette.CobaltSoft,
      midColor = NeumorphicLightPalette.IconSlate,
      rimColor = NeumorphicLightPalette.BevelBottomRight,
      onOrbColor = NeumorphicLightPalette.IconSlate,
      glowColor = NeumorphicLightPalette.PrimaryCobalt,
      isRainbow = false,
    )

  fun clearFrost(isDark: Boolean): OrbJewelTone =
    if (isDark) {
      OrbJewelTone(
        topColor = NeumorphicDarkPalette.SurfaceExtruded,
        midColor = NeumorphicDarkPalette.SurfaceRecessed,
        rimColor = NeumorphicDarkPalette.BevelBottomRight,
        onOrbColor = NeumorphicDarkPalette.InkPrimary,
        glowColor = NeumorphicDarkPalette.PrimaryCobalt,
      )
    } else {
      OrbJewelTone(
        topColor = NeumorphicLightPalette.SurfaceExtruded,
        midColor = NeumorphicLightPalette.SurfaceRecessed,
        rimColor = NeumorphicLightPalette.BevelBottomRight,
        onOrbColor = NeumorphicLightPalette.IconSlate,
        glowColor = NeumorphicLightPalette.PrimaryCobalt,
      )
    }
}

/**
 * Tactile soft-matte circular hardware socket with subtle dark-slate / mineral icon tint
 * and micro press-inset animation when clickable.
 */
@Composable
fun LiquidGlassOrb(
  icon: ImageVector,
  contentDescription: String?,
  tone: OrbJewelTone,
  modifier: Modifier = Modifier,
  size: Dp = 46.dp,
  iconSize: Dp = 22.dp,
  onClick: (() -> Unit)? = null,
) {
  val config = LocalGlassDesignConfig.current
  val colors = LocalLabStockColors.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val pressedProgress by
    animateFloatAsState(
      targetValue = if (onClick != null && isPressed) 1f else 0f,
      animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
      label = "orb_press_progress",
    )
  val scale by
    animateFloatAsState(
      targetValue = if (onClick != null && isPressed && !config.reduceMotion) 0.94f else 1f,
      animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
      label = "orb_press_scale",
    )

  val iconTint =
    when (tone) {
      OrbJewelPalette.CoralRed -> colors.lowStock
      OrbJewelPalette.EmeraldMint -> colors.mint
      OrbJewelPalette.AmberGold -> colors.issued
      OrbJewelPalette.RoyalBlue -> colors.cerulean
      OrbJewelPalette.VioletIris -> colors.indigo
      else -> if (colors.isDark) colors.inkPrimary else NeumorphicLightPalette.IconSlate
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
        .size(size)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .then(
          if (onClick != null) {
            Modifier.neumorphicExtruded(
              cornerRadius = size / 2f,
              surfaceColor = colors.glassFill,
              pressedProgress = pressedProgress,
              shadowScale = 0.7f,
            )
          } else {
            Modifier.neumorphicDebossed(
              cornerRadius = size / 2f,
              surfaceColor = colors.subCardFill,
              depth = 2.dp,
              blurRadius = 4.dp,
            )
          }
        )
        .clip(CircleShape)
        .then(clickModifier),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = iconTint,
      modifier = Modifier.size(iconSize),
    )
  }
}

/**
 * Tactile Matte Rocker Switch for toggling between Light Warm Alabaster and Dark Obsidian Hardware.
 */
@Composable
fun LiquidGlassThemeSplitToggle(
  isDark: Boolean,
  onToggle: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalLabStockColors.current
  val haptics = LocalHapticFeedback.current
  val darkCapColor by
    animateColorAsState(
      targetValue = if (isDark) colors.glassFill else Color.Transparent,
      label = "moon_cap",
    )
  val lightCapColor by
    animateColorAsState(
      targetValue = if (!isDark) colors.glassFill else Color.Transparent,
      label = "sun_cap",
    )

  Column(
    modifier =
      modifier
        .width(44.dp)
        .height(54.dp)
        .neumorphicDebossed(
          cornerRadius = 22.dp,
          depth = 2.5.dp,
          blurRadius = 5.dp,
        )
        .clickable {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onToggle(!isDark)
        }
        .padding(3.dp)
        .testTag("theme_split_toggle")
  ) {
    Box(
      modifier =
        Modifier.weight(1f)
          .fillMaxWidth()
          .then(
            if (isDark) {
              Modifier.neumorphicExtruded(
                cornerRadius = 16.dp,
                surfaceColor = darkCapColor,
                shadowScale = 0.45f,
              )
            } else {
              Modifier.clip(RoundedCornerShape(16.dp)).background(darkCapColor)
            }
          ),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Filled.DarkMode,
        contentDescription = "Dark Mode",
        tint = if (isDark) colors.cerulean else colors.inkMuted,
        modifier = Modifier.size(14.dp),
      )
    }
    Box(
      modifier =
        Modifier.weight(1f)
          .fillMaxWidth()
          .then(
            if (!isDark) {
              Modifier.neumorphicExtruded(
                cornerRadius = 16.dp,
                surfaceColor = lightCapColor,
                shadowScale = 0.45f,
              )
            } else {
              Modifier.clip(RoundedCornerShape(16.dp)).background(lightCapColor)
            }
          ),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Filled.LightMode,
        contentDescription = "Light Mode",
        tint = if (!isDark) colors.issued else colors.inkMuted,
        modifier = Modifier.size(14.dp),
      )
    }
  }
}

/**
 * Tactile Matte Hardware Stock Stepper (- / Count / +) with recessed track and crisp mineral tints.
 */
@Composable
fun DualToneStockStepperPill(
  availableCount: Int,
  @Suppress("UNUSED_PARAMETER") unit: String,
  canDecrease: Boolean,
  onDecrease: () -> Unit,
  onIncrease: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalLabStockColors.current
  val shape = RoundedCornerShape(21.dp)

  Row(
    modifier =
      modifier
        .height(42.dp)
        .neumorphicDebossed(
          cornerRadius = 21.dp,
          depth = 2.dp,
          blurRadius = 4.dp,
        )
        .padding(3.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier.fillMaxHeight()
          .width(34.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(if (canDecrease) colors.glassFill else Color.Transparent)
          .then(
            if (canDecrease) Modifier.border(1.dp, colors.dividerColor, RoundedCornerShape(18.dp))
            else Modifier
          )
          .then(if (canDecrease) Modifier.clickable(onClick = onDecrease) else Modifier),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Filled.Remove,
        contentDescription = "Decrease stock",
        tint = if (canDecrease) colors.lowStock else colors.inkMuted,
        modifier = Modifier.size(16.dp),
      )
    }

    Text(
      text = "$availableCount",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = colors.inkPrimary,
      modifier = Modifier.padding(horizontal = 10.dp),
    )

    Box(
      modifier =
        Modifier.fillMaxHeight()
          .width(34.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(colors.glassFill)
          .border(1.dp, colors.dividerColor, RoundedCornerShape(18.dp))
          .clickable(onClick = onIncrease),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Filled.Add,
        contentDescription = "Increase stock",
        tint = colors.mint,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}
