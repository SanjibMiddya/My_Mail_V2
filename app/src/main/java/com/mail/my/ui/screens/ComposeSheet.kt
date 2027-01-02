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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.kyant.shapes.Capsule
import com.mail.my.data.ai.SmartMailIntelligence
import com.mail.my.data.ai.WritingToolTone
import com.mail.my.data.contacts.EmailSuggestion
import com.mail.my.data.model.AttachmentDraft
import com.mail.my.data.model.DraftSnapshot
import com.mail.my.data.model.MailAccount
import com.mail.my.ui.components.DocumentPreviewRequest
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.systemGray5
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.GlassSurfaceStyle
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.glasmioMenuAnchor
import io.github.neoruaa.glasmio.glass.rememberGlasmioMenuAnchorState
import io.github.neoruaa.glasmio.ui.GlasmioCascadingMenu
import io.github.neoruaa.glasmio.ui.GlasmioCascadingMenuItem
import androidx.compose.foundation.layout.fillMaxSize
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioSwitchPreference
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdge
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioCalendarView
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
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

enum class ComposeFontChoice(val label: String, val family: FontFamily) {
    DEFAULT("SF Pro", FontFamily.Default),
    SERIF("Serif", FontFamily.Serif),
    MONO("Mono", FontFamily.Monospace),
    SANS("Sans", FontFamily.SansSerif),
    CURSIVE("Cursive", FontFamily.Cursive)
}

enum class ComposeAttachmentAction(val label: String, val sfSymbol: String) {
    PHOTOS("Photos", "photo.on.rectangle"),
    TAKE_PHOTO("Take a photo", "camera"),
    VIDEO("Video", "video"),
    RECORD_VIDEO("Record video", "video.fill"),
    DOCUMENTS("Documents", "doc.text")
}

private enum class RecipientSlot { NONE, TO, CC, BCC }

/**
 * Complete Apple Mail iOS 27 Compose Sheet (Build 2.6 Final UI Lock):
 *  - From, To, expandable CC & BCC with blue recipient chips + animated Email Autocomplete Menu (manual entry supported!).
 *  - Outlook Desktop smooth gliding cursor on ALL fields (`To`, `Cc`, `Bcc`, `Subject`, AND `Body`).
 *  - Subject row hosts BOTH Send Later timer clock (turns blue when active) & Notify Me bell!
 *  - Floating Liquid Glass utility pill: `[ AI Writing (Subject+Body redraft!) | Aa (Font + B/I/U/S + Size + Color + Align) | Paperclip Menu ]`
 *    with bouncy iOS spring animations + right-edge fade blur!
 *  - Nested Pickers & Discard Sheet hoisted to MainActivity root -> ZERO cross-dialog reflection glitch!
 */
@Composable
fun ComposeSheet(
    visible: Boolean,
    accounts: List<MailAccount>,
    emailSuggestions: List<EmailSuggestion>,
    initialDraft: DraftSnapshot?,
    externalAttachments: List<AttachmentDraft>,
    onRemoveAttachment: (String) -> Unit,
    onRequestAttachmentAction: (ComposeAttachmentAction) -> Unit,
    onPreviewAttachment: (DocumentPreviewRequest) -> Unit,
    onRequestDiscard: (DraftSnapshot) -> Unit,
    onDismissEmpty: () -> Unit,
    onMinimizeDraft: (DraftSnapshot) -> Unit,
    onSend: (
        fromAccountId: String,
        to: String,
        cc: String,
        bcc: String,
        subject: String,
        body: String,
        attachments: List<AttachmentDraft>,
        scheduled: Boolean
    ) -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()

    var fromAcc by remember { mutableStateOf(accounts.firstOrNull()) }
    val toChips = remember { mutableStateListOf<String>() }
    val ccChips = remember { mutableStateListOf<String>() }
    val bccChips = remember { mutableStateListOf<String>() }

    var toInput by remember { mutableStateOf(TextFieldValue("")) }
    var ccInput by remember { mutableStateOf(TextFieldValue("")) }
    var bccInput by remember { mutableStateOf(TextFieldValue("")) }
    var ccBccExpanded by remember { mutableStateOf(false) }
    var activeRecipientSlot by remember { mutableStateOf(RecipientSlot.NONE) }

    var subjectField by remember { mutableStateOf(TextFieldValue("")) }
    var bodyField by remember { mutableStateOf(TextFieldValue("")) }

    var notifyMe by remember { mutableStateOf(false) }
    var sendLater by remember { mutableStateOf(false) }
    var expandedSchedulePicker by remember { mutableIntStateOf(0) } // 0=none, 1=date, 2=time
    var scheduleAt by remember { mutableStateOf(LocalDateTime.now().plusHours(2).withSecond(0).withNano(0)) }

    var showAiWritingBar by remember { mutableStateOf(false) }
    var showFormatBar by remember { mutableStateOf(false) }
    var showAttachMenu by remember { mutableStateOf(false) }
    val attachMenuAnchor = rememberGlasmioMenuAnchorState()

    var selectedFont by remember { mutableStateOf(ComposeFontChoice.DEFAULT) }
    var isBold by remember { mutableStateOf(false) }
    var isItalic by remember { mutableStateOf(false) }
    var isUnderline by remember { mutableStateOf(false) }
    var isStrike by remember { mutableStateOf(false) }
    var bodySizeDelta by remember { mutableIntStateOf(0) }
    var textTint by remember { mutableStateOf(Color.Unspecified) }
    var textAlign by remember { mutableStateOf(TextAlign.Start) }

    LaunchedEffect(visible, initialDraft) {
        if (visible) {
            fromAcc = accounts.firstOrNull { it.id == initialDraft?.fromAccountId } ?: accounts.firstOrNull()
            toChips.clear()
            initialDraft?.to?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.let { toChips.addAll(it) }
            ccChips.clear()
            initialDraft?.cc?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.let { ccChips.addAll(it) }
            bccChips.clear()
            initialDraft?.bcc?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.let { bccChips.addAll(it) }
            toInput = TextFieldValue("")
            ccInput = TextFieldValue("")
            bccInput = TextFieldValue("")
            ccBccExpanded = ccChips.isNotEmpty() || bccChips.isNotEmpty()
            activeRecipientSlot = RecipientSlot.NONE

            val initSubj = initialDraft?.subject.orEmpty()
            val initBody = initialDraft?.body.orEmpty()
            subjectField = TextFieldValue(initSubj, TextRange(initSubj.length))
            bodyField = TextFieldValue(initBody, TextRange(initBody.length))

            showFormatBar = false
            showAiWritingBar = false
            showAttachMenu = false
            expandedSchedulePicker = 0
            sendLater = false
            notifyMe = false
            selectedFont = ComposeFontChoice.DEFAULT
            scheduleAt = LocalDateTime.now().plusHours(2).withSecond(0).withNano(0)
        }
    }

    fun joinedRecipients(chips: List<String>, input: String): String =
        (chips + listOf(input.trim()).filter { it.isNotBlank() }).distinct().joinToString(", ")

    val resolvedTo = joinedRecipients(toChips, toInput.text)
    val resolvedCc = joinedRecipients(ccChips, ccInput.text)
    val resolvedBcc = joinedRecipients(bccChips, bccInput.text)

    val hasContent = resolvedTo.isNotBlank() ||
        resolvedCc.isNotBlank() ||
        resolvedBcc.isNotBlank() ||
        subjectField.text.isNotBlank() ||
        bodyField.text.isNotBlank() ||
        externalAttachments.isNotEmpty()

    val buildSnapshot = {
        DraftSnapshot(
            id = initialDraft?.id ?: "draft_${System.currentTimeMillis()}",
            fromAccountId = fromAcc?.id ?: accounts.firstOrNull()?.id.orEmpty(),
            to = resolvedTo,
            cc = resolvedCc,
            bcc = resolvedBcc,
            subject = subjectField.text.trim(),
            body = bodyField.text,
            attachments = externalAttachments.toList()
        )
    }

    val activeQuery = when (activeRecipientSlot) {
        RecipientSlot.TO -> toInput.text.trim()
        RecipientSlot.CC -> ccInput.text.trim()
        RecipientSlot.BCC -> bccInput.text.trim()
        RecipientSlot.NONE -> ""
    }
    val matchingSuggestions = remember(emailSuggestions, activeQuery, activeRecipientSlot, toChips.size, ccChips.size, bccChips.size) {
        if (activeRecipientSlot == RecipientSlot.NONE || activeQuery.isEmpty()) emptyList()
        else {
            val q = activeQuery.lowercase()
            val alreadyIn = when (activeRecipientSlot) {
                RecipientSlot.TO -> toChips.map { it.lowercase() }.toSet()
                RecipientSlot.CC -> ccChips.map { it.lowercase() }.toSet()
                RecipientSlot.BCC -> bccChips.map { it.lowercase() }.toSet()
                RecipientSlot.NONE -> emptySet()
            }
            emailSuggestions.filter { s ->
                s.email.lowercase() !in alreadyIn &&
                    (s.name.lowercase().contains(q) || s.email.lowercase().contains(q))
            }.take(5)
        }
    }

    fun commitRecipientChip(slot: RecipientSlot, value: String) {
        val clean = value.trim().trimEnd(',', ';')
        if (clean.isBlank()) return
        when (slot) {
            RecipientSlot.TO -> {
                if (toChips.none { it.equals(clean, ignoreCase = true) }) toChips.add(clean)
                toInput = TextFieldValue("")
            }
            RecipientSlot.CC -> {
                if (ccChips.none { it.equals(clean, ignoreCase = true) }) ccChips.add(clean)
                ccInput = TextFieldValue("")
            }
            RecipientSlot.BCC -> {
                if (bccChips.none { it.equals(clean, ignoreCase = true) }) bccChips.add(clean)
                bccInput = TextFieldValue("")
            }
            RecipientSlot.NONE -> Unit
        }
    }

    val headerTitle = subjectField.text.trim().ifBlank { "New Message" }

    // Reusable bouncy iOS panel animation matching Glasmio's spring feel (Flaw #7!)
    val panelEnter = fadeIn(tween(180)) +
        scaleIn(
            initialScale = 0.88f,
            transformOrigin = TransformOrigin(0.18f, 1f),
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f)
        ) +
        expandVertically(
            expandFrom = Alignment.Bottom,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f)
        )
    val panelExit = fadeOut(tween(130)) +
        scaleOut(targetScale = 0.90f, transformOrigin = TransformOrigin(0.18f, 1f)) +
        shrinkVertically(shrinkTowards = Alignment.Bottom)

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = {
            if (hasContent) onMinimizeDraft(buildSnapshot()) else onDismissEmpty()
        },
        title = headerTitle,
        topBarBlurProgress = rememberGlasmioHeaderScrollEdge(listState, distance = 8.dp),
        topBar = {
            GlasmioSheetTopToolbar(
                title = headerTitle,
                navigation = {
                    GlasmioSheetToolbarButton(
                        onClick = {
                            if (hasContent) onRequestDiscard(buildSnapshot()) else onDismissEmpty()
                        }
                    ) { SfIcon("xmark", "Close") }
                },
                actions = {
                    GlasmioIconButton(
                        onClick = {
                            onSend(
                                fromAcc?.id ?: accounts.firstOrNull()?.id.orEmpty(),
                                resolvedTo,
                                resolvedCc,
                                resolvedBcc,
                                subjectField.text.trim().ifBlank { "(No Subject)" },
                                bodyField.text.trim(),
                                externalAttachments.toList(),
                                sendLater
                            )
                        },
                        enabled = resolvedTo.isNotBlank() || subjectField.text.isNotBlank() || bodyField.text.isNotBlank(),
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
        val anyPanelOpen = showFormatBar || showAiWritingBar || showAttachMenu

        Box(Modifier.fillMaxWidth().weight(1f)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(sheetSurfaceBg)
                    .layerBackdrop(composeBodyBackdrop)
                    .trackBackdropPosition(composeBodyBackdrop)
            ) {
                // Provide composeBodyBackdrop INSIDE sheet body so `From` GlasmioPopUpButton samples Compose, NEVER Inbox!
                CompositionLocalProvider(
                    LocalGlassBackdrop provides composeBodyBackdrop,
                    LocalBlurBackdrop provides composeBodyBackdrop
                ) {
                GlasmioSheetCardList(
                    modifier = Modifier.fillMaxWidth(),
                    state = listState,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = sheetPadding.calculateTopPadding() + 8.dp,
                        bottom = sheetPadding.calculateBottomPadding() + (if (anyPanelOpen) 235.dp else 96.dp)
                    )
                ) {
                    // 1. Headers: From, To, Expandable CC/BCC, Autocomplete Suggestions, Subject + Timer + Notify Bell!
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

                            // To Field with Outlook Smooth Gliding Cursor + Blue Chips + Manual Entry!
                            RecipientFieldRow(
                                label = "To:",
                                chips = toChips,
                                value = toInput,
                                placeholder = "recipient@example.com",
                                showTopSeparator = accounts.size > 1,
                                onValueChange = { next ->
                                    if (next.text.endsWith(",") || next.text.endsWith(";") || next.text.endsWith("\n")) {
                                        commitRecipientChip(RecipientSlot.TO, next.text)
                                    } else {
                                        toInput = next
                                    }
                                },
                                onCommit = { commitRecipientChip(RecipientSlot.TO, toInput.text) },
                                onRemoveChip = { toChips.remove(it) },
                                onFocusChanged = { focused ->
                                    if (focused) activeRecipientSlot = RecipientSlot.TO
                                    else if (activeRecipientSlot == RecipientSlot.TO) activeRecipientSlot = RecipientSlot.NONE
                                }
                            )

                            // Collapsed Cc/Bcc or Expanded Cc + Bcc rows (Feature #9!)
                            if (!ccBccExpanded) {
                                HorizontalDivider(Modifier.padding(start = 14.dp), thickness = 0.5.dp, color = colors.separator)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) { ccBccExpanded = true }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Cc/Bcc:",
                                        style = IosTypography.subheadline,
                                        color = colors.secondaryContent
                                    )
                                }
                            } else {
                                RecipientFieldRow(
                                    label = "Cc:",
                                    chips = ccChips,
                                    value = ccInput,
                                    placeholder = "Add Cc",
                                    showTopSeparator = true,
                                    onValueChange = { next ->
                                        if (next.text.endsWith(",") || next.text.endsWith(";") || next.text.endsWith("\n")) {
                                            commitRecipientChip(RecipientSlot.CC, next.text)
                                        } else {
                                            ccInput = next
                                        }
                                    },
                                    onCommit = { commitRecipientChip(RecipientSlot.CC, ccInput.text) },
                                    onRemoveChip = { ccChips.remove(it) },
                                    onFocusChanged = { focused ->
                                        if (focused) activeRecipientSlot = RecipientSlot.CC
                                        else if (activeRecipientSlot == RecipientSlot.CC) activeRecipientSlot = RecipientSlot.NONE
                                    }
                                )
                                RecipientFieldRow(
                                    label = "Bcc:",
                                    chips = bccChips,
                                    value = bccInput,
                                    placeholder = "Add Bcc",
                                    showTopSeparator = true,
                                    onValueChange = { next ->
                                        if (next.text.endsWith(",") || next.text.endsWith(";") || next.text.endsWith("\n")) {
                                            commitRecipientChip(RecipientSlot.BCC, next.text)
                                        } else {
                                            bccInput = next
                                        }
                                    },
                                    onCommit = { commitRecipientChip(RecipientSlot.BCC, bccInput.text) },
                                    onRemoveChip = { bccChips.remove(it) },
                                    onFocusChanged = { focused ->
                                        if (focused) activeRecipientSlot = RecipientSlot.BCC
                                        else if (activeRecipientSlot == RecipientSlot.BCC) activeRecipientSlot = RecipientSlot.NONE
                                    }
                                )
                            }

                            // Animated Autocomplete Suggestion Menu for To / CC / BCC (Feature #10!)
                            AnimatedVisibility(
                                visible = activeRecipientSlot != RecipientSlot.NONE && activeQuery.isNotEmpty(),
                                enter = fadeIn(tween(150)) + expandVertically(spring(dampingRatio = 0.84f, stiffness = 460f)),
                                exit = fadeOut(tween(110)) + shrinkVertically()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(colors.accent.copy(alpha = if (colors.isDark) 0.08f else 0.05f))
                                ) {
                                    HorizontalDivider(thickness = 0.5.dp, color = colors.separator)
                                    matchingSuggestions.forEachIndexed { idx, suggestion ->
                                        if (idx > 0) {
                                            HorizontalDivider(Modifier.padding(start = 52.dp), thickness = 0.5.dp, color = colors.separator)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { commitRecipientChip(activeRecipientSlot, suggestion.email) }
                                                .padding(horizontal = 14.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.accent.copy(alpha = 0.20f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = suggestion.name.take(1).uppercase(),
                                                    style = IosTypography.caption1,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.accent
                                                )
                                            }
                                            Column(Modifier.weight(1f)) {
                                                Text(suggestion.name, style = IosTypography.subheadline, fontWeight = FontWeight.SemiBold, color = colors.content, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(suggestion.email, style = IosTypography.caption1, color = colors.secondaryContent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                    // Always allow accepting manual email even if not in existing data!
                                    if (matchingSuggestions.none { it.email.equals(activeQuery, ignoreCase = true) }) {
                                        if (matchingSuggestions.isNotEmpty()) {
                                            HorizontalDivider(Modifier.padding(start = 14.dp), thickness = 0.5.dp, color = colors.separator)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { commitRecipientChip(activeRecipientSlot, activeQuery) }
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            SfIcon("plus.circle.fill", null, size = 16.dp, tint = colors.accent)
                                            Text(
                                                text = "Use \"$activeQuery\"",
                                                style = IosTypography.subheadline,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.accent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            // Subject Row with Outlook Smooth Gliding Cursor + Timer Clock + Notify Bell (Feature #8 & #11!)
                            HorizontalDivider(Modifier.padding(start = 14.dp), thickness = 0.5.dp, color = colors.separator)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Subject:", style = IosTypography.subheadline, color = colors.secondaryContent)
                                SmoothOutlookTextField(
                                    value = subjectField,
                                    onValueChange = { subjectField = it },
                                    textStyle = IosTypography.body.copy(color = colors.content),
                                    placeholder = "Add a subject",
                                    singleLine = true,
                                    imeAction = ImeAction.Next,
                                    modifier = Modifier.weight(1f)
                                )
                                // Send Later Timer moved right next to Notify Me bell (turns blue when active — Feature #8!)
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            sendLater = !sendLater
                                            if (!sendLater) expandedSchedulePicker = 0
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    SfIcon(
                                        systemName = if (sendLater) "clock.fill" else "clock",
                                        contentDescription = "Send Later Timer",
                                        size = 16.dp,
                                        tint = if (sendLater) colors.accent else colors.tertiaryContent
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) { notifyMe = !notifyMe },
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

                    // 2. Attachments Strip (Tap any chip -> 3D Quick Look Document Viewer with prominent blue Tick!)
                    if (externalAttachments.isNotEmpty()) {
                        item(key = "compose_attachments") {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                externalAttachments.forEach { att ->
                                    Row(
                                        modifier = Modifier
                                            .clip(ContinuousRoundedRectangle(14.dp))
                                            .background(colors.elevatedBackground)
                                            .border(0.75.dp, colors.separator, ContinuousRoundedRectangle(14.dp))
                                            .clickable {
                                                onPreviewAttachment(
                                                    DocumentPreviewRequest(att.name, att.sizeLabel, att.uriString, isOwnAttachment = true)
                                                )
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
                                            modifier = Modifier.clickable { onRemoveAttachment(att.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Inline Send Later Schedule Card (Fixed-height Calendar + Compact Inline Wheel)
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
                                                Text(dateLabel, style = IosTypography.subheadline, fontWeight = FontWeight.Medium, color = if (expandedSchedulePicker == 1) colors.accent else colors.content)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(ContinuousRoundedRectangle(10.dp))
                                                    .background(if (expandedSchedulePicker == 2) colors.accent.copy(alpha = 0.20f) else colors.systemGray5)
                                                    .clickable { expandedSchedulePicker = if (expandedSchedulePicker == 2) 0 else 2 }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(timeLabel, style = IosTypography.subheadline, fontWeight = FontWeight.Medium, color = if (expandedSchedulePicker == 2) colors.accent else colors.content)
                                            }
                                        }
                                    }
                                )
                                AnimatedVisibility(visible = expandedSchedulePicker == 1) {
                                    Box(Modifier.fillMaxWidth().heightIn(min = 342.dp)) {
                                        GlasmioCalendarView(
                                            date = scheduleAt.toLocalDate(),
                                            onDateChange = { newDate -> scheduleAt = newDate.atTime(scheduleAt.toLocalTime()) },
                                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                                        )
                                    }
                                }
                                AnimatedVisibility(visible = expandedSchedulePicker == 2) {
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

                    // 4. Compose Body with Outlook Smooth Gliding Cursor + Live Font & Formatting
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
                            fontFamily = selectedFont.family,
                            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                            fontStyle = if (isItalic) FontStyle.Italic else FontStyle.Normal,
                            textDecoration = decoration,
                            fontSize = (17 + bodySizeDelta).coerceIn(13, 24).sp,
                            textAlign = textAlign
                        )

                        GlasmioGroupedList {
                            SmoothOutlookTextField(
                                value = bodyField,
                                onValueChange = { bodyField = it },
                                textStyle = bodyStyle,
                                placeholder = "Write your message…",
                                singleLine = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 230.dp)
                                    .padding(16.dp)
                            )
                        }
                    }
                }
                }
            }

            // Tap ANYWHERE outside AI Writing or Format (`Aa`) menu to dismiss immediately!
            if (showAiWritingBar || showFormatBar) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            showAiWritingBar = false
                            showFormatBar = false
                        }
                )
            }

            // 5. Floating Liquid Glass Panels + Utility Pill (Glasmio Native SDF Menus + Outside-Tap Dismiss + Uniform 21.dp Icons!)
            CompositionLocalProvider(
                LocalGlassBackdrop provides composeBodyBackdrop,
                LocalBlurBackdrop provides composeBodyBackdrop
            ) {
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
                    // A) AI Writing Tools Panel (Subject+Body Redraft + Right-Edge Smooth Fade Mask!)
                    AnimatedVisibility(visible = showAiWritingBar, enter = panelEnter, exit = panelExit) {
                        GlassSurface(
                            backdrop = composeBodyBackdrop,
                            shape = ContinuousRoundedRectangle(22.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SfIcon("wand.and.stars", null, size = 15.dp, tint = Color(0xFFBF5AF2))
                                    Text("AI Writing Tools", style = IosTypography.subheadline, fontWeight = FontWeight.SemiBold, color = LocalContentColor.current)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalFadeEdges()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    WritingToolTone.entries.forEach { tone ->
                                        val isRedraftAll = tone == WritingToolTone.REDRAFT_ALL
                                        Row(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (isRedraftAll) colors.accent else colors.accent.copy(alpha = 0.16f))
                                                .clickable {
                                                    val res = SmartMailIntelligence.applyFullRedraft(subjectField.text, bodyField.text, tone)
                                                    subjectField = TextFieldValue(res.subject, TextRange(res.subject.length))
                                                    bodyField = TextFieldValue(res.body, TextRange(res.body.length))
                                                    showAiWritingBar = false
                                                }
                                                .padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            SfIcon(tone.sfSymbol, null, size = 13.dp, tint = if (isRedraftAll) Color.White else colors.accent)
                                            Text(tone.label, style = IosTypography.footnote, fontWeight = FontWeight.SemiBold, color = if (isRedraftAll) Color.White else colors.accent)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // B) Format (`Aa`) Panel with Font Family Selector (`4320.jpg` — Flaw #8!) + B/I/U/S + Size + Swatches + Align!
                    AnimatedVisibility(visible = showFormatBar, enter = panelEnter, exit = panelExit) {
                        GlassSurface(
                            backdrop = composeBodyBackdrop,
                            shape = ContinuousRoundedRectangle(22.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Font Selector Row with smooth horizontal fade edges!
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalFadeEdges()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ComposeFontChoice.entries.forEach { fontChoice ->
                                        val active = selectedFont == fontChoice
                                        Box(
                                            modifier = Modifier
                                                .clip(ContinuousRoundedRectangle(10.dp))
                                                .background(if (active) colors.accent else colors.systemGray5)
                                                .clickable { selectedFont = fontChoice }
                                                .padding(horizontal = 11.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = fontChoice.label,
                                                style = IosTypography.footnote.copy(fontFamily = fontChoice.family),
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (active) Color.White else colors.content
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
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
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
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

                    // D) Compact iOS 27 Floating Liquid Glass Utility Pill (`AI | Aa | Paperclip`) + Minimize Pill
                    // Exact Apple HIG height (`GlasmioTheme.dimensions.iconButtonSize`) & uniform 21.dp icons!
                    val pillH = GlasmioTheme.dimensions.iconButtonSize
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        GlassSurface(
                            backdrop = composeBodyBackdrop,
                            shape = Capsule(),
                            nativeNavigationFlex = true,
                            modifier = Modifier.height(pillH)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                ComposePillIcon("wand.and.stars", showAiWritingBar) {
                                    val next = !showAiWritingBar
                                    showAiWritingBar = next
                                    if (next) { showFormatBar = false; showAttachMenu = false }
                                }
                                ComposePillIcon("textformat", showFormatBar) {
                                    val next = !showFormatBar
                                    showFormatBar = next
                                    if (next) { showAiWritingBar = false; showAttachMenu = false }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .glasmioMenuAnchor(attachMenuAnchor, onOpenMenu = {
                                            showAiWritingBar = false
                                            showFormatBar = false
                                            showAttachMenu = true
                                        })
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            showAiWritingBar = false
                                            showFormatBar = false
                                            showAttachMenu = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    SfIcon(
                                        systemName = "paperclip",
                                        contentDescription = "Attach",
                                        size = 21.dp,
                                        tint = if (showAttachMenu) colors.accent else LocalContentColor.current
                                    )
                                }
                            }
                        }

                        if (hasContent) {
                            GlassSurface(
                                backdrop = composeBodyBackdrop,
                                shape = Capsule(),
                                nativeNavigationFlex = true,
                                onClick = { onMinimizeDraft(buildSnapshot()) },
                                modifier = Modifier.height(pillH)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SfIcon("chevron.down", null, size = 13.dp, tint = colors.accent)
                                    Text("Minimize", style = IosTypography.subheadline, fontWeight = FontWeight.SemiBold, color = LocalContentColor.current)
                                }
                            }
                        }
                    }
                }

                // Authentic Glasmio C++ SDF Morphing Menu for Paperclip (Reflects Compose, auto tap-outside dismiss!)
                if (showAttachMenu) {
                    GlasmioCascadingMenu(
                        anchorBounds = attachMenuAnchor.bounds,
                        menuAnchorState = attachMenuAnchor,
                        title = "Attach",
                        expandedDescription = "Attachment options",
                        collapsedDescription = "Close",
                        onDismiss = { showAttachMenu = false },
                        items = ComposeAttachmentAction.entries.map { action ->
                            GlasmioCascadingMenuItem(
                                title = action.label,
                                systemName = action.sfSymbol,
                                onClick = { onRequestAttachmentAction(action) }
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecipientFieldRow(
    label: String,
    chips: List<String>,
    value: TextFieldValue,
    placeholder: String,
    showTopSeparator: Boolean,
    onValueChange: (TextFieldValue) -> Unit,
    onCommit: () -> Unit,
    onRemoveChip: (String) -> Unit,
    onFocusChanged: (Boolean) -> Unit
) {
    val colors = GlasmioTheme.colors
    if (showTopSeparator) {
        HorizontalDivider(Modifier.padding(start = 14.dp), thickness = 0.5.dp, color = colors.separator)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (chips.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, style = IosTypography.subheadline, color = colors.secondaryContent)
                chips.forEach { email ->
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(email, style = IosTypography.footnote, fontWeight = FontWeight.Medium, color = colors.accent, maxLines = 1)
                        SfIcon(
                            systemName = "xmark",
                            contentDescription = "Remove",
                            size = 10.dp,
                            tint = colors.accent,
                            modifier = Modifier.clickable { onRemoveChip(email) }
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (chips.isEmpty()) {
                Text(label, style = IosTypography.subheadline, color = colors.secondaryContent)
            }
            SmoothOutlookTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = IosTypography.body.copy(color = colors.content),
                placeholder = if (chips.isEmpty()) placeholder else "Add another…",
                singleLine = true,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done,
                onImeAction = onCommit,
                onFocusChangeCallback = onFocusChanged,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Reusable Microsoft Outlook Desktop-inspired smooth gliding cursor field used across ALL Compose areas:
 * `To`, `Cc`, `Bcc`, `Subject`, AND `Body`!
 */
@Composable
private fun SmoothOutlookTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    textStyle: TextStyle,
    placeholder: String,
    singleLine: Boolean,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
    onFocusChangeCallback: ((Boolean) -> Unit)? = null
) {
    val colors = GlasmioTheme.colors
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var focused by remember { mutableStateOf(false) }
    var isActivelyTyping by remember { mutableStateOf(false) }

    val caretX = remember { Animatable(0f) }
    val caretY = remember { Animatable(0f) }
    val caretH = remember { Animatable(with(density) { 20.dp.toPx() }) }
    val keystrokePulse = remember { Animatable(1f) }
    var caretInitialized by remember { mutableStateOf(false) }

    val infinite = rememberInfiniteTransition(label = "outlook_caret_breathe")
    val idleBreath by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 0.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 540, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "caret_alpha"
    )

    LaunchedEffect(value.text, value.selection) {
        if (!focused) return@LaunchedEffect
        isActivelyTyping = true
        scope.launch {
            keystrokePulse.snapTo(1.15f)
            keystrokePulse.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 560f))
        }
        delay(550L)
        isActivelyTyping = false
    }

    LaunchedEffect(layoutResult, value.selection, value.text, focused) {
        val lr = layoutResult ?: return@LaunchedEffect
        if (!focused || !value.selection.collapsed) return@LaunchedEffect
        val idx = value.selection.end.coerceIn(0, lr.layoutInput.text.length)
        val rect = runCatching { lr.getCursorRect(idx) }.getOrNull() ?: return@LaunchedEffect
        val targetH = (rect.bottom - rect.top).coerceAtLeast(with(density) { 17.dp.toPx() })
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
            Text(text = placeholder, style = IosTypography.body, color = colors.tertiaryContent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        GlasmioEditableText(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = textStyle,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(
                onDone = { onImeAction?.invoke() },
                onNext = { onImeAction?.invoke() }
            ),
            cursorBrush = SolidColor(if (useCustomGlideCaret) Color.Transparent else colors.accent),
            onTextLayout = { layoutResult = it },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (!singleLine) Modifier.heightIn(min = 195.dp) else Modifier)
                .onFocusChanged { st ->
                    focused = st.isFocused
                    onFocusChangeCallback?.invoke(st.isFocused)
                }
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

/** Smooth soft horizontal fade on both edges so scrollable AI chips / Fonts never clip sharply! */
private fun Modifier.horizontalFadeEdges(): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to Color.Transparent,
                    0.04f to Color.Black,
                    0.90f to Color.Black,
                    1.00f to Color.Transparent
                )
            ),
            blendMode = BlendMode.DstIn
        )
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
            .size(40.dp)
            .clip(CircleShape)
            .background(if (active) colors.accent.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        SfIcon(symbol, null, size = 21.dp, tint = tint)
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
