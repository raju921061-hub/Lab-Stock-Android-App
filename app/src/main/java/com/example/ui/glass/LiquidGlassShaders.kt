package com.example.ui.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer

/**
 * AGSL (Android Graphics Shading Language) RuntimeShader effects for API 33+ (Android 13+).
 * Implements rounded-box SDF meniscus curvature (TORIC), subtle gel-press bulge,
 * and 3-channel RGB chromatic dispersion along curved pill boundaries.
 */
object LiquidGlassShaders {

  private const val LIQUID_LENS_AGSL = """
    uniform shader content;
    uniform float2 iResolution;
    uniform float4 pillBounds;
    uniform float cornerRadius;
    uniform float refractionStrength;
    uniform float dispersionStrength;
    uniform float pressProgress;
    uniform float isDarkMode;

    float sdRoundedBox(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + float2(r);
        return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
    }

    float2 calcNormal(float2 p, float2 halfSize, float r) {
        float eps = 1.5;
        float dx = sdRoundedBox(p + float2(eps, 0.0), halfSize, r) - sdRoundedBox(p - float2(eps, 0.0), halfSize, r);
        float dy = sdRoundedBox(p + float2(0.0, eps), halfSize, r) - sdRoundedBox(p - float2(0.0, eps), halfSize, r);
        float2 n = float2(dx, dy);
        float len = length(n);
        return len > 0.0001 ? n / len : float2(0.0, 0.0);
    }

    half4 sampleClamped(float2 uv) {
        float2 clamped = clamp(uv, float2(0.5), max(iResolution - float2(0.5), float2(1.0)));
        return content.eval(clamped);
    }

    half4 main(float2 fragCoord) {
        float2 center = float2((pillBounds.x + pillBounds.z) * 0.5, (pillBounds.y + pillBounds.w) * 0.5);
        float2 halfSize = max(float2((pillBounds.z - pillBounds.x) * 0.5, (pillBounds.w - pillBounds.y) * 0.5), float2(2.0));
        float r = min(cornerRadius, min(halfSize.x, halfSize.y));

        float2 localP = fragCoord - center;
        float dist = sdRoundedBox(localP, halfSize, r);

        if (dist > 1.0) {
            return sampleClamped(fragCoord);
        }

        float rimThickness = max(min(halfSize.x, halfSize.y) * 0.52, 8.0);
        float u = clamp(1.0 - (-dist / rimThickness), 0.0, 1.0);
        // TORIC meniscus curve: 1 - sqrt(1 - u*u)
        float toric = 1.0 - sqrt(max(1.0 - u * u, 0.0001));
        float2 normal = calcNormal(localP, halfSize, r);

        float maxDisp = refractionStrength * (1.0 + pressProgress * 0.45);
        float2 baseOffset = -normal * (toric * maxDisp);
        // Subtle lens magnification inside the liquid droplet
        float2 zoomOffset = -localP * (0.045 + pressProgress * 0.035) * (1.0 - toric * 0.5);
        float2 refractedUv = fragCoord + baseOffset + zoomOffset;

        half4 col;
        if (dispersionStrength > 0.01 && u > 0.38) {
            float d = dispersionStrength * toric * 2.2;
            half4 rCh = sampleClamped(refractedUv + normal * d);
            half4 gCh = sampleClamped(refractedUv);
            half4 bCh = sampleClamped(refractedUv - normal * d);
            col = half4(rCh.r, gCh.g, bCh.b, max(max(rCh.a, gCh.a), bCh.a));
        } else {
            col = sampleClamped(refractedUv);
        }

        // Top-left Fresnel gloss & rim highlight
        float fresnel = pow(u, 2.2);
        float topLight = clamp(0.5 - (localP.y / max(halfSize.y, 1.0)) * 0.6, 0.0, 1.0);
        float glossStrength = mix(0.18, 0.28, isDarkMode);
        half3 rimTint = mix(half3(1.0, 1.0, 1.0), half3(0.45, 0.92, 1.0), fresnel * 0.55);
        col.rgb = clamp(col.rgb + rimTint * (fresnel * topLight * glossStrength), 0.0, 1.0);
        return col;
    }
  """

  @RequiresApi(Build.VERSION_CODES.TIRAMISU)
  fun createLiquidLensShader(): RuntimeShader = RuntimeShader(LIQUID_LENS_AGSL)
}

/**
 * Applies real-time AGSL liquid meniscus refraction + RGB dispersion to an active nav capsule or
 * hero lens element on API 33+ when [tier] == [ResolvedGlassTier.HIGH_AGSL].
 * Recreates the RenderEffect cleanly when uniforms animate so HWUI RenderNodes never freeze.
 */
@Composable
fun Modifier.liquidLensRefraction(
  tier: ResolvedGlassTier,
  pillLeftPx: Float,
  pillTopPx: Float,
  pillRightPx: Float,
  pillBottomPx: Float,
  cornerRadiusPx: Float,
  isDarkMode: Boolean,
  pressProgress: Float = 0f,
  refractionStrength: Float = 9f,
  dispersionStrength: Float = 1.15f,
): Modifier {
  if (tier != ResolvedGlassTier.HIGH_AGSL || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
    return this
  }
  val shader = remember { LiquidGlassShaders.createLiquidLensShader() }
  return this.graphicsLayer {
    val w = size.width
    val h = size.height
    if (w > 4f && h > 4f && pillRightPx > pillLeftPx && pillBottomPx > pillTopPx) {
      shader.setFloatUniform("iResolution", w, h)
      shader.setFloatUniform("pillBounds", pillLeftPx, pillTopPx, pillRightPx, pillBottomPx)
      shader.setFloatUniform("cornerRadius", cornerRadiusPx)
      shader.setFloatUniform("refractionStrength", refractionStrength)
      shader.setFloatUniform("dispersionStrength", dispersionStrength)
      shader.setFloatUniform("pressProgress", pressProgress)
      shader.setFloatUniform("isDarkMode", if (isDarkMode) 1f else 0f)
      renderEffect =
        RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }
  }
}
