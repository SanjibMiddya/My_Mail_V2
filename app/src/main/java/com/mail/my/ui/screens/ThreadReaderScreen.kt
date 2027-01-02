package com.mail.my.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.net.Uri
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.text.style.URLSpan
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.text.style.UnderlineSpan
import android.util.Base64
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.text.HtmlCompat
import com.kyant.capsule.ContinuousRoundedRectangle
import com.mail.my.data.ai.SmartMailIntelligence
import com.mail.my.data.model.MailAttachmentMeta
import com.mail.my.data.model.MailItem
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.systemGray5
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioPageBody
import io.github.neoruaa.glasmio.scaffold.GlasmioTitleMode
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioTitleTransitionState
import io.github.neoruaa.glasmio.ui.GlasmioActivityIndicator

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
    onDismissFalseOtp: (String) -> Unit = {},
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
            onDismissFalseOtp = onDismissFalseOtp,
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
    onDismissFalseOtp: (String) -> Unit,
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

            // Smart OTP / Delivery / Ticket / Bank Debit-Credit / Refund Live Update Card (with × "Not an OTP" dismiss!)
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
                                Text(message.contextualActionSubtitle ?: "Tap Copy or Pin Live Update", style = IosTypography.caption1, color = colors.secondaryContent)
                            }
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable { onDismissFalseOtp(message.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                SfIcon("xmark", "Not an OTP", size = 13.dp, tint = colors.secondaryContent)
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

            // AI Mail Summary Card inside Reader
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

            // Sender Header -> Tap Avatar or Sender Row opens full iOS Contact Poster Sheet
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

            // Real Multi-Attachments Strip (Download on tap -> 3D Quick Look!)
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

            // 100% PURE JETPACK COMPOSE RICH EMAIL RENDERER
            // (ZERO WebView inside GraphicsLayer -> ZERO crash + 120Hz scrolling + Glasmio Liquid Glass Copy!)
            item(key = "reader_body") {
                var showWebDialog by remember(message.id) { mutableStateOf(false) }
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (!message.htmlBody.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 18.dp, top = 8.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.systemGray5)
                                    .clickable { showWebDialog = true }
                                    .padding(horizontal = 11.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                SfIcon("doc.richtext", null, size = 12.dp, tint = colors.accent)
                                Text(
                                    text = "Original HTML View",
                                    style = IosTypography.caption2,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.accent
                                )
                            }
                        }
                    }
                    NativeRichMailRenderer(
                        htmlBody = message.htmlBody,
                        plainBody = message.body,
                        messageKey = message.id,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)
                    )
                }
                if (showWebDialog && !message.htmlBody.isNullOrBlank()) {
                    StandaloneHtmlMailDialog(
                        subject = message.subject,
                        html = message.htmlBody,
                        isDark = colors.isDark,
                        onDismiss = { showWebDialog = false }
                    )
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

// =============================================================================
// 100% Native Jetpack Compose Rich HTML / Table / Inline-Image / Quoted-Thread Renderer
// =============================================================================

private sealed interface MailRenderBlock {
    data class RichText(val text: AnnotatedString) : MailRenderBlock
    data class HtmlTable(val rows: List<List<String>>, val hasHeader: Boolean) : MailRenderBlock
    data class InlineImage(val bitmap: ImageBitmap, val widthPx: Int, val heightPx: Int, val htmlWidthCss: Int? = null, val htmlHeightCss: Int? = null) : MailRenderBlock
}

@Composable
private fun NativeRichMailRenderer(
    htmlBody: String?,
    plainBody: String,
    messageKey: String,
    modifier: Modifier = Modifier
) {
    val colors = GlasmioTheme.colors
    val context = LocalContext.current
    var showQuoted by remember(messageKey) { mutableStateOf(false) }

    val parsed = remember(htmlBody, plainBody, colors.isDark, colors.accent) {
        parseEmailIntoBlocks(
            htmlBody = htmlBody,
            plainBody = plainBody,
            linkColor = colors.accent,
            isDark = colors.isDark,
            onOpenUrl = { url ->
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            }
        )
    }

    SelectionContainer {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            parsed.primaryBlocks.forEach { block ->
                RenderSingleMailBlock(block)
            }

            if (parsed.quotedBlocks.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.systemGray5)
                        .clickable { showQuoted = !showQuoted }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SfIcon(
                            systemName = if (showQuoted) "chevron.up" else "ellipsis",
                            contentDescription = null,
                            size = 13.dp,
                            tint = colors.secondaryContent
                        )
                        Text(
                            text = if (showQuoted) "Hide quoted messages" else "Show quoted messages",
                            style = IosTypography.caption1,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.secondaryContent
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showQuoted,
                    enter = fadeIn(tween(180)) + expandVertically(),
                    exit = fadeOut(tween(120)) + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(ContinuousRoundedRectangle(14.dp))
                            .background(colors.systemGray5.copy(alpha = if (colors.isDark) 0.45f else 0.55f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        parsed.quotedBlocks.forEach { block ->
                            RenderSingleMailBlock(block, muted = true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RenderSingleMailBlock(
    block: MailRenderBlock,
    muted: Boolean = false
) {
    val colors = GlasmioTheme.colors
    when (block) {
        is MailRenderBlock.RichText -> {
            Text(
                text = block.text,
                style = IosTypography.body.copy(lineHeight = 23.sp),
                color = if (muted) colors.secondaryContent else colors.content,
                modifier = Modifier.fillMaxWidth()
            )
        }
        is MailRenderBlock.HtmlTable -> {
            val shape = ContinuousRoundedRectangle(14.dp)
            val headerBg = if (colors.isDark) Color(0xFF1E222D) else Color(0xFFF2F4F8)
            val stripeBg = if (colors.isDark) Color(0xFF111318) else Color(0xFFFAFAFC)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .border(0.75.dp, colors.separator, shape)
                    .horizontalScroll(rememberScrollState())
            ) {
                block.rows.forEachIndexed { rIdx, rowCells ->
                    val isHeaderRow = rIdx == 0 && block.hasHeader
                    val rowBg = when {
                        isHeaderRow -> headerBg
                        rIdx % 2 == 1 -> stripeBg
                        else -> Color.Transparent
                    }
                    if (rIdx > 0) {
                        HorizontalDivider(thickness = 0.5.dp, color = colors.separator)
                    }
                    Row(
                        modifier = Modifier.background(rowBg).padding(vertical = 8.dp, horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        rowCells.forEach { cell ->
                            Text(
                                text = cell,
                                style = if (isHeaderRow) IosTypography.footnote else IosTypography.subheadline,
                                fontWeight = if (isHeaderRow) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (muted) colors.secondaryContent else colors.content,
                                modifier = Modifier.widthIn(min = 76.dp, max = 220.dp)
                            )
                        }
                    }
                }
            }
        }
        is MailRenderBlock.InlineImage -> {
            // In HTML/CSS, 1 CSS px == 1dp on Android (NEVER divide by screen density 3x!).
            val aspect = block.widthPx.coerceAtLeast(1).toFloat() / block.heightPx.coerceAtLeast(1).toFloat()
            val cssW = block.htmlWidthCss ?: block.widthPx.coerceAtMost(340)
            val isInlineLogo = cssW <= 340 && (block.htmlHeightCss ?: block.heightPx) <= 260
            val targetW = cssW.coerceIn(96, 330).dp
            val targetH = ((cssW.coerceIn(96, 330) / aspect).toInt()).coerceIn(26, 260).dp
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterStart
            ) {
                Image(
                    bitmap = block.bitmap,
                    contentDescription = "Inline image",
                    contentScale = ContentScale.Fit,
                    modifier = if (isInlineLogo) {
                        Modifier
                            .width(targetW)
                            .height(targetH)
                            .clip(ContinuousRoundedRectangle(6.dp))
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .clip(ContinuousRoundedRectangle(12.dp))
                    }
                )
            }
        }
    }
}

private data class ParsedMailBlocks(
    val primaryBlocks: List<MailRenderBlock>,
    val quotedBlocks: List<MailRenderBlock>
)

private val quoteSplitRegex = Regex(
    """(?im)^(?:-----\s*Original Message\s*-----|From:\s+.+\n(?:Sent|Date):\s+.+|On\s+.{8,80}\s+wrote:\s*$)"""
)

private fun parseEmailIntoBlocks(
    htmlBody: String?,
    plainBody: String,
    linkColor: Color,
    isDark: Boolean,
    onOpenUrl: (String) -> Unit
): ParsedMailBlocks {
    if (htmlBody.isNullOrBlank()) {
        val m = quoteSplitRegex.find(plainBody)
        return if (m != null && m.range.first > 12) {
            val mainText = plainBody.substring(0, m.range.first).trim()
            val quotedText = plainBody.substring(m.range.first).trim()
            ParsedMailBlocks(
                primaryBlocks = listOf(MailRenderBlock.RichText(linkifyPlainText(mainText, linkColor, onOpenUrl))),
                quotedBlocks = listOf(MailRenderBlock.RichText(linkifyPlainText(quotedText, linkColor, onOpenUrl)))
            )
        } else {
            ParsedMailBlocks(
                primaryBlocks = listOf(MailRenderBlock.RichText(linkifyPlainText(plainBody, linkColor, onOpenUrl))),
                quotedBlocks = emptyList()
            )
        }
    }

    // Extract CSS class font/color rules from <style> BEFORE stripping <head>/<style>, then inline ALL nested styles!
    val cssClassMap = extractCssClassRules(htmlBody)
    val strippedHtml = htmlBody
        .replace(Regex("<head[\\s\\S]*?</head>", RegexOption.IGNORE_CASE), "")
        .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), "")
        .replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), "")
        .replace(Regex("<!--[\\s\\S]*?-->"), "")
        .trim()
    val cleanedHtml = preprocessInlineCssForHtmlCompat(strippedHtml, cssClassMap)

    // Extract inline base64 images & structured data tables without breaking text order!
    val tokenRegex = Regex(
        """(<table\b[^>]*>[\s\S]*?</table>|<img\b[^>]*src\s*=\s*["'](data:image/[^"']+)["'][^>]*>)""",
        RegexOption.IGNORE_CASE
    )

    val allBlocks = mutableListOf<MailRenderBlock>()
    var cursor = 0
    for (match in tokenRegex.findAll(cleanedHtml)) {
        val before = cleanedHtml.substring(cursor, match.range.first)
        addHtmlTextBlock(before, linkColor, isDark, onOpenUrl, allBlocks)

        val matchedStr = match.value
        if (matchedStr.startsWith("<table", ignoreCase = true)) {
            val tbl = extractHtmlTable(matchedStr)
            if (tbl != null) {
                allBlocks += tbl
            } else {
                // Layout-only single-column table -> render its inner HTML cleanly as formatted text!
                addHtmlTextBlock(matchedStr, linkColor, isDark, onOpenUrl, allBlocks)
            }
        } else {
            val dataUri = match.groupValues.getOrNull(2).orEmpty()
            val (attrW, attrH) = extractHtmlImgDimensions(matchedStr)
            decodeDataUriImage(dataUri)?.let { (bmp, wPx, hPx) ->
                allBlocks += MailRenderBlock.InlineImage(bmp, wPx, hPx, attrW, attrH)
            }
        }
        cursor = match.range.last + 1
    }
    if (cursor < cleanedHtml.length) {
        addHtmlTextBlock(cleanedHtml.substring(cursor), linkColor, isDark, onOpenUrl, allBlocks)
    }

    if (allBlocks.isEmpty()) {
        return ParsedMailBlocks(
            primaryBlocks = listOf(MailRenderBlock.RichText(linkifyPlainText(plainBody, linkColor, onOpenUrl))),
            quotedBlocks = emptyList()
        )
    }

    // Smartly split quoted reply chain (`From: ... Sent: ...` / `Original Message`) into collapsible section!
    val primary = mutableListOf<MailRenderBlock>()
    val quoted = mutableListOf<MailRenderBlock>()
    var inQuoted = false

    for (blk in allBlocks) {
        if (inQuoted) {
            quoted += blk
            continue
        }
        if (blk is MailRenderBlock.RichText) {
            val raw = blk.text.text
            val qMatch = quoteSplitRegex.find(raw)
            if (qMatch != null && (primary.isNotEmpty() || qMatch.range.first > 10)) {
                val headPart = raw.substring(0, qMatch.range.first).trim()
                val tailPart = raw.substring(qMatch.range.first).trim()
                if (headPart.isNotEmpty()) {
                    primary += MailRenderBlock.RichText(blk.text.subSequence(0, qMatch.range.first))
                }
                if (tailPart.isNotEmpty()) {
                    quoted += MailRenderBlock.RichText(linkifyPlainText(tailPart, linkColor, onOpenUrl))
                }
                inQuoted = true
                continue
            }
        }
        primary += blk
    }

    return ParsedMailBlocks(
        primaryBlocks = primary.ifEmpty { allBlocks },
        quotedBlocks = if (primary.isEmpty()) emptyList() else quoted
    )
}

private fun addHtmlTextBlock(
    htmlFragment: String,
    linkColor: Color,
    isDark: Boolean,
    onOpenUrl: (String) -> Unit,
    out: MutableList<MailRenderBlock>
) {
    if (htmlFragment.isBlank()) return
    val spanned = runCatching {
        HtmlCompat.fromHtml(htmlFragment, HtmlCompat.FROM_HTML_MODE_COMPACT)
    }.getOrNull() ?: return
    val cleanStr = spanned.toString().replace('\uFFFC', ' ').trim()
    if (cleanStr.isBlank()) return
    val annotated = spannedToAnnotatedString(spanned, linkColor, isDark, onOpenUrl)
    if (annotated.text.isNotBlank()) {
        out += MailRenderBlock.RichText(annotated)
    }
}

private fun spannedToAnnotatedString(
    spanned: Spanned,
    linkColor: Color,
    isDark: Boolean,
    onOpenUrl: (String) -> Unit
): AnnotatedString {
    val raw = spanned.toString().replace('\uFFFC', ' ')
    val startTrim = raw.indexOfFirst { !it.isWhitespace() }.takeIf { it >= 0 } ?: return AnnotatedString("")
    val endTrim = raw.indexOfLast { !it.isWhitespace() }.takeIf { it >= startTrim }?.plus(1) ?: return AnnotatedString("")
    val trimmedText = raw.substring(startTrim, endTrim)

    return buildAnnotatedString {
        append(trimmedText)
        val spans = spanned.getSpans(startTrim, endTrim, Any::class.java)
        for (span in spans) {
            val s = (spanned.getSpanStart(span) - startTrim).coerceIn(0, trimmedText.length)
            val e = (spanned.getSpanEnd(span) - startTrim).coerceIn(s, trimmedText.length)
            if (s >= e) continue
            when (span) {
                is StyleSpan -> when (span.style) {
                    Typeface.BOLD -> addStyle(SpanStyle(fontWeight = FontWeight.Bold), s, e)
                    Typeface.ITALIC -> addStyle(SpanStyle(fontStyle = FontStyle.Italic), s, e)
                    Typeface.BOLD_ITALIC -> addStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic), s, e)
                }
                is TypefaceSpan -> {
                    val fam = mapHtmlFontFamily(span.family)
                    if (fam != null) addStyle(SpanStyle(fontFamily = fam), s, e)
                }
                is UnderlineSpan -> addStyle(SpanStyle(textDecoration = TextDecoration.Underline), s, e)
                is StrikethroughSpan -> addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), s, e)
                is RelativeSizeSpan -> {
                    val mult = span.sizeChange.coerceIn(0.85f, 1.45f)
                    addStyle(SpanStyle(fontSize = (16f * mult).sp), s, e)
                }
                is URLSpan -> {
                    val url = span.url.orEmpty()
                    if (url.isNotBlank()) {
                        addLink(
                            LinkAnnotation.Url(
                                url = url,
                                styles = TextLinkStyles(
                                    style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
                                ),
                                linkInteractionListener = { onOpenUrl(url) }
                            ),
                            s,
                            e
                        )
                    }
                }
                is ForegroundColorSpan -> {
                    val c = Color(span.foregroundColor)
                    // Avoid unreadable black-on-black or white-on-white inline colors!
                    val lum = 0.299f * c.red + 0.587f * c.green + 0.114f * c.blue
                    val readable = if (isDark) lum > 0.35f else lum < 0.72f
                    if (readable) addStyle(SpanStyle(color = c), s, e)
                }
            }
        }
    }
}

private fun linkifyPlainText(
    text: String,
    linkColor: Color,
    onOpenUrl: (String) -> Unit
): AnnotatedString {
    val clean = text.replace(Regex("\\n{3,}"), "\n\n").trim()
    val urlRe = Regex("""https?://[^\s<>)\]]+""", RegexOption.IGNORE_CASE)
    return buildAnnotatedString {
        append(clean)
        for (m in urlRe.findAll(clean)) {
            val url = m.value.trimEnd('.', ',', ';')
            addLink(
                LinkAnnotation.Url(
                    url = url,
                    styles = TextLinkStyles(style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)),
                    linkInteractionListener = { onOpenUrl(url) }
                ),
                m.range.first,
                (m.range.first + url.length).coerceAtMost(clean.length)
            )
        }
    }
}

private fun extractHtmlTable(tableHtml: String): MailRenderBlock.HtmlTable? {
    // Reject nested layout tables (they should render as normal flow text!)
    if (tableHtml.indexOf("<table", startIndex = 6, ignoreCase = true) >= 0) return null

    val rowRegex = Regex("""<tr\b[^>]*>([\s\S]*?)</tr>""", RegexOption.IGNORE_CASE)
    val cellRegex = Regex("""<(t[hd])\b[^>]*>([\s\S]*?)</t[hd]>""", RegexOption.IGNORE_CASE)

    val rows = mutableListOf<List<String>>()
    var hasTh = false
    for (rm in rowRegex.findAll(tableHtml)) {
        val cells = mutableListOf<String>()
        for (cm in cellRegex.findAll(rm.groupValues[1])) {
            if (cm.groupValues[1].equals("th", true)) hasTh = true
            val cellText = HtmlCompat.fromHtml(cm.groupValues[2], HtmlCompat.FROM_HTML_MODE_COMPACT)
                .toString()
                .replace(Regex("\\s+"), " ")
                .trim()
            cells += cellText
        }
        if (cells.any { it.isNotBlank() }) rows += cells
    }

    // Only render as a bordered grid table if it actually has >= 2 columns & >= 2 rows (real data table!)
    val maxCols = rows.maxOfOrNull { it.size } ?: 0
    if (rows.size < 2 || maxCols < 2 || maxCols > 10) return null
    return MailRenderBlock.HtmlTable(rows = rows.take(40), hasHeader = hasTh || rows.size >= 2)
}

private fun mapHtmlFontFamily(family: String?): FontFamily? {
    val f = family
        ?.replace("&quot;", "")
        ?.replace("&#39;", "")
        ?.lowercase()
        ?.trim()
        .orEmpty()
    if (f.isEmpty()) return null
    return when {
        f.contains("cursive") || f.contains("script") || f.contains("comic") || f.contains("corsiva") ||
            f.contains("brush") || f.contains("handwriting") || f.contains("chancery") ||
            f.contains("gabriola") || f.contains("papyrus") || f.contains("vivaldi") ||
            f.contains("mistral") || f.contains("pacifico") || f.contains("lobster") ->
            FontFamily.Cursive
        f.contains("mono") || f.contains("courier") || f.contains("consolas") || f.contains("menlo") ||
            f.contains("code") || f.contains("fixed") || f.contains("lucida console") ->
            FontFamily.Monospace
        (f.contains("serif") && !f.contains("sans")) || f.contains("georgia") || f.contains("times") ||
            f.contains("garamond") || f.contains("palatino") || f.contains("cambria") ||
            f.contains("book") || f.contains("baskerville") || f.contains("century") ->
            FontFamily.Serif
        f.contains("sans") || f.contains("arial") || f.contains("calibri") || f.contains("verdana") ||
            f.contains("tahoma") || f.contains("trebuchet") || f.contains("helvetica") || f.contains("segoe") ->
            FontFamily.SansSerif
        else -> null
    }
}

private fun canonicalFaceTag(rawFontList: String?): String? {
    val cleaned = rawFontList
        ?.replace("&quot;", "")
        ?.replace("&#39;", "")
        ?.trim()
        .orEmpty()
    if (cleaned.isEmpty()) return null
    for (part in cleaned.split(",")) {
        val mapped = mapHtmlFontFamily(part.trim().trim('"', '\''))
        if (mapped != null) {
            return when (mapped) {
                FontFamily.Cursive -> "cursive"
                FontFamily.Monospace -> "monospace"
                FontFamily.Serif -> "serif"
                else -> "sans-serif"
            }
        }
    }
    return null
}

private fun extractCssClassRules(html: String): Map<String, String> {
    val map = LinkedHashMap<String, String>()
    val styleBlockRe = Regex("""<style\b[^>]*>([\s\S]*?)</style>""", RegexOption.IGNORE_CASE)
    val ruleRe = Regex("""\.([A-Za-z0-9_-]+)\s*\{([^}]+)\}""")
    for (sb in styleBlockRe.findAll(html)) {
        for (rm in ruleRe.findAll(sb.groupValues[1])) {
            val cls = rm.groupValues[1].lowercase()
            val body = rm.groupValues[2].trim()
            if (cls.isNotBlank() && body.isNotBlank()) {
                map[cls] = (map[cls]?.let { "$it; " } ?: "") + body
            }
        }
    }
    return map
}

private fun extractHtmlImgDimensions(imgTag: String): Pair<Int?, Int?> {
    fun parseLen(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        val clean = raw.trim().lowercase()
        val num = Regex("""([0-9]+(?:\.[0-9]+)?)""").find(clean)?.groupValues?.getOrNull(1)?.toFloatOrNull() ?: return null
        return when {
            clean.endsWith("pt") -> (num * 1.333f).toInt()
            clean.endsWith("in") -> (num * 96f).toInt()
            clean.endsWith("cm") -> (num * 37.8f).toInt()
            else -> num.toInt()
        }
    }
    val style = Regex("""style\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(imgTag)?.groupValues?.getOrNull(1).orEmpty()
    val sw = parseLen(Regex("""(?:^|;|\s)width\s*:\s*([^;]+)""", RegexOption.IGNORE_CASE).find(style)?.groupValues?.getOrNull(1))
    val sh = parseLen(Regex("""(?:^|;|\s)height\s*:\s*([^;]+)""", RegexOption.IGNORE_CASE).find(style)?.groupValues?.getOrNull(1))
    val aw = parseLen(Regex("""\bwidth\s*=\s*["']?([^"'\s>]+)["']?""", RegexOption.IGNORE_CASE).find(imgTag)?.groupValues?.getOrNull(1))
    val ah = parseLen(Regex("""\bheight\s*=\s*["']?([^"'\s>]+)["']?""", RegexOption.IGNORE_CASE).find(imgTag)?.groupValues?.getOrNull(1))
    return (sw ?: aw) to (sh ?: ah)
}

/**
 * Multi-pass bottom-up CSS -> HTMLCompat translator:
 *  - Decodes `&quot;` / `&#39;` inside `style` attributes (Outlook/IceWarp signatures!).
 *  - Applies `<style>` class rules + inline `font-family`, `font-weight`, `font-style`, `font-size`, and `color`
 *    on innermost `<span>`/`<font>` first, then `<p>`/`<div>`/`<td>` so nested signatures NEVER lose their fonts!
 */
private fun preprocessInlineCssForHtmlCompat(html: String, cssClassMap: Map<String, String>): String {
    var result = html

    // Normalize existing `<font face="Times New Roman, serif">` -> canonical Android TypefaceSpan face!
    val existingFontRe = Regex("""<font\b([^>]*\bface\s*=\s*["']([^"']+)["'][^>]*)>""", RegexOption.IGNORE_CASE)
    result = existingFontRe.replace(result) { m ->
        val rawFace = m.groupValues[2]
        val canon = canonicalFaceTag(rawFace) ?: return@replace m.value
        m.value.replace(rawFace, canon)
    }

    fun applyPassForTags(input: String, tagGroup: String): String {
        val re = Regex("""<($tagGroup)\b([^>]*)>((?:(?!<\1\b)[\s\S])*?)</\1>""", RegexOption.IGNORE_CASE)
        return re.replace(input) { m ->
            val tag = m.groupValues[1]
            val attrs = m.groupValues[2]
            val inner = m.groupValues[3]

            val inlineStyle = Regex("""style\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(attrs)?.groupValues?.getOrNull(1)
                ?.replace("&quot;", "\"")
                ?.replace("&#39;", "'")
                .orEmpty()
            val clsNames = Regex("""class\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(attrs)?.groupValues?.getOrNull(1)
                ?.split(Regex("\\s+"))
                .orEmpty()
            val mergedStyle = buildString {
                for (c in clsNames) {
                    cssClassMap[c.lowercase()]?.let { append(it).append("; ") }
                }
                append(inlineStyle)
            }
            if (mergedStyle.isBlank()) return@replace m.value

            val rawFont = Regex("""font-family\s*:\s*([^;]+)""", RegexOption.IGNORE_CASE)
                .find(mergedStyle)?.groupValues?.getOrNull(1)
            val canonFace = canonicalFaceTag(rawFont)
            val colorVal = Regex("""(?:^|;|\s)color\s*:\s*(#[0-9a-fA-F]{3,6})""", RegexOption.IGNORE_CASE)
                .find(mergedStyle)?.groupValues?.getOrNull(1)?.trim()
            val isBold = Regex("""font-weight\s*:\s*(bold|[6-9]00)""", RegexOption.IGNORE_CASE).containsMatchIn(mergedStyle)
            val isItalic = Regex("""font-style\s*:\s*italic""", RegexOption.IGNORE_CASE).containsMatchIn(mergedStyle)
            val fontSizeMatch = Regex("""font-size\s*:\s*([0-9]+(?:\.[0-9]+)?)\s*(pt|px)""", RegexOption.IGNORE_CASE).find(mergedStyle)
            val ptSize = fontSizeMatch?.let { fm ->
                val v = fm.groupValues[1].toFloatOrNull() ?: 11f
                if (fm.groupValues[2].equals("px", true)) v * 0.75f else v
            }

            var wrapped = inner
            if (isBold) wrapped = "<b>$wrapped</b>"
            if (isItalic) wrapped = "<i>$wrapped</i>"
            if (ptSize != null && ptSize <= 9.2f) wrapped = "<small>$wrapped</small>"
            else if (ptSize != null && ptSize >= 14.5f) wrapped = "<big>$wrapped</big>"
            if (canonFace != null || !colorVal.isNullOrBlank()) {
                val fAttrs = buildString {
                    if (canonFace != null) append(" face=\"$canonFace\"")
                    if (!colorVal.isNullOrBlank()) append(" color=\"$colorVal\"")
                }
                wrapped = "<font$fAttrs>$wrapped</font>"
            }
            "<$tag$attrs>$wrapped</$tag>"
        }
    }

    // Bottom-up passes: spans first (2 passes for nested spans), then paragraphs/divs!
    result = applyPassForTags(result, "span")
    result = applyPassForTags(result, "span")
    result = applyPassForTags(result, "p|div")
    return result
}

private fun decodeDataUriImage(dataUri: String): Triple<ImageBitmap, Int, Int>? {
    val b64 = dataUri.substringAfter("base64,", "").trim()
    if (b64.isBlank()) return null
    return runCatching {
        val bytes = Base64.decode(b64, Base64.DEFAULT)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val origW = bounds.outWidth.coerceAtLeast(1)
        val origH = bounds.outHeight.coerceAtLeast(1)
        val maxDim = maxOf(origW, origH)
        val sample = (maxDim / 1080).coerceAtLeast(1)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap() ?: return null
        Triple(bmp, origW, origH)
    }.getOrNull()
}

/**
 * Full Original Desktop HTML Mail Viewer in its OWN Android Dialog Window
 * (100% OUTSIDE `GlasmioNavigationScaffold`'s `layerBackdrop` -> ZERO Chromium GraphicsLayer crash!).
 */
@Composable
private fun StandaloneHtmlMailDialog(
    subject: String,
    html: String,
    isDark: Boolean,
    onDismiss: () -> Unit
) {
    val colors = GlasmioTheme.colors
    val context = LocalContext.current
    var lightCanvas by remember { mutableStateOf(true) }

    val doc = remember(html, lightCanvas) {
        val darkCss = if (!lightCanvas) {
            "html,body{background:#0D0F14 !important;color:#F2F2F7 !important;} body *{background-color:transparent !important;color:#F2F2F7 !important;} a,a *{color:#0A84FF !important;}"
        } else {
            "html,body{background:#FFFFFF !important;color:#1C1C1E !important;}"
        }
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0" />
            <style>
                * { box-sizing: border-box; max-width: 100%; }
                body { margin: 0; padding: 14px; font-family: -apple-system, Roboto, sans-serif; line-height: 1.48; word-wrap: break-word; }
                img { height: auto; max-width: 100%; }
                table { max-width: 100%; border-collapse: collapse; }
                $darkCss
            </style>
        </head>
        <body>$html</body>
        </html>
        """.trimIndent()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isDark) Color(0xFF0B0C10) else Color(0xFFF2F2F7))
                .padding(top = 36.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.systemGray5)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    SfIcon("xmark", "Close", size = 15.dp, tint = colors.content)
                }
                Text(
                    text = subject,
                    style = IosTypography.subheadline,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.content,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.systemGray5)
                        .clickable { lightCanvas = !lightCanvas }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (lightCanvas) "Dark" else "Light",
                        style = IosTypography.caption1,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accent
                    )
                }
            }
            AndroidView(
                modifier = Modifier.fillMaxWidth().weight(1f),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.apply {
                            javaScriptEnabled = false
                            domStorageEnabled = false
                            allowFileAccess = false
                            loadsImagesAutomatically = true
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            builtInZoomControls = true
                            displayZoomControls = false
                            useWideViewPort = true
                            loadWithOverviewMode = true
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val uri = request?.url ?: return false
                                if (uri.scheme?.lowercase() in setOf("http", "https", "mailto", "tel")) {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                    return true
                                }
                                return false
                            }
                        }
                    }
                },
                update = { wv ->
                    val key = "${html.hashCode()}_$lightCanvas"
                    if (wv.tag != key) {
                        wv.tag = key
                        wv.loadDataWithBaseURL("https://localhost/", doc, "text/html", "UTF-8", null)
                    }
                }
            )
        }
    }
}
