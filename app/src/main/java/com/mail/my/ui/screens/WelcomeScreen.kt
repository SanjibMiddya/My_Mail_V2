package com.mail.my.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.StrokeCap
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
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.Shadow
import com.mail.my.data.settings.GlassSurfaceStyle
import com.mail.my.ui.shaders.pageGatherLeanEffect
import com.mail.my.ui.theme.IosFontFamily
import com.mail.my.ui.theme.LocalAppColors
import com.mail.my.ui.theme.LocalLiquidGlassConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt

private enum class SlidePhase { IDLE, PENDING, SUCCESS }

/**
 * Clean, Minimal, Pixel-Accurate iOS 27 `GlassSlideToConfirm` Welcome Screen (`6884.mp4`):
 * - Completely clean top & bottom (ZERO debug labels, ZERO skip buttons, ZERO top bars).
 * - Hero title: `"Mail that\nbends every..."` + crisp subtle subtitle.
 * - Authentic `xl` iOS slider proportions (`96.dp` tall track, `88.dp` crystal glass thumb,
 *   `32.dp` chevron, `20.sp` shimmering `"Slide to explore"`, zero colored progress bar).
 * - Idle hint nudge: nudges the `>` thumb subtly every `4.2s` until first touch to guide the user.
 * - Live membrane track swell: top & bottom track walls bulge smoothly around the dragged thumb!
 * - Collapse choreography: track draws smoothly from left into a circle -> `"Opening"` + white
 *   glowing disc & rotating spinner -> Apple Blue (`#0A84FF`) + white `✓` pop -> Radial Wave Reveal!
 */
@Composable
fun WelcomeScreen(
    isDark: Boolean,
    onEnterInboxFromOrigin: (originPx: Offset) -> Unit
) {
    val colors = LocalAppColors.current
    val glassConfig = LocalLiquidGlassConfig.current
    val trackBackdrop = rememberLayerBackdrop()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    // Exact `xl` specs from `glass-slide-to-confirm.tsx` (`h-24` = 96dp, `size-[88px]` = 88dp, pad = 4dp)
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
    val pressSwell = remember { Animatable(0f) }     // 0..1 membrane & lens swell on hold/drag
    val velocityStretch = remember { Animatable(0f) } // -1..1 liquid droplet stretch
    val collapseAnim = remember { Animatable(0f) }    // 0 = full track, 1 = collapsed circle at right end
    val confirmPop = remember { Animatable(0f) }      // gentle 1.12x checkmark scale pop
    val confirmHoldGather = remember { Animatable(0f) }

    var phase by remember { mutableStateOf(SlidePhase.IDLE) }
    var hasTouched by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }

    val maxDragPx = (trackWidthPx - thumbSizePx - thumbPadPx * 2f).coerceAtLeast(1f)
    val along = (dragX.value / maxDragPx).coerceIn(0f, 1f)

    // Idle Nudge Hint (`HINT_EVERY = 4200ms`): shows the user to hold & drag `>` before first touch!
    LaunchedEffect(hasTouched, phase, maxDragPx) {
        if (hasTouched || phase != SlidePhase.IDLE) return@LaunchedEffect
        delay(1350L)
        while (isActive && !hasTouched && phase == SlidePhase.IDLE) {
            val nudgePx = with(density) { 22.dp.toPx() }.coerceAtMost(maxDragPx * 0.25f)
            launch {
                pressSwell.animateTo(0.45f, spring(dampingRatio = 0.75f, stiffness = 360f))
                pressSwell.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = 280f))
            }
            dragX.animateTo(nudgePx, spring(dampingRatio = 0.72f, stiffness = 320f))
            dragX.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 260f))
            delay(4200L)
        }
    }

    // Smooth membrane spring (`MEMBRANE`: gentle wobble when pressing/releasing!)
    val membraneSwell by animateFloatAsState(
        targetValue = if (isDragging && phase == SlidePhase.IDLE) 1f else pressSwell.value,
        animationSpec = spring(dampingRatio = 0.44f, stiffness = 360f),
        label = "membrane_swell"
    )

    // Continuous shimmer across "Slide to explore" + rotating spinner angle for `Opening`
    val inf = rememberInfiniteTransition(label = "welcome_inf")
    val shimmerPhase by inf.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    val spinnerAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinner_deg"
    )

    // Whole-page gravity lean (`pullPage` + `glass-gather.ts`) toward slider right end!
    val curvedPull = along.pow(1.35f)
    val activeGather = (curvedPull * 1.15f + confirmHoldGather.value * 0.25f).coerceIn(0f, 1.42f)
    val activeHaze = (curvedPull * 0.85f + confirmHoldGather.value * 0.22f).coerceIn(0f, 1.05f)

    val bg = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val railColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
    val useGlass = glassConfig.buttonsAndPillsStyle != GlassSurfaceStyle.SOLID

    Box(modifier = Modifier.fillMaxSize().background(bg)) {
        // Sibling 1: Completely Clean Pulled Hero Page (bends smoothly toward slider right end!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pageGatherLeanEffect(
                    gather = activeGather,
                    haze = activeHaze,
                    originPx = sliderEndOriginPx
                )
                .background(bg)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Subtle architectural vertical hairline rails (`6884.mp4`)
            Box(Modifier.align(Alignment.CenterStart).padding(start = 16.dp).width(0.75.dp).fillMaxSize().background(railColor))
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 16.dp).width(0.75.dp).fillMaxSize().background(railColor))

            // Centered Hero Copy (zero top/bottom preview clutter!)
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
                    fontFamily = IosFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 42.sp,
                    lineHeight = 46.sp,
                    letterSpacing = (-1.15).sp,
                    textAlign = TextAlign.Center,
                    color = colors.label
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Native Liquid Glass email for Android.",
                    fontFamily = IosFontFamily,
                    fontSize = 15.5.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    color = colors.secondaryLabel
                )
            }
        }

        // Sibling 2: Chunky iOS `xl` Membrane-Swelling Slider (`96.dp` tall track, `88.dp` crystal thumb!)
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
            val collapse = collapseAnim.value.coerceIn(0f, 1f)
            val fullW = trackWidthPx.coerceAtLeast(trackHPx + 1f)
            val leftInsetPx = (fullW - trackHPx) * collapse
            val curTrackW = (fullW - leftInsetPx).coerceAtLeast(trackHPx)
            val thumbCenterX = thumbPadPx + dragX.value + thumbSizePx * 0.5f

            // Membrane bell amplitude (grows on press/drag + drag speed, flattens cleanly as track collapses)
            val speedBoost = 1f + 0.65f * abs(velocityStretch.value).coerceIn(0f, 1f)
            val bulgeAmpPx = (membraneSwell * (1f - collapse) * trackHPx * 0.115f * speedBoost).coerceIn(0f, headroomPx - 1f)
            val bulgeReachPx = (thumbSizePx * 0.72f).coerceAtLeast(24f)

            // Dynamic Gaussian Membrane-Swollen Capsule Shape (`bed.style.clipPath` from `glass-slide-to-confirm.tsx`!)
            val membraneShape = remember(leftInsetPx, curTrackW, thumbCenterX, bulgeAmpPx, bulgeReachPx, trackHPx, headroomPx) {
                GenericShape { size, _ ->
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

            // "Opening" label sitting smoothly to the left of the collapsing circle (`6884.mp4` 00:06.5 -> 00:09.5!)
            val openingAlpha = ((collapse - 0.42f) / 0.45f).coerceIn(0f, 1f)
            if (openingAlpha > 0.01f && phase != SlidePhase.IDLE) {
                Text(
                    text = "Opening",
                    fontFamily = IosFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    letterSpacing = (-0.25).sp,
                    color = colors.label.copy(alpha = openingAlpha * 0.92f),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = trackH + 18.dp)
                )
            }

            // Track Surface + Shimmering Label (captured into `trackBackdrop` so the crystal glass thumb refracts it!)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(if (useGlass) Modifier.layerBackdrop(trackBackdrop) else Modifier),
                contentAlignment = Alignment.CenterStart
            ) {
                // Membrane-Swollen Track Fill & Rim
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

                // Shimmering "Slide to explore" label (clipped cleanly to the collapsing track!)
                val labelFade = ((1f - along * 0.72f) * (1f - (collapse * 2.6f).coerceIn(0f, 1f))).coerceIn(0f, 1f)
                if (labelFade > 0.015f) {
                    val baseText = colors.label.copy(alpha = if (isDark) 0.44f else 0.42f)
                    val peakText = colors.label.copy(alpha = if (isDark) 0.98f else 0.92f)
                    val s0 = (shimmerPhase - 0.22f).coerceIn(0f, 1f)
                    val s1 = shimmerPhase.coerceIn(0f, 1f)
                    val s2 = (shimmerPhase + 0.22f).coerceIn(0f, 1f)
                    val shimmerBrush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0f to baseText,
                            s0 to baseText,
                            s1 to peakText,
                            s2 to baseText,
                            1f to baseText
                        )
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(membraneShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Slide to explore",
                            fontFamily = IosFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 20.sp,
                            letterSpacing = (-0.3).sp,
                            style = TextStyle(brush = shimmerBrush),
                            modifier = Modifier
                                .padding(start = 52.dp)
                                .graphicsLayer {
                                    alpha = labelFade
                                    translationX = along * 14f * density.density
                                }
                        )
                    }
                }
            }

            // Authentic `8706.mp4` Thumb: Rest = clean white disc; Held/Dragging = HUGE 1.22x crystal-clear magnifying glass lens!
            val crystalMorph = (membraneSwell * (1f - collapse)).coerceIn(0f, 1f)
            val discColor by animateColorAsState(
                targetValue = when (phase) {
                    SlidePhase.IDLE -> {
                        val restAlpha = if (isDark) 0.24f else 0.94f
                        val clearAlpha = if (isDark) 0.04f else 0.06f
                        val a = restAlpha + (clearAlpha - restAlpha) * crystalMorph
                        Color.White.copy(alpha = a.coerceIn(0.03f, 0.96f))
                    }
                    SlidePhase.PENDING -> Color.White.copy(alpha = 0.96f)
                    SlidePhase.SUCCESS -> Color(0xFF0A84FF)
                },
                animationSpec = tween(durationMillis = 150),
                label = "disc_color"
            )

            // Swells to 1.22x (taller than track walls, exact `8706.mp4` 00:02–00:18!) while held/dragged!
            val thumbSwellScale = 1f + crystalMorph * 0.22f + confirmPop.value * 0.12f
            val vSt = abs(velocityStretch.value).coerceIn(0f, 1f) * (1f - collapse)
            val thumbShape = CircleShape

            val thumbSurfaceMod = if (useGlass && phase == SlidePhase.IDLE) {
                Modifier.drawBackdrop(
                    backdrop = trackBackdrop,
                    shape = { thumbShape },
                    effects = {
                        vibrancy()
                        val bDp = 2.6f * (1f - crystalMorph * 0.80f)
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
                    onDrawSurface = {
                        drawRect(discColor)
                    }
                )
            } else {
                Modifier
                    .clip(thumbShape)
                    .background(discColor)
                    .border(
                        width = if (phase == SlidePhase.IDLE) 1.dp else 0.dp,
                        color = if (phase == SlidePhase.IDLE) {
                            if (isDark) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.10f)
                        } else Color.Transparent,
                        shape = thumbShape
                    )
            }

            Box(
                modifier = Modifier
                    .padding(start = thumbPad)
                    .offset { IntOffset(dragX.value.roundToInt(), 0) }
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
                                        // 1. Snap thumb to end & smoothly collapse track into right circle (`Opening` + white spinner!)
                                        launch {
                                            dragX.animateTo(
                                                maxDragPx,
                                                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f)
                                            )
                                        }
                                        launch {
                                            confirmHoldGather.animateTo(1f, tween(durationMillis = 300))
                                        }
                                        collapseAnim.animateTo(
                                            targetValue = 1f,
                                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 280f)
                                        )
                                        delay(420L)

                                        // 2. Morph white spinner -> vibrant Apple Blue `#0A84FF` + white `✓` + gentle pop!
                                        phase = SlidePhase.SUCCESS
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        launch {
                                            confirmPop.animateTo(1f, spring(dampingRatio = 0.60f, stiffness = 440f))
                                            confirmPop.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 360f))
                                        }
                                        delay(380L)

                                        // 3. Fire true dark-core indigo/blue circular Wave Reveal directly from blue checkmark!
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
                    label = "thumb_phase_glyph"
                ) { st ->
                    when (st) {
                        SlidePhase.IDLE -> {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Slide to explore",
                                tint = colors.label,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        SlidePhase.PENDING -> {
                            // Crisp dark rotating iOS spinner arc inside the luminous white disc (`6884.mp4` 00:06.5)
                            Canvas(modifier = Modifier.size(30.dp)) {
                                val stroke = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(
                                    color = Color(0xFF14151A).copy(alpha = 0.16f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = stroke
                                )
                                drawArc(
                                    color = Color(0xFF14151A),
                                    startAngle = spinnerAngle,
                                    sweepAngle = 250f,
                                    useCenter = false,
                                    style = stroke
                                )
                            }
                        }
                        SlidePhase.SUCCESS -> {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Opened",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Builds the exact Gaussian membrane-swollen capsule track path (`glass-slide-to-confirm.tsx` L584–L602).
 * At `bulgeAmp == 0f` it is a pure rounded pill; while held/dragged the top & bottom walls bulge smoothly
 * outward around `thumbCenterX` like an elastic liquid membrane.
 */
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
    // Right semicircle (expands vertically by `endRise` if thumb is near right cap!)
    path.arcTo(
        rect = Rect(
            left = straightEnd - r,
            top = topY - endRise,
            right = straightEnd + r,
            bottom = topY + trackH + endRise
        ),
        startAngleDegrees = -90f,
        sweepAngleDegrees = 180f,
        forceMoveTo = false
    )
    for (i in (steps - 1) downTo 0) {
        val t = i.toFloat() / steps
        val x = straightStart + (straightEnd - straightStart) * t
        path.lineTo(x, topY + trackH + rise(x))
    }
    // Left semicircle
    path.arcTo(
        rect = Rect(
            left = straightStart - r,
            top = topY - startRise,
            right = straightStart + r,
            bottom = topY + trackH + startRise
        ),
        startAngleDegrees = 90f,
        sweepAngleDegrees = 180f,
        forceMoveTo = false
    )
    path.close()
}
