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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import com.mail.my.ui.components.LiquidThrowMenuOverlay
import com.mail.my.ui.components.GlassCounter
import com.mail.my.data.model.MailAccount
import com.mail.my.data.model.MailItem
import com.mail.my.ui.components.IosLiquidGlassCircleButton
import com.mail.my.ui.components.IosLiquidGlassMorphMenu
import com.mail.my.ui.components.IosLiquidGlassPill
import com.mail.my.ui.components.LiquidMenuColumn
import com.mail.my.ui.components.LiquidMenuItemSpec
import com.mail.my.ui.components.IosProgressiveBottomBlur
import com.mail.my.ui.components.IosProgressiveStatusBarBlur
import com.mail.my.ui.components.MorphMenuAlignment
import com.mail.my.ui.components.morphMenuAnchor
import com.mail.my.ui.components.rememberIosMorphMenuAnchor
import com.mail.my.ui.theme.IosFontFamily
import com.mail.my.ui.theme.LocalAppColors
import com.mail.my.ui.theme.LocalLiquidGlassConfig
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun MailboxesScreen(
    accounts: List<MailAccount>,
    messages: List<MailItem>,
    onSelectMailbox: (title: String, filterKey: String) -> Unit,
    onCompose: () -> Unit,
    onOpenSettings: () -> Unit,
    onReplayWelcome: () -> Unit
) {
    val colors = LocalAppColors.current
    val glassConfig = LocalLiquidGlassConfig.current
    val listBackdrop = rememberLayerBackdrop()
    val screenHaze = rememberHazeState()
    val listState = rememberLazyListState()
    var editMode by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var menuOverlayActive by remember { mutableStateOf(false) }
    var menuAnchorRect by remember { mutableStateOf<Rect?>(null) }
    var screenRootOffset by remember { mutableStateOf(Offset.Zero) }
    val collapsedAccs = remember { mutableStateMapOf<String, Boolean>() }

    val showInlineTitle by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 70 }
    }

    val groupedBg = if (colors.isDark) Color(0xFF000000) else Color(0xFFF2F2F7)
    val cardBg = if (colors.isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)

    val allUnread = messages.count { it.isUnread && it.folderName == "Inbox" }
    val flaggedCount = messages.count { it.isFlagged }
    val attCount = messages.count { it.hasAttachments }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(groupedBg)
            .onGloballyPositioned { screenRootOffset = it.positionInWindow() }
    ) {
        // Sibling 1: Scrollable Mailboxes list captured for Backdrop & Haze
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .then(if (glassConfig.needsScreenHazeSource) Modifier.hazeSource(screenHaze) else Modifier)
                .then(if (glassConfig.needsButtonsLiveBackdrop) Modifier.layerBackdrop(listBackdrop) else Modifier)
                .background(groupedBg),
            contentPadding = PaddingValues(top = 104.dp, bottom = 112.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "title") {
                Text(
                    text = "Mailboxes",
                    fontFamily = IosFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 34.sp,
                    lineHeight = 41.sp,
                    letterSpacing = (-0.4).sp,
                    color = colors.label,
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                )
            }

            item(key = "smart_group") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(cardBg)
                ) {
                    MailboxRow(
                        icon = Icons.Rounded.Inbox,
                        iconTint = Color(0xFF0A84FF),
                        label = "All Inboxes",
                        count = allUnread,
                        showDivider = true,
                        onClick = { onSelectMailbox("All Inboxes", "all_inboxes") }
                    )
                    MailboxRow(
                        icon = Icons.Rounded.MarkEmailUnread,
                        iconTint = Color(0xFF0A84FF),
                        label = "Unread",
                        count = messages.count { it.isUnread },
                        showDivider = true,
                        onClick = { onSelectMailbox("Unread", "unread") }
                    )
                    MailboxRow(
                        icon = Icons.Rounded.Flag,
                        iconTint = Color(0xFFFF9F0A),
                        label = "Flagged",
                        count = flaggedCount,
                        showDivider = true,
                        onClick = { onSelectMailbox("Flagged", "flagged") }
                    )
                    MailboxRow(
                        icon = Icons.Rounded.AttachFile,
                        iconTint = Color(0xFF5E5CE6),
                        label = "Attachments",
                        count = attCount,
                        showDivider = false,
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
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(acc.accent))
                                Text(
                                    text = acc.title.uppercase(),
                                    fontFamily = IosFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    letterSpacing = 0.6.sp,
                                    color = colors.secondaryLabel
                                )
                            }
                            Icon(
                                imageVector = if (isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                contentDescription = null,
                                tint = colors.secondaryLabel,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        AnimatedVisibility(visible = !isCollapsed) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(cardBg)
                            ) {
                                acc.folders.forEachIndexed { idx, folder ->
                                    val count = messages.count {
                                        it.accountId == acc.id && it.folderName.equals(folder, ignoreCase = true) && it.isUnread
                                    }
                                    MailboxRow(
                                        icon = folderIcon(folder),
                                        iconTint = Color(0xFF0A84FF),
                                        label = folder,
                                        count = count,
                                        showDivider = idx < acc.folders.lastIndex,
                                        onClick = { onSelectMailbox(folder, "folder:${acc.id}:$folder") }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sibling 2: Progressive Blurs + Floating Liquid Glass Chrome (OUTSIDE layerBackdrop!)
        if (glassConfig.needsScreenHazeSource) {
            IosProgressiveStatusBarBlur(hazeState = screenHaze, modifier = Modifier.align(Alignment.TopCenter), canvasColor = groupedBg)
            IosProgressiveBottomBlur(hazeState = screenHaze, modifier = Modifier.align(Alignment.BottomCenter), canvasColor = groupedBg)
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IosLiquidGlassPill(
                backdrop = listBackdrop,
                hazeState = screenHaze,
                height = 40.dp,
                cornerRadius = 20.dp,
                onClick = { editMode = !editMode }
            ) {
                Text(
                    text = if (editMode) "Done" else "Edit",
                    fontFamily = IosFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = colors.label
                )
            }

            if (showInlineTitle) {
                Text(
                    text = "Mailboxes",
                    fontFamily = IosFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    letterSpacing = (-0.41).sp,
                    color = colors.label
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IosLiquidGlassCircleButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    onClick = onOpenSettings,
                    backdrop = listBackdrop,
                    hazeState = screenHaze,
                    size = 40.dp,
                    iconSize = 20.dp,
                    iconTint = colors.label
                )

                IosLiquidGlassCircleButton(
                    icon = Icons.Rounded.MoreHoriz,
                    contentDescription = "More",
                    onClick = { menuOpen = true },
                    modifier = Modifier
                        .onGloballyPositioned { menuAnchorRect = it.boundsInWindow() }
                        .graphicsLayer { alpha = if (menuOpen || menuOverlayActive) 0f else 1f },
                    backdrop = listBackdrop,
                    hazeState = screenHaze,
                    size = 40.dp,
                    iconSize = 21.dp,
                    iconTint = colors.label
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Updated Just Now",
                fontFamily = IosFontFamily,
                fontSize = 13.sp,
                color = colors.secondaryLabel
            )
            IosLiquidGlassCircleButton(
                icon = Icons.Rounded.Edit,
                contentDescription = "Compose",
                onClick = onCompose,
                backdrop = listBackdrop,
                hazeState = screenHaze,
                size = 46.dp,
                iconSize = 21.dp,
                iconTint = colors.label
            )
        }

        // True `8715.mp4` Two-Spring Liquid Throw Menu Overlay for Mailboxes •••
        LiquidThrowMenuOverlay(
            expanded = menuOpen,
            anchorRectInRoot = menuAnchorRect,
            rootOffsetInWindow = screenRootOffset,
            backdrop = listBackdrop,
            onDismiss = { menuOpen = false },
            onOverlayActiveChange = { menuOverlayActive = it },
            menuWidth = 214.dp
        ) {
            LiquidMenuColumn(
                width = 214.dp,
                items = listOf(
                    LiquidMenuItemSpec(Icons.Rounded.Settings, "Settings") {
                        menuOpen = false; onOpenSettings()
                    },
                    LiquidMenuItemSpec(Icons.Rounded.Star, "Replay Welcome") {
                        menuOpen = false; onReplayWelcome()
                    }
                )
            )
        }
    }
}

@Composable
private fun MailboxRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    count: Int,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalAppColors.current
    Column(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(14.dp))
            Text(
                text = label,
                fontFamily = IosFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 16.5.sp,
                color = colors.label,
                modifier = Modifier.weight(1f)
            )
            if (count > 0) {
                GlassCounter(
                    value = count,
                    fontSize = 15.sp,
                    color = colors.secondaryLabel
                )
                Spacer(Modifier.width(4.dp))
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.tertiaryLabel,
                modifier = Modifier.size(18.dp)
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 50.dp),
                thickness = 0.5.dp,
                color = colors.separator
            )
        }
    }
}

@Composable
fun MorphMenuActionRow(
    icon: ImageVector,
    label: String,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalAppColors.current
    val ink = if (destructive) colors.red else colors.label
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (destructive) colors.red else colors.secondaryLabel, modifier = Modifier.size(19.dp))
        Text(
            text = label,
            fontFamily = IosFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            color = ink
        )
    }
}

private fun folderIcon(name: String): ImageVector = when (name.lowercase()) {
    "inbox" -> Icons.Rounded.Inbox
    "sent" -> Icons.AutoMirrored.Rounded.Send
    "drafts" -> Icons.Rounded.Drafts
    "archive" -> Icons.Rounded.Archive
    "trash" -> Icons.Rounded.DeleteOutline
    else -> Icons.Rounded.Folder
}
