package com.example.ui.theme

import android.graphics.BlurMaskFilter
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.glass.ResolvedGlassTier
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint

/**
 * Tactile Soft-Matte Neumorphic Light Mode palette: "Soft Warm Alabaster & Matte Stone".
 */
object NeumorphicLightPalette {
  val CanvasTop = Color(0xFFEAE9E5)
  val CanvasBottom = Color(0xFFE4E3DF)
  val SurfaceExtruded = Color(0xFFECEBE7)
  val SurfaceRecessed = Color(0xFFDFDDD8)

  val ShadowHighlight = Color(0xD9FFFFFF) // #FFFFFF @ 85%
  val ShadowDrop = Color(0xBFC4C2BC) // #C4C2BC @ 75%
  val BevelTopLeft = Color(0xFFFFFFFF)
  val BevelBottomRight = Color(0xFFD2D0CA)

  val InnerShadowDark = Color(0xFFC2C0BA)
  val InnerHighlightLight = Color(0xFFF8F7F4)

  val InkPrimary = Color(0xFF1F2328)
  val InkSecondary = Color(0xFF5C626D)
  val InkMuted = Color(0xFF535964)
  val IconSlate = Color(0xFF2B303A)

  val PrimaryCobalt = Color(0xFF1E62D0)
  val CobaltSoft = Color(0xFFDCE4F0)

  val MineralIndigo = Color(0xFF4338CA)
  val MineralIndigoSoft = Color(0xFFE1E2EC)

  val MineralAmber = Color(0xFFB45309)
  val MineralAmberSoft = Color(0xFFEAE2D4)

  val MineralTerracotta = Color(0xFFB91C1C)
  val MineralTerracottaSoft = Color(0xFFECDFDD)

  val MineralSage = Color(0xFF157347)
  val MineralSageSoft = Color(0xFFD9E6DF)
}

/**
 * Tactile Dark Mode palette: "Matte Obsidian Hardware + Top Ambient Spotlight".
 */
object NeumorphicDarkPalette {
  val CanvasBase = Color(0xFF1C1E22)
  val CanvasDeep = Color(0xFF17191D)
  val SurfaceExtruded = Color(0xFF23262B)
  val SurfaceRecessed = Color(0xFF17191C)

  val ShadowHighlight = Color(0xD92F333A)
  val ShadowDrop = Color(0xE6121316)
  val BevelTopLeft = Color(0xFF343941)
  val BevelBottomRight = Color(0xFF15171A)

  val InnerShadowDark = Color(0xFF0E0F12)
  val InnerHighlightLight = Color(0xFF2E3239)

  val InkPrimary = Color(0xFFF3F4F6)
  val InkSecondary = Color(0xFF9CA3AF)
  val InkMuted = Color(0xFF9BA3B2)

  val PrimaryCobalt = Color(0xFF3B82F6)
  val CobaltSoftDark = Color(0xFF1E293B)

  val MineralIndigo = Color(0xFF818CF8)
  val MineralIndigoSoftDark = Color(0xFF24283D)

  val MineralAmber = Color(0xFFF59E0B)
  val MineralAmberSoftDark = Color(0xFF2E271C)

  val MineralRose = Color(0xFFF87171)
  val MineralRoseSoftDark = Color(0xFF332022)

  val MineralSage = Color(0xFF34D399)
  val MineralSageSoftDark = Color(0xFF1A2D26)

  val SpotlightCore = Color(0x26FFFFFF)
}

/**
 * Light Palette aliases preserved for backwards compatibility across existing modules & Color.kt.
 */
object LightAuroraPalette {
  val AuroraPearl = NeumorphicLightPalette.CanvasTop
  val AuroraIvory = NeumorphicLightPalette.SurfaceExtruded
  val AuroraIceBlue = NeumorphicLightPalette.CobaltSoft
  val AuroraLavender = NeumorphicLightPalette.MineralIndigoSoft
  val AuroraMint = NeumorphicLightPalette.MineralSageSoft
  val AuroraWarmPeach = NeumorphicLightPalette.MineralAmberSoft

  val MeshCyan = NeumorphicLightPalette.PrimaryCobalt
  val MeshAzure = NeumorphicLightPalette.PrimaryCobalt
  val MeshCoralAmber = NeumorphicLightPalette.MineralAmber
  val MeshMintEmerald = NeumorphicLightPalette.MineralSage

  val RimCyan = NeumorphicLightPalette.BevelTopLeft
  val RimMagenta = NeumorphicLightPalette.BevelBottomRight

  val InkPrimary = NeumorphicLightPalette.InkPrimary
  val InkSecondary = NeumorphicLightPalette.InkSecondary
  val InkMuted = NeumorphicLightPalette.InkMuted

  val CeruleanPrimary = NeumorphicLightPalette.PrimaryCobalt
  val CeruleanDeep = NeumorphicLightPalette.PrimaryCobalt
  val CeruleanSoft = NeumorphicLightPalette.CobaltSoft

  val IndigoAccent = NeumorphicLightPalette.MineralIndigo
  val IndigoSoft = NeumorphicLightPalette.MineralIndigoSoft

  val IssuedOrange = NeumorphicLightPalette.MineralAmber
  val IssuedOrangeSoft = NeumorphicLightPalette.MineralAmberSoft

  val LowStockCoral = NeumorphicLightPalette.MineralTerracotta
  val LowStockCoralSoft = NeumorphicLightPalette.MineralTerracottaSoft

  val MintSuccess = NeumorphicLightPalette.MineralSage
  val MintSuccessSoft = NeumorphicLightPalette.MineralSageSoft

  val GlassWhiteTint = NeumorphicLightPalette.SurfaceExtruded
  val GlassWhiteStrong = NeumorphicLightPalette.SurfaceExtruded
  val GlassBorderLight = NeumorphicLightPalette.BevelTopLeft
  val GlassBorderSubtle = NeumorphicLightPalette.BevelBottomRight
  val GlassShadowTint = NeumorphicLightPalette.ShadowDrop

  val HighContrastSurface = Color(0xFFFFFFFF)
  val HighContrastBackground = Color(0xFFF8FAFC)
  val HighContrastBorder = Color(0xFF0F172A)

  val CanvasBackdropGradient: Brush =
    Brush.verticalGradient(
      colors = listOf(NeumorphicLightPalette.CanvasTop, NeumorphicLightPalette.CanvasBottom)
    )

  val SpecularSheenBrush: Brush =
    Brush.linearGradient(colors = listOf(Color.Transparent, Color.Transparent))

  val ActiveCapsuleBrush: Brush =
    Brush.verticalGradient(
      colors = listOf(NeumorphicLightPalette.SurfaceRecessed, NeumorphicLightPalette.SurfaceRecessed)
    )

  fun reflectiveBorderBrush(
    highContrast: Boolean,
    selected: Boolean = false,
    accentColor: Color? = null,
    isDark: Boolean = false,
    @Suppress("UNUSED_PARAMETER") rainbowEdge: Boolean = false,
  ): Brush =
    when {
      highContrast -> {
        val color = if (isDark) Color.White else HighContrastBorder
        Brush.linearGradient(listOf(color, color))
      }
      isDark -> {
        val topLeft =
          if (selected) NeumorphicDarkPalette.PrimaryCobalt.copy(alpha = 0.72f)
          else if (accentColor != null) accentColor.copy(alpha = 0.35f)
          else NeumorphicDarkPalette.BevelTopLeft
        val bottomRight =
          if (selected) NeumorphicDarkPalette.PrimaryCobalt.copy(alpha = 0.35f)
          else NeumorphicDarkPalette.BevelBottomRight
        Brush.linearGradient(
          colors = listOf(topLeft, bottomRight),
          start = Offset.Zero,
          end = Offset(600f, 350f),
        )
      }
      else -> {
        val topLeft =
          if (selected) NeumorphicLightPalette.PrimaryCobalt.copy(alpha = 0.75f)
          else NeumorphicLightPalette.BevelTopLeft
        val bottomRight =
          if (selected) NeumorphicLightPalette.PrimaryCobalt.copy(alpha = 0.35f)
          else NeumorphicLightPalette.BevelBottomRight
        Brush.linearGradient(
          colors = listOf(topLeft, bottomRight),
          start = Offset.Zero,
          end = Offset(600f, 350f),
        )
      }
    }
}

/**
 * Matte Obsidian Hardware Dark Mode color tokens.
 */
object ObsidianPrismPalette {
  val CanvasBase = NeumorphicDarkPalette.CanvasBase
  val CanvasDeep = NeumorphicDarkPalette.CanvasDeep
  val SpotlightCore = NeumorphicDarkPalette.SpotlightCore
  val SpotlightSecondary = Color(0x10FFFFFF)
  val NebulaIndigo = Color(0xFF232730)
  val NebulaTeal = Color(0xFF1F2429)

  val DarkGlassFill = NeumorphicDarkPalette.SurfaceExtruded
  val DarkGlassSubCard = NeumorphicDarkPalette.SurfaceRecessed
  val DarkSheetSurface = NeumorphicDarkPalette.CanvasBase

  val InkPrimary = NeumorphicDarkPalette.InkPrimary
  val InkSecondary = NeumorphicDarkPalette.InkSecondary
  val InkMuted = NeumorphicDarkPalette.InkMuted

  val CeruleanGlow = NeumorphicDarkPalette.PrimaryCobalt
  val CeruleanSoftDark = NeumorphicDarkPalette.CobaltSoftDark

  val IndigoGlow = NeumorphicDarkPalette.MineralIndigo
  val IndigoSoftDark = NeumorphicDarkPalette.MineralIndigoSoftDark

  val IssuedAmber = NeumorphicDarkPalette.MineralAmber
  val IssuedAmberSoftDark = NeumorphicDarkPalette.MineralAmberSoftDark

  val LowStockRose = NeumorphicDarkPalette.MineralRose
  val LowStockRoseSoftDark = NeumorphicDarkPalette.MineralRoseSoftDark

  val MintEmerald = NeumorphicDarkPalette.MineralSage
  val MintEmeraldSoftDark = NeumorphicDarkPalette.MineralSageSoftDark

  val PrismTeal = NeumorphicDarkPalette.BevelTopLeft
  val PrismCyan = NeumorphicDarkPalette.PrimaryCobalt
  val PrismGold = NeumorphicDarkPalette.MineralAmber
  val PrismMagenta = NeumorphicDarkPalette.BevelBottomRight

  val DarkSpecularSheenBrush: Brush =
    Brush.linearGradient(colors = listOf(Color.Transparent, Color.Transparent))

  val DarkActiveCapsuleBrush: Brush =
    Brush.verticalGradient(
      colors = listOf(NeumorphicDarkPalette.SurfaceRecessed, NeumorphicDarkPalette.SurfaceRecessed)
    )
}

/**
 * Animated theme-aware color tokens exposed via [LocalLabStockColors].
 */
@Immutable
data class LabStockColors(
  val isDark: Boolean,
  val canvasBase: Color,
  val inkPrimary: Color,
  val inkSecondary: Color,
  val inkMuted: Color,
  val glassFill: Color,
  val subCardFill: Color,
  val sheetContainer: Color,
  val dialogContainer: Color,
  val dividerColor: Color,
  val shadowTint: Color,
  val cerulean: Color,
  val ceruleanSoft: Color,
  val indigo: Color,
  val indigoSoft: Color,
  val issued: Color,
  val issuedSoft: Color,
  val lowStock: Color,
  val lowStockSoft: Color,
  val mint: Color,
  val mintSoft: Color,
  val neutralPillBg: Color,
  val searchFocusTint: Color,
)

val LightLabStockColors =
  LabStockColors(
    isDark = false,
    canvasBase = NeumorphicLightPalette.CanvasTop,
    inkPrimary = NeumorphicLightPalette.InkPrimary,
    inkSecondary = NeumorphicLightPalette.InkSecondary,
    inkMuted = NeumorphicLightPalette.InkMuted,
    glassFill = NeumorphicLightPalette.SurfaceExtruded,
    subCardFill = NeumorphicLightPalette.SurfaceRecessed,
    sheetContainer = NeumorphicLightPalette.CanvasTop,
    dialogContainer = NeumorphicLightPalette.SurfaceExtruded,
    dividerColor = NeumorphicLightPalette.BevelBottomRight,
    shadowTint = NeumorphicLightPalette.ShadowDrop,
    cerulean = NeumorphicLightPalette.PrimaryCobalt,
    ceruleanSoft = NeumorphicLightPalette.CobaltSoft,
    indigo = NeumorphicLightPalette.MineralIndigo,
    indigoSoft = NeumorphicLightPalette.MineralIndigoSoft,
    issued = NeumorphicLightPalette.MineralAmber,
    issuedSoft = NeumorphicLightPalette.MineralAmberSoft,
    lowStock = NeumorphicLightPalette.MineralTerracotta,
    lowStockSoft = NeumorphicLightPalette.MineralTerracottaSoft,
    mint = NeumorphicLightPalette.MineralSage,
    mintSoft = NeumorphicLightPalette.MineralSageSoft,
    neutralPillBg = NeumorphicLightPalette.SurfaceRecessed,
    searchFocusTint = NeumorphicLightPalette.PrimaryCobalt,
  )

val DarkLabStockColors =
  LabStockColors(
    isDark = true,
    canvasBase = NeumorphicDarkPalette.CanvasBase,
    inkPrimary = NeumorphicDarkPalette.InkPrimary,
    inkSecondary = NeumorphicDarkPalette.InkSecondary,
    inkMuted = NeumorphicDarkPalette.InkMuted,
    glassFill = NeumorphicDarkPalette.SurfaceExtruded,
    subCardFill = NeumorphicDarkPalette.SurfaceRecessed,
    sheetContainer = NeumorphicDarkPalette.CanvasBase,
    dialogContainer = NeumorphicDarkPalette.SurfaceExtruded,
    dividerColor = NeumorphicDarkPalette.BevelTopLeft,
    shadowTint = NeumorphicDarkPalette.ShadowDrop,
    cerulean = NeumorphicDarkPalette.PrimaryCobalt,
    ceruleanSoft = NeumorphicDarkPalette.CobaltSoftDark,
    indigo = NeumorphicDarkPalette.MineralIndigo,
    indigoSoft = NeumorphicDarkPalette.MineralIndigoSoftDark,
    issued = NeumorphicDarkPalette.MineralAmber,
    issuedSoft = NeumorphicDarkPalette.MineralAmberSoftDark,
    lowStock = NeumorphicDarkPalette.MineralRose,
    lowStockSoft = NeumorphicDarkPalette.MineralRoseSoftDark,
    mint = NeumorphicDarkPalette.MineralSage,
    mintSoft = NeumorphicDarkPalette.MineralSageSoftDark,
    neutralPillBg = NeumorphicDarkPalette.SurfaceRecessed,
    searchFocusTint = NeumorphicDarkPalette.PrimaryCobalt,
  )

val HighContrastLightLabStockColors =
  LightLabStockColors.copy(
    canvasBase = LightAuroraPalette.HighContrastBackground,
    inkPrimary = Color(0xFF020617),
    inkSecondary = Color(0xFF0F172A),
    inkMuted = Color(0xFF334155),
    glassFill = LightAuroraPalette.HighContrastSurface,
    subCardFill = Color(0xFFF1F5F9),
    sheetContainer = Color.White,
    dialogContainer = Color.White,
    dividerColor = LightAuroraPalette.HighContrastBorder.copy(alpha = 0.35f),
  )

val HighContrastDarkLabStockColors =
  DarkLabStockColors.copy(
    canvasBase = Color(0xFF0D0F12),
    inkPrimary = Color.White,
    inkSecondary = Color(0xFFE5E7EB),
    inkMuted = Color(0xFFD1D5DB),
    glassFill = Color(0xFF181B20),
    subCardFill = Color(0xFF101216),
    sheetContainer = Color(0xFF121418),
    dialogContainer = Color(0xFF181B20),
    dividerColor = Color.White.copy(alpha = 0.45f),
  )

val LocalLabStockColors = staticCompositionLocalOf { LightLabStockColors }

/**
 * Spacing, corner radius, blur intensity, and elevation tokens adhering to the 8dp grid.
 */
object GlassDesignTokens {
  val SpaceXs = 4.dp
  val SpaceSm = 8.dp
  val SpaceMd = 12.dp
  val SpaceLg = 16.dp
  val SpaceXl = 20.dp
  val Space2xl = 24.dp
  val Space3xl = 32.dp

  val RadiusChip = 12.dp
  val RadiusButton = 18.dp
  val RadiusCard = 22.dp
  val RadiusSheet = 26.dp
  val RadiusSearch = 26.dp
  val RadiusCapsule = 34.dp

  val BlurSubtle = 16.dp
  val BlurCard = 24.dp
  val BlurSearch = 24.dp
  val BlurChrome = 26.dp

  val ElevationCard = 10.dp
  val ElevationChrome = 14.dp
  val ElevationFocused = 16.dp

  val BorderStandard = 1.dp
  val BorderHighContrast = 1.75.dp
}

@Immutable
data class GlassDesignConfig(
  val isDark: Boolean = false,
  val highContrast: Boolean = false,
  val reduceMotion: Boolean = false,
  val spotlightIntensity: Float = 1.0f,
  val resolvedGlassTier: ResolvedGlassTier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) ResolvedGlassTier.HIGH_AGSL
    else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) ResolvedGlassTier.BALANCED_BLUR
    else ResolvedGlassTier.COMPAT_FROST,
  val supportsBackdropBlur: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
)

val LocalGlassDesignConfig = staticCompositionLocalOf { GlassDesignConfig() }

fun auroraHazeStyle(
  fillColor: Color = NeumorphicLightPalette.SurfaceExtruded,
  surfaceAlpha: Float = 0.92f,
  blurRadius: Dp = GlassDesignTokens.BlurCard,
  noiseFactor: Float = 0.02f,
  isDark: Boolean = false,
): HazeStyle =
  HazeStyle(
    backgroundColor =
      if (isDark) NeumorphicDarkPalette.SurfaceExtruded else NeumorphicLightPalette.SurfaceExtruded,
    blurRadius = blurRadius,
    tint = HazeTint(fillColor.copy(alpha = surfaceAlpha.coerceIn(0.4f, 1f))),
    noiseFactor = noiseFactor,
  )

/**
 * Renders a tactile extruded 3D matte neumorphic surface with dual-shadow depth
 * (top-left highlight + bottom-right drop shadow), 1dp bevel hairline edge, and
 * smooth press-inset transition when [pressedProgress] increases.
 */
@Composable
fun Modifier.neumorphicExtruded(
  cornerRadius: Dp = GlassDesignTokens.RadiusCard,
  surfaceColor: Color? = null,
  pressedProgress: Float = 0f,
  shadowScale: Float = 1f,
  selected: Boolean = false,
  accentBorderColor: Color? = null,
): Modifier {
  val config = LocalGlassDesignConfig.current
  val colors = LocalLabStockColors.current
  val shape = RoundedCornerShape(cornerRadius)
  val fill = surfaceColor ?: colors.glassFill
  val p = pressedProgress.coerceIn(0f, 1f)
  val outerFactor = ((1f - p * 1.15f).coerceIn(0f, 1f)) * shadowScale

  val highlightColor =
    if (config.isDark) NeumorphicDarkPalette.ShadowHighlight
    else NeumorphicLightPalette.ShadowHighlight
  val dropColor =
    if (config.isDark) NeumorphicDarkPalette.ShadowDrop
    else NeumorphicLightPalette.ShadowDrop
  val innerDark =
    if (config.isDark) NeumorphicDarkPalette.InnerShadowDark
    else NeumorphicLightPalette.InnerShadowDark
  val innerLight =
    if (config.isDark) NeumorphicDarkPalette.InnerHighlightLight
    else NeumorphicLightPalette.InnerHighlightLight

  val borderBrush =
    when {
      config.highContrast -> {
        val c = if (config.isDark) Color.White else LightAuroraPalette.HighContrastBorder
        Brush.linearGradient(listOf(c, c))
      }
      selected || accentBorderColor != null -> {
        val edgeAccent = accentBorderColor ?: colors.cerulean
        Brush.linearGradient(
          colors =
            listOf(
              if (config.isDark) edgeAccent.copy(alpha = 0.55f) else edgeAccent.copy(alpha = 0.45f),
              if (config.isDark) NeumorphicDarkPalette.BevelBottomRight
              else NeumorphicLightPalette.BevelBottomRight,
            ),
          start = Offset.Zero,
          end = Offset(600f, 360f),
        )
      }
      else ->
        Brush.linearGradient(
          colors =
            if (config.isDark) {
              listOf(NeumorphicDarkPalette.BevelTopLeft, NeumorphicDarkPalette.BevelBottomRight)
            } else {
              listOf(NeumorphicLightPalette.BevelTopLeft, NeumorphicLightPalette.BevelBottomRight)
            },
          start = Offset.Zero,
          end = Offset(600f, 360f),
        )
    }

  return this
    .then(
      if (!config.highContrast && outerFactor > 0.02f) {
        Modifier.drawBehind {
          val radiusPx = cornerRadius.toPx()
          val hiOffset = 4.dp.toPx() * outerFactor
          val hiBlur = (10.dp.toPx() * outerFactor).coerceAtLeast(1f)
          val dropOffset = 5.dp.toPx() * outerFactor
          val dropBlur = (12.dp.toPx() * outerFactor).coerceAtLeast(1f)

          drawIntoCanvas { canvas ->
            val frameworkPaint = Paint().asFrameworkPaint().apply { isAntiAlias = true }
            frameworkPaint.color =
              highlightColor.copy(alpha = highlightColor.alpha * outerFactor).toArgb()
            frameworkPaint.maskFilter = BlurMaskFilter(hiBlur, BlurMaskFilter.Blur.NORMAL)
            canvas.nativeCanvas.drawRoundRect(
              -hiOffset,
              -hiOffset,
              size.width - hiOffset,
              size.height - hiOffset,
              radiusPx,
              radiusPx,
              frameworkPaint,
            )

            frameworkPaint.color = dropColor.copy(alpha = dropColor.alpha * outerFactor).toArgb()
            frameworkPaint.maskFilter = BlurMaskFilter(dropBlur, BlurMaskFilter.Blur.NORMAL)
            canvas.nativeCanvas.drawRoundRect(
              dropOffset,
              dropOffset,
              size.width + dropOffset,
              size.height + dropOffset,
              radiusPx,
              radiusPx,
              frameworkPaint,
            )
          }
        }
      } else {
        Modifier
      }
    )
    .clip(shape)
    .background(fill)
    .then(
      if (!config.highContrast && p > 0.08f) {
        Modifier.drawWithCache {
          val radiusPx = cornerRadius.toPx()
          val w = size.width
          val h = size.height
          val insetOffset = 3.dp.toPx() * p
          val insetBlur = (6.dp.toPx() * p).coerceAtLeast(1f)
          val pad = insetBlur * 3f + insetOffset + 12f
          val clipPath =
            android.graphics.Path().apply {
              addRoundRect(0f, 0f, w, h, radiusPx, radiusPx, android.graphics.Path.Direction.CW)
            }
          val darkRingPath =
            android.graphics.Path().apply {
              fillType = android.graphics.Path.FillType.EVEN_ODD
              addRect(-pad, -pad, w + pad, h + pad, android.graphics.Path.Direction.CW)
              addRoundRect(
                insetOffset,
                insetOffset,
                w + insetOffset,
                h + insetOffset,
                radiusPx,
                radiusPx,
                android.graphics.Path.Direction.CW,
              )
            }
          val lightRingPath =
            android.graphics.Path().apply {
              fillType = android.graphics.Path.FillType.EVEN_ODD
              addRect(-pad, -pad, w + pad, h + pad, android.graphics.Path.Direction.CW)
              addRoundRect(
                -insetOffset,
                -insetOffset,
                w - insetOffset,
                h - insetOffset,
                radiusPx,
                radiusPx,
                android.graphics.Path.Direction.CW,
              )
            }
          onDrawWithContent {
            drawIntoCanvas { canvas ->
              val nc = canvas.nativeCanvas
              val paint = Paint().asFrameworkPaint().apply { isAntiAlias = true }
              nc.save()
              nc.clipPath(clipPath)
              paint.maskFilter = BlurMaskFilter(insetBlur, BlurMaskFilter.Blur.NORMAL)
              paint.color = innerDark.copy(alpha = 0.85f * p).toArgb()
              nc.drawPath(darkRingPath, paint)
              paint.color = innerLight.copy(alpha = 0.80f * p).toArgb()
              nc.drawPath(lightRingPath, paint)
              nc.restore()
            }
            drawContent()
          }
        }
      } else {
        Modifier
      }
    )
    .border(
      border =
        BorderStroke(
          width =
            if (config.highContrast) GlassDesignTokens.BorderHighContrast
            else GlassDesignTokens.BorderStandard,
          brush = borderBrush,
        ),
      shape = shape,
    )
}

/**
 * Renders a carved / recessed debossed matte surface for search bars, text fields,
 * inactive slider/toggle tracks, and softly pressed active navigation tabs.
 */
@Composable
fun Modifier.neumorphicDebossed(
  cornerRadius: Dp = GlassDesignTokens.RadiusCard,
  surfaceColor: Color? = null,
  depth: Dp = 3.dp,
  blurRadius: Dp = 6.dp,
  focused: Boolean = false,
): Modifier {
  val config = LocalGlassDesignConfig.current
  val colors = LocalLabStockColors.current
  val shape = RoundedCornerShape(cornerRadius)
  val fill =
    surfaceColor
      ?: if (config.isDark) NeumorphicDarkPalette.SurfaceRecessed
      else NeumorphicLightPalette.SurfaceRecessed

  val innerDark =
    if (config.isDark) NeumorphicDarkPalette.InnerShadowDark
    else NeumorphicLightPalette.InnerShadowDark
  val innerLight =
    if (config.isDark) NeumorphicDarkPalette.InnerHighlightLight
    else NeumorphicLightPalette.InnerHighlightLight

  val rimBrush =
    when {
      config.highContrast -> {
        val c = if (config.isDark) Color.White else LightAuroraPalette.HighContrastBorder
        Brush.linearGradient(listOf(c, c))
      }
      focused -> Brush.linearGradient(listOf(colors.cerulean, colors.cerulean.copy(alpha = 0.65f)))
      else ->
        Brush.linearGradient(
          colors = listOf(innerDark.copy(alpha = 0.72f), innerLight.copy(alpha = 0.88f)),
          start = Offset.Zero,
          end = Offset(500f, 300f),
        )
    }

  return this.clip(shape)
    .background(fill)
    .then(
      if (!config.highContrast) {
        Modifier.drawWithCache {
          val radiusPx = cornerRadius.toPx()
          val w = size.width
          val h = size.height
          val offsetPx = depth.toPx()
          val blurPx = blurRadius.toPx().coerceAtLeast(1f)
          val pad = blurPx * 3f + offsetPx + 12f
          val clipPath =
            android.graphics.Path().apply {
              addRoundRect(0f, 0f, w, h, radiusPx, radiusPx, android.graphics.Path.Direction.CW)
            }
          val darkRingPath =
            android.graphics.Path().apply {
              fillType = android.graphics.Path.FillType.EVEN_ODD
              addRect(-pad, -pad, w + pad, h + pad, android.graphics.Path.Direction.CW)
              addRoundRect(
                offsetPx,
                offsetPx,
                w + offsetPx,
                h + offsetPx,
                radiusPx,
                radiusPx,
                android.graphics.Path.Direction.CW,
              )
            }
          val lightRingPath =
            android.graphics.Path().apply {
              fillType = android.graphics.Path.FillType.EVEN_ODD
              addRect(-pad, -pad, w + pad, h + pad, android.graphics.Path.Direction.CW)
              addRoundRect(
                -offsetPx,
                -offsetPx,
                w - offsetPx,
                h - offsetPx,
                radiusPx,
                radiusPx,
                android.graphics.Path.Direction.CW,
              )
            }
          onDrawWithContent {
            drawIntoCanvas { canvas ->
              val nc = canvas.nativeCanvas
              val paint = Paint().asFrameworkPaint().apply { isAntiAlias = true }
              nc.save()
              nc.clipPath(clipPath)
              paint.maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
              paint.color = innerDark.copy(alpha = if (config.isDark) 0.92f else 0.82f).toArgb()
              nc.drawPath(darkRingPath, paint)
              paint.color = innerLight.copy(alpha = if (config.isDark) 0.72f else 0.92f).toArgb()
              nc.drawPath(lightRingPath, paint)
              nc.restore()
            }
            drawContent()
          }
        }
      } else {
        Modifier
      }
    )
    .border(
      width = if (focused || config.highContrast) 1.5.dp else 1.dp,
      brush = rimBrush,
      shape = shape,
    )
}

@Composable
fun neumorphicTextFieldColors(): TextFieldColors {
  val colors = LocalLabStockColors.current
  val recessedBg =
    if (colors.isDark) NeumorphicDarkPalette.SurfaceRecessed
    else NeumorphicLightPalette.SurfaceRecessed
  val unfocusedRim =
    if (colors.isDark) NeumorphicDarkPalette.BevelTopLeft
    else NeumorphicLightPalette.InnerShadowDark
  return OutlinedTextFieldDefaults.colors(
    focusedContainerColor = recessedBg,
    unfocusedContainerColor = recessedBg,
    disabledContainerColor = recessedBg.copy(alpha = 0.6f),
    focusedBorderColor = colors.cerulean,
    unfocusedBorderColor = unfocusedRim,
    focusedTextColor = colors.inkPrimary,
    unfocusedTextColor = colors.inkPrimary,
    focusedLabelColor = colors.cerulean,
    unfocusedLabelColor = colors.inkSecondary,
    focusedPlaceholderColor = colors.inkMuted,
    unfocusedPlaceholderColor = colors.inkMuted,
    cursorColor = colors.cerulean,
  )
}

/**
 * Legacy helper routed to [neumorphicExtruded] so all cards share the tactile matte hardware style.
 */
@Composable
fun Modifier.liquidGlassChrome(
  @Suppress("UNUSED_PARAMETER") hazeState: HazeState?,
  shape: Shape = RoundedCornerShape(GlassDesignTokens.RadiusCard),
  fillColor: Color? = null,
  @Suppress("UNUSED_PARAMETER") surfaceAlpha: Float? = null,
  @Suppress("UNUSED_PARAMETER") blurRadius: Dp = GlassDesignTokens.BlurCard,
  @Suppress("UNUSED_PARAMETER") elevation: Dp = GlassDesignTokens.ElevationCard,
  selected: Boolean = false,
  accentBorderColor: Color? = null,
  @Suppress("UNUSED_PARAMETER") rainbowEdge: Boolean = false,
): Modifier {
  val corner =
    when (shape) {
      is RoundedCornerShape -> GlassDesignTokens.RadiusCard
      else -> GlassDesignTokens.RadiusCard
    }
  return this.neumorphicExtruded(
    cornerRadius = corner,
    surfaceColor = fillColor,
    selected = selected,
    accentBorderColor = accentBorderColor,
  )
}

@Composable
fun GlassCard(
  hazeState: HazeState?,
  modifier: Modifier = Modifier,
  cornerRadius: Dp = GlassDesignTokens.RadiusCard,
  tintColor: Color? = null,
  @Suppress("UNUSED_PARAMETER") surfaceAlpha: Float? = null,
  @Suppress("UNUSED_PARAMETER") blurRadius: Dp = GlassDesignTokens.BlurCard,
  accentBorderColor: Color? = null,
  @Suppress("UNUSED_PARAMETER") rainbowEdge: Boolean = false,
  contentPadding: PaddingValues = PaddingValues(GlassDesignTokens.SpaceLg),
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  val interactionSource = remember { MutableInteractionSource() }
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
        .neumorphicExtruded(
          cornerRadius = cornerRadius,
          surfaceColor = tintColor,
          accentBorderColor = accentBorderColor,
        )
        .clip(shape)
        .then(clickModifier)
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(contentPadding), content = content)
  }
}

@Composable
fun GlassHeaderSurface(
  @Suppress("UNUSED_PARAMETER") hazeState: HazeState?,
  modifier: Modifier = Modifier,
  cornerRadius: Dp = GlassDesignTokens.RadiusCard,
  contentPadding: PaddingValues =
    PaddingValues(horizontal = GlassDesignTokens.SpaceLg, vertical = GlassDesignTokens.SpaceMd),
  content: @Composable RowScope.() -> Unit,
) {
  Box(
    modifier = modifier.fillMaxWidth().neumorphicExtruded(cornerRadius = cornerRadius)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(contentPadding),
      verticalAlignment = Alignment.CenterVertically,
      content = content,
    )
  }
}

@Composable
fun GlassPillBadge(
  text: String,
  modifier: Modifier = Modifier,
  containerColor: Color? = null,
  contentColor: Color? = null,
  leadingContent: (@Composable BoxScope.() -> Unit)? = null,
) {
  val config = LocalGlassDesignConfig.current
  val colors = LocalLabStockColors.current
  val resolvedContainer = containerColor ?: colors.ceruleanSoft
  val resolvedContent = contentColor ?: colors.cerulean
  val shape = RoundedCornerShape(GlassDesignTokens.RadiusChip)
  val borderColor =
    when {
      config.highContrast -> resolvedContent
      config.isDark -> NeumorphicDarkPalette.BevelTopLeft
      else -> NeumorphicLightPalette.BevelBottomRight
    }

  Row(
    modifier =
      modifier
        .clip(shape)
        .background(resolvedContainer)
        .border(width = 1.dp, color = borderColor, shape = shape)
        .padding(horizontal = 10.dp, vertical = 5.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (leadingContent != null) {
      Box(modifier = Modifier.padding(end = 6.dp), content = leadingContent)
    }
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      color = resolvedContent,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun GlassSectionDivider(modifier: Modifier = Modifier) {
  val colors = LocalLabStockColors.current
  HorizontalDivider(
    modifier = modifier,
    thickness = 1.dp,
    color = colors.dividerColor,
  )
}
