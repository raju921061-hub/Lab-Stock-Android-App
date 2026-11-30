package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.LightAuroraPalette
import com.example.ui.theme.LocalGlassDesignConfig
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AuroraBackground(
  modifier: Modifier = Modifier,
  touchFocalOffset: Offset = Offset.Zero,
) {
  val glassConfig = LocalGlassDesignConfig.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var isResumed by remember {
    mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> isResumed = true
        Lifecycle.Event.ON_PAUSE,
        Lifecycle.Event.ON_STOP -> isResumed = false
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val shouldAnimate = !glassConfig.reduceMotion && !glassConfig.highContrast && isResumed

  val phase =
    if (shouldAnimate) {
      val transition = rememberInfiniteTransition(label = "aurora_drift")
      val animatedPhase by
        transition.animateFloat(
          initialValue = 0f,
          targetValue = (2f * Math.PI).toFloat(),
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 24000, easing = LinearEasing),
              repeatMode = RepeatMode.Restart,
            ),
          label = "aurora_phase",
        )
      animatedPhase
    } else {
      0.7f
    }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(brush = LightAuroraPalette.CanvasBackdropGradient)
  ) {
    if (!glassConfig.highContrast) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val touchShiftX = (touchFocalOffset.x * 0.03f).coerceIn(-24f, 24f)
        val touchShiftY = (touchFocalOffset.y * 0.03f).coerceIn(-24f, 24f)

        // Ice blue top-left aurora glow behind top search bar
        val c1 =
          Offset(
            x = w * (0.22f + 0.07f * cos(phase)) + touchShiftX,
            y = h * (0.12f + 0.05f * sin(phase)) + touchShiftY,
          )
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(LightAuroraPalette.AuroraIceBlue.copy(alpha = 0.92f), Color.Transparent),
              center = c1,
              radius = w * 0.78f,
            ),
          radius = w * 0.78f,
          center = c1,
        )

        // Soft lavender upper-right aurora glow
        val c2 =
          Offset(
            x = w * (0.84f + 0.05f * sin(phase + 1.2f)) - touchShiftX,
            y = h * (0.20f + 0.06f * cos(phase + 0.8f)) + touchShiftY,
          )
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(LightAuroraPalette.AuroraLavender.copy(alpha = 0.88f), Color.Transparent),
              center = c2,
              radius = w * 0.72f,
            ),
          radius = w * 0.72f,
          center = c2,
        )

        // Subtle mint mid-left glow
        val c3 =
          Offset(
            x = w * (0.26f + 0.06f * sin(phase + 2.4f)),
            y = h * (0.58f + 0.05f * cos(phase + 1.9f)),
          )
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(LightAuroraPalette.AuroraMint.copy(alpha = 0.82f), Color.Transparent),
              center = c3,
              radius = w * 0.68f,
            ),
          radius = w * 0.68f,
          center = c3,
        )

        // Warm peach & lavender lower glow behind floating bottom capsule
        val c4 =
          Offset(
            x = w * (0.76f + 0.06f * cos(phase + 3.1f)),
            y = h * (0.86f + 0.04f * sin(phase + 2.7f)),
          )
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(LightAuroraPalette.AuroraWarmPeach.copy(alpha = 0.78f), Color.Transparent),
              center = c4,
              radius = w * 0.72f,
            ),
          radius = w * 0.72f,
          center = c4,
        )
      }
    }
  }
}
