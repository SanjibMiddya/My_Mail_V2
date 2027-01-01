package com.mail.my.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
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
    val title: String,
    val description: String = "",
    val icon: ImageVector = Icons.Rounded.CheckCircle,
    val accent: Color = Color(0xFF0A84FF),
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

/**
 * Authentic iOS 27 `GlassToaster` (`video_4.mp4`):
 * - Frosted Liquid Glass notification cards (`22.dp` radius, Title + Description + Action pill + top-left `×` droplet).
 * - Multiple toasts pile up behind the newest card with realistic depth scale & vertical peek.
 * - Tap the front card in a pile to expand into a list with `Notifications` header, `Show less` and `Clear` buttons.
 * - Swipe up or tap `×` to dismiss, or auto-dismiss after 5 seconds when collapsed.
 */
@Composable
fun LiquidGlassToastHost(
    toasts: List<GlassToastItem>,
    onDismiss: (Long) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(toasts.size) {
        if (toasts.size <= 1) expanded = false
    }

    toasts.forEach { toast ->
        LaunchedEffect(toast.id, expanded) {
            if (!expanded) {
                delay(5000L)
                onDismiss(toast.id)
            }
        }
    }

    if (toasts.isEmpty()) return

    val visibleToasts = if (expanded) toasts.reversed() else toasts.takeLast(3)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 10.dp, start = 14.dp, end = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible = expanded && toasts.size > 1,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Notifications",
                    fontFamily = IosFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = colors.label
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToastHeaderChip("Show less") { expanded = false }
                    ToastHeaderChip("Clear") {
                        expanded = false
                        onClearAll()
                    }
                }
            }
        }

        if (expanded) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                visibleToasts.forEach { toast ->
                    GlassToastCard(
                        toast = toast,
                        onDismiss = { onDismiss(toast.id) },
                        onCardClick = null
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                visibleToasts.forEachIndexed { idx, toast ->
                    val depthFromFront = (visibleToasts.lastIndex - idx).coerceAtLeast(0)
                    val scale by animateFloatAsState(
                        targetValue = 1f - depthFromFront * 0.055f,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                        label = "toast_scale_${toast.id}"
                    )
                    val offsetY by animateDpAsState(
                        targetValue = (depthFromFront * 12).dp,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                        label = "toast_y_${toast.id}"
                    )
                    val cardAlpha by animateFloatAsState(
                        targetValue = (1f - depthFromFront * 0.18f).coerceIn(0.45f, 1f),
                        label = "toast_a_${toast.id}"
                    )

                    GlassToastCard(
                        toast = toast,
                        onDismiss = { onDismiss(toast.id) },
                        onCardClick = if (toasts.size > 1 && depthFromFront == 0) {
                            { expanded = true }
                        } else null,
                        modifier = Modifier
                            .offset(y = offsetY)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                alpha = cardAlpha
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassToastCard(
    toast: GlassToastItem,
    onDismiss: () -> Unit,
    onCardClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val cardShape = RoundedCornerShape(22.dp)
    val cardBg = if (colors.isDark) Color(0xFF1F2127).copy(alpha = 0.88f) else Color(0xFFFAFBFD).copy(alpha = 0.92f)
    val rimBrush = remember(colors.isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (colors.isDark) 0.28f else 0.95f),
                if (colors.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
            )
        )
    }
    val actionBg = if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f)
    val closeBg = if (colors.isDark) Color(0xFF2C2E35) else Color.White

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(toast.id) {
                var totalDy = 0f
                detectVerticalDragGestures(
                    onDragStart = { totalDy = 0f },
                    onVerticalDrag = { _, dy -> totalDy += dy },
                    onDragEnd = {
                        if (totalDy < -36f) onDismiss()
                    }
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, start = 4.dp, end = 4.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = cardShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.44f else 0.14f),
                    spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.44f else 0.14f)
                )
                .clip(cardShape)
                .background(cardBg)
                .border(0.85.dp, rimBrush, cardShape)
                .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = toast.title,
                    fontFamily = IosFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = colors.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (toast.description.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = toast.description,
                        fontFamily = IosFontFamily,
                        fontSize = 13.5.sp,
                        color = colors.secondaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!toast.actionLabel.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(actionBg)
                        .border(0.5.dp, colors.separator, CircleShape)
                        .clickable {
                            toast.onAction?.invoke()
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = toast.actionLabel,
                        fontFamily = IosFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        color = colors.label
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(22.dp)
                .shadow(4.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .background(closeBg)
                .border(0.6.dp, colors.separator, CircleShape)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Dismiss notification",
                tint = colors.secondaryLabel,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun ToastHeaderChip(label: String, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    val bg = if (colors.isDark) Color(0xFF2C2C2E).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.90f)
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(0.6.dp, colors.separator, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = IosFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            color = colors.label
        )
    }
}
