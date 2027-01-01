package com.mail.my.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.mail.my.data.model.MailCategory
import com.mail.my.data.model.MailItem
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.systemGray5
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView
import io.github.neoruaa.glasmio.scaffold.GlasmioPageBody
import io.github.neoruaa.glasmio.scaffold.GlasmioPullToRefreshBox
import io.github.neoruaa.glasmio.scaffold.GlasmioTitleMode
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioTitleTransitionState
import io.github.neoruaa.glasmio.ui.GlasmioCascadingMenu
import io.github.neoruaa.glasmio.ui.GlasmioCascadingMenuItem
import io.github.neoruaa.glasmio.ui.GlasmioContextualAction
import io.github.neoruaa.glasmio.ui.GlasmioContextualActionStyle
import io.github.neoruaa.glasmio.ui.GlasmioListSwipeActions
import io.github.neoruaa.glasmio.ui.GlasmioSwipeActionsConfiguration
import io.github.neoruaa.glasmio.ui.rememberGlasmioSwipeActionsState

@Composable
fun InboxScreen(
    title: String,
    messages: List<MailItem>,
    activeCategory: MailCategory,
    onSelectCategory: (MailCategory) -> Unit,
    unreadFilterOn: Boolean,
    selectMode: Boolean,
    selectedIds: Set<String>,
    onToggleSelectId: (String) -> Unit,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    headerPadding: PaddingValues,
    bottomBarHeight: Dp,
    onCollapseChanged: (Float) -> Unit,
    onOpenMessage: (MailItem) -> Unit,
    onReplyMessage: (MailItem) -> Unit,
    onToggleRead: (String) -> Unit,
    onToggleFlag: (String) -> Unit,
    onTrash: (String) -> Unit
) {
    val colors = GlasmioTheme.colors
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val swipeState = rememberGlasmioSwipeActionsState()
    val titleMotion = rememberGlasmioTitleTransitionState(listState, mode = GlasmioTitleMode.Large)

    SideEffect { onCollapseChanged(titleMotion.title.value) }

    var priorityExpanded by remember { mutableStateOf(true) }
    var contextTarget by remember { mutableStateOf<Pair<MailItem, Rect>?>(null) }

    val displayed = remember(messages, activeCategory, unreadFilterOn) {
        messages.filter { m ->
            val catOk = activeCategory == MailCategory.ALL || m.category == activeCategory
            val unreadOk = !unreadFilterOn || m.isUnread
            catOk && unreadOk
        }
    }

    val priorityItems = remember(messages) {
        messages.filter { it.isPriority && !it.prioritySummary.isNullOrBlank() }
    }

    val subtitleText = when {
        selectMode && selectedIds.isNotEmpty() -> "${selectedIds.size} Selected"
        isRefreshing -> "Updating…"
        unreadFilterOn -> "Filtered by Unread"
        else -> "Updated Just Now"
    }

    // Authentic Apple Mail edge-to-edge pure canvas (NOT grouped Settings cards!)
    val mailCanvasBg = if (colors.isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val bodyPadding = PaddingValues(
        top = headerPadding.calculateTopPadding(),
        bottom = bottomBarHeight + 24.dp
    )

    GlasmioPageBody(
        contentPadding = bodyPadding,
        scrollBarState = listState,
        topBarBlurProgress = titleMotion,
        backgroundColor = mailCanvasBg
    ) { padding ->
        GlasmioPullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
            indicatorPadding = PaddingValues(top = padding.calculateTopPadding())
        ) {
            LazyColumn(
                state = listState,
                flingBehavior = rememberGlasmioFlingBehavior(),
                modifier = Modifier.fillMaxSize(),
                contentPadding = padding
            ) {
                // 1. Apple Mail Large Title + Status Subtitle
                item(key = "inbox_large_title") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = (1f - titleMotion.title.value).coerceIn(0f, 1f) }
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp)
                    ) {
                        Text(
                            text = title,
                            style = IosTypography.largeTitle,
                            fontWeight = FontWeight.Bold,
                            color = colors.content
                        )
                        Text(
                            text = subtitleText,
                            style = IosTypography.footnote,
                            color = colors.secondaryContent
                        )
                    }
                }

                // 2. Authentic Apple Mail Expandable Colorful Category Pills
                item(key = "apple_mail_categories") {
                    AppleMailCategoryBar(
                        selected = activeCategory,
                        onSelect = { tapped ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (tapped == activeCategory && tapped != MailCategory.ALL) {
                                onSelectCategory(MailCategory.ALL)
                            } else {
                                onSelectCategory(tapped)
                            }
                        },
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                // 3. Clean Subtle Apple Intelligence Priority Section (zero distracting moving colors)
                if (priorityItems.isNotEmpty() && !unreadFilterOn && (activeCategory == MailCategory.ALL || activeCategory == MailCategory.PRIMARY)) {
                    item(key = "priority_section") {
                        AppleMailPriorityStrip(
                            items = priorityItems,
                            expanded = priorityExpanded,
                            onToggleExpand = { priorityExpanded = !priorityExpanded },
                            onOpen = onOpenMessage,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                }

                // 4. Edge-to-Edge Apple Mail Conversation List
                if (displayed.isEmpty()) {
                    item(key = "empty_inbox") {
                        GlasmioContentUnavailableView(
                            GlasmioContentUnavailableConfiguration.empty(
                                text = "No Messages",
                                secondaryText = if (unreadFilterOn) "You have no unread messages." else "No mail in ${activeCategory.label}.",
                                systemName = "tray"
                            )
                        )
                    }
                } else {
                    itemsIndexed(displayed, key = { _, item -> item.id }) { idx, msg ->
                        var rowBounds by remember { mutableStateOf<Rect?>(null) }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { rowBounds = it.boundsInWindow() }
                        ) {
                            GlasmioListSwipeActions(
                                state = swipeState,
                                enabled = !selectMode,
                                leadingSwipeActions = GlasmioSwipeActionsConfiguration(
                                    actions = listOf(
                                        GlasmioContextualAction(
                                            title = if (msg.isUnread) "Read" else "Unread",
                                            systemName = if (msg.isUnread) "envelope.open" else "envelope.badge",
                                            backgroundColor = colors.accent
                                        ) { onToggleRead(msg.id) }
                                    ),
                                    performsFirstActionWithFullSwipe = true
                                ),
                                trailingSwipeActions = GlasmioSwipeActionsConfiguration(
                                    actions = listOf(
                                        GlasmioContextualAction(
                                            title = "Trash",
                                            style = GlasmioContextualActionStyle.Destructive,
                                            systemName = "trash.fill",
                                            backgroundColor = colors.destructive
                                        ) { onTrash(msg.id) },
                                        GlasmioContextualAction(
                                            title = if (msg.isFlagged) "Unflag" else "Flag",
                                            systemName = "flag.fill",
                                            backgroundColor = Color(0xFFFF9500)
                                        ) { onToggleFlag(msg.id) }
                                    ),
                                    performsFirstActionWithFullSwipe = true
                                )
                            ) {
                                AppleMailConversationRow(
                                    item = msg,
                                    selectMode = selectMode,
                                    selected = msg.id in selectedIds,
                                    showTopSeparator = idx > 0,
                                    onClick = {
                                        if (selectMode) {
                                            onToggleSelectId(msg.id)
                                        } else {
                                            onOpenMessage(msg)
                                        }
                                    },
                                    onLongClick = {
                                        if (!selectMode) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            rowBounds?.let { contextTarget = msg to it }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Native Glasmio C++ SDF Liquid Context Menu on Long-Press of any email row!
    contextTarget?.let { (msg, bounds) ->
        GlasmioCascadingMenu(
            anchorBounds = bounds,
            title = msg.senderName,
            expandedDescription = "Message actions",
            collapsedDescription = "Close",
            onDismiss = { contextTarget = null },
            headerActions = listOf(
                GlasmioCascadingMenuItem(
                    title = "Reply",
                    systemName = "arrowshape.turn.up.left",
                    onClick = { onReplyMessage(msg) }
                ),
                GlasmioCascadingMenuItem(
                    title = if (msg.isFlagged) "Unflag" else "Flag",
                    systemName = if (msg.isFlagged) "flag" else "flag.fill",
                    onClick = { onToggleFlag(msg.id) }
                ),
                GlasmioCascadingMenuItem(
                    title = "Trash",
                    systemName = "trash.fill",
                    destructive = true,
                    onClick = { onTrash(msg.id) }
                )
            ),
            items = listOf(
                GlasmioCascadingMenuItem(
                    title = "Open Conversation",
                    systemName = "envelope.open",
                    onClick = { onOpenMessage(msg) }
                ),
                GlasmioCascadingMenuItem(
                    title = if (msg.isUnread) "Mark as Read" else "Mark as Unread",
                    systemName = if (msg.isUnread) "checkmark.circle" else "envelope.badge",
                    onClick = { onToggleRead(msg.id) }
                ),
                GlasmioCascadingMenuItem(
                    title = "Move to Trash",
                    systemName = "trash",
                    destructive = true,
                    separatorBefore = true,
                    onClick = { onTrash(msg.id) }
                )
            )
        )
    }
}

@Composable
private fun AppleMailCategoryBar(
    selected: MailCategory,
    onSelect: (MailCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GlasmioTheme.colors
    val pillShape = ContinuousRoundedRectangle(14.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MailCategory.entries.forEach { cat ->
            val isSelected = selected == cat
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) {
                    if (cat == MailCategory.ALL) {
                        if (colors.isDark) Color(0xFF3A3A3C) else Color(0xFF1C1C1E)
                    } else {
                        cat.accentColor
                    }
                } else {
                    colors.systemGray5
                },
                label = "cat_bg_${cat.name}"
            )
            val fgColor by animateColorAsState(
                targetValue = if (isSelected) Color.White else colors.secondaryContent,
                label = "cat_fg_${cat.name}"
            )

            Row(
                modifier = Modifier
                    .height(38.dp)
                    .clip(pillShape)
                    .background(bgColor)
                    .clickable { onSelect(cat) }
                    .animateContentSize(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium))
                    .padding(horizontal = if (isSelected) 14.dp else 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SfIcon(
                    systemName = cat.sfSymbol,
                    contentDescription = cat.label,
                    size = 15.dp,
                    tint = fgColor
                )
                if (isSelected) {
                    Text(
                        text = cat.label,
                        style = IosTypography.subheadline,
                        fontWeight = FontWeight.SemiBold,
                        color = fgColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleMailPriorityStrip(
    items: List<MailItem>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpen: (MailItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GlasmioTheme.colors
    val cardShape = ContinuousRoundedRectangle(20.dp)
    val surfaceColor = if (colors.isDark) Color(0xFF161822) else Color(0xFFF5F6FA)
    val borderColor = if (colors.isDark) Color(0xFF383B52).copy(alpha = 0.55f) else Color(0xFF007AFF).copy(alpha = 0.14f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(surfaceColor)
            .border(0.75.dp, borderColor, cardShape)
            .animateContentSize(spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                SfIcon("sparkles", null, size = 14.dp, tint = Color(0xFFBF5AF2))
                Text(
                    text = "PRIORITY · ${items.size}",
                    style = IosTypography.caption1,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                    color = colors.secondaryContent
                )
            }
            SfIcon(
                systemName = if (expanded) "chevron.up" else "chevron.down",
                contentDescription = null,
                size = 12.dp,
                tint = colors.secondaryContent
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEachIndexed { idx, pm ->
                    if (idx > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 58.dp, end = 14.dp),
                            thickness = 0.5.dp,
                            color = colors.separator
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpen(pm) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(pm.avatarColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = pm.initials,
                                style = IosTypography.caption1,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = pm.senderName,
                                style = IosTypography.subheadline,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.content,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = pm.prioritySummary ?: pm.snippet,
                                style = IosTypography.footnote,
                                color = colors.secondaryContent,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppleMailConversationRow(
    item: MailItem,
    selectMode: Boolean,
    selected: Boolean,
    showTopSeparator: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val colors = GlasmioTheme.colors
    val rowBg = if (colors.isDark) Color(0xFF000000) else Color(0xFFFFFFFF)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
    ) {
        if (showTopSeparator) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 66.dp),
                thickness = 0.5.dp,
                color = colors.separator
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(start = 6.dp, end = 16.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Authentic Apple Mail left unread dot gutter (NEVER covers avatar!)
            Box(
                modifier = Modifier
                    .width(14.dp)
                    .padding(top = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!selectMode && item.isUnread) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(colors.accent)
                    )
                }
            }

            // Avatar or Select Checkbox
            Box(
                modifier = Modifier
                    .padding(top = 1.dp, end = 11.dp)
                    .size(38.dp),
                contentAlignment = Alignment.Center
            ) {
                if (selectMode) {
                    SfIcon(
                        systemName = if (selected) "checkmark.circle.fill" else "circle",
                        contentDescription = null,
                        size = 24.dp,
                        tint = if (selected) colors.accent else colors.secondaryContent
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(item.avatarColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.initials,
                            style = IosTypography.footnote,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }

            // Sender + Time + Subject + 2-Line Snippet
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.senderName,
                        style = IosTypography.headline,
                        fontWeight = if (item.isUnread) FontWeight.Bold else FontWeight.SemiBold,
                        color = colors.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (item.hasAttachments) {
                            SfIcon("paperclip", null, size = 12.dp, tint = colors.secondaryContent)
                        }
                        if (item.isFlagged) {
                            SfIcon("flag.fill", null, size = 12.dp, tint = Color(0xFFFF9500))
                        }
                        Text(
                            text = item.timestampLabel,
                            style = IosTypography.subheadline,
                            color = colors.secondaryContent
                        )
                        SfIcon("chevron.right", null, size = 11.dp, tint = colors.tertiaryContent)
                    }
                }

                Text(
                    text = item.subject,
                    style = IosTypography.subheadline,
                    fontWeight = if (item.isUnread) FontWeight.SemiBold else FontWeight.Normal,
                    color = colors.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = item.snippet,
                    style = IosTypography.subheadline,
                    color = colors.secondaryContent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
