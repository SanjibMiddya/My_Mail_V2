package com.mail.my.ui.shaders

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class DistortionWaveType(val id: String, val displayName: String) {
    RING("center", "Ring Wave"),
    VERTICAL("vertical", "Vertical"),
    HORIZONTAL("horizontal", "Horizontal")
}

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

float continuousRectSDF(float2 p, float2 halfSize, float radius) {
  float a = min(radius * 1.528665, min(halfSize.x, halfSize.y));
  float2 q = abs(p) - (halfSize - a);
  if (q.x <= 0.0 || q.y <= 0.0) {
    return max(abs(p.x) - halfSize.x, abs(p.y) - halfSize.y);
  }
  float n = 3.26;
  float2 u = max(q / max(a, 1.0), float2(0.0001));
  float norm = pow(pow(u.x, n) + pow(u.y, n), 1.0 / n);
  float2 gg = pow(max(u / max(norm, 0.0001), float2(0.0001)), float2(n - 1.0));
  return (norm - 1.0) * a / max(length(gg), 0.001);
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

float dither(float2 p) {
  return fract(52.9829189 * fract(dot(p, float2(0.06711056, 0.00583715)))) - 0.5;
}

half4 main(float2 fragCoord) {
  float2 safeSize = max(uSize, float2(2.0));
  float2 p = fragCoord / max(uDensity, 0.5);
  float2 c = p - safeSize * 0.5;
  float inset = max(-continuousRectSDF(c, safeSize * 0.5, uCorner), 0.0);
  float maxBand = max(uRimWidth * 6.8, uHairW * 0.5 + 2.0);
  if (inset > maxBand) return half4(0.0);

  float2 edge = perimeterAt(c, safeSize * 0.5, uCorner);
  float thickness = max(rimThickness(edge.x, edge.y), 0.08);
  float hk = inset / max(uRimWidth * thickness, 0.8);
  float hug = exp(-hk * hk);
  float shimmer = 0.5 + 0.5 * sin(uTime * 3.1 - (edge.x / edge.y) * 4.0 * PI);
  float breath = 0.82 + 0.18 * sin(uTime * 1.45);
  float outerFade = 1.0 - smoothstep(maxBand * 0.58, maxBand, inset);
  float rimA = clamp(hug * outerFade * uStrength * 1.28 * breath * mix(1.0, 0.74 + 0.26 * shimmer, uPulse), 0.0, 1.0);

  float line = 1.0 - smoothstep(uHairW * 0.5, uHairW * 0.5 + 0.85, inset);
  float hairA = line * uHairO * breath * mix(0.55, 1.0, smoothstep(0.1, 1.5, thickness)) * mix(1.0, 0.6 + 0.4 * shimmer, uPulse);
  float total = 1.0 - (1.0 - rimA) * (1.0 - hairA);
  if (total <= 0.001) return half4(0.0);

  float aroundA = (abs(c.x) < 0.001 && abs(c.y) < 0.001) ? 0.0 : atan(c.y / safeSize.y, c.x / safeSize.x);
  float3 rimLab = paletteAt(aroundA / (2.0 * PI) + uTime * (0.14 + 0.20 * uPulse) + inset * 0.002);
  rimLab.yz *= 1.65;
  float3 rgb = oklabToSRGB(rimLab);
  float auroraLuma = dot(rgb, float3(0.2126, 0.7152, 0.0722));
  rgb = clamp(mix(float3(auroraLuma), rgb, 1.42), 0.0, 1.0);
  if (hairA > 0.001) {
    float3 hairTone = mix(rgb, mix(float3(1.0), float3(0.06), uLight), uHairWhite * (0.22 + 0.28 * shimmer));
    rgb = (rgb * rimA * (1.0 - hairA) + hairTone * hairA) / max(total, 0.001);
  }
  float noise = dither(fragCoord) * 2.0 / 255.0;
  float outA = clamp(total + noise, 0.0, 1.0);
  float3 outRgb = clamp(rgb + noise, 0.0, 1.0);
  return half4(half3(outRgb * outA), half(outA));
}
"""

private const val WAVE_DISTORTION_AGSL = """
uniform shader uBackdrop;
uniform float2 uSize;
uniform float uDensity;
uniform float4 uFrontA;   // ox, oy, spine, radius
uniform float4 uFrontB;   // squash, time, energy, swell
uniform float4 uFrontC;   // gravity, glow, clearRadius, rim
uniform float4 uFrontD;   // tilt, ringFlag, hold, launchedFlag
uniform float uHairClearRadius;
uniform float uAmplitude;
uniform float uLensWidth;
uniform float uAberration;
uniform float uBlur;
uniform float uBlurAhead;
uniform float uBlurBehind;
uniform float uLead;
uniform float uTail;
uniform float uStrength;
uniform float uRimWidth;
uniform float uRimSoftness;
uniform float uCorner;
uniform float uUneven;
uniform float uPulse;
uniform float uHairW;
uniform float uHairO;
uniform float uHairWhite;
uniform float uLight;
uniform float uRevealMode;
uniform float3 uAhead;
uniform float3 uBehind;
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

float heldAt(float2 p) {
  float holdR = uFrontD.z;
  if (holdR <= 0.0) return 1.0;
  return smoothstep(holdR * 0.9, holdR * 1.8, length(p - uFrontA.xy));
}

float evalWaveD(float2 p, out float2 outN, out float2 outQ, out float2 outRaw, out float outG) {
  float2 raw = p - uFrontA.xy;
  float tilt = uFrontD.x;
  float cs = cos(tilt);
  float sn = sin(tilt);
  float2 q = float2(cs * raw.x + sn * raw.y, -sn * raw.x + cs * raw.y);
  float spine = uFrontA.z;
  float radius = uFrontA.w;
  float squash = uFrontB.x;
  float time = uFrontB.y;
  float swell = uFrontB.w;
  float mx = q.x * squash;
  float2 v = float2(max(abs(mx) - spine, 0.0), q.y);
  float l = max(length(v), 0.001);
  float sx = q.x >= 0.0 ? 1.0 : -1.0;
  float2 grad = float2(v.x * sx * squash, v.y) / l;
  float g = max(length(grad), 0.001);
  float bend = 0.0;
  if (uFrontD.y > 0.5) {
    float a = (abs(q.x) < 0.001 && abs(q.y) < 0.001) ? 0.0 : atan(q.y, q.x);
    bend = 0.62 * sin(2.0 * a + time * 1.1) + 0.38 * sin(3.0 * a - time * 1.5 + 1.7);
  } else {
    float s = mx * 0.0058;
    bend = 0.62 * sin(s + time * 1.1) + 0.38 * sin(s * 2.1 - time * 1.5 + 1.7);
  }
  float2 n = grad / g;
  outN = float2(cs * n.x - sn * n.y, sn * n.x + cs * n.y);
  outQ = q;
  outRaw = raw;
  outG = g;
  return (l - radius) / g + swell * bend;
}

float3 sampleTap(float2 pDp, float2 maxPx) {
  return uBackdrop.eval(clamp(pDp * uDensity, float2(1.0), maxPx)).rgb;
}

float3 sampleProgressive(float2 sDp, float blurRDp, float2 maxPx) {
  if (blurRDp < 0.4) {
    return sampleTap(sDp, maxPx);
  }
  float r = min(blurRDp * 0.62, 11.0);
  float r2 = r * 0.55;
  float3 acc = sampleTap(sDp, maxPx) * 0.24;
  acc += sampleTap(sDp + float2( r,  0.0), maxPx) * 0.105;
  acc += sampleTap(sDp + float2(-r,  0.0), maxPx) * 0.105;
  acc += sampleTap(sDp + float2(0.0,  r), maxPx) * 0.105;
  acc += sampleTap(sDp + float2(0.0, -r), maxPx) * 0.105;
  acc += sampleTap(sDp + float2( r2,  r2), maxPx) * 0.085;
  acc += sampleTap(sDp + float2(-r2,  r2), maxPx) * 0.085;
  acc += sampleTap(sDp + float2( r2, -r2), maxPx) * 0.085;
  acc += sampleTap(sDp + float2(-r2, -r2), maxPx) * 0.085;
  return acc;
}

float3 lensedSample(float2 sDp, float2 splitDp, float blurRDp, float2 maxPx) {
  if (dot(splitDp, splitDp) < 0.0625) {
    return sampleProgressive(sDp, blurRDp, maxPx);
  }
  float3 o = float3(0.0);
  o += sampleProgressive(sDp + splitDp * -1.0, blurRDp, maxPx) * float3(0.571, 0.0,   0.0);
  o += sampleProgressive(sDp + splitDp * -0.5, blurRDp, maxPx) * float3(0.343, 0.206, 0.0);
  o += sampleProgressive(sDp,                  blurRDp, maxPx) * float3(0.086, 0.588, 0.086);
  o += sampleProgressive(sDp + splitDp *  0.5, blurRDp, maxPx) * float3(0.0,   0.206, 0.343);
  o += sampleProgressive(sDp + splitDp *  1.0, blurRDp, maxPx) * float3(0.0,   0.0,   0.571);
  return o;
}

float continuousRectSDF(float2 p, float2 halfSize, float radius) {
  float a = min(radius * 1.528665, min(halfSize.x, halfSize.y));
  float2 q = abs(p) - (halfSize - a);
  if (q.x <= 0.0 || q.y <= 0.0) {
    return max(abs(p.x) - halfSize.x, abs(p.y) - halfSize.y);
  }
  float n = 3.26;
  float2 u = max(q / max(a, 1.0), float2(0.0001));
  float norm = pow(pow(u.x, n) + pow(u.y, n), 1.0 / n);
  float2 gg = pow(max(u / max(norm, 0.0001), float2(0.0001)), float2(n - 1.0));
  return (norm - 1.0) * a / max(length(gg), 0.001);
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

float dither(float2 p) {
  return fract(52.9829189 * fract(dot(p, float2(0.06711056, 0.00583715)))) - 0.5;
}

half4 main(float2 fragCoord) {
  float2 safeSize = max(uSize, float2(2.0));
  float2 maxPx = max(safeSize * uDensity - float2(1.0), float2(1.0));
  float2 p = fragCoord / max(uDensity, 0.5);

  float2 wn;
  float2 wq;
  float2 wraw;
  float wg;
  float d = evalWaveD(p, wn, wq, wraw, wg);
  float energy = uFrontB.z;
  float gravity = uFrontC.x;
  float held = heldAt(p);

  float u = d / max(uLensWidth * (d > 0.0 ? 0.85 : 1.5), 1.0);
  float lift = exp(-u * u);
  float r = max(length(wraw), 1.0);
  float2 swollen = wn * energy * uAmplitude * lift * held;
  float2 inward = wraw / r;
  float2 sDp = p - swollen + inward * gravity * exp(-r / 900.0) * held;
  float2 splitDp = (swollen - inward * gravity * exp(-r / 240.0) * held) * uAberration;

  float bu = d / max(d > 0.0 ? uBlurAhead : uBlurBehind, 1.0);
  float blurR = energy * uBlur * exp(-bu * bu) * held;

  float moved = max(smoothstep(0.04, 0.45, length(sDp - p)), smoothstep(0.04, 0.45, length(splitDp)));
  float own = max(moved, smoothstep(0.0, 0.65, blurR));

  float time = uFrontB.y;
  float glow = uFrontC.y;
  float rim = uFrontC.w;
  float2 c = p - safeSize * 0.5;
  float inset = max(-continuousRectSDF(c, safeSize * 0.5, uCorner), 0.0);
  bool nearEdge = rim > 0.0 && inset < max(uRimWidth * 2.2 * (1.0 + 1.9 * uUneven), uHairW * 0.5 + 1.0);

  float revealAhead = uRevealMode > 0.5 ? (uFrontD.w > 0.5 ? smoothstep(-24.0, 28.0, d) : 1.0) : 0.0;
  float effectiveOwn = uRevealMode > 0.5 ? revealAhead : own;

  if (effectiveOwn <= 0.001 && glow <= 0.0 && !nearEdge) {
    return uBackdrop.eval(fragCoord);
  }

  float3 col = float3(0.0);
  if (effectiveOwn > 0.001) {
    if (own > 0.001) {
      col = lensedSample(sDp, splitDp, blurR, maxPx);
    } else {
      col = sampleTap(p, maxPx);
    }
  }

  bool ring = uFrontD.y > 0.5;
  float turn = (abs(wq.x) < 0.001 && abs(wq.y) < 0.001) ? 0.0 : atan(wq.y, wq.x);
  float along = wq.x * 0.0068;
  float lobes = ring
    ? 0.5 + 0.5 * sin(2.0 * turn + time * 1.4) * cos(turn - time * 0.7 + 1.2)
    : 0.5 + 0.5 * sin(along * 1.3 + time * 1.4) * cos(along * 0.6 - time * 0.7 + 1.2);

  float bandA = 0.0;
  if (glow > 0.0 && d < uLead) {
    if (d >= 0.0) {
      float k = 1.0 - d / max(uLead, 1.0);
      bandA = k * k * k * (k * (k * 6.0 - 15.0) + 10.0);
    } else {
      float base = max(1.0 - clamp(-d / max(uTail * mix(0.6, 1.3, lobes), 1.0), 0.0, 1.0), 0.0);
      bandA = pow(base, 2.3);
    }
    bandA *= glow * uStrength * mix(0.6, 1.0, exp(-inset / 140.0)) * held;
  }

  float aroundA = (abs(c.x) < 0.001 && abs(c.y) < 0.001) ? 0.0 : atan(c.y / safeSize.y, c.x / safeSize.x);
  float rimA = 0.0;
  float hairA = 0.0;
  float shimmer = 0.5;
  if (nearEdge) {
    float2 edge = perimeterAt(c, safeSize * 0.5, uCorner);
    float thickness = 1.0;
    if (uUneven > 0.0) thickness = max(1.0 + (rimThickness(edge.x, edge.y) - 1.0) * uUneven, 0.04);
    float hk = inset / max(uRimWidth * thickness, 0.8);
    float hug = exp(-hk * hk);
    float reached = 1.0 - smoothstep(-uLead * 0.7, uLead * 0.5, d);
    float kept = smoothstep(-uRimSoftness, uRimSoftness, d + (uFrontA.w - uFrontC.z) / max(wg, 0.001));
    shimmer = 0.5 + 0.5 * sin(time * 3.4 - (edge.x / edge.y) * 4.0 * PI);
    rimA = hug * reached * kept * rim * mix(1.0, 0.7 + 0.3 * shimmer, uPulse);
    if (uHairW > 0.0) {
      float line = 1.0 - smoothstep(uHairW * 0.5, uHairW * 0.5 + 0.85, inset);
      float hairKept = smoothstep(-uRimSoftness, uRimSoftness, d + (uFrontA.w - uHairClearRadius) / max(wg, 0.001));
      hairA = line * reached * hairKept * rim * uHairO
        * mix(0.5, 1.0, smoothstep(0.1, 1.5, thickness))
        * mix(1.0, 0.55 + 0.45 * shimmer, uPulse);
    }
  }

  float a = 1.0 - (1.0 - bandA) * (1.0 - rimA);
  float total = 1.0 - (1.0 - a) * (1.0 - hairA);
  if (total <= 0.0005) {
    if (effectiveOwn <= 0.001) return uBackdrop.eval(fragCoord);
    float3 baseBg = uBackdrop.eval(fragCoord).rgb;
    float nd = dither(fragCoord) / 255.0;
    float3 blended = mix(baseBg, clamp(col + nd, 0.0, 1.0), effectiveOwn);
    return half4(half3(blended), half(1.0));
  }

  float flow = 0.62 + (ring ? turn / (2.0 * PI) : along * 0.2) + time * 0.13 + d * 0.0015 + (ring ? 0.0 : 0.05 * sin(wq.y * 0.009 + time));
  float3 lab = paletteAt(flow);
  float aheadK = (d - 30.0) / 50.0;
  float behindK = (d + 84.0) / 72.0;
  float coreK = (d + 8.0) / 26.0;
  lab = mix(lab, uAhead, 0.5 * exp(-(aheadK * aheadK)));
  lab = mix(lab, uBehind, 0.5 * exp(-(behindK * behindK)));
  lab.yz *= 1.42;
  lab = mix(lab, float3(0.99, 0.0, 0.0), 0.7 * (1.0 - uLight) * exp(-(coreK * coreK)));
  float3 rimLab = paletteAt(aroundA / (2.0 * PI) + time * (0.12 + 0.25 * uPulse) + inset * 0.0012);
  rimLab.yz *= 1.45;
  lab = mix(lab, rimLab, rimA / max(rimA + bandA, 0.0001));
  float3 rgb = oklabToSRGB(lab);
  if (hairA > 0.0) {
    float3 hairTone = mix(oklabToSRGB(rimLab), mix(float3(1.0), float3(0.05), uLight), uHairWhite * (0.5 + 0.5 * shimmer));
    rgb = (rgb * a * (1.0 - hairA) + hairTone * hairA) / max(total, 0.0001);
  }
  float noise = dither(fragCoord) * 2.0 / 255.0;
  float over = clamp(total + noise, 0.0, 1.0);
  float3 baseBg = uBackdrop.eval(fragCoord).rgb;
  float3 distorted = mix(baseBg, col, effectiveOwn);
  float3 outRgb = mix(distorted, clamp(rgb + noise, 0.0, 1.0), over);
  return half4(half3(outRgb), half(1.0));
}
"""

private data class WavePalette(val colors: Array<FloatArray>, val ahead: FloatArray, val behind: FloatArray)

private object WaveTimeline {
  const val LUMPS = 7
  const val COVER_ZONE = 60f
  private const val ARC_SQUASH = 1.4f
  private const val RELEASE = 0.22f
  private const val GATHERED_GLOW = 0.5f
  private const val OVERSHOOT = 100f
  private const val SETTLE_START = 0.2f
  private const val SETTLE_END = 0.55f
  private const val FAN = 0.22f
  private const val BOW = 0.3f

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

  private fun pal(raw: Array<IntArray>, ahead: IntArray, behind: IntArray): WavePalette =
    WavePalette(
      colors = Array(7) { i -> val c = raw[i % raw.size]; rgbToOklab(c[0].toFloat(), c[1].toFloat(), c[2].toFloat()) },
      ahead = rgbToOklab(ahead[0].toFloat(), ahead[1].toFloat(), ahead[2].toFloat()),
      behind = rgbToOklab(behind[0].toFloat(), behind[1].toFloat(), behind[2].toFloat())
    )

  private val DARK_PALETTES = mapOf(
    "colorful" to pal(arrayOf(intArrayOf(255,201,21),intArrayOf(126,196,255),intArrayOf(180,40,230),intArrayOf(235,100,160),intArrayOf(255,176,122),intArrayOf(154,160,255),intArrayOf(127,217,238)), intArrayOf(255,122,182), intArrayOf(90,190,255)),
    "green"    to pal(arrayOf(intArrayOf(53,186,0),intArrayOf(140,235,90),intArrayOf(0,196,110),intArrayOf(190,250,130),intArrayOf(40,160,60),intArrayOf(110,225,160),intArrayOf(90,210,40)), intArrayOf(196,255,120), intArrayOf(0,150,70)),
    "ocean"    to pal(arrayOf(intArrayOf(40,120,255),intArrayOf(90,200,255),intArrayOf(20,80,200),intArrayOf(120,230,240),intArrayOf(60,150,255),intArrayOf(150,180,255),intArrayOf(0,180,220)), intArrayOf(150,230,255), intArrayOf(30,70,220)),
    "sunset"   to pal(arrayOf(intArrayOf(255,140,60),intArrayOf(255,90,120),intArrayOf(255,200,80),intArrayOf(240,70,90),intArrayOf(255,170,120),intArrayOf(220,90,200),intArrayOf(255,120,80)), intArrayOf(255,220,120), intArrayOf(200,60,160)),
    "mono"     to pal(arrayOf(intArrayOf(240,240,245),intArrayOf(200,205,215),intArrayOf(255,255,255),intArrayOf(170,175,190),intArrayOf(225,228,235),intArrayOf(190,195,205),intArrayOf(245,245,250)), intArrayOf(255,255,255), intArrayOf(160,165,180))
  )

  private val LIGHT_PALETTES = mapOf(
    "colorful" to pal(arrayOf(intArrayOf(255,186,0),intArrayOf(70,160,255),intArrayOf(180,40,230),intArrayOf(235,90,150),intArrayOf(255,140,80),intArrayOf(120,110,255),intArrayOf(40,190,220)), intArrayOf(235,90,150), intArrayOf(70,160,255)),
    "green"    to pal(arrayOf(intArrayOf(53,186,0),intArrayOf(40,160,60),intArrayOf(0,196,110),intArrayOf(90,210,40),intArrayOf(0,150,70),intArrayOf(60,200,120),intArrayOf(70,180,20)), intArrayOf(53,186,0), intArrayOf(0,150,70)),
    "ocean"    to pal(arrayOf(intArrayOf(40,120,255),intArrayOf(20,80,200),intArrayOf(60,150,255),intArrayOf(0,140,220),intArrayOf(30,70,220),intArrayOf(90,130,255),intArrayOf(0,160,230)), intArrayOf(60,150,255), intArrayOf(30,70,220)),
    "sunset"   to pal(arrayOf(intArrayOf(255,140,60),intArrayOf(255,90,120),intArrayOf(240,150,40),intArrayOf(240,70,90),intArrayOf(255,120,80),intArrayOf(220,90,200),intArrayOf(235,100,60)), intArrayOf(255,140,60), intArrayOf(200,60,160)),
    "mono"     to pal(arrayOf(intArrayOf(150,154,162),intArrayOf(120,124,134),intArrayOf(175,178,186),intArrayOf(105,109,118),intArrayOf(140,144,152),intArrayOf(165,168,176),intArrayOf(128,132,140)), intArrayOf(175,178,186), intArrayOf(100,104,112))
  )

  fun paletteFor(name: String, isLight: Boolean): WavePalette {
    val map = if (isLight) LIGHT_PALETTES else DARK_PALETTES
    return map[name.lowercase()] ?: map["colorful"]!!
  }

  class WaveFrontState {
    var ox = 0f; var oy = 0f; var tilt = 0f; var spine = 0f; var radius = 0f
    var moved = 0f; var squash = 1f; var time = 0f; var energy = 0f; var swell = 0f
    var gravity = 0f; var glow = 0f; var clearRadius = 0f; var hairClearRadius = 0f
    var rim = 0f; var sparkle = 0f; var flying = 0f
    var launched = false; var ring = false; var sideways = false; var hold = 0f
  }

  class Particle(
    val index: Int, val column: Float, val heading: Float, val pace: Float, val drift: Float,
    val sway: Float, val swayRate: Float, val twinkleRate: Float, val phase: Float,
    val life: Float, val size: Float, val brightness: Float, val hop: Float, val hopOffset: Float
  )

  private fun bezier(x1: Float, y1: Float, x2: Float, y2: Float, x: Float): Float {
    if (x <= 0f) return 0f; if (x >= 1f) return 1f
    fun b(s: Float, a: Float, c: Float): Float {
      val r = 1f - s
      return 3f * r * r * s * a + 3f * r * s * s * c + s * s * s
    }
    var lo = 0f; var hi = 1f
    for (i in 0 until 20) {
      val s = (lo + hi) * 0.5f
      if (b(s, x1, x2) < x) lo = s else hi = s
    }
    return b((lo + hi) * 0.5f, y1, y2)
  }

  fun smooth(a: Float, b: Float, x: Float): Float {
    val t = ((x - a) / max(b - a, 0.0001f)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
  }

  private fun pHash(i: Int, n: Int, salt: Float): Float {
    val v = sin(i * 12.9898 + n * 78.233 + salt * 37.719) * 43758.5453
    return (v - floor(v)).toFloat()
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

  fun makeParticles(count: Int, particleLife: Float, particleSize: Float): Array<Particle> =
    Array(count) { k ->
      val i = k + 1
      fun scatter(step: Double): Float = ((i * step) % 1.0).toFloat()
      val small = scatter(0.5497004779)
      Particle(
        index = i,
        column = (scatter(0.7548776662) * 2f - 1f) * 0.92f,
        heading = scatter(0.7548776662) * 2f * PI.toFloat(),
        pace = 0.35f + 0.72f * sqrt(scatter(0.8191725134)),
        drift = 15f + 50f * scatter(0.6710436067),
        sway = 3f + 11f * scatter(0.4142135624),
        swayRate = 2.5f + 3.5f * scatter(0.7320508076),
        twinkleRate = 8f + 12f * scatter(0.2360679775),
        phase = scatter(0.6180339887) * 2f * PI.toFloat(),
        life = particleLife * (0.4f + 0.6f * scatter(0.6457513111)),
        size = particleSize * (0.55f + 0.45f * small * small),
        brightness = 0.3f + 0.7f * scatter(0.6055512755),
        hop = 0.16f + 0.14f * scatter(0.1231056256),
        hopOffset = scatter(0.472135955)
      )
    }

  fun durationSec(waveType: String): Float =
    if (waveType == "center") 0.25f + 3.93f else 0.5f + 2.68f

  fun computeFront(
    progress: Float,
    sx: Float, sy: Float, sw: Float, sh: Float,
    w: Float, h: Float,
    waveType: String,
    out: WaveFrontState
  ) {
    val ring = waveType == "center"
    val sideways = waveType == "horizontal"
    val anticipation = if (ring) 0.25f else 0.5f
    val travel = if (ring) 3.43f else 2.28f
    val linger = -0.35f
    val rimFade = if (ring) 2.51f else 3.03f
    val hairLinger = if (ring) 0.96f else 0.47f
    val hairFade = 3f
    val inhale = if (ring) 33.6f else 56f
    val swellMax = if (ring) 13.2f else 22f
    val rimSoftness = if (ring) 205.8f else 343f
    val gatherGlow = if (ring) 0f else 0.33f
    val rimStrength = if (ring) 0.6f else 0.82f
    val pull = if (ring) 14.4f else 24f

    val dur = durationSec(waveType)
    val t = progress.coerceIn(0f, 1f) * dur
    val sinceLaunch = t - anticipation
    val gathered = smooth(0f, anticipation, t)
    val x = (sinceLaunch / travel).coerceIn(0f, 1f)
    val moved = bezier(0.22f, 1f, 0.36f, 1f, x)
    val fullSquash = if (ring) 1f else ARC_SQUASH
    val midX = sx + sw * 0.5f
    val midY = sy + sh * 0.5f
    val startRadius = min(sw, sh) * 0.5f
    val length = if (sideways) sh else sw
    val startSpine = if (ring) 0f else max(0f, length * 0.5f - startRadius)
    val turned = if (sideways) (PI * 0.5).toFloat() else 0f
    val opening = smooth(0f, 0.45f, moved)
    val cs = cos(turned); val sn = sin(turned)

    var reach = 0f
    for (i in 0 until 4) {
      val dx = (if ((i and 1) != 0) w else 0f) - midX
      val dy = (if ((i and 2) != 0) h else 0f) - midY
      reach = max(reach, hypot((cs * dx + sn * dy) * fullSquash, -sn * dx + cs * dy))
    }
    val crossed = reach + (swellMax + COVER_ZONE) * fullSquash
    val settling = 1f - smooth(SETTLE_START, SETTLE_END, x)
    val radius = if (sinceLaunch < 0f) startRadius + inhale * (1f - gathered) else startRadius + (crossed + OVERSHOOT - startRadius) * moved
    val gatheredGlowAmt = min(GATHERED_GLOW * gatherGlow, 1f)
    val clearStart = startRadius - rimSoftness
    val clearEnd = reach + (rimSoftness + swellMax) * fullSquash

    out.ox = midX; out.oy = midY; out.tilt = turned
    out.spine = startSpine * (1f - opening)
    out.radius = radius; out.moved = moved
    out.squash = 1f + (fullSquash - 1f) * smooth(0f, 0.5f, moved)
    out.time = t; out.energy = smooth(0f, 0.05f, x) * settling
    out.swell = swellMax * smooth(0f, 0.3f, moved)
    out.gravity = pull * gathered * (1f - smooth(0f, RELEASE, sinceLaunch))
    out.glow = if (sinceLaunch < 0f) gatheredGlowAmt * gathered else (gatheredGlowAmt + (1f - gatheredGlowAmt) * smooth(0f, 0.07f, x)) * settling
    out.clearRadius = clearStart + (clearEnd - clearStart) * bezier(0.42f, 0f, 0.58f, 1f, ((sinceLaunch - linger) / rimFade).coerceIn(0f, 1f))
    out.hairClearRadius = clearStart + (clearEnd - clearStart) * bezier(0.42f, 0f, 0.58f, 1f, ((sinceLaunch - linger - hairLinger) / hairFade).coerceIn(0f, 1f))
    out.rim = rimStrength * smooth(0f, 0.1f, x) * (1f - smooth(0.9f, 1f, t / dur))
    out.sparkle = smooth(0f, anticipation * 0.35f, t)
    out.flying = max(sinceLaunch, 0f)
    out.launched = sinceLaunch > 0f
    out.ring = ring; out.sideways = sideways
    out.hold = if (ring) startRadius else 0f
  }

  fun computeParticle(
    p: Particle, f: WaveFrontState,
    sx: Float, sy: Float, sw: Float, sh: Float,
    outXYA: FloatArray
  ) {
    val ring = f.ring
    val anticipation = if (ring) 0.25f else 0.5f
    val gatherDots = if (ring) 0f else 1f
    val pGap = if (ring) 11f else 24f
    val pFlight = if (ring) 18f else 30f
    val pReach = if (ring) 90f else 150f
    val spread = if (ring) 0.64f else 1f
    val twinkle = 0.5f + 0.5f * sin(f.time * p.twinkleRate + p.phase)
    val glint = p.brightness * (0.7f + 0.3f * twinkle)
    val midX = sx + sw * 0.5f; val midY = sy + sh * 0.5f

    if (!f.launched) {
      val hops = f.time / p.hop + p.hopOffset
      val count = floor(hops).toInt()
      val along = hops - count
      val hopping = smooth(0f, 0.25f, along) * (1f - smooth(0.55f, 1f, along))
      val ending = 1f - smooth(anticipation * 0.75f, anticipation, f.time)
      val a = f.sparkle * hopping * ending * glint * gatherDots
      val half = (if (f.sideways) sh else sw) * 0.5f
      val face = (if (f.sideways) sw else sh) * 0.5f
      val x = (pHash(p.index, count, 1f) * 2f - 1f) * (half + 24f)
      val nearest = pGap + pFlight
      val away = nearest + max(pReach - nearest, 0f) * pHash(p.index, count, 2f)
      val corner = min(sw, sh) * 0.5f
      val far = face + away
      val landing = x.coerceIn(-half + corner, half - corner)
      val startX = if (f.sideways) midX + far else midX + x
      val startY = if (f.sideways) midY + x else midY - far
      val dx = (if (f.sideways) midX + face else midX + landing) - startX
      val dy = (if (f.sideways) midY + landing else midY - face) - startY
      val len = max(hypot(dx, dy), 1f)
      val travelled = pFlight * along * along
      outXYA[0] = startX + (dx / len) * travelled
      outXYA[1] = startY + (dy / len) * travelled
      outXYA[2] = a
      return
    }
    val burning = 1f - smooth(p.life * 0.55f, p.life, f.flying)
    val a = burning * glint
    val swaying = p.sway * sin(p.swayRate * f.flying + p.phase) * min(f.flying / 0.25f, 1f)
    if (ring) {
      val edge = min(sw, sh) * 0.5f
      val d = edge + ((f.radius - edge) * p.pace + p.drift * f.flying) * spread
      val dx = cos(p.heading); val dy = sin(p.heading)
      outXYA[0] = f.ox + dx * d - dy * swaying
      outXYA[1] = f.oy + dy * d + dx * swaying
      outXYA[2] = a
      return
    }
    val start = min(sw, sh) * 0.5f
    val widening = 1f + FAN * f.moved * p.pace * spread
    val xx = ((p.column * (if (f.sideways) sh else sw)) * 0.5f) * widening + swaying
    val h = (start + (f.radius - start) * p.pace * spread) * (1f - BOW * p.column * p.column) + p.drift * f.flying * spread
    val cs = cos(f.tilt); val sn = sin(f.tilt)
    outXYA[0] = f.ox + cs * xx + sn * h
    outXYA[1] = f.oy + sn * xx - cs * h
    outXYA[2] = a
  }
}


private fun AuroraPalette.toWaveKey(): String = when (this) {
    AuroraPalette.COLORFUL -> "colorful"
    AuroraPalette.OCEAN -> "ocean"
    AuroraPalette.SUNSET -> "sunset"
    AuroraPalette.GREEN -> "green"
    AuroraPalette.MONO -> "mono"
}

/**
 * Applies the authentic `liquid-glass-main` / Jakub Antalik 120Hz AGSL Distortion Wave
 * directly onto the live Compose UI tree using Android 13+ `RenderEffect.createRuntimeShaderEffect`.
 *
 * When `waveProgress` is 0f or 1f (idle), returns `this` with ZERO GPU overhead.
 */
@Composable
fun Modifier.distortionWaveEffect(
    waveProgress: Float,
    waveType: DistortionWaveType,
    palette: AuroraPalette,
    isDark: Boolean
): Modifier {
    if (waveProgress <= 0.001f || waveProgress >= 0.999f || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return this
    }
    val density = LocalDensity.current.density.coerceAtLeast(1f)
    val shader = remember {
        runCatching { RuntimeShader(WAVE_DISTORTION_AGSL) }.getOrNull()
    } ?: return this
    val frontState = remember { WaveTimeline.WaveFrontState() }
    val lumpsBuf = remember { FloatArray(WaveTimeline.LUMPS * 3) }

    return this.graphicsLayer {
        val wPx = size.width
        val hPx = size.height
        if (wPx < 4f || hPx < 4f) {
            renderEffect = null
            return@graphicsLayer
        }
        val wDp = wPx / density
        val hDp = hPx / density
        val isLight = !isDark
        val typeId = waveType.id
        val ring = typeId == "center"
        val sw = if (ring) 54f else wDp * 0.42f
        val sh = if (ring) 54f else 48f
        val sx = (wDp - sw) * 0.5f
        val sy = if (ring) (hDp - sh) * 0.5f else if (typeId == "vertical") hDp - sh - 34f else (hDp - sh) * 0.5f

        WaveTimeline.computeFront(
            progress = waveProgress,
            sx = sx, sy = sy, sw = sw, sh = sh,
            w = wDp, h = hDp,
            waveType = typeId,
            out = frontState
        )

        val pal = WaveTimeline.paletteFor(palette.toWaveKey(), isLight)
        val cornerDp = 36f
        val pulse = 0.35f + 0.65f * frontState.energy
        WaveTimeline.fillRimLumps(frontState.time, wDp, hDp, cornerDp, pulse, lumpsBuf)
        val lightMult = if (isLight) 0.78f else 1.0f

        shader.setFloatUniform("uSize", wDp, hDp)
        shader.setFloatUniform("uDensity", density)
        shader.setFloatUniform("uFrontA", frontState.ox, frontState.oy, frontState.spine, frontState.radius)
        shader.setFloatUniform("uFrontB", frontState.squash, frontState.time, frontState.energy, frontState.swell)
        shader.setFloatUniform("uFrontC", frontState.gravity, frontState.glow, frontState.clearRadius, frontState.rim)
        shader.setFloatUniform("uFrontD", frontState.tilt, if (ring) 1f else 0f, frontState.hold, if (frontState.launched) 1f else 0f)
        shader.setFloatUniform("uHairClearRadius", frontState.hairClearRadius)
        shader.setFloatUniform("uAmplitude", if (ring) 22f else 34f)
        shader.setFloatUniform("uLensWidth", if (ring) 92f else 150f)
        shader.setFloatUniform("uAberration", if (ring) 0.55f else 0.82f)
        shader.setFloatUniform("uBlur", (if (ring) 10.5f else 17f) * (if (isLight) 0.40f else 1f))
        shader.setFloatUniform("uBlurAhead", if (ring) 54f else 90f)
        shader.setFloatUniform("uBlurBehind", (if (ring) 144f else 240f) * (if (isLight) 0.5f else 1f))
        shader.setFloatUniform("uLead", if (ring) 78f else 130f)
        shader.setFloatUniform("uTail", if (ring) 180f else 300f)
        shader.setFloatUniform("uStrength", (if (ring) 0.92f else 0.95f) * lightMult)
        shader.setFloatUniform("uRimWidth", 14f)
        shader.setFloatUniform("uRimSoftness", if (ring) 205.8f else 343f)
        shader.setFloatUniform("uCorner", cornerDp)
        shader.setFloatUniform("uUneven", 1f)
        shader.setFloatUniform("uPulse", pulse)
        shader.setFloatUniform("uHairW", if (palette == AuroraPalette.MONO && isLight) 0f else 1.6f)
        shader.setFloatUniform("uHairO", 0.90f * lightMult)
        shader.setFloatUniform("uHairWhite", 0.90f)
        shader.setFloatUniform("uLight", if (isLight) 1f else 0f)
        shader.setFloatUniform("uRevealMode", 0f)
        shader.setFloatUniform("uAhead", pal.ahead[0], pal.ahead[1], pal.ahead[2])
        shader.setFloatUniform("uBehind", pal.behind[0], pal.behind[1], pal.behind[2])
        for (i in 0 until WaveTimeline.LUMPS) {
            val c = pal.colors[i]
            shader.setFloatUniform("uPal$i", c[0], c[1], c[2])
            shader.setFloatUniform("uLump$i", lumpsBuf[i * 3], lumpsBuf[i * 3 + 1], lumpsBuf[i * 3 + 2])
        }

        renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "uBackdrop").asComposeRenderEffect()
    }
}

/**
 * Full-screen 120Hz 7-Lump OKLab Saturated Aurora Rim overlay + twinkling wave particles.
 * Ported 1:1 from `liquid-glass-main` with boosted OKLab chroma (1.65x) & vibrance (1.42x).
 */
@Composable
fun AuroraWaveOverlay(
    auroraEnabled: Boolean,
    palette: AuroraPalette,
    waveProgress: Float,
    waveType: DistortionWaveType,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val waveActive = waveProgress > 0.001f && waveProgress < 0.999f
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
            runCatching { RuntimeShader(AURORA_RIM_AGSL) }.getOrNull()
        } else null
    }
    val auroraBrush = remember(auroraShader) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && auroraShader != null) {
            ShaderBrush(auroraShader)
        } else null
    }
    val lumpsBuf = remember { FloatArray(WaveTimeline.LUMPS * 3) }
    val particles = remember { WaveTimeline.makeParticles(36, 1.45f, 2.4f) }
    val frontState = remember { WaveTimeline.WaveFrontState() }
    val pXYA = remember { FloatArray(3) }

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
                val pal = WaveTimeline.paletteFor(palette.toWaveKey(), isLight)
                val cornerDp = 36f
                val pulse = 0.25f
                WaveTimeline.fillRimLumps(timeSec, wDp, hDp, cornerDp, pulse, lumpsBuf)
                auroraShader.setFloatUniform("uSize", wDp, hDp)
                auroraShader.setFloatUniform("uDensity", density)
                auroraShader.setFloatUniform("uTime", timeSec)
                auroraShader.setFloatUniform("uCorner", cornerDp)
                auroraShader.setFloatUniform("uRimWidth", 15f)
                auroraShader.setFloatUniform("uStrength", if (isDark) 0.86f else 0.58f)
                auroraShader.setFloatUniform("uPulse", pulse)
                auroraShader.setFloatUniform("uHairW", if (palette == AuroraPalette.MONO && isLight) 0f else 1.7f)
                auroraShader.setFloatUniform("uHairO", if (isDark) 0.90f else 0.60f)
                auroraShader.setFloatUniform("uHairWhite", 0.85f)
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

        // 2. Twinkling Distortion Wave Particles (matching website preview!)
        if (waveActive) {
            val typeId = waveType.id
            val ring = typeId == "center"
            val sw = if (ring) 54f else wDp * 0.42f
            val sh = if (ring) 54f else 48f
            val sx = (wDp - sw) * 0.5f
            val sy = if (ring) (hDp - sh) * 0.5f else if (typeId == "vertical") hDp - sh - 34f else (hDp - sh) * 0.5f
            WaveTimeline.computeFront(waveProgress, sx, sy, sw, sh, wDp, hDp, typeId, frontState)
            val pColor = if (isDark) Color.White else Color(palette.accentHex)
            for (pt in particles) {
                WaveTimeline.computeParticle(pt, frontState, sx, sy, sw, sh, pXYA)
                val alpha = pXYA[2].coerceIn(0f, 1f) * (if (isDark) 0.90f else 0.72f)
                if (alpha > 0.02f) {
                    val cx = pXYA[0] * density
                    val cy = pXYA[1] * density
                    if (cx in -20f..(wPx + 20f) && cy in -20f..(hPx + 20f)) {
                        drawCircle(
                            color = pColor.copy(alpha = alpha),
                            radius = pt.size * density,
                            center = androidx.compose.ui.geometry.Offset(cx, cy)
                        )
                    }
                }
            }
        }
    }
}
