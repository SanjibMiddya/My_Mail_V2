package com.mail.my.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mail.my.data.model.MailAccount
import com.mail.my.data.model.MailItem
import com.mail.my.data.model.SmartMailboxSpec
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosCardGroupSpacing
import io.github.neoruaa.glasmio.core.IosPageHorizontalPadding
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioPageBody
import io.github.neoruaa.glasmio.scaffold.GlasmioTitleMode
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioTitleTransitionState
import io.github.neoruaa.glasmio.ui.GlasmioCardTitle
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioGroupedTableFooter
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioReorderableGroup

@Composable
fun MailboxesScreen(
    smartMailboxes: List<SmartMailboxSpec>,
    onReorderSmartMailboxes: (List<SmartMailboxSpec>) -> Unit,
    onToggleSmartMailbox: (String) -> Unit,
    accounts: List<MailAccount>,
    messages: List<MailItem>,
    editMode: Boolean,
    headerPadding: PaddingValues,
    bottomPadding: Dp,
    onBindPageScroll: (ScrollableState?) -> Unit,
    onBindCollapseState: (State<Float>) -> Unit,
    onSelectMailbox: (title: String, filterKey: String) -> Unit,
    onOpenVipList: () -> Unit,
    onOpenAddAccount: () -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()
    val titleMotion = rememberGlasmioTitleTransitionState(listState, mode = GlasmioTitleMode.Large)
    val collapsedAccs = remember { mutableStateMapOf<String, Boolean>() }

    DisposableEffect(listState, titleMotion) {
        onBindPageScroll(listState)
        onBindCollapseState(titleMotion.title)
        onDispose { onBindPageScroll(null) }
    }

    fun smartCount(key: String): Int = when (key) {
        "all_inboxes" -> messages.count { it.folderName == "Inbox" && it.isUnread }
        "vip" -> messages.count { it.isVip }
        "flagged" -> messages.count { it.isFlagged }
        "unread" -> messages.count { it.isUnread }
        "remind_me" -> messages.count { !it.reminderLabel.isNullOrBlank() }
        "attachments" -> messages.count { it.hasAttachments }
        "today" -> messages.count { it.isToday }
        else -> 0
    }

    val resolvedTopPad = headerPadding.calculateTopPadding() + 8.dp
    LaunchedEffect(resolvedTopPad) {
        if (listState.firstVisibleItemIndex == 0) listState.scrollToItem(0, 0)
    }
    val bodyPadding = PaddingValues(
        start = IosPageHorizontalPadding,
        top = resolvedTopPad,
        end = IosPageHorizontalPadding,
        bottom = bottomPadding + 28.dp
    )

    GlasmioPageBody(
        contentPadding = bodyPadding,
        scrollBarState = listState,
        topBarBlurProgress = titleMotion,
        backgroundColor = colors.groupedBackground
    ) { padding ->
        LazyColumn(
            state = listState,
            flingBehavior = rememberGlasmioFlingBehavior(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(IosCardGroupSpacing)
        ) {
            // Item 0 MUST be ONLY the Large Title so Glasmio's headerReached() height matches 1:1 (Flaw #7!)
            item(key = "mailboxes_large_title") {
                Text(
                    text = "Mailboxes",
                    style = IosTypography.largeTitle,
                    fontWeight = FontWeight.Bold,
                    color = colors.content,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = (1f - titleMotion.title.value).coerceIn(0f, 1f) }
                        .padding(horizontal = 4.dp)
                )
            }
            item(key = "mailboxes_subtitle") {
                Text(
                    text = if (editMode) "Drag handles to reorder · Tap to show or hide" else "Updated Just Now",
                    style = IosTypography.footnote,
                    color = colors.secondaryContent,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            item(key = "smart_mailboxes_group") {
                if (editMode) {
                    // Authentic Apple Mail Edit Mode (`4332.jpg`): Leading checkmarks + native GlasmioReorderableGroup drag handles!
                    GlasmioReorderableGroup(
                        items = smartMailboxes,
                        onReorder = onReorderSmartMailboxes,
                        dragHandleContentDescription = "Reorder mailbox",
                        moveUpLabel = "Move up",
                        moveDownLabel = "Move down",
                        separatorStartInset = 48.dp
                    ) { spec ->
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onToggleSmartMailbox(spec.key) }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SfIcon(
                                systemName = if (spec.enabled) "checkmark.circle.fill" else "circle",
                                contentDescription = null,
                                size = 21.dp,
                                tint = if (spec.enabled) colors.accent else colors.tertiaryContent
                            )
                            SfIcon(
                                systemName = spec.sfSymbol,
                                contentDescription = null,
                                size = 19.dp,
                                tint = spec.tint
                            )
                            Text(
                                text = spec.title,
                                style = IosTypography.body,
                                color = colors.content
                            )
                        }
                    }
                } else {
                    val visibleSmarts = smartMailboxes.filter { it.enabled }
                    GlasmioGroupedList {
                        visibleSmarts.forEachIndexed { idx, spec ->
                            val cnt = smartCount(spec.key)
                            GlasmioListRow(
                                title = spec.title,
                                leading = {
                                    SfIcon(spec.sfSymbol, null, size = 19.dp, tint = spec.tint)
                                },
                                detail = if (spec.key == "vip") null else cnt.takeIf { it > 0 }?.toString(),
                                trailing = if (spec.key == "vip") {
                                    {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (cnt > 0) {
                                                Text(cnt.toString(), style = IosTypography.body, color = colors.secondaryContent)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .clickable(onClick = onOpenVipList),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                SfIcon("info.circle", "VIP List", size = 19.dp, tint = colors.accent)
                                            }
                                        }
                                    }
                                } else null,
                                showTopSeparator = idx > 0,
                                onClick = { onSelectMailbox(spec.title, spec.key) }
                            )
                        }
                    }
                }
            }

            if (editMode) {
                item(key = "add_account_row") {
                    GlasmioGroupedList {
                        GlasmioListRow(
                            title = "Add Account…",
                            titleColor = colors.accent,
                            systemName = "plus.circle.fill",
                            showTopSeparator = false,
                            onClick = onOpenAddAccount
                        )
                    }
                }
            }

            accounts.forEach { acc ->
                item(key = "acc_${acc.id}") {
                    val isCollapsed = collapsedAccs[acc.id] == true
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { collapsedAccs[acc.id] = !isCollapsed }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(acc.accent))
                                GlasmioCardTitle(acc.title)
                            }
                            SfIcon(
                                systemName = if (isCollapsed) "chevron.right" else "chevron.down",
                                contentDescription = null,
                                size = 12.dp,
                                tint = colors.secondaryContent
                            )
                        }

                        AnimatedVisibility(visible = !isCollapsed) {
                            GlasmioGroupedList {
                                acc.folders.forEachIndexed { idx, folder ->
                                    val count = messages.count {
                                        it.accountId == acc.id &&
                                            it.folderName.equals(folder, ignoreCase = true) &&
                                            (it.isUnread || folder.equals("Drafts", ignoreCase = true))
                                    }
                                    GlasmioListRow(
                                        title = folder,
                                        systemName = folderSfSymbol(folder),
                                        detail = count.takeIf { it > 0 }?.toString(),
                                        showTopSeparator = idx > 0,
                                        onClick = { onSelectMailbox(folder, "folder:${acc.id}:$folder") }
                                    )
                                }
                            }
                        }
                        GlasmioGroupedTableFooter("${acc.provider} · ${acc.email}")
                    }
                }
            }
        }
    }
}

private fun folderSfSymbol(folder: String): String = when (folder.lowercase()) {
    "inbox" -> "tray"
    "sent" -> "paperplane"
    "drafts" -> "doc.text"
    "junk" -> "xmark.circle.fill"
    "archive" -> "archivebox"
    "trash" -> "trash"
    else -> "folder"
}
