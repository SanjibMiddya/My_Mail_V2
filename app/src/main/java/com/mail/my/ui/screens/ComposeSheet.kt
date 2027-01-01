package com.mail.my.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioSwitchPreference
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdge
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioDatePicker
import io.github.neoruaa.glasmio.ui.GlasmioDatePickerMode
import io.github.neoruaa.glasmio.ui.GlasmioDatePickerStyle
import io.github.neoruaa.glasmio.ui.GlasmioEditableText
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioSheetCardList
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import io.github.neoruaa.glasmio.ui.GlasmioTextField
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import java.time.LocalDateTime

@Composable
fun ComposeSheet(
    visible: Boolean,
    initialTo: String,
    initialSubject: String,
    onDismiss: () -> Unit,
    onSend: (to: String, subject: String, body: String, scheduled: Boolean) -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()
    var toText by remember { mutableStateOf(initialTo) }
    var subjectText by remember { mutableStateOf(initialSubject) }
    var bodyField by remember { mutableStateOf(TextFieldValue("")) }
    var sendLater by remember { mutableStateOf(false) }
    var scheduleAt by remember { mutableStateOf(LocalDateTime.now().plusHours(2)) }

    LaunchedEffect(visible, initialTo, initialSubject) {
        if (visible) {
            toText = initialTo
            subjectText = initialSubject
            bodyField = TextFieldValue("")
            sendLater = false
            scheduleAt = LocalDateTime.now().plusHours(2)
        }
    }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        title = "New Message",
        topBarBlurProgress = rememberGlasmioHeaderScrollEdge(listState, distance = 8.dp),
        topBar = {
            GlasmioSheetTopToolbar(
                title = "New Message",
                navigation = {
                    GlasmioSheetToolbarButton(onClick = onDismiss) {
                        SfIcon("xmark", "Cancel")
                    }
                },
                actions = {
                    GlasmioSheetToolbarButton(
                        onClick = {
                            onSend(
                                toText.trim(),
                                subjectText.trim().ifBlank { "(No Subject)" },
                                bodyField.text.trim(),
                                sendLater
                            )
                        }
                    ) {
                        SfIcon("paperplane.fill", "Send", tint = colors.accent)
                    }
                }
            )
        }
    ) {
        val sheetPadding = LocalGlasmioSheetContentPadding.current
        Box(Modifier.fillMaxWidth().weight(1f)) {
            GlasmioSheetCardList(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = sheetPadding.calculateTopPadding() + 8.dp,
                    bottom = sheetPadding.calculateBottomPadding() + 24.dp
                )
            ) {
                item(key = "compose_headers") {
                    GlasmioGroupedList {
                        GlasmioTextField(
                            value = toText,
                            onValueChange = { toText = it },
                            placeholder = "To: recipient@example.com",
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                        GlasmioTextField(
                            value = subjectText,
                            onValueChange = { subjectText = it },
                            placeholder = "Subject",
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }
                }

                item(key = "compose_schedule") {
                    GlasmioGroupedList {
                        GlasmioSwitchPreference(
                            title = { Text("Send Later") },
                            description = if (sendLater) "Scheduled via native iOS wheel" else null,
                            checked = sendLater,
                            onCheckedChange = { sendLater = it },
                            showTopSeparator = false
                        )
                        AnimatedVisibility(visible = sendLater) {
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

                item(key = "compose_body") {
                    GlasmioGroupedList {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 210.dp)
                                .padding(16.dp)
                        ) {
                            if (bodyField.text.isEmpty()) {
                                Text(
                                    text = "Write your message…",
                                    style = IosTypography.body,
                                    color = colors.tertiaryContent
                                )
                            }
                            GlasmioEditableText(
                                value = bodyField,
                                onValueChange = { bodyField = it },
                                singleLine = false,
                                textStyle = IosTypography.body.copy(color = colors.content),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
