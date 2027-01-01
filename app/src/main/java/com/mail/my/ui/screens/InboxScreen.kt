package com.mail.my.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mail.my.data.model.MailCategory
import com.mail.my.data.model.MailItem
import com.mail.my.data.model.SearchScope
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView
import io.github.neoruaa.glasmio.scaffold.GlasmioFloatingSearch
import io.github.neoruaa.glasmio.scaffold.GlasmioPinnedPage
import io.github.neoruaa.glasmio.scaffold.GlasmioPullToRefreshBox
import io.github.neoruaa.glasmio.scaffold.GlasmioTitleMode
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioTitleTransitionState
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioContextualAction
import io.github.neoruaa.glasmio.ui.GlasmioContextualActionStyle
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioListSwipeActions
import io.github.neoruaa.glasmio.ui.GlasmioMenu
import io.github.neoruaa.glasmio.ui.GlasmioMenuItem
import io.github.neoruaa.glasmio.ui.GlasmioMenuSeparator
import io.github.neoruaa.glasmio.ui.GlasmioMenuSwitchItem
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSwipeActionsConfiguration
import io.github.neoruaa.glasmio.ui.rememberGlasmioSwipeActionsState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun InboxScreen(
    title: String,
    messages: List<MailItem>,
    isDark: Boolean,
    onBackToMailboxes: () -> Unit,
    onOpenMessage: (MailItem) -> Unit,
    onToggleRead: (String) -> Unit,
    onToggleFlag: (String) -> Unit,
    onTrash: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onCompose: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val colors = GlasmioTheme.colors
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val swipeState = rememberGlasmioSwipeActionsState()

    var activeCategory by remember { mutableStateOf(MailCategory.ALL) }
    var unreadFilterOn by remember { mutableStateOf(false) }
    var priorityExpanded by remember { mutableStateOf(true) }
    var selectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var menuOpen by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }

    // Native Glasmio Floating Search state
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf(TextFieldValue("")) }
    var searchScope by remember { mutableStateOf(SearchScope.ALL) }
    var searchBtnBounds by remember { mutableStateOf<Rect?>(null) }

    val displayed = remember(messages, activeCategory, unreadFilterOn) {
        messages.filter { m ->
            val catOk = activeCategory == MailCategory.ALL || m.category == activeCategory
            val unreadOk = !unreadFilterOn || m.isUnread
            catOk && unreadOk
        }
    }

    val searchMatches = remember(messages, searchQuery.text, searchScope) {
        val q = searchQuery.text.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else messages.filter { m ->
            when (searchScope) {
                SearchScope.FROM -> m.senderName.lowercase().contains(q) || m.senderEmail.lowercase().contains(q)
                SearchScope.SUBJECT -> m.subject.lowercase().contains(q)
                SearchScope.BODY -> m.body.lowercase().contains(q) || m.snippet.lowercase().contains(q)
                SearchScope.ALL -> m.senderName.lowercase().contains(q) ||
                    m.senderEmail.lowercase().contains(q) ||
                    m.subject.lowercase().contains(q) ||
                    m.body.lowercase().contains(q)
            }
        }
    }

    val priorityItems = remember(messages) {
        messages.filter { it.isPriority && !it.prioritySummary.isNullOrBlank() }
    }

    val headerSubtitle = when {
        selectMode && selectedIds.isNotEmpty() -> "${selectedIds.size} Selected"
        isRefreshing -> "Updating…"
        unreadFilterOn -> "Filtered by Unread"
        else -> "Updated Just Now"
    }

    val titleMotion = rememberGlasmioTitleTransitionState(listState, mode = GlasmioTitleMode.Large)

    GlasmioBackdropHost(
        modifier = Modifier.fillMaxSize(),
        sampledContent = { hostBackdrop ->
            GlasmioFloatingSearch(
                active = searchOpen,
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onSearch = {},
                onDismiss = {
                    searchOpen = false
                    searchQuery = TextFieldValue("")
                },
                placeholder = "Search Mail",
                cancelLabel = "Cancel",
                backdrop = hostBackdrop,
                handleBack = true,
                sourceBoundsInWindow = searchBtnBounds,
                glassFusion = true,
                results = { resPadding ->
                    LazyColumn(
                        flingBehavior = rememberGlasmioFlingBehavior(),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = resPadding.calculateTopPadding() + 12.dp,
                            bottom = resPadding.calculateBottomPadding() + 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "search_scopes") {
                            GlasmioSegmentedControl(
                                items = SearchScope.entries.map { it to it.label },
                                selected = searchScope,
                                onSelected = { searchScope = it },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (searchMatches.isEmpty()) {
                            item(key = "search_empty") {
                                GlasmioContentUnavailableView(
                                    GlasmioContentUnavailableConfiguration.search(
                                        text = "No Results",
                                        secondaryText = "Try searching by sender, subject, or keyword."
                                    )
                                )
                            }
                        } else {
                            item(key = "search_results_group") {
                                GlasmioGroupedList {
                                    searchMatches.forEachIndexed { idx, msg ->
                                        MailRowContent(
                                            item = msg,
                                            selectMode = false,
                                            selected = false,
                                            showTopSeparator = idx > 0,
                                            onClick = {
                                                searchOpen = false
                                                searchQuery = TextFieldValue("")
                                                onOpenMessage(msg)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            ) {
                GlasmioPinnedPage(
                    title = title,
                    subtitle = headerSubtitle,
                    scrollBarState = listState,
                    bottomPadding = 92.dp,
                    onNavigateBack = onBackToMailboxes,
                    navigateBackContentDescription = "Mailboxes",
                    collapseProgressProvider = { titleMotion.title.value },
                    topBarBlurProgressProvider = titleMotion,
                    actions = {
                        GlasmioButton(
                            onClick = {
                                selectMode = !selectMode
                                selectedIds = emptySet()
                            },
                            size = GlasmioButtonSize.Medium
                        ) {
                            Text(
                                text = if (selectMode) "Done" else "Select",
                                style = IosTypography.subheadline,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        GlasmioMenu(
                            expanded = menuOpen,
                            onExpandedChange = { menuOpen = it },
                            itemCount = 5,
                            separatorCount = 2,
                            anchor = { open ->
                                GlasmioIconButton(onClick = open) {
                                    SfIcon("ellipsis", "More options")
                                }
                            }
                        ) { backdrop, close ->
                            GlasmioMenuItem(
                                title = "Sync Mail Now",
                                systemName = "arrow.clockwise",
                                backdrop = backdrop,
                                onClick = {
                                    close()
                                    scope.launch {
                                        isRefreshing = true
                                        delay(800)
                                        isRefreshing = false
                                    }
                                }
                            )
                            GlasmioMenuItem(
                                title = "Mark All as Read",
                                systemName = "envelope.open",
                                backdrop = backdrop,
                                onClick = { close(); onMarkAllRead() }
                            )
                            GlasmioMenuSeparator()
                            GlasmioMenuSwitchItem(
                                title = "Unread Only",
                                checked = unreadFilterOn,
                                onCheckedChange = { unreadFilterOn = it }
                            )
                            GlasmioMenuSwitchItem(
                                title = "Dark Mode",
                                checked = isDark,
                                onCheckedChange = { onToggleTheme() }
                            )
                            GlasmioMenuSeparator()
                            GlasmioMenuItem(
                                title = "Settings",
                                systemName = "gearshape",
                                backdrop = backdrop,
                                onClick = { close(); onOpenSettings() }
                            )
                        }
                    }
                ) { contentPadding ->
                    GlasmioPullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = {
                            scope.launch {
                                isRefreshing = true
                                delay(850)
                                isRefreshing = false
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        indicatorPadding = PaddingValues(top = contentPadding.calculateTopPadding())
                    ) {
                        LazyColumn(
                            state = listState,
                            flingBehavior = rememberGlasmioFlingBehavior(),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = contentPadding,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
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
                                        color = colors.content
                                    )
                                    Text(
                                        text = headerSubtitle,
                                        style = IosTypography.footnote,
                                        color = colors.secondaryContent
                                    )
                                }
                            }

                            item(key = "category_segments") {
                                GlasmioSegmentedControl(
                                    items = MailCategory.entries.map { it to it.label },
                                    selected = activeCategory,
                                    onSelected = { activeCategory = it },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (priorityItems.isNotEmpty() && !unreadFilterOn && (activeCategory == MailCategory.ALL || activeCategory == MailCategory.PRIMARY)) {
                                item(key = "priority_summary") {
                                    CleanPriorityCard(
                                        items = priorityItems,
                                        expanded = priorityExpanded,
                                        onToggleExpand = { priorityExpanded = !priorityExpanded },
                                        onOpen = onOpenMessage
                                    )
                                }
                            }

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
                                item(key = "messages_card") {
                                    GlasmioGroupedList {
                                        displayed.forEachIndexed { idx, msg ->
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
                                                MailRowContent(
                                                    item = msg,
                                                    selectMode = selectMode,
                                                    selected = msg.id in selectedIds,
                                                    showTopSeparator = idx > 0,
                                                    onClick = {
                                                        if (selectMode) {
                                                            selectedIds = if (msg.id in selectedIds) selectedIds - msg.id else selectedIds + msg.id
                                                        } else {
                                                            onOpenMessage(msg)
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
        },
        overlayContent = { hostBackdrop ->
            if (!searchOpen) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    if (selectMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlasmioButton(
                                onClick = {
                                    selectedIds.forEach { onToggleRead(it) }
                                    selectMode = false
                                    selectedIds = emptySet()
                                },
                                modifier = Modifier.weight(1f),
                                backdrop = hostBackdrop,
                                enabled = selectedIds.isNotEmpty()
                            ) { Text("Mark Read") }

                            GlasmioButton(
                                onClick = {
                                    selectedIds.forEach { onToggleFlag(it) }
                                    selectMode = false
                                    selectedIds = emptySet()
                                },
                                modifier = Modifier.weight(1f),
                                backdrop = hostBackdrop,
                                enabled = selectedIds.isNotEmpty()
                            ) { Text("Flag") }

                            GlasmioButton(
                                onClick = {
                                    selectedIds.forEach { onTrash(it) }
                                    selectMode = false
                                    selectedIds = emptySet()
                                },
                                modifier = Modifier.weight(1f),
                                backdrop = hostBackdrop,
                                destructive = true,
                                enabled = selectedIds.isNotEmpty()
                            ) { Text("Trash") }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlasmioIconButton(
                                onClick = { unreadFilterOn = !unreadFilterOn },
                                backdrop = hostBackdrop,
                                emphasis = if (unreadFilterOn) GlassEmphasis.Prominent else GlassEmphasis.Regular
                            ) {
                                SfIcon(
                                    systemName = "line.3.horizontal.decrease",
                                    contentDescription = "Filter unread",
                                    tint = if (unreadFilterOn) Color.White else colors.content
                                )
                            }

                            GlasmioButton(
                                onClick = { searchOpen = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .onGloballyPositioned { searchBtnBounds = it.boundsInWindow() },
                                backdrop = hostBackdrop
                            ) {
                                SfIcon(
                                    systemName = "magnifyingglass",
                                    contentDescription = null,
                                    size = 16.dp,
                                    tint = colors.secondaryContent
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Search",
                                    style = IosTypography.body,
                                    color = colors.secondaryContent
                                )
                            }

                            GlasmioIconButton(
                                onClick = onCompose,
                                backdrop = hostBackdrop
                            ) {
                                SfIcon("square.and.pencil", "Compose")
                            }
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun CleanPriorityCard(
    items: List<MailItem>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpen: (MailItem) -> Unit
) {
    val colors = GlasmioTheme.colors
    GlasmioGroupedList {
        GlasmioListRow(
            title = "Priority · ${items.size}",
            systemName = "sparkles",
            showTopSeparator = false,
            onClick = onToggleExpand,
            trailing = {
                SfIcon(
                    systemName = if (expanded) "chevron.left" else "chevron.right",
                    contentDescription = null,
                    size = 13.dp,
                    tint = colors.secondaryContent
                )
            }
        )
        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEach { pm ->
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
                        onClick = { onOpen(pm) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MailRowContent(
    item: MailItem,
    selectMode: Boolean,
    selected: Boolean,
    showTopSeparator: Boolean,
    onClick: () -> Unit
) {
    val colors = GlasmioTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        if (showTopSeparator) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 68.dp),
                thickness = 0.5.dp,
                color = colors.separator
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(40.dp),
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
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(item.avatarColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.initials,
                            style = IosTypography.subheadline,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                    if (item.isUnread) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                            SfIcon("paperclip", null, size = 13.dp, tint = colors.secondaryContent)
                        }
                        if (item.isFlagged) {
                            SfIcon("flag.fill", null, size = 13.dp, tint = Color(0xFFFF9500))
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
                    fontWeight = if (item.isUnread) FontWeight.SemiBold else FontWeight.Medium,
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
