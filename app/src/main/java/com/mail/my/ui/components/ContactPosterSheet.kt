package com.mail.my.ui.components

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdge
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Authentic iOS 27 Contact Poster Sheet (`9443.jpg` upgraded):
 *  - Larger `150.dp` Contact Avatar with soft halo + clean top clearance (zero head clipping!).
 *  - Native crisp WhatsApp vector logo (phone inside speech-bubble ring) on the WhatsApp action circle!
 *  - Authentic top Progressive Blur (`rememberGlasmioHeaderScrollEdge` + translucent top gradient scrim)
 *    behind the floating `<` glass button as you scroll!
 */
@Composable
fun ContactPosterSheet(
    sender: MailItem?,
    resolvedAvatar: ImageBitmap? = null,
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
    val posterListState = rememberLazyListState()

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
        posterListState.scrollToItem(0)
        hasContactsPerm = DeviceContactsRepository.hasContactsPermission(context)
        deviceDetails = if (hasContactsPerm) {
            DeviceContactsRepository.findByEmail(context, target.senderEmail)
        } else null
    }

    val avatarBase = active?.avatarColor ?: Color(0xFF5856D6)
    val topGlow = lerp(avatarBase, Color.White, if (colors.isDark) 0.18f else 0.62f)
    val midTone = lerp(avatarBase, if (colors.isDark) Color(0xFF141828) else Color(0xFF6B7394), 0.56f)
    val bottomTone = if (colors.isDark) Color(0xFF10121C) else Color(0xFF4F5573)
    val posterBrush = Brush.verticalGradient(listOf(topGlow, midTone, bottomTone))
    val cardFill = Color.White.copy(alpha = if (colors.isDark) 0.12f else 0.22f)
    val cardBorder = Color.White.copy(alpha = 0.24f)

    val topBlurProgress = rememberGlasmioHeaderScrollEdge(posterListState, distance = 12.dp)

    GlasmioBottomSheet(
        visible = sender != null,
        onDismissRequest = onDismiss,
        title = active?.senderName ?: "Contact",
        topBarBlurProgress = topBlurProgress,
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
        val topClearance = sp.calculateTopPadding() + 26.dp

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            LazyColumn(
                state = posterListState,
                flingBehavior = rememberGlasmioFlingBehavior(),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = topClearance,
                    bottom = sp.calculateBottomPadding() + 36.dp
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier.size(164.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent)
                                        ),
                                        CircleShape
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .size(150.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.18f))
                                    .border(2.dp, Color.White.copy(alpha = 0.52f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                val photoBmp = deviceDetails?.photo ?: resolvedAvatar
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
                                        fontSize = 54.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        letterSpacing = (-1).sp
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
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

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PosterCircleActionCustomIcon(
                            label = "WhatsApp",
                            enabled = primaryDigits.isNotEmpty(),
                            onClick = {
                                if (primaryDigits.isNotEmpty()) {
                                    runCatching {
                                        val normalized = if (primaryDigits.length == 10) "91$primaryDigits" else primaryDigits
                                        val waUri = Uri.parse("https://wa.me/$normalized")
                                        context.startActivity(Intent(Intent.ACTION_VIEW, waUri))
                                    }
                                }
                            }
                        ) { alpha ->
                            WhatsAppGlyphIcon(size = 24.dp, tint = Color.White.copy(alpha = alpha))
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

                deviceDetails?.birthday?.let { bday ->
                    val prettyBday = run {
                        runCatching {
                            LocalDate.parse(bday.trim()).format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH))
                        }.getOrDefault(bday)
                    }
                    item {
                        PosterCard(cardFill, cardBorder, onClick = { onCopyText("Birthday", prettyBday) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("birthday", style = IosTypography.caption1, color = Color.White.copy(alpha = 0.76f))
                                    Spacer(Modifier.height(2.dp))
                                    Text(prettyBday, style = IosTypography.body, fontWeight = FontWeight.Medium, color = Color.White)
                                }
                                SfIcon("calendar", null, size = 16.dp, tint = Color.White.copy(alpha = 0.82f))
                            }
                        }
                    }
                }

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

            val scrollAlpha = topBlurProgress.coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(topClearance + 22.dp)
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to topGlow.copy(alpha = 0.35f + 0.52f * scrollAlpha),
                                0.58f to topGlow.copy(alpha = 0.14f + 0.30f * scrollAlpha),
                                1.0f to Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}

@Composable
private fun WhatsAppGlyphIcon(
    size: Dp,
    tint: Color
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = w * 0.105f

        val bubble = Path().apply {
            moveTo(w * 0.14f, h * 0.87f)
            lineTo(w * 0.21f, h * 0.67f)
            cubicTo(w * 0.11f, h * 0.52f, w * 0.13f, h * 0.31f, w * 0.27f, h * 0.19f)
            cubicTo(w * 0.43f, h * 0.06f, w * 0.69f, h * 0.08f, w * 0.82f, h * 0.24f)
            cubicTo(w * 0.94f, h * 0.40f, w * 0.92f, h * 0.64f, w * 0.77f, h * 0.77f)
            cubicTo(w * 0.64f, h * 0.88f, w * 0.45f, h * 0.90f, w * 0.31f, h * 0.81f)
            close()
        }
        drawPath(
            path = bubble,
            color = tint,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val phone = Path().apply {
            moveTo(w * 0.37f, h * 0.33f)
            cubicTo(w * 0.34f, h * 0.36f, w * 0.33f, h * 0.41f, w * 0.36f, h * 0.47f)
            cubicTo(w * 0.41f, h * 0.55f, w * 0.48f, h * 0.61f, w * 0.56f, h * 0.65f)
            cubicTo(w * 0.61f, h * 0.67f, w * 0.66f, h * 0.66f, w * 0.69f, h * 0.62f)
            lineTo(w * 0.64f, h * 0.56f)
            lineTo(w * 0.59f, h * 0.58f)
            cubicTo(w * 0.53f, h * 0.55f, w * 0.47f, h * 0.49f, w * 0.44f, h * 0.43f)
            lineTo(w * 0.46f, h * 0.38f)
            close()
        }
        drawPath(path = phone, color = tint)
    }
}

@Composable
private fun PosterCircleActionCustomIcon(
    label: String,
    active: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    icon: @Composable (alpha: Float) -> Unit
) {
    val alpha = if (enabled) 1f else 0.42f
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(if (active) Color(0xFFFF9500).copy(alpha = 0.90f) else Color.White.copy(alpha = 0.22f * alpha))
                .border(0.85.dp, Color.White.copy(alpha = 0.32f * alpha), CircleShape)
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            icon(alpha)
        }
        Text(label, style = IosTypography.caption2, color = Color.White.copy(alpha = 0.88f * alpha))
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
    PosterCircleActionCustomIcon(label = label, active = active, enabled = enabled, onClick = onClick) { alpha ->
        SfIcon(symbol, label, size = 21.dp, tint = Color.White.copy(alpha = alpha))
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
