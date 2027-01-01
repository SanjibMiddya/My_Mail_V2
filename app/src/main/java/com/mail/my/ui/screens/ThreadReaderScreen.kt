package com.mail.my.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.mail.my.data.model.MailItem
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.systemGray5
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioPageBody
import io.github.neoruaa.glasmio.scaffold.GlasmioTitleMode
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioTitleTransitionState
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioPopover

@Composable
fun ThreadReaderScreen(
    message: MailItem,
    stepDirection: Int,
    headerPadding: PaddingValues,
    bottomPadding: Dp,
    onBindPageScroll: (ScrollableState?) -> Unit,
    onCollapseChanged: (Float) -> Unit,
    onUnsubscribe: () -> Unit,
    onCopyOtp: (String) -> Unit,
    onPinOtpLiveUpdate: (String) -> Unit,
    onPreviewAttachment: (name: String, sizeLabel: String) -> Unit,
    onToggleVipSender: () -> Unit,
    onCategorizeSender: () -> Unit,
    onBlockSender: () -> Unit
) {
    // True vertical Up/Down slide animation matching the `^` / `v` header arrows (Flaw #5)!
    AnimatedContent(
        targetState = message,
        contentKey = { it.id },
        transitionSpec = {
            val dir = if (stepDirection >= 0) 1 else -1
            val enter = slideInVertically(
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f),
                initialOffsetY = { fullH -> (fullH * 0.24f * dir).toInt() }
            ) + fadeIn()
            val exit = slideOutVertically(
                animationSpec = spring(dampingRatio = 0.90f, stiffness = 420f),
                targetOffsetY = { fullH -> (-fullH * 0.18f * dir).toInt() }
            ) + fadeOut()
            enter togetherWith exit
        },
        label = "reader_vertical_step"
    ) { activeMessage ->
        ThreadReaderBody(
            message = activeMessage,
            headerPadding = headerPadding,
            bottomPadding = bottomPadding,
            onBindPageScroll = onBindPageScroll,
            onCollapseChanged = onCollapseChanged,
            onUnsubscribe = onUnsubscribe,
            onCopyOtp = onCopyOtp,
            onPinOtpLiveUpdate = onPinOtpLiveUpdate,
            onPreviewAttachment = onPreviewAttachment,
            onToggleVipSender = onToggleVipSender,
            onCategorizeSender = onCategorizeSender,
            onBlockSender = onBlockSender
        )
    }
}

@Composable
private fun ThreadReaderBody(
    message: MailItem,
    headerPadding: PaddingValues,
    bottomPadding: Dp,
    onBindPageScroll: (ScrollableState?) -> Unit,
    onCollapseChanged: (Float) -> Unit,
    onUnsubscribe: () -> Unit,
    onCopyOtp: (String) -> Unit,
    onPinOtpLiveUpdate: (String) -> Unit,
    onPreviewAttachment: (name: String, sizeLabel: String) -> Unit,
    onToggleVipSender: () -> Unit,
    onCategorizeSender: () -> Unit,
    onBlockSender: () -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()
    val titleMotion = rememberGlasmioTitleTransitionState(listState, mode = GlasmioTitleMode.Fixed)

    DisposableEffect(listState) {
        onBindPageScroll(listState)
        onDispose { onBindPageScroll(null) }
    }
    SideEffect { onCollapseChanged(1f) }

    var showSenderPopover by remember { mutableStateOf(false) }
    var mailingBannerDismissed by remember { mutableStateOf(false) }

    val canvasBg = if (colors.isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val bodyPadding = PaddingValues(
        top = headerPadding.calculateTopPadding() + 8.dp,
        bottom = bottomPadding + 32.dp
    )

    GlasmioPageBody(
        contentPadding = bodyPadding,
        scrollBarState = listState,
        topBarBlurProgress = titleMotion,
        backgroundColor = canvasBg
    ) { padding ->
        LazyColumn(
            state = listState,
            flingBehavior = rememberGlasmioFlingBehavior(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding
        ) {
            // 1. Blocked Sender / Mailing List Banners (`4325.jpg`, `4329.jpg`!)
            if (message.isBlocked) {
                item(key = "blocked_banner") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(ContinuousRoundedRectangle(14.dp))
                            .background(colors.destructive.copy(alpha = 0.14f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SfIcon("nosign", null, size = 16.dp, tint = colors.destructive)
                        Text(
                            text = "This message is from a Blocked Sender.",
                            style = IosTypography.footnote,
                            color = colors.content,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Unblock",
                            style = IosTypography.footnote,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent,
                            modifier = Modifier.clickable(onClick = onBlockSender)
                        )
                    }
                }
            }

            if (message.isMailingList && !mailingBannerDismissed) {
                item(key = "mailing_list_banner") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(ContinuousRoundedRectangle(14.dp))
                            .background(colors.systemGray5)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SfIcon("envelope.badge", null, size = 16.dp, tint = colors.secondaryContent)
                        Text(
                            text = "This message is from a mailing list.",
                            style = IosTypography.footnote,
                            color = colors.secondaryContent,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.accent.copy(alpha = 0.14f))
                                .clickable {
                                    onUnsubscribe()
                                    mailingBannerDismissed = true
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Unsubscribe", style = IosTypography.caption1, fontWeight = FontWeight.SemiBold, color = colors.accent)
                        }
                    }
                }
            }

            // 2. iOS 27 OTP / Contextual Suggestion Card!
            if (!message.otpCode.isNullOrBlank()) {
                item(key = "otp_live_card") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .clip(ContinuousRoundedRectangle(18.dp))
                            .background(colors.accent.copy(alpha = if (colors.isDark) 0.18f else 0.10f))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SfIcon("key.fill", null, size = 20.dp, tint = colors.accent)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Verification Code · ${message.otpCode}",
                                    style = IosTypography.headline,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.content
                                )
                                Text(
                                    text = "Copy immediately or pin to Android 16 Live Updates",
                                    style = IosTypography.caption1,
                                    color = colors.secondaryContent
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(colors.accent)
                                    .clickable { onCopyOtp(message.otpCode) }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SfIcon("doc.on.doc", null, size = 14.dp, tint = Color.White)
                                    Text("Copy ${message.otpCode}", style = IosTypography.footnote, fontWeight = FontWeight.SemiBold, color = Color.White)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(colors.elevatedBackground)
                                    .clickable { onPinOtpLiveUpdate(message.otpCode) }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SfIcon("bell.fill", null, size = 13.dp, tint = colors.accent)
                                    Text("Live Update", style = IosTypography.footnote, fontWeight = FontWeight.SemiBold, color = colors.accent)
                                }
                            }
                        }
                    }
                }
            } else if (!message.contextualActionTitle.isNullOrBlank()) {
                item(key = "context_banner") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(ContinuousRoundedRectangle(16.dp))
                            .background(colors.systemGray5)
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SfIcon("sparkles", null, size = 18.dp, tint = colors.accent)
                        Column(Modifier.weight(1f)) {
                            Text(message.contextualActionTitle, style = IosTypography.subheadline, fontWeight = FontWeight.SemiBold, color = colors.content)
                            if (!message.contextualActionSubtitle.isNullOrBlank()) {
                                Text(message.contextualActionSubtitle, style = IosTypography.caption1, color = colors.secondaryContent)
                            }
                        }
                    }
                }
            }

            // 3. Sender Header with Native GlasmioPopover Contact Card + Subject
            item(key = "reader_subject") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    GlasmioPopover(
                        visible = showSenderPopover,
                        onDismissRequest = { showSenderPopover = false },
                        adaptToSheet = false,
                        title = message.senderName,
                        anchor = {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showSenderPopover = true },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(40.dp).clip(CircleShape).background(message.avatarColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(message.initials, style = IosTypography.subheadline, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(message.senderName, style = IosTypography.headline, fontWeight = FontWeight.SemiBold, color = colors.content)
                                        Text(message.timestampLabel, style = IosTypography.footnote, color = colors.secondaryContent)
                                    }
                                    Text("Reply To: ${message.senderEmail} ›", style = IosTypography.footnote, color = colors.secondaryContent)
                                }
                            }
                        }
                    ) {
                        Text(
                            text = message.senderEmail,
                            style = IosTypography.footnote,
                            color = colors.secondaryContent,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                        GlasmioListRow(
                            title = if (message.isVip) "Remove from VIP" else "Add to VIP",
                            systemName = "star.fill",
                            showTopSeparator = false,
                            onClick = { showSenderPopover = false; onToggleVipSender() }
                        )
                        GlasmioListRow(
                            title = "Categorize Sender",
                            systemName = "tray.full",
                            onClick = { showSenderPopover = false; onCategorizeSender() }
                        )
                        GlasmioListRow(
                            title = if (message.isBlocked) "Unblock Contact" else "Block Contact",
                            systemName = "nosign",
                            titleColor = colors.destructive,
                            onClick = { showSenderPopover = false; onBlockSender() }
                        )
                    }

                    Text(
                        text = message.subject,
                        style = IosTypography.title2,
                        fontWeight = FontWeight.Bold,
                        color = colors.content
                    )
                }
                HorizontalDivider(Modifier.padding(horizontal = 18.dp), thickness = 0.5.dp, color = colors.separator)
            }

            // 4. Attachment Card -> Triggers Live Android 16 Download Update!
            if (message.hasAttachments && !message.attachmentName.isNullOrBlank()) {
                item(key = "reader_attachment") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                            .clip(ContinuousRoundedRectangle(16.dp))
                            .background(colors.systemGray5)
                            .clickable { onPreviewAttachment(message.attachmentName, message.attachmentSizeLabel ?: "PDF Document") }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SfIcon("doc.text", null, size = 22.dp, tint = colors.accent)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(message.attachmentName, style = IosTypography.subheadline, fontWeight = FontWeight.SemiBold, color = colors.content)
                            Text(
                                text = "${message.attachmentSizeLabel ?: "PDF Document"} · Tap to Quick Look",
                                style = IosTypography.caption1,
                                color = colors.secondaryContent
                            )
                        }
                        SfIcon("chevron.right", null, size = 13.dp, tint = colors.tertiaryContent)
                    }
                }
            }

            // 5. Selectable Body (GlasmioTextSelectionHost iOS 27 Magnifier Loupe!)
            item(key = "reader_body") {
                SelectionContainer {
                    Text(
                        text = message.body,
                        style = IosTypography.body,
                        color = colors.content,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
