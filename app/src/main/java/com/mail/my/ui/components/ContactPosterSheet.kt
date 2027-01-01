package com.mail.my.ui.components

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.mail.my.data.contacts.DeviceContactDetails
import com.mail.my.data.contacts.DeviceContactsRepository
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
 * Authentic iOS Contact Poster Sheet (`4237.webp` parity) linked live to Android Device Contacts:
 *  - Stays mounted in composition (`visible = sender != null`) so Glasmio's 3D spring slide-up & dismiss ALWAYS animate smoothly!
 *  - Matches unique email against `ContactsContract` to fetch photo, all phone numbers, WhatsApp, all emails, address & birthday!
 */
@Composable
fun ContactPosterSheet(
    sender: MailItem?,
    totalFromSender: Int,
    onContactsPermissionGranted: () -> Unit,
    onComposeTo: (String) -> Unit,
    onToggleVip: (MailItem) -> Unit,
    onFilterBySender: (String) -> Unit,
    onCategorizeSender: (MailItem) -> Unit,
    onBlockSender: (MailItem) -> Unit,
    onCopyText: (label: String, value: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = GlasmioTheme.colors

    // Retain last non-null sender while dismissing so the exit animation renders smoothly!
    var retainedSender by remember { mutableStateOf(sender) }
    if (sender != null) retainedSender = sender
    val active = retainedSender

    var hasContactsPerm by remember { mutableStateOf(DeviceContactsRepository.hasContactsPermission(context)) }
    var deviceDetails by remember { mutableStateOf<DeviceContactDetails?>(null) }

    val contactsPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasContactsPerm = granted || DeviceContactsRepository.hasContactsPermission(context)
        if (hasContactsPerm) onContactsPermissionGranted()
    }

    LaunchedEffect(sender?.senderEmail, hasContactsPerm) {
        val target = sender ?: return@LaunchedEffect
        hasContactsPerm = DeviceContactsRepository.hasContactsPermission(context)
        deviceDetails = if (hasContactsPerm) {
            DeviceContactsRepository.findByEmail(context, target.senderEmail)
        } else null
    }

    val avatarBase = active?.avatarColor ?: Color(0xFF5856D6)
    val topGlow = lerp(avatarBase, Color.White, if (colors.isDark) 0.16f else 0.62f)
    val midTone = lerp(avatarBase, if (colors.isDark) Color(0xFF141828) else Color(0xFF6B7394), 0.56f)
    val bottomTone = if (colors.isDark) Color(0xFF10121C) else Color(0xFF4F5573)
    val posterBrush = Brush.verticalGradient(listOf(topGlow, midTone, bottomTone))
    val cardFill = Color.White.copy(alpha = if (colors.isDark) 0.12f else 0.22f)
    val cardBorder = Color.White.copy(alpha = 0.24f)

    GlasmioBottomSheet(
        visible = sender != null,
        onDismissRequest = onDismiss,
        title = active?.senderName ?: "Contact",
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
        val current = active ?: return@GlasmioBottomSheet
        val sp = LocalGlasmioSheetContentPadding.current
        val primaryPhone = deviceDetails?.phones?.firstOrNull()?.number
        val primaryDigits = primaryPhone?.filter { it.isDigit() }.orEmpty()
        val displayName = deviceDetails?.displayName ?: current.senderName
        val allEmails = deviceDetails?.emails?.takeIf { it.isNotEmpty() } ?: listOf(current.senderEmail)

        LazyColumn(
            flingBehavior = rememberGlasmioFlingBehavior(),
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = sp.calculateTopPadding() + 8.dp,
                bottom = sp.calculateBottomPadding() + 34.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            // 1. Big Contact Poster Avatar (Live Device Contact Photo OR Translucent Monogram)
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(118.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .border(1.4.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        val photoBmp = deviceDetails?.photo
                        if (photoBmp != null) {
                            Image(
                                bitmap = photoBmp,
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = current.initials,
                                fontSize = 46.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                letterSpacing = (-1).sp
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = when {
                            deviceDetails != null -> "DEVICE CONTACT"
                            current.isBlocked -> "BLOCKED SENDER"
                            current.isVip -> "VIP CONTACT"
                            current.isMailingList -> "MAILING LIST"
                            else -> "MAIL SENDER"
                        },
                        style = IosTypography.caption1,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.1.sp,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = displayName,
                        style = IosTypography.largeTitle,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 2. Four iOS Contact Poster Quick-Action Circles (Message/WhatsApp | Call | VIP | Mail)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PosterCircleAction(
                        symbol = "message.fill",
                        label = "WhatsApp",
                        enabled = primaryDigits.isNotEmpty()
                    ) {
                        if (primaryDigits.isNotEmpty()) {
                            runCatching {
                                val waUri = Uri.parse("https://wa.me/$primaryDigits")
                                context.startActivity(Intent(Intent.ACTION_VIEW, waUri))
                            }
                        }
                    }
                    PosterCircleAction(
                        symbol = "phone.fill",
                        label = "Call",
                        enabled = !primaryPhone.isNullOrBlank()
                    ) {
                        if (!primaryPhone.isNullOrBlank()) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$primaryPhone")))
                            }
                        }
                    }
                    PosterCircleAction(
                        symbol = if (current.isVip) "star.fill" else "star",
                        label = "VIP",
                        active = current.isVip
                    ) { onToggleVip(current) }
                    PosterCircleAction(
                        symbol = "envelope.fill",
                        label = "Mail"
                    ) {
                        onDismiss()
                        onComposeTo(current.senderEmail)
                    }
                }
            }

            // 3. Link Device Contacts Prompt (if READ_CONTACTS not granted yet)
            if (!hasContactsPerm) {
                item {
                    PosterCard(cardFill, cardBorder, onClick = {
                        contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                    }) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SfIcon("person.crop.circle", null, size = 22.dp, tint = Color.White)
                            Column(Modifier.weight(1f)) {
                                Text("Link Device Contacts", style = IosTypography.subheadline, fontWeight = FontWeight.SemiBold, color = Color.White)
                                Text("Tap to load photo, phone numbers, WhatsApp, address & birthday", style = IosTypography.caption1, color = Color.White.copy(alpha = 0.78f))
                            }
                        }
                    }
                }
            }

            // 4. All Phone Numbers from Device Contact (Tap to Call)
            deviceDetails?.phones?.takeIf { it.isNotEmpty() }?.let { phones ->
                item {
                    PosterCard(cardFill, cardBorder, onClick = {
                        phones.firstOrNull()?.let { p ->
                            runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${p.number}"))) }
                        }
                    }) {
                        phones.forEachIndexed { idx, entry ->
                            if (idx > 0) Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${entry.number}"))) }
                                    },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(entry.label.lowercase(), style = IosTypography.caption1, color = Color.White.copy(alpha = 0.76f))
                                    Text(entry.number, style = IosTypography.body, fontWeight = FontWeight.Medium, color = Color.White)
                                }
                                SfIcon("phone.fill", "Call", size = 15.dp, tint = Color.White.copy(alpha = 0.85f))
                            }
                        }
                    }
                }
            }

            // 5. All Email Addresses (Tap to Copy)
            item {
                PosterCard(cardFill, cardBorder, onClick = { onCopyText("Email", allEmails.first()) }) {
                    allEmails.forEachIndexed { idx, addr ->
                        if (idx > 0) Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCopyText("Email", addr) },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(if (idx == 0) "email" else "other email", style = IosTypography.caption1, color = Color.White.copy(alpha = 0.76f))
                                Text(addr, style = IosTypography.body, fontWeight = FontWeight.Medium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            SfIcon("doc.on.doc", "Copy email", size = 15.dp, tint = Color.White.copy(alpha = 0.82f))
                        }
                    }
                }
            }

            // 6. Postal Addresses (Tap to open in Maps)
            deviceDetails?.addresses?.takeIf { it.isNotEmpty() }?.let { addrs ->
                item {
                    PosterCard(cardFill, cardBorder, onClick = {
                        runCatching {
                            val mapUri = Uri.parse("geo:0,0?q=${Uri.encode(addrs.first())}")
                            context.startActivity(Intent(Intent.ACTION_VIEW, mapUri))
                        }
                    }) {
                        Text("address", style = IosTypography.caption1, color = Color.White.copy(alpha = 0.76f))
                        Spacer(Modifier.height(3.dp))
                        Text(addrs.joinToString("\n"), style = IosTypography.body, color = Color.White)
                    }
                }
            }

            // 7. Birthday (if saved in Device Contacts)
            deviceDetails?.birthday?.let { bday ->
                item {
                    PosterCard(cardFill, cardBorder, onClick = { onCopyText("Birthday", bday) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("birthday", style = IosTypography.caption1, color = Color.White.copy(alpha = 0.76f))
                                Spacer(Modifier.height(2.dp))
                                Text(bday, style = IosTypography.body, fontWeight = FontWeight.Medium, color = Color.White)
                            }
                            SfIcon("calendar", null, size = 16.dp, tint = Color.White.copy(alpha = 0.82f))
                        }
                    }
                }
            }

            // 8. Mail Activity, Search & Share / Block
            item {
                PosterCard(cardFill, cardBorder, onClick = { onDismiss(); onFilterBySender(current.senderName) }) {
                    Text("mailbox activity", style = IosTypography.caption1, color = Color.White.copy(alpha = 0.76f))
                    Spacer(Modifier.height(3.dp))
                    val msgWord = if (totalFromSender == 1) "message" else "messages"
                    Text("${current.category.label} · $totalFromSender $msgWord · Tap to filter", style = IosTypography.body, color = Color.White)
                }
            }

            item {
                PosterCard(cardFill, cardBorder, onClick = {
                    runCatching {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            val phoneSuffix = if (!primaryPhone.isNullOrBlank()) " · $primaryPhone" else ""
                            putExtra(Intent.EXTRA_TEXT, "$displayName <${current.senderEmail}>$phoneSuffix")
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Contact"))
                    }
                }) {
                    Text("Share Contact", style = IosTypography.body, fontWeight = FontWeight.Medium, color = Color.White)
                }
            }

            item {
                PosterCard(cardFill, cardBorder, onClick = {
                    onBlockSender(current)
                    onDismiss()
                }) {
                    Text(
                        text = if (current.isBlocked) "Unblock this Contact" else "Block this Contact",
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
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val alpha = if (enabled) 1f else 0.42f
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(if (active) Color(0xFFFF9500).copy(alpha = 0.90f) else Color.White.copy(alpha = 0.22f * alpha))
                .border(0.75.dp, Color.White.copy(alpha = 0.30f * alpha), CircleShape)
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            SfIcon(symbol, label, size = 21.dp, tint = Color.White.copy(alpha = alpha))
        }
        Text(label, style = IosTypography.caption2, color = Color.White.copy(alpha = 0.88f * alpha))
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
