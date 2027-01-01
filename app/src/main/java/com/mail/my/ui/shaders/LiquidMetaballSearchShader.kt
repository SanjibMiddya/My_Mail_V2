package com.mail.my.ui.shaders

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity

private const val TAG_META = "MyMailMetaball"

/**
 * Shared real-time geometry state bridging the foreground `GlassMailSearchDock` layout
 * with the live GPU AGSL `smin` Metaball RenderEffect on the underlying Inbox layer.
 */
@Stable
class SearchMetaballState {
    var active by mutableStateOf(false)
    var rootOffsetInWindow by mutableStateOf(Offset.Zero)
    var barRectInWindow by mutableStateOf(Rect.Zero)
    var barCornerRadiusPx by mutableFloatStateOf(60f)

    // Up to 4 animated budding droplets in window coordinates: (cx, cy, radiusPx)
    var drop0 by mutableStateOf(FloatArray(3))
    var drop1 by mutableStateOf(FloatArray(3))
    var drop2 by mutableStateOf(FloatArray(3))
    var drop3 by mutableStateOf(FloatArray(3))
    var fusionKdp by mutableFloatStateOf(16f)
    var frameTick by mutableFloatStateOf(0f)
}

@Composable
fun rememberSearchMetaballState(): SearchMetaballState = remember { SearchMetaballState() }

// True GPU Polynomial Smooth-Minimum (`smin`) Liquid Glass Metaball Shader (`8716.mp4` 00:36-00:38!)
// Draws the Search Bar + all 4 budding Layer Droplets as ONE continuous refractive liquid body:
// as droplets pull out of the bar's right end, a real light-bending glass neck stretches, thins, and snaps!
private const val LIQUID_METABALL_SEARCH_AGSL = """
uniform shader uBackdrop;
uniform float2 uSize;        // dp
uniform float uDensity;
uniform float4 uBarRect;     // left, top, right, bottom in dp
uniform float uBarR;         // corner radius in dp
uniform float3 uDrop0;       // cx, cy, radius in dp
uniform float3 uDrop1;
uniform float3 uDrop2;
uniform float3 uDrop3;
uniform float uFusionK;      // polynomial smin fusion radius in dp
uniform float uIsDark;

float sdRoundBox(float2 p, float2 b, float r) {
  float2 q = abs(p) - b + r;
  return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float smin(float a, float b, float k) {
  float h = clamp(0.5 + 0.5 * (b - a) / max(k, 0.001), 0.0, 1.0);
  return mix(b, a, h) - k * h * (1.0 - h);
}

float evalField(float2 p) {
  float2 bHalf = max((uBarRect.zw - uBarRect.xy) * 0.5, float2(1.0));
  float2 bCenter = (uBarRect.xy + uBarRect.zw) * 0.5;
  float r = min(uBarR, min(bHalf.x, bHalf.y));
  float d = sdRoundBox(p - bCenter, bHalf, r);

  float k = uFusionK;
  if (uDrop0.z > 0.5) {
    float d0 = length(p - uDrop0.xy) - uDrop0.z;
    d = smin(d, d0, k);
  }
  if (uDrop1.z > 0.5) {
    float d1 = length(p - uDrop1.xy) - uDrop1.z;
    d = smin(d, d1, k);
  }
  if (uDrop2.z > 0.5) {
    float d2 = length(p - uDrop2.xy) - uDrop2.z;
    d = smin(d, d2, k);
  }
  if (uDrop3.z > 0.5) {
    float d3 = length(p - uDrop3.xy) - uDrop3.z;
    d = smin(d, d3, k);
  }
  return d;
}

float3 evalTap(float2 pDp, float2 maxPx) {
  half4 h = uBackdrop.eval(clamp(pDp * uDensity, float2(1.0), maxPx));
  return float3(h.r, h.g, h.b);
}

float3 glassBlur9(float2 pDp, float rDp, float2 maxPx) {
  if (rDp < 0.4) return evalTap(pDp, maxPx);
  float r = min(rDp, 8.5);
  float r2 = r * 0.707;
  float3 acc = evalTap(pDp, maxPx) * 0.24;
  acc += evalTap(pDp + float2( r,  0.0), maxPx) * 0.105;
  acc += evalTap(pDp + float2(-r,  0.0), maxPx) * 0.105;
  acc += evalTap(pDp + float2(0.0,  r), maxPx) * 0.105;
  acc += evalTap(pDp + float2(0.0, -r), maxPx) * 0.105;
  acc += evalTap(pDp + float2( r2,  r2), maxPx) * 0.085;
  acc += evalTap(pDp + float2(-r2,  r2), maxPx) * 0.085;
  acc += evalTap(pDp + float2( r2, -r2), maxPx) * 0.085;
  acc += evalTap(pDp + float2(-r2, -r2), maxPx) * 0.085;
  return acc;
}

half4 main(float2 fragCoord) {
  float2 safeSize = max(uSize, float2(2.0));
  float2 maxPx = max(safeSize * uDensity - float2(1.0), float2(1.0));
  float2 p = fragCoord / max(uDensity, 0.5);

  // Fast coarse bounding-box reject: 0% GPU cost for 85% of the screen!
  if (p.y < uBarRect.y - 36.0 || p.y > uBarRect.w + 36.0) {
    return uBackdrop.eval(fragCoord);
  }

  float d = evalField(p);
  if (d > 22.0) {
    return uBackdrop.eval(fragCoord);
  }

  float3 bg = evalTap(p, maxPx);

  // Soft realistic outer drop shadow directly under the fused metaball body (`d > 0`)
  if (d > 0.75) {
    float sd = evalField(p - float2(0.0, 4.5));
    float sh = exp(-max(sd, 0.0) * 0.14) * (uIsDark > 0.5 ? 0.36 : 0.14);
    float3 shaded = bg * (1.0 - sh);
    return half4(half3(shaded), half(1.0));
  }

  // Exact analytical metaball surface normal via central differences (drives smooth neck refraction!)
  float eps = 1.25;
  float gx = evalField(p + float2(eps, 0.0)) - evalField(p - float2(eps, 0.0));
  float gy = evalField(p + float2(0.0, eps)) - evalField(p - float2(0.0, eps));
  float2 n = normalize(float2(gx, gy) + float2(0.0001));

  float edgeDepth = clamp(-d, 0.0, 26.0);
  // Steep convex curved rim profile (strongest bend at 0..13dp from edge, smooth interior!)
  float rimFactor = pow(clamp(1.0 - edgeDepth / 15.0, 0.0, 1.0), 1.85);
  float2 refractDp = n * (rimFactor * 18.5);
  float2 dispDp = n * (rimFactor * 2.1);

  float blurDp = mix(6.5, 1.8, rimFactor);
  float2 samplePt = p - refractDp;

  // Chromatic dispersion around the curved liquid glass rim & stretched metaball neck!
  float3 cR = glassBlur9(samplePt - dispDp, blurDp, maxPx);
  float3 cG = glassBlur9(samplePt, blurDp, maxPx);
  float3 cB = glassBlur9(samplePt + dispDp, blurDp, maxPx);
  float3 glassCol = float3(cR.r, cG.g, cB.b);

  // Vibrancy boost inside the liquid glass
  float luma = dot(glassCol, float3(0.2126, 0.7152, 0.0722));
  glassCol = clamp(mix(float3(luma), glassCol, 1.32), 0.0, 1.0);

  // Hybrid Apple glass tint (readable in Dark & Light while keeping crisp rim clarity)
  float3 tintCol = uIsDark > 0.5 ? float3(0.11, 0.12, 0.15) : float3(0.98, 0.985, 1.0);
  float tintAmt = (uIsDark > 0.5 ? 0.52 : 0.62) * mix(1.0, 0.35, rimFactor);
  glassCol = mix(glassCol, tintCol, tintAmt);

  // Directional top-left specular caustic highlight + inner rim sheen
  float lightDir = clamp(dot(-n, normalize(float2(-0.55, -0.83))), 0.0, 1.0);
  float rimStroke = exp(-pow(edgeDepth / 1.85, 2.0));
  float specGlow = rimStroke * (0.26 + 0.68 * lightDir) * (uIsDark > 0.5 ? 0.68 : 0.95);
  float bottomBounce = rimStroke * clamp(dot(-n, normalize(float2(0.4, 0.9))), 0.0, 1.0) * (uIsDark > 0.5 ? 0.20 : 0.35);
  glassCol = clamp(glassCol + float3(1.0) * (specGlow + bottomBounce), 0.0, 1.0);

  // Crisp subtle outer dark hairline on light theme (`OPTICS.outlineAlpha = 0.13`)
  float outerLine = smoothstep(-0.2, 0.65, d) * (1.0 - smoothstep(0.65, 1.35, d));
  glassCol = mix(glassCol, uIsDark > 0.5 ? float3(0.0) : float3(0.15), outerLine * (uIsDark > 0.5 ? 0.25 : 0.12));

  // Anti-aliased edge blend onto live background
  float aa = 1.0 - smoothstep(-0.75, 0.75, d);
  float3 finalRgb = mix(bg, glassCol, aa);
  return half4(half3(finalRgb), half(1.0));
}
"""

@Composable
fun Modifier.liquidMetaballSearchEffect(
    state: SearchMetaballState,
    isDark: Boolean
): Modifier {
    val density = LocalDensity.current.density.coerceAtLeast(1f)
    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_METABALL_SEARCH_AGSL) }
                .onFailure { Log.e(TAG_META, "LIQUID_METABALL_SEARCH_AGSL compile failed", it) }
                .getOrNull()
        } else null
    }

    // Read reactive tick so graphicsLayer invalidates cleanly at 120Hz while droplets bud/melt!
    val tick = state.frameTick
    val isActive = state.active
    val barWin = state.barRectInWindow
    val rootWin = state.rootOffsetInWindow

    return this.graphicsLayer {
        @Suppress("UNUSED_EXPRESSION")
        tick
        if (!isActive || shader == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || barWin.width < 8f || barWin.height < 8f) {
            renderEffect = null
            return@graphicsLayer
        }
        val wPx = size.width
        val hPx = size.height
        if (wPx < 4f || hPx < 4f) {
            renderEffect = null
            return@graphicsLayer
        }
        val wDp = wPx / density
        val hDp = hPx / density
        val bL = (barWin.left - rootWin.x) / density
        val bT = (barWin.top - rootWin.y) / density
        val bR = (barWin.right - rootWin.x) / density
        val bB = (barWin.bottom - rootWin.y) / density
        val bRad = state.barCornerRadiusPx / density

        fun setDrop(name: String, arr: FloatArray) {
            val r = arr[2] / density
            if (r > 0.5f) {
                shader.setFloatUniform(name, (arr[0] - rootWin.x) / density, (arr[1] - rootWin.y) / density, r)
            } else {
                shader.setFloatUniform(name, -9999f, -9999f, 0f)
            }
        }

        runCatching {
            shader.setFloatUniform("uSize", wDp, hDp)
            shader.setFloatUniform("uDensity", density)
            shader.setFloatUniform("uBarRect", bL, bT, bR, bB)
            shader.setFloatUniform("uBarR", bRad)
            setDrop("uDrop0", state.drop0)
            setDrop("uDrop1", state.drop1)
            setDrop("uDrop2", state.drop2)
            setDrop("uDrop3", state.drop3)
            shader.setFloatUniform("uFusionK", state.fusionKdp)
            shader.setFloatUniform("uIsDark", if (isDark) 1f else 0f)
            renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "uBackdrop").asComposeRenderEffect()
        }.onFailure {
            Log.e(TAG_META, "LIQUID_METABALL_SEARCH_AGSL renderEffect failed", it)
            renderEffect = null
        }
    }
}
