package com.mail.my.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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
import com.mail.my.ui.theme.LocalAppColors
import com.mail.my.ui.theme.LocalLiquidGlassConfig
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Authentic `8715.mp4` (`GlassMenu` / `engine.ts` `MENU`) Liquid Throw Menu Overlay.
 *
 * Unlike `overlapAnchor` popups that stay glued to the button, this engine literally throws
 * the `•••` button's round glass downward (`anchor.bottom + 10.dp`) on TWO independent springs:
 * - `reachAnim` (fast bouncy throw: `damping = 0.46f, stiffness = 360f`) flings the leading edge
 *   past the target menu rect and swings back into place!
 * - `sizeAnim` (smooth swell: `damping = 0.72f, stiffness = 460f`) expands the `40dp` circle into
 *   the full menu width & height while keeping corners pill-round (`min(w,h)/2`) during the first
 *   `35%` of the throw before relaxing smoothly to `24.dp`!
 * - Content stays completely hidden during the empty-pill throw (`p < 0.34`), then glides into focus
 *   from `1.07x -> 1.0x`. On close, content disappears FIRST (`p <= 0.74`) and the empty crystal glass
 *   zips cleanly back into the `•••` circle!
 * - Draws live refraction directly from the sibling screen `backdrop` (ZERO `•••` ghost, ZERO cyclic crash!).
 */
@Composable
fun LiquidThrowMenuOverlay(
    expanded: Boolean,
    anchorRectInRoot: Rect?,
    rootOffsetInWindow: Offset,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    onOverlayActiveChange: (Boolean) -> Unit = {},
    menuWidth: Dp = 228.dp,
    content: @Composable () -> Unit
) {
    val colors = LocalAppColors.current
    val glassConfig = LocalLiquidGlassConfig.current
    val density = LocalDensity.current
    val isDark = colors.isDark

    var mounted by remember { mutableStateOf(expanded) }
    var closing by remember { mutableStateOf(false) }

    // Two independent `engine.ts` `MENU` springs: `reachAnim` (bouncy throw) + `sizeAnim` (smooth swell)
    val reachAnim = remember { Animatable(0f) }
    val sizeAnim = remember { Animatable(0f) }
    val paceAnim = remember { Animatable(0f) }

    var hostSize by remember { mutableStateOf(IntSize.Zero) }
    var measuredContentSize by remember { mutableStateOf(IntSize.Zero) }

    BackHandler(enabled = expanded) { onDismiss() }

    LaunchedEffect(expanded) {
        if (expanded) {
            mounted = true
            onOverlayActiveChange(true)
            closing = false
            // Launch `MENU.reach` (strong overshoot throw) + `MENU.size` (fast smooth swell) + `MENU.open` pace!
            val j1 = launch {
                reachAnim.animateTo(1f, spring(dampingRatio = 0.46f, stiffness = 360f))
            }
            val j2 = launch {
                sizeAnim.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 460f))
            }
            val j3 = launch {
                paceAnim.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 320f))
            }
            j1.join(); j2.join(); j3.join()
        } else if (mounted) {
            closing = true
            // Close zips back into the `•••` circle cleanly on one cohesive spring (`MENU.close`)
            val closeSpec = spring<Float>(dampingRatio = 0.88f, stiffness = 540f)
            val j1 = launch { reachAnim.animateTo(0f, closeSpec) }
            val j2 = launch { sizeAnim.animateTo(0f, closeSpec) }
            val j3 = launch { paceAnim.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 620f)) }
            j1.join(); j2.join(); j3.join()
            mounted = false
            closing = false
            onOverlayActiveChange(false)
        }
    }

    if (!mounted) return

    val marginPx = with(density) { 12.dp.toPx() }
    val gapBelowAnchorPx = with(density) { 10.dp.toPx() }
    val defaultWidthPx = with(density) { menuWidth.toPx() }
    val targetCornerPx = with(density) { 24.dp.toPx() }

    val localAnchor = remember(anchorRectInRoot, rootOffsetInWindow, hostSize) {
        val a = anchorRectInRoot
        if (a != null && a.width > 2f && a.height > 2f) {
            Rect(
                left = a.left - rootOffsetInWindow.x,
                top = a.top - rootOffsetInWindow.y,
                right = a.right - rootOffsetInWindow.x,
                bottom = a.bottom - rootOffsetInWindow.y
            )
        } else {
            val w = hostSize.width.toFloat().coerceAtLeast(360f)
            Rect(w - 140f, 120f, w - 36f, 224f)
        }
    }

    val targetW = measuredContentSize.width.toFloat().coerceAtLeast(defaultWidthPx)
    val targetH = measuredContentSize.height.toFloat().coerceAtLeast(with(density) { 176.dp.toPx() })
    val hostW = hostSize.width.toFloat().coerceAtLeast(targetW + marginPx * 2f)
    val hostH = hostSize.height.toFloat().coerceAtLeast(targetH + marginPx * 2f)

    // Menu sits cleanly BELOW the `•••` button (right-aligned, never glued on top of the button!)
    val targetLeft = (localAnchor.right - targetW).coerceIn(marginPx, (hostW - targetW - marginPx).coerceAtLeast(marginPx))
    val targetTop = (localAnchor.bottom + gapBelowAnchorPx).coerceIn(marginPx, (hostH - targetH - marginPx).coerceAtLeast(marginPx))

    val reachP = reachAnim.value
    val sizeP = sizeAnim.value
    val paceP = paceAnim.value.coerceIn(0f, 1f)

    // Animated bounding box: throws downward & overshoots past targetTop+targetH (`8715.mp4 00:01.0`!)
    val curW = (localAnchor.width + (targetW - localAnchor.width) * sizeP).coerceAtLeast(localAnchor.width * 0.85f)
    val curH = (localAnchor.height + (targetH - localAnchor.height) * sizeP).coerceAtLeast(localAnchor.height * 0.85f)

    // Right edge glides to targetRight while bottom edge leads & overshoots downward (`MENU.reach`!)
    val targetRight = targetLeft + targetW
    val targetBottom = targetTop + targetH
    val curRight = localAnchor.right + (targetRight - localAnchor.right) * sizeP
    val curBottom = localAnchor.bottom + (targetBottom - localAnchor.bottom) * reachP
    val curLeft = curRight - curW
    val curTop = curBottom - curH

    // Pill-round during early throw (`p < 0.32`), then smoothly relaxes into `24.dp` menu corners!
    val maxPillR = minOf(curW, curH) * 0.5f
    val cornerEase = ((paceP - 0.28f) / 0.72f).coerceIn(0f, 1f)
    val curCornerPx = (maxPillR + (targetCornerPx - maxPillR) * cornerEase).coerceIn(0f, maxPillR)
    val curCornerDp = with(density) { curCornerPx.toDp() }
    val curWDp = with(density) { curW.toDp() }
    val curHDp = with(density) { curH.toDp() }

    // Content choreography: hidden during empty-pill flight, enters from `1.07x -> 1.0x`; vanishes FIRST on close!
    val contentAlpha = if (closing) {
        ((paceP - 0.74f) / 0.24f).coerceIn(0f, 1f)
    } else {
        ((paceP - 0.34f) / 0.44f).coerceIn(0f, 1f)
    }
    val contentScale = if (closing) {
        0.94f + 0.06f * contentAlpha
    } else {
        1.07f - 0.07f * contentAlpha
    }
    val glassAlpha = (paceP / 0.12f).coerceIn(0f, 1f)

    val useGlass = backdrop != null && glassConfig.popupsAndMenusStyle != GlassSurfaceStyle.SOLID
    val surfaceFill = if (isDark) Color(0xFF1F2127).copy(alpha = 0.76f) else Color(0xFFFAFBFD).copy(alpha = 0.80f)
    val solidFill = if (isDark) Color(0xFF1F2127) else Color(0xFFFAFBFD)
    val topSheen = remember(isDark) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = if (isDark) 0.14f else 0.40f), Color.Transparent)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { hostSize = it }
    ) {
        // Invisible full-screen tap-outside scrim to dismiss cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        // Invisible measurement probe for exact natural height of `LiquidMenuColumn` (including submenus!)
        Box(
            modifier = Modifier
                .graphicsLayer { alpha = 0f }
                .onSizeChanged { if (it.width > 0 && it.height > 0) measuredContentSize = it }
        ) {
            content()
        }

        // The Flying / Morphing True Liquid Glass Body (`8715.mp4` 00:01.0 -> 00:01.6!)
        val shape = RoundedCornerShape(curCornerDp)
        val glassModifier = if (useGlass) {
            Modifier.drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    val blurDp = 4.dp + (10.dp * paceP)
                    blur(blurDp.toPx())
                    if (glassConfig.popupsAndMenusStyle == GlassSurfaceStyle.LIQUID_GLASS) {
                        val minD = minOf(size.width, size.height)
                        val rH = (14.dp.toPx()).coerceAtMost(minD * 0.45f)
                        val rA = (24.dp.toPx()).coerceAtMost(minD * 0.80f)
                        if (rH > 1f && rA > 1f) {
                            lens(
                                refractionHeight = rH,
                                refractionAmount = rA,
                                depthEffect = true,
                                chromaticAberration = true
                            )
                        }
                    }
                },
                highlight = {
                    Highlight(
                        width = 0.95.dp,
                        alpha = if (isDark) 0.82f else 0.98f,
                        style = HighlightStyle.Default
                    )
                },
                shadow = {
                    Shadow(
                        radius = (12f + 10f * paceP).dp,
                        offset = DpOffset(0.dp, (4f + 6f * paceP).dp),
                        color = Color.Black.copy(alpha = (if (isDark) 0.46f else 0.16f) * glassAlpha)
                    )
                },
                onDrawSurface = {
                    // During early flight it's clearer crystal glass; as it lands it frosts for crisp menu text!
                    val dynAlpha = surfaceFill.alpha * (0.35f + 0.65f * paceP)
                    drawRect(surfaceFill.copy(alpha = dynAlpha))
                    drawRect(topSheen)
                }
            )
        } else {
            Modifier
                .shadow(16.dp, shape, clip = false)
                .clip(shape)
                .background(solidFill)
                .border(0.75.dp, colors.separator, shape)
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(curLeft.roundToInt(), curTop.roundToInt()) }
                .width(curWDp)
                .height(curHDp)
                .graphicsLayer { alpha = glassAlpha }
                .then(glassModifier)
                .clip(shape)
        ) {
            if (contentAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = contentAlpha
                            scaleX = contentScale
                            scaleY = contentScale
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        }
                ) {
                    content()
                }
            }
        }
    }
}
