package com.mail.my.ui.shaders

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.mail.my.data.settings.AuroraPalette
import kotlin.math.PI

// Saturated 120Hz Android 13+ AGSL Aurora Rim + Radial Wave Reveal Shader
private const val AURORA_RIM_AGSL = """
uniform float2 uSize;
uniform float uTime;
uniform float uStrength;
uniform float uIsDark;
uniform float3 uC0;
uniform float3 uC1;
uniform float3 uC2;
uniform float3 uC3;
uniform float uWaveProg;

const float PI = 3.14159265;

float sdRoundBox(float2 p, float2 b, float r) {
  float2 q = abs(p) - b + r;
  return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float3 samplePalette(float t) {
  float x = fract(t) * 4.0;
  int i = int(floor(x));
  float f = fract(x);
  f = f * f * (3.0 - 2.0 * f);
  if (i == 0) return mix(uC0, uC1, f);
  if (i == 1) return mix(uC1, uC2, f);
  if (i == 2) return mix(uC2, uC3, f);
  return mix(uC3, uC0, f);
}

half4 main(float2 fragCoord) {
  float2 safeSize = max(uSize, float2(2.0));
  float2 halfSize = safeSize * 0.5;
  float2 p = fragCoord - halfSize;
  float minDim = min(safeSize.x, safeSize.y);
  float cornerR = min(minDim * 0.12, 92.0);
  float d = sdRoundBox(p, halfSize, cornerR);
  float inset = max(-d, 0.0);

  float angle = atan(p.y / safeSize.y, p.x / safeSize.x);
  float u = angle / (2.0 * PI) + uTime * 0.14;
  float3 col = samplePalette(u + inset * 0.0008);

  float luma = dot(col, float3(0.2126, 0.7152, 0.0722));
  col = clamp(mix(float3(luma), col, 1.48), 0.0, 1.0);

  float outA = 0.0;
  float3 outCol = col;

  if (uStrength > 0.005) {
    float waveMod = 0.78 + 0.22 * sin(angle * 3.0 - uTime * 2.4) + 0.14 * cos(angle * 5.0 + uTime * 1.7);
    float bandW = minDim * 0.075 * max(waveMod, 0.45);
    float k = inset / max(bandW, 8.0);
    float outerFade = 1.0 - smoothstep(bandW * 0.3, bandW * 3.0, inset);
    float glow = exp(-k * k) * outerFade;
    float hair = 1.0 - smoothstep(1.2, 4.2, inset);
    float breath = 0.88 + 0.12 * sin(uTime * 1.6);
    float rimA = clamp((glow * 0.74 + hair * 0.88) * uStrength * breath, 0.0, 1.0);
    outCol = mix(col, mix(col, float3(1.0), uIsDark > 0.5 ? 0.20 : 0.10), hair * 0.45);
    outA = max(outA, rimA);
  }

  if (uWaveProg > 0.001 && uWaveProg < 0.999) {
    float maxR = length(halfSize) * 1.25;
    float radius = uWaveProg * maxR;
    float dist = length(p);
    float ringW = minDim * 0.22;
    float delta = (dist - radius) / max(ringW, 24.0);
    float ring = exp(-delta * delta);
    float fade = (1.0 - smoothstep(0.68, 1.0, uWaveProg)) * smoothstep(0.0, 0.08, uWaveProg);
    float waveA = clamp(ring * fade * 0.85, 0.0, 1.0);
    float3 waveCol = samplePalette(angle / (2.0 * PI) - uWaveProg * 0.85 + 0.25);
    float wl = dot(waveCol, float3(0.2126, 0.7152, 0.0722));
    waveCol = clamp(mix(float3(wl), waveCol, 1.55), 0.0, 1.0);
    outCol = mix(outCol, waveCol, waveA);
    outA = max(outA, waveA);
  }

  if (outA <= 0.002) return half4(0.0);
  return half4(half3(outCol * outA), half(outA));
}
"""

private fun paletteColors(palette: AuroraPalette): Array<FloatArray> = when (palette) {
    AuroraPalette.COLORFUL -> arrayOf(
        floatArrayOf(0.98f, 0.20f, 0.55f),
        floatArrayOf(0.55f, 0.24f, 0.98f),
        floatArrayOf(0.06f, 0.65f, 1.00f),
        floatArrayOf(1.00f, 0.56f, 0.14f)
    )
    AuroraPalette.OCEAN -> arrayOf(
        floatArrayOf(0.04f, 0.52f, 1.00f),
        floatArrayOf(0.00f, 0.88f, 0.92f),
        floatArrayOf(0.28f, 0.34f, 0.98f),
        floatArrayOf(0.10f, 0.78f, 0.70f)
    )
    AuroraPalette.SUNSET -> arrayOf(
        floatArrayOf(1.00f, 0.24f, 0.36f),
        floatArrayOf(1.00f, 0.58f, 0.12f),
        floatArrayOf(0.92f, 0.18f, 0.66f),
        floatArrayOf(1.00f, 0.78f, 0.22f)
    )
    AuroraPalette.GREEN -> arrayOf(
        floatArrayOf(0.14f, 0.88f, 0.42f),
        floatArrayOf(0.00f, 0.84f, 0.74f),
        floatArrayOf(0.45f, 0.94f, 0.22f),
        floatArrayOf(0.06f, 0.68f, 0.56f)
    )
    AuroraPalette.MONO -> arrayOf(
        floatArrayOf(0.90f, 0.93f, 0.98f),
        floatArrayOf(0.55f, 0.62f, 0.72f),
        floatArrayOf(0.82f, 0.86f, 0.94f),
        floatArrayOf(0.42f, 0.48f, 0.58f)
    )
}

@Composable
fun AuroraWaveOverlay(
    auroraEnabled: Boolean,
    palette: AuroraPalette,
    waveTriggerId: Int,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val waveProg = remember { Animatable(0f) }
    LaunchedEffect(waveTriggerId) {
        if (waveTriggerId > 0) {
            waveProg.snapTo(0f)
            waveProg.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 920, easing = FastOutSlowInEasing)
            )
            waveProg.snapTo(0f)
        }
    }

    val active = auroraEnabled || waveProg.value > 0.001f
    if (!active) return

    val infinite = rememberInfiniteTransition(label = "aurora_time")
    val timeSec by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat() * 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 62_831, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_phase"
    )

    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(AURORA_RIM_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null) {
        val cols = remember(palette) { paletteColors(palette) }
        Canvas(modifier = modifier.fillMaxSize()) {
            if (size.width < 2f || size.height < 2f) return@Canvas
            shader.setFloatUniform("uSize", size.width, size.height)
            shader.setFloatUniform("uTime", timeSec)
            shader.setFloatUniform("uStrength", if (auroraEnabled) 1f else 0f)
            shader.setFloatUniform("uIsDark", if (isDark) 1f else 0f)
            shader.setFloatUniform("uC0", cols[0][0], cols[0][1], cols[0][2])
            shader.setFloatUniform("uC1", cols[1][0], cols[1][1], cols[1][2])
            shader.setFloatUniform("uC2", cols[2][0], cols[2][1], cols[2][2])
            shader.setFloatUniform("uC3", cols[3][0], cols[3][1], cols[3][2])
            shader.setFloatUniform("uWaveProg", waveProg.value)
            drawRect(brush = ShaderBrush(shader))
        }
    } else if (auroraEnabled) {
        val density = LocalDensity.current
        val strokePx = with(density) { 4.dp.toPx() }
        val accent = Color(palette.accentHex)
        Canvas(modifier = modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.sweepGradient(
                    listOf(accent, Color(0xFF0A84FF), Color(0xFFFF375F), accent)
                ),
                style = Stroke(width = strokePx)
            )
        }
    }
}
