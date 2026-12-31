package com.mail.my.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mail.my.ui.theme.IosFontFamily
import com.mail.my.ui.theme.LocalAppColors

@Immutable
data class LiquidMenuItemSpec(
    val icon: ImageVector,
    val label: String,
    val destructive: Boolean = false,
    val dividerBefore: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Authentic iOS 27 `GlassMenu` item list with continuous finger-drag highlight tracking:
 * - Touch down or drag vertically across menu items and a luminous frosted glass selection pill
 *   glides smoothly on a spring from item to item with a crisp haptic detent on every item switch.
 * - Releasing on an item triggers its action cleanly.
 */
@Composable
fun LiquidMenuColumn(
    items: List<LiquidMenuItemSpec>,
    modifier: Modifier = Modifier,
    width: Dp = 224.dp
) {
    val colors = LocalAppColors.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val itemHeight = 44.dp
    val padV = 6.dp
    val padH = 6.dp
    val itemHeightPx = with(density) { itemHeight.toPx() }
    val padVPx = with(density) { padV.toPx() }

    var activeIdx by remember { mutableIntStateOf(-1) }
    val pillY by animateFloatAsState(
        targetValue = if (activeIdx >= 0) activeIdx * itemHeightPx else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 520f),
        label = "menu_highlight_y"
    )
    val pillAlpha by animateFloatAsState(
        targetValue = if (activeIdx >= 0) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.90f, stiffness = 620f),
        label = "menu_highlight_alpha"
    )

    val pillFill = if (colors.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val pillRim = if (colors.isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.65f)

    Box(
        modifier = modifier
            .width(width)
            .padding(horizontal = padH, vertical = padV)
            .pointerInput(items, itemHeightPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    fun indexAt(y: Float): Int {
                        val idx = (y / itemHeightPx).toInt()
                        return if (idx in items.indices) idx else -1
                    }
                    var current = indexAt(down.position.y)
                    if (current != activeIdx) {
                        activeIdx = current
                        if (current >= 0) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    var releasedInside = false
                    try {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Main)
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                            if (ch == null || !ch.pressed) {
                                if (ch != null) {
                                    val insideX = ch.position.x in -16f..(size.width + 16f)
                                    val idx = if (insideX) indexAt(ch.position.y) else -1
                                    current = idx
                                    releasedInside = idx in items.indices
                                    ch.consume()
                                }
                                break
                            }
                            ch.consume()
                            val insideX = ch.position.x in -24f..(size.width + 24f)
                            val nextIdx = if (insideX) indexAt(ch.position.y) else -1
                            if (nextIdx != current) {
                                current = nextIdx
                                activeIdx = nextIdx
                                if (nextIdx >= 0) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    } finally {
                        activeIdx = -1
                    }
                    if (releasedInside && current in items.indices) {
                        items[current].onClick()
                    }
                }
            }
    ) {
        // Spring-sliding Liquid Glass selection pill behind the items
        if (pillAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .graphicsLayer {
                        translationY = pillY
                        alpha = pillAlpha
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(pillFill)
                    .border(0.6.dp, pillRim, RoundedCornerShape(14.dp))
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { idx, item ->
                if (item.dividerBefore && idx > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        thickness = 0.5.dp,
                        color = colors.separator
                    )
                }
                val isHot = idx == activeIdx
                val ink = if (item.destructive) colors.red else colors.label
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = if (item.destructive) colors.red else if (isHot) colors.blue else colors.secondaryLabel,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = item.label,
                        fontFamily = IosFontFamily,
                        fontWeight = if (isHot) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 15.sp,
                        color = ink
                    )
                }
            }
        }
    }
}
