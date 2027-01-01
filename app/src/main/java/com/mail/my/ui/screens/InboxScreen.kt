package com.mail.my.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.mail.my.data.model.MailCategory
import com.mail.my.data.model.MailItem
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosCardGroupSpacing
import io.github.neoruaa.glasmio.core.IosPageHorizontalPadding
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView
import io.github.neoruaa.glasmio.scaffold.GlasmioPageBody
import io.github.neoruaa.glasmio.scaffold.GlasmioPullToRefreshBox
import io.github.neoruaa.glasmio.scaffold.GlasmioTitleMode
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioTitleTransitionState
import io.github.neoruaa.glasmio.ui.GlasmioCardTitle
import io.github.neoruaa.glasmio.ui.GlasmioCascadingMenu
import io.github.neoruaa.glasmio.ui.GlasmioCascadingMenuItem
import io.github.neoruaa.glasmio.ui.GlasmioContextualAction
import io.github.neoruaa.glasmio.ui.GlasmioContextualActionStyle
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioListSwipeActions
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSwipeActionsConfiguration
import io.github.neoruaa.glasmio.ui.rememberGlasmioSwipeActionsState

@Composable
fun InboxScreen(
    title: String,
    messages: List<MailItem>,
    showCategories: Boolean,
    activeCategory: MailCategory,
    onSelectCategory: (MailCategory) -> Unit,
    unreadFilterOn: Boolean,
    selectMode: Boolean,
    selectedIds: Set<String>,
    onToggleSelectId: (String) -> Unit,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    headerPadding: PaddingValues,
    bottomPadding: Dp,
    onBindPageScroll: (ScrollableState?) -> Unit,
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

    DisposableEffect(listState) {
        onBindPageScroll(listState)
        onDispose { onBindPageScroll(null) }
    }
    SideEffect { onCollapseChanged(titleMotion.title.value) }

    var priorityExpanded by remember { mutableStateOf(true) }
    var contextTarget by remember { mutableStateOf<Pair<MailItem, Rect>?>(null) }

    val displayed = remember(messages, showCategories, activeCategory, unreadFilterOn) {
        messages.filter { m ->
            val catOk = !showCategories || activeCategory == MailCategory.ALL || m.category == activeCategory
            val unreadOk = !unreadFilterOn || m.isUnread
            catOk && unreadOk
        }
    }

    val priorityItems = remember(messages, showCategories) {
        if (!showCategories) emptyList()
        else messages.filter { it.isPriority && !it.prioritySummary.isNullOrBlank() }
    }

    val subtitleText = when {
        selectMode && selectedIds.isNotEmpty() -> "${selectedIds.size} Selected"
        isRefreshing -> "Updating…"
        unreadFilterOn -> "Filtered by Unread"
        else -> "Updated Just Now · ${displayed.size} messages"
    }

    val bodyPadding = PaddingValues(
        start = IosPageHorizontalPadding,
        top = headerPadding.calculateTopPadding(),
        end = IosPageHorizontalPadding,
        bottom = bottomPadding + 24.dp
    )

    GlasmioPageBody(
        contentPadding = bodyPadding,
        scrollBarState = listState,
        topBarBlurProgress = titleMotion,
        backgroundColor = colors.groupedBackground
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
                contentPadding = padding,
                verticalArrangement = Arrangement.spacedBy(IosCardGroupSpacing)
            ) {
                // 1. Native Glasmio Large Title
                item(key = "inbox_large_title") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = (1f - titleMotion.title.value).coerceIn(0f, 1f) }
                            .padding(horizontal = 4.dp)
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

                // 2. Native Glasmio Optical Lens Segmented Control (sliding magnifying glass lens!)
                if (showCategories) {
                    item(key = "glasmio_category_control") {
                        GlasmioSegmentedControl(
                            items = MailCategory.entries.map { it to it.label },
                            selected = activeCategory,
                            onSelected = onSelectCategory,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 3. Native Glasmio Grouped Priority Section
                if (priorityItems.isNotEmpty() && !unreadFilterOn && (activeCategory == MailCategory.ALL || activeCategory == MailCategory.PRIMARY)) {
                    item(key = "priority_group") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            GlasmioCardTitle("Priority")
                            GlasmioGroupedList {
                                GlasmioListRow(
                                    title = "${priorityItems.size} Priority Messages",
                                    systemName = "sparkles",
                                    showTopSeparator = false,
                                    onClick = { priorityExpanded = !priorityExpanded },
                                    trailing = {
                                        SfIcon(
                                            systemName = if (priorityExpanded) "chevron.up" else "chevron.down",
                                            contentDescription = null,
                                            size = 12.dp,
                                            tint = colors.secondaryContent
                                        )
                                    }
                                )
                                AnimatedVisibility(visible = priorityExpanded) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        priorityItems.forEach { pm ->
                                            GlasmioListRow(
                                                title = pm.senderName,
                                                subtitle = pm.prioritySummary ?: pm.snippet,
                                                leading = {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .clip(CircleShape)
                                                            .background(pm.avatarColor),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = pm.initials,
                                                            style = IosTypography.footnote,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White
                                                        )
                                                    }
                                                },
                                                onClick = { onOpenMessage(pm) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Native Glasmio Grouped Mail List with Swipe Actions & Long-Press Cascading Menu
                if (displayed.isEmpty()) {
                    item(key = "empty_inbox") {
                        GlasmioContentUnavailableView(
                            GlasmioContentUnavailableConfiguration.empty(
                                text = "No Messages",
                                secondaryText = if (unreadFilterOn) "You have no unread messages." else "This mailbox is empty.",
                                systemName = "tray"
                            )
                        )
                    }
                } else {
                    item(key = "messages_group") {
                        GlasmioGroupedList {
                            displayed.forEachIndexed { idx, msg ->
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
                                        GlasmioMailRow(
                                            item = msg,
                                            selectMode = selectMode,
                                            selected = msg.id in selectedIds,
                                            showTopSeparator = idx > 0,
                                            onClick = {
                                                if (selectMode) onToggleSelectId(msg.id)
                                                else onOpenMessage(msg)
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
        }
    }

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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlasmioMailRow(
    item: MailItem,
    selectMode: Boolean,
    selected: Boolean,
    showTopSeparator: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val colors = GlasmioTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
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
                .padding(start = 6.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Left unread indicator gutter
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
                            style = IosTypography.footnote,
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
