package com.mail.my.ui.components

import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.mail.my.data.model.MailItem
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding

/**
 * Authentic iOS Contact Poster Sheet (`4237.webp` parity!):
 * Opens whenever you tap ANY sender avatar across Inbox, Search, Priority, or Thread Reader!
 */
@Composable
fun ContactPosterSheet(
    sender: MailItem?,
    totalFromSender: Int,
    onComposeTo: (String) -> Unit,
    onToggleVip: (MailItem) -> Unit,
    onFilterBySender: (String) -> Unit,
    onCategorizeSender: (MailItem) -> Unit,
    onBlockSender: (MailItem) -> Unit,
    onCopyEmail: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = GlasmioTheme.colors
    if (sender == null) return

    val topGlow = lerp(sender.avatarColor, Color.White, if (colors.isDark) 0.16f else 0.62f)
    val midTone = lerp(sender.avatarColor, if (colors.isDark) Color(0xFF141828) else Color(0xFF6B7394), 0.56f)
    val bottomTone = if (colors.isDark) Color(0xFF10121C) else Color(0xFF4F5573)
    val posterBrush = Brush.verticalGradient(listOf(topGlow, midTone, bottomTone))
    val cardFill = Color.White.copy(alpha = if (colors.isDark) 0.11f else 0.22f)
    val cardBorder = Color.White.copy(alpha = 0.24f)

    GlasmioBottomSheet(
        visible = true,
        onDismissRequest = onDismiss,
        title = sender.senderName,
        contentBackground = {
            Box(Modifier.fillMaxSize().background(posterBrush))
        },
        topBar = {
            GlasmioSheetTopToolbar(
                title = "",
                navigation = {
                    GlasmioSheetToolbarButton(onClick = onDismiss) {
                        SfIcon("chevron.left", "Close")
                    }
                }
            )
        }
    ) {
        val sp = LocalGlasmioSheetContentPadding.current
        LazyColumn(
            flingBehavior = rememberGlasmioFlingBehavior(),
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = sp.calculateTopPadding() + 10.dp,
                bottom = sp.calculateBottomPadding() + 32.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Large Translucent iOS Monogram Poster Circle
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .border(1.2.dp, Color.White.copy(alpha = 0.42f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = sender.initials,
                            fontSize = 46.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            letterSpacing = (-1).sp
                        )
                    }
                    Spacer(Modifier.height(22.dp))
                    Text(
                        text = when {
                            sender.isBlocked -> "BLOCKED SENDER"
                            sender.isVip -> "VIP CONTACT"
                            sender.isMailingList -> "MAILING LIST"
                            else -> "MAIL SENDER"
                        },
                        style = IosTypography.caption1,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.1.sp,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = sender.senderName,
                        style = IosTypography.largeTitle,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 2. Four Translucent iOS Poster Quick-Action Circles (`4237.webp`)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PosterCircleAction("envelope.fill", "Mail") {
                        onDismiss()
                        onComposeTo(sender.senderEmail)
                    }
                    PosterCircleAction(if (sender.isVip) "star.fill" else "star", "VIP", active = sender.isVip) {
                        onToggleVip(sender)
                    }
                    PosterCircleAction("magnifyingglass", "Search") {
                        onDismiss()
                        onFilterBySender(sender.senderName)
                    }
                    PosterCircleAction("square.and.arrow.up", "Share") {
                        runCatching {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "${sender.senderName} <${sender.senderEmail}>")
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Contact"))
                        }
                    }
                }
            }

            // 3. Translucent iOS Contact Detail Cards (`4237.webp` style!)
            item {
                PosterCard(cardFill, cardBorder, onClick = { onCopyEmail(sender.senderEmail) }) {
                    Text("email", style = IosTypography.caption1, color = Color.White.copy(alpha = 0.76f))
                    Spacer(Modifier.height(3.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sender.senderEmail,
                            style = IosTypography.body,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        SfIcon("doc.on.doc", "Copy email", size = 15.dp, tint = Color.White.copy(alpha = 0.8f))
                    }
                }
            }

            item {
                PosterCard(cardFill, cardBorder, onClick = { onDismiss(); onCategorizeSender(sender) }) {
                    Text("category · activity", style = IosTypography.caption1, color = Color.White.copy(alpha = 0.76f))
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${sender.category.label} · $totalFromSender ${if (totalFromSender == 1) "message" else "messages"} in mailbox",
                        style = IosTypography.body,
                        color = Color.White
                    )
                }
            }

            item {
                PosterCard(cardFill, cardBorder, onClick = { onToggleVip(sender) }) {
                    Text(
                        text = if (sender.isVip) "Remove from VIP" else "Add to VIP",
                        style = IosTypography.body,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                }
            }

            item {
                PosterCard(cardFill, cardBorder, onClick = {
                    onBlockSender(sender)
                    onDismiss()
                }) {
                    Text(
                        text = if (sender.isBlocked) "Unblock this Contact" else "Block this Contact",
                        style = IosTypography.body,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFFF6961)
                    )
                }
            }
        }
    }
}

@Composable
private fun PosterCircleAction(
    symbol: String,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(if (active) Color(0xFFFF9500).copy(alpha = 0.90f) else Color.White.copy(alpha = 0.22f))
                .border(0.75.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            SfIcon(symbol, label, size = 21.dp, tint = Color.White)
        }
        Text(label, style = IosTypography.caption2, color = Color.White.copy(alpha = 0.88f))
    }
}

@Composable
private fun PosterCard(
    fill: Color,
    border: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val shape = ContinuousRoundedRectangle(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fill)
            .border(0.75.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        content()
    }
}
