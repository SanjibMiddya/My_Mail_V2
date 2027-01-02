package com.mail.my.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import androidx.compose.runtime.rememberCoroutineScope
import com.mail.my.data.model.MailAccount
import com.mail.my.data.sync.ImapSmtpMailEngine
import io.github.neoruaa.glasmio.ui.GlasmioActivityIndicator
import kotlinx.coroutines.launch
import com.mail.my.data.model.MailCategory
import com.mail.my.data.model.MailFilterConfig
import com.mail.my.data.model.MailItem
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.systemGray5
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.render.backdrops.emptyBackdrop
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceEntry
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle
import io.github.neoruaa.glasmio.preference.GlasmioSwitchPreference
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdge
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioCalendarView
import io.github.neoruaa.glasmio.ui.GlasmioDatePicker
import io.github.neoruaa.glasmio.ui.GlasmioDatePickerMode
import io.github.neoruaa.glasmio.ui.GlasmioDatePickerStyle
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioGroupedTableFooter
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioPopUpButton
import io.github.neoruaa.glasmio.ui.GlasmioSheetButton
import io.github.neoruaa.glasmio.ui.GlasmioSheetCardList
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import io.github.neoruaa.glasmio.ui.GlasmioTextField
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import io.github.neoruaa.glasmio.ui.GlasmioActionSheetContent
import io.github.neoruaa.glasmio.ui.rememberGlasmioSheetState
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 1. Filters Sheet (`4330.jpg` / `4325.jpg`): Include, Addressed, Attachments/VIP/Today switches
 */
@Composable
fun FiltersSheet(
    visible: Boolean,
    config: MailFilterConfig,
    onApply: (MailFilterConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()
    var draft by remember { mutableStateOf(config) }

    LaunchedEffect(visible, config) {
        if (visible) draft = config
    }

    val filtersSheetState = rememberGlasmioSheetState(skipPartiallyExpanded = false, mediumHeight = 440.dp)
    GlasmioBottomSheet(
        visible = visible,
        skipPartiallyExpanded = false,
        sheetState = filtersSheetState,
        onDismissRequest = onDismiss,
        title = "Filters",
        topBarBlurProgress = rememberGlasmioHeaderScrollEdge(listState, 8.dp),
        topBar = {
            GlasmioSheetTopToolbar(
                title = "Filters",
                navigation = {
                    if (draft.isActive) {
                        GlasmioSheetButton(onClick = { draft = MailFilterConfig() }) {
                            Text("Reset", color = colors.destructive)
                        }
                    }
                },
                actions = {
                    GlasmioSheetToolbarButton(
                        onClick = {
                            onApply(draft)
                            onDismiss()
                        }
                    ) {
                        SfIcon("checkmark", "Apply Filters", tint = colors.accent)
                    }
                }
            )
        }
    ) {
        val sp = LocalGlasmioSheetContentPadding.current
        SheetScopedGlassHost(Modifier.fillMaxWidth().weight(1f)) { _ ->
            GlasmioSheetCardList(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(16.dp, sp.calculateTopPadding() + 8.dp, 16.dp, sp.calculateBottomPadding() + 24.dp)
            ) {
                item {
                    GlasmioPreferenceGroupTitle("Include")
                    GlasmioGroupedList {
                        GlasmioListRow(
                            title = "Unread",
                            systemName = "envelope.badge",
                            showTopSeparator = false,
                            onClick = { draft = draft.copy(unreadOnly = !draft.unreadOnly) },
                            trailing = {
                                if (draft.unreadOnly) SfIcon("checkmark", null, size = 16.dp, tint = colors.accent)
                            }
                        )
                        GlasmioListRow(
                            title = "Flagged",
                            systemName = "flag.fill",
                            onClick = { draft = draft.copy(flaggedOnly = !draft.flaggedOnly) },
                            trailing = {
                                if (draft.flaggedOnly) SfIcon("checkmark", null, size = 16.dp, tint = colors.accent)
                            }
                        )
                    }
                }
                item {
                    GlasmioPreferenceGroupTitle("Addressed")
                    GlasmioGroupedList {
                        GlasmioListRow(
                            title = "To: Me",
                            systemName = "person",
                            showTopSeparator = false,
                            onClick = { draft = draft.copy(toMeOnly = !draft.toMeOnly) },
                            trailing = {
                                if (draft.toMeOnly) SfIcon("checkmark", null, size = 16.dp, tint = colors.accent)
                            }
                        )
                        GlasmioListRow(
                            title = "Cc: Me",
                            systemName = "person.2",
                            onClick = { draft = draft.copy(ccMeOnly = !draft.ccMeOnly) },
                            trailing = {
                                if (draft.ccMeOnly) SfIcon("checkmark", null, size = 16.dp, tint = colors.accent)
                            }
                        )
                    }
                }
                item {
                    GlasmioGroupedList {
                        GlasmioSwitchPreference(
                            title = { Text("Only Mail with Attachments") },
                            icon = { SfIcon("paperclip", null, tint = colors.accent) },
                            checked = draft.attachmentsOnly,
                            onCheckedChange = { draft = draft.copy(attachmentsOnly = it) },
                            showTopSeparator = false
                        )
                        GlasmioSwitchPreference(
                            title = { Text("Only from VIP") },
                            icon = { SfIcon("star.fill", null, tint = Color(0xFFFF9500)) },
                            checked = draft.vipOnly,
                            onCheckedChange = { draft = draft.copy(vipOnly = it) }
                        )
                        GlasmioSwitchPreference(
                            title = { Text("Only Mail Sent Today") },
                            icon = { SfIcon("calendar", null, tint = colors.accent) },
                            checked = draft.todayOnly,
                            onCheckedChange = { draft = draft.copy(todayOnly = it) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * 2. Remind Me Sheet (`4330.jpg` / `4333.jpg`): Inline `GlasmioCalendarView` + Time Wheel + Remove Reminder
 */
@Composable
fun RemindMeSheet(
    visible: Boolean,
    hasExistingReminder: Boolean,
    onSaveReminder: (String) -> Unit,
    onRemoveReminder: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()
    var pickedDate by remember { mutableStateOf(LocalDate.now()) }
    var timeEnabled by remember { mutableStateOf(true) }
    var pickedDateTime by remember { mutableStateOf(LocalDateTime.now().plusHours(1).withSecond(0).withNano(0)) }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        title = "Remind Me",
        topBarBlurProgress = rememberGlasmioHeaderScrollEdge(listState, 8.dp),
        topBar = {
            GlasmioSheetTopToolbar(
                title = "Remind Me",
                navigation = {
                    GlasmioSheetToolbarButton(onClick = onDismiss) { SfIcon("xmark", "Cancel") }
                },
                actions = {
                    GlasmioSheetToolbarButton(
                        onClick = {
                            val dFmt = pickedDate.format(DateTimeFormatter.ofPattern("MMM d"))
                            val tFmt = pickedDateTime.format(DateTimeFormatter.ofPattern("h:mm a"))
                            val label = if (timeEnabled) "$dFmt · $tFmt" else dFmt
                            onSaveReminder(label)
                            onDismiss()
                        }
                    ) { SfIcon("checkmark", "Save Reminder", tint = colors.accent) }
                }
            )
        }
    ) {
        val sp = LocalGlasmioSheetContentPadding.current
        SheetScopedGlassHost(Modifier.fillMaxWidth().weight(1f)) { _ ->
            GlasmioSheetCardList(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(16.dp, sp.calculateTopPadding() + 8.dp, 16.dp, sp.calculateBottomPadding() + 24.dp)
            ) {
                item {
                    Text(
                        text = "Set a reminder for when Mail should remind you to reply to this email.",
                        style = IosTypography.footnote,
                        color = colors.secondaryContent,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                item {
                    GlasmioGroupedList {
                        // Fixed minimum height locks 5-week & 6-week months identically -> ZERO jolt when switching months!
                        Box(Modifier.fillMaxWidth().heightIn(min = 342.dp)) {
                            GlasmioCalendarView(
                                date = pickedDate,
                                onDateChange = { pickedDate = it },
                                modifier = Modifier.fillMaxWidth().padding(12.dp)
                            )
                        }
                    }
                }
                item {
                    GlasmioGroupedList {
                        GlasmioSwitchPreference(
                            title = { Text("Time") },
                            description = if (timeEnabled) pickedDateTime.format(DateTimeFormatter.ofPattern("h:mm a")) else null,
                            icon = { SfIcon("clock.fill", null, tint = colors.accent) },
                            checked = timeEnabled,
                            onCheckedChange = { timeEnabled = it },
                            showTopSeparator = false
                        )
                        AnimatedVisibility(visible = timeEnabled) {
                            GlasmioDatePicker(
                                date = pickedDateTime,
                                onDateChange = { pickedDateTime = it },
                                mode = GlasmioDatePickerMode.Time,
                                style = GlasmioDatePickerStyle.Wheels,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                if (hasExistingReminder) {
                    item {
                        GlasmioGroupedList {
                            GlasmioListRow(
                                title = "Remove Reminder",
                                titleColor = colors.destructive,
                                showTopSeparator = false,
                                showDisclosure = false,
                                onClick = {
                                    onRemoveReminder()
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 3. Categorize Sender Sheet (`4328.jpg` / `4329.jpg`)
 */
@Composable
fun CategorizeSenderSheet(
    visible: Boolean,
    senderName: String,
    currentCategory: MailCategory,
    onSelectCategory: (MailCategory) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()
    val catSheetState = rememberGlasmioSheetState(skipPartiallyExpanded = false, mediumHeight = 430.dp)
    GlasmioBottomSheet(
        visible = visible,
        skipPartiallyExpanded = false,
        sheetState = catSheetState,
        onDismissRequest = onDismiss,
        title = senderName,
        topBar = {
            GlasmioSheetTopToolbar(
                title = senderName,
                actions = {
                    GlasmioSheetToolbarButton(onClick = onDismiss) { SfIcon("xmark", "Close") }
                }
            )
        }
    ) {
        val sp = LocalGlasmioSheetContentPadding.current
        SheetScopedGlassHost(Modifier.fillMaxWidth().weight(1f)) { _ ->
            GlasmioSheetCardList(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(16.dp, sp.calculateTopPadding() + 8.dp, 16.dp, sp.calculateBottomPadding() + 24.dp)
            ) {
                item {
                    GlasmioGroupedList {
                        GlasmioListRow(
                            title = "Automatically",
                            showTopSeparator = false,
                            onClick = { onSelectCategory(MailCategory.PRIMARY); onDismiss() },
                            trailing = {
                                if (currentCategory == MailCategory.PRIMARY) SfIcon("checkmark", null, size = 16.dp, tint = colors.accent)
                            }
                        )
                    }
                    GlasmioGroupedTableFooter("Automatically categorize messages as Primary, Transactions, Updates, or Promotions.")
                }
                item {
                    GlasmioPreferenceGroupTitle("Manually Categorize")
                    GlasmioGroupedList {
                        listOf(
                            MailCategory.PRIMARY,
                            MailCategory.TRANSACTIONS,
                            MailCategory.UPDATES,
                            MailCategory.PROMOTIONS
                        ).forEachIndexed { idx, cat ->
                            GlasmioListRow(
                                title = cat.label,
                                showTopSeparator = idx > 0,
                                leading = {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(ContinuousRoundedRectangle(8.dp))
                                            .background(cat.accentColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        SfIcon(cat.sfSymbol, null, size = 14.dp, tint = Color.White)
                                    }
                                },
                                trailing = {
                                    if (currentCategory == cat) SfIcon("checkmark", null, size = 16.dp, tint = colors.accent)
                                },
                                onClick = {
                                    onSelectCategory(cat)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 4. About Categories Sheet (`4333.jpg` / `4327.jpg`)
 */
@Composable
fun AboutCategoriesSheet(
    visible: Boolean,
    messages: List<MailItem>,
    onResetCategorization: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()
    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        title = "About Categories",
        topBar = {
            GlasmioSheetTopToolbar(
                title = "About Categories",
                actions = {
                    GlasmioSheetToolbarButton(onClick = onDismiss) { SfIcon("xmark", "Close") }
                }
            )
        }
    ) {
        val sp = LocalGlasmioSheetContentPadding.current
        SheetScopedGlassHost(Modifier.fillMaxWidth().weight(1f)) { _ ->
            GlasmioSheetCardList(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(16.dp, sp.calculateTopPadding() + 8.dp, 16.dp, sp.calculateBottomPadding() + 24.dp)
            ) {
                item {
                    Text(
                        text = "Find the messages that matter most in Primary and organize everything else into Transactions, Updates, and Promotions.",
                        style = IosTypography.subheadline,
                        color = colors.secondaryContent,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                item {
                    GlasmioGroupedList {
                        listOf(
                            MailCategory.PRIMARY,
                            MailCategory.TRANSACTIONS,
                            MailCategory.UPDATES,
                            MailCategory.PROMOTIONS
                        ).forEachIndexed { idx, cat ->
                            val count = messages.count { it.category == cat }
                            GlasmioListRow(
                                title = cat.label,
                                subtitle = "${cat.bannerTitle} · $count messages",
                                showTopSeparator = idx > 0,
                                showDisclosure = false,
                                leading = {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(ContinuousRoundedRectangle(9.dp))
                                            .background(cat.accentColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        SfIcon(cat.sfSymbol, null, size = 15.dp, tint = Color.White)
                                    }
                                }
                            )
                        }
                    }
                }
                item {
                    GlasmioGroupedList {
                        GlasmioListRow(
                            title = "Reset Manual Categorization",
                            titleColor = colors.accent,
                            showTopSeparator = false,
                            showDisclosure = false,
                            onClick = {
                                onResetCategorization()
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * 5. VIP List Sheet (`4324.jpg` / `4319.jpg`)
 */
@Composable
fun VipListSheet(
    visible: Boolean,
    vips: List<Pair<String, String>>,
    onAddVip: (String, String) -> Unit,
    onRemoveVip: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()
    var editMode by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newEmail by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        title = "VIP List",
        topBar = {
            GlasmioSheetTopToolbar(
                title = "VIP List",
                navigation = {
                    GlasmioSheetButton(onClick = { editMode = !editMode }) {
                        Text(if (editMode) "Done" else "Edit", color = colors.accent)
                    }
                },
                actions = {
                    GlasmioSheetToolbarButton(onClick = onDismiss) { SfIcon("xmark", "Done") }
                }
            )
        }
    ) {
        val sp = LocalGlasmioSheetContentPadding.current
        SheetScopedGlassHost(Modifier.fillMaxWidth().weight(1f)) { _ ->
            GlasmioSheetCardList(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(16.dp, sp.calculateTopPadding() + 8.dp, 16.dp, sp.calculateBottomPadding() + 24.dp)
            ) {
                item {
                    GlasmioGroupedList {
                        vips.forEachIndexed { idx, (name, email) ->
                            GlasmioListRow(
                                title = name,
                                subtitle = email,
                                systemName = "star.fill",
                                showTopSeparator = idx > 0,
                                showDisclosure = false,
                                trailing = if (editMode) {
                                    {
                                        Text(
                                            text = "Remove",
                                            style = IosTypography.footnote,
                                            color = colors.destructive,
                                            modifier = Modifier.clickable { onRemoveVip(email) }
                                        )
                                    }
                                } else null
                            )
                        }
                        GlasmioListRow(
                            title = "Add VIP",
                            titleColor = colors.accent,
                            showTopSeparator = vips.isNotEmpty(),
                            showDisclosure = false,
                            onClick = { adding = !adding }
                        )
                    }
                }
                if (adding) {
                    item {
                        GlasmioGroupedList {
                            GlasmioTextField(
                                value = newName,
                                onValueChange = { newName = it },
                                placeholder = "Name",
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                            GlasmioTextField(
                                value = newEmail,
                                onValueChange = { newEmail = it },
                                placeholder = "Email address",
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                            GlasmioListRow(
                                title = "Save VIP Contact",
                                titleColor = colors.accent,
                                showDisclosure = false,
                                onClick = {
                                    if (newName.isNotBlank() && newEmail.isNotBlank()) {
                                        onAddVip(newName.trim(), newEmail.trim())
                                        newName = ""
                                        newEmail = ""
                                        adding = false
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 6. New Mailbox Sheet (`4334.jpg` / `4323.jpg`)
 */
@Composable
fun NewMailboxSheet(
    visible: Boolean,
    accounts: List<MailAccount>,
    onCreateMailbox: (accountId: String, folderName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = GlasmioTheme.colors
    var name by remember { mutableStateOf("") }
    var selectedAcc by remember { mutableStateOf(accounts.firstOrNull()) }

    LaunchedEffect(visible) {
        if (visible) {
            name = ""
            selectedAcc = accounts.firstOrNull()
        }
    }

    val mbxListState = rememberLazyListState()
    val fixedMailboxState = rememberGlasmioSheetState(skipPartiallyExpanded = true, dragEnabled = false)
    GlasmioBottomSheet(
        visible = visible,
        sheetState = fixedMailboxState,
        onDismissRequest = onDismiss,
        title = "New Mailbox",
        topBarBlurProgress = rememberGlasmioHeaderScrollEdge(mbxListState, 8.dp),
        topBar = {
            GlasmioSheetTopToolbar(
                title = "New Mailbox",
                navigation = {
                    GlasmioSheetToolbarButton(onClick = onDismiss) { SfIcon("xmark", "Cancel") }
                },
                actions = {
                    GlasmioSheetButton(
                        enabled = name.isNotBlank() && selectedAcc != null,
                        onClick = {
                            selectedAcc?.let { acc ->
                                onCreateMailbox(acc.id, name.trim())
                                onDismiss()
                            }
                        }
                    ) {
                        Text("Save", color = colors.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }
    ) {
        val sp = LocalGlasmioSheetContentPadding.current
        SheetScopedGlassHost(Modifier.fillMaxWidth().weight(1f)) { _ ->
            GlasmioSheetCardList(
                modifier = Modifier.fillMaxSize(),
                state = mbxListState,
                contentPadding = PaddingValues(16.dp, sp.calculateTopPadding() + 8.dp, 16.dp, sp.calculateBottomPadding() + 24.dp)
            ) {
                item {
                    GlasmioGroupedList {
                        GlasmioTextField(
                            value = name,
                            onValueChange = { name = it },
                            placeholder = "Mailbox Name (e.g. Clients)",
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
                item {
                    GlasmioPreferenceGroupTitle("Mailbox Location")
                    GlasmioGroupedList {
                        if (selectedAcc != null) {
                            GlasmioListRow(
                                title = "Account",
                                showTopSeparator = false,
                                trailing = {
                                    GlasmioPopUpButton(
                                        selected = selectedAcc!!,
                                        items = accounts,
                                        onSelected = { selectedAcc = it },
                                        label = { it.title }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 7. Thread Reader Reply & More Action Sheet (`4328.jpg` / `4329.jpg`):
 *    Top 4 quick tiles (`Reply`, `Reply All`, `Forward`, `Archive`) + grouped actions list!
 */
@Composable
fun ReaderReplyActionSheet(
    visible: Boolean,
    message: MailItem?,
    onReply: () -> Unit,
    onReplyAll: () -> Unit,
    onForward: () -> Unit,
    onArchive: () -> Unit,
    onRemindMe: () -> Unit,
    onToggleFlag: () -> Unit,
    onToggleUnread: () -> Unit,
    onCategorizeSender: () -> Unit,
    onTrash: () -> Unit,
    onBlockSender: () -> Unit,
    onPinOtpLiveUpdate: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()
    if (message == null) return

    val moreSheetState = rememberGlasmioSheetState(skipPartiallyExpanded = false, mediumHeight = 500.dp)
    GlasmioBottomSheet(
        visible = visible,
        skipPartiallyExpanded = false,
        sheetState = moreSheetState,
        onDismissRequest = onDismiss,
        title = message.senderName,
        topBar = {
            GlasmioSheetTopToolbar(
                title = message.senderName,
                actions = {
                    GlasmioSheetToolbarButton(onClick = onDismiss) { SfIcon("xmark", "Close") }
                }
            )
        }
    ) {
        val sp = LocalGlasmioSheetContentPadding.current
        SheetScopedGlassHost(Modifier.fillMaxWidth().weight(1f)) { _ ->
            GlasmioSheetCardList(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(16.dp, sp.calculateTopPadding() + 8.dp, 16.dp, sp.calculateBottomPadding() + 24.dp)
            ) {
                // Top 4 Quick Action Tiles (matching 4328.jpg!)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickSheetTile("Reply", "arrowshape.turn.up.left", Modifier.weight(1f)) { onDismiss(); onReply() }
                        QuickSheetTile("Reply All", "arrowshape.turn.up.left.2", Modifier.weight(1f)) { onDismiss(); onReplyAll() }
                        QuickSheetTile("Forward", "arrowshape.turn.up.forward", Modifier.weight(1f)) { onDismiss(); onForward() }
                        QuickSheetTile("Archive", "archivebox", Modifier.weight(1f)) { onDismiss(); onArchive() }
                    }
                }

                if (!message.otpCode.isNullOrBlank() && onPinOtpLiveUpdate != null) {
                    item {
                        GlasmioGroupedList {
                            GlasmioListRow(
                                title = "Pin OTP (${message.otpCode}) to Live Update",
                                systemName = "key.fill",
                                showTopSeparator = false,
                                onClick = {
                                    onPinOtpLiveUpdate(message.otpCode)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }

                item {
                    GlasmioGroupedList {
                        GlasmioListRow("Remind Me", systemName = "clock", showTopSeparator = false, onClick = { onDismiss(); onRemindMe() })
                        GlasmioListRow(if (message.isFlagged) "Unflag" else "Flag", systemName = "flag.fill", onClick = { onDismiss(); onToggleFlag() })
                        GlasmioListRow(if (message.isUnread) "Mark as Read" else "Mark as Unread", systemName = "envelope.badge", onClick = { onDismiss(); onToggleUnread() })
                    }
                }

                item {
                    GlasmioGroupedList {
                        GlasmioListRow("Categorize Sender", systemName = "tray.full", showTopSeparator = false, onClick = { onDismiss(); onCategorizeSender() })
                        GlasmioListRow("Trash Message", systemName = "trash", titleColor = colors.destructive, onClick = { onDismiss(); onTrash() })
                        GlasmioListRow(
                            title = if (message.isBlocked) "Unblock Contact" else "Block Contact",
                            systemName = "nosign",
                            titleColor = colors.destructive,
                            onClick = { onDismiss(); onBlockSender() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSheetTile(
    label: String,
    sfSymbol: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = GlasmioTheme.colors
    Column(
        modifier = modifier
            .clip(ContinuousRoundedRectangle(16.dp))
            .background(colors.elevatedBackground)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        SfIcon(sfSymbol, label, size = 20.dp, tint = colors.content)
        Text(label, style = IosTypography.caption1, color = colors.content, maxLines = 1)
    }
}

/**
 * 8. Add Account + Mail Privacy Protection Flow (`4318.jpg` / `4324.jpg` / `4322.jpg`)
 *    Ready to plug directly into Phase 2 IMAP/SMTP/OAuth!
 */
@Composable
fun AddAccountFlowSheet(
    visible: Boolean,
    onAccountAdded: (account: MailAccount, password: String, protectPrivacy: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = GlasmioTheme.colors
    val scope = rememberCoroutineScope()
    val addListState = rememberLazyListState()
    var step by remember { mutableIntStateOf(0) } // 0 = Provider, 1 = Live IMAP/SMTP Credentials, 2 = Privacy Protection
    var selectedProvider by remember { mutableStateOf("Google") }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var imapHost by remember { mutableStateOf("imap.gmail.com") }
    var imapPortText by remember { mutableStateOf("993") }
    var smtpHost by remember { mutableStateOf("smtp.gmail.com") }
    var smtpPortText by remember { mutableStateOf("465") }
    var useStartTls by remember { mutableStateOf(false) }
    var verifying by remember { mutableStateOf(false) }
    var verifyError by remember { mutableStateOf<String?>(null) }
    var protectActivity by remember { mutableStateOf(true) }

    LaunchedEffect(visible) {
        if (visible) {
            step = 0
            name = ""
            email = ""
            password = ""
            verifying = false
            verifyError = null
            protectActivity = true
        }
    }

    val isCustomProvider = selectedProvider.contains("Other", ignoreCase = true)

    fun applyPreset(provider: String, addr: String = email) {
        val p = ImapSmtpMailEngine.presetForProvider(provider, addr)
        imapHost = p.imapHost
        imapPortText = p.imapPort.toString()
        smtpHost = p.smtpHost
        smtpPortText = p.smtpPort.toString()
        useStartTls = p.useStartTlsSmtp
    }

    val title = when (step) {
        0 -> "Add Account"
        1 -> selectedProvider
        else -> "Mail Privacy Protection"
    }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        title = title,
        topBarBlurProgress = rememberGlasmioHeaderScrollEdge(addListState, 8.dp),
        topBar = {
            GlasmioSheetTopToolbar(
                title = title,
                navigation = {
                    if (step > 0 && !verifying) {
                        GlasmioSheetToolbarButton(onClick = { step -= 1; verifyError = null }) { SfIcon("chevron.left", "Back") }
                    } else if (!verifying) {
                        GlasmioSheetToolbarButton(onClick = onDismiss) { SfIcon("xmark", "Cancel") }
                    }
                },
                actions = {
                    if (step == 1) {
                        GlasmioSheetButton(
                            enabled = !verifying && email.isNotBlank() && password.isNotBlank(),
                            onClick = {
                                verifyError = null
                                verifying = true
                                val cleanEmail = email.trim()
                                val isGmailAppPass = selectedProvider == "Google" && !cleanEmail.endsWith("@shriramfinance.me", true)
                                val cleanPass = if (isGmailAppPass) password.replace(" ", "").trim() else password.trim()
                                val host = imapHost.trim().ifBlank { ImapSmtpMailEngine.presetForProvider(selectedProvider, cleanEmail).imapHost }
                                val port = imapPortText.toIntOrNull() ?: 993
                                scope.launch {
                                    try {
                                        val res = ImapSmtpMailEngine.verifyConnection(cleanEmail, cleanPass, host, port)
                                        if (res.isSuccess) {
                                            imapHost = host
                                            step = 2
                                        } else {
                                            val ex = res.exceptionOrNull()
                                            val detail = ex?.message?.takeIf { it.isNotBlank() }
                                                ?: ex?.javaClass?.simpleName
                                                ?: "Authentication failed"
                                            verifyError = "Could not sign in: $detail"
                                        }
                                    } catch (t: Throwable) {
                                        verifyError = "Sign-in error (${t.javaClass.simpleName}): ${t.message ?: "Unknown failure"}"
                                    } finally {
                                        verifying = false
                                    }
                                }
                            }
                        ) {
                            if (verifying) {
                                GlasmioActivityIndicator(color = colors.accent, size = 18.dp)
                            } else {
                                Text("Verify", color = colors.accent, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            )
        }
    ) {
        val sp = LocalGlasmioSheetContentPadding.current
        SheetScopedGlassHost(Modifier.fillMaxWidth().weight(1f)) { _ ->
            GlasmioSheetCardList(
                modifier = Modifier.fillMaxSize(),
                state = addListState,
                contentPadding = PaddingValues(16.dp, sp.calculateTopPadding() + 8.dp, 16.dp, sp.calculateBottomPadding() + 28.dp)
            ) {
                when (step) {
                    0 -> {
                        item {
                            GlasmioPreferenceGroupTitle("Connect Real Mail Account")
                            GlasmioGroupedList {
                                listOf(
                                    "Google" to "envelope.fill",
                                    "Outlook.com" to "envelope.open",
                                    "Yahoo" to "envelope",
                                    "iCloud" to "tray.full",
                                    "Other Mail Account (IMAP / SMTP)" to "gearshape"
                                ).forEachIndexed { idx, (provider, sym) ->
                                    GlasmioListRow(
                                        title = provider,
                                        systemName = sym,
                                        showTopSeparator = idx > 0,
                                        onClick = {
                                            selectedProvider = provider
                                            applyPreset(provider)
                                            verifyError = null
                                            step = 1
                                        }
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            GlasmioPreferenceGroupTitle("Live IMAP / SMTP Sign-In")
                            GlasmioGroupedList {
                                GlasmioTextField(
                                    value = name,
                                    onValueChange = { name = it },
                                    placeholder = "Display Name (e.g. Sanjib Middya)",
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                                )
                                GlasmioTextField(
                                    value = email,
                                    onValueChange = {
                                        email = it
                                        val dom = it.substringAfter("@", "").trim().lowercase()
                                        if (dom == "shriramfinance.me" || (isCustomProvider && dom.contains("."))) {
                                            applyPreset(selectedProvider, it)
                                        }
                                    },
                                    placeholder = "Email (you@gmail.com)",
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                                )
                                // Masked Password Field with Show/Hide toggle (safe for privacy & screenshots!)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (password.isEmpty()) {
                                            Text(
                                                text = if (selectedProvider == "Google" && !email.endsWith("@shriramfinance.me", true)) "16-char Google App Password" else "Password / App Password",
                                                style = IosTypography.body,
                                                color = colors.tertiaryContent
                                            )
                                        }
                                        BasicTextField(
                                            value = password,
                                            onValueChange = { password = it },
                                            singleLine = true,
                                            textStyle = IosTypography.body.copy(color = colors.content),
                                            cursorBrush = SolidColor(colors.accent),
                                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .clickable { showPassword = !showPassword },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        SfIcon(
                                            systemName = if (showPassword) "eye.slash" else "eye",
                                            contentDescription = if (showPassword) "Hide password" else "Show password",
                                            size = 18.dp,
                                            tint = if (showPassword) colors.accent else colors.secondaryContent
                                        )
                                    }
                                }
                            }
                            GlasmioGroupedTableFooter(
                                when {
                                    email.trim().endsWith("@shriramfinance.me", ignoreCase = true) ->
                                        "Auto-configured IceWarp Cloud ($imapHost:$imapPortText / SMTP $smtpPortText). Credentials are encrypted on-device with Android Keystore."
                                    selectedProvider == "Google" ->
                                        "Gmail requires a 16-character App Password (Google Account → Security → 2-Step Verification → App passwords). Stored locally with Android Keystore AES-256 encryption."
                                    else ->
                                        "Verified live over TLS ($imapHost:$imapPortText). Credentials are encrypted on-device with Android Keystore."
                                }
                            )
                        }

                        if (isCustomProvider) {
                            item {
                                GlasmioPreferenceGroupTitle("Server Settings")
                                GlasmioGroupedList {
                                    GlasmioTextField(
                                        value = imapHost,
                                        onValueChange = { imapHost = it },
                                        placeholder = "IMAP Host (imap.example.com)",
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                                    )
                                    GlasmioTextField(
                                        value = imapPortText,
                                        onValueChange = { imapPortText = it },
                                        placeholder = "IMAP Port (993)",
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                                    )
                                    GlasmioTextField(
                                        value = smtpHost,
                                        onValueChange = { smtpHost = it },
                                        placeholder = "SMTP Host (smtp.example.com)",
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                                    )
                                    GlasmioTextField(
                                        value = smtpPortText,
                                        onValueChange = { smtpPortText = it },
                                        placeholder = "SMTP Port (465 or 587)",
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (!verifyError.isNullOrBlank()) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(ContinuousRoundedRectangle(14.dp))
                                        .background(colors.destructive.copy(alpha = 0.14f))
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    SfIcon("nosign", null, size = 18.dp, tint = colors.destructive)
                                    Text(
                                        text = verifyError.orEmpty(),
                                        style = IosTypography.footnote,
                                        color = colors.content
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SfIcon("lock.shield", null, size = 44.dp, tint = colors.accent)
                                Text(
                                    text = "Mail Privacy Protection",
                                    style = IosTypography.title2,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.content
                                )
                                Text(
                                    text = "Verified live with $imapHost! Choose how remote content should be handled.",
                                    style = IosTypography.subheadline,
                                    color = colors.secondaryContent,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                PrivacyOptionCard(
                                    title = "Protect Mail activity",
                                    subtitle = "Block hidden tracking pixels and remote IP leaks.",
                                    selected = protectActivity,
                                    onClick = { protectActivity = true }
                                )
                                PrivacyOptionCard(
                                    title = "Don't protect Mail activity",
                                    subtitle = "Load remote images directly on your device.",
                                    selected = !protectActivity,
                                    onClick = { protectActivity = false }
                                )
                            }
                        }
                        item {
                            Spacer(Modifier.height(6.dp))
                            val safeBtnBackdrop = remember { emptyBackdrop() }
                            GlasmioButton(
                                backdrop = safeBtnBackdrop,
                                emphasis = GlassEmphasis.Prominent,
                                onClick = {
                                    val cleanEmail = email.trim()
                                    val isGmailAppPass = selectedProvider == "Google" && !cleanEmail.endsWith("@shriramfinance.me", true)
                                    val cleanPass = if (isGmailAppPass) password.replace(" ", "").trim() else password.trim()
                                    val preset = ImapSmtpMailEngine.presetForProvider(selectedProvider, cleanEmail)
                                    val acc = MailAccount(
                                        id = "acc_live_${System.currentTimeMillis()}",
                                        title = name.trim().ifBlank { cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() } },
                                        email = cleanEmail,
                                        provider = selectedProvider,
                                        accent = colors.accent,
                                        imapHost = imapHost.trim().ifBlank { preset.imapHost },
                                        imapPort = imapPortText.toIntOrNull() ?: preset.imapPort,
                                        smtpHost = smtpHost.trim().ifBlank { preset.smtpHost },
                                        smtpPort = smtpPortText.toIntOrNull() ?: preset.smtpPort,
                                        useStartTlsSmtp = useStartTls || (smtpPortText.toIntOrNull() == 587),
                                        isLiveConnected = true
                                    )
                                    onAccountAdded(acc, cleanPass, protectActivity)
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                size = GlasmioButtonSize.Large
                            ) {
                                Text("Connect & Sync Inbox", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = GlasmioTheme.colors
    val shape = ContinuousRoundedRectangle(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.elevatedBackground)
            .border(if (selected) 1.5.dp else 0.75.dp, if (selected) colors.accent else colors.separator, shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SfIcon("envelope.badge", null, size = 24.dp, tint = colors.accent)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = IosTypography.headline, fontWeight = FontWeight.SemiBold, color = colors.content)
            Text(subtitle, style = IosTypography.footnote, color = colors.secondaryContent)
        }
        SfIcon(
            systemName = if (selected) "checkmark.circle.fill" else "circle",
            contentDescription = null,
            size = 22.dp,
            tint = if (selected) colors.accent else colors.tertiaryContent
        )
    }
}
