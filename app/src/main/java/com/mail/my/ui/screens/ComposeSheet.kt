package com.mail.my.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.mail.my.data.model.AttachmentDraft
import com.mail.my.data.model.DraftSnapshot
import com.mail.my.data.model.MailAccount
import com.mail.my.ui.components.Ios27DocumentPickerSheet
import com.mail.my.ui.components.Ios27PhotoPickerSheet
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.systemGray5
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioSwitchPreference
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdge
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioDatePicker
import io.github.neoruaa.glasmio.ui.GlasmioDatePickerMode
import io.github.neoruaa.glasmio.ui.GlasmioDatePickerStyle
import io.github.neoruaa.glasmio.ui.GlasmioEditableText
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioPopUpButton
import io.github.neoruaa.glasmio.ui.GlasmioSheetCardList
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import io.github.neoruaa.glasmio.ui.GlasmioTextField
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import java.time.LocalDateTime

/**
 * Full Apple Mail iOS 27 Compose Sheet (`4331.jpg`, `4324.jpg`, `4323.jpg`, `4321.jpg`, `4320.jpg`):
 *  - `×` shows native `Delete Draft | Save Draft | Minimize` options when non-empty.
 *  - `From:` account selector via native `GlasmioPopUpButton`.
 *  - `Notify Me` bell icon on Subject row.
 *  - Native `Format (Aa)` toolbar (`B`, `I`, `U`, `S`, text size `- / +`, color swatches, align).
 *  - 3D iOS 27 Photo Picker & 3D iOS 27 Documents Picker sheets (ZERO Android system picker!).
 *  - Native iOS Wheel `GlasmioDatePicker` for `Send Later`.
 */
@Composable
fun ComposeSheet(
    visible: Boolean,
    accounts: List<MailAccount>,
    initialDraft: DraftSnapshot?,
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
    var isBold by remember { mutableStateOf(false) }
    var isItalic by remember { mutableStateOf(false) }
    var isUnderline by remember { mutableStateOf(false) }
    var isStrike by remember { mutableStateOf(false) }
    var bodySizeDelta by remember { mutableIntStateOf(0) }
    var textTint by remember { mutableStateOf(Color.Unspecified) }
    var textAlign by remember { mutableStateOf(TextAlign.Start) }

    var sendLater by remember { mutableStateOf(false) }
    var scheduleAt by remember { mutableStateOf(LocalDateTime.now().plusHours(2).withSecond(0).withNano(0)) }

    var showDiscardDialog by remember { mutableStateOf(false) }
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
                            if (hasContent) showDiscardDialog = true else onDismissDiscard()
                        }
                    ) { SfIcon("xmark", "Close") }
                },
                actions = {
                    GlasmioSheetToolbarButton(
                        enabled = toText.isNotBlank() || subjectText.isNotBlank() || bodyField.text.isNotBlank(),
                        onClick = {
                            onSend(
                                fromAcc?.id ?: accounts.firstOrNull()?.id.orEmpty(),
                                toText.trim(),
                                subjectText.trim().ifBlank { "(No Subject)" },
                                bodyField.text.trim(),
                                attachments.toList(),
                                sendLater
                            )
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(colors.accent),
                            contentAlignment = Alignment.Center
                        ) {
                            SfIcon("arrow.up", "Send", size = 16.dp, tint = Color.White, weight = FontWeight.Bold)
                        }
                    }
                }
            )
        }
    ) {
        val sheetPadding = LocalGlasmioSheetContentPadding.current
        Column(Modifier.fillMaxWidth().weight(1f)) {
            GlasmioSheetCardList(
                modifier = Modifier.fillMaxWidth().weight(1f),
                state = listState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = sheetPadding.calculateTopPadding() + 8.dp,
                    bottom = 12.dp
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

                // Attached Photos & Documents chips (from our 3D iOS 27 Pickers!)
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
                                        .padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    SfIcon(if (att.isImage) "photo" else "doc.text", null, size = 15.dp, tint = colors.accent)
                                    Column {
                                        Text(att.name, style = IosTypography.caption1, fontWeight = FontWeight.SemiBold, color = colors.content, maxLines = 1)
                                        Text(att.sizeLabel, style = IosTypography.caption2, color = colors.secondaryContent)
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

                // Send Later Schedule Section
                if (sendLater) {
                    item(key = "compose_schedule") {
                        GlasmioGroupedList {
                            GlasmioSwitchPreference(
                                title = { Text("Send Later") },
                                icon = { SfIcon("clock.fill", null, tint = colors.accent) },
                                checked = sendLater,
                                onCheckedChange = { sendLater = it },
                                showTopSeparator = false
                            )
                            GlasmioListRow(
                                title = "Schedule",
                                trailing = {
                                    GlasmioDatePicker(
                                        date = scheduleAt,
                                        onDateChange = { scheduleAt = it },
                                        mode = GlasmioDatePickerMode.DateAndTime,
                                        style = GlasmioDatePickerStyle.Compact
                                    )
                                }
                            )
                        }
                    }
                }

                // Message Body with Live Format Styling (`Aa`)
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 210.dp)
                                .padding(16.dp)
                        ) {
                            if (bodyField.text.isEmpty()) {
                                Text("Write your message…", style = IosTypography.body, color = colors.tertiaryContent)
                            }
                            GlasmioEditableText(
                                value = bodyField,
                                onValueChange = { bodyField = it },
                                singleLine = false,
                                textStyle = bodyStyle,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp)
                            )
                        }
                    }
                }
            }

            // Expandable Apple Mail `Format` (`Aa`) Toolbar (`4321.jpg` / `4320.jpg`!)
            AnimatedVisibility(visible = showFormatBar) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.elevatedBackground)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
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

            // Bottom Compose Accessory Bar (`Aa` Format | 3D Photo Picker | 3D Documents Picker | Send Later)
            HorizontalDivider(thickness = 0.5.dp, color = colors.separator)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = sheetPadding.calculateBottomPadding() + 10.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccessoryPill("textformat", showFormatBar) { showFormatBar = !showFormatBar }
                    AccessoryPill("photo.on.rectangle", false) { showPhotoPicker = true }
                    AccessoryPill("paperclip", false) { showDocPicker = true }
                    AccessoryPill("clock", sendLater) { sendLater = !sendLater }
                }
                if (hasContent) {
                    Text(
                        text = "Minimize",
                        style = IosTypography.footnote,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accent,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onMinimizeDraft(snapshot()) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }

    // Native 3D iOS 27 Photo Library Sheet (NO Android System Picker!)
    Ios27PhotoPickerSheet(
        visible = showPhotoPicker,
        onDismiss = { showPhotoPicker = false },
        onAttachPhotos = { picked -> attachments.addAll(picked) }
    )

    // Native 3D iOS 27 Documents / Files Sheet (NO Android System Picker!)
    Ios27DocumentPickerSheet(
        visible = showDocPicker,
        onDismiss = { showDocPicker = false },
        onAttachDocument = { doc -> attachments.add(doc) }
    )

    // Delete Draft / Save Draft Native Alert (`4323.jpg`!)
    GlasmioAlertDialog(
        visible = showDiscardDialog,
        onDismissRequest = { showDiscardDialog = false },
        title = "Discard Draft?",
        message = "Save this draft to continue later or delete it.",
        buttons = listOf(
            GlasmioAlertButtonSpec("Delete Draft", { showDiscardDialog = false; onDismissDiscard() }, GlasmioAlertButtonRole.Destructive),
            GlasmioAlertButtonSpec("Save Draft", { showDiscardDialog = false; onSaveDraft(snapshot()) }, GlasmioAlertButtonRole.Default),
            GlasmioAlertButtonSpec("Cancel", { showDiscardDialog = false }, GlasmioAlertButtonRole.Cancel)
        )
    )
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

@Composable
private fun AccessoryPill(
    symbol: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = GlasmioTheme.colors
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (active) colors.accent.copy(alpha = 0.16f) else colors.systemGray5)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        SfIcon(symbol, null, size = 18.dp, tint = if (active) colors.accent else colors.content)
    }
}
