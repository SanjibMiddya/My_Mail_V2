package com.mail.my.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.mail.my.ui.components.IosLiquidGlassCircleButton
import com.mail.my.ui.shaders.pageGatherLeanEffect
import com.mail.my.ui.theme.IosFontFamily
import com.mail.my.ui.theme.LocalAppColors
import com.mail.my.ui.theme.LocalLiquidGlassConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Authentic `liquid-glass-main` Landing / Welcome Experience:
 * - Dragging the Liquid Glass thumb right pulls the ENTIRE Welcome page & hero typography
 *   toward the right end of the track (`pageGatherLeanEffect`, ported from `pullPage` + `glass-gather.ts`).
 * - Shimmering light band glides continuously across "Slide to explore" right underneath the clear glass thumb.
 * - Completing the slide snaps the thumb to the right end, morphs `>` into `✓` for a `340ms` beat,
 *   and launches the true circular Wave Reveal from that exact slider end into the live Inbox!
 */
@Composable
fun WelcomeScreen(
    isDark: Boolean,
    onToggleThemeFromOrigin: (originPx: Offset) -> Unit,
    onEnterInboxFromOrigin: (originPx: Offset) -> Unit
) {
    val colors = LocalAppColors.current
    val glassConfig = LocalLiquidGlassConfig.current
    val welcomeBackdrop = rememberLayerBackdrop()
    val trackBackdrop = rememberLayerBackdrop()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val trackH = 78.dp
    val thumbSize = 66.dp
    val thumbPad = 6.dp
    val thumbSizePx = with(density) { thumbSize.toPx() }
    val thumbPadPx = with(density) { thumbPad.toPx() }

    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    var sliderEndOriginPx by remember { mutableStateOf<Offset?>(null) }
    var themeBtnOriginPx by remember { mutableStateOf<Offset?>(null) }
    var skipBtnOriginPx by remember { mutableStateOf<Offset?>(null) }

    val dragX = remember { Animatable(0f) }
    val velocityStretch = remember { Animatable(0f) }
    val confirmHoldGather = remember { Animatable(0f) }
    var confirmed by remember { mutableStateOf(false) }

    val maxDragPx = (trackWidthPx - thumbSizePx - thumbPadPx * 2f).coerceAtLeast(1f)
    val along = (dragX.value / maxDragPx).coerceIn(0f, 1f)

    // Exact website `pullPage` gravity curve: whole page leans inward toward slider right end!
    val curvedPull = along.pow(1.45f)
    val activeGather = (curvedPull * 1.18f + confirmHoldGather.value * 0.28f).coerceIn(0f, 1.45f)
    val activeHaze = (curvedPull * 0.90f + confirmHoldGather.value * 0.25f).coerceIn(0f, 1.1f)

    val shimmerTransition = rememberInfiniteTransition(label = "slide_shimmer")
    val shimmerPhase by shimmerTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    val bg = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val railColor = if (isDark) Color.White.copy(alpha = 0.085f) else Color.Black.copy(alpha = 0.075f)
    val useGlass = glassConfig.buttonsAndPillsStyle != GlassSurfaceStyle.SOLID

    Box(modifier = Modifier.fillMaxSize().background(bg)) {
        // Sibling 1: Pulled Welcome Page (Hero typography, subtitle, rails & brand bend toward right slider end!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pageGatherLeanEffect(
                    gather = activeGather,
                    haze = activeHaze,
                    originPx = sliderEndOriginPx
                )
                .then(
                    if (glassConfig.needsButtonsLiveBackdrop) Modifier.layerBackdrop(welcomeBackdrop)
                    else Modifier
                )
                .background(bg)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Subtle architectural vertical hairline rails
            Box(Modifier.align(Alignment.CenterStart).padding(start = 16.dp).width(0.75.dp).fillMaxSize().background(railColor))
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 16.dp).width(0.75.dp).fillMaxSize().background(railColor))

            // Brand header (top-left)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 26.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF0A84FF), Color(0xFF5E5CE6)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mail,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "My Mail",
                        fontFamily = IosFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = colors.label
                    )
                    Text(
                        text = "v2.0 Native Compose",
                        fontFamily = IosFontFamily,
                        fontSize = 11.5.sp,
                        color = colors.secondaryLabel
                    )
                }
            }

            // Center hero typography (sits above the slider and bends right as you drag!)
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp)
                    .padding(bottom = 140.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Mail that\nbends the glass.",
                    fontFamily = IosFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 42.sp,
                    lineHeight = 45.sp,
                    letterSpacing = (-1.1).sp,
                    textAlign = TextAlign.Center,
                    color = colors.label
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "100% Native Kotlin & Jetpack Compose.\nTrue 120Hz Liquid Glass refraction.",
                    fontFamily = IosFontFamily,
                    fontSize = 15.5.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    color = colors.secondaryLabel
                )
            }

            // Bottom footer caption
            Text(
                text = "My Mail · Native Engine",
                fontFamily = IosFontFamily,
                fontSize = 12.5.sp,
                color = colors.secondaryLabel,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 26.dp, vertical = 22.dp)
            )
        }

        // Sibling 2: Interactive Glass Slide-to-Explore Track + Floating Chrome (OUTSIDE pull & backdrop!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 26.dp, vertical = 14.dp)
        ) {
            // Top-right Theme Toggle (records exact screen coordinates for button-anchored Ring wave!)
            IosLiquidGlassCircleButton(
                icon = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                contentDescription = "Toggle theme",
                onClick = {
                    val origin = themeBtnOriginPx ?: Offset(900f, 160f)
                    onToggleThemeFromOrigin(origin)
                },
                backdrop = welcomeBackdrop,
                size = 40.dp,
                iconSize = 19.dp,
                iconTint = colors.label,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .onGloballyPositioned { coords ->
                        val b = coords.boundsInRoot()
                        themeBtnOriginPx = Offset(b.center.x, b.center.y)
                    }
            )

            // Center-bottom GlassSlideToConfirm Track (stays crisp while the entire page bends toward its right end!)
            val trackBg = if (isDark) Color(0xFF1A1C22) else Color(0xFFF0F2F7)
            val trackBorder = if (isDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.09f)
            val trailColor = if (confirmed) Color(0xFF30D158) else Color(0xFF0A84FF)

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 152.dp)
                    .fillMaxWidth()
                    .height(trackH)
                    .onGloballyPositioned { coords ->
                        val b = coords.boundsInRoot()
                        trackWidthPx = b.width
                        // Exact `sweepFrom` slider right-end center (`box.right - box.height / 2`)!
                        sliderEndOriginPx = Offset(b.right - b.height * 0.5f, b.top + b.height * 0.5f)
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                // Track Layer (captured into trackBackdrop so the crystal glass thumb refracts the shimmer text!)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(CircleShape)
                        .then(if (useGlass) Modifier.layerBackdrop(trackBackdrop) else Modifier)
                        .background(trackBg)
                        .border(0.75.dp, trackBorder, CircleShape),
                    contentAlignment = Alignment.CenterStart
                ) {
                    // Luminous progress fill trailing behind the glass thumb
                    val fillFrac = ((dragX.value + thumbSizePx * 0.55f) / trackWidthPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                    if (along > 0.01f || confirmed) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(if (confirmed) 1f else fillFrac)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            trailColor.copy(alpha = if (isDark) 0.22f else 0.16f),
                                            trailColor.copy(alpha = if (isDark) 0.42f else 0.28f)
                                        )
                                    )
                                )
                        )
                    }

                    // Shimmering "Slide to explore" label
                    val labelAlpha = if (confirmed) 0.92f else (1f - along * 1.15f).coerceIn(0f, 1f)
                    if (labelAlpha > 0.02f) {
                        val baseText = colors.label.copy(alpha = if (isDark) 0.46f else 0.42f)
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
                        Text(
                            text = if (confirmed) "Welcome" else "Slide to explore",
                            fontFamily = IosFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 17.sp,
                            letterSpacing = (-0.2).sp,
                            style = androidx.compose.ui.text.TextStyle(
                                brush = if (confirmed) null else shimmerBrush,
                                color = if (confirmed) colors.label else Color.Unspecified
                            ),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(start = if (confirmed) 0.dp else 24.dp)
                                .graphicsLayer { alpha = labelAlpha }
                        )
                    }
                }

                // True Liquid Glass Crystal Draggable Thumb (refracts the track & text underneath!)
                val thumbShape = CircleShape
                val thumbModifier = if (useGlass) {
                    Modifier.drawBackdrop(
                        backdrop = trackBackdrop,
                        shape = { thumbShape },
                        effects = {
                            vibrancy()
                            blur(1.5.dp.toPx())
                            lens(
                                refractionHeight = 14.dp.toPx(),
                                refractionAmount = 24.dp.toPx(),
                                depthEffect = true,
                                chromaticAberration = true
                            )
                        },
                        highlight = {
                            Highlight(
                                width = 1.0.dp,
                                alpha = if (isDark) 0.90f else 0.98f,
                                style = HighlightStyle.Default
                            )
                        },
                        shadow = {
                            Shadow(
                                radius = 12.dp,
                                offset = DpOffset(0.dp, 4.dp),
                                color = Color.Black.copy(alpha = if (isDark) 0.34f else 0.16f)
                            )
                        },
                        onDrawSurface = {
                            val tint = if (confirmed) {
                                Color(0xFF30D158).copy(alpha = 0.84f)
                            } else if (isDark) {
                                Color.White.copy(alpha = 0.14f)
                            } else {
                                Color.White.copy(alpha = 0.34f)
                            }
                            drawRect(tint)
                        }
                    )
                } else {
                    Modifier
                        .clip(thumbShape)
                        .background(if (confirmed) Color(0xFF30D158) else if (isDark) Color(0xFF2C2C2E) else Color.White)
                        .border(1.dp, if (isDark) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.10f), thumbShape)
                }

                Box(
                    modifier = Modifier
                        .padding(start = thumbPad)
                        .offset { IntOffset(dragX.value.roundToInt(), 0) }
                        .size(thumbSize)
                        .graphicsLayer {
                            val st = abs(velocityStretch.value).coerceIn(0f, 1f)
                            scaleX = 1f + st * 0.085f
                            scaleY = 1f - st * 0.045f
                        }
                        .then(thumbModifier)
                        .pointerInput(maxDragPx, confirmed) {
                            if (confirmed) return@pointerInput
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { _, delta ->
                                    val next = (dragX.value + delta).coerceIn(0f, maxDragPx)
                                    val vNorm = (delta / 28f).coerceIn(-1f, 1f)
                                    scope.launch {
                                        dragX.snapTo(next)
                                        velocityStretch.snapTo(vNorm)
                                    }
                                },
                                onDragEnd = {
                                    scope.launch {
                                        velocityStretch.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 420f))
                                    }
                                    if (dragX.value >= maxDragPx * 0.74f) {
                                        confirmed = true
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        scope.launch {
                                            launch {
                                                dragX.animateTo(
                                                    maxDragPx,
                                                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f)
                                                )
                                            }
                                            // Hold inward gather beat (`LANDING_TURN.beat`) while checkmark glows!
                                            confirmHoldGather.animateTo(1f, tween(durationMillis = 220))
                                            delay(120)
                                            val origin = sliderEndOriginPx ?: Offset(860f, 1400f)
                                            onEnterInboxFromOrigin(origin)
                                            confirmHoldGather.snapTo(0f)
                                        }
                                    } else {
                                        scope.launch {
                                            dragX.animateTo(
                                                0f,
                                                spring(dampingRatio = 0.86f, stiffness = 360f)
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        velocityStretch.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 420f))
                                        dragX.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 360f))
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = confirmed,
                        transitionSpec = { (fadeIn(tween(150)) + scaleIn(initialScale = 0.7f)) togetherWith fadeOut(tween(100)) },
                        label = "thumb_glyph"
                    ) { isDone ->
                        Icon(
                            imageVector = if (isDone) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = if (isDone) "Confirmed" else "Slide",
                            tint = if (isDone) Color.White else colors.label,
                            modifier = Modifier.size(if (isDone) 28.dp else 30.dp)
                        )
                    }
                }
            }

            // Bottom-right Skip button (launches radial Wave Reveal straight from this button!)
            IosLiquidGlassCircleButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Skip",
                onClick = {
                    val origin = skipBtnOriginPx ?: sliderEndOriginPx ?: Offset(900f, 2000f)
                    onEnterInboxFromOrigin(origin)
                },
                backdrop = welcomeBackdrop,
                size = 38.dp,
                iconSize = 20.dp,
                iconTint = colors.blue,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 4.dp)
                    .onGloballyPositioned { coords ->
                        val b = coords.boundsInRoot()
                        skipBtnOriginPx = Offset(b.center.x, b.center.y)
                    }
            )
        }
    }
}
