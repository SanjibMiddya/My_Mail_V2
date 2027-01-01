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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mail.my.data.model.MailAccount
import com.mail.my.data.model.MailItem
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

@Composable
fun MailboxesScreen(
    accounts: List<MailAccount>,
    messages: List<MailItem>,
    headerPadding: PaddingValues,
    bottomPadding: Dp,
    onBindPageScroll: (ScrollableState?) -> Unit,
    onCollapseChanged: (Float) -> Unit,
    onSelectMailbox: (title: String, filterKey: String) -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()
    val titleMotion = rememberGlasmioTitleTransitionState(listState, mode = GlasmioTitleMode.Large)
    val collapsedAccs = remember { mutableStateMapOf<String, Boolean>() }

    DisposableEffect(listState) {
        onBindPageScroll(listState)
        onDispose { onBindPageScroll(null) }
    }
    SideEffect { onCollapseChanged(titleMotion.title.value) }

    val allUnread = remember(messages) { messages.count { it.folderName == "Inbox" && it.isUnread } }
    val totalUnread = remember(messages) { messages.count { it.isUnread } }
    val flaggedCount = remember(messages) { messages.count { it.isFlagged } }
    val attachCount = remember(messages) { messages.count { it.hasAttachments } }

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
        LazyColumn(
            state = listState,
            flingBehavior = rememberGlasmioFlingBehavior(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(IosCardGroupSpacing)
        ) {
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

            item(key = "smart_mailboxes") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GlasmioCardTitle("Smart Mailboxes")
                    GlasmioGroupedList {
                        GlasmioListRow(
                            title = "All Inboxes",
                            systemName = "tray.2",
                            detail = allUnread.takeIf { it > 0 }?.toString(),
                            showTopSeparator = false,
                            onClick = { onSelectMailbox("All Inboxes", "all_inboxes") }
                        )
                        GlasmioListRow(
                            title = "Unread",
                            systemName = "envelope.badge",
                            detail = totalUnread.takeIf { it > 0 }?.toString(),
                            onClick = { onSelectMailbox("Unread", "unread") }
                        )
                        GlasmioListRow(
                            title = "Flagged",
                            systemName = "flag.fill",
                            detail = flaggedCount.takeIf { it > 0 }?.toString(),
                            onClick = { onSelectMailbox("Flagged", "flagged") }
                        )
                        GlasmioListRow(
                            title = "Attachments",
                            systemName = "paperclip",
                            detail = attachCount.takeIf { it > 0 }?.toString(),
                            onClick = { onSelectMailbox("Attachments", "attachments") }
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
                                            it.isUnread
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
                        GlasmioGroupedTableFooter(acc.email)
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
    "archive" -> "archivebox"
    "trash" -> "trash"
    else -> "folder"
}
