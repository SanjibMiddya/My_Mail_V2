package com.mail.my.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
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
import com.mail.my.ui.theme.LocalAppColors
import com.mail.my.ui.theme.LocalLiquidGlassConfig

/**
 * Authentic `8707.mp4` (`GlassCard`) Live Rim-Bending Liquid Glass Card.
 *
 * Uses a self-contained sibling `rememberLayerBackdrop()` with gently gliding Apple Intelligence
 * color ribbons behind the glass card (ZERO cyclic RenderNode crash!) so the card's outer rim
 * visibly refracts and splits the live moving colors with chromatic dispersion while keeping text
 * inside crisp and legible.
 */
@Composable
fun LiveAmbientGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalAppColors.current
    val glassConfig = LocalLiquidGlassConfig.current
    val isDark = colors.isDark
    val cardBackdrop = rememberLayerBackdrop()
    val shape = RoundedCornerShape(cornerRadius)
    val useLiveGlass = glassConfig.cardsAndToolbarsStyle != GlassSurfaceStyle.SOLID

    val inf = rememberInfiniteTransition(label = "glass_card_ribbons")
    val drift by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glass_card_drift"
    )

    val cardBaseFill = if (isDark) Color(0xFF1A1C24).copy(alpha = 0.62f) else Color.White.copy(alpha = 0.68f)
    val topSheen = remember(isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (isDark) 0.14f else 0.42f),
                Color.Transparent
            )
        )
    }
    val solidFill = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF6F7FB)

    Box(modifier = modifier.fillMaxWidth()) {
        // Sibling 1: Drifting Apple Intelligence color pills captured into `cardBackdrop` (`8707.mp4`)
        if (useLiveGlass) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape)
                    .layerBackdrop(cardBackdrop)
            ) {
                val w = size.width
                val h = size.height
                drawRect(if (isDark) Color(0xFF0E1017) else Color(0xFFF2F4F9))

                val palette = listOf(
                    Color(0xFF0A84FF),
                    Color(0xFFBF5AF2),
                    Color(0xFFFF375F),
                    Color(0xFFFF9F0A),
                    Color(0xFF30D158),
                    Color(0xFF5E5CE6)
                )
                val pillW = (w * 0.42f).coerceAtLeast(80f)
                val pillH = (h * 0.34f).coerceAtLeast(36f)
                val span = w + pillW * 2f
                val alphaRow = if (isDark) 0.52f else 0.64f

                for (i in palette.indices) {
                    val row = i % 2
                    val dir = if (row == 0) 1f else -1f
                    val phase = ((drift * dir + i.toFloat() / palette.size) % 1f + 1f) % 1f
                    val x = phase * span - pillW
                    val y = if (row == 0) h * 0.10f else h * 0.54f
                    drawRoundRect(
                        color = palette[i].copy(alpha = alphaRow),
                        topLeft = Offset(x, y),
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f)
                    )
                }
            }
        }

        // Sibling 2: Optical Liquid Glass Card refracting the live gliding ribbons along its rim!
        val cardSurfaceMod = if (useLiveGlass) {
            Modifier
                .matchParentSize()
                .drawBackdrop(
                    backdrop = cardBackdrop,
                    shape = { shape },
                    effects = {
                        vibrancy()
                        blur(15.dp.toPx())
                        if (glassConfig.cardsAndToolbarsStyle == GlassSurfaceStyle.LIQUID_GLASS) {
                            lens(
                                refractionHeight = 16.dp.toPx(),
                                refractionAmount = 26.dp.toPx(),
                                depthEffect = true,
                                chromaticAberration = true
                            )
                        }
                    },
                    highlight = {
                        Highlight(
                            width = 0.95.dp,
                            alpha = if (isDark) 0.72f else 0.94f,
                            style = HighlightStyle.Default
                        )
                    },
                    shadow = {
                        Shadow(
                            radius = 16.dp,
                            offset = DpOffset(0.dp, 6.dp),
                            color = Color.Black.copy(alpha = if (isDark) 0.34f else 0.10f)
                        )
                    },
                    onDrawSurface = {
                        drawRect(cardBaseFill)
                        drawRect(topSheen)
                    }
                )
        } else {
            Modifier
                .matchParentSize()
                .shadow(8.dp, shape, clip = false)
                .clip(shape)
                .background(solidFill)
                .border(0.75.dp, colors.separator, shape)
        }

        Box(modifier = cardSurfaceMod)

        // Foreground Card Content (razor-sharp typography over the refracting glass)
        Box(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

/**
 * Floating Liquid Glass Card that samples an external sibling `backdrop` (e.g. Search Results panel
 * floating above the live Inbox list) with real `8707.mp4` rim bending + readable frosted core.
 */
@Composable
fun FloatingGlassCard(
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalAppColors.current
    val glassConfig = LocalLiquidGlassConfig.current
    val isDark = colors.isDark
    val shape = RoundedCornerShape(cornerRadius)
    val useBackdrop = backdrop != null && glassConfig.cardsAndToolbarsStyle != GlassSurfaceStyle.SOLID

    val surfaceFill = if (isDark) Color(0xFF1A1C23).copy(alpha = 0.74f) else Color(0xFFFAFBFD).copy(alpha = 0.80f)
    val fallbackFill = if (isDark) Color(0xFF1C1E24).copy(alpha = 0.92f) else Color(0xFFFAFBFD).copy(alpha = 0.95f)
    val topSheen = remember(isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (isDark) 0.12f else 0.36f),
                Color.Transparent
            )
        )
    }

    Box(modifier = modifier.fillMaxWidth()) {
        val bgMod = if (useBackdrop) {
            Modifier
                .matchParentSize()
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = {
                        vibrancy()
                        blur(16.dp.toPx())
                        if (glassConfig.cardsAndToolbarsStyle == GlassSurfaceStyle.LIQUID_GLASS) {
                            lens(
                                refractionHeight = 14.dp.toPx(),
                                refractionAmount = 22.dp.toPx(),
                                depthEffect = true,
                                chromaticAberration = true
                            )
                        }
                    },
                    highlight = {
                        Highlight(
                            width = 0.9.dp,
                            alpha = if (isDark) 0.75f else 0.95f,
                            style = HighlightStyle.Default
                        )
                    },
                    shadow = {
                        Shadow(
                            radius = 18.dp,
                            offset = DpOffset(0.dp, 8.dp),
                            color = Color.Black.copy(alpha = if (isDark) 0.44f else 0.14f)
                        )
                    },
                    onDrawSurface = {
                        drawRect(surfaceFill)
                        drawRect(topSheen)
                    }
                )
        } else {
            Modifier
                .matchParentSize()
                .shadow(14.dp, shape, clip = false)
                .clip(shape)
                .background(fallbackFill)
                .border(0.75.dp, colors.separator, shape)
        }

        Box(modifier = bgMod)
        Box(modifier = Modifier.fillMaxWidth(), content = content)
    }
}
