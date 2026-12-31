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
import com.mail.my.data.settings.GlassSurfaceStyle
import com.mail.my.ui.shaders.frostedGlass
import com.mail.my.ui.theme.LocalAppColors
import com.mail.my.ui.theme.LocalLiquidGlassConfig
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.Shadow
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.tanh

/**
 * Universal iOS 27 Liquid Glass Pill / Capsule with Kyant0 Backdrop refraction,
 * Haze 2.1 fallback, and viscous water-drop finger pull (zero cheap bounce).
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
    val resolvedSurface = surfaceColor ?: if (isDark) {
        Color.White.copy(alpha = 0.085f)
    } else {
        Color.White.copy(alpha = 0.22f)
    }
    val frostedSurface = surfaceColor?.copy(alpha = maxOf(surfaceColor.alpha, 0.36f)) ?: if (isDark) {
        Color(0xFF2C2C2E).copy(alpha = 0.58f)
    } else {
        Color.White.copy(alpha = 0.64f)
    }
    val solidSurface = surfaceColor ?: if (isDark) Color(0xFF2C2C2E) else Color.White
    val solidBorder = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f)

    val topSheen = remember(isDark) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = if (isDark) 0.11f else 0.24f), Color.Transparent)
        )
    }
    val rimBrush = remember(isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (isDark) 0.40f else 0.90f),
                Color.White.copy(alpha = if (isDark) 0.10f else 0.25f)
            )
        )
    }

    val pressScale = remember { Animatable(1f) }
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    val maxPullPx = with(density) { 8.dp.toPx() }
    val pullScalePx = with(density) { 30.dp.toPx() }
    val maxClickDragPx = with(density) { 44.dp.toPx() }

    val interactionMod = if (onClick != null) {
        Modifier.pointerInput(dragEnabled, maxPullPx) {
            var animJob: Job? = null
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                animJob?.cancel()
                animJob = scope.launch {
                    pressScale.animateTo(
                        targetValue = 1.05f,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f)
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
                        val viscous = spring<Float>(dampingRatio = 0.82f, stiffness = 360f)
                        launch { pressScale.animateTo(1f, viscous) }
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
                val tx = offsetX.value
                val ty = offsetY.value
                val base = pressScale.value
                val dist = hypot(tx, ty)
                val pullNorm = if (maxPullPx > 0f) (dist / maxPullPx).coerceIn(0f, 1f) else 0f
                val (sx, sy) = if (dist > 0.25f && pullNorm > 0f) {
                    val ux = abs(tx) / dist
                    val uy = abs(ty) / dist
                    val bias = ux * ux - uy * uy
                    val stretch = pullNorm * 0.045f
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
                                if (synced == null || synced.vibrancy) vibrancy()
                                val bPx = (synced?.blurRadiusDp ?: 2.0f).dp.toPx()
                                if (bPx > 0.5f) blur(bPx)
                                if (synced != null) {
                                    val (lh, la) = synced.clampLensForSize(
                                        minDimensionPx = this.size.minDimension,
                                        density = density.density
                                    )
                                    if (lh >= 0.75f && la >= 0.75f) {
                                        lens(
                                            refractionHeight = lh,
                                            refractionAmount = la,
                                            depthEffect = synced.depthEffect,
                                            chromaticAberration = synced.chromaticAberration
                                        )
                                    }
                                } else {
                                    lens(
                                        refractionHeight = 14.dp.toPx(),
                                        refractionAmount = 26.dp.toPx(),
                                        depthEffect = true,
                                        chromaticAberration = true
                                    )
                                }
                            },
                            highlight = {
                                if (synced == null || synced.edgeHighlight) {
                                    Highlight(
                                        width = 0.85.dp,
                                        alpha = synced?.highlightAlpha ?: if (isDark) 0.85f else 0.95f,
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
                                drawRect(synced?.surfaceColor ?: resolvedSurface)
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
