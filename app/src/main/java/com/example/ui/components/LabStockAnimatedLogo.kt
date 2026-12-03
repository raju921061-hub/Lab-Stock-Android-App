package com.example.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SMOKED_GLASS_AGSL_SHADER = """
uniform float2 uResolution;
uniform float uShimmer;
half4 main(float2 fragCoord) {
  float2 uv = fragCoord / max(uResolution, float2(1.0));
  float diag = (uv.x * 0.72 + uv.y * 0.45) - uShimmer;
  float band = exp(-diag * diag * 28.0) * 0.22;
  float amberEdge = smoothstep(0.58, 0.98, uv.x) * (1.0 - abs(uv.y - 0.45) * 2.1) * 0.16;
  return half4(half3(0.95 + amberEdge * 0.4, 0.96, 1.0) * band + half3(0.85, 0.56, 0.32) * max(amberEdge, 0.0), band + max(amberEdge, 0.0) * 0.65);
}
"""

/**
 * Animated layered smoked-glass LabStock brand emblem matching the 3-plate obsidian icon:
 * back matte slate tab, middle frosted silver plate, and front smoked tilted glass shield
 * with white specular rim + diagonal internal bloom + warm amber edge glint.
 */
@Composable
fun LabStockAnimatedLogo(
  modifier: Modifier = Modifier,
  contentDescription: String? = null,
  showSquircleFrame: Boolean = true,
  animateEntrance: Boolean = true,
  interactive: Boolean = true,
  reduceMotion: Boolean = false,
  onClick: (() -> Unit)? = null,
) {
  val haptics = LocalHapticFeedback.current
  var isPressed by remember { mutableStateOf(false) }

  val plate1Progress = remember { Animatable(if (!animateEntrance || reduceMotion) 1f else 0f) }
  val plate2Progress = remember { Animatable(if (!animateEntrance || reduceMotion) 1f else 0f) }
  val plate3Progress = remember { Animatable(if (!animateEntrance || reduceMotion) 1f else 0f) }

  LaunchedEffect(animateEntrance, reduceMotion) {
    if (!animateEntrance || reduceMotion) {
      plate1Progress.snapTo(1f)
      plate2Progress.snapTo(1f)
      plate3Progress.snapTo(1f)
    } else {
      plate1Progress.snapTo(0f)
      plate2Progress.snapTo(0f)
      plate3Progress.snapTo(0f)
      launch {
        plate1Progress.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
      }
      launch {
        delay(70)
        plate2Progress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
      }
      launch {
        delay(140)
        plate3Progress.animateTo(1f, tween(460, easing = FastOutSlowInEasing))
      }
    }
  }

  val shimmerPhase =
    if (!reduceMotion) {
      val infinite = rememberInfiniteTransition(label = "logo_rim_shimmer")
      val phase by
        infinite.animateFloat(
          initialValue = -0.35f,
          targetValue = 1.45f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 4200, easing = LinearEasing),
              repeatMode = RepeatMode.Restart,
            ),
          label = "shimmer_phase",
        )
      phase
    } else {
      0.35f
    }

  val pressScale by
    animateFloatAsState(
      targetValue = if (isPressed && interactive) 0.93f else 1f,
      animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
      label = "logo_scale",
    )
  val pressTiltY by
    animateFloatAsState(
      targetValue = if (isPressed && interactive && !reduceMotion) -10f else 0f,
      animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
      label = "logo_tilt",
    )

  val agslShader =
    remember {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        runCatching { RuntimeShader(SMOKED_GLASS_AGSL_SHADER) }.getOrNull()
      } else null
    }

  val semanticsMod =
    if (!contentDescription.isNullOrBlank()) {
      Modifier.semantics {
        this.contentDescription = contentDescription
        if (onClick != null) role = Role.Button
      }
    } else Modifier

  val pointerMod =
    if (interactive || onClick != null) {
      Modifier.pointerInput(interactive, onClick) {
        detectTapGestures(
          onPress = {
            isPressed = true
            if (interactive) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            tryAwaitRelease()
            isPressed = false
          },
          onTap = { onClick?.invoke() },
        )
      }
    } else Modifier

  Box(
    modifier =
      modifier
        .then(semanticsMod)
        .then(pointerMod)
        .graphicsLayer {
          scaleX = pressScale
          scaleY = pressScale
          rotationY = pressTiltY
          cameraDistance = 12f * density
        }
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val s = minOf(w, h)
      val ox = (w - s) * 0.5f
      val oy = (h - s) * 0.5f
      val unit = s / 100f

      if (showSquircleFrame) {
        val corner = 23f * unit
        drawRoundRect(
          brush =
            Brush.radialGradient(
              colors = listOf(Color(0xFF1E2128), Color(0xFF121419), Color(0xFF0B0C10)),
              center = Offset(ox + s * 0.5f, oy + s * 0.44f),
              radius = s * 0.72f,
            ),
          topLeft = Offset(ox, oy),
          size = Size(s, s),
          cornerRadius = CornerRadius(corner, corner),
        )
        drawRoundRect(
          brush =
            Brush.linearGradient(
              colors =
                listOf(
                  Color.White.copy(alpha = 0.22f),
                  Color(0xFF3A3F4B).copy(alpha = 0.45f),
                  Color.White.copy(alpha = 0.08f),
                ),
              start = Offset(ox, oy),
              end = Offset(ox + s, oy + s),
            ),
          topLeft = Offset(ox + 0.8f * unit, oy + 0.8f * unit),
          size = Size(s - 1.6f * unit, s - 1.6f * unit),
          cornerRadius = CornerRadius(corner - 0.8f * unit, corner - 0.8f * unit),
          style = Stroke(width = 1.4f * unit),
        )
      }

      // Plate 1: Back matte slate tab
      val p1 = plate1Progress.value
      if (p1 > 0.01f) {
        val dx1 = (1f - p1) * -10f * unit
        withTransform({ translate(left = ox + dx1, top = oy) }) {
          val path1 =
            Path().apply {
              moveTo(26f * unit, 42f * unit)
              cubicTo(26f * unit, 38.5f * unit, 28.5f * unit, 36f * unit, 32f * unit, 36f * unit)
              lineTo(43f * unit, 36f * unit)
              lineTo(43f * unit, 64f * unit)
              lineTo(32f * unit, 64f * unit)
              cubicTo(28.5f * unit, 64f * unit, 26f * unit, 61.5f * unit, 26f * unit, 58f * unit)
              close()
            }
          drawPath(
            path = path1,
            brush =
              Brush.linearGradient(
                colors =
                  listOf(
                    Color(0xFF8C9099).copy(alpha = p1),
                    Color(0xFF656870).copy(alpha = p1),
                  ),
                start = Offset(26f * unit, 36f * unit),
                end = Offset(42f * unit, 64f * unit),
              ),
          )
        }
      }

      // Plate 2: Middle frosted silver plate
      val p2 = plate2Progress.value
      if (p2 > 0.01f) {
        val dx2 = (1f - p2) * -7f * unit
        withTransform({ translate(left = ox + dx2, top = oy) }) {
          val path2 =
            Path().apply {
              moveTo(36.5f * unit, 33f * unit)
              cubicTo(36.5f * unit, 29f * unit, 39.5f * unit, 26f * unit, 43.5f * unit, 26f * unit)
              lineTo(54.5f * unit, 26f * unit)
              lineTo(54.5f * unit, 74f * unit)
              lineTo(43.5f * unit, 74f * unit)
              cubicTo(39.5f * unit, 74f * unit, 36.5f * unit, 71f * unit, 36.5f * unit, 67f * unit)
              close()
            }
          drawPath(
            path = path2,
            brush =
              Brush.linearGradient(
                colors =
                  listOf(
                    Color(0xFFF3F5F8).copy(alpha = p2),
                    Color(0xFFDCE0E6).copy(alpha = p2),
                    Color(0xFFBFC4CD).copy(alpha = p2),
                  ),
                start = Offset(36.5f * unit, 26f * unit),
                end = Offset(52f * unit, 74f * unit),
              ),
          )
        }
      }

      // Plate 3: Front smoked tilted glass shield
      val p3 = plate3Progress.value
      if (p3 > 0.01f) {
        val dx3 = (1f - p3) * 8f * unit
        withTransform({ translate(left = ox + dx3, top = oy) }) {
          val shieldPath =
            Path().apply {
              moveTo(47f * unit, 25f * unit)
              cubicTo(47f * unit, 20.5f * unit, 50.8f * unit, 18f * unit, 55.2f * unit, 19.4f * unit)
              lineTo(71.5f * unit, 24.5f * unit)
              cubicTo(74.8f * unit, 25.5f * unit, 77f * unit, 28.4f * unit, 77f * unit, 31.8f * unit)
              lineTo(77f * unit, 68.2f * unit)
              cubicTo(77f * unit, 71.6f * unit, 74.8f * unit, 74.5f * unit, 71.5f * unit, 75.5f * unit)
              lineTo(55.2f * unit, 80.6f * unit)
              cubicTo(50.8f * unit, 82f * unit, 47f * unit, 79.5f * unit, 47f * unit, 75f * unit)
              close()
            }

          drawPath(
            path = shieldPath,
            brush =
              Brush.linearGradient(
                colors =
                  listOf(
                    Color(0xFF232730).copy(alpha = p3),
                    Color(0xFF15181F).copy(alpha = p3),
                    Color(0xFF0E1014).copy(alpha = p3),
                  ),
                start = Offset(47f * unit, 20f * unit),
                end = Offset(77f * unit, 76f * unit),
              ),
          )

          // Center-left frosted diagonal bloom inside smoked glass
          val bloomPath =
            Path().apply {
              moveTo(47.6f * unit, 26.5f * unit)
              cubicTo(47.6f * unit, 23.6f * unit, 49.8f * unit, 22f * unit, 52.2f * unit, 24f * unit)
              lineTo(65.6f * unit, 40.5f * unit)
              cubicTo(68.8f * unit, 44.8f * unit, 68.8f * unit, 55.2f * unit, 65.6f * unit, 59.5f * unit)
              lineTo(52.2f * unit, 76f * unit)
              cubicTo(49.8f * unit, 78f * unit, 47.6f * unit, 76.4f * unit, 47.6f * unit, 73.5f * unit)
              close()
            }
          drawPath(
            path = bloomPath,
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    Color(0xF0F4F6FA).copy(alpha = 0.94f * p3),
                    Color(0xB8CBD0D9).copy(alpha = 0.72f * p3),
                    Color(0x0015181F),
                  ),
                center = Offset(51.5f * unit, 50f * unit),
                radius = 27f * unit,
              ),
          )

          // Warm amber optical edge glint on upper-right facet
          drawCircle(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    Color(0xB8E09E62).copy(alpha = 0.72f * p3),
                    Color(0x45C47F44).copy(alpha = 0.28f * p3),
                    Color.Transparent,
                  ),
                center = Offset(75.8f * unit, 44.5f * unit),
                radius = 10.5f * unit,
              ),
            radius = 10.5f * unit,
            center = Offset(75.8f * unit, 44.5f * unit),
          )

          // API 33+ AGSL shader shimmer overlay clipped cleanly to front shield, or gradient fallback
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslShader != null && !reduceMotion) {
            agslShader.setFloatUniform("uResolution", s, s)
            agslShader.setFloatUniform("uShimmer", shimmerPhase)
            drawPath(path = shieldPath, brush = ShaderBrush(agslShader), alpha = p3)
          }

          // Specular perimeter rim highlight
          val rimShift = if (reduceMotion) 0.35f else ((shimmerPhase + 0.35f) / 1.8f).coerceIn(0f, 1f)
          drawPath(
            path = shieldPath,
            brush =
              Brush.linearGradient(
                colors =
                  listOf(
                    Color.White.copy(alpha = (0.85f + 0.15f * rimShift) * p3),
                    Color(0xFF94A3B8).copy(alpha = 0.28f * p3),
                    Color.White.copy(alpha = (0.55f + 0.35f * (1f - rimShift)) * p3),
                  ),
                start = Offset(47f * unit, 20f * unit),
                end = Offset(77f * unit, 76f * unit),
              ),
            style = Stroke(width = 1.45f * unit, cap = StrokeCap.Round),
          )
        }
      }
    }
  }
}
