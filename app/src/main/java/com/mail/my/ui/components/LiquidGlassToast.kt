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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import io.github.neoruaa.glasmio.glass.createAnimatedBlurComposeRenderEffect
import io.github.neoruaa.glasmio.glass.render.Backdrop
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

private val LiquidToastShape = ContinuousRoundedRectangle(22.dp)
private val LiquidToastSpring = spring<Float>(dampingRatio = 0.88f, stiffness = 210f, visibilityThreshold = 0.001f)

/**
 * True Refractive Liquid Glass Toast powered by Glasmio 0.1.8's `GlassSurface(RegularMedium)`!
 * Replaces the opaque default banner with live frosted refraction, blur-in motion, and an optional
 * pill action (e.g. `Undo` on Trash / Send, or `Copy` on OTP).
 */
@Composable
fun LiquidGlassToastHost(
    state: LiquidGlassToastHostState,
    backdrop: Backdrop,
    modifier: Modifier = Modifier
) {
    val colors = GlasmioTheme.colors
    val message = state.current
    val position = remember { Animatable(0f) }
    val opacity = remember { Animatable(0f) }
    var displayed by remember { mutableStateOf<LiquidToastMessage?>(null) }

    LaunchedEffect(message != null) {
        if (message == null && displayed == null) return@LaunchedEffect
        val target = if (message == null) 0f else 1f
        coroutineScope {
            launch { position.animateTo(target, LiquidToastSpring) }
            opacity.animateTo(target, tween(340, easing = LinearEasing))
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
    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = (position.value - 1f) * (size.height + 24f)
                alpha = opacity.value
                renderEffect = createAnimatedBlurComposeRenderEffect(24.dp.toPx() * (1f - opacity.value))
            }
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        GlassSurface(
            backdrop = backdrop,
            material = NavigationGlassMaterial.RegularMedium,
            shape = LiquidToastShape,
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val s = 0.88f + 0.12f * position.value
                    scaleX = s
                    scaleY = s
                }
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
                        color = colors.content,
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
                            .background(colors.accent.copy(alpha = 0.18f))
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
