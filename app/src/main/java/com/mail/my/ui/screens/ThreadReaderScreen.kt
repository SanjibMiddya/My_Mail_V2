package com.mail.my.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.mail.my.data.model.MailItem
import com.mail.my.ui.components.Ios26AlertAction
import com.mail.my.ui.components.Ios26AlertActionRole
import com.mail.my.ui.components.Ios26LiquidGlassAlert
import com.mail.my.ui.components.IosLiquidGlassCircleButton
import com.mail.my.ui.components.IosLiquidGlassPill
import com.mail.my.ui.components.IosProgressiveBottomBlur
import com.mail.my.ui.components.IosProgressiveStatusBarBlur
import com.mail.my.ui.theme.IosFontFamily
import com.mail.my.ui.theme.LocalAppColors
import com.mail.my.ui.theme.LocalLiquidGlassConfig
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun ThreadReaderScreen(
    message: MailItem,
    onBack: () -> Unit,
    onReply: () -> Unit,
    onToggleFlag: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalAppColors.current
    val glassConfig = LocalLiquidGlassConfig.current
    val readerBackdrop = rememberLayerBackdrop()
    val screenHaze = rememberHazeState()
    val scrollState = rememberScrollState()
    var confirmDelete by remember { mutableStateOf(false) }

    val bg = if (colors.isDark) Color(0xFF000000) else Color(0xFFFFFFFF)

    Box(modifier = Modifier.fillMaxSize().background(bg)) {
        // Sibling 1: Scrollable Email Body captured for Backdrop & Haze
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (glassConfig.needsScreenHazeSource) Modifier.hazeSource(screenHaze) else Modifier)
                .then(if (glassConfig.needsButtonsLiveBackdrop) Modifier.layerBackdrop(readerBackdrop) else Modifier)
                .background(bg)
                .verticalScroll(scrollState)
                .padding(top = 104.dp, bottom = 112.dp, start = 18.dp, end = 18.dp)
        ) {
            Text(
                text = message.subject,
                fontFamily = IosFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 23.sp,
                lineHeight = 29.sp,
                letterSpacing = (-0.4).sp,
                color = colors.label
            )

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(message.avatarColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = message.initials,
                        fontFamily = IosFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = message.senderName,
                            fontFamily = IosFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.5.sp,
                            color = colors.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = message.timestampLabel,
                            fontFamily = IosFontFamily,
                            fontSize = 13.5.sp,
                            color = colors.secondaryLabel
                        )
                    }
                    Text(
                        text = "To: ${message.toEmails}",
                        fontFamily = IosFontFamily,
                        fontSize = 13.5.sp,
                        color = colors.secondaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(thickness = 0.5.dp, color = colors.separator)
            Spacer(Modifier.height(18.dp))

            Text(
                text = message.body,
                fontFamily = IosFontFamily,
                fontSize = 16.5.sp,
                lineHeight = 25.sp,
                color = colors.label
            )
        }

        // Sibling 2: Progressive Blurs + Floating Liquid Glass Chrome (OUTSIDE layerBackdrop!)
        if (glassConfig.needsScreenHazeSource) {
            IosProgressiveStatusBarBlur(hazeState = screenHaze, modifier = Modifier.align(Alignment.TopCenter))
            IosProgressiveBottomBlur(hazeState = screenHaze, modifier = Modifier.align(Alignment.BottomCenter))
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IosLiquidGlassCircleButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Back",
                onClick = onBack,
                backdrop = readerBackdrop,
                hazeState = screenHaze,
                size = 40.dp,
                iconSize = 24.dp,
                iconTint = colors.label
            )

            IosLiquidGlassCircleButton(
                icon = Icons.Rounded.Flag,
                contentDescription = "Flag",
                onClick = onToggleFlag,
                backdrop = readerBackdrop,
                hazeState = screenHaze,
                size = 40.dp,
                iconSize = 19.dp,
                iconTint = if (message.isFlagged) Color(0xFFFF9F0A) else colors.label
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IosLiquidGlassPill(
                backdrop = readerBackdrop,
                hazeState = screenHaze,
                height = 46.dp,
                cornerRadius = 23.dp,
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    IosLiquidGlassCircleButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete",
                        onClick = { confirmDelete = true },
                        size = 36.dp,
                        iconSize = 20.dp,
                        iconTint = Color(0xFFFF3B30),
                        elevation = 0.dp
                    )
                    IosLiquidGlassCircleButton(
                        icon = Icons.Rounded.Folder,
                        contentDescription = "Move",
                        onClick = onBack,
                        size = 36.dp,
                        iconSize = 20.dp,
                        iconTint = colors.label,
                        elevation = 0.dp
                    )
                    IosLiquidGlassCircleButton(
                        icon = Icons.AutoMirrored.Rounded.Reply,
                        contentDescription = "Reply",
                        onClick = onReply,
                        size = 36.dp,
                        iconSize = 20.dp,
                        iconTint = colors.label,
                        elevation = 0.dp
                    )
                }
            }

            IosLiquidGlassCircleButton(
                icon = Icons.Rounded.Edit,
                contentDescription = "Compose",
                onClick = onReply,
                backdrop = readerBackdrop,
                hazeState = screenHaze,
                size = 46.dp,
                iconSize = 20.dp,
                iconTint = colors.label
            )
        }

        Ios26LiquidGlassAlert(
            expanded = confirmDelete,
            title = "Move to Trash?",
            message = "This message will be moved to Trash.",
            actions = listOf(
                Ios26AlertAction(label = "Cancel", role = Ios26AlertActionRole.DEFAULT) {
                    confirmDelete = false
                },
                Ios26AlertAction(label = "Delete", role = Ios26AlertActionRole.DESTRUCTIVE) {
                    confirmDelete = false
                    onDelete()
                }
            ),
            onDismissRequest = { confirmDelete = false }
        )
    }
}
