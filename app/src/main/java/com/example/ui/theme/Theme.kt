package com.example.ui.theme

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val LightAuroraColorScheme =
  lightColorScheme(
    primary = LightAuroraPalette.CeruleanDeep,
    onPrimary = Color.White,
    primaryContainer = LightAuroraPalette.CeruleanSoft,
    onPrimaryContainer = LightAuroraPalette.InkPrimary,
    secondary = LightAuroraPalette.IndigoAccent,
    onSecondary = Color.White,
    secondaryContainer = LightAuroraPalette.IndigoSoft,
    onSecondaryContainer = LightAuroraPalette.InkPrimary,
    tertiary = LightAuroraPalette.MintSuccess,
    onTertiary = Color.White,
    tertiaryContainer = LightAuroraPalette.MintSuccessSoft,
    onTertiaryContainer = LightAuroraPalette.InkPrimary,
    error = LightAuroraPalette.LowStockCoral,
    onError = Color.White,
    errorContainer = LightAuroraPalette.LowStockCoralSoft,
    onErrorContainer = LightAuroraPalette.InkPrimary,
    background = LightAuroraPalette.AuroraPearl,
    onBackground = LightAuroraPalette.InkPrimary,
    surface = LightAuroraPalette.GlassWhiteStrong,
    onSurface = LightAuroraPalette.InkPrimary,
    surfaceVariant = LightAuroraPalette.AuroraIceBlue,
    onSurfaceVariant = LightAuroraPalette.InkSecondary,
    outline = LightAuroraPalette.GlassBorderSubtle,
    outlineVariant = LightAuroraPalette.GlassBorderLight,
  )

private val HighContrastAuroraColorScheme =
  lightColorScheme(
    primary = Color(0xFF003B99),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E6FF),
    onPrimaryContainer = Color(0xFF001433),
    secondary = Color(0xFF312E81),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF0F0E33),
    tertiary = Color(0xFF065F46),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF022C22),
    error = Color(0xFFB91C1C),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF450A0A),
    background = LightAuroraPalette.HighContrastBackground,
    onBackground = Color(0xFF020617),
    surface = LightAuroraPalette.HighContrastSurface,
    onSurface = Color(0xFF020617),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF0F172A),
    outline = LightAuroraPalette.HighContrastBorder,
    outlineVariant = Color(0xFF64748B),
  )

val LabStockShapes =
  Shapes(
    small = RoundedCornerShape(GlassDesignTokens.RadiusChip),
    medium = RoundedCornerShape(GlassDesignTokens.SpaceXl),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(GlassDesignTokens.RadiusSearch),
  )

@Composable
fun LabStockTheme(
  language: AppLanguage = AppLanguage.HINDI,
  highContrast: Boolean = false,
  reduceMotion: Boolean = false,
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val systemAnimScale =
    remember(context) {
      runCatching {
          Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
          )
        }
        .getOrDefault(1f)
    }
  val effectiveReduceMotion = reduceMotion || systemAnimScale == 0f
  val colorScheme = if (highContrast) HighContrastAuroraColorScheme else LightAuroraColorScheme
  val glassConfig =
    remember(highContrast, effectiveReduceMotion) {
      GlassDesignConfig(
        highContrast = highContrast,
        reduceMotion = effectiveReduceMotion,
        supportsBackdropBlur = !highContrast && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
      )
    }
  val strings = if (language == AppLanguage.HINDI) HindiStrings else EnglishStrings

  CompositionLocalProvider(
    LocalGlassDesignConfig provides glassConfig,
    LocalStrings provides strings,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = LabStockTypography,
      shapes = LabStockShapes,
      content = content,
    )
  }
}
