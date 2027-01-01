package com.mail.my.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.Shadow
import com.mail.my.data.settings.GlassSurfaceStyle
import com.mail.my.ui.shaders.frostedGlass
import com.mail.my.ui.theme.LocalAppColors
import com.mail.my.ui.theme.LocalLiquidGlassConfig
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.tanh

/**
 * Authentic `8702.mp4` (`GlassButton`) Liquid Glass Pill:
 * - At rest: soft translucent frosted-hybrid glass with crisp specular rim & subtle shadow.
 * - On press/hold: swells smoothly (`1.09x`) into 100% CRYSTAL-CLEAR liquid glass (`blur -> 0.6dp`,
 *   `tint -> near 0`, deep rim refraction `18dp / 34dp` + chromatic dispersion) that visibly bends
 *   everything behind its curved rim, and stretches like viscous gel when dragged.
 */
@Composable
fun IosLiquidGlassPill(
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    hazeState: HazeState? = null,
    height: Dp = 42.dp,
    cornerRadius: Dp = 21.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
    surfaceColor: Color? = null,
    elevation: Dp = 8.dp,
    onClick: (() -> Unit)? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val glassConfig = LocalLiquidGlassConfig.current
    val style = glassConfig.buttonsAndPillsStyle
    val dragEnabled = glassConfig.interactiveDragEnabled && onClick != null
    val isDark = LocalAppColors.current.isDark
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentOnClick by rememberUpdatedState(onClick)

    val synced = resolveRoleSurfaceTuning(
        glassConfig = glassConfig,
        sectionStyle = style,
        role = GlassSurfaceRole.BUTTON_OR_PILL,
        isDark = isDark
    )

    val shape: Shape = if (cornerRadius >= height / 2) CircleShape else RoundedCornerShape(cornerRadius)
    val restSurface = surfaceColor ?: if (isDark) {
        Color.White.copy(alpha = 0.10f)
    } else {
        Color.White.copy(alpha = 0.42f)
    }
    val frostedSurface = surfaceColor?.copy(alpha = maxOf(surfaceColor.alpha, 0.38f)) ?: if (isDark) {
        Color(0xFF2C2C2E).copy(alpha = 0.60f)
    } else {
        Color.White.copy(alpha = 0.68f)
    }
    val solidSurface = surfaceColor ?: if (isDark) Color(0xFF2C2C2E) else Color.White
    val solidBorder = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f)

    val topSheen = remember(isDark) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = if (isDark) 0.14f else 0.32f), Color.Transparent)
        )
    }
    val rimBrush = remember(isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (isDark) 0.44f else 0.94f),
                Color.White.copy(alpha = if (isDark) 0.10f else 0.28f)
            )
        )
    }

    // 0f = rest, 1f = held crystal-clear swollen glass (`8702.mp4` 00:01–00:04!)
    val pressMorph = remember { Animatable(0f) }
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    val maxPullPx = with(density) { 9.dp.toPx() }
    val pullScalePx = with(density) { 30.dp.toPx() }
    val maxClickDragPx = with(density) { 46.dp.toPx() }

    val interactionMod = if (onClick != null) {
        Modifier.pointerInput(dragEnabled, maxPullPx) {
            var animJob: Job? = null
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                animJob?.cancel()
                animJob = scope.launch {
                    pressMorph.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f)
                    )
                }
                var lastPos = down.position
                var released = false
                try {
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Main)
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                        if (ch == null || !ch.pressed) {
                            if (ch != null) {
                                lastPos = ch.position
                                ch.consume()
                                released = true
                            }
                            break
                        }
                        ch.consume()
                        lastPos = ch.position
                        if (dragEnabled) {
                            val dx = lastPos.x - down.position.x
                            val dy = lastPos.y - down.position.y
                            val dist = hypot(dx, dy)
                            if (dist > 0.5f) {
                                val disp = maxPullPx * tanh(dist / pullScalePx)
                                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                    offsetX.snapTo((dx / dist) * disp)
                                    offsetY.snapTo((dy / dist) * disp)
                                }
                            }
                        }
                    }
                } finally {
                    animJob?.cancel()
                    animJob = scope.launch {
                        val viscous = spring<Float>(dampingRatio = 0.78f, stiffness = 360f)
                        launch { pressMorph.animateTo(0f, viscous) }
                        launch { offsetX.animateTo(0f, viscous) }
                        launch { offsetY.animateTo(0f, viscous) }
                    }
                }
                if (released) {
                    val dragDist = hypot(lastPos.x - down.position.x, lastPos.y - down.position.y)
                    if (dragDist <= maxClickDragPx) {
                        currentOnClick?.invoke()
                    }
                }
            }
        }
    } else {
        Modifier
    }

    val useLiveBackdrop = backdrop != null && style != GlassSurfaceStyle.SOLID

    Box(
        modifier = modifier
            .height(height)
            .then(interactionMod)
            .graphicsLayer {
                val p = pressMorph.value.coerceIn(0f, 1.2f)
                val tx = offsetX.value
                val ty = offsetY.value
                val base = 1f + p * 0.085f
                val dist = hypot(tx, ty)
                val pullNorm = if (maxPullPx > 0f) (dist / maxPullPx).coerceIn(0f, 1f) else 0f
                val (sx, sy) = if (dist > 0.25f && pullNorm > 0f) {
                    val ux = abs(tx) / dist
                    val uy = abs(ty) / dist
                    val bias = ux * ux - uy * uy
                    val stretch = pullNorm * 0.055f
                    (base * (1f + stretch * bias)) to (base * (1f - stretch * bias))
                } else {
                    base to base
                }
                translationX = tx
                translationY = ty
                scaleX = sx
                scaleY = sy
            }
            .then(
                if (!useLiveBackdrop && elevation > 0.dp) {
                    Modifier.shadow(
                        elevation = elevation,
                        shape = shape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.30f else 0.12f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.30f else 0.12f)
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = contentAlignment
    ) {
        when {
            style == GlassSurfaceStyle.SOLID -> {
                Box(
                    Modifier
                        .matchParentSize()
                        .clip(shape)
                        .background(solidSurface)
                        .border(0.75.dp, solidBorder, shape)
                )
            }
            useLiveBackdrop && style == GlassSurfaceStyle.FROSTED -> {
                Box(
                    Modifier
                        .matchParentSize()
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { shape },
                            effects = {
                                if (synced == null || synced.vibrancy) vibrancy()
                                val bPx = (synced?.blurRadiusDp ?: 12f).dp.toPx()
                                if (bPx > 0.5f) blur(bPx)
                            },
                            highlight = {
                                if (synced == null || synced.edgeHighlight) {
                                    Highlight(
                                        width = 0.85.dp,
                                        alpha = synced?.highlightAlpha ?: if (isDark) 0.58f else 0.78f,
                                        style = HighlightStyle.Default
                                    )
                                } else null
                            },
                            shadow = {
                                if (elevation > 0.dp && (synced == null || synced.dropShadow)) {
                                    Shadow(
                                        radius = elevation,
                                        offset = DpOffset(0.dp, 3.dp),
                                        color = synced?.shadowColor ?: Color.Black.copy(alpha = if (isDark) 0.26f else 0.14f)
                                    )
                                } else null
                            },
                            onDrawSurface = {
                                drawRect(synced?.surfaceColor ?: frostedSurface)
                                if (synced == null || synced.topSheen) drawRect(topSheen)
                            }
                        )
                        .border(0.75.dp, rimBrush, shape)
                )
            }
            useLiveBackdrop -> {
                Box(
                    Modifier
                        .matchParentSize()
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { shape },
                            effects = {
                                val p = pressMorph.value.coerceIn(0f, 1f)
                                if (synced == null || synced.vibrancy) vibrancy()
                                // `8702.mp4`: Rest = soft blur; Held = crystal-clear 0.6dp with deep rim bending!
                                val restBlur = synced?.blurRadiusDp ?: 4.0f
                                val activeBlurDp = restBlur * (1f - p * 0.86f) + 0.6f * p
                                val bPx = activeBlurDp.dp.toPx()
                                if (bPx > 0.5f) blur(bPx)

                                val minDim = this.size.minDimension
                                val baseRefH = (synced?.refractionHeightDp ?: 14f) + p * 4f
                                val baseRefA = (synced?.refractionAmountDp ?: 26f) + p * 10f
                                val lh = (baseRefH * density.density).coerceAtMost(minDim * 0.48f)
                                val la = (baseRefA * density.density).coerceAtMost(minDim * 0.88f)
                                if (lh >= 0.75f && la >= 0.75f) {
                                    lens(
                                        refractionHeight = lh,
                                        refractionAmount = la,
                                        depthEffect = synced?.depthEffect ?: true,
                                        chromaticAberration = synced?.chromaticAberration ?: true
                                    )
                                }
                            },
                            highlight = {
                                val p = pressMorph.value.coerceIn(0f, 1f)
                                if (synced == null || synced.edgeHighlight) {
                                    Highlight(
                                        width = (0.85f + p * 0.30f).dp,
                                        alpha = ((synced?.highlightAlpha ?: if (isDark) 0.85f else 0.95f) + p * 0.10f).coerceIn(0f, 1f),
                                        style = HighlightStyle.Default
                                    )
                                } else null
                            },
                            shadow = {
                                val p = pressMorph.value.coerceIn(0f, 1f)
                                if (elevation > 0.dp && (synced == null || synced.dropShadow)) {
                                    Shadow(
                                        radius = elevation + (4f * p).dp,
                                        offset = DpOffset(0.dp, (3f + p * 2f).dp),
                                        color = synced?.shadowColor ?: Color.Black.copy(alpha = if (isDark) 0.28f else 0.14f)
                                    )
                                } else null
                            },
                            onDrawSurface = {
                                val p = pressMorph.value.coerceIn(0f, 1f)
                                val baseTint = synced?.surfaceColor ?: restSurface
                                // Drop frost opacity when held so the crystal lens reveals deep rim refraction (`8702.mp4`)!
                                val dynAlpha = if (surfaceColor != null) {
                                    baseTint.alpha
                                } else {
                                    (baseTint.alpha * (1f - p * 0.78f)).coerceAtLeast(0.035f)
                                }
                                drawRect(baseTint.copy(alpha = dynAlpha))
                                if (synced == null || synced.topSheen) drawRect(topSheen)
                            }
                        )
                )
            }
            else -> {
                Box(
                    Modifier
                        .matchParentSize()
                        .clip(shape)
                        .frostedGlass(cornerRadius = cornerRadius, hazeStateOverride = hazeState)
                )
            }
        }

        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = height, minHeight = height)
                .padding(contentPadding),
            contentAlignment = contentAlignment,
            content = content
        )
    }
}
