package com.mail.my.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mail.my.ui.components.IosDateWheel
import com.mail.my.ui.components.IosLiquidGlassCircleButton
import com.mail.my.ui.theme.IosFontFamily
import com.mail.my.ui.theme.LocalAppColors
import com.mail.my.ui.theme.LocalScreenBackdrop

@Composable
fun ComposeSheet(
    initialTo: String = "",
    initialSubject: String = "",
    onDismiss: () -> Unit,
    onSend: (to: String, subject: String, body: String) -> Unit
) {
    val colors = LocalAppColors.current
    val backdrop = LocalScreenBackdrop.current
    var to by remember { mutableStateOf(initialTo) }
    var subject by remember { mutableStateOf(initialSubject) }
    var body by remember { mutableStateOf("") }
    var showScheduleWheel by remember { mutableStateOf(false) }
    var schedDay by remember { mutableIntStateOf(1) }
    var schedHour by remember { mutableIntStateOf(9) }
    var schedMinIdx by remember { mutableIntStateOf(0) }

    val sheetBg = if (colors.isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 18.dp)
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(sheetBg)
            .border(
                0.75.dp,
                if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f),
                RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            )
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IosLiquidGlassCircleButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Cancel",
                    onClick = onDismiss,
                    backdrop = backdrop,
                    size = 38.dp,
                    iconSize = 19.dp,
                    iconTint = colors.label
                )

                Text(
                    text = subject.ifBlank { "New Message" },
                    fontFamily = IosFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    color = colors.label
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IosLiquidGlassCircleButton(
                        icon = Icons.Rounded.Schedule,
                        contentDescription = "Schedule Send",
                        onClick = { showScheduleWheel = !showScheduleWheel },
                        backdrop = backdrop,
                        size = 38.dp,
                        iconSize = 19.dp,
                        iconTint = if (showScheduleWheel) Color.White else colors.label,
                        surfaceColor = if (showScheduleWheel) Color(0xFF0A84FF).copy(alpha = 0.88f) else null
                    )
                    IosLiquidGlassCircleButton(
                        icon = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send",
                        onClick = { onSend(to, subject.ifBlank { "(No Subject)" }, body) },
                        backdrop = backdrop,
                        size = 38.dp,
                        iconSize = 18.dp,
                        iconTint = Color.White,
                        surfaceColor = Color(0xFF0A84FF).copy(alpha = 0.92f)
                    )
                }
            }

            AnimatedVisibility(visible = showScheduleWheel) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (colors.isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7))
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = "SEND LATER (3D DATE & TIME WHEEL)",
                        fontFamily = IosFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.7.sp,
                        color = colors.secondaryLabel,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                    IosDateWheel(
                        selectedDayIndex = schedDay,
                        selectedHour = schedHour,
                        selectedMinuteIndex = schedMinIdx,
                        onSelectionChange = { d, h, m ->
                            schedDay = d
                            schedHour = h
                            schedMinIdx = m
                        }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                ComposeFieldRow(label = "To:", value = to, onChange = { to = it })
                ComposeFieldRow(label = "Subject:", value = subject, onChange = { subject = it })

                Spacer(Modifier.height(12.dp))
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    if (body.isEmpty()) {
                        Text(
                            text = "Write your message…",
                            fontFamily = IosFontFamily,
                            fontSize = 16.sp,
                            color = colors.tertiaryLabel
                        )
                    }
                    BasicTextField(
                        value = body,
                        onValueChange = { body = it },
                        textStyle = TextStyle(
                            fontFamily = IosFontFamily,
                            fontSize = 16.sp,
                            lineHeight = 24.sp,
                            color = colors.label
                        ),
                        cursorBrush = SolidColor(colors.blue),
                        modifier = Modifier.fillMaxWidth().height(260.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ComposeFieldRow(label: String, value: String, onChange: (String) -> Unit) {
    val colors = LocalAppColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                fontFamily = IosFontFamily,
                fontSize = 15.5.sp,
                color = colors.secondaryLabel
            )
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = IosFontFamily,
                    fontSize = 15.5.sp,
                    color = colors.label
                ),
                cursorBrush = SolidColor(colors.blue),
                modifier = Modifier.weight(1f)
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(start = 16.dp),
            thickness = 0.5.dp,
            color = colors.separator
        )
    }
}
