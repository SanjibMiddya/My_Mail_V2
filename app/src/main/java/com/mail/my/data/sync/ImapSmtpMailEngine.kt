package com.mail.my.data.sync

import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.Color
import com.mail.my.data.ai.SmartMailIntelligence
import com.mail.my.data.model.AttachmentDraft
import com.mail.my.data.model.LiveUpdateKind
import com.mail.my.data.model.MailAccount
import com.mail.my.data.model.MailCategory
import com.mail.my.data.model.MailItem
import jakarta.activation.CommandMap
import jakarta.activation.DataHandler
import jakarta.activation.MailcapCommandMap
import jakarta.mail.Store
import org.eclipse.angus.mail.imap.IMAPSSLStore
import org.eclipse.angus.mail.imap.IMAPStore
import org.eclipse.angus.mail.smtp.SMTPSSLTransport
import org.eclipse.angus.mail.smtp.SMTPTransport
import jakarta.mail.Authenticator
import jakarta.mail.Flags
import jakarta.mail.Folder
import jakarta.mail.Message
import jakarta.mail.Multipart
import jakarta.mail.Part
import jakarta.mail.PasswordAuthentication
import jakarta.mail.Provider
import jakarta.mail.Session
import jakarta.mail.Transport
import jakarta.mail.UIDFolder
import jakarta.mail.internet.InternetAddress
import jakarta.mail.internet.MimeBodyPart
import jakarta.mail.internet.MimeMessage
import jakarta.mail.internet.MimeMultipart
import jakarta.mail.internet.MimeUtility
import jakarta.mail.util.ByteArrayDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.Properties
import kotlin.math.abs

data class MailServerPreset(
    val imapHost: String,
    val imapPort: Int,
    val smtpHost: String,
    val smtpPort: Int,
    val useStartTlsSmtp: Boolean
)

/**
 * Phase 2 Real Live IMAP & SMTP Mail Engine (Jakarta Mail + Eclipse Angus Mail):
 *  - Verifies real IMAP login credentials over TLS/SSL.
 *  - Pulls real Inbox / Sent emails with automatic HTML-to-text decoding, attachments metadata,
 *    mixed-char OTP & validity detection, Delivery/Ticket/Bank Debit/Credit/Refund Live Updates,
 *    and Apple Mail Category classification!
 *  - Sends real emails (To, CC, BCC, Subject, Body + real file/photo attachments) over SMTP.
 *  - Syncs Read/Unread and Flag status back to the IMAP server!
 */
object ImapSmtpMailEngine {

    private val avatarPalette = listOf(
        Color(0xFF007AFF),
        Color(0xFF5856D6),
        Color(0xFF34C759),
        Color(0xFFFF9500),
        Color(0xFFFF2D55),
        Color(0xFFAF52DE),
        Color(0xFF30B0C7)
    )

    fun presetForProvider(provider: String, email: String = ""): MailServerPreset {
        val domain = email.substringAfter("@", "").lowercase()
        if (domain == "shriramfinance.me") {
            return MailServerPreset(
                imapHost = "shriramfinance.icewarpcloud.in",
                imapPort = 993,
                smtpHost = "shriramfinance.icewarpcloud.in",
                smtpPort = 465,
                useStartTlsSmtp = false
            )
        }
        return when {
            provider.contains("Google", true) || domain == "gmail.com" || domain == "googlemail.com" ->
                MailServerPreset("imap.gmail.com", 993, "smtp.gmail.com", 465, false)
            provider.contains("Outlook", true) || provider.contains("Exchange", true) || domain in setOf("outlook.com", "hotmail.com", "live.com") ->
                MailServerPreset("outlook.office365.com", 993, "smtp.office365.com", 587, true)
            provider.contains("Yahoo", true) || domain.startsWith("yahoo.") ->
                MailServerPreset("imap.mail.yahoo.com", 993, "smtp.mail.yahoo.com", 465, false)
            provider.contains("iCloud", true) || domain in setOf("icloud.com", "me.com", "mac.com") ->
                MailServerPreset("imap.mail.me.com", 993, "smtp.mail.me.com", 587, true)
            else -> MailServerPreset(
                imapHost = if (domain.isNotBlank()) "imap.$domain" else "imap.gmail.com",
                imapPort = 993,
                smtpHost = if (domain.isNotBlank()) "smtp.$domain" else "smtp.gmail.com",
                smtpPort = 465,
                useStartTlsSmtp = false
            )
        }
    }

    private inline fun <T> withMailClassLoader(block: () -> T): T {
        val thread = Thread.currentThread()
        val prev = thread.contextClassLoader
        thread.contextClassLoader = ImapSmtpMailEngine::class.java.classLoader
        return try {
            block()
        } finally {
            thread.contextClassLoader = prev
        }
    }

    @Volatile private var mailcapReady = false

    private fun ensureMailcapInitialized() {
        if (mailcapReady) return
        runCatching {
            val mc = (CommandMap.getDefaultCommandMap() as? MailcapCommandMap) ?: MailcapCommandMap()
            mc.addMailcap("text/html;; x-java-content-handler=org.eclipse.angus.mail.handlers.text_html")
            mc.addMailcap("text/xml;; x-java-content-handler=org.eclipse.angus.mail.handlers.text_xml")
            mc.addMailcap("text/plain;; x-java-content-handler=org.eclipse.angus.mail.handlers.text_plain")
            mc.addMailcap("multipart/*;; x-java-content-handler=org.eclipse.angus.mail.handlers.multipart_mixed")
            mc.addMailcap("message/rfc822;; x-java-content-handler=org.eclipse.angus.mail.handlers.message_rfc822")
            CommandMap.setDefaultCommandMap(mc)
            mailcapReady = true
        }
    }

    private fun registerProviders(session: Session) {
        ensureMailcapInitialized()
        listOf(
            Provider(Provider.Type.STORE, "imaps", IMAPSSLStore::class.java.name, "Angus", "2.0.3"),
            Provider(Provider.Type.STORE, "imap", IMAPStore::class.java.name, "Angus", "2.0.3"),
            Provider(Provider.Type.TRANSPORT, "smtps", SMTPSSLTransport::class.java.name, "Angus", "2.0.3"),
            Provider(Provider.Type.TRANSPORT, "smtp", SMTPTransport::class.java.name, "Angus", "2.0.3")
        ).forEach { p -> runCatching { session.addProvider(p) } }
    }

    /** Direct instantiation bypasses ServiceLoader/META-INF completely -> NEVER throws NoSuchProviderException: imaps! */
    private fun createDirectStore(session: Session, imapPort: Int): Store =
        if (imapPort != 143) IMAPSSLStore(session, null) else IMAPStore(session, null)

    private fun createDirectTransport(session: Session, startTls: Boolean): Transport =
        if (startTls) SMTPTransport(session, null) else SMTPSSLTransport(session, null)

    private fun createImapSession(host: String, port: Int): Session {
        val useSsl = port != 143
        val proto = if (useSsl) "imaps" else "imap"
        val props = Properties().apply {
            put("mail.store.protocol", proto)
            put("mail.$proto.host", host)
            put("mail.$proto.port", port.toString())
            put("mail.$proto.connectiontimeout", "15000")
            put("mail.$proto.timeout", "18000")
            put("mail.$proto.writetimeout", "15000")
            if (useSsl) {
                put("mail.imaps.ssl.enable", "true")
                put("mail.imaps.ssl.protocols", "TLSv1.2 TLSv1.3")
                put("mail.imaps.ssl.checkserveridentity", "true")
            } else {
                put("mail.imap.starttls.enable", "true")
                put("mail.imap.ssl.protocols", "TLSv1.2 TLSv1.3")
            }
        }
        return Session.getInstance(props).also { registerProviders(it) }
    }

    private fun createSmtpSession(account: MailAccount, password: String): Session {
        val startTls = account.useStartTlsSmtp || account.smtpPort == 587
        val proto = if (startTls) "smtp" else "smtps"
        val props = Properties().apply {
            put("mail.transport.protocol", proto)
            put("mail.$proto.auth", "true")
            put("mail.$proto.host", account.smtpHost)
            put("mail.$proto.port", account.smtpPort.toString())
            put("mail.$proto.connectiontimeout", "15000")
            put("mail.$proto.timeout", "18000")
            if (startTls) {
                put("mail.smtp.starttls.enable", "true")
                put("mail.smtp.ssl.protocols", "TLSv1.2 TLSv1.3")
            } else {
                put("mail.smtps.ssl.enable", "true")
                put("mail.smtps.ssl.protocols", "TLSv1.2 TLSv1.3")
            }
        }
        return Session.getInstance(
            props,
            object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication =
                    PasswordAuthentication(account.email, password)
            }
        ).also { registerProviders(it) }
    }

    suspend fun verifyConnection(
        email: String,
        password: String,
        imapHost: String,
        imapPort: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            withMailClassLoader {
                val session = createImapSession(imapHost, imapPort)
                val store = createDirectStore(session, imapPort)
                try {
                    store.connect(imapHost, imapPort, email.trim(), password)
                    val inbox = store.getFolder("INBOX")
                    inbox.open(Folder.READ_ONLY)
                    inbox.close(false)
                } finally {
                    runCatching { store.close() }
                }
            }
        }
    }

    suspend fun syncAccount(
        account: MailAccount,
        password: String,
        vipEmails: Set<String>,
        maxMessages: Int = 35
    ): Result<List<MailItem>> = withContext(Dispatchers.IO) {
        runCatching {
            withMailClassLoader {
            val host = account.imapHost.ifBlank { presetForProvider(account.provider, account.email).imapHost }
            val session = createImapSession(host, account.imapPort)
            val store = createDirectStore(session, account.imapPort)
            val synced = mutableListOf<MailItem>()
            try {
                store.connect(host, account.imapPort, account.email, password)
                val inbox = store.getFolder("INBOX")
                inbox.open(Folder.READ_ONLY)
                try {
                    val total = inbox.messageCount
                    if (total > 0) {
                        val start = (total - maxMessages + 1).coerceAtLeast(1)
                        val msgs = inbox.getMessages(start, total)
                        val uidFolder = inbox as? UIDFolder
                        for (i in msgs.indices.reversed()) {
                            val m = msgs[i]
                            runCatching {
                                val uid = uidFolder?.getUID(m) ?: m.messageNumber.toLong()
                                synced += mapMessageToMailItem(account, "Inbox", m, uid, vipEmails)
                            }
                        }
                    }
                } finally {
                    runCatching { inbox.close(false) }
                }
            } finally {
                runCatching { store.close() }
            }
            synced
            }
        }
    }

    suspend fun sendEmail(
        context: Context,
        account: MailAccount,
        password: String,
        to: String,
        cc: String,
        bcc: String,
        subject: String,
        body: String,
        attachments: List<AttachmentDraft>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val session = createSmtpSession(account, password)
            val msg = MimeMessage(session).apply {
                setFrom(InternetAddress(account.email, account.title))
                if (to.isNotBlank()) setRecipients(Message.RecipientType.TO, InternetAddress.parse(to))
                if (cc.isNotBlank()) setRecipients(Message.RecipientType.CC, InternetAddress.parse(cc))
                if (bcc.isNotBlank()) setRecipients(Message.RecipientType.BCC, InternetAddress.parse(bcc))
                setSubject(subject, "UTF-8")
                sentDate = Date()

                if (attachments.isEmpty()) {
                    setText(body, "UTF-8")
                } else {
                    val multipart = MimeMultipart()
                    val textPart = MimeBodyPart().apply { setText(body, "UTF-8") }
                    multipart.addBodyPart(textPart)

                    attachments.forEach { att ->
                        val bytes = readAttachmentBytes(context, att.uriString)
                        if (bytes != null && bytes.isNotEmpty()) {
                            val mime = if (att.isImage) "image/jpeg" else "application/octet-stream"
                            val filePart = MimeBodyPart().apply {
                                dataHandler = DataHandler(ByteArrayDataSource(bytes, mime))
                                fileName = att.name
                            }
                            multipart.addBodyPart(filePart)
                        }
                    }
                    setContent(multipart)
                }
            }
            withMailClassLoader {
                val startTls = account.useStartTlsSmtp || account.smtpPort == 587
                val transport = createDirectTransport(session, startTls)
                try {
                    transport.connect(account.smtpHost, account.smtpPort, account.email, password)
                    transport.sendMessage(msg, msg.allRecipients)
                } finally {
                    runCatching { transport.close() }
                }
            }
        }
    }

    suspend fun syncFlagToServer(
        account: MailAccount,
        password: String,
        serverUid: Long,
        flag: Flags.Flag,
        value: Boolean
    ) = withContext(Dispatchers.IO) {
        if (!account.isLiveConnected || serverUid <= 0L) return@withContext
        runCatching {
            withMailClassLoader {
            val session = createImapSession(account.imapHost, account.imapPort)
            val store = createDirectStore(session, account.imapPort)
            try {
                store.connect(account.imapHost, account.imapPort, account.email, password)
                val inbox = store.getFolder("INBOX")
                inbox.open(Folder.READ_WRITE)
                try {
                    val target = (inbox as? UIDFolder)?.getMessageByUID(serverUid)
                    target?.setFlag(flag, value)
                } finally {
                    runCatching { inbox.close(false) }
                }
            } finally {
                runCatching { store.close() }
            }
            }
        }
    }

    private fun readAttachmentBytes(context: Context, uriString: String?): ByteArray? {
        if (uriString.isNullOrBlank()) return null
        return runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file") {
                File(uri.path.orEmpty()).takeIf { it.exists() }?.readBytes()
            } else {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
        }.getOrNull()
    }

    private fun mapMessageToMailItem(
        account: MailAccount,
        folderName: String,
        msg: Message,
        uid: Long,
        vipEmails: Set<String>
    ): MailItem {
        val fromAddr = msg.from?.firstOrNull() as? InternetAddress
        val senderEmail = fromAddr?.address?.trim().orEmpty().ifBlank { "unknown@sender.com" }
        val senderName = fromAddr?.personal?.let { runCatching { MimeUtility.decodeText(it) }.getOrDefault(it) }
            ?.trim()?.takeIf { it.isNotBlank() }
            ?: senderEmail.substringBefore("@").replaceFirstChar { it.uppercase() }

        val subject = msg.subject?.let { runCatching { MimeUtility.decodeText(it) }.getOrDefault(it) }
            ?.trim()?.takeIf { it.isNotBlank() } ?: "(No Subject)"

        val extracted = extractBodyAndAttachment(msg)
        val cleanBody = extracted.body.trim().ifBlank { "(Empty message)" }
        val snippet = cleanBody.replace(Regex("\\s+"), " ").take(140)

        val rxDate = msg.receivedDate ?: msg.sentDate ?: Date()
        val rxMillis = rxDate.time
        val isToday = isSameDay(rxMillis, System.currentTimeMillis())
        val tsLabel = formatTimestamp(rxDate, isToday)

        val isUnread = !msg.flags.contains(Flags.Flag.SEEN)
        val isFlagged = msg.flags.contains(Flags.Flag.FLAGGED)
        val isMailingList = msg.getHeader("List-Unsubscribe")?.isNotEmpty() == true
        val isVip = senderEmail.lowercase() in vipEmails

        // Auto-detect mixed-char OTP + Validity, Delivery, Ticket, Bank Debit/Credit, Refund & Apple Mail Category!
        val otpInfo = SmartMailIntelligence.detectOtp(subject, cleanBody)
        val eventMeta = detectSmartEvent(subject, cleanBody, otpInfo?.code)
        val category = classifyCategory(subject, cleanBody, senderEmail, isMailingList, eventMeta.first)

        val colorIdx = abs(senderEmail.lowercase().hashCode()) % avatarPalette.size
        val toList = msg.getRecipients(Message.RecipientType.TO)
            ?.mapNotNull { (it as? InternetAddress)?.address }
            ?.joinToString(", ")
            ?: account.email

        return MailItem(
            id = "imap_${account.id}_${folderName}_$uid",
            accountId = account.id,
            folderName = folderName,
            senderName = senderName,
            senderEmail = senderEmail,
            toEmails = toList,
            subject = subject,
            snippet = snippet,
            body = cleanBody,
            timestampLabel = tsLabel,
            receivedAtMillis = rxMillis,
            isToday = isToday,
            isUnread = isUnread,
            isFlagged = isFlagged,
            isVip = isVip,
            isMailingList = isMailingList,
            hasAttachments = extracted.attachmentName != null,
            attachmentName = extracted.attachmentName,
            attachmentSizeLabel = extracted.attachmentSizeLabel,
            category = category,
            isPriority = otpInfo != null || isVip,
            prioritySummary = if (otpInfo != null) "Code ${otpInfo.code} · valid ${otpInfo.validityLabel}" else null,
            otpCode = otpInfo?.code,
            otpExpiresAtMillis = otpInfo?.let { rxMillis + it.validityMillis },
            liveUpdateKind = eventMeta.first,
            liveUpdateBadgeText = eventMeta.second,
            liveUpdateProgressPct = eventMeta.third,
            contextualActionTitle = when {
                otpInfo != null -> "Verification Code · ${otpInfo.code}"
                eventMeta.first != null -> subject.take(48)
                else -> null
            },
            contextualActionSubtitle = when {
                otpInfo != null -> "Valid ${otpInfo.validityLabel} · Auto-trash after expiry"
                eventMeta.first != null -> eventMeta.second
                else -> null
            },
            avatarColor = avatarPalette[colorIdx],
            serverUid = uid,
            isSample = false
        )
    }

    private fun detectSmartEvent(subject: String, body: String, otpCode: String?): Triple<LiveUpdateKind?, String?, Int> {
        if (!otpCode.isNullOrBlank()) return Triple(LiveUpdateKind.OTP, otpCode, 50)
        val text = "$subject $body".lowercase()
        val amountMatch = Regex("""(?:₹|rs\.?|inr)\s?([0-9,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE).find("$subject $body")
        val amt = amountMatch?.groupValues?.getOrNull(1)?.let { "₹$it" }
        return when {
            text.contains("refund") && (text.contains("credit") || text.contains("processed") || text.contains("initiated")) ->
                Triple(LiveUpdateKind.REFUND, amt?.let { "$it Refunded" } ?: "Refund Update", 100)
            text.contains("debited") || text.contains("spent on") || text.contains("upi debit") ->
                Triple(LiveUpdateKind.BANK_DEBIT, amt?.let { "$it Debited" } ?: "Debit Alert", 100)
            text.contains("credited") && (text.contains("a/c") || text.contains("account") || text.contains("bank") || text.contains("upi")) ->
                Triple(LiveUpdateKind.BANK_CREDIT, amt?.let { "$it Credited" } ?: "Credit Alert", 100)
            text.contains("out for delivery") ->
                Triple(LiveUpdateKind.DELIVERY, "Out for Delivery", 82)
            text.contains("dispatched") || text.contains("shipped") || text.contains("package") || text.contains("tracking") ->
                Triple(LiveUpdateKind.DELIVERY, "In Transit", 52)
            text.contains("pnr") || text.contains("boarding") || text.contains("flight") || text.contains("ticket confirmed") || text.contains("irctc") ->
                Triple(LiveUpdateKind.TICKET, "Ticket Confirmed", 45)
            else -> Triple(null, null, 0)
        }
    }

    private fun classifyCategory(
        subject: String,
        body: String,
        senderEmail: String,
        isMailingList: Boolean,
        eventKind: LiveUpdateKind?
    ): MailCategory {
        if (eventKind == LiveUpdateKind.OTP) return MailCategory.PRIMARY
        if (eventKind != null) return MailCategory.TRANSACTIONS
        val text = "$subject $body $senderEmail".lowercase()
        return when {
            text.contains("invoice") || text.contains("receipt") || text.contains("order #") || text.contains("payment") ->
                MailCategory.TRANSACTIONS
            text.contains("% off") || text.contains("sale") || text.contains("offer") || text.contains("deal") || text.contains("coupon") ->
                MailCategory.PROMOTIONS
            isMailingList || senderEmail.startsWith("noreply", true) || senderEmail.startsWith("no-reply", true) ->
                MailCategory.UPDATES
            else -> MailCategory.PRIMARY
        }
    }

    private data class ExtractedContent(
        val body: String,
        val attachmentName: String? = null,
        val attachmentSizeLabel: String? = null
    )

    private fun extractBodyAndAttachment(part: Part): ExtractedContent {
        var plainText: String? = null
        var htmlText: String? = null
        var attName: String? = null
        var attSize: String? = null

        fun walk(p: Part) {
            runCatching {
                val disp = p.disposition
                val fn = p.fileName?.let { runCatching { MimeUtility.decodeText(it) }.getOrDefault(it) }
                if ((Part.ATTACHMENT.equals(disp, true) || !fn.isNullOrBlank()) && attName == null) {
                    attName = fn ?: "Attachment"
                    val sz = p.size.coerceAtLeast(1024)
                    attSize = if (sz >= 1024 * 1024) String.format("%.1f MB", sz / (1024.0 * 1024.0)) else "${sz / 1024} KB"
                    return
                }
                when {
                    p.isMimeType("text/plain") && plainText == null -> {
                        plainText = p.content?.toString()
                    }
                    p.isMimeType("text/html") && htmlText == null -> {
                        htmlText = stripHtml(p.content?.toString().orEmpty())
                    }
                    p.isMimeType("multipart/*") -> {
                        val mp = p.content as? Multipart ?: return
                        for (i in 0 until mp.count) walk(mp.getBodyPart(i))
                    }
                }
            }
        }
        walk(part)
        return ExtractedContent(
            body = plainText?.takeIf { it.isNotBlank() } ?: htmlText.orEmpty(),
            attachmentName = attName,
            attachmentSizeLabel = attSize
        )
    }

    private fun stripHtml(html: String): String = html
        .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("</p>|</div>|</tr>|</li>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<[^>]+>"), " ")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace(Regex("[ \\t]+"), " ")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()

    private fun isSameDay(t1: Long, t2: Long): Boolean {
        val c1 = Calendar.getInstance().apply { timeInMillis = t1 }
        val c2 = Calendar.getInstance().apply { timeInMillis = t2 }
        return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
    }

    private fun formatTimestamp(date: Date, isToday: Boolean): String =
        if (isToday) SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
        else SimpleDateFormat("d MMM", Locale.getDefault()).format(date)
}
