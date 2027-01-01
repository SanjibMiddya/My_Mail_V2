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
    VERTICAL("vertical", "Top Sweep"),
    HORIZONTAL("horizontal", "Horizontal")
}

// 1. Authentic `liquid-glass-main` (`glass-gather.ts`) Gravity Pull / Lean Shader
// Smoothly draws the entire Welcome page & text toward the slider's right end as you drag.
private const val PAGE_GATHER_AGSL = """
uniform shader uBackdrop;
uniform float2 uSize;     // dp
uniform float uDensity;
uniform float2 uOrigin;   // slider right-end focal point in dp
uniform float uGather;    // 0..1.4 inward gravity pull
uniform float uHaze;      // 0..1.0 subtle softening ring

float3 evalTap(float2 pDp, float2 maxPx) {
  half4 h = uBackdrop.eval(clamp(pDp * uDensity, float2(1.0), maxPx));
  return float3(h.r, h.g, h.b);
}

float3 softBlur9(float2 pDp, float rDp, float2 maxPx) {
  if (rDp < 0.35) return evalTap(pDp, maxPx);
  float r = min(rDp, 8.0);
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

  float near = exp(-dist / (0.76 * span));
  float2 move = d * (uGather * 0.26 * near);
  float blurR = uHaze * 6.5 * near * near * smoothstep(34.0, 145.0, dist);

  if (length(move) < 0.08 && blurR < 0.35) {
    return uBackdrop.eval(fragCoord);
  }
  float3 col = softBlur9(p + move, blurR, maxPx);
  return half4(half3(col), half(1.0));
}
"""

// 2. Dark-Core Deep Indigo-Blue Radial Wave Reveal (`6884.mp4` 00:09.8 -> 00:10.7!)
// Expanding deep cobalt/indigo translucent ring with a sleek dark starry center revealing live Inbox cleanly,
// plus a subtle edge rim halo that kisses the screen border and fades cleanly out!
private const val WELCOME_REVEAL_AGSL = """
uniform shader uBackdrop;
uniform float2 uSize;      // dp
uniform float uDensity;
uniform float4 uFront;     // ox, oy, radius, energy (dp)
uniform float4 uWaveMeta;  // timeSec, glow, isLight, rimFade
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

  float2 raw = p - uFront.xy;
  float len = max(length(raw), 0.001);
  float2 n = raw / len;
  float angle = atan(raw.y, raw.x);
  float radius = uFront.z;
  float energy = uFront.w;
  float time = uWaveMeta.x;
  float glow = uWaveMeta.y;
  float isLight = uWaveMeta.z;
  float rimFade = uWaveMeta.w;

  // Gentle organic ripple along the circular reveal frontier
  float wobble = 9.5 * (0.62 * sin(2.0 * angle + time * 1.5) + 0.38 * sin(3.0 * angle - time * 1.9 + 1.4));
  float d = (len - radius) + wobble * energy;

  // Authentic `6884.mp4` 00:09.8-00:10.7 Dark-Core Starry Wave Reveal:
  // Ahead (d > 22): Welcome bends; Middle band (-96..22): deep midnight-indigo core + cobalt-violet crest;
  // Behind (d < -96): 0.0 transparent revealing the 100% stationary live Inbox cleanly!
  float welcomeMask = smoothstep(-16.0, 24.0, d);
  float darkCoreA = (1.0 - smoothstep(-26.0, 12.0, d)) * smoothstep(-125.0, -34.0, d) * glow * (isLight > 0.5 ? 0.48 : 0.86);

  // Luminous deep cobalt-indigo-violet wave crest hugging the outer rim of the dark core
  float ringA = 0.0;
  if (glow > 0.005 && d < 78.0 && d > -110.0) {
    float k = d / (d >= 0.0 ? 42.0 : 58.0);
    ringA = exp(-k * k) * glow * (isLight > 0.5 ? 0.60 : 0.82);
  }

  // Tight subtle edge rim kiss after the wave passes (matching 6884.mp4 00:10.500)
  float2 c = p - safeSize * 0.5;
  float2 q = abs(c) - (safeSize * 0.5 - 30.0);
  float inset = max(-(min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - 30.0), 0.0);
  float edgeRimA = 0.0;
  if (rimFade > 0.005 && inset < 26.0 && d < 20.0) {
    float ek = inset / 8.5;
    float passed = 1.0 - smoothstep(-36.0, 20.0, d);
    edgeRimA = exp(-ek * ek) * passed * rimFade * (isLight > 0.5 ? 0.40 : 0.62);
  }

  if (welcomeMask <= 0.002 && darkCoreA <= 0.003 && ringA <= 0.003 && edgeRimA <= 0.003) {
    return half4(0.0);
  }

  if (d > 105.0 && ringA <= 0.003 && edgeRimA <= 0.003) {
    return uBackdrop.eval(fragCoord);
  }

  // Smooth optical glass lens bend + progressive blur on the retreating Welcome edge
  float u = d / 72.0;
  float lift = exp(-u * u);
  float2 bend = n * (energy * 14.0 * lift);
  float blurR = energy * 8.0 * lift;
  float3 welcomeCol = softBlur9(p - bend, blurR, maxPx);

  // Refined deep cobalt-indigo-violet wave palette (matching 6884.mp4 00:10.000)
  float flow = angle / (2.0 * PI) + time * 0.16 + d * 0.002;
  float3 waveCol = samplePal(flow);
  float coreK = d / 16.0;
  float coreSheen = exp(-coreK * coreK) * (isLight > 0.5 ? 0.15 : 0.34);
  waveCol = clamp(mix(waveCol, float3(0.86, 0.92, 1.0), coreSheen), 0.0, 1.0);

  float3 coreCol = isLight > 0.5 ? float3(0.14, 0.17, 0.34) : float3(0.024, 0.038, 0.105);
  float glowOver = clamp(1.0 - (1.0 - ringA) * (1.0 - edgeRimA), 0.0, 1.0);
  float baseA = clamp(1.0 - (1.0 - welcomeMask) * (1.0 - darkCoreA), 0.0, 1.0);
  float3 basePremul = welcomeCol * welcomeMask + coreCol * darkCoreA * (1.0 - welcomeMask);
  float outA = clamp(1.0 - (1.0 - baseA) * (1.0 - glowOver), 0.0, 1.0);
  float3 premulRgb = basePremul * (1.0 - glowOver) + waveCol * glowOver;
  return half4(half3(premulRgb), half(outA));
}
"""

// 3. Clean Zero-Ghosting Distortion & Top-to-Bottom Theme Sweep Shader (`6884.mp4` 00:16.0 & 00:21.5!)
private const val WAVE_DISTORTION_AGSL = """
uniform shader uBackdrop;
uniform float2 uSize;       // dp
uniform float uDensity;
uniform float4 uFront;      // ox, oy, radius, energy (dp)
uniform float4 uWaveMeta;   // mode(0=ring,1=topToBottom,2=horizontal), timeSec, glow, rim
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
  float2 n = float2(0.0, 1.0);
  float d = 0.0;
  float angle = 0.0;

  if (mode < 0.5) {
    // Ring wave expanding cleanly from origin
    float len = max(length(raw), 0.001);
    n = raw / len;
    angle = atan(raw.y, raw.x);
    float wobble = 10.0 * (0.62 * sin(2.0 * angle + time * 1.4) + 0.38 * sin(3.0 * angle - time * 1.8 + 1.5));
    d = (len - radius) + wobble * energy;
  } else if (mode < 1.5) {
    // Authentic Top-to-Bottom violet-indigo-magenta theme sweep (`6884.mp4` 00:16.0 & 00:21.5!)
    float waveX = raw.x * 0.0062;
    float arch = (raw.x * raw.x) / max(safeSize.x * 2.1, 1.0);
    float wobble = 14.0 * (0.60 * sin(waveX + time * 1.6) + 0.40 * sin(waveX * 2.1 - time * 1.9 + 1.1));
    float distFromTop = p.y - arch * 0.28;
    d = (distFromTop - radius) + wobble * energy;
    n = float2(0.0, 1.0);
    angle = (p.x / max(safeSize.x, 1.0)) * PI;
  } else {
    // Left-to-Right horizontal sweep
    float waveY = raw.y * 0.0065;
    float arch = (raw.y * raw.y) / max(safeSize.y * 2.2, 1.0);
    float wobble = 14.0 * (0.60 * sin(waveY + time * 1.6) + 0.40 * sin(waveY * 2.1 - time * 1.9 + 1.1));
    float distFromLeft = p.x - arch * 0.28;
    d = (distFromLeft - radius) + wobble * energy;
    n = float2(1.0, 0.0);
    angle = (p.y / max(safeSize.y, 1.0)) * PI;
  }

  float lensW = mode < 0.5 ? 72.0 : 124.0;
  float u = d / max(lensW * (d > 0.0 ? 0.85 : 1.45), 1.0);
  float lift = exp(-u * u);
  float amp = mode < 0.5 ? 12.5 : 15.5;
  float2 bend = n * (energy * amp * lift);
  float blurR = energy * (mode < 0.5 ? 7.0 : 9.0) * lift * (uIsLight > 0.5 ? 0.55 : 1.0);

  // Soft wide luminous violet-blue-magenta curtain (exact `6884.mp4` 00:16.0 look!)
  float bandA = 0.0;
  float lead = mode < 0.5 ? 60.0 : 125.0;
  float tail = mode < 0.5 ? 120.0 : 210.0;
  if (glow > 0.005 && d < lead && d > -tail) {
    if (d >= 0.0) {
      float k = 1.0 - d / lead;
      bandA = k * k * (3.0 - 2.0 * k);
    } else {
      float base = clamp(1.0 + d / tail, 0.0, 1.0);
      bandA = pow(base, 2.2);
    }
    bandA *= glow * (uIsLight > 0.5 ? 0.56 : 0.72);
  }

  // Tight, sleek edge rim (NEVER bulky over border content!)
  float2 c = p - safeSize * 0.5;
  float2 q = abs(c) - (safeSize * 0.5 - 30.0);
  float inset = max(-(min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - 30.0), 0.0);
  float rimA = 0.0;
  if (rimAmt > 0.01 && inset < 26.0 && d < 22.0) {
    float hk = inset / 8.0;
    float reached = 1.0 - smoothstep(-40.0, 22.0, d);
    rimA = exp(-hk * hk) * reached * rimAmt * (uIsLight > 0.5 ? 0.42 : 0.62);
  }

  if (lift < 0.005 && bandA < 0.004 && rimA < 0.004) {
    return uBackdrop.eval(fragCoord);
  }

  float3 col = softBlur9(p - bend, blurR, maxPx);
  float flow = angle / (2.0 * PI) + time * 0.16 + d * 0.0018;
  float3 waveCol = samplePal(flow);
  float coreK = d / 26.0;
  float coreFlash = exp(-coreK * coreK) * (uIsLight > 0.5 ? 0.14 : 0.30);
  waveCol = clamp(mix(waveCol, float3(0.92, 0.90, 1.0), coreFlash), 0.0, 1.0);

  float over = clamp(1.0 - (1.0 - bandA) * (1.0 - rimA), 0.0, 1.0);
  float3 outRgb = mix(col, waveCol, over * 0.74);
  return half4(half3(outRgb), half(1.0));
}
"""

// 4. Refined, Tight 7-Lump OKLab Aurora Rim Shader (`uRimWidth = 7.5dp`, `maxBand = ~28dp` — sleek bezel glow!)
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
  return clamp(t / 1.15, 0.10, 1.55);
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
  float maxBand = max(uRimWidth * 3.8, uHairW * 0.5 + 2.0);
  if (inset > maxBand) return half4(0.0);

  float2 edge = perimeterAt(c, safeSize * 0.5, uCorner);
  float thickness = rimThickness(edge.x, edge.y);
  float hk = inset / max(uRimWidth * thickness, 0.8);
  float hug = exp(-hk * hk);
  float shimmer = 0.5 + 0.5 * sin(uTime * 2.8 - (edge.x / edge.y) * 4.0 * PI);
  float breath = 0.86 + 0.14 * sin(uTime * 1.4);
  float outerFade = 1.0 - smoothstep(maxBand * 0.45, maxBand, inset);
  float rimA = clamp(hug * outerFade * uStrength * breath * mix(1.0, 0.78 + 0.22 * shimmer, uPulse), 0.0, 1.0);

  float line = 1.0 - smoothstep(uHairW * 0.5, uHairW * 0.5 + 0.75, inset);
  float hairA = line * uHairO * breath * mix(0.55, 1.0, smoothstep(0.1, 1.4, thickness)) * mix(1.0, 0.65 + 0.35 * shimmer, uPulse);
  float total = 1.0 - (1.0 - rimA) * (1.0 - hairA);
  if (total <= 0.002) return half4(0.0);

  float aroundA = (abs(c.x) < 0.001 && abs(c.y) < 0.001) ? 0.0 : atan(c.y / safeSize.y, c.x / safeSize.x);
  float3 rimLab = paletteAt(aroundA / (2.0 * PI) + uTime * (0.12 + 0.16 * uPulse) + inset * 0.002);
  rimLab.yz *= 1.45;
  float3 rgb = oklabToSRGB(rimLab);
  float luma = dot(rgb, float3(0.2126, 0.7152, 0.0722));
  rgb = clamp(mix(float3(luma), rgb, 1.32), 0.0, 1.0);
  if (hairA > 0.001) {
    float3 hairTone = mix(rgb, mix(float3(1.0), float3(0.06), uLight), uHairWhite * (0.20 + 0.24 * shimmer));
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

    // Deep refined iOS indigo-violet-blue-magenta palettes (matching 6884.mp4!)
    private val DARK_PALETTES = mapOf(
        AuroraPalette.COLORFUL to pal(arrayOf(intArrayOf(72,118,255),intArrayOf(124,78,255),intArrayOf(188,66,245),intArrayOf(232,76,168),intArrayOf(98,142,255),intArrayOf(148,92,255),intArrayOf(68,186,248))),
        AuroraPalette.GREEN to pal(arrayOf(intArrayOf(46,196,92),intArrayOf(110,235,120),intArrayOf(0,188,136),intArrayOf(165,245,140),intArrayOf(38,162,84),intArrayOf(94,218,168),intArrayOf(72,210,82))),
        AuroraPalette.OCEAN to pal(arrayOf(intArrayOf(44,124,255),intArrayOf(90,200,255),intArrayOf(28,84,215),intArrayOf(110,224,242),intArrayOf(64,152,255),intArrayOf(138,176,255),intArrayOf(0,180,225))),
        AuroraPalette.SUNSET to pal(arrayOf(intArrayOf(255,124,68),intArrayOf(245,76,136),intArrayOf(255,182,78),intArrayOf(228,62,112),intArrayOf(255,148,112),intArrayOf(202,78,216),intArrayOf(248,108,82))),
        AuroraPalette.MONO to pal(arrayOf(intArrayOf(220,226,238),intArrayOf(175,182,198),intArrayOf(242,245,252),intArrayOf(152,160,176),intArrayOf(205,212,224),intArrayOf(168,176,190),intArrayOf(232,236,246)))
    )

    private val LIGHT_PALETTES = mapOf(
        AuroraPalette.COLORFUL to pal(arrayOf(intArrayOf(66,110,245),intArrayOf(118,74,242),intArrayOf(178,60,230),intArrayOf(222,72,158),intArrayOf(82,134,248),intArrayOf(140,86,245),intArrayOf(52,168,236))),
        AuroraPalette.GREEN to pal(arrayOf(intArrayOf(42,176,72),intArrayOf(34,152,66),intArrayOf(0,176,114),intArrayOf(78,196,62),intArrayOf(0,144,74),intArrayOf(52,188,124),intArrayOf(62,170,42))),
        AuroraPalette.OCEAN to pal(arrayOf(intArrayOf(38,112,245),intArrayOf(22,78,198),intArrayOf(58,144,248),intArrayOf(0,136,214),intArrayOf(30,72,216),intArrayOf(84,126,246),intArrayOf(0,156,224))),
        AuroraPalette.SUNSET to pal(arrayOf(intArrayOf(244,118,60),intArrayOf(236,72,126),intArrayOf(236,144,44),intArrayOf(224,58,104),intArrayOf(242,110,82),intArrayOf(192,72,202),intArrayOf(232,96,66))),
        AuroraPalette.MONO to pal(arrayOf(intArrayOf(142,148,160),intArrayOf(114,120,134),intArrayOf(168,174,186),intArrayOf(98,104,116),intArrayOf(132,138,150),intArrayOf(156,162,174),intArrayOf(122,128,140)))
    )

    fun paletteFor(palette: AuroraPalette, isLight: Boolean): WavePalette =
        (if (isLight) LIGHT_PALETTES else DARK_PALETTES)[palette] ?: DARK_PALETTES[AuroraPalette.COLORFUL]!!

    // Sleek website cobalt-indigo-violet-magenta wave stops (`6884.mp4` 00:10.0 & 00:16.0!)
    fun srgb4(palette: AuroraPalette): Array<FloatArray> = when (palette) {
        AuroraPalette.COLORFUL -> arrayOf(
            floatArrayOf(0.24f, 0.48f, 1.00f), // Apple Cobalt Blue
            floatArrayOf(0.46f, 0.30f, 0.98f), // Deep Electric Indigo
            floatArrayOf(0.74f, 0.24f, 0.96f), // Luminous Violet
            floatArrayOf(0.92f, 0.30f, 0.68f)  // Soft Aurora Magenta
        )
        AuroraPalette.OCEAN -> arrayOf(
            floatArrayOf(0.05f, 0.50f, 1.00f),
            floatArrayOf(0.02f, 0.84f, 0.92f),
            floatArrayOf(0.26f, 0.34f, 0.98f),
            floatArrayOf(0.12f, 0.74f, 0.76f)
        )
        AuroraPalette.SUNSET -> arrayOf(
            floatArrayOf(0.98f, 0.28f, 0.44f),
            floatArrayOf(0.98f, 0.54f, 0.18f),
            floatArrayOf(0.84f, 0.22f, 0.72f),
            floatArrayOf(0.98f, 0.72f, 0.24f)
        )
        AuroraPalette.GREEN -> arrayOf(
            floatArrayOf(0.16f, 0.84f, 0.42f),
            floatArrayOf(0.02f, 0.80f, 0.70f),
            floatArrayOf(0.44f, 0.90f, 0.28f),
            floatArrayOf(0.08f, 0.64f, 0.54f)
        )
        AuroraPalette.MONO -> arrayOf(
            floatArrayOf(0.84f, 0.88f, 0.96f),
            floatArrayOf(0.56f, 0.62f, 0.74f),
            floatArrayOf(0.76f, 0.82f, 0.92f),
            floatArrayOf(0.44f, 0.50f, 0.62f)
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
            val centre = (perimeter * (i + 0.35f * a)) / LUMPS + time * (-20f + 40f * b) * (1f + 1.8f * pulse)
            val length = (perimeter / LUMPS) * (0.22f + 0.24f * c)
            val breath = (0.20f + 0.25f * pulse) * sin(time * (1.1f + 1.1f * a) * (1f + pulse) + i * 2.4f)
            out[i * 3] = centre
            out[i * 3 + 1] = length
            out[i * 3 + 2] = (0.25f + 1.65f * b) * (1f + breath)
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
            pace = 0.24f + 0.72f * sqrt(sc(0.8191725134)),
            phase = sc(0.6180339887) * 2f * PI.toFloat(),
            size = 1.1f + 1.5f * sc(0.5497004779),
            colFrac = sc(0.472135955)
        )
    }
}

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
            renderEffect = null
            translationX = g * 18f * density
            val s = 1f - g * 0.025f
            scaleX = s
            scaleY = s
        }
    }
}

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
            val moved = WaveTimeline.smooth(0.0f, 1.0f, p)
            val radius = maxR * moved
            val energy = WaveTimeline.smooth(0f, 0.08f, p) * (1f - WaveTimeline.smooth(0.58f, 0.96f, p))
            val glow = WaveTimeline.smooth(0f, 0.06f, p) * (1f - WaveTimeline.smooth(0.62f, 0.98f, p))
            val rimFade = WaveTimeline.smooth(0.18f, 0.42f, p) * (1f - WaveTimeline.smooth(0.76f, 1.0f, p))
            val cols = WaveTimeline.srgb4(palette)

            runCatching {
                shader.setFloatUniform("uSize", wDp, hDp)
                shader.setFloatUniform("uDensity", density)
                shader.setFloatUniform("uFront", oxDp, oyDp, radius, energy)
                shader.setFloatUniform("uWaveMeta", p * 2.0f, glow, if (isDark) 0f else 1f, rimFade)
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
        val glow = WaveTimeline.smooth(0f, 0.06f, p) * (1f - WaveTimeline.smooth(0.66f, 1.0f, p))
        val rim = WaveTimeline.smooth(0.10f, 0.28f, p) * (1f - WaveTimeline.smooth(0.76f, 1.0f, p))

        val modeF = when (waveType) {
            DistortionWaveType.RING -> 0f
            DistortionWaveType.VERTICAL -> 1f
            DistortionWaveType.HORIZONTAL -> 2f
        }
        val maxSpan = when (waveType) {
            DistortionWaveType.RING -> WaveTimeline.maxCornerDistDp(oxDp, oyDp, wDp, hDp) + 110f
            DistortionWaveType.VERTICAL -> hDp + 180f
            DistortionWaveType.HORIZONTAL -> wDp + 180f
        }
        val radius = maxSpan * moved
        val cols = WaveTimeline.srgb4(palette)

        runCatching {
            shader.setFloatUniform("uSize", wDp, hDp)
            shader.setFloatUniform("uDensity", density)
            shader.setFloatUniform("uFront", oxDp, oyDp, radius, energy)
            shader.setFloatUniform("uWaveMeta", modeF, p * 2.1f, glow, rim)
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
    val sparkles = remember { WaveTimeline.makeSparkles(42) }

    Canvas(modifier = modifier.fillMaxSize()) {
        val wPx = size.width
        val hPx = size.height
        if (wPx < 4f || hPx < 4f) return@Canvas
        val wDp = wPx / density
        val hDp = hPx / density
        val isLight = !isDark

        // 1. Sleek, Tight 7-Lump OKLab Ambient Aurora Rim (hugs outer bezel cleanly!)
        if (auroraEnabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && auroraShader != null && auroraBrush != null) {
                val pal = WaveTimeline.paletteFor(palette, isLight)
                val cornerDp = 34f
                val pulse = 0.24f
                WaveTimeline.fillRimLumps(timeSec, wDp, hDp, cornerDp, pulse, lumpsBuf)
                auroraShader.setFloatUniform("uSize", wDp, hDp)
                auroraShader.setFloatUniform("uDensity", density)
                auroraShader.setFloatUniform("uTime", timeSec)
                auroraShader.setFloatUniform("uCorner", cornerDp)
                auroraShader.setFloatUniform("uRimWidth", 7.5f)
                auroraShader.setFloatUniform("uStrength", if (isDark) 0.64f else 0.44f)
                auroraShader.setFloatUniform("uPulse", pulse)
                auroraShader.setFloatUniform("uHairW", if (palette == AuroraPalette.MONO && isLight) 0f else 1.2f)
                auroraShader.setFloatUniform("uHairO", if (isDark) 0.72f else 0.48f)
                auroraShader.setFloatUniform("uHairWhite", 0.72f)
                auroraShader.setFloatUniform("uLight", if (isLight) 1f else 0f)
                for (i in 0 until WaveTimeline.LUMPS) {
                    val c = pal.colors[i]
                    auroraShader.setFloatUniform("uPal$i", c[0], c[1], c[2])
                    auroraShader.setFloatUniform("uLump$i", lumpsBuf[i * 3], lumpsBuf[i * 3 + 1], lumpsBuf[i * 3 + 2])
                }
                drawRect(brush = auroraBrush)
            } else {
                val strokePx = 3.dp.toPx()
                val accent = Color(palette.accentHex)
                drawRect(
                    brush = Brush.sweepGradient(listOf(accent, Color(0xFF0A84FF), Color(0xFF9E44FF), accent)),
                    style = Stroke(width = strokePx)
                )
            }
        }

        // 2. Subtle Starry Particles trailing inside the wave (`6884.mp4` 00:10.000!)
        if (waveActive) {
            val ox = waveOriginPx?.x ?: (wPx * 0.5f)
            val oy = waveOriginPx?.y ?: (hPx * 0.5f)
            val p = waveProgress.coerceIn(0f, 1f)
            val moved = WaveTimeline.easeOutCubic(p)
            val fade = WaveTimeline.smooth(0f, 0.08f, p) * (1f - WaveTimeline.smooth(0.55f, 0.96f, p))
            val pColor = if (isDark) Color(0xFFDCE8FF) else Color(palette.accentHex)
            val maxR = max(
                max(hypot(ox, oy), hypot(wPx - ox, oy)),
                max(hypot(ox, hPx - oy), hypot(wPx - ox, hPx - oy))
            )

            for (sp in sparkles) {
                val twinkle = 0.35f + 0.65f * sin(p * 20f + sp.phase)
                val alpha = (fade * twinkle * (if (isDark) 0.70f else 0.52f)).coerceIn(0f, 1f)
                if (alpha <= 0.02f) continue
                val pos = when (waveType) {
                    DistortionWaveType.RING -> {
                        val rPx = maxR * moved * sp.pace
                        Offset(ox + cos(sp.angle) * rPx, oy + sin(sp.angle) * rPx)
                    }
                    DistortionWaveType.VERTICAL -> {
                        val yPx = hPx * (moved * sp.pace)
                        val xPx = wPx * (0.06f + 0.88f * sp.colFrac) + sin(p * 8f + sp.phase) * 12f * density
                        Offset(xPx, yPx)
                    }
                    DistortionWaveType.HORIZONTAL -> {
                        val xPx = wPx * (moved * sp.pace)
                        val yPx = hPx * (0.06f + 0.88f * sp.colFrac) + sin(p * 8f + sp.phase) * 12f * density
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
