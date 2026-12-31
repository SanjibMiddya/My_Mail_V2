package com.mail.my.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mail.my.ui.theme.IosFontFamily
import com.mail.my.ui.theme.LocalAppColors
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

/**
 * 3D Perspective Drum Date & Time Wheel (120Hz native Compose + snap fling + haptic tick).
 */
@Composable
fun IosDateWheel(
    selectedDayIndex: Int,
    selectedHour: Int,
    selectedMinuteIndex: Int,
    onSelectionChange: (dayIndex: Int, hour: Int, minuteIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val days = remember { listOf("Today", "Tomorrow", "Sat, 3 Jan", "Sun, 4 Jan", "Mon, 5 Jan", "Tue, 6 Jan") }
    val hours = remember { (0..23).map { String.format("%02d", it) } }
    val minutes = remember { listOf("00", "05", "10", "15", "20", "25", "30", "35", "40", "45", "50", "55") }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .height(38.dp)
                .background(
                    if (colors.isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.06f),
                    RoundedCornerShape(12.dp)
                )
                .border(
                    0.5.dp,
                    if (colors.isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.08f),
                    RoundedCornerShape(12.dp)
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WheelColumn(
                items = days,
                initialIndex = selectedDayIndex.coerceIn(0, days.lastIndex),
                onIndexSelected = { onSelectionChange(it, selectedHour, selectedMinuteIndex) },
                modifier = Modifier.weight(1.7f)
            )
            WheelColumn(
                items = hours,
                initialIndex = selectedHour.coerceIn(0, hours.lastIndex),
                onIndexSelected = { onSelectionChange(selectedDayIndex, it, selectedMinuteIndex) },
                modifier = Modifier.weight(0.75f)
            )
            Text(
                text = ":",
                fontFamily = IosFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                color = colors.label
            )
            WheelColumn(
                items = minutes,
                initialIndex = selectedMinuteIndex.coerceIn(0, minutes.lastIndex),
                onIndexSelected = { onSelectionChange(selectedDayIndex, selectedHour, it) },
                modifier = Modifier.weight(0.75f)
            )
        }
    }
}

@Composable
private fun WheelColumn(
    items: List<String>,
    initialIndex: Int,
    onIndexSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val haptic = LocalHapticFeedback.current
    val itemH = 36.dp
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val fling = rememberSnapFlingBehavior(lazyListState = listState)

    val centerIndex by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val viewportMid = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            layout.visibleItemsInfo.minByOrNull { info ->
                abs((info.offset + info.size / 2) - viewportMid)
            }?.index ?: initialIndex
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { centerIndex }
            .distinctUntilChanged()
            .collect { idx ->
                if (idx in items.indices) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onIndexSelected(idx)
                }
            }
    }

    LazyColumn(
        state = listState,
        flingBehavior = fling,
        contentPadding = PaddingValues(vertical = 72.dp),
        modifier = modifier.height(180.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        itemsIndexed(items) { idx, label ->
            val dist = abs(idx - centerIndex)
            val rotX = ((idx - centerIndex).coerceIn(-3, 3)) * 20f
            val alpha = when (dist) {
                0 -> 1f
                1 -> 0.56f
                2 -> 0.26f
                else -> 0.10f
            }
            val scale = when (dist) {
                0 -> 1.04f
                1 -> 0.94f
                else -> 0.86f
            }
            Box(
                modifier = Modifier
                    .height(itemH)
                    .fillMaxWidth()
                    .graphicsLayer {
                        rotationX = rotX
                        cameraDistance = 12f * density
                        this.alpha = alpha
                        scaleX = scale
                        scaleY = scale
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontFamily = IosFontFamily,
                    fontSize = 17.sp,
                    fontWeight = if (dist == 0) FontWeight.SemiBold else FontWeight.Normal,
                    color = colors.label,
                    maxLines = 1
                )
            }
        }
    }
}
