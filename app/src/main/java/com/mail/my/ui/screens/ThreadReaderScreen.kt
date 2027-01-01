package com.mail.my.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mail.my.data.model.MailItem
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioPinnedListPage
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioBottomToolbar
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow

@Composable
fun ThreadReaderScreen(
    message: MailItem,
    onBack: () -> Unit,
    onReply: () -> Unit,
    onToggleFlag: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()
    var confirmTrash by remember { mutableStateOf(false) }

    GlasmioBackdropHost(
        modifier = Modifier.fillMaxSize(),
        sampledContent = {
            GlasmioPinnedListPage(
                title = message.senderName,
                subtitle = message.timestampLabel,
                showsLargeTitle = false,
                listState = listState,
                bottomPadding = 96.dp,
                onNavigateBack = onBack,
                navigateBackContentDescription = "Inbox",
                actions = {
                    GlasmioIconButton(onClick = onToggleFlag) {
                        SfIcon(
                            systemName = if (message.isFlagged) "flag.fill" else "flag",
                            contentDescription = "Flag",
                            tint = if (message.isFlagged) Color(0xFFFF9500) else colors.content
                        )
                    }
                }
            ) {
                item(key = "reader_subject_header") {
                    GlasmioGroupedList {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = message.subject,
                                style = IosTypography.title2,
                                fontWeight = FontWeight.Bold,
                                color = colors.content
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(message.avatarColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = message.initials,
                                        style = IosTypography.subheadline,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = message.senderName,
                                        style = IosTypography.headline,
                                        color = colors.content
                                    )
                                    Text(
                                        text = "${message.senderEmail}  →  ${message.toEmails}",
                                        style = IosTypography.footnote,
                                        color = colors.secondaryContent
                                    )
                                }
                            }
                        }
                    }
                }

                if (message.hasAttachments && !message.attachmentName.isNullOrBlank()) {
                    item(key = "reader_attachment") {
                        GlasmioGroupedList {
                            GlasmioListRow(
                                title = message.attachmentName,
                                subtitle = "PDF Document · Tap to preview",
                                systemName = "doc.text",
                                showTopSeparator = false,
                                onClick = {}
                            )
                        }
                    }
                }

                item(key = "reader_body") {
                    GlasmioGroupedList {
                        Text(
                            text = message.body,
                            style = IosTypography.body,
                            color = colors.content,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        )
                    }
                }
            }
        },
        overlayContent = { hostBackdrop ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 14.dp)
            ) {
                GlasmioBottomToolbar(backdrop = hostBackdrop) {
                    GlasmioIconButton(
                        onClick = { confirmTrash = true },
                        backdrop = hostBackdrop,
                        sampleBackdrop = false
                    ) {
                        SfIcon("trash", "Trash", tint = colors.destructive)
                    }
                    Spacer(Modifier.weight(1f))
                    GlasmioIconButton(
                        onClick = onToggleFlag,
                        backdrop = hostBackdrop,
                        sampleBackdrop = false
                    ) {
                        SfIcon(
                            systemName = if (message.isFlagged) "flag.fill" else "flag",
                            contentDescription = "Flag",
                            tint = if (message.isFlagged) Color(0xFFFF9500) else colors.content
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    GlasmioIconButton(
                        onClick = onReply,
                        backdrop = hostBackdrop,
                        sampleBackdrop = false
                    ) {
                        SfIcon("arrowshape.turn.up.left", "Reply", tint = colors.accent)
                    }
                }
            }

            GlasmioAlertDialog(
                visible = confirmTrash,
                onDismissRequest = { confirmTrash = false },
                title = "Move to Trash?",
                message = "This conversation will be moved out of your inbox.",
                backdrop = hostBackdrop,
                buttons = listOf(
                    GlasmioAlertButtonSpec("Cancel", { confirmTrash = false }, GlasmioAlertButtonRole.Cancel),
                    GlasmioAlertButtonSpec(
                        label = "Trash",
                        onClick = {
                            confirmTrash = false
                            onDelete()
                        },
                        role = GlasmioAlertButtonRole.Destructive
                    )
                )
            )
        }
    )
}
