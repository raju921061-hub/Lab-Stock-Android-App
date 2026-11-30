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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CeruleanDeep
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LocalGlassDesignConfig
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.MintSuccessSoft
import dev.chrisbanes.haze.HazeState

@Composable
fun GlassPrimaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  icon: ImageVector? = null,
  containerColor: Color = CeruleanDeep,
) {
  val config = LocalGlassDesignConfig.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed && enabled && !config.reduceMotion) 0.97f else 1f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "btn_scale",
    )

  Button(
    onClick = onClick,
    enabled = enabled,
    interactionSource = interactionSource,
    shape = RoundedCornerShape(com.example.ui.theme.GlassDesignTokens.RadiusButton),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = containerColor,
        contentColor = Color.White,
      ),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
    modifier =
      modifier.heightIn(min = 50.dp).graphicsLayer {
        scaleX = scale
        scaleY = scale
      },
  ) {
    if (icon != null) {
      Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(8.dp))
    }
    Text(text = text, style = MaterialTheme.typography.labelLarge)
  }
}

@Composable
fun GlassSecondaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  contentColor: Color = CeruleanDeep,
) {
  val config = LocalGlassDesignConfig.current
  OutlinedButton(
    onClick = onClick,
    shape = RoundedCornerShape(com.example.ui.theme.GlassDesignTokens.RadiusButton),
    colors =
      ButtonDefaults.outlinedButtonColors(
        containerColor =
          if (config.highContrast) com.example.ui.theme.LightAuroraPalette.HighContrastSurface
          else Color.White.copy(alpha = 0.56f),
        contentColor = contentColor,
      ),
    border =
      androidx.compose.foundation.BorderStroke(
        width = 1.dp,
        color =
          if (config.highContrast) contentColor
          else Color.White.copy(alpha = 0.90f),
      ),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    modifier = modifier.heightIn(min = 48.dp),
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
    }
    Text(text = text, style = MaterialTheme.typography.labelLarge, color = contentColor)
  }
}

@Composable
fun SectionHeaderRow(
  title: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onActionClick: (() -> Unit)? = null,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = InkPrimary,
    )
    if (actionLabel != null && onActionClick != null) {
      TextButton(onClick = onActionClick) {
        Text(
          text = actionLabel,
          style = MaterialTheme.typography.labelLarge,
          color = CeruleanDeep,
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
  LiquidGlassSurface(
    hazeState = hazeState,
    cornerRadius = 26.dp,
    surfaceAlpha = 0.80f,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Image(
        painter = painterResource(id = imageRes),
        contentDescription = title,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.fillMaxWidth()
            .height(160.dp)
            .clip(RoundedCornerShape(20.dp)),
      )
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = InkPrimary,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = InkSecondary,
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
          .background(MintSuccessSoft)
          .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.size(34.dp).clip(CircleShape).background(MintSuccess),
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
        color = InkPrimary,
      )
    }
  }
}
