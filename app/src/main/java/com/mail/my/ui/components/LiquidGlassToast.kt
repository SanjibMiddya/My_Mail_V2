package com.mail.my.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.glass.createAnimatedBlurComposeRenderEffect
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.glass.render.drawBackdrop
import io.github.neoruaa.glasmio.glass.render.effects.blur
import io.github.neoruaa.glasmio.glass.render.effects.lens
import io.github.neoruaa.glasmio.glass.render.effects.vibrancy
import io.github.neoruaa.glasmio.glass.render.highlight.Highlight
import io.github.neoruaa.glasmio.glass.render.highlight.HighlightStyle
import io.github.neoruaa.glasmio.glass.render.shadow.Shadow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class LiquidToastMessage(
    val title: String,
    val body: String? = null,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val durationMillis: Long = 3_600L,
    val icon: (@Composable () -> Unit)? = null
)

@Stable
class LiquidGlassToastHostState {
    var current by mutableStateOf<LiquidToastMessage?>(null)
        private set

    fun show(
        title: String,
        body: String? = null,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
        durationMillis: Long = 3_600L,
        icon: (@Composable () -> Unit)? = null
    ) {
        current = LiquidToastMessage(title, body, actionLabel, onAction, durationMillis, icon)
    }

    fun dismiss() {
        current = null
    }

    internal fun dismissIfSame(msg: LiquidToastMessage) {
        if (current === msg) current = null
    }
}

@Composable
fun rememberLiquidGlassToastHostState(): LiquidGlassToastHostState = remember { LiquidGlassToastHostState() }

private val LiquidToastShape = ContinuousRoundedRectangle(24.dp)
private val LiquidToastSpring = spring<Float>(dampingRatio = 0.84f, stiffness = 230f, visibilityThreshold = 0.001f)

/**
 * True Optical Refractive Liquid Glass Toast (fixes Flaw #4: real rim lens bending + chromatic dispersion + specular sheen!)
 */
@Composable
fun LiquidGlassToastHost(
    state: LiquidGlassToastHostState,
    backdrop: Backdrop,
    modifier: Modifier = Modifier
) {
    val colors = GlasmioTheme.colors
    val appearance = GlasmioTheme.appearance
    val isDark = colors.isDark
    val message = state.current
    val position = remember { Animatable(0f) }
    val opacity = remember { Animatable(0f) }
    var displayed by remember { mutableStateOf<LiquidToastMessage?>(null) }

    LaunchedEffect(message != null) {
        if (message == null && displayed == null) return@LaunchedEffect
        val target = if (message == null) 0f else 1f
        coroutineScope {
            launch { position.animateTo(target, LiquidToastSpring) }
            opacity.animateTo(target, tween(300, easing = LinearEasing))
        }
        if (message == null) displayed = null
    }

    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        displayed = message
        delay(message.durationMillis)
        state.dismissIfSame(message)
    }

    val item = displayed ?: return
    val glassFill = if (isDark) Color(0xFF141722).copy(alpha = 0.30f) else Color(0xFFFFFFFF).copy(alpha = 0.50f)
    val topSheen = remember(isDark) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = if (isDark) 0.22f else 0.55f), Color.Transparent)
        )
    }

    val surfaceMod = if (appearance.usesRefraction) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { LiquidToastShape },
            effects = {
                vibrancy(1.32f)
                blur(9.dp.toPx())
                lens(
                    refractionHeight = 14.dp.toPx(),
                    refractionAmount = 26.dp.toPx(),
                    depthEffect = true,
                    chromaticAberration = true
                )
            },
            highlight = {
                Highlight(
                    width = 1.15.dp,
                    alpha = if (isDark) 0.95f else 1.0f,
                    style = HighlightStyle.Default
                )
            },
            shadow = {
                Shadow(
                    radius = 18.dp,
                    offset = DpOffset(0.dp, 8.dp),
                    color = Color.Black.copy(alpha = if (isDark) 0.48f else 0.16f)
                )
            },
            onDrawSurface = {
                drawRect(glassFill)
                drawRect(topSheen)
            }
        )
    } else {
        Modifier
            .clip(LiquidToastShape)
            .background(colors.elevatedBackground)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = (position.value - 1f) * (size.height + 24f)
                alpha = opacity.value
                renderEffect = createAnimatedBlurComposeRenderEffect(20.dp.toPx() * (1f - opacity.value))
            }
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val s = 0.88f + 0.12f * position.value
                    scaleX = s
                    scaleY = s
                }
                .then(surfaceMod)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (item.icon != null) {
                    Box(contentAlignment = Alignment.Center) { item.icon.invoke() }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.title,
                        style = IosTypography.subheadline,
                        fontWeight = FontWeight.SemiBold,
                        color = LocalContentColor.current,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!item.body.isNullOrBlank()) {
                        Text(
                            text = item.body,
                            style = IosTypography.footnote,
                            color = colors.secondaryContent,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (!item.actionLabel.isNullOrBlank() && item.onAction != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.22f))
                            .clickable {
                                item.onAction.invoke()
                                state.dismiss()
                            }
                            .padding(horizontal = 13.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.actionLabel,
                            style = IosTypography.footnote,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent
                        )
                    }
                }
            }
        }
    }
}
