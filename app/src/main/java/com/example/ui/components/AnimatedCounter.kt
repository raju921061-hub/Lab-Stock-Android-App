package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassDesignConfig

@Composable
fun AnimatedCounterText(
  count: Int,
  style: TextStyle,
  color: Color,
  modifier: Modifier = Modifier,
) {
  val config = LocalGlassDesignConfig.current
  val animatedCount by
    animateIntAsState(
      targetValue = count,
      animationSpec =
        if (config.reduceMotion) tween(0) else spring(stiffness = 280f, dampingRatio = 0.85f),
      label = "animated_counter",
    )

  AnimatedContent(
    targetState = animatedCount,
    transitionSpec = {
      if (config.reduceMotion) {
        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
      } else {
        (fadeIn(tween(180)) + slideInVertically { it / 3 }) togetherWith
          (fadeOut(tween(140)) + slideOutVertically { -it / 3 })
      }
    },
    label = "counter_digits",
    modifier = modifier,
  ) { value ->
    Text(text = value.toString(), style = style, color = color)
  }
}

@Composable
fun GlassShimmerBox(
  modifier: Modifier = Modifier,
  height: Dp = 64.dp,
  cornerRadius: Dp = 20.dp,
) {
  val config = LocalGlassDesignConfig.current
  val shimmerShift =
    if (!config.reduceMotion) {
      val transition = rememberInfiniteTransition(label = "shimmer")
      val progress by
        transition.animateFloat(
          initialValue = -300f,
          targetValue = 900f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(1200, easing = LinearEasing),
              repeatMode = RepeatMode.Restart,
            ),
          label = "shimmer_x",
        )
      progress
    } else {
      0f
    }

  Box(
    modifier =
      modifier
        .height(height)
        .clip(RoundedCornerShape(cornerRadius))
        .background(
          brush =
            Brush.linearGradient(
              colors =
                listOf(
                  Color.White.copy(alpha = 0.45f),
                  Color.White.copy(alpha = 0.85f),
                  Color.White.copy(alpha = 0.45f),
                ),
              start = Offset(shimmerShift, 0f),
              end = Offset(shimmerShift + 260f, 180f),
            )
        )
  )
}
