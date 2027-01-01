package com.mail.my.ui.screens

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.render.drawBackdrop
import io.github.neoruaa.glasmio.glass.render.effects.blur
import io.github.neoruaa.glasmio.glass.render.effects.lens
import io.github.neoruaa.glasmio.glass.render.effects.vibrancy
import io.github.neoruaa.glasmio.glass.render.highlight.Highlight
import io.github.neoruaa.glasmio.glass.render.highlight.HighlightStyle
import io.github.neoruaa.glasmio.glass.render.shadow.Shadow
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioActivityIndicator
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG_WELCOME = "MyMailWelcome"

private enum class SlidePhase { IDLE, PENDING, SUCCESS }

// Post-confirm gravity lean shader (pulls the Welcome page smoothly toward the confirmed blue checkmark)
private const val WELCOME_GATHER_AGSL = """
uniform shader uBackdrop;
uniform float2 uSize;
uniform float uDensity;
uniform float2 uOrigin;
uniform float uGather;
uniform float uHaze;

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

// Deep Midnight-Indigo / Cobalt Circular Reveal Shader transitioning Welcome cleanly into live Inbox
private const val WELCOME_REVEAL_AGSL = """
uniform shader uBackdrop;
uniform float2 uSize;
uniform float uDensity;
uniform float4 uFront;     // ox, oy, radius, energy (dp)
uniform float4 uWaveMeta;  // timeSec, glow, isLight, rimFade

const float PI = 3.14159265;

float3 sampleCobaltPal(float t) {
  float x = fract(t) * 3.0;
  int i = int(clamp(floor(x), 0.0, 2.0));
  float f = fract(x);
  f = f * f * (3.0 - 2.0 * f);
  float3 c0 = float3(0.18, 0.48, 1.00);
  float3 c1 = float3(0.42, 0.30, 0.98);
  float3 c2 = float3(0.28, 0.68, 1.00);
  if (i == 0) return mix(c0, c1, f);
  if (i == 1) return mix(c1, c2, f);
  return mix(c2, c0, f);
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

  float wobble = 8.0 * (0.62 * sin(2.0 * angle + time * 1.4) + 0.38 * sin(3.0 * angle - time * 1.8 + 1.3));
  float d = (len - radius) + wobble * energy;

  float welcomeMask = smoothstep(-22.0, 26.0, d);
  float darkCoreA = (1.0 - smoothstep(-26.0, 14.0, d)) * smoothstep(-135.0, -34.0, d) * glow * (isLight > 0.5 ? 0.42 : 0.84);

  float ringA = 0.0;
  if (glow > 0.005 && d < 86.0 && d > -115.0) {
    float k = d / (d >= 0.0 ? 48.0 : 64.0);
    ringA = exp(-k * k) * glow * (isLight > 0.5 ? 0.52 : 0.76);
  }

  float2 c = p - safeSize * 0.5;
  float2 q = abs(c) - (safeSize * 0.5 - 30.0);
  float inset = max(-(min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - 30.0), 0.0);
  float edgeRimA = 0.0;
  if (rimFade > 0.005 && inset < 26.0 && d < 24.0) {
    float ek = inset / 8.5;
    float passed = 1.0 - smoothstep(-40.0, 24.0, d);
    edgeRimA = exp(-ek * ek) * passed * rimFade * (isLight > 0.5 ? 0.36 : 0.58);
  }

  if (welcomeMask <= 0.002 && darkCoreA <= 0.003 && ringA <= 0.003 && edgeRimA <= 0.003) {
    return half4(0.0);
  }

  if (d > 110.0 && ringA <= 0.003 && edgeRimA <= 0.003) {
    return uBackdrop.eval(fragCoord);
  }

  float u = d / 78.0;
  float lift = exp(-u * u);
  float2 bend = n * (energy * 14.0 * lift);
  float blurR = energy * 8.5 * lift;
  float3 welcomeCol = softBlur9(p - bend, blurR, maxPx);

  float flow = angle / (2.0 * PI) + time * 0.14 + d * 0.002;
  float3 waveCol = sampleCobaltPal(flow);
  float3 coreCol = isLight > 0.5 ? float3(0.14, 0.18, 0.36) : float3(0.022, 0.036, 0.100);
  float glowOver = clamp(1.0 - (1.0 - ringA) * (1.0 - edgeRimA), 0.0, 1.0);
  float baseA = clamp(1.0 - (1.0 - welcomeMask) * (1.0 - darkCoreA), 0.0, 1.0);
  float3 basePremul = welcomeCol * welcomeMask + coreCol * darkCoreA * (1.0 - welcomeMask);
  float outA = clamp(1.0 - (1.0 - baseA) * (1.0 - glowOver), 0.0, 1.0);
  float3 premulRgb = basePremul * (1.0 - glowOver) + waveCol * glowOver;
  return half4(half3(premulRgb), half(outA));
}
"""

private fun smoothStep(a: Float, b: Float, x: Float): Float {
    val t = ((x - a) / max(b - a, 0.0001f)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

@Composable
fun Modifier.welcomeWaveRevealEffect(
    revealProgress: Float,
    originPx: Offset?,
    isDark: Boolean
): Modifier {
    val density = LocalDensity.current.density.coerceAtLeast(1f)
    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(WELCOME_REVEAL_AGSL) }
                .onFailure { Log.e(TAG_WELCOME, "WELCOME_REVEAL_AGSL compile failed", it) }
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
            val maxR = max(
                max(hypot(oxDp, oyDp), hypot(wDp - oxDp, oyDp)),
                max(hypot(oxDp, hDp - oyDp), hypot(wDp - oxDp, hDp - oyDp))
            ) + 140f
            val moved = smoothStep(0f, 1f, p)
            val radius = maxR * moved
            val energy = smoothStep(0f, 0.08f, p) * (1f - smoothStep(0.58f, 0.96f, p))
            val glow = smoothStep(0f, 0.06f, p) * (1f - smoothStep(0.62f, 0.98f, p))
            val rimFade = smoothStep(0.18f, 0.42f, p) * (1f - smoothStep(0.76f, 1f, p))

            runCatching {
                shader.setFloatUniform("uSize", wDp, hDp)
                shader.setFloatUniform("uDensity", density)
                shader.setFloatUniform("uFront", oxDp, oyDp, radius, energy)
                shader.setFloatUniform("uWaveMeta", p * 2.0f, glow, if (isDark) 0f else 1f, rimFade)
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
private fun Modifier.welcomeGatherLeanEffect(
    gather: Float,
    haze: Float,
    originPx: Offset?
): Modifier {
    val density = LocalDensity.current.density.coerceAtLeast(1f)
    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(WELCOME_GATHER_AGSL) }
                .onFailure { Log.e(TAG_WELCOME, "WELCOME_GATHER_AGSL compile failed", it) }
                .getOrNull()
        } else null
    }

    return this.graphicsLayer {
        val g = gather.coerceIn(0f, 1.5f)
        val h = haze.coerceIn(0f, 1.2f)
        if (g <= 0.002f && h <= 0.002f) {
            renderEffect = null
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
        }
    }
}

/**
 * Minimal iOS 27 Welcome Screen powered by Glasmio 0.1.8's native optical backdrop renderer:
 * - Clean empty canvas with exact hero text `"Mail that\nbends every..."`.
 * - Chunky `96.dp` membrane-swelling slider track + `88.dp` Glasmio `drawBackdrop` crystal thumb
 *   that swells `1.22x` on drag and refracts the shimmering `"Slide to explore"` label.
 * - Idle nudge moves ONLY the `>` thumb (`idleNudgeX`) — hero text stays 100% still while idle,
 *   dragging, and during `"Opening"` (which pulses softly with Glasmio's native `GlasmioActivityIndicator`).
 * - Upon confirm (Apple Blue `✓`), the page smoothly leans toward the checkmark (`500ms`) and
 *   launches the midnight-indigo circular wave reveal into the stationary live Inbox!
 */
@Composable
fun WelcomeScreen(
    isDark: Boolean,
    onEnterInboxFromOrigin: (originPx: Offset) -> Unit
) {
    val colors = GlasmioTheme.colors
    val appearance = GlasmioTheme.appearance
    val trackBackdrop = rememberLayerBackdrop()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val trackH = 96.dp
    val swellHeadroom = 20.dp
    val hostH = trackH + swellHeadroom * 2
    val thumbSize = 88.dp
    val thumbPad = 4.dp

    val trackHPx = with(density) { trackH.toPx() }
    val headroomPx = with(density) { swellHeadroom.toPx() }
    val thumbSizePx = with(density) { thumbSize.toPx() }
    val thumbPadPx = with(density) { thumbPad.toPx() }

    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    var sliderEndOriginPx by remember { mutableStateOf<Offset?>(null) }

    val dragX = remember { Animatable(0f) }
    val idleNudgeX = remember { Animatable(0f) }
    val velocityStretch = remember { Animatable(0f) }
    val collapseAnim = remember { Animatable(0f) }
    val confirmPop = remember { Animatable(0f) }
    val confirmGatherAnim = remember { Animatable(0f) }

    var phase by remember { mutableStateOf(SlidePhase.IDLE) }
    var hasTouched by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }

    val maxDragPx = (trackWidthPx - thumbSizePx - thumbPadPx * 2f).coerceAtLeast(1f)
    val along = (dragX.value / maxDragPx).coerceIn(0f, 1f)
    val userAlong = if (hasTouched) along else 0f

    // Idle Nudge Hint: gently nudges ONLY the `>` thumb every 4.2s until first touch
    LaunchedEffect(hasTouched, phase, maxDragPx) {
        if (hasTouched || phase != SlidePhase.IDLE) return@LaunchedEffect
        delay(1350L)
        while (isActive && !hasTouched && phase == SlidePhase.IDLE) {
            val nudgePx = with(density) { 22.dp.toPx() }.coerceAtMost(maxDragPx * 0.25f)
            idleNudgeX.animateTo(nudgePx, spring(dampingRatio = 0.72f, stiffness = 320f))
            idleNudgeX.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 260f))
            delay(4200L)
        }
    }

    val membraneSwell by animateFloatAsState(
        targetValue = if (isDragging && phase == SlidePhase.IDLE) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.44f, stiffness = 360f),
        label = "membrane_swell"
    )

    val inf = rememberInfiniteTransition(label = "welcome_shimmer")
    val shimmerPhase by inf.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    val activeGather = confirmGatherAnim.value.coerceIn(0f, 1.40f)
    val activeHaze = (confirmGatherAnim.value * 0.72f).coerceIn(0f, 0.98f)
    val bg = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val useGlass = appearance.usesRefraction

    val collapse = collapseAnim.value.coerceIn(0f, 1f)
    val openingAlpha = ((collapse - 0.42f) / 0.45f).coerceIn(0f, 1f) * (1f - (activeGather / 1.32f).coerceIn(0f, 1f) * 0.35f)

    Box(modifier = Modifier.fillMaxSize().background(bg)) {
        // Sibling 1: Clean Pulled Hero Page (100% still until confirm; leans smoothly toward blue checkmark on confirm!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .welcomeGatherLeanEffect(
                    gather = activeGather,
                    haze = activeHaze,
                    originPx = sliderEndOriginPx
                )
                .background(bg)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
                    .padding(bottom = 172.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Mail that\nbends every...",
                    fontFamily = IosTypography.fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 42.sp,
                    lineHeight = 46.sp,
                    letterSpacing = (-1.15).sp,
                    textAlign = TextAlign.Center,
                    color = colors.content
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Native Liquid Glass email for Android.",
                    fontFamily = IosTypography.fontFamily,
                    fontSize = 15.5.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    color = colors.secondaryContent
                )
            }

            // Shimmering "Opening" label inside Sibling 1 so it leans WITH the hero page when confirmed!
            if (openingAlpha > 0.01f && phase != SlidePhase.IDLE) {
                val baseOp = colors.content.copy(alpha = 0.50f)
                val peakOp = colors.content.copy(alpha = 0.98f)
                val o0 = (shimmerPhase - 0.25f).coerceIn(0f, 1f)
                val o1 = shimmerPhase.coerceIn(0f, 1f)
                val o2 = (shimmerPhase + 0.25f).coerceIn(0f, 1f)
                val openBrush = Brush.horizontalGradient(
                    colorStops = arrayOf(0f to baseOp, o0 to baseOp, o1 to peakOp, o2 to baseOp, 1f to baseOp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                        .padding(top = 156.dp)
                        .fillMaxWidth()
                        .height(hostH),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = if (phase == SlidePhase.SUCCESS) "Opened" else "Opening",
                        fontFamily = IosTypography.fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        letterSpacing = (-0.25).sp,
                        style = if (phase == SlidePhase.SUCCESS) {
                            TextStyle(color = colors.content.copy(alpha = openingAlpha))
                        } else {
                            TextStyle(brush = openBrush)
                        },
                        modifier = Modifier
                            .padding(end = trackH + 18.dp)
                            .graphicsLayer { alpha = openingAlpha }
                    )
                }
            }
        }

        // Sibling 2: Chunky iOS `xl` Membrane-Swelling Slider powered by Glasmio's native `drawBackdrop`!
        val trackBg = if (isDark) Color(0xFF1A1B1F) else Color(0xFFEBEFF5)
        val trackBorder = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f)

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp)
                .padding(top = 156.dp)
                .fillMaxWidth()
                .height(hostH)
                .onGloballyPositioned { coords ->
                    val b = coords.boundsInRoot()
                    trackWidthPx = b.width
                    sliderEndOriginPx = Offset(b.right - trackHPx * 0.5f, b.top + b.height * 0.5f)
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val fullW = trackWidthPx.coerceAtLeast(trackHPx + 1f)
            val leftInsetPx = (fullW - trackHPx) * collapse
            val curTrackW = (fullW - leftInsetPx).coerceAtLeast(trackHPx)
            val visualThumbX = dragX.value + (if (hasTouched) 0f else idleNudgeX.value)
            val thumbCenterX = thumbPadPx + visualThumbX + thumbSizePx * 0.5f

            val speedBoost = 1f + 0.65f * abs(velocityStretch.value).coerceIn(0f, 1f)
            val bulgeAmpPx = (membraneSwell * (1f - collapse) * trackHPx * 0.115f * speedBoost).coerceIn(0f, headroomPx - 1f)
            val bulgeReachPx = (thumbSizePx * 0.72f).coerceAtLeast(24f)

            val membraneShape = remember(leftInsetPx, curTrackW, thumbCenterX, bulgeAmpPx, bulgeReachPx, trackHPx, headroomPx) {
                GenericShape { _, _ ->
                    buildMembraneTrackPath(
                        path = this,
                        leftX = leftInsetPx,
                        rightX = leftInsetPx + curTrackW,
                        topY = headroomPx,
                        trackH = trackHPx,
                        thumbCenterX = thumbCenterX,
                        bulgeAmp = bulgeAmpPx,
                        bulgeReach = bulgeReachPx
                    )
                }
            }

            // Track Surface + Shimmering Label (captured into Glasmio's native LayerBackdrop!)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(if (useGlass) Modifier.layerBackdrop(trackBackdrop) else Modifier),
                contentAlignment = Alignment.CenterStart
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val p = Path()
                    buildMembraneTrackPath(
                        path = p,
                        leftX = leftInsetPx,
                        rightX = leftInsetPx + curTrackW,
                        topY = headroomPx,
                        trackH = trackHPx,
                        thumbCenterX = thumbCenterX,
                        bulgeAmp = bulgeAmpPx,
                        bulgeReach = bulgeReachPx
                    )
                    drawPath(path = p, color = trackBg)
                    drawPath(path = p, color = trackBorder, style = Stroke(width = 0.85.dp.toPx()))
                }

                val labelFade = ((1f - userAlong * 0.72f) * (1f - (collapse * 2.6f).coerceIn(0f, 1f))).coerceIn(0f, 1f)
                if (labelFade > 0.015f) {
                    val baseText = colors.content.copy(alpha = if (isDark) 0.44f else 0.42f)
                    val peakText = colors.content.copy(alpha = if (isDark) 0.98f else 0.92f)
                    val s0 = (shimmerPhase - 0.22f).coerceIn(0f, 1f)
                    val s1 = shimmerPhase.coerceIn(0f, 1f)
                    val s2 = (shimmerPhase + 0.22f).coerceIn(0f, 1f)
                    val shimmerBrush = Brush.horizontalGradient(
                        colorStops = arrayOf(0f to baseText, s0 to baseText, s1 to peakText, s2 to baseText, 1f to baseText)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(membraneShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Slide to explore",
                            fontFamily = IosTypography.fontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 20.sp,
                            letterSpacing = (-0.3).sp,
                            style = TextStyle(brush = shimmerBrush),
                            modifier = Modifier
                                .padding(start = 52.dp)
                                .graphicsLayer {
                                    alpha = labelFade
                                    translationX = userAlong * 14f * density.density
                                }
                        )
                    }
                }
            }

            // Glasmio Native Optical Crystal Thumb (Rest = crisp white disc; Held/Dragging = 1.22x crystal magnifying lens!)
            val crystalMorph = (membraneSwell * (1f - collapse)).coerceIn(0f, 1f)
            val discColor by animateColorAsState(
                targetValue = when (phase) {
                    SlidePhase.IDLE -> {
                        val restAlpha = if (isDark) 0.24f else 0.94f
                        val clearAlpha = if (isDark) 0.04f else 0.06f
                        Color.White.copy(alpha = (restAlpha + (clearAlpha - restAlpha) * crystalMorph).coerceIn(0.03f, 0.96f))
                    }
                    SlidePhase.PENDING -> Color.White.copy(alpha = 0.96f)
                    SlidePhase.SUCCESS -> colors.accent
                },
                animationSpec = tween(durationMillis = 160),
                label = "welcome_disc_color"
            )

            val thumbSwellScale = 1f + crystalMorph * 0.22f + confirmPop.value * 0.12f
            val vSt = abs(velocityStretch.value).coerceIn(0f, 1f) * (1f - collapse)

            val thumbSurfaceMod = if (useGlass && phase == SlidePhase.IDLE) {
                Modifier.drawBackdrop(
                    backdrop = trackBackdrop,
                    shape = { CircleShape },
                    effects = {
                        vibrancy()
                        val bDp = 2.4f * (1f - crystalMorph * 0.80f)
                        if (bDp > 0.35f) blur(bDp.dp.toPx())
                        lens(
                            refractionHeight = (14f + 8f * crystalMorph).dp.toPx(),
                            refractionAmount = (22f + 16f * crystalMorph).dp.toPx(),
                            depthEffect = true,
                            chromaticAberration = true
                        )
                    },
                    highlight = {
                        Highlight(
                            width = (1.0f + 0.35f * crystalMorph).dp,
                            alpha = if (isDark) 0.94f else 1.0f,
                            style = HighlightStyle.Default
                        )
                    },
                    shadow = {
                        Shadow(
                            radius = (12f + 8f * crystalMorph).dp,
                            offset = DpOffset(0.dp, (4f + 3f * crystalMorph).dp),
                            color = Color.Black.copy(alpha = if (isDark) 0.42f else 0.18f)
                        )
                    },
                    onDrawSurface = { drawRect(discColor) }
                )
            } else {
                Modifier
                    .clip(CircleShape)
                    .background(discColor)
                    .border(
                        width = if (phase == SlidePhase.IDLE) 1.dp else 0.dp,
                        color = if (phase == SlidePhase.IDLE) {
                            if (isDark) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.10f)
                        } else Color.Transparent,
                        shape = CircleShape
                    )
            }

            Box(
                modifier = Modifier
                    .padding(start = thumbPad)
                    .offset { IntOffset(visualThumbX.roundToInt(), 0) }
                    .size(thumbSize)
                    .graphicsLayer {
                        scaleX = thumbSwellScale * (1f + vSt * 0.14f)
                        scaleY = thumbSwellScale * (1f - vSt * 0.08f)
                    }
                    .then(thumbSurfaceMod)
                    .pointerInput(maxDragPx, phase) {
                        if (phase != SlidePhase.IDLE) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = {
                                hasTouched = true
                                isDragging = true
                                scope.launch { idleNudgeX.snapTo(0f) }
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onHorizontalDrag = { _, delta ->
                                val next = (dragX.value + delta).coerceIn(0f, maxDragPx)
                                val vNorm = (delta / 26f).coerceIn(-1f, 1f)
                                scope.launch {
                                    dragX.snapTo(next)
                                    velocityStretch.snapTo(vNorm)
                                }
                            },
                            onDragEnd = {
                                isDragging = false
                                scope.launch {
                                    velocityStretch.animateTo(0f, spring(dampingRatio = 0.80f, stiffness = 420f))
                                }
                                if (dragX.value >= maxDragPx * 0.72f) {
                                    phase = SlidePhase.PENDING
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    scope.launch {
                                        launch {
                                            dragX.animateTo(
                                                maxDragPx,
                                                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f)
                                            )
                                        }
                                        collapseAnim.animateTo(
                                            targetValue = 1f,
                                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 280f)
                                        )
                                        delay(420L)

                                        phase = SlidePhase.SUCCESS
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        launch {
                                            confirmPop.animateTo(1f, spring(dampingRatio = 0.60f, stiffness = 440f))
                                            confirmPop.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 360f))
                                        }
                                        confirmGatherAnim.animateTo(
                                            targetValue = 1.32f,
                                            animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
                                        )
                                        delay(380L)
                                        val origin = sliderEndOriginPx ?: Offset(860f, 1400f)
                                        onEnterInboxFromOrigin(origin)
                                    }
                                } else {
                                    scope.launch {
                                        dragX.animateTo(0f, spring(dampingRatio = 0.76f, stiffness = 340f))
                                    }
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                                scope.launch {
                                    velocityStretch.animateTo(0f, spring(dampingRatio = 0.80f, stiffness = 420f))
                                    dragX.animateTo(0f, spring(dampingRatio = 0.76f, stiffness = 340f))
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = phase,
                    transitionSpec = {
                        (fadeIn(tween(170)) + scaleIn(initialScale = 0.68f)) togetherWith fadeOut(tween(110))
                    },
                    label = "welcome_thumb_glyph"
                ) { st ->
                    when (st) {
                        SlidePhase.IDLE -> SfIcon(
                            systemName = "chevron.right",
                            contentDescription = "Slide to explore",
                            tint = colors.content,
                            size = 28.dp,
                            weight = FontWeight.SemiBold
                        )
                        SlidePhase.PENDING -> GlasmioActivityIndicator(
                            color = Color(0xFF14151A),
                            size = 28.dp
                        )
                        SlidePhase.SUCCESS -> SfIcon(
                            systemName = "checkmark",
                            contentDescription = "Opened",
                            tint = Color.White,
                            size = 28.dp,
                            weight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private fun buildMembraneTrackPath(
    path: Path,
    leftX: Float,
    rightX: Float,
    topY: Float,
    trackH: Float,
    thumbCenterX: Float,
    bulgeAmp: Float,
    bulgeReach: Float
) {
    val width = (rightX - leftX).coerceAtLeast(trackH)
    val r = trackH * 0.5f
    val straightStart = leftX + r
    val straightEnd = (leftX + width - r).coerceAtLeast(straightStart)

    fun rise(x: Float): Float {
        if (bulgeAmp <= 0.05f) return 0f
        val dx = (x - thumbCenterX) / bulgeReach
        return bulgeAmp * exp(-(dx * dx))
    }

    val startRise = rise(straightStart)
    val endRise = rise(straightEnd)
    val steps = if (bulgeAmp > 0.05f && straightEnd - straightStart > 2f) 24 else 1

    path.moveTo(straightStart, topY - startRise)
    for (i in 1..steps) {
        val t = i.toFloat() / steps
        val x = straightStart + (straightEnd - straightStart) * t
        path.lineTo(x, topY - rise(x))
    }
    path.arcTo(
        rect = Rect(straightEnd - r, topY - endRise, straightEnd + r, topY + trackH + endRise),
        startAngleDegrees = -90f,
        sweepAngleDegrees = 180f,
        forceMoveTo = false
    )
    for (i in (steps - 1) downTo 0) {
        val t = i.toFloat() / steps
        val x = straightStart + (straightEnd - straightStart) * t
        path.lineTo(x, topY + trackH + rise(x))
    }
    path.arcTo(
        rect = Rect(straightStart - r, topY - startRise, straightStart + r, topY + trackH + startRise),
        startAngleDegrees = 90f,
        sweepAngleDegrees = 180f,
        forceMoveTo = false
    )
    path.close()
}
