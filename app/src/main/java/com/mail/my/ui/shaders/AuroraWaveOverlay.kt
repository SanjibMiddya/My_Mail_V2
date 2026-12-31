package com.mail.my.ui.shaders

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.mail.my.data.settings.AuroraPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAG_WAVE = "MyMailWave"

enum class DistortionWaveType(val id: String, val displayName: String) {
    RING("center", "Ring Wave"),
    VERTICAL("vertical", "Vertical"),
    HORIZONTAL("horizontal", "Horizontal")
}

// 1. Authentic `liquid-glass-main` (`glass-gather.ts`) Gravity Lean / Pull AGSL Shader
// Pulls all content & text smoothly INWARD toward the slider's right end as the thumb is dragged!
private const val PAGE_GATHER_AGSL = """
uniform shader uBackdrop;
uniform float2 uSize;     // dp
uniform float uDensity;
uniform float2 uOrigin;   // focal pull point in dp (slider right end)
uniform float uGather;    // 0..1.4 inward gravity pull
uniform float uHaze;      // 0..1.0 subtle softening ring around origin

float3 evalTap(float2 pDp, float2 maxPx) {
  half4 h = uBackdrop.eval(clamp(pDp * uDensity, float2(1.0), maxPx));
  return float3(h.r, h.g, h.b);
}

float3 softBlur9(float2 pDp, float rDp, float2 maxPx) {
  if (rDp < 0.35) return evalTap(pDp, maxPx);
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

  float2 d = p - uOrigin;
  float dist = length(d);
  float span = max(min(safeSize.x, safeSize.y), 320.0);

  // Pull every pixel INWARD toward uOrigin (reading further out along d pulls the visual page toward uOrigin!)
  float near = exp(-dist / (0.72 * span));
  float2 move = d * (uGather * 0.24 * near);
  float blurR = uHaze * 7.5 * near * near * smoothstep(32.0, 140.0, dist);

  if (length(move) < 0.08 && blurR < 0.35) {
    return uBackdrop.eval(fragCoord);
  }
  float3 col = softBlur9(p + move, blurR, maxPx);
  return half4(half3(col), half(1.0));
}
"""

// 2. True Radial Circular Wave Reveal AGSL Shader (Welcome -> Inbox)
// Inside ring (d < 0): returns transparent (0.0) so live Inbox underneath shines through cleanly!
// At frontier (d ~ 0): smooth convex glass bulge + 9-tap progressive blur + vivid OKLab color ribbon (ZERO triple-text ghosting!)
private const val WELCOME_REVEAL_AGSL = """
uniform shader uBackdrop;
uniform float2 uSize;      // dp
uniform float uDensity;
uniform float4 uFront;     // ox, oy, radius, energy (dp)
uniform float4 uWaveMeta;  // timeSec, glow, isLight, unused
uniform float3 uC0;
uniform float3 uC1;
uniform float3 uC2;
uniform float3 uC3;

const float PI = 3.14159265;

float3 samplePal(float t) {
  float x = fract(t) * 4.0;
  int i = int(clamp(floor(x), 0.0, 3.0));
  float f = fract(x);
  f = f * f * (3.0 - 2.0 * f);
  if (i == 0) return mix(uC0, uC1, f);
  if (i == 1) return mix(uC1, uC2, f);
  if (i == 2) return mix(uC2, uC3, f);
  return mix(uC3, uC0, f);
}

float3 evalTap(float2 pDp, float2 maxPx) {
  half4 h = uBackdrop.eval(clamp(pDp * uDensity, float2(1.0), maxPx));
  return float3(h.r, h.g, h.b);
}

float3 softBlur9(float2 pDp, float rDp, float2 maxPx) {
  if (rDp < 0.35) return evalTap(pDp, maxPx);
  float r = min(rDp, 9.0);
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

  float2 raw = p - uFront.xy;
  float len = max(length(raw), 0.001);
  float2 n = raw / len;
  float angle = atan(raw.y, raw.x);
  float radius = uFront.z;
  float energy = uFront.w;
  float time = uWaveMeta.x;
  float glow = uWaveMeta.y;
  float isLight = uWaveMeta.z;

  // Organic breathing ripple along circular wave front
  float wobble = 11.0 * (0.62 * sin(2.0 * angle + time * 1.6) + 0.38 * sin(3.0 * angle - time * 2.1 + 1.4));
  float d = (len - radius) + wobble * energy;

  // Mask: 0.0 behind the wave (reveals live Inbox underneath!), 1.0 ahead of the wave (Welcome stays visible!)
  float welcomeMask = smoothstep(-26.0, 20.0, d);

  // Luminous color wave ribbon centered on the reveal frontier
  float ribbonA = 0.0;
  if (glow > 0.005 && d < 92.0 && d > -115.0) {
    if (d >= 0.0) {
      float k = 1.0 - d / 92.0;
      ribbonA = k * k * (3.0 - 2.0 * k);
    } else {
      float k = clamp(1.0 + d / 115.0, 0.0, 1.0);
      ribbonA = pow(k, 2.2);
    }
    ribbonA *= glow * (isLight > 0.5 ? 0.65 : 0.85);
  }

  // Completely behind wave -> pure transparent so live Inbox underneath shows at 100% crispness
  if (welcomeMask <= 0.002 && ribbonA <= 0.003) {
    return half4(0.0);
  }

  // Far ahead of wave -> untouched crisp Welcome pixels
  if (d > 110.0 && ribbonA <= 0.003) {
    return uBackdrop.eval(fragCoord);
  }

  // Gentle optical glass lens bend + smooth progressive blur (ZERO RGB triple-ghosting!)
  float u = d / 78.0;
  float lift = exp(-u * u);
  float2 bend = n * (energy * 16.0 * lift);
  float blurR = energy * 8.5 * lift;
  float3 welcomeCol = softBlur9(p - bend, blurR, maxPx);

  // Saturated OKLab-style color wave crest
  float flow = angle / (2.0 * PI) + time * 0.22 + d * 0.0025;
  float3 waveCol = samplePal(flow);
  float luma = dot(waveCol, float3(0.2126, 0.7152, 0.0722));
  waveCol = clamp(mix(float3(luma), waveCol, 1.48), 0.0, 1.0);
  float coreK = d / 20.0;
  float coreFlash = exp(-coreK * coreK) * (isLight > 0.5 ? 0.22 : 0.55);
  waveCol = clamp(mix(waveCol, float3(1.0), coreFlash), 0.0, 1.0);

  // Premultiplied alpha composite: wave ribbon over masked Welcome layer
  float outA = clamp(1.0 - (1.0 - welcomeMask) * (1.0 - ribbonA), 0.0, 1.0);
  float3 premulRgb = welcomeCol * welcomeMask * (1.0 - ribbonA) + waveCol * ribbonA;
  return half4(half3(premulRgb), half(outA));
}
"""

// 3. Clean Zero-Ghosting Distortion Wave Shader (`glass-wave-model.ts` authentic optics!)
// Ring wave has ZERO RGB text-splitting (aberration = 0.0) and smooth 9-tap progressive blur + gentle lens bulge!
private const val WAVE_DISTORTION_AGSL = """
uniform shader uBackdrop;
uniform float2 uSize;       // dp
uniform float uDensity;
uniform float4 uFront;      // ox, oy, radius, energy (dp)
uniform float4 uWaveMeta;   // mode(0=ring,1=vert,2=horiz), timeSec, glow, rim
uniform float3 uC0;
uniform float3 uC1;
uniform float3 uC2;
uniform float3 uC3;
uniform float uIsLight;

const float PI = 3.14159265;

float3 samplePal(float t) {
  float x = fract(t) * 4.0;
  int i = int(clamp(floor(x), 0.0, 3.0));
  float f = fract(x);
  f = f * f * (3.0 - 2.0 * f);
  if (i == 0) return mix(uC0, uC1, f);
  if (i == 1) return mix(uC1, uC2, f);
  if (i == 2) return mix(uC2, uC3, f);
  return mix(uC3, uC0, f);
}

float3 evalTap(float2 pDp, float2 maxPx) {
  half4 h = uBackdrop.eval(clamp(pDp * uDensity, float2(1.0), maxPx));
  return float3(h.r, h.g, h.b);
}

float3 softBlur9(float2 pDp, float rDp, float2 maxPx) {
  if (rDp < 0.35) return evalTap(pDp, maxPx);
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

  float mode = uWaveMeta.x;
  float time = uWaveMeta.y;
  float glow = uWaveMeta.z;
  float rimAmt = uWaveMeta.w;
  float radius = uFront.z;
  float energy = uFront.w;

  float2 raw = p - uFront.xy;
  float2 n = float2(0.0, -1.0);
  float d = 0.0;
  float angle = 0.0;

  if (mode < 0.5) {
    float len = max(length(raw), 0.001);
    n = raw / len;
    angle = atan(raw.y, raw.x);
    float wobble = 11.0 * (0.62 * sin(2.0 * angle + time * 1.4) + 0.38 * sin(3.0 * angle - time * 1.8 + 1.5));
    d = (len - radius) + wobble * energy;
  } else if (mode < 1.5) {
    float waveX = raw.x * 0.0065;
    float arch = (raw.x * raw.x) / max(safeSize.x * 1.9, 1.0);
    float wobble = 14.0 * (0.60 * sin(waveX + time * 1.6) + 0.40 * sin(waveX * 2.1 - time * 1.9 + 1.1));
    float distFromBottom = (safeSize.y - p.y) - arch * 0.35;
    d = (distFromBottom - radius) + wobble * energy;
    n = float2(0.0, -1.0);
    angle = raw.x / max(safeSize.x, 1.0) * PI;
  } else {
    float waveY = raw.y * 0.0065;
    float arch = (raw.y * raw.y) / max(safeSize.y * 2.2, 1.0);
    float wobble = 14.0 * (0.60 * sin(waveY + time * 1.6) + 0.40 * sin(waveY * 2.1 - time * 1.9 + 1.1));
    float distFromLeft = p.x - arch * 0.30;
    d = (distFromLeft - radius) + wobble * energy;
    n = float2(1.0, 0.0);
    angle = raw.y / max(safeSize.y, 1.0) * PI;
  }

  // Smooth optical glass lens bulge + progressive blur (NO text-duplicating RGB split!)
  float lensW = mode < 0.5 ? 76.0 : 108.0;
  float u = d / max(lensW * (d > 0.0 ? 0.85 : 1.4), 1.0);
  float lift = exp(-u * u);
  float amp = mode < 0.5 ? 14.5 : 18.0;
  float2 bend = n * (energy * amp * lift);
  float blurR = energy * (mode < 0.5 ? 7.5 : 9.5) * lift * (uIsLight > 0.5 ? 0.55 : 1.0);

  // Subtle luminous wave glow band
  float bandA = 0.0;
  float lead = mode < 0.5 ? 64.0 : 96.0;
  float tail = mode < 0.5 ? 135.0 : 190.0;
  if (glow > 0.005 && d < lead && d > -tail) {
    if (d >= 0.0) {
      float k = 1.0 - d / lead;
      bandA = k * k * (3.0 - 2.0 * k);
    } else {
      float base = clamp(1.0 + d / tail, 0.0, 1.0);
      bandA = pow(base, 2.4);
    }
    bandA *= glow * (uIsLight > 0.5 ? 0.52 : 0.72);
  }

  // Screen-edge rim shimmer trailing the wave
  float2 c = p - safeSize * 0.5;
  float2 q = abs(c) - (safeSize * 0.5 - 34.0);
  float edgeDist = min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - 34.0;
  float inset = max(-edgeDist, 0.0);
  float rimA = 0.0;
  if (rimAmt > 0.01 && inset < 44.0 && d < 28.0) {
    float hk = inset / 13.0;
    float reached = 1.0 - smoothstep(-50.0, 28.0, d);
    rimA = exp(-hk * hk) * reached * rimAmt * (uIsLight > 0.5 ? 0.55 : 0.80);
  }

  if (lift < 0.005 && bandA < 0.004 && rimA < 0.004) {
    return uBackdrop.eval(fragCoord);
  }

  float2 sDp = p - bend;
  float3 col;
  if (mode >= 0.5 && energy * lift > 0.15) {
    // Micro 1.5dp prism ONLY on sweeping vertical/horizontal waves (never duplicates text!)
    float2 microPrism = n * (1.5 * energy * lift);
    float3 cR = softBlur9(sDp - microPrism, blurR, maxPx);
    float3 cG = softBlur9(sDp, blurR, maxPx);
    float3 cB = softBlur9(sDp + microPrism, blurR, maxPx);
    col = float3(cR.r, cG.g, cB.b);
  } else {
    // Ring wave: pure crystal blur + optical bend (`aberration = 0.0`, exact website Ring wave!)
    col = softBlur9(sDp, blurR, maxPx);
  }

  float flow = angle / (2.0 * PI) + time * 0.18 + d * 0.002;
  float3 waveCol = samplePal(flow);
  float luma = dot(waveCol, float3(0.2126, 0.7152, 0.0722));
  waveCol = clamp(mix(float3(luma), waveCol, 1.45), 0.0, 1.0);
  float coreK = (d + 4.0) / 20.0;
  float coreFlash = exp(-coreK * coreK) * (uIsLight > 0.5 ? 0.18 : 0.45);
  waveCol = clamp(mix(waveCol, float3(1.0), coreFlash), 0.0, 1.0);

  float over = clamp(1.0 - (1.0 - bandA) * (1.0 - rimA), 0.0, 1.0);
  float3 outRgb = mix(col, waveCol, over * 0.78);
  return half4(half3(outRgb), half(1.0));
}
"""

// 4. 7-Lump OKLab Saturated Aurora Rim Shader (API 33+)
private const val AURORA_RIM_AGSL = """
uniform float2 uSize;
uniform float uDensity;
uniform float uTime;
uniform float uCorner;
uniform float uRimWidth;
uniform float uStrength;
uniform float uPulse;
uniform float uHairW;
uniform float uHairO;
uniform float uHairWhite;
uniform float uLight;
uniform float3 uPal0;
uniform float3 uPal1;
uniform float3 uPal2;
uniform float3 uPal3;
uniform float3 uPal4;
uniform float3 uPal5;
uniform float3 uPal6;
uniform float3 uLump0;
uniform float3 uLump1;
uniform float3 uLump2;
uniform float3 uLump3;
uniform float3 uLump4;
uniform float3 uLump5;
uniform float3 uLump6;

const float PI = 3.14159265;

float sdRoundBox(float2 p, float2 b, float r) {
  float2 q = abs(p) - b + r;
  return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float2 perimeterAt(float2 p, float2 halfSize, float r) {
  float ex = max(halfSize.x - r, 0.0);
  float ey = max(halfSize.y - r, 0.0);
  float arc = 0.5 * PI * r;
  float P = max(4.0 * (ex + ey + arc), 1.0);
  float ax = abs(p.x);
  float ay = abs(p.y);
  if (ax > ex && ay > ey) {
    float2 v = p - float2(p.x >= 0.0 ? ex : -ex, p.y >= 0.0 ? ey : -ey);
    float a = 0.0;
    float base = 0.0;
    if (p.x >= 0.0 && p.y < 0.0) { a = atan(v.x, max(-v.y, 0.0001)); base = ex; }
    else if (p.x >= 0.0) { a = atan(v.y, max(v.x, 0.0001)); base = ex + arc + 2.0 * ey; }
    else if (p.y >= 0.0) { a = atan(max(-v.x, 0.0001), max(v.y, 0.0001)); base = 3.0 * ex + 2.0 * arc + 2.0 * ey; }
    else { a = atan(max(-v.y, 0.0001), max(-v.x, 0.0001)); base = 3.0 * ex + 3.0 * arc + 4.0 * ey; }
    return float2(base + r * clamp(a, 0.0, 0.5 * PI), P);
  }
  bool sideHit = ax > ex ? true : (ay > ey ? false : (halfSize.x - ax) < (halfSize.y - ay));
  if (sideHit) {
    return float2(p.x >= 0.0 ? ex + arc + (p.y + ey) : 3.0 * ex + 3.0 * arc + 2.0 * ey + (ey - p.y), P);
  }
  return float2(p.y < 0.0 ? (p.x >= 0.0 ? p.x : P + p.x) : ex + 2.0 * arc + 2.0 * ey + (ex - p.x), P);
}

float lumpContrib(float s, float P, float3 lump) {
  float ds = s - lump.x;
  ds -= P * floor(ds / P + 0.5);
  float k = ds / max(lump.y, 1.0);
  return lump.z * exp(-k * k);
}

float rimThickness(float s, float P) {
  float t = 0.08
    + lumpContrib(s, P, uLump0)
    + lumpContrib(s, P, uLump1)
    + lumpContrib(s, P, uLump2)
    + lumpContrib(s, P, uLump3)
    + lumpContrib(s, P, uLump4)
    + lumpContrib(s, P, uLump5)
    + lumpContrib(s, P, uLump6);
  return t / 1.0498;
}

float3 palColor(int idx) {
  if (idx <= 0) return uPal0;
  if (idx == 1) return uPal1;
  if (idx == 2) return uPal2;
  if (idx == 3) return uPal3;
  if (idx == 4) return uPal4;
  if (idx == 5) return uPal5;
  return uPal6;
}

float3 paletteAt(float u) {
  float x = fract(u) * 7.0;
  int i = int(clamp(floor(x), 0.0, 6.0));
  int j = (i == 6) ? 0 : (i + 1);
  float m = fract(x);
  m = m * m * (3.0 - 2.0 * m);
  return mix(palColor(i), palColor(j), m);
}

float3 oklabToSRGB(float3 c) {
  float l = c.x + 0.3963377774 * c.y + 0.2158037573 * c.z;
  float m = c.x - 0.1055613458 * c.y - 0.0638541728 * c.z;
  float s = c.x - 0.0894841775 * c.y - 1.2914855480 * c.z;
  l = l * l * l; m = m * m * m; s = s * s * s;
  float3 lin = clamp(float3(
     4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
    -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
    -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s
  ), 0.0, 1.0);
  float3 lo = 12.92 * lin;
  float3 hi = 1.055 * pow(max(lin, float3(0.00001)), float3(1.0 / 2.4)) - 0.055;
  return mix(lo, hi, step(float3(0.0031308), lin));
}

half4 main(float2 fragCoord) {
  float2 safeSize = max(uSize, float2(2.0));
  float2 p = fragCoord / max(uDensity, 0.5);
  float2 c = p - safeSize * 0.5;
  float inset = max(-sdRoundBox(c, safeSize * 0.5, uCorner), 0.0);
  float maxBand = max(uRimWidth * 6.8, uHairW * 0.5 + 2.0);
  if (inset > maxBand) return half4(0.0);

  float2 edge = perimeterAt(c, safeSize * 0.5, uCorner);
  float thickness = max(rimThickness(edge.x, edge.y), 0.08);
  float hk = inset / max(uRimWidth * thickness, 0.8);
  float hug = exp(-hk * hk);
  float shimmer = 0.5 + 0.5 * sin(uTime * 3.1 - (edge.x / edge.y) * 4.0 * PI);
  float breath = 0.84 + 0.16 * sin(uTime * 1.45);
  float outerFade = 1.0 - smoothstep(maxBand * 0.58, maxBand, inset);
  float rimA = clamp(hug * outerFade * uStrength * 1.32 * breath * mix(1.0, 0.74 + 0.26 * shimmer, uPulse), 0.0, 1.0);

  float line = 1.0 - smoothstep(uHairW * 0.5, uHairW * 0.5 + 0.85, inset);
  float hairA = line * uHairO * breath * mix(0.55, 1.0, smoothstep(0.1, 1.5, thickness)) * mix(1.0, 0.6 + 0.4 * shimmer, uPulse);
  float total = 1.0 - (1.0 - rimA) * (1.0 - hairA);
  if (total <= 0.002) return half4(0.0);

  float aroundA = (abs(c.x) < 0.001 && abs(c.y) < 0.001) ? 0.0 : atan(c.y / safeSize.y, c.x / safeSize.x);
  float3 rimLab = paletteAt(aroundA / (2.0 * PI) + uTime * (0.14 + 0.20 * uPulse) + inset * 0.002);
  rimLab.yz *= 1.65;
  float3 rgb = oklabToSRGB(rimLab);
  float luma = dot(rgb, float3(0.2126, 0.7152, 0.0722));
  rgb = clamp(mix(float3(luma), rgb, 1.42), 0.0, 1.0);
  if (hairA > 0.001) {
    float3 hairTone = mix(rgb, mix(float3(1.0), float3(0.06), uLight), uHairWhite * (0.22 + 0.28 * shimmer));
    rgb = (rgb * rimA * (1.0 - hairA) + hairTone * hairA) / max(total, 0.001);
  }
  float outA = clamp(total, 0.0, 1.0);
  return half4(half3(rgb * outA), half(outA));
}
"""

private data class WavePalette(val colors: Array<FloatArray>)

private object WaveTimeline {
    const val LUMPS = 7

    private fun rgbToOklab(r255: Float, g255: Float, b255: Float): FloatArray {
        fun lin(v: Float): Float {
            val x = v / 255f
            return if (x <= 0.04045f) x / 12.92f else ((x + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
        }
        val r = lin(r255); val g = lin(g255); val b = lin(b255)
        val l = Math.cbrt((0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)).toFloat()
        val m = Math.cbrt((0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)).toFloat()
        val s = Math.cbrt((0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)).toFloat()
        return floatArrayOf(
            0.2104542553f * l + 0.793617785f * m - 0.0040720468f * s,
            1.9779984951f * l - 2.428592205f * m + 0.4505937099f * s,
            0.0259040371f * l + 0.7827717662f * m - 0.808675766f * s
        )
    }

    private fun pal(raw: Array<IntArray>): WavePalette =
        WavePalette(Array(7) { i -> val c = raw[i % raw.size]; rgbToOklab(c[0].toFloat(), c[1].toFloat(), c[2].toFloat()) })

    private val DARK_PALETTES = mapOf(
        AuroraPalette.COLORFUL to pal(arrayOf(intArrayOf(255,201,21),intArrayOf(126,196,255),intArrayOf(180,40,230),intArrayOf(235,100,160),intArrayOf(255,176,122),intArrayOf(154,160,255),intArrayOf(127,217,238))),
        AuroraPalette.GREEN to pal(arrayOf(intArrayOf(53,186,0),intArrayOf(140,235,90),intArrayOf(0,196,110),intArrayOf(190,250,130),intArrayOf(40,160,60),intArrayOf(110,225,160),intArrayOf(90,210,40))),
        AuroraPalette.OCEAN to pal(arrayOf(intArrayOf(40,120,255),intArrayOf(90,200,255),intArrayOf(20,80,200),intArrayOf(120,230,240),intArrayOf(60,150,255),intArrayOf(150,180,255),intArrayOf(0,180,220))),
        AuroraPalette.SUNSET to pal(arrayOf(intArrayOf(255,140,60),intArrayOf(255,90,120),intArrayOf(255,200,80),intArrayOf(240,70,90),intArrayOf(255,170,120),intArrayOf(220,90,200),intArrayOf(255,120,80))),
        AuroraPalette.MONO to pal(arrayOf(intArrayOf(240,240,245),intArrayOf(200,205,215),intArrayOf(255,255,255),intArrayOf(170,175,190),intArrayOf(225,228,235),intArrayOf(190,195,205),intArrayOf(245,245,250)))
    )

    private val LIGHT_PALETTES = mapOf(
        AuroraPalette.COLORFUL to pal(arrayOf(intArrayOf(255,186,0),intArrayOf(70,160,255),intArrayOf(180,40,230),intArrayOf(235,90,150),intArrayOf(255,140,80),intArrayOf(120,110,255),intArrayOf(40,190,220))),
        AuroraPalette.GREEN to pal(arrayOf(intArrayOf(53,186,0),intArrayOf(40,160,60),intArrayOf(0,196,110),intArrayOf(90,210,40),intArrayOf(0,150,70),intArrayOf(60,200,120),intArrayOf(70,180,20))),
        AuroraPalette.OCEAN to pal(arrayOf(intArrayOf(40,120,255),intArrayOf(20,80,200),intArrayOf(60,150,255),intArrayOf(0,140,220),intArrayOf(30,70,220),intArrayOf(90,130,255),intArrayOf(0,160,230))),
        AuroraPalette.SUNSET to pal(arrayOf(intArrayOf(255,140,60),intArrayOf(255,90,120),intArrayOf(240,150,40),intArrayOf(240,70,90),intArrayOf(255,120,80),intArrayOf(220,90,200),intArrayOf(235,100,60))),
        AuroraPalette.MONO to pal(arrayOf(intArrayOf(150,154,162),intArrayOf(120,124,134),intArrayOf(175,178,186),intArrayOf(105,109,118),intArrayOf(140,144,152),intArrayOf(165,168,176),intArrayOf(128,132,140)))
    )

    fun paletteFor(palette: AuroraPalette, isLight: Boolean): WavePalette =
        (if (isLight) LIGHT_PALETTES else DARK_PALETTES)[palette] ?: DARK_PALETTES[AuroraPalette.COLORFUL]!!

    fun srgb4(palette: AuroraPalette): Array<FloatArray> = when (palette) {
        AuroraPalette.COLORFUL -> arrayOf(
            floatArrayOf(0.98f, 0.22f, 0.56f),
            floatArrayOf(0.64f, 0.20f, 0.96f),
            floatArrayOf(0.08f, 0.64f, 1.00f),
            floatArrayOf(1.00f, 0.68f, 0.14f)
        )
        AuroraPalette.OCEAN -> arrayOf(
            floatArrayOf(0.05f, 0.50f, 1.00f),
            floatArrayOf(0.02f, 0.88f, 0.92f),
            floatArrayOf(0.28f, 0.34f, 0.98f),
            floatArrayOf(0.12f, 0.78f, 0.74f)
        )
        AuroraPalette.SUNSET -> arrayOf(
            floatArrayOf(1.00f, 0.26f, 0.38f),
            floatArrayOf(1.00f, 0.56f, 0.14f),
            floatArrayOf(0.90f, 0.20f, 0.68f),
            floatArrayOf(1.00f, 0.78f, 0.22f)
        )
        AuroraPalette.GREEN -> arrayOf(
            floatArrayOf(0.16f, 0.86f, 0.38f),
            floatArrayOf(0.00f, 0.84f, 0.70f),
            floatArrayOf(0.50f, 0.94f, 0.22f),
            floatArrayOf(0.06f, 0.66f, 0.52f)
        )
        AuroraPalette.MONO -> arrayOf(
            floatArrayOf(0.92f, 0.94f, 0.98f),
            floatArrayOf(0.62f, 0.68f, 0.78f),
            floatArrayOf(0.84f, 0.88f, 0.94f),
            floatArrayOf(0.46f, 0.52f, 0.62f)
        )
    }

    private fun lumpHash(i: Int, a: Double, b: Double): Float {
        val v = sin(i * a + b) * 43758.5453
        return (v - floor(v)).toFloat()
    }

    fun fillRimLumps(time: Float, w: Float, h: Float, cornerRadius: Float, pulse: Float, out: FloatArray) {
        val ex = max(w * 0.5f - cornerRadius, 0f)
        val ey = max(h * 0.5f - cornerRadius, 0f)
        val perimeter = (4f * (ex + ey + 0.5f * PI.toFloat() * cornerRadius)).coerceAtLeast(1f)
        for (i in 0 until LUMPS) {
            val a = lumpHash(i, 12.9898, 1.3)
            val b = lumpHash(i, 78.233, 4.1)
            val c = lumpHash(i, 39.425, 2.7)
            val centre = (perimeter * (i + 0.35f * a)) / LUMPS + time * (-22f + 44f * b) * (1f + 2f * pulse)
            val length = (perimeter / LUMPS) * (0.2f + 0.25f * c)
            val breath = (0.25f + 0.3f * pulse) * sin(time * (1.1f + 1.2f * a) * (1f + pulse) + i * 2.4f)
            out[i * 3] = centre
            out[i * 3 + 1] = length
            out[i * 3 + 2] = (0.2f + 2.6f * b) * (1f + breath)
        }
    }

    fun smooth(a: Float, b: Float, x: Float): Float {
        val t = ((x - a) / max(b - a, 0.0001f)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun easeOutCubic(x: Float): Float {
        val inv = 1f - x.coerceIn(0f, 1f)
        return 1f - inv * inv * inv
    }

    fun maxCornerDistDp(ox: Float, oy: Float, wDp: Float, hDp: Float): Float {
        val d0 = hypot(ox, oy)
        val d1 = hypot(wDp - ox, oy)
        val d2 = hypot(ox, hDp - oy)
        val d3 = hypot(wDp - ox, hDp - oy)
        return max(max(d0, d1), max(d2, d3))
    }

    data class Sparkle(val angle: Float, val pace: Float, val phase: Float, val size: Float, val colFrac: Float)

    fun makeSparkles(count: Int): List<Sparkle> = List(count) { idx ->
        val i = idx + 1
        fun sc(step: Double): Float = ((i * step) % 1.0).toFloat()
        Sparkle(
            angle = sc(0.7548776662) * 2f * PI.toFloat(),
            pace = 0.55f + 0.55f * sqrt(sc(0.8191725134)),
            phase = sc(0.6180339887) * 2f * PI.toFloat(),
            size = 1.6f + 2.1f * sc(0.5497004779),
            colFrac = sc(0.472135955)
        )
    }
}

/**
 * Gravity Pull / Lean RenderEffect ported from `liquid-glass-main` (`pullPage` + `glass-gather.ts`).
 * Pulls all text and geometry smoothly toward `originPx` (e.g., slider right end) as `gather` increases!
 */
@Composable
fun Modifier.pageGatherLeanEffect(
    gather: Float,
    haze: Float,
    originPx: Offset?
): Modifier {
    val density = LocalDensity.current.density.coerceAtLeast(1f)
    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(PAGE_GATHER_AGSL) }
                .onFailure { Log.e(TAG_WAVE, "PAGE_GATHER_AGSL compile failed", it) }
                .getOrNull()
        } else null
    }

    return this.graphicsLayer {
        val g = gather.coerceIn(0f, 1.5f)
        val h = haze.coerceIn(0f, 1.2f)
        if (g <= 0.002f && h <= 0.002f) {
            renderEffect = null
            translationX = 0f
            scaleX = 1f
            scaleY = 1f
            return@graphicsLayer
        }
        val wPx = size.width
        val hPx = size.height
        if (wPx < 4f || hPx < 4f) {
            renderEffect = null
            return@graphicsLayer
        }

        if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val wDp = wPx / density
            val hDp = hPx / density
            val oxDp = (originPx?.x ?: (wPx * 0.84f)) / density
            val oyDp = (originPx?.y ?: (hPx * 0.62f)) / density
            runCatching {
                shader.setFloatUniform("uSize", wDp, hDp)
                shader.setFloatUniform("uDensity", density)
                shader.setFloatUniform("uOrigin", oxDp, oyDp)
                shader.setFloatUniform("uGather", g)
                shader.setFloatUniform("uHaze", h)
                renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "uBackdrop").asComposeRenderEffect()
            }.onFailure {
                renderEffect = null
            }
        } else {
            // Clean fallback for Android < 13: subtle rightward magnetic lean
            renderEffect = null
            translationX = g * 18f * density
            val s = 1f - g * 0.025f
            scaleX = s
            scaleY = s
        }
    }
}

/**
 * True Circular Wave Reveal RenderEffect transitioning WelcomeScreen seamlessly into live Inbox!
 */
@Composable
fun Modifier.welcomeWaveRevealEffect(
    revealProgress: Float,
    originPx: Offset?,
    palette: AuroraPalette,
    isDark: Boolean
): Modifier {
    val density = LocalDensity.current.density.coerceAtLeast(1f)
    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(WELCOME_REVEAL_AGSL) }
                .onFailure { Log.e(TAG_WAVE, "WELCOME_REVEAL_AGSL compile failed", it) }
                .getOrNull()
        } else null
    }

    return this.graphicsLayer {
        val p = revealProgress.coerceIn(0f, 1f)
        if (p <= 0.001f) {
            renderEffect = null
            alpha = 1f
            return@graphicsLayer
        }
        if (p >= 0.998f) {
            renderEffect = null
            alpha = 0f
            return@graphicsLayer
        }
        val wPx = size.width
        val hPx = size.height
        if (wPx < 4f || hPx < 4f) {
            renderEffect = null
            return@graphicsLayer
        }

        if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            alpha = 1f
            val wDp = wPx / density
            val hDp = hPx / density
            val oxDp = (originPx?.x ?: (wPx * 0.84f)) / density
            val oyDp = (originPx?.y ?: (hPx * 0.62f)) / density
            val maxR = WaveTimeline.maxCornerDistDp(oxDp, oyDp, wDp, hDp) + 120f
            val moved = WaveTimeline.easeOutCubic(p)
            val radius = maxR * moved
            val energy = WaveTimeline.smooth(0f, 0.08f, p) * (1f - WaveTimeline.smooth(0.60f, 1.0f, p))
            val glow = WaveTimeline.smooth(0f, 0.06f, p) * (1f - WaveTimeline.smooth(0.66f, 1.0f, p))
            val cols = WaveTimeline.srgb4(palette)

            runCatching {
                shader.setFloatUniform("uSize", wDp, hDp)
                shader.setFloatUniform("uDensity", density)
                shader.setFloatUniform("uFront", oxDp, oyDp, radius, energy)
                shader.setFloatUniform("uWaveMeta", p * 2.2f, glow, if (isDark) 0f else 1f, 0f)
                shader.setFloatUniform("uC0", cols[0][0], cols[0][1], cols[0][2])
                shader.setFloatUniform("uC1", cols[1][0], cols[1][1], cols[1][2])
                shader.setFloatUniform("uC2", cols[2][0], cols[2][1], cols[2][2])
                shader.setFloatUniform("uC3", cols[3][0], cols[3][1], cols[3][2])
                renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "uBackdrop").asComposeRenderEffect()
            }.onFailure {
                renderEffect = null
                alpha = 1f - p
            }
        } else {
            renderEffect = null
            alpha = (1f - p).coerceIn(0f, 1f)
        }
    }
}

/**
 * Clean, zero-ghosting 120Hz AGSL Distortion Wave anchored to `originPx` (e.g., exact Theme button!).
 */
@Composable
fun Modifier.distortionWaveEffect(
    waveProgress: Float,
    waveType: DistortionWaveType,
    originPx: Offset?,
    palette: AuroraPalette,
    isDark: Boolean
): Modifier {
    val density = LocalDensity.current.density.coerceAtLeast(1f)
    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(WAVE_DISTORTION_AGSL) }
                .onFailure { Log.e(TAG_WAVE, "WAVE_DISTORTION_AGSL compile failed", it) }
                .getOrNull()
        } else null
    }

    return this.graphicsLayer {
        if (waveProgress <= 0.002f || waveProgress >= 0.998f || shader == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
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
        val oxDp = (originPx?.x ?: (wPx * 0.5f)) / density
        val oyDp = (originPx?.y ?: (hPx * 0.5f)) / density
        val p = waveProgress.coerceIn(0f, 1f)
        val moved = WaveTimeline.easeOutCubic(p)
        val energy = WaveTimeline.smooth(0f, 0.08f, p) * (1f - WaveTimeline.smooth(0.55f, 0.96f, p))
        val glow = WaveTimeline.smooth(0f, 0.06f, p) * (1f - WaveTimeline.smooth(0.62f, 1.0f, p))
        val rim = WaveTimeline.smooth(0.08f, 0.25f, p) * (1f - WaveTimeline.smooth(0.78f, 1.0f, p))

        val modeF = when (waveType) {
            DistortionWaveType.RING -> 0f
            DistortionWaveType.VERTICAL -> 1f
            DistortionWaveType.HORIZONTAL -> 2f
        }
        val maxSpan = when (waveType) {
            DistortionWaveType.RING -> WaveTimeline.maxCornerDistDp(oxDp, oyDp, wDp, hDp) + 110f
            DistortionWaveType.VERTICAL -> hDp + 150f
            DistortionWaveType.HORIZONTAL -> wDp + 150f
        }
        val radius = maxSpan * moved
        val cols = WaveTimeline.srgb4(palette)

        runCatching {
            shader.setFloatUniform("uSize", wDp, hDp)
            shader.setFloatUniform("uDensity", density)
            shader.setFloatUniform("uFront", oxDp, oyDp, radius, energy)
            shader.setFloatUniform("uWaveMeta", modeF, p * 2.2f, glow, rim)
            shader.setFloatUniform("uC0", cols[0][0], cols[0][1], cols[0][2])
            shader.setFloatUniform("uC1", cols[1][0], cols[1][1], cols[1][2])
            shader.setFloatUniform("uC2", cols[2][0], cols[2][1], cols[2][2])
            shader.setFloatUniform("uC3", cols[3][0], cols[3][1], cols[3][2])
            shader.setFloatUniform("uIsLight", if (isDark) 0f else 1f)
            renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "uBackdrop").asComposeRenderEffect()
        }.onFailure {
            Log.e(TAG_WAVE, "WAVE_DISTORTION_AGSL uniform/effect failed", it)
            renderEffect = null
        }
    }
}

/**
 * Full-screen 120Hz 7-Lump OKLab Saturated Aurora Rim + Button-Anchored Twinkling Wave Particles.
 */
@Composable
fun AuroraWaveOverlay(
    auroraEnabled: Boolean,
    palette: AuroraPalette,
    waveProgress: Float,
    waveType: DistortionWaveType,
    waveOriginPx: Offset?,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val waveActive = waveProgress > 0.002f && waveProgress < 0.998f
    if (!auroraEnabled && !waveActive) return

    val density = LocalDensity.current.density.coerceAtLeast(1f)
    val infinite = rememberInfiniteTransition(label = "oklab_aurora_time")
    val timeSec by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 120f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 120_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "oklab_aurora_phase"
    )

    val auroraShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(AURORA_RIM_AGSL) }
                .onFailure { Log.e(TAG_WAVE, "AURORA_RIM_AGSL compile failed", it) }
                .getOrNull()
        } else null
    }
    val auroraBrush = remember(auroraShader) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && auroraShader != null) {
            ShaderBrush(auroraShader)
        } else null
    }
    val lumpsBuf = remember { FloatArray(WaveTimeline.LUMPS * 3) }
    val sparkles = remember { WaveTimeline.makeSparkles(34) }

    Canvas(modifier = modifier.fillMaxSize()) {
        val wPx = size.width
        val hPx = size.height
        if (wPx < 4f || hPx < 4f) return@Canvas
        val wDp = wPx / density
        val hDp = hPx / density
        val isLight = !isDark

        // 1. Saturated 7-Lump OKLab Ambient Aurora Rim
        if (auroraEnabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && auroraShader != null && auroraBrush != null) {
                val pal = WaveTimeline.paletteFor(palette, isLight)
                val cornerDp = 36f
                val pulse = 0.28f
                WaveTimeline.fillRimLumps(timeSec, wDp, hDp, cornerDp, pulse, lumpsBuf)
                auroraShader.setFloatUniform("uSize", wDp, hDp)
                auroraShader.setFloatUniform("uDensity", density)
                auroraShader.setFloatUniform("uTime", timeSec)
                auroraShader.setFloatUniform("uCorner", cornerDp)
                auroraShader.setFloatUniform("uRimWidth", 16f)
                auroraShader.setFloatUniform("uStrength", if (isDark) 0.90f else 0.62f)
                auroraShader.setFloatUniform("uPulse", pulse)
                auroraShader.setFloatUniform("uHairW", if (palette == AuroraPalette.MONO && isLight) 0f else 1.8f)
                auroraShader.setFloatUniform("uHairO", if (isDark) 0.92f else 0.62f)
                auroraShader.setFloatUniform("uHairWhite", 0.80f)
                auroraShader.setFloatUniform("uLight", if (isLight) 1f else 0f)
                for (i in 0 until WaveTimeline.LUMPS) {
                    val c = pal.colors[i]
                    auroraShader.setFloatUniform("uPal$i", c[0], c[1], c[2])
                    auroraShader.setFloatUniform("uLump$i", lumpsBuf[i * 3], lumpsBuf[i * 3 + 1], lumpsBuf[i * 3 + 2])
                }
                drawRect(brush = auroraBrush)
            } else {
                val strokePx = 4.dp.toPx()
                val accent = Color(palette.accentHex)
                drawRect(
                    brush = Brush.sweepGradient(listOf(accent, Color(0xFF0A84FF), Color(0xFFFF375F), accent)),
                    style = Stroke(width = strokePx)
                )
            }
        }

        // 2. Button-Anchored Twinkling Wave Particles
        if (waveActive) {
            val ox = waveOriginPx?.x ?: (wPx * 0.5f)
            val oy = waveOriginPx?.y ?: (hPx * 0.5f)
            val p = waveProgress.coerceIn(0f, 1f)
            val moved = WaveTimeline.easeOutCubic(p)
            val fade = WaveTimeline.smooth(0f, 0.08f, p) * (1f - WaveTimeline.smooth(0.62f, 1.0f, p))
            val pColor = if (isDark) Color.White else Color(palette.accentHex)
            val maxR = max(
                max(hypot(ox, oy), hypot(wPx - ox, oy)),
                max(hypot(ox, hPx - oy), hypot(wPx - ox, hPx - oy))
            )

            for (sp in sparkles) {
                val twinkle = 0.45f + 0.55f * sin(p * 18f + sp.phase)
                val alpha = (fade * twinkle * (if (isDark) 0.82f else 0.68f)).coerceIn(0f, 1f)
                if (alpha <= 0.02f) continue
                val pos = when (waveType) {
                    DistortionWaveType.RING -> {
                        val rPx = maxR * moved * sp.pace
                        Offset(ox + cos(sp.angle) * rPx, oy + sin(sp.angle) * rPx)
                    }
                    DistortionWaveType.VERTICAL -> {
                        val yPx = hPx * (1f - moved * sp.pace)
                        val xPx = wPx * (0.08f + 0.84f * sp.colFrac) + sin(p * 8f + sp.phase) * 14f * density
                        Offset(xPx, yPx)
                    }
                    DistortionWaveType.HORIZONTAL -> {
                        val xPx = wPx * (moved * sp.pace)
                        val yPx = hPx * (0.08f + 0.84f * sp.colFrac) + sin(p * 8f + sp.phase) * 14f * density
                        Offset(xPx, yPx)
                    }
                }
                if (pos.x in -16f..(wPx + 16f) && pos.y in -16f..(hPx + 16f)) {
                    drawCircle(color = pColor.copy(alpha = alpha), radius = sp.size * density, center = pos)
                }
            }
        }
    }
}
