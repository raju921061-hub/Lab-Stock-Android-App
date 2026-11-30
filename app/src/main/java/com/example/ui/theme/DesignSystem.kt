package com.example.ui.theme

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
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Cohesive Light Aurora color palette and Liquid Glass tokens for LABSTOCK.
 */
object LightAuroraPalette {
  // Base Aurora Canvas Hues
  val AuroraPearl = Color(0xFFF5F9FF)
  val AuroraIvory = Color(0xFFFCF8F2)
  val AuroraIceBlue = Color(0xFFBEDFFF)
  val AuroraLavender = Color(0xFFD9CCFF)
  val AuroraMint = Color(0xFFB5F0DB)
  val AuroraWarmPeach = Color(0xFFFFDFCA)

  // Ink & Contrast Tokens
  val InkPrimary = Color(0xFF0F172A)
  val InkSecondary = Color(0xFF334155)
  val InkMuted = Color(0xFF64748B)

  // Semantic Accents
  val CeruleanPrimary = Color(0xFF0284C7)
  val CeruleanDeep = Color(0xFF1D4ED8)
  val CeruleanSoft = Color(0xFFE0F2FE)

  val IndigoAccent = Color(0xFF4F46E5)
  val IndigoSoft = Color(0xFFEEF2FF)

  val IssuedOrange = Color(0xFFEA580C)
  val IssuedOrangeSoft = Color(0xFFFFEDD5)

  val LowStockCoral = Color(0xFFE11D48)
  val LowStockCoralSoft = Color(0xFFFFE4E6)

  val MintSuccess = Color(0xFF059669)
  val MintSuccessSoft = Color(0xFFD1FAE5)

  // Translucent Glass Surfaces & Reflective Borders
  val GlassWhiteTint = Color(0x70FFFFFF)
  val GlassWhiteStrong = Color(0xDCFFFFFF)
  val GlassBorderLight = Color(0xEBFFFFFF)
  val GlassBorderSubtle = Color(0x6694A3B8)
  val GlassShadowTint = Color(0x281E3A8A)

  // High-Contrast Accessibility Palette
  val HighContrastSurface = Color(0xFFFFFFFF)
  val HighContrastBackground = Color(0xFFF8FAFC)
  val HighContrastBorder = Color(0xFF1E293B)

  val CanvasBackdropGradient: Brush =
    Brush.verticalGradient(colors = listOf(AuroraPearl, AuroraIvory, AuroraPearl))

  val SpecularSheenBrush: Brush =
    Brush.verticalGradient(
      colors =
        listOf(
          Color.White.copy(alpha = 0.44f),
          Color.White.copy(alpha = 0.08f),
          Color.Transparent,
          AuroraIceBlue.copy(alpha = 0.16f),
        )
    )

  val ActiveCapsuleBrush: Brush =
    Brush.verticalGradient(
      colors =
        listOf(
          Color.White.copy(alpha = 0.88f),
          AuroraIceBlue.copy(alpha = 0.68f),
        )
    )

  fun reflectiveBorderBrush(
    highContrast: Boolean,
    selected: Boolean = false,
    accentColor: Color? = null,
  ): Brush =
    when {
      highContrast -> Brush.linearGradient(listOf(HighContrastBorder, HighContrastBorder))
      accentColor != null ->
        Brush.linearGradient(
          colors =
            listOf(
              Color.White.copy(alpha = 0.95f),
              accentColor.copy(alpha = 0.55f),
              Color.White.copy(alpha = 0.72f),
            ),
          start = Offset.Zero,
          end = Offset(600f, 350f),
        )
      else ->
        Brush.linearGradient(
          colors =
            listOf(
              Color.White.copy(alpha = if (selected) 0.98f else 0.92f),
              Color.White.copy(alpha = 0.42f),
              AuroraIceBlue.copy(alpha = 0.58f),
            ),
          start = Offset.Zero,
          end = Offset(600f, 350f),
        )
    }
}

/**
 * Spacing, corner radius, blur intensity, and elevation tokens adhering to the 8dp grid.
 */
object GlassDesignTokens {
  // Spacing Scale
  val SpaceXs = 4.dp
  val SpaceSm = 8.dp
  val SpaceMd = 12.dp
  val SpaceLg = 16.dp
  val SpaceXl = 20.dp
  val Space2xl = 24.dp
  val Space3xl = 32.dp

  // Corner Radii
  val RadiusChip = 12.dp
  val RadiusButton = 18.dp
  val RadiusCard = 24.dp
  val RadiusSheet = 28.dp
  val RadiusSearch = 30.dp
  val RadiusCapsule = 34.dp

  // Haze Backdrop Blur Radii
  val BlurSubtle = 16.dp
  val BlurCard = 22.dp
  val BlurSearch = 24.dp
  val BlurChrome = 26.dp

  // Shadow Elevations
  val ElevationCard = 12.dp
  val ElevationChrome = 16.dp
  val ElevationFocused = 18.dp

  // Border Thickness
  val BorderStandard = 1.25.dp
  val BorderHighContrast = 1.5.dp
}

@Immutable
data class GlassDesignConfig(
  val highContrast: Boolean = false,
  val reduceMotion: Boolean = false,
  val supportsBackdropBlur: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
)

val LocalGlassDesignConfig = staticCompositionLocalOf { GlassDesignConfig() }

/**
 * Shared HazeStyle builder for consistent frosted Light Aurora glass across all surfaces.
 */
fun auroraHazeStyle(
  fillColor: Color = Color.White,
  surfaceAlpha: Float = 0.56f,
  blurRadius: Dp = GlassDesignTokens.BlurCard,
  noiseFactor: Float = 0.03f,
): HazeStyle {
  val effectiveTintAlpha = (surfaceAlpha * 0.72f).coerceIn(0.24f, 0.72f)
  return HazeStyle(
    backgroundColor = LightAuroraPalette.AuroraIceBlue.copy(alpha = 0.14f),
    blurRadius = blurRadius,
    tint = HazeTint(fillColor.copy(alpha = effectiveTintAlpha)),
    noiseFactor = noiseFactor,
  )
}

/**
 * Applies unified Haze backdrop blur, fallback Aurora translucency, specular sheen,
 * and prismatic reflective borders to any Composable container.
 */
@Composable
fun Modifier.liquidGlassChrome(
  hazeState: HazeState?,
  shape: Shape = RoundedCornerShape(GlassDesignTokens.RadiusCard),
  fillColor: Color = Color.White,
  surfaceAlpha: Float = 0.56f,
  blurRadius: Dp = GlassDesignTokens.BlurCard,
  elevation: Dp = GlassDesignTokens.ElevationCard,
  selected: Boolean = false,
  accentBorderColor: Color? = null,
): Modifier {
  val config = LocalGlassDesignConfig.current
  val effectiveFill =
    if (config.highContrast) {
      LightAuroraPalette.HighContrastSurface
    } else {
      fillColor.copy(
        alpha = if (selected) (surfaceAlpha + 0.10f).coerceAtMost(0.84f) else surfaceAlpha
      )
    }

  val borderBrush =
    LightAuroraPalette.reflectiveBorderBrush(
      highContrast = config.highContrast,
      selected = selected,
      accentColor = accentBorderColor,
    )

  val backdropModifier =
    if (hazeState != null && config.supportsBackdropBlur) {
      Modifier.hazeEffect(
        state = hazeState,
        style =
          auroraHazeStyle(
            fillColor = effectiveFill,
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
                  effectiveFill.copy(alpha = (surfaceAlpha + 0.22f).coerceAtMost(0.86f)),
                  LightAuroraPalette.AuroraIceBlue.copy(
                    alpha = (surfaceAlpha * 0.55f).coerceAtLeast(0.28f)
                  ),
                  effectiveFill.copy(alpha = (surfaceAlpha + 0.12f).coerceAtMost(0.80f)),
                )
              }
          )
      )
    }

  return this.shadow(
      elevation = if (config.highContrast) 2.dp else elevation,
      shape = shape,
      ambientColor = LightAuroraPalette.GlassShadowTint,
      spotColor = LightAuroraPalette.GlassShadowTint,
    )
    .clip(shape)
    .then(backdropModifier)
    .then(
      if (!config.highContrast) {
        Modifier.drawBehind { drawRect(brush = LightAuroraPalette.SpecularSheenBrush) }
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
 * Reusable Haze-backed Glass card with standard Aurora spacing and reflective border.
 */
@Composable
fun GlassCard(
  hazeState: HazeState?,
  modifier: Modifier = Modifier,
  cornerRadius: Dp = GlassDesignTokens.RadiusCard,
  tintColor: Color = Color.White,
  surfaceAlpha: Float = 0.62f,
  blurRadius: Dp = GlassDesignTokens.BlurCard,
  accentBorderColor: Color? = null,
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
        .liquidGlassChrome(
          hazeState = hazeState,
          shape = shape,
          fillColor = tintColor,
          surfaceAlpha = surfaceAlpha,
          blurRadius = blurRadius,
          accentBorderColor = accentBorderColor,
        )
        .then(clickModifier)
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(contentPadding), content = content)
  }
}

/**
 * Floating translucent Haze-backed header container for screen titles and toolbars.
 */
@Composable
fun GlassHeaderSurface(
  hazeState: HazeState?,
  modifier: Modifier = Modifier,
  cornerRadius: Dp = GlassDesignTokens.RadiusCard,
  contentPadding: PaddingValues =
    PaddingValues(horizontal = GlassDesignTokens.SpaceLg, vertical = GlassDesignTokens.SpaceMd),
  content: @Composable RowScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  Box(
    modifier =
      modifier.fillMaxWidth().liquidGlassChrome(
        hazeState = hazeState,
        shape = shape,
        fillColor = Color.White,
        surfaceAlpha = 0.50f,
        blurRadius = GlassDesignTokens.BlurChrome,
        elevation = GlassDesignTokens.ElevationChrome,
      )
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(contentPadding),
      verticalAlignment = Alignment.CenterVertically,
      content = content,
    )
  }
}

/**
 * Compact reflective glass badge pill for counts, stock health, and categories.
 */
@Composable
fun GlassPillBadge(
  text: String,
  modifier: Modifier = Modifier,
  containerColor: Color = LightAuroraPalette.CeruleanSoft,
  contentColor: Color = LightAuroraPalette.CeruleanDeep,
  leadingContent: (@Composable BoxScope.() -> Unit)? = null,
) {
  val config = LocalGlassDesignConfig.current
  val shape = RoundedCornerShape(GlassDesignTokens.RadiusChip)
  val borderColor =
    if (config.highContrast) contentColor
    else Color.White.copy(alpha = 0.85f)

  Row(
    modifier =
      modifier
        .clip(shape)
        .background(
          if (config.highContrast) containerColor else containerColor.copy(alpha = 0.88f)
        )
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
      color = contentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * Translucent specular divider between sections inside Glass cards.
 */
@Composable
fun GlassSectionDivider(modifier: Modifier = Modifier) {
  val config = LocalGlassDesignConfig.current
  HorizontalDivider(
    modifier = modifier,
    thickness = 1.dp,
    color =
      if (config.highContrast) LightAuroraPalette.HighContrastBorder.copy(alpha = 0.35f)
      else Color.White.copy(alpha = 0.65f),
  )
}
