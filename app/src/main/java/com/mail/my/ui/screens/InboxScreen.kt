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
import androidx.compose.foundation.gestures.ScrollableState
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
import androidx.compose.ui.unit.sp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.mail.my.data.model.InboxViewMode
import com.mail.my.data.model.MailCategory
import com.mail.my.data.model.MailFilterConfig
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
import io.github.neoruaa.glasmio.ui.GlasmioProgressView
import io.github.neoruaa.glasmio.ui.GlasmioProgressViewStyle
import io.github.neoruaa.glasmio.ui.GlasmioSwipeActionsConfiguration
import io.github.neoruaa.glasmio.ui.rememberGlasmioSwipeActionsState

@Composable
fun InboxScreen(
    title: String,
    messages: List<MailItem>,
    supportsCategories: Boolean,
    viewMode: InboxViewMode,
    showContactPhotos: Boolean,
    activeCategory: MailCategory,
    onSelectCategory: (MailCategory) -> Unit,
    filterConfig: MailFilterConfig,
    undoSendSeconds: Int,
    onUndoSend: () -> Unit,
    selectMode: Boolean,
    selectedIds: Set<String>,
    onToggleSelectId: (String) -> Unit,
    isRefreshing: Boolean,
    syncProgress: Float,
    onRefresh: () -> Unit,
    headerPadding: PaddingValues,
    bottomPadding: Dp,
    onBindPageScroll: (ScrollableState?) -> Unit,
    onCollapseChanged: (Float) -> Unit,
    onOpenMessage: (MailItem) -> Unit,
    onReplyMessage: (MailItem) -> Unit,
    onToggleRead: (String) -> Unit,
    onToggleFlag: (String) -> Unit,
    onArchive: (String) -> Unit,
    onTrash: (String) -> Unit,
    onQuickRemind: (MailItem, String) -> Unit,
    onOpenCustomRemind: (MailItem) -> Unit,
    onOpenCategorizeSender: (MailItem) -> Unit,
    onPinOtpLiveUpdate: (MailItem) -> Unit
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
    var dismissedBannerCat by remember { mutableStateOf(setOf<MailCategory>()) }
    var contextTarget by remember { mutableStateOf<Pair<MailItem, Rect>?>(null) }
    var remindMenuTarget by remember { mutableStateOf<Pair<MailItem, Rect>?>(null) }

    val showCategoryStrip = supportsCategories && viewMode == InboxViewMode.CATEGORIES

    val displayed = remember(messages, showCategoryStrip, activeCategory, filterConfig) {
        messages.filter { m ->
            val catOk = !showCategoryStrip || activeCategory == MailCategory.ALL || m.category == activeCategory
            val unreadOk = !filterConfig.unreadOnly || m.isUnread
            val flagOk = !filterConfig.flaggedOnly || m.isFlagged
            val attOk = !filterConfig.attachmentsOnly || m.hasAttachments
            val vipOk = !filterConfig.vipOnly || m.isVip
            val todayOk = !filterConfig.todayOnly || m.isToday
            catOk && unreadOk && flagOk && attOk && vipOk && todayOk
        }
    }

    val priorityItems = remember(messages, showCategoryStrip, activeCategory, filterConfig) {
        if (!showCategoryStrip || filterConfig.isActive) emptyList()
        else if (activeCategory == MailCategory.PRIMARY || activeCategory == MailCategory.ALL) {
            messages.filter { it.isPriority && !it.prioritySummary.isNullOrBlank() }
        } else emptyList()
    }

    val subtitleText = when {
        selectMode && selectedIds.isNotEmpty() -> "${selectedIds.size} Selected"
        isRefreshing -> "Checking for Mail…"
        filterConfig.isActive -> "Filtered · ${filterConfig.summaryLabel}"
        else -> "Updated Just Now"
    }

    // Authentic edge-to-edge pure Apple Mail canvas
    val canvasBg = if (colors.isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    // Extra 10.dp top clearance guarantees the large "Inbox" title NEVER sits behind the `<` glass pill!
    val bodyPadding = PaddingValues(
        top = headerPadding.calculateTopPadding() + 10.dp,
        bottom = bottomPadding + 32.dp
    )

    GlasmioPageBody(
        contentPadding = bodyPadding,
        scrollBarState = listState,
        topBarBlurProgress = titleMotion,
        backgroundColor = canvasBg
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
                // 1. Apple Mail Large Title + Status / Undo Send Pill (`4324.jpg`!)
                item(key = "inbox_large_title") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = (1f - titleMotion.title.value).coerceIn(0f, 1f) }
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = title,
                                style = IosTypography.largeTitle,
                                fontWeight = FontWeight.Bold,
                                color = colors.content
                            )
                            if (undoSendSeconds > 0) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.accent.copy(alpha = 0.14f))
                                        .clickable(onClick = onUndoSend)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    SfIcon("arrowshape.turn.up.left", null, size = 12.dp, tint = colors.accent)
                                    Text(
                                        text = "Undo Send (${undoSendSeconds}s)",
                                        style = IosTypography.footnote,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.accent
                                    )
                                }
                            }
                        }
                        Text(
                            text = subtitleText,
                            style = IosTypography.footnote,
                            color = colors.secondaryContent
                        )
                        if (isRefreshing && syncProgress > 0f) {
                            Spacer(Modifier.height(6.dp))
                            GlasmioProgressView(
                                progress = syncProgress,
                                progressViewStyle = GlasmioProgressViewStyle.Bar,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 2. Authentic Apple Mail Colorful Expandable Category Pills (hidden in List View!)
                if (showCategoryStrip) {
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
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }

                    // Tinted Category Info Banner (`4324.jpg` / `4323.jpg`: Transactions Green, Updates Indigo, Promotions Pink, All Mail Slate!)
                    if (activeCategory != MailCategory.PRIMARY && activeCategory !in dismissedBannerCat) {
                        item(key = "cat_banner_${activeCategory.name}") {
                            CategoryInfoBanner(
                                category = activeCategory,
                                onDismiss = { dismissedBannerCat = dismissedBannerCat + activeCategory },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }

                // 3. Clean Priority Summary Strip
                if (priorityItems.isNotEmpty()) {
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

                // 4. Edge-to-Edge Apple Mail Conversation Rows
                if (displayed.isEmpty()) {
                    item(key = "empty_inbox") {
                        GlasmioContentUnavailableView(
                            GlasmioContentUnavailableConfiguration.empty(
                                text = "No Mail",
                                secondaryText = if (filterConfig.isActive) "No messages match your active filters." else "This mailbox is empty.",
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
                                // Leading: Unread (Blue) + Remind Me (Purple `4321.jpg`!)
                                leadingSwipeActions = GlasmioSwipeActionsConfiguration(
                                    actions = listOf(
                                        GlasmioContextualAction(
                                            title = if (msg.isUnread) "Read" else "Unread",
                                            systemName = if (msg.isUnread) "envelope.open" else "envelope.badge",
                                            backgroundColor = colors.accent
                                        ) { onToggleRead(msg.id) },
                                        GlasmioContextualAction(
                                            title = "Remind",
                                            systemName = "clock.fill",
                                            backgroundColor = Color(0xFF5856D6)
                                        ) {
                                            rowBounds?.let { remindMenuTarget = msg to it }
                                                ?: onOpenCustomRemind(msg)
                                        }
                                    ),
                                    performsFirstActionWithFullSwipe = true
                                ),
                                // Trailing: Trash (Red) + Archive (Purple) + Flag (Orange) (`4332.jpg`!)
                                trailingSwipeActions = GlasmioSwipeActionsConfiguration(
                                    actions = listOf(
                                        GlasmioContextualAction(
                                            title = "Trash",
                                            style = GlasmioContextualActionStyle.Destructive,
                                            systemName = "trash.fill",
                                            backgroundColor = colors.destructive
                                        ) { onTrash(msg.id) },
                                        GlasmioContextualAction(
                                            title = "Archive",
                                            systemName = "archivebox.fill",
                                            backgroundColor = Color(0xFF5856D6)
                                        ) { onArchive(msg.id) },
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
                                    showContactPhoto = showContactPhotos,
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
                                    },
                                    onPinOtpClick = if (!msg.otpCode.isNullOrBlank()) {
                                        { onPinOtpLiveUpdate(msg) }
                                    } else null
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Remind Me Quick Floating Liquid Glass Menu (`4321.jpg`!)
    remindMenuTarget?.let { (msg, bounds) ->
        GlasmioCascadingMenu(
            anchorBounds = bounds,
            title = "Remind Me",
            expandedDescription = "Reminder options",
            collapsedDescription = "Close",
            onDismiss = { remindMenuTarget = null },
            items = listOf(
                GlasmioCascadingMenuItem("Remind Me in 1 Hour", systemName = "clock", onClick = { onQuickRemind(msg, "In 1 Hour") }),
                GlasmioCascadingMenuItem("Remind Me Tonight", systemName = "moon", onClick = { onQuickRemind(msg, "Tonight · 9:00 PM") }),
                GlasmioCascadingMenuItem("Remind Me Tomorrow", systemName = "sun.max", onClick = { onQuickRemind(msg, "Tomorrow · 8:00 AM") }),
                GlasmioCascadingMenuItem("Remind Me Later…", systemName = "calendar", separatorBefore = true, onClick = { onOpenCustomRemind(msg) })
            )
        )
    }

    // Long-Press Native C++ SDF Context Menu
    contextTarget?.let { (msg, bounds) ->
        GlasmioCascadingMenu(
            anchorBounds = bounds,
            title = msg.senderName,
            expandedDescription = "Message actions",
            collapsedDescription = "Close",
            onDismiss = { contextTarget = null },
            headerActions = listOf(
                GlasmioCascadingMenuItem("Reply", systemName = "arrowshape.turn.up.left", onClick = { onReplyMessage(msg) }),
                GlasmioCascadingMenuItem(if (msg.isFlagged) "Unflag" else "Flag", systemName = "flag.fill", onClick = { onToggleFlag(msg.id) }),
                GlasmioCascadingMenuItem("Trash", systemName = "trash.fill", destructive = true, onClick = { onTrash(msg.id) })
            ),
            items = buildList {
                if (!msg.otpCode.isNullOrBlank()) {
                    add(
                        GlasmioCascadingMenuItem(
                            title = "Pin OTP ${msg.otpCode} to Live Update",
                            systemName = "key.fill",
                            onClick = { onPinOtpLiveUpdate(msg) }
                        )
                    )
                }
                add(GlasmioCascadingMenuItem("Open Conversation", systemName = "envelope.open", onClick = { onOpenMessage(msg) }))
                add(GlasmioCascadingMenuItem(if (msg.isUnread) "Mark as Read" else "Mark as Unread", systemName = "envelope.badge", onClick = { onToggleRead(msg.id) }))
                add(GlasmioCascadingMenuItem("Remind Me…", systemName = "clock", onClick = { onOpenCustomRemind(msg) }))
                add(GlasmioCascadingMenuItem("Categorize Sender", systemName = "tray.full", onClick = { onOpenCategorizeSender(msg) }))
                add(GlasmioCascadingMenuItem("Archive", systemName = "archivebox", separatorBefore = true, onClick = { onArchive(msg.id) }))
                add(GlasmioCascadingMenuItem("Move to Trash", systemName = "trash", destructive = true, onClick = { onTrash(msg.id) }))
            }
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
                    } else cat.accentColor
                } else colors.systemGray5,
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
                SfIcon(cat.sfSymbol, cat.label, size = 15.dp, tint = fgColor)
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
private fun CategoryInfoBanner(
    category: MailCategory,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GlasmioTheme.colors
    val shape = ContinuousRoundedRectangle(16.dp)
    val tintBg = category.accentColor.copy(alpha = if (colors.isDark) 0.18f else 0.12f)
    val titleColor = if (colors.isDark) Color.White else category.accentColor

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tintBg)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = category.bannerTitle,
                style = IosTypography.subheadline,
                fontWeight = FontWeight.SemiBold,
                color = titleColor
            )
            Text(
                text = category.bannerBody,
                style = IosTypography.footnote,
                color = colors.secondaryContent
            )
        }
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            SfIcon("xmark", "Dismiss", size = 12.dp, tint = colors.secondaryContent)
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
    val cardShape = ContinuousRoundedRectangle(18.dp)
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
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                SfIcon("sparkles", null, size = 14.dp, tint = Color(0xFFBF5AF2))
                Text(
                    text = "PRIORITY · ${items.size}",
                    style = IosTypography.caption1,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                    color = colors.secondaryContent
                )
            }
            SfIcon(if (expanded) "chevron.up" else "chevron.down", null, size = 12.dp, tint = colors.secondaryContent)
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEachIndexed { idx, pm ->
                    if (idx > 0) {
                        HorizontalDivider(Modifier.padding(start = 56.dp, end = 14.dp), thickness = 0.5.dp, color = colors.separator)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpen(pm) }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(32.dp).clip(CircleShape).background(pm.avatarColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(pm.initials, style = IosTypography.caption1, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(pm.senderName, style = IosTypography.subheadline, fontWeight = FontWeight.SemiBold, color = colors.content, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(pm.prioritySummary ?: pm.snippet, style = IosTypography.footnote, color = colors.secondaryContent, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
    showContactPhoto: Boolean,
    selectMode: Boolean,
    selected: Boolean,
    showTopSeparator: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onPinOtpClick: (() -> Unit)? = null
) {
    val colors = GlasmioTheme.colors
    val rowBg = if (colors.isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val sepInset = if (showContactPhoto || selectMode) 66.dp else 20.dp

    Column(modifier = Modifier.fillMaxWidth().background(rowBg)) {
        if (showTopSeparator) {
            HorizontalDivider(Modifier.padding(start = sepInset), thickness = 0.5.dp, color = colors.separator)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(start = 6.dp, end = 16.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Unread blue dot gutter
            Box(modifier = Modifier.width(14.dp).padding(top = 6.dp), contentAlignment = Alignment.Center) {
                if (!selectMode && item.isUnread) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(colors.accent))
                }
            }

            if (selectMode) {
                Box(modifier = Modifier.padding(top = 1.dp, end = 11.dp).size(38.dp), contentAlignment = Alignment.Center) {
                    SfIcon(
                        systemName = if (selected) "checkmark.circle.fill" else "circle",
                        contentDescription = null,
                        size = 24.dp,
                        tint = if (selected) colors.accent else colors.secondaryContent
                    )
                }
            } else if (showContactPhoto) {
                Box(
                    modifier = Modifier
                        .padding(top = 1.dp, end = 11.dp)
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(item.avatarColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(item.initials, style = IosTypography.footnote, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (item.isVip) {
                            SfIcon("star.fill", null, size = 12.dp, tint = Color(0xFFFF9500))
                        }
                        Text(
                            text = item.senderName,
                            style = IosTypography.headline,
                            fontWeight = if (item.isUnread) FontWeight.Bold else FontWeight.SemiBold,
                            color = colors.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (!item.reminderLabel.isNullOrBlank()) {
                            SfIcon("clock.fill", null, size = 12.dp, tint = Color(0xFF5856D6))
                        }
                        if (item.hasAttachments) {
                            SfIcon("paperclip", null, size = 12.dp, tint = colors.secondaryContent)
                        }
                        if (item.isFlagged) {
                            SfIcon("flag.fill", null, size = 12.dp, tint = Color(0xFFFF9500))
                        }
                        Text(item.timestampLabel, style = IosTypography.subheadline, color = colors.secondaryContent)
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

                // Quick OTP Live Update badge directly on OTP emails!
                if (!item.otpCode.isNullOrBlank() && onPinOtpClick != null) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.13f))
                            .clickable(onClick = onPinOtpClick)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        SfIcon("key.fill", null, size = 11.dp, tint = colors.accent)
                        Text(
                            text = "OTP ${item.otpCode} · Pin Live Update",
                            style = IosTypography.caption1,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent
                        )
                    }
                }
            }
        }
    }
}
