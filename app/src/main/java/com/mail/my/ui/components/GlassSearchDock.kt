package com.mail.my.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Subject
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.mail.my.data.model.MailItem
import com.mail.my.data.model.SearchField
import com.mail.my.ui.theme.IosFontFamily
import com.mail.my.ui.theme.LocalAppColors
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay

fun searchFieldIcon(field: SearchField): ImageVector = when (field) {
    SearchField.TO -> Icons.AutoMirrored.Rounded.Send
    SearchField.FROM -> Icons.Rounded.Person
    SearchField.SUBJECT -> Icons.Rounded.Subject
    SearchField.BODY -> Icons.Rounded.Description
}

/**
 * Authentic `video_5.mp4` (`GlassSearch`) Bottom Search Dock for My Mail:
 * - Idle: `[Filter]` `[ Search ]` `[Compose]`
 * - Focused & empty: After `480ms`, layer droplets `(To) (From) (Subject) (Body)` bud off the right end!
 * - Tap a droplet: locks into that single layer with a tinted `[icon] Label` badge inside the search field
 *   and opens the unified Liquid Glass results panel smoothly above the bar.
 * - Typing: droplets melt back in, unified Liquid Glass panel expands smoothly showing layer chips
 *   (`To`, `From`, `Subject`, `Body`), inline best-match ghost completion, and live matching mail results (or `"No results"`).
 */
@Composable
fun GlassMailSearchDock(
    searchOpen: Boolean,
    searchQuery: String,
    activeSearchField: SearchField?,
    results: List<MailItem>,
    unreadFilterOn: Boolean,
    backdrop: Backdrop?,
    hazeState: HazeState?,
    onToggleUnreadFilter: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectField: (SearchField?) -> Unit,
    onOpenMessage: (MailItem) -> Unit,
    onCompose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val haptic = LocalHapticFeedback.current

    var showBuddingDroplets by remember { mutableStateOf(false) }
    LaunchedEffect(searchOpen, searchQuery, activeSearchField) {
        if (searchOpen && searchQuery.isEmpty() && activeSearchField == null) {
            delay(480L)
            showBuddingDroplets = true
        } else {
            showBuddingDroplets = false
        }
    }

    val showResultsCard = searchOpen && (searchQuery.isNotEmpty() || activeSearchField != null)

    val bestMatchHint = remember(searchQuery, results, activeSearchField) {
        val q = searchQuery.trim()
        if (q.isEmpty() || results.isEmpty()) null
        else {
            val top = results.first()
            val candidate = when (activeSearchField) {
                SearchField.FROM -> top.senderName
                SearchField.TO -> top.toEmails
                else -> top.subject
            }
            if (candidate.startsWith(q, ignoreCase = true) && candidate.length > q.length) {
                candidate.substring(q.length)
            } else {
                null
            }
        }
    }

    val panelBg = if (colors.isDark) Color(0xFF1C1E24).copy(alpha = 0.88f) else Color(0xFFFAFBFD).copy(alpha = 0.92f)
    val rimBrush = remember(colors.isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (colors.isDark) 0.28f else 0.95f),
                if (colors.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
            )
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AnimatedVisibility(
            visible = showResultsCard,
            enter = expandVertically(
                expandFrom = Alignment.Bottom,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 380f)
            ) + fadeIn(),
            exit = shrinkVertically(
                shrinkTowards = Alignment.Bottom,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 440f)
            ) + fadeOut()
        ) {
            FloatingGlassCard(
                backdrop = backdrop,
                cornerRadius = 24.dp
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
            ) {
                if (activeSearchField == null && searchQuery.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        SearchField.entries.forEach { field ->
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (colors.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f))
                                    .border(0.5.dp, colors.separator, CircleShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectField(field)
                                    }
                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = searchFieldIcon(field),
                                    contentDescription = null,
                                    tint = colors.secondaryLabel,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = field.label,
                                    fontFamily = IosFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = colors.label
                                )
                            }
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp, start = 12.dp, end = 12.dp),
                        thickness = 0.5.dp,
                        color = colors.separator
                    )
                }

                if (results.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No results",
                            fontFamily = IosFontFamily,
                            fontSize = 14.5.sp,
                            color = colors.secondaryLabel
                        )
                    }
                } else {
                    val shown = results.take(4)
                    shown.forEachIndexed { idx, msg ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenMessage(msg)
                                }
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(msg.avatarColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = msg.initials,
                                    fontFamily = IosFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp,
                                    color = Color.White
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = msg.subject,
                                    fontFamily = IosFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.5.sp,
                                    color = colors.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = msg.senderName,
                                    fontFamily = IosFontFamily,
                                    fontSize = 12.5.sp,
                                    color = colors.secondaryLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = activeSearchField?.label ?: msg.category.label,
                                fontFamily = IosFontFamily,
                                fontSize = 11.5.sp,
                                color = colors.tertiaryLabel
                            )
                        }
                        if (idx < shown.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 55.dp, end = 14.dp),
                                thickness = 0.5.dp,
                                color = colors.separator
                            )
                        }
                    }
                }
            }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!searchOpen) {
                IosLiquidGlassCircleButton(
                    icon = Icons.Rounded.FilterList,
                    contentDescription = "Filter unread",
                    onClick = onToggleUnreadFilter,
                    backdrop = backdrop,
                    hazeState = hazeState,
                    size = 46.dp,
                    iconSize = 21.dp,
                    iconTint = if (unreadFilterOn) Color.White else colors.label,
                    surfaceColor = if (unreadFilterOn) Color(0xFF0A84FF).copy(alpha = 0.88f) else null
                )
            }

            IosLiquidGlassPill(
                modifier = Modifier.weight(1f),
                backdrop = backdrop,
                hazeState = hazeState,
                height = 46.dp,
                cornerRadius = 23.dp,
                contentPadding = PaddingValues(horizontal = 13.dp),
                onClick = if (!searchOpen) onOpenSearch else null,
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.secondaryLabel,
                        modifier = Modifier.size(18.dp)
                    )

                    if (searchOpen && activeSearchField != null) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (colors.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectField(null)
                                }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = searchFieldIcon(activeSearchField),
                                contentDescription = null,
                                tint = colors.label,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = activeSearchField.label,
                                fontFamily = IosFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = colors.label
                            )
                        }
                    }

                    if (searchOpen) {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search",
                                    fontFamily = IosFontFamily,
                                    fontSize = 16.sp,
                                    color = colors.secondaryLabel,
                                    maxLines = 1
                                )
                            } else if (bestMatchHint != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = searchQuery,
                                        fontFamily = IosFontFamily,
                                        fontSize = 16.sp,
                                        color = Color.Transparent,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = bestMatchHint,
                                        fontFamily = IosFontFamily,
                                        fontSize = 16.sp,
                                        color = colors.tertiaryLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = IosFontFamily,
                                    fontSize = 16.sp,
                                    color = colors.label
                                ),
                                cursorBrush = SolidColor(colors.blue),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (activeSearchField != null) {
                            Icon(
                                imageVector = searchFieldIcon(activeSearchField),
                                contentDescription = activeSearchField.label,
                                tint = colors.secondaryLabel,
                                modifier = Modifier.size(18.dp)
                            )
                        } else if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = colors.secondaryLabel,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { onQueryChange("") }
                            )
                        }
                    } else {
                        Text(
                            text = "Search",
                            fontFamily = IosFontFamily,
                            fontSize = 16.sp,
                            color = colors.secondaryLabel
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showBuddingDroplets,
                enter = expandHorizontally(
                    expandFrom = Alignment.Start,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)
                ) + scaleIn(initialScale = 0.45f) + fadeIn(),
                exit = shrinkHorizontally(
                    shrinkTowards = Alignment.Start,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 460f)
                ) + scaleOut(targetScale = 0.45f) + fadeOut()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SearchField.entries.forEach { field ->
                        IosLiquidGlassCircleButton(
                            icon = searchFieldIcon(field),
                            contentDescription = "Search ${field.label}",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectField(field)
                            },
                            backdrop = backdrop,
                            hazeState = hazeState,
                            size = 42.dp,
                            iconSize = 18.dp,
                            iconTint = colors.label
                        )
                    }
                }
            }

            if (!showBuddingDroplets) {
                IosLiquidGlassCircleButton(
                    icon = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Edit,
                    contentDescription = if (searchOpen) "Close search" else "Compose",
                    onClick = {
                        if (searchOpen) onCloseSearch() else onCompose()
                    },
                    backdrop = backdrop,
                    hazeState = hazeState,
                    size = 46.dp,
                    iconSize = 20.dp,
                    iconTint = colors.label
                )
            }
        }
    }
}
