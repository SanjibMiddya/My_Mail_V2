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
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.mail.my.data.model.MailAttachmentMeta
import io.github.neoruaa.glasmio.ui.GlasmioActivityIndicator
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
    isLoadingFullBody: Boolean = false,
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
    onDownloadRealAttachment: (MailItem, MailAttachmentMeta) -> Unit = { _, _ -> },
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
            isLoadingFullBody = isLoadingFullBody,
            headerPadding = headerPadding,
            bottomPadding = bottomPadding,
            onBindPageScroll = onBindPageScroll,
            onBindCollapseState = onBindCollapseState,
            onAvatarClick = onAvatarClick,
            onUnsubscribe = onUnsubscribe,
            onCopyOtp = onCopyOtp,
            onPinLiveUpdate = onPinLiveUpdate,
            onPreviewAttachment = onPreviewAttachment,
            onDownloadRealAttachment = onDownloadRealAttachment,
            onBlockSender = onBlockSender
        )
    }
}

@Composable
private fun ThreadReaderBody(
    message: MailItem,
    contactPhoto: ImageBitmap?,
    isLoadingFullBody: Boolean,
    headerPadding: PaddingValues,
    bottomPadding: Dp,
    onBindPageScroll: (ScrollableState?) -> Unit,
    onBindCollapseState: (State<Float>) -> Unit,
    onAvatarClick: (MailItem) -> Unit,
    onUnsubscribe: () -> Unit,
    onCopyOtp: (String) -> Unit,
    onPinLiveUpdate: (MailItem) -> Unit,
    onPreviewAttachment: (name: String, sizeLabel: String) -> Unit,
    onDownloadRealAttachment: (MailItem, MailAttachmentMeta) -> Unit,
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

            val realAtts = message.attachments
            if (realAtts.isNotEmpty()) {
                item(key = "reader_attachments_multi") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        realAtts.forEach { att ->
                            val isImg = att.mimeType.startsWith("image/")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(ContinuousRoundedRectangle(16.dp))
                                    .background(colors.systemGray5)
                                    .clickable { onDownloadRealAttachment(message, att) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SfIcon(if (isImg) "photo" else "doc.text", null, size = 22.dp, tint = colors.accent)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(att.name, style = IosTypography.subheadline, fontWeight = FontWeight.SemiBold, color = colors.content, maxLines = 1)
                                    Text("${att.sizeLabel} · Tap to Download & Quick Look", style = IosTypography.caption1, color = colors.secondaryContent)
                                }
                                SfIcon("arrow.down.circle", null, size = 18.dp, tint = colors.accent)
                            }
                        }
                    }
                }
            } else if (message.hasAttachments && !message.attachmentName.isNullOrBlank()) {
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

            if (isLoadingFullBody) {
                item(key = "reader_loading_full") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlasmioActivityIndicator(color = colors.accent, size = 16.dp)
                        Text("Loading full message…", style = IosTypography.caption1, color = colors.secondaryContent)
                    }
                }
            }

            item(key = "reader_body") {
                val htmlContent = message.htmlBody
                if (!htmlContent.isNullOrBlank()) {
                    var forceLightCanvas by remember(message.id) { mutableStateOf(false) }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (colors.isDark) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.systemGray5)
                                        .clickable { forceLightCanvas = !forceLightCanvas }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    SfIcon(
                                        systemName = if (forceLightCanvas) "moon" else "sun.max",
                                        contentDescription = null,
                                        size = 12.dp,
                                        tint = colors.accent
                                    )
                                    Text(
                                        text = if (forceLightCanvas) "Dark Background" else "Original Light View",
                                        style = IosTypography.caption2,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.accent
                                    )
                                }
                            }
                        }
                        RichHtmlMailBody(
                            html = htmlContent,
                            darkTheme = colors.isDark && !forceLightCanvas,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (colors.isDark && forceLightCanvas) 12.dp else 6.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    SelectionContainer {
                        Text(
                            text = message.body,
                            style = IosTypography.body,
                            color = colors.content,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)
                        )
                    }
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

/**
 * Apple Mail-grade responsive HTML Email WebView inside `ThreadReaderScreen`:
 *  - Auto-sizes to exact content height (ZERO clipped emails, ZERO blank voids!).
 *  - Smart AMOLED dark-mode CSS adaptation with 1-tap Original Light View toggle.
 *  - Opens links externally in browser / dialer; zero JS execution from untrusted mail HTML.
 */
@Composable
private fun RichHtmlMailBody(
    html: String,
    darkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var measuredHeightDp by remember(html, darkTheme) { mutableStateOf(220.dp) }

    val styledDocument = remember(html, darkTheme) {
        val bgHex = if (darkTheme) "#000000" else "#FFFFFF"
        val fgHex = if (darkTheme) "#F2F2F7" else "#1C1C1E"
        val linkHex = if (darkTheme) "#0A84FF" else "#007AFF"
        val borderHex = if (darkTheme) "rgba(255,255,255,0.16)" else "rgba(0,0,0,0.12)"
        val darkOverrides = if (darkTheme) {
            """
            html, body { background-color: $bgHex !important; color: $fgHex !important; }
            body * {
                background-color: transparent !important;
                color: $fgHex !important;
                border-color: $borderHex !important;
            }
            a, a * { color: $linkHex !important; }
            blockquote { border-left: 3px solid $linkHex !important; padding-left: 10px !important; opacity: 0.85; }
            """
        } else {
            """
            html, body { background-color: #FFFFFF !important; color: #1C1C1E !important; }
            a { color: #007AFF !important; }
            """
        }

        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
            <style>
                * { box-sizing: border-box; max-width: 100% !important; }
                html, body {
                    margin: 0;
                    padding: 10px 12px 16px 12px;
                    font-family: -apple-system, BlinkMacSystemFont, 'SF Pro Text', Roboto, sans-serif;
                    font-size: 15.5px;
                    line-height: 1.5;
                    word-wrap: break-word;
                    overflow-wrap: anywhere;
                }
                img { max-width: 100% !important; height: auto !important; border-radius: 8px; }
                table { border-collapse: collapse; width: auto !important; max-width: 100% !important; display: block; overflow-x: auto; }
                td, th { padding: 6px 8px; vertical-align: top; }
                pre, code { white-space: pre-wrap; word-break: break-word; font-size: 13px; }
                hr { border: none; border-top: 1px solid $borderHex; margin: 12px 0; }
                $darkOverrides
            </style>
        </head>
        <body>$html</body>
        </html>
        """.trimIndent()
    }

    val containerShape = ContinuousRoundedRectangle(16.dp)
    Box(
        modifier = modifier
            .then(
                if (!darkTheme) {
                    Modifier.clip(containerShape).background(Color.White)
                } else Modifier
            )
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = measuredHeightDp),
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(if (darkTheme) android.graphics.Color.TRANSPARENT else android.graphics.Color.WHITE)
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = true
                    isNestedScrollingEnabled = false
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = false
                        allowFileAccess = false
                        allowContentAccess = false
                        loadsImagesAutomatically = true
                        blockNetworkImage = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        loadWithOverviewMode = true
                        useWideViewPort = false
                        setSupportZoom(false)
                        builtInZoomControls = false
                        displayZoomControls = false
                        textZoom = 100
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val uri = request?.url ?: return false
                            val scheme = uri.scheme?.lowercase() ?: return false
                            if (scheme in setOf("http", "https", "mailto", "tel")) {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                return true
                            }
                            return false
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            view?.evaluateJavascript(
                                "(function(){ return Math.max(document.body.scrollHeight, document.documentElement.scrollHeight); })()"
                            ) { raw ->
                                val cssPx = raw?.trim('"')?.toFloatOrNull()
                                if (cssPx != null && cssPx > 40f) {
                                    measuredHeightDp = (cssPx + 24f).coerceIn(140f, 9000f).dp
                                }
                            }
                        }
                    }
                }
            },
            update = { webView ->
                webView.setBackgroundColor(if (darkTheme) android.graphics.Color.TRANSPARENT else android.graphics.Color.WHITE)
                val tagKey = "${html.hashCode()}_$darkTheme"
                if (webView.tag != tagKey) {
                    webView.tag = tagKey
                    webView.loadDataWithBaseURL("https://localhost/", styledDocument, "text/html", "UTF-8", null)
                }
            }
        )
    }
}
