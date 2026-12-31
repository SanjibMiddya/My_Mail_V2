package com.mail.my.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mail.my.ui.theme.IosFontFamily
import com.mail.my.ui.theme.LocalAppColors
import kotlinx.coroutines.delay

@Immutable
data class GlassToastItem(
    val id: Long,
    val message: String,
    val icon: ImageVector = Icons.Rounded.CheckCircle,
    val accent: Color = Color(0xFF0A84FF)
)

/**
 * Stacked iOS 27 Floating Liquid Glass Toast Host (`GlassToast` inspired).
 * Displays up to 3 stacked floating glass pills cleanly under the status bar and auto-dismisses.
 */
@Composable
fun LiquidGlassToastHost(
    toasts: List<GlassToastItem>,
    onDismiss: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val visibleToasts = toasts.takeLast(3)

    // Auto-dismiss each toast after 2.6 seconds
    visibleToasts.forEach { toast ->
        LaunchedEffect(toast.id) {
            delay(2600L)
            onDismiss(toast.id)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 62.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        visibleToasts.forEachIndexed { idx, toast ->
            val depthFromFront = (visibleToasts.lastIndex - idx).coerceAtLeast(0)
            val scale = 1f - depthFromFront * 0.055f
            val yOffsetDp = depthFromFront * 10f
            val alpha = (1f - depthFromFront * 0.25f).coerceIn(0.35f, 1f)

            val pillBg = if (colors.isDark) Color(0xFF1E2026).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.90f)
            val pillRim = if (colors.isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.09f)

            AnimatedVisibility(
                visible = true,
                enter = slideInVertically(
                    initialOffsetY = { -it },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f)
                ) + fadeIn(),
                exit = slideOutVertically(
                    targetOffsetY = { -it },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f)
                ) + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationY = yOffsetDp * density
                            this.alpha = alpha
                        }
                        .shadow(
                            elevation = 14.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.42f else 0.14f),
                            spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.42f else 0.14f)
                        )
                        .clip(CircleShape)
                        .background(pillBg)
                        .border(0.75.dp, pillRim, CircleShape)
                        .clickable { onDismiss(toast.id) }
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Icon(
                        imageVector = toast.icon,
                        contentDescription = null,
                        tint = toast.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = toast.message,
                        fontFamily = IosFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = colors.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
