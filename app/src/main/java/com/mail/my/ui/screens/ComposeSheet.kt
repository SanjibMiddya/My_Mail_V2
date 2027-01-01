package com.mail.my.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.kyant.shapes.Capsule
import com.mail.my.data.model.AttachmentDraft
import com.mail.my.data.model.DraftSnapshot
import com.mail.my.data.model.MailAccount
import com.mail.my.ui.components.DocumentPreviewRequest
import com.mail.my.ui.components.Ios27DocumentPickerSheet
import com.mail.my.data.ai.SmartMailIntelligence
import com.mail.my.data.ai.WritingToolTone
import com.mail.my.ui.components.Ios27PhotoPickerSheet
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.TextRange
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import io.github.neoruaa.glasmio.ui.GlasmioCalendarView
import java.time.format.DateTimeFormatter
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.systemGray5
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.GlassSurfaceStyle
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioSwitchPreference
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdge
import io.github.neoruaa.glasmio.ui.GlasmioActionSheetContent
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioDatePicker
import io.github.neoruaa.glasmio.ui.GlasmioDatePickerMode
import io.github.neoruaa.glasmio.ui.GlasmioDatePickerStyle
import io.github.neoruaa.glasmio.ui.GlasmioEditableText
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioPopUpButton
import io.github.neoruaa.glasmio.ui.GlasmioSheetCardList
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import io.github.neoruaa.glasmio.ui.GlasmioTextField
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import kotlin.math.roundToInt

/**
 * Full Apple Mail iOS 27 Compose Sheet:
 *  - Single crisp prominent blue Send button (`GlasmioIconButton(emphasis = GlassEmphasis.Prominent)`, ZERO double ring!).
 *  - Floating iOS 27 Liquid Glass bottom utility pill (`GlassSurface(shape = Capsule(), nativeNavigationFlex = true)`).
 *  - Latest Microsoft Outlook Desktop-style smooth gliding caret & subtle typing flow in Compose body ONLY!
 *  - Fit-content native `GlasmioActionSheetContent` for `Delete Draft | Save Draft | Cancel`.
 *  - Native 3D iOS 27 Photo & Documents Pickers + tapping any attachment opens `DocumentViewerSheet`!
 */
@Composable
fun ComposeSheet(
    visible: Boolean,
    accounts: List<MailAccount>,
    initialDraft: DraftSnapshot?,
    onPreviewAttachment: (DocumentPreviewRequest) -> Unit,
    onDismissDiscard: () -> Unit,
    onMinimizeDraft: (DraftSnapshot) -> Unit,
    onSaveDraft: (DraftSnapshot) -> Unit,
    onSend: (fromAccountId: String, to: String, subject: String, body: String, attachments: List<AttachmentDraft>, scheduled: Boolean) -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()

    var fromAcc by remember { mutableStateOf(accounts.firstOrNull()) }
    var toText by remember { mutableStateOf("") }
    var subjectText by remember { mutableStateOf("") }
    var bodyField by remember { mutableStateOf(TextFieldValue("")) }
    val attachments = remember { mutableStateListOf<AttachmentDraft>() }

    var notifyMe by remember { mutableStateOf(false) }
    var showFormatBar by remember { mutableStateOf(false) }
    var showAiWritingBar by remember { mutableStateOf(false) }
    var expandedSchedulePicker by remember { mutableIntStateOf(0) } // 0=none, 1=date, 2=time
    var isBold by remember { mutableStateOf(false) }
    var isItalic by remember { mutableStateOf(false) }
    var isUnderline by remember { mutableStateOf(false) }
    var isStrike by remember { mutableStateOf(false) }
    var bodySizeDelta by remember { mutableIntStateOf(0) }
    var textTint by remember { mutableStateOf(Color.Unspecified) }
    var textAlign by remember { mutableStateOf(TextAlign.Start) }

    var sendLater by remember { mutableStateOf(false) }
    var scheduleAt by remember { mutableStateOf(LocalDateTime.now().plusHours(2).withSecond(0).withNano(0)) }

    var showDiscardActionSheet by remember { mutableStateOf(false) }
    var showPhotoPicker by remember { mutableStateOf(false) }
    var showDocPicker by remember { mutableStateOf(false) }

    LaunchedEffect(visible, initialDraft) {
        if (visible) {
            fromAcc = accounts.firstOrNull { it.id == initialDraft?.fromAccountId } ?: accounts.firstOrNull()
            toText = initialDraft?.to.orEmpty()
            subjectText = initialDraft?.subject.orEmpty()
            bodyField = TextFieldValue(initialDraft?.body.orEmpty())
            attachments.clear()
            initialDraft?.attachments?.let { attachments.addAll(it) }
            showFormatBar = false
            showAiWritingBar = false
            expandedSchedulePicker = 0
            sendLater = false
            notifyMe = false
            scheduleAt = LocalDateTime.now().plusHours(2).withSecond(0).withNano(0)
        }
    }

    val hasContent = toText.isNotBlank() || subjectText.isNotBlank() || bodyField.text.isNotBlank() || attachments.isNotEmpty()
    val snapshot = {
        DraftSnapshot(
            id = initialDraft?.id ?: "draft_${System.currentTimeMillis()}",
            fromAccountId = fromAcc?.id ?: accounts.firstOrNull()?.id.orEmpty(),
            to = toText.trim(),
            subject = subjectText.trim(),
            body = bodyField.text,
            attachments = attachments.toList()
        )
    }

    val headerTitle = subjectText.trim().ifBlank { "New Message" }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = {
            if (hasContent) onMinimizeDraft(snapshot()) else onDismissDiscard()
        },
        title = headerTitle,
        topBarBlurProgress = rememberGlasmioHeaderScrollEdge(listState, distance = 8.dp),
        topBar = {
            GlasmioSheetTopToolbar(
                title = headerTitle,
                navigation = {
                    GlasmioSheetToolbarButton(
                        onClick = {
                            if (hasContent) showDiscardActionSheet = true else onDismissDiscard()
                        }
                    ) { SfIcon("xmark", "Close") }
                },
                actions = {
                    // Single crisp iOS 27 Prominent Blue Send button (ZERO double ring!)
                    GlasmioIconButton(
                        onClick = {
                            onSend(
                                fromAcc?.id ?: accounts.firstOrNull()?.id.orEmpty(),
                                toText.trim(),
                                subjectText.trim().ifBlank { "(No Subject)" },
                                bodyField.text.trim(),
                                attachments.toList(),
                                sendLater
                            )
                        },
                        enabled = toText.isNotBlank() || subjectText.isNotBlank() || bodyField.text.isNotBlank(),
                        style = GlassSurfaceStyle.Navigation,
                        emphasis = GlassEmphasis.Prominent
                    ) {
                        SfIcon("arrow.up", "Send", size = 18.dp, tint = Color.White, weight = FontWeight.Bold)
                    }
                }
            )
        }
    ) {
        val sheetPadding = LocalGlasmioSheetContentPadding.current
        val composeBodyBackdrop = rememberLayerBackdrop()
        val sheetSurfaceBg = colors.groupedBackground

        Box(Modifier.fillMaxWidth().weight(1f)) {
            // Dedicated Compose backdrop source -> floating pills & nested pickers sample THIS sheet, NEVER the Inbox behind!
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(sheetSurfaceBg)
                    .layerBackdrop(composeBodyBackdrop)
                    .trackBackdropPosition(composeBodyBackdrop)
            ) {
                GlasmioSheetCardList(
                    modifier = Modifier.fillMaxWidth(),
                    state = listState,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = sheetPadding.calculateTopPadding() + 8.dp,
                        bottom = sheetPadding.calculateBottomPadding() + (if (showFormatBar || showAiWritingBar) 196.dp else 96.dp)
                    )
                ) {
                item(key = "compose_headers") {
                    GlasmioGroupedList {
                        if (fromAcc != null && accounts.size > 1) {
                            GlasmioListRow(
                                title = "From",
                                showTopSeparator = false,
                                trailing = {
                                    GlasmioPopUpButton(
                                        selected = fromAcc!!,
                                        items = accounts,
                                        onSelected = { fromAcc = it },
                                        label = { it.email }
                                    )
                                }
                            )
                        }
                        GlasmioTextField(
                            value = toText,
                            onValueChange = { toText = it },
                            placeholder = "To: recipient@example.com",
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlasmioTextField(
                                value = subjectText,
                                onValueChange = { subjectText = it },
                                placeholder = "Subject",
                                modifier = Modifier.weight(1f).padding(start = 14.dp, top = 4.dp, bottom = 4.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable { notifyMe = !notifyMe },
                                contentAlignment = Alignment.Center
                            ) {
                                SfIcon(
                                    systemName = if (notifyMe) "bell.fill" else "bell",
                                    contentDescription = "Notify Me",
                                    size = 16.dp,
                                    tint = if (notifyMe) colors.accent else colors.tertiaryContent
                                )
                            }
                        }
                    }
                }

                // Attached Photos & Documents chips -> tap any chip to open 3D Quick Look Document Viewer!
                if (attachments.isNotEmpty()) {
                    item(key = "compose_attachments") {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            attachments.forEach { att ->
                                Row(
                                    modifier = Modifier
                                        .clip(ContinuousRoundedRectangle(14.dp))
                                        .background(colors.elevatedBackground)
                                        .border(0.75.dp, colors.separator, ContinuousRoundedRectangle(14.dp))
                                        .clickable {
                                            onPreviewAttachment(DocumentPreviewRequest(att.name, att.sizeLabel, att.uriString, isOwnAttachment = true))
                                        }
                                        .padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    SfIcon(if (att.isImage) "photo" else "doc.text", null, size = 15.dp, tint = colors.accent)
                                    Column {
                                        Text(att.name, style = IosTypography.caption1, fontWeight = FontWeight.SemiBold, color = colors.content, maxLines = 1)
                                        Text("${att.sizeLabel} · Preview", style = IosTypography.caption2, color = colors.secondaryContent)
                                    }
                                    SfIcon(
                                        systemName = "xmark.circle.fill",
                                        contentDescription = "Remove",
                                        size = 15.dp,
                                        tint = colors.tertiaryContent,
                                        modifier = Modifier.clickable { attachments.remove(att) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (sendLater) {
                    item(key = "compose_schedule") {
                        val dateLabel = remember(scheduleAt) {
                            scheduleAt.format(DateTimeFormatter.ofPattern("d MMM yyyy"))
                        }
                        val timeLabel = remember(scheduleAt) {
                            scheduleAt.format(DateTimeFormatter.ofPattern("h:mm a"))
                        }
                        GlasmioGroupedList {
                            GlasmioSwitchPreference(
                                title = { Text("Send Later") },
                                icon = { SfIcon("clock.fill", null, tint = colors.accent) },
                                checked = sendLater,
                                onCheckedChange = {
                                    sendLater = it
                                    if (!it) expandedSchedulePicker = 0
                                },
                                showTopSeparator = false
                            )
                            GlasmioListRow(
                                title = "Schedule",
                                showDisclosure = false,
                                trailing = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(ContinuousRoundedRectangle(10.dp))
                                                .background(if (expandedSchedulePicker == 1) colors.accent.copy(alpha = 0.20f) else colors.systemGray5)
                                                .clickable { expandedSchedulePicker = if (expandedSchedulePicker == 1) 0 else 1 }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = dateLabel,
                                                style = IosTypography.subheadline,
                                                fontWeight = FontWeight.Medium,
                                                color = if (expandedSchedulePicker == 1) colors.accent else colors.content
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(ContinuousRoundedRectangle(10.dp))
                                                .background(if (expandedSchedulePicker == 2) colors.accent.copy(alpha = 0.20f) else colors.systemGray5)
                                                .clickable { expandedSchedulePicker = if (expandedSchedulePicker == 2) 0 else 2 }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = timeLabel,
                                                style = IosTypography.subheadline,
                                                fontWeight = FontWeight.Medium,
                                                color = if (expandedSchedulePicker == 2) colors.accent else colors.content
                                            )
                                        }
                                    }
                                }
                            )
                            AnimatedVisibility(visible = expandedSchedulePicker == 1) {
                                // Fixed height prevents 5-week vs 6-week jump on month change (Flaw #4)!
                                Box(Modifier.fillMaxWidth().heightIn(min = 342.dp)) {
                                    GlasmioCalendarView(
                                        date = scheduleAt.toLocalDate(),
                                        onDateChange = { newDate ->
                                            scheduleAt = newDate.atTime(scheduleAt.toLocalTime())
                                        },
                                        modifier = Modifier.fillMaxWidth().padding(10.dp)
                                    )
                                }
                            }
                            AnimatedVisibility(visible = expandedSchedulePicker == 2) {
                                // Compact inline wheel below the row -> NEVER covers the timestamp pills (Flaw #5)!
                                Box(Modifier.fillMaxWidth().height(176.dp).padding(horizontal = 12.dp, vertical = 4.dp)) {
                                    GlasmioDatePicker(
                                        date = scheduleAt,
                                        onDateChange = { scheduleAt = it },
                                        mode = GlasmioDatePickerMode.Time,
                                        style = GlasmioDatePickerStyle.Wheels,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                // Compose Body with Latest Outlook Desktop Smooth Gliding Cursor & Typing Flow!
                item(key = "compose_body") {
                    val resolvedColor = if (textTint == Color.Unspecified) colors.content else textTint
                    val decoration = when {
                        isUnderline && isStrike -> TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
                        isUnderline -> TextDecoration.Underline
                        isStrike -> TextDecoration.LineThrough
                        else -> TextDecoration.None
                    }
                    val bodyStyle = IosTypography.body.copy(
                        color = resolvedColor,
                        fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (isItalic) FontStyle.Italic else FontStyle.Normal,
                        textDecoration = decoration,
                        fontSize = (17 + bodySizeDelta).coerceIn(13, 24).sp,
                        textAlign = textAlign
                    )

                    GlasmioGroupedList {
                        SmoothOutlookComposeEditor(
                            value = bodyField,
                            onValueChange = { bodyField = it },
                            textStyle = bodyStyle,
                            placeholder = "Write your message…",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 230.dp)
                                .padding(16.dp)
                        )
                    }
                }
            }

            }

            // Floating iOS 27 Liquid Glass Bottom Utility Capsule sampling `composeBodyBackdrop` (NEVER Inbox — Flaw #2!)
            CompositionLocalProvider(LocalGlassBackdrop provides composeBodyBackdrop) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = sheetPadding.calculateBottomPadding() + 12.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // AI Writing Tools Bar (Feature #11!)
                AnimatedVisibility(visible = showAiWritingBar) {
                    GlassSurface(
                        backdrop = composeBodyBackdrop,
                        shape = ContinuousRoundedRectangle(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SfIcon("wand.and.stars", null, size = 15.dp, tint = Color(0xFFBF5AF2))
                                Text("AI Writing Tools", style = IosTypography.subheadline, fontWeight = FontWeight.SemiBold, color = LocalContentColor.current)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WritingToolTone.entries.forEach { tone ->
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(colors.accent.copy(alpha = 0.16f))
                                            .clickable {
                                                val rewritten = SmartMailIntelligence.applyWritingTool(bodyField.text, tone)
                                                bodyField = TextFieldValue(rewritten, selection = TextRange(rewritten.length))
                                                showAiWritingBar = false
                                            }
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        SfIcon(tone.sfSymbol, null, size = 13.dp, tint = colors.accent)
                                        Text(tone.label, style = IosTypography.footnote, fontWeight = FontWeight.SemiBold, color = colors.accent)
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = showFormatBar) {
                    GlassSurface(
                        backdrop = composeBodyBackdrop,
                        shape = ContinuousRoundedRectangle(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FormatToggleChip("bold", isBold, Modifier.weight(1f)) { isBold = !isBold }
                                FormatToggleChip("italic", isItalic, Modifier.weight(1f)) { isItalic = !isItalic }
                                FormatToggleChip("underline", isUnderline, Modifier.weight(1f)) { isUnderline = !isUnderline }
                                FormatToggleChip("strikethrough", isStrike, Modifier.weight(1f)) { isStrike = !isStrike }
                                FormatToggleChip("minus", false, Modifier.weight(0.8f)) { bodySizeDelta = (bodySizeDelta - 2).coerceAtLeast(-4) }
                                FormatToggleChip("plus", false, Modifier.weight(0.8f)) { bodySizeDelta = (bodySizeDelta + 2).coerceAtMost(7) }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        Color.Unspecified,
                                        Color(0xFF007AFF),
                                        Color(0xFF34C759),
                                        Color(0xFFFF9500),
                                        Color(0xFFFF3B30),
                                        Color(0xFFAF52DE)
                                    ).forEach { swatch ->
                                        val drawCol = if (swatch == Color.Unspecified) colors.content else swatch
                                        val selected = textTint == swatch
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(drawCol)
                                                .border(if (selected) 2.dp else 0.dp, colors.accent, CircleShape)
                                                .clickable { textTint = swatch }
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FormatToggleChip("text.alignleft", textAlign == TextAlign.Start, Modifier.size(34.dp)) { textAlign = TextAlign.Start }
                                    FormatToggleChip("text.aligncenter", textAlign == TextAlign.Center, Modifier.size(34.dp)) { textAlign = TextAlign.Center }
                                    FormatToggleChip("text.alignright", textAlign == TextAlign.End, Modifier.size(34.dp)) { textAlign = TextAlign.End }
                                }
                            }
                        }
                    }
                }

                // True iOS 27 Floating Liquid Glass Utility Pill (`Aa | Photo | Attach | Schedule`) + Minimize Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    GlassSurface(
                        backdrop = composeBodyBackdrop,
                        shape = Capsule(),
                        nativeNavigationFlex = true,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ComposePillIcon("wand.and.stars", showAiWritingBar) {
                                showAiWritingBar = !showAiWritingBar
                                if (showAiWritingBar) showFormatBar = false
                            }
                            ComposePillIcon("textformat", showFormatBar) {
                                showFormatBar = !showFormatBar
                                if (showFormatBar) showAiWritingBar = false
                            }
                            ComposePillIcon("photo.on.rectangle", false) { showPhotoPicker = true }
                            ComposePillIcon("paperclip", false) { showDocPicker = true }
                            ComposePillIcon("clock", sendLater) { sendLater = !sendLater }
                        }
                    }

                    if (hasContent) {
                        GlassSurface(
                            backdrop = composeBodyBackdrop,
                            shape = Capsule(),
                            nativeNavigationFlex = true,
                            onClick = { onMinimizeDraft(snapshot()) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SfIcon("chevron.down", null, size = 13.dp, tint = colors.accent)
                                Text(
                                    text = "Minimize",
                                    style = IosTypography.subheadline,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LocalContentColor.current
                                )
                            }
                        }
                    }
                }
            }
            }

            // Nested sheets hosted INSIDE Compose with `composeBodyBackdrop` so their Liquid Glass reflects Compose (NEVER Inbox!)
            CompositionLocalProvider(
                LocalGlassBackdrop provides composeBodyBackdrop,
                LocalBlurBackdrop provides composeBodyBackdrop
            ) {
                Ios27PhotoPickerSheet(
                    visible = showPhotoPicker,
                    onDismiss = { showPhotoPicker = false },
                    onAttachPhotos = { picked -> attachments.addAll(picked) }
                )

                Ios27DocumentPickerSheet(
                    visible = showDocPicker,
                    onDismiss = { showDocPicker = false },
                    onAttachDocument = { doc -> attachments.add(doc) }
                )

                GlasmioBottomSheet(
                    visible = showDiscardActionSheet,
                    fitContent = true,
                    onDismissRequest = { showDiscardActionSheet = false },
                    title = "Draft"
                ) {
        GlasmioActionSheetContent(
            title = headerTitle,
            message = "Save this draft to continue later or delete it."
        ) {
            GlasmioGroupedList {
                GlasmioListRow(
                    title = "Delete Draft",
                    systemName = "trash",
                    titleColor = colors.destructive,
                    showTopSeparator = false,
                    showDisclosure = false,
                    onClick = {
                        showDiscardActionSheet = false
                        onDismissDiscard()
                    }
                )
                GlasmioListRow(
                    title = "Save Draft",
                    systemName = "doc.text",
                    showDisclosure = false,
                    onClick = {
                        showDiscardActionSheet = false
                        onSaveDraft(snapshot())
                    }
                )
                GlasmioListRow(
                    title = "Cancel",
                    showDisclosure = false,
                    onClick = { showDiscardActionSheet = false }
                )
            }
        }
    }
            }
        }
    }
}

/**
 * Latest Microsoft Outlook Desktop-inspired smooth gliding caret & subtle typing animation (Compose body ONLY!):
 * - Hides the harsh snapping system caret (`Color.Transparent`) when collapsed & focused.
 * - Renders a silky spring-gliding accent caret that smoothly tracks `TextLayoutResult.getCursorRect(selection.end)`
 *   as you type or jump between lines, with a soft breathing idle pulse and crisp micro-stretch on every keystroke!
 */
@Composable
private fun SmoothOutlookComposeEditor(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    textStyle: TextStyle,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val colors = GlasmioTheme.colors
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var focused by remember { mutableStateOf(false) }
    var isActivelyTyping by remember { mutableStateOf(false) }

    val caretX = remember { Animatable(0f) }
    val caretY = remember { Animatable(0f) }
    val caretH = remember { Animatable(with(density) { 21.dp.toPx() }) }
    val keystrokePulse = remember { Animatable(1f) }
    var caretInitialized by remember { mutableStateOf(false) }

    // Smooth Outlook-like idle breathing blink
    val infinite = rememberInfiniteTransition(label = "outlook_caret_breathe")
    val idleBreath by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 0.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 540, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "caret_alpha"
    )

    // Trigger micro-pulse & pause blink while typing
    LaunchedEffect(value.text, value.selection) {
        if (!focused) return@LaunchedEffect
        isActivelyTyping = true
        scope.launch {
            keystrokePulse.snapTo(1.16f)
            keystrokePulse.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 560f))
        }
        delay(550L)
        isActivelyTyping = false
    }

    // Glide the caret smoothly to every new character / line position!
    LaunchedEffect(layoutResult, value.selection, value.text, focused) {
        val lr = layoutResult ?: return@LaunchedEffect
        if (!focused || !value.selection.collapsed) return@LaunchedEffect
        val idx = value.selection.end.coerceIn(0, lr.layoutInput.text.length)
        val rect = runCatching { lr.getCursorRect(idx) }.getOrNull() ?: return@LaunchedEffect
        val targetH = (rect.bottom - rect.top).coerceAtLeast(with(density) { 18.dp.toPx() })
        if (!caretInitialized) {
            caretX.snapTo(rect.left)
            caretY.snapTo(rect.top)
            caretH.snapTo(targetH)
            caretInitialized = true
        } else {
            val glideSpec = spring<Float>(dampingRatio = 0.84f, stiffness = 780f)
            launch { caretX.animateTo(rect.left, glideSpec) }
            launch { caretY.animateTo(rect.top, glideSpec) }
            launch { caretH.animateTo(targetH, glideSpec) }
        }
    }

    val useCustomGlideCaret = focused && value.selection.collapsed && layoutResult != null

    Box(modifier = modifier) {
        if (value.text.isEmpty()) {
            Text(
                text = placeholder,
                style = IosTypography.body,
                color = colors.tertiaryContent
            )
        }
        GlasmioEditableText(
            value = value,
            onValueChange = onValueChange,
            singleLine = false,
            textStyle = textStyle,
            cursorBrush = SolidColor(if (useCustomGlideCaret) Color.Transparent else colors.accent),
            onTextLayout = { layoutResult = it },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 195.dp)
                .onFocusChanged { focused = it.isFocused }
        )

        if (useCustomGlideCaret) {
            val caretAlpha = if (isActivelyTyping) 1f else idleBreath
            Box(
                modifier = Modifier
                    .offset { IntOffset(caretX.value.roundToInt(), caretY.value.roundToInt()) }
                    .width(2.2.dp)
                    .height(with(density) { caretH.value.toDp() })
                    .graphicsLayer {
                        alpha = caretAlpha
                        scaleY = keystrokePulse.value
                    }
                    .clip(CircleShape)
                    .background(colors.accent)
            )
        }
    }
}

@Composable
private fun ComposePillIcon(
    symbol: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = GlasmioTheme.colors
    val tint = if (active) colors.accent else LocalContentColor.current
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (active) colors.accent.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        SfIcon(symbol, null, size = 18.dp, tint = tint)
    }
}

@Composable
private fun FormatToggleChip(
    symbol: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = GlasmioTheme.colors
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(ContinuousRoundedRectangle(10.dp))
            .background(if (active) colors.accent else colors.systemGray5)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        SfIcon(symbol, null, size = 15.dp, tint = if (active) Color.White else colors.content)
    }
}
