package com.mail.my.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
    val subItems: List<LiquidMenuItemSpec>? = null,
    val onClick: () -> Unit = {}
)

/**
 * Authentic tap-based iOS 27 `GlassMenu` item list (`video_3.mp4`):
 * - Clean standard TAP selection with crisp iOS press highlight (ZERO drag/glide interception).
 * - Built-in nested submenu navigation (`subItems`, e.g., `Move to >`) inside the same Liquid Glass card.
 */
@Composable
fun LiquidMenuColumn(
    items: List<LiquidMenuItemSpec>,
    modifier: Modifier = Modifier,
    width: Dp = 228.dp
) {
    val colors = LocalAppColors.current
    val haptic = LocalHapticFeedback.current
    var activeSubmenu by remember { mutableStateOf<LiquidMenuItemSpec?>(null) }

    AnimatedContent(
        targetState = activeSubmenu,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally(tween(200)) { it / 3 } + fadeIn(tween(170))) togetherWith
                    (slideOutHorizontally(tween(180)) { -it / 4 } + fadeOut(tween(130)))
            } else {
                (slideInHorizontally(tween(200)) { -it / 3 } + fadeIn(tween(170))) togetherWith
                    (slideOutHorizontally(tween(180)) { it / 4 } + fadeOut(tween(130)))
            }
        },
        modifier = modifier.width(width),
        label = "glass_menu_level"
    ) { sub ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            if (sub != null) {
                TapMenuRow(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    label = sub.label,
                    tint = colors.secondaryLabel,
                    textColor = colors.secondaryLabel,
                    trailingChevron = false,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activeSubmenu = null
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    thickness = 0.5.dp,
                    color = colors.separator
                )
                sub.subItems.orEmpty().forEachIndexed { idx, child ->
                    if (child.dividerBefore && idx > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            thickness = 0.5.dp,
                            color = colors.separator
                        )
                    }
                    TapMenuRow(
                        icon = child.icon,
                        label = child.label,
                        tint = if (child.destructive) colors.red else colors.secondaryLabel,
                        textColor = if (child.destructive) colors.red else colors.label,
                        trailingChevron = false,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            child.onClick()
                        }
                    )
                }
            } else {
                items.forEachIndexed { idx, item ->
                    if (item.dividerBefore && idx > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            thickness = 0.5.dp,
                            color = colors.separator
                        )
                    }
                    val hasSub = !item.subItems.isNullOrEmpty()
                    TapMenuRow(
                        icon = item.icon,
                        label = item.label,
                        tint = if (item.destructive) colors.red else colors.secondaryLabel,
                        textColor = if (item.destructive) colors.red else colors.label,
                        trailingChevron = hasSub,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (hasSub) {
                                activeSubmenu = item
                            } else {
                                item.onClick()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TapMenuRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    textColor: Color,
    trailingChevron: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalAppColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressBg = if (pressed) {
        if (colors.isDark) Color.White.copy(alpha = 0.13f) else Color.Black.copy(alpha = 0.07f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(pressBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            fontFamily = IosFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailingChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.tertiaryLabel,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}
