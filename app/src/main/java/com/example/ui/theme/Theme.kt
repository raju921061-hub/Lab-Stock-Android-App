package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.preferences.GlassQualityTier
import com.example.data.preferences.ThemeMode
import com.example.ui.glass.ResolvedGlassTier
import com.example.ui.glass.rememberResolvedGlassTier
import com.example.ui.glass.supportsLiveScrollingBlur

private val LightAuroraColorScheme =
  lightColorScheme(
    primary = NeumorphicLightPalette.PrimaryCobalt,
    onPrimary = Color.White,
    primaryContainer = NeumorphicLightPalette.CobaltSoft,
    onPrimaryContainer = NeumorphicLightPalette.InkPrimary,
    secondary = NeumorphicLightPalette.MineralIndigo,
    onSecondary = Color.White,
    secondaryContainer = NeumorphicLightPalette.MineralIndigoSoft,
    onSecondaryContainer = NeumorphicLightPalette.InkPrimary,
    tertiary = NeumorphicLightPalette.MineralSage,
    onTertiary = Color.White,
    tertiaryContainer = NeumorphicLightPalette.MineralSageSoft,
    onTertiaryContainer = NeumorphicLightPalette.InkPrimary,
    error = NeumorphicLightPalette.MineralTerracotta,
    onError = Color.White,
    errorContainer = NeumorphicLightPalette.MineralTerracottaSoft,
    onErrorContainer = NeumorphicLightPalette.InkPrimary,
    background = NeumorphicLightPalette.CanvasTop,
    onBackground = NeumorphicLightPalette.InkPrimary,
    surface = NeumorphicLightPalette.SurfaceExtruded,
    onSurface = NeumorphicLightPalette.InkPrimary,
    surfaceVariant = NeumorphicLightPalette.SurfaceRecessed,
    onSurfaceVariant = NeumorphicLightPalette.InkSecondary,
    outline = NeumorphicLightPalette.BevelBottomRight,
    outlineVariant = NeumorphicLightPalette.InnerShadowDark,
  )

private val DarkObsidianColorScheme =
  darkColorScheme(
    primary = NeumorphicDarkPalette.PrimaryCobalt,
    onPrimary = Color.White,
    primaryContainer = NeumorphicDarkPalette.CobaltSoftDark,
    onPrimaryContainer = NeumorphicDarkPalette.InkPrimary,
    secondary = NeumorphicDarkPalette.MineralIndigo,
    onSecondary = NeumorphicDarkPalette.CanvasBase,
    secondaryContainer = NeumorphicDarkPalette.MineralIndigoSoftDark,
    onSecondaryContainer = NeumorphicDarkPalette.InkPrimary,
    tertiary = NeumorphicDarkPalette.MineralSage,
    onTertiary = NeumorphicDarkPalette.CanvasBase,
    tertiaryContainer = NeumorphicDarkPalette.MineralSageSoftDark,
    onTertiaryContainer = NeumorphicDarkPalette.InkPrimary,
    error = NeumorphicDarkPalette.MineralRose,
    onError = NeumorphicDarkPalette.CanvasBase,
    errorContainer = NeumorphicDarkPalette.MineralRoseSoftDark,
    onErrorContainer = NeumorphicDarkPalette.InkPrimary,
    background = NeumorphicDarkPalette.CanvasBase,
    onBackground = NeumorphicDarkPalette.InkPrimary,
    surface = NeumorphicDarkPalette.SurfaceExtruded,
    onSurface = NeumorphicDarkPalette.InkPrimary,
    surfaceVariant = NeumorphicDarkPalette.SurfaceRecessed,
    onSurfaceVariant = NeumorphicDarkPalette.InkSecondary,
    outline = NeumorphicDarkPalette.BevelTopLeft,
    outlineVariant = NeumorphicDarkPalette.BevelBottomRight,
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

private val HighContrastObsidianColorScheme =
  darkColorScheme(
    primary = Color(0xFF7DD3FC),
    onPrimary = Color(0xFF020617),
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFC4B5FD),
    onSecondary = Color(0xFF020617),
    secondaryContainer = Color(0xFF3B0764),
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFF6EE7B7),
    onTertiary = Color(0xFF020617),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = Color.White,
    error = Color(0xFFFDA4AF),
    onError = Color(0xFF020617),
    errorContainer = Color(0xFF881337),
    onErrorContainer = Color.White,
    background = Color(0xFF030508),
    onBackground = Color.White,
    surface = Color(0xFF0F172A),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFFE2E8F0),
    outline = Color.White,
    outlineVariant = Color(0xFF94A3B8),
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
  themeMode: ThemeMode = ThemeMode.LIGHT,
  spotlightIntensity: Float = 1.0f,
  glassQualityTier: GlassQualityTier = GlassQualityTier.AUTO,
  highContrast: Boolean = false,
  reduceMotion: Boolean = false,
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val systemDark = isSystemInDarkTheme()
  val isDark =
    when (themeMode) {
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
      ThemeMode.SYSTEM -> systemDark
    }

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
  val resolvedTier = rememberResolvedGlassTier(glassQualityTier, highContrast)

  val colorScheme =
    when {
      highContrast && isDark -> HighContrastObsidianColorScheme
      highContrast -> HighContrastAuroraColorScheme
      isDark -> DarkObsidianColorScheme
      else -> LightAuroraColorScheme
    }

  val targetColors =
    when {
      highContrast && isDark -> HighContrastDarkLabStockColors
      highContrast -> HighContrastLightLabStockColors
      isDark -> DarkLabStockColors
      else -> LightLabStockColors
    }

  val animDuration = if (effectiveReduceMotion) 0 else 360
  val animSpec = remember(animDuration) { tween<Color>(durationMillis = animDuration) }

  val animatedCanvas by animateColorAsState(targetColors.canvasBase, animSpec, label = "canvas")
  val animatedInkPrimary by animateColorAsState(targetColors.inkPrimary, animSpec, label = "ink1")
  val animatedInkSecondary by
    animateColorAsState(targetColors.inkSecondary, animSpec, label = "ink2")
  val animatedInkMuted by animateColorAsState(targetColors.inkMuted, animSpec, label = "ink3")
  val animatedGlassFill by animateColorAsState(targetColors.glassFill, animSpec, label = "glass")
  val animatedSubCardFill by
    animateColorAsState(targetColors.subCardFill, animSpec, label = "subcard")
  val animatedSheet by animateColorAsState(targetColors.sheetContainer, animSpec, label = "sheet")
  val animatedDialog by
    animateColorAsState(targetColors.dialogContainer, animSpec, label = "dialog")
  val animatedCerulean by animateColorAsState(targetColors.cerulean, animSpec, label = "cerulean")
  val animatedCeruleanSoft by
    animateColorAsState(targetColors.ceruleanSoft, animSpec, label = "cerulean_soft")
  val animatedIndigo by animateColorAsState(targetColors.indigo, animSpec, label = "indigo")
  val animatedIndigoSoft by
    animateColorAsState(targetColors.indigoSoft, animSpec, label = "indigo_soft")
  val animatedIssued by animateColorAsState(targetColors.issued, animSpec, label = "issued")
  val animatedIssuedSoft by
    animateColorAsState(targetColors.issuedSoft, animSpec, label = "issued_soft")
  val animatedLowStock by animateColorAsState(targetColors.lowStock, animSpec, label = "low")
  val animatedLowStockSoft by
    animateColorAsState(targetColors.lowStockSoft, animSpec, label = "low_soft")
  val animatedMint by animateColorAsState(targetColors.mint, animSpec, label = "mint")
  val animatedMintSoft by animateColorAsState(targetColors.mintSoft, animSpec, label = "mint_soft")

  val animatedLabColors =
    remember(
      isDark,
      animatedCanvas,
      animatedInkPrimary,
      animatedInkSecondary,
      animatedInkMuted,
      animatedGlassFill,
      animatedSubCardFill,
      animatedSheet,
      animatedDialog,
      animatedCerulean,
      animatedCeruleanSoft,
      animatedIndigo,
      animatedIndigoSoft,
      animatedIssued,
      animatedIssuedSoft,
      animatedLowStock,
      animatedLowStockSoft,
      animatedMint,
      animatedMintSoft,
      targetColors,
    ) {
      targetColors.copy(
        isDark = isDark,
        canvasBase = animatedCanvas,
        inkPrimary = animatedInkPrimary,
        inkSecondary = animatedInkSecondary,
        inkMuted = animatedInkMuted,
        glassFill = animatedGlassFill,
        subCardFill = animatedSubCardFill,
        sheetContainer = animatedSheet,
        dialogContainer = animatedDialog,
        cerulean = animatedCerulean,
        ceruleanSoft = animatedCeruleanSoft,
        indigo = animatedIndigo,
        indigoSoft = animatedIndigoSoft,
        issued = animatedIssued,
        issuedSoft = animatedIssuedSoft,
        lowStock = animatedLowStock,
        lowStockSoft = animatedLowStockSoft,
        mint = animatedMint,
        mintSoft = animatedMintSoft,
      )
    }

  val supportsBlur =
    resolvedTier != ResolvedGlassTier.COMPAT_FROST && supportsLiveScrollingBlur()

  val glassConfig =
    remember(isDark, highContrast, effectiveReduceMotion, spotlightIntensity, resolvedTier, supportsBlur) {
      GlassDesignConfig(
        isDark = isDark,
        highContrast = highContrast,
        reduceMotion = effectiveReduceMotion,
        spotlightIntensity = spotlightIntensity.coerceIn(0.5f, 1.5f),
        resolvedGlassTier = resolvedTier,
        supportsBackdropBlur = supportsBlur,
      )
    }
  val strings = if (language == AppLanguage.HINDI) HindiStrings else EnglishStrings

  SystemBarsSync(isDarkTheme = isDark)

  CompositionLocalProvider(
    LocalGlassDesignConfig provides glassConfig,
    LocalLabStockColors provides animatedLabColors,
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
