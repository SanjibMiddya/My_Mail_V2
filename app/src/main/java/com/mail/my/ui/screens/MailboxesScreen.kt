package com.mail.my.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mail.my.data.model.MailAccount
import com.mail.my.data.model.MailItem
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioPinnedListPage
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioMenu
import io.github.neoruaa.glasmio.ui.GlasmioMenuItem
import io.github.neoruaa.glasmio.ui.GlasmioMenuSeparator
import io.github.neoruaa.glasmio.ui.GlasmioSectionTitle

@Composable
fun MailboxesScreen(
    accounts: List<MailAccount>,
    messages: List<MailItem>,
    onSelectMailbox: (title: String, filterKey: String) -> Unit,
    onCompose: () -> Unit,
    onOpenSettings: () -> Unit,
    onReplayWelcome: () -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()
    var editMode by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val collapsedAccs = remember { mutableStateMapOf<String, Boolean>() }

    val allUnread = remember(messages) { messages.count { it.folderName == "Inbox" && it.isUnread } }
    val totalUnread = remember(messages) { messages.count { it.isUnread } }
    val flaggedCount = remember(messages) { messages.count { it.isFlagged } }
    val attachCount = remember(messages) { messages.count { it.hasAttachments } }

    GlasmioBackdropHost(
        modifier = Modifier.fillMaxSize(),
        sampledContent = {
            GlasmioPinnedListPage(
                title = "Mailboxes",
                listState = listState,
                bottomPadding = 96.dp,
                actions = {
                    GlasmioButton(
                        onClick = { editMode = !editMode },
                        size = GlasmioButtonSize.Medium
                    ) {
                        Text(if (editMode) "Done" else "Edit", style = IosTypography.subheadline, fontWeight = FontWeight.SemiBold)
                    }
                    GlasmioMenu(
                        expanded = menuOpen,
                        onExpandedChange = { menuOpen = it },
                        itemCount = 2,
                        separatorCount = 1,
                        anchor = { open ->
                            GlasmioIconButton(onClick = open) {
                                SfIcon("ellipsis", "More options")
                            }
                        }
                    ) { backdrop, close ->
                        GlasmioMenuItem(
                            title = "Settings",
                            systemName = "gearshape",
                            backdrop = backdrop,
                            onClick = { close(); onOpenSettings() }
                        )
                        GlasmioMenuSeparator()
                        GlasmioMenuItem(
                            title = "Replay Welcome",
                            systemName = "sparkles",
                            backdrop = backdrop,
                            onClick = { close(); onReplayWelcome() }
                        )
                    }
                }
            ) {
                item(key = "smart_group") {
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

                accounts.forEach { acc ->
                    item(key = "acc_${acc.id}") {
                        val isCollapsed = collapsedAccs[acc.id] == true
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { collapsedAccs[acc.id] = !isCollapsed }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(acc.accent))
                                    GlasmioSectionTitle(acc.title)
                                }
                                SfIcon(
                                    systemName = if (isCollapsed) "chevron.right" else "chevron.left",
                                    contentDescription = null,
                                    size = 13.dp,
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
                        }
                    }
                }
            }
        },
        overlayContent = { hostBackdrop ->
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Updated Just Now",
                    style = IosTypography.footnote,
                    color = colors.secondaryContent
                )
                GlasmioIconButton(
                    onClick = onCompose,
                    backdrop = hostBackdrop
                ) {
                    SfIcon("square.and.pencil", "Compose")
                }
            }
        }
    )
}

private fun folderSfSymbol(folder: String): String = when (folder.lowercase()) {
    "inbox" -> "tray"
    "sent" -> "paperplane"
    "drafts" -> "doc.text"
    "archive" -> "archivebox"
    "trash" -> "trash"
    else -> "folder"
}
