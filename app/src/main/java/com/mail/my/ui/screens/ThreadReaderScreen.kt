package com.mail.my.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.border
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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.mail.my.data.ai.SmartMailIntelligence
import com.mail.my.data.model.MailItem
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.systemGray5
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioPageBody
import io.github.neoruaa.glasmio.scaffold.GlasmioTitleMode
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioTitleTransitionState

@Composable
fun ThreadReaderScreen(
    message: MailItem,
    contactPhoto: ImageBitmap?,
    stepDirection: Int,
    headerPadding: PaddingValues,
    bottomPadding: Dp,
    onBindPageScroll: (ScrollableState?) -> Unit,
    onBindCollapseState: (State<Float>) -> Unit,
    onAvatarClick: (MailItem) -> Unit,
    onUnsubscribe: () -> Unit,
    onCopyOtp: (String) -> Unit,
    onPinLiveUpdate: (MailItem) -> Unit,
    onPreviewAttachment: (name: String, sizeLabel: String) -> Unit,
    onBlockSender: () -> Unit
) {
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
            contactPhoto = contactPhoto,
            headerPadding = headerPadding,
            bottomPadding = bottomPadding,
            onBindPageScroll = onBindPageScroll,
            onBindCollapseState = onBindCollapseState,
            onAvatarClick = onAvatarClick,
            onUnsubscribe = onUnsubscribe,
            onCopyOtp = onCopyOtp,
            onPinLiveUpdate = onPinLiveUpdate,
            onPreviewAttachment = onPreviewAttachment,
            onBlockSender = onBlockSender
        )
    }
}

@Composable
private fun ThreadReaderBody(
    message: MailItem,
    contactPhoto: ImageBitmap?,
    headerPadding: PaddingValues,
    bottomPadding: Dp,
    onBindPageScroll: (ScrollableState?) -> Unit,
    onBindCollapseState: (State<Float>) -> Unit,
    onAvatarClick: (MailItem) -> Unit,
    onUnsubscribe: () -> Unit,
    onCopyOtp: (String) -> Unit,
    onPinLiveUpdate: (MailItem) -> Unit,
    onPreviewAttachment: (name: String, sizeLabel: String) -> Unit,
    onBlockSender: () -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()
    val titleMotion = rememberGlasmioTitleTransitionState(listState, mode = GlasmioTitleMode.Fixed)
    val fixedCollapse = remember { mutableFloatStateOf(1f) }

    DisposableEffect(listState) {
        onBindPageScroll(listState)
        onBindCollapseState(fixedCollapse)
        onDispose { onBindPageScroll(null) }
    }

    var mailingBannerDismissed by remember { mutableStateOf(false) }
    var aiSummaryOpen by remember(message.id) { mutableStateOf(false) }
    val aiSummary = remember(message) { SmartMailIntelligence.summarizeSingleMessage(message) }

    val canvasBg = if (colors.isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val bodyPadding = PaddingValues(
        top = headerPadding.calculateTopPadding() + 8.dp,
        bottom = bottomPadding + 36.dp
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
                        Text("This message is from a Blocked Sender.", style = IosTypography.footnote, color = colors.content, modifier = Modifier.weight(1f))
                        Text("Unblock", style = IosTypography.footnote, fontWeight = FontWeight.SemiBold, color = colors.accent, modifier = Modifier.clickable(onClick = onBlockSender))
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
                        Text("This message is from a mailing list.", style = IosTypography.footnote, color = colors.secondaryContent, modifier = Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.accent.copy(alpha = 0.14f))
                                .clickable { onUnsubscribe(); mailingBannerDismissed = true }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Unsubscribe", style = IosTypography.caption1, fontWeight = FontWeight.SemiBold, color = colors.accent)
                        }
                    }
                }
            }

            // Smart OTP / Delivery / Ticket / Bank Debit-Credit / Refund Live Update Card!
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SfIcon("key.fill", null, size = 20.dp, tint = colors.accent)
                            Column(Modifier.weight(1f)) {
                                Text("Verification Code · ${message.otpCode}", style = IosTypography.headline, fontWeight = FontWeight.Bold, color = colors.content)
                                Text(message.contextualActionSubtitle ?: "Auto-trashes after expiry · Copy or Pin Live Update", style = IosTypography.caption1, color = colors.secondaryContent)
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
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SfIcon("doc.on.doc", null, size = 14.dp, tint = Color.White)
                                    Text("Copy ${message.otpCode}", style = IosTypography.footnote, fontWeight = FontWeight.SemiBold, color = Color.White)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(colors.elevatedBackground)
                                    .clickable { onPinLiveUpdate(message) }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SfIcon("bell.fill", null, size = 13.dp, tint = colors.accent)
                                    Text("Live Update", style = IosTypography.footnote, fontWeight = FontWeight.SemiBold, color = colors.accent)
                                }
                            }
                        }
                    }
                }
            } else if (message.liveUpdateKind != null) {
                item(key = "event_live_card") {
                    val kind = message.liveUpdateKind
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .clip(ContinuousRoundedRectangle(18.dp))
                            .background(kind.accentColor.copy(alpha = if (colors.isDark) 0.18f else 0.11f))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SfIcon(kind.sfSymbol, null, size = 20.dp, tint = kind.accentColor)
                        Column(Modifier.weight(1f)) {
                            Text(message.contextualActionTitle ?: message.subject, style = IosTypography.subheadline, fontWeight = FontWeight.SemiBold, color = colors.content)
                            if (!message.contextualActionSubtitle.isNullOrBlank()) {
                                Text(message.contextualActionSubtitle, style = IosTypography.caption1, color = colors.secondaryContent)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(kind.accentColor)
                                .clickable { onPinLiveUpdate(message) }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text("Live Update", style = IosTypography.caption1, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
            }

            // AI Mail Summary Card inside Reader (Feature #11)
            item(key = "reader_ai_summary") {
                val shape = ContinuousRoundedRectangle(16.dp)
                val bg = if (colors.isDark) Color(0xFF151824) else Color(0xFFF3F6FC)
                val borderCol = if (colors.isDark) Color(0xFF424A72).copy(alpha = 0.55f) else Color(0xFF007AFF).copy(alpha = 0.16f)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(shape)
                        .background(bg)
                        .border(0.75.dp, borderCol, shape)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { aiSummaryOpen = !aiSummaryOpen }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SfIcon("sparkles", null, size = 15.dp, tint = Color(0xFFBF5AF2))
                            Text(
                                text = if (aiSummaryOpen) "AI Summary" else "Summarize with AI",
                                style = IosTypography.subheadline,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.content
                            )
                        }
                        SfIcon(if (aiSummaryOpen) "chevron.up" else "chevron.down", null, size = 12.dp, tint = colors.secondaryContent)
                    }
                    AnimatedVisibility(
                        visible = aiSummaryOpen,
                        enter = fadeIn(tween(220)) + expandVertically(
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
                            expandFrom = Alignment.Top
                        ),
                        exit = fadeOut(tween(140)) + shrinkVertically(
                            animationSpec = spring(dampingRatio = 0.90f, stiffness = 460f),
                            shrinkTowards = Alignment.Top
                        )
                    ) {
                        SelectionContainer {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            aiSummary.bullets.forEach { b ->
                                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("•", style = IosTypography.footnote, fontWeight = FontWeight.Bold, color = Color(0xFFBF5AF2))
                                    Text(b, style = IosTypography.footnote, color = colors.content)
                                }
                            }
                            if (!aiSummary.actionHint.isNullOrBlank()) {
                                Text(aiSummary.actionHint, style = IosTypography.caption1, color = colors.secondaryContent, modifier = Modifier.padding(top = 3.dp))
                            }
                        }
                        }
                    }
                }
            }

            // Sender Header -> Tap Avatar or Sender Row opens full iOS Contact Poster Sheet (`4237.webp` — Feature #10!)
            item(key = "reader_subject") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAvatarClick(message) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(message.avatarColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (contactPhoto != null) {
                                Image(
                                    bitmap = contactPhoto,
                                    contentDescription = message.senderName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(message.initials, style = IosTypography.subheadline, fontWeight = FontWeight.Bold, color = Color.White)
                            }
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

                    SelectionContainer {
                        Text(
                            text = message.subject,
                            style = IosTypography.title2,
                            fontWeight = FontWeight.Bold,
                            color = colors.content
                        )
                    }
                }
                HorizontalDivider(Modifier.padding(horizontal = 18.dp), thickness = 0.5.dp, color = colors.separator)
            }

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
                            Text("${message.attachmentSizeLabel ?: "PDF Document"} · Tap to Quick Look", style = IosTypography.caption1, color = colors.secondaryContent)
                        }
                        SfIcon("chevron.right", null, size = 13.dp, tint = colors.tertiaryContent)
                    }
                }
            }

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
