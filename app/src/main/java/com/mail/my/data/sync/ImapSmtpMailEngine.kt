package com.mail.my.data.sync

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.Color
import com.mail.my.data.ai.SmartMailIntelligence
import com.mail.my.data.model.AttachmentDraft
import com.mail.my.data.model.LiveUpdateKind
import com.mail.my.data.model.MailAccount
import com.mail.my.data.model.MailAttachmentMeta
import com.mail.my.data.model.MailCategory
import com.mail.my.data.model.MailItem
import com.mail.my.data.model.MailSyncWindow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import kotlin.math.abs

data class MailServerPreset(
    val imapHost: String,
    val imapPort: Int,
    val smtpHost: String,
    val smtpPort: Int,
    val useStartTlsSmtp: Boolean
)

enum class MailServerFlag(val imapToken: String) {
    SEEN("\\Seen"),
    FLAGGED("\\Flagged"),
    DELETED("\\Deleted")
}

data class FullMessagePayload(
    val plainBody: String,
    val htmlBody: String?,
    val snippet: String,
    val attachments: List<MailAttachmentMeta>
)

/**
 * Phase 2 Production Native Android TLS IMAP4rev1 + SMTP Engine (v3.7):
 *  - Multi-folder auto-discovery (`LIST "" "*"`): Inbox, Sent, Drafts, Archive, Junk, Trash!
 *  - Real RFC 3501 `UID SEARCH SINCE <dd-MMM-yyyy>` honoring `MailSyncWindow` (1M/3M/6M/1Y/All).
 *  - Ultra-fast delta sync: skips re-downloading already-cached UIDs and updates flags in 1 shot!
 *  - Server-side `moveMessageOnServer()` for Trash & Archive + accurate `serverFolderName` tracking.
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

    suspend fun verifyConnection(
        email: String,
        password: String,
        imapHost: String,
        imapPort: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val client = NativeImapClient(imapHost.trim(), imapPort)
            try {
                client.connectAndLogin(email.trim(), password)
                client.selectMailbox("INBOX", readOnly = true)
                client.logout()
            } finally {
                client.closeQuietly()
            }
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun syncAccount(
        account: MailAccount,
        password: String,
        vipEmails: Set<String>,
        syncWindow: MailSyncWindow = MailSyncWindow.LAST_1_MONTH,
        existingCacheById: Map<String, MailItem> = emptyMap(),
        includeSecondaryFolders: Boolean = true
    ): Result<List<MailItem>> = withContext(Dispatchers.IO) {
        try {
            val host = account.imapHost.ifBlank { presetForProvider(account.provider, account.email).imapHost }
            val client = NativeImapClient(host, account.imapPort)
            val synced = mutableListOf<MailItem>()
            try {
                client.connectAndLogin(account.email, password)
                val folderMap = if (includeSecondaryFolders) {
                    discoverStandardFolders(client)
                } else {
                    linkedMapOf("Inbox" to "INBOX")
                }

                val sinceImapDate = syncWindow.daysBack?.let { days ->
                    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -days) }
                    SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(cal.time)
                }

                for ((uiFolder, serverFolder) in folderMap) {
                    runCatching {
                        val total = client.selectMailbox(serverFolder, readOnly = true)
                        if (total <= 0) return@runCatching

                        val cap = if (uiFolder == "Inbox") syncWindow.maxPerFolder else (syncWindow.maxPerFolder / 2).coerceIn(25, 120)
                        val matchingUids = client.uidSearchSince(sinceImapDate)
                            .sortedDescending()
                            .take(cap)

                        if (matchingUids.isEmpty()) return@runCatching

                        // Split into already-cached UIDs (fast flag refresh!) vs brand-new UIDs (full fetch!)
                        val newUids = mutableListOf<Long>()
                        val cachedUids = mutableListOf<Long>()
                        for (uid in matchingUids) {
                            val id = "imap_${account.id}_${uiFolder}_$uid"
                            val cached = existingCacheById[id]
                            if (cached != null && !cached.snippet.contains("&amp;")) {
                                cachedUids += uid
                            } else {
                                newUids += uid
                            }
                        }

                        // 1. Ultra-fast single-command FLAGS refresh for cached UIDs
                        if (cachedUids.isNotEmpty()) {
                            val flagsByUid = client.fetchUidFlags(cachedUids)
                            for (uid in cachedUids) {
                                val id = "imap_${account.id}_${uiFolder}_$uid"
                                val old = existingCacheById[id] ?: continue
                                val fl = flagsByUid[uid]?.uppercase(Locale.US)
                                synced += if (fl != null) {
                                    old.copy(
                                        isUnread = !fl.contains("\\SEEN"),
                                        isFlagged = fl.contains("\\FLAGGED"),
                                        serverFolderName = serverFolder
                                    )
                                } else old
                            }
                        }

                        // 2. Fetch envelopes + clean text/html for NEW UIDs in safe chunks of 25
                        for (chunk in newUids.chunked(25)) {
                            val envelopes = client.fetchHeadersAndStructureByUids(chunk)
                            for (env in envelopes) {
                                runCatching {
                                    synced += fetchAndMapEnvelope(
                                        client = client,
                                        account = account,
                                        uiFolder = uiFolder,
                                        serverFolder = serverFolder,
                                        env = env,
                                        vipEmails = vipEmails
                                    )
                                }
                            }
                        }
                    }
                }
                client.logout()
            } finally {
                client.closeQuietly()
            }
            Result.success(synced.sortedByDescending { it.receivedAtMillis })
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private fun discoverStandardFolders(client: NativeImapClient): LinkedHashMap<String, String> {
        val result = LinkedHashMap<String, String>()
        result["Inbox"] = "INBOX"
        val listed = runCatching { client.listMailboxes() }.getOrDefault(emptyList())
        if (listed.isEmpty()) return result

        fun matchFolder(specialAttr: String, names: List<String>): String? {
            listed.firstOrNull { (attrs, _) -> attrs.contains(specialAttr, ignoreCase = true) }?.let { return it.second }
            for (cand in names) {
                listed.firstOrNull { (_, name) ->
                    val tail = name.substringAfterLast('/').substringAfterLast('.').trim()
                    name.equals(cand, true) || tail.equals(cand, true)
                }?.let { return it.second }
            }
            return null
        }

        matchFolder("\\Sent", listOf("Sent", "Sent Items", "Sent Mail", "Sent Messages"))?.let { result["Sent"] = it }
        matchFolder("\\Drafts", listOf("Drafts", "Draft"))?.let { result["Drafts"] = it }
        matchFolder("\\Archive", listOf("Archive", "Archives", "All Mail"))?.let { result["Archive"] = it }
        matchFolder("\\Junk", listOf("Junk", "Spam", "Junk Email", "Bulk Mail"))?.let { result["Junk"] = it }
        matchFolder("\\Trash", listOf("Trash", "Deleted Items", "Deleted Messages", "Bin"))?.let { result["Trash"] = it }
        return result
    }

    private fun fetchAndMapEnvelope(
        client: NativeImapClient,
        account: MailAccount,
        uiFolder: String,
        serverFolder: String,
        env: RawEnvelope,
        vipEmails: Set<String>
    ): MailItem {
        val parts = parseBodyStructure(env.bodyStructure)
        val plainPart = parts.firstOrNull { !it.isAttachment && it.mimeType == "text/plain" }
        val htmlPart = parts.firstOrNull { !it.isAttachment && it.mimeType == "text/html" }
        val attachments = parts.filter { it.isAttachment }.map { p ->
            MailAttachmentMeta(
                partId = p.sectionId,
                name = p.filename ?: "Attachment",
                mimeType = p.mimeType,
                sizeLabel = formatByteSize(p.sizeBytes),
                encoding = p.encoding
            )
        }

        var plainBody = ""
        var htmlBody: String? = null
        var loadedFull = false

        if (plainPart != null || htmlPart != null) {
            if (plainPart != null) {
                val rawP = client.fetchUidSection(env.uid, plainPart.sectionId, maxBytes = 65_536)
                if (!rawP.isNullOrBlank()) {
                    plainBody = sanitizePlainText(decodeMimeText(rawP, plainPart.encoding, plainPart.charset))
                }
            }
            if (htmlPart != null) {
                val rawH = client.fetchUidSection(env.uid, htmlPart.sectionId, maxBytes = 196_608)
                if (!rawH.isNullOrBlank()) {
                    val decodedH = decodeMimeText(rawH, htmlPart.encoding, htmlPart.charset)
                    if (decodedH.isNotBlank()) {
                        htmlBody = sanitizeHtmlForViewer(decodedH)
                        if (plainBody.isBlank()) {
                            plainBody = sanitizePlainText(stripHtmlToPlain(decodedH))
                        }
                        loadedFull = !decodedH.contains("cid:", ignoreCase = true)
                    }
                }
            } else if (plainBody.isNotBlank()) {
                loadedFull = true
            }
        } else {
            val rawText = client.fetchUidSection(env.uid, "TEXT", maxBytes = 98_304).orEmpty()
            val hdrs = parseHeaders(env.headerBlock)
            val parsed = parseRecursiveMimeFallback(
                rawBody = rawText,
                contentType = hdrs["content-type"].orEmpty(),
                transferEncoding = hdrs["content-transfer-encoding"].orEmpty()
            )
            plainBody = parsed.plainBody
            htmlBody = parsed.htmlBody
            loadedFull = true
        }

        return buildMailItem(
            account = account,
            folderName = uiFolder,
            serverFolderName = serverFolder,
            env = env,
            plainBody = plainBody,
            htmlBody = htmlBody,
            attachments = attachments,
            fullBodyLoaded = loadedFull,
            vipEmails = vipEmails
        )
    }

    suspend fun fetchFullMessage(
        account: MailAccount,
        password: String,
        serverUid: Long,
        serverFolderName: String = "INBOX"
    ): Result<FullMessagePayload> = withContext(Dispatchers.IO) {
        try {
            val host = account.imapHost.ifBlank { presetForProvider(account.provider, account.email).imapHost }
            val client = NativeImapClient(host, account.imapPort)
            try {
                client.connectAndLogin(account.email, password)
                client.selectMailbox(serverFolderName.ifBlank { "INBOX" }, readOnly = true)
                val env = client.fetchSingleHeaderAndStructure(serverUid)
                    ?: throw IOException("Message UID $serverUid not found in $serverFolderName")
                val parts = parseBodyStructure(env.bodyStructure)

                val plainPart = parts.firstOrNull { !it.isAttachment && it.mimeType == "text/plain" }
                val htmlPart = parts.firstOrNull { !it.isAttachment && it.mimeType == "text/html" }
                val inlineImages = parts.filter { !it.contentId.isNullOrBlank() && it.mimeType.startsWith("image/") && it.sizeBytes <= 384_000L }.take(6)
                val attachments = parts.filter { it.isAttachment }.map { p ->
                    MailAttachmentMeta(
                        partId = p.sectionId,
                        name = p.filename ?: "Attachment",
                        mimeType = p.mimeType,
                        sizeLabel = formatByteSize(p.sizeBytes),
                        encoding = p.encoding
                    )
                }

                var plainBody = ""
                var htmlBody: String? = null

                if (plainPart != null) {
                    val rawP = client.fetchUidSection(serverUid, plainPart.sectionId, maxBytes = 131_072)
                    if (!rawP.isNullOrBlank()) {
                        plainBody = sanitizePlainText(decodeMimeText(rawP, plainPart.encoding, plainPart.charset))
                    }
                }
                if (htmlPart != null) {
                    val rawH = client.fetchUidSection(serverUid, htmlPart.sectionId, maxBytes = 524_288)
                    if (!rawH.isNullOrBlank()) {
                        var decodedH = decodeMimeText(rawH, htmlPart.encoding, htmlPart.charset)
                        if (decodedH.contains("cid:", ignoreCase = true) && inlineImages.isNotEmpty()) {
                            for (img in inlineImages) {
                                val cid = img.contentId ?: continue
                                if (!decodedH.contains(cid, ignoreCase = true)) continue
                                val rawImg = client.fetchUidSection(serverUid, img.sectionId, maxBytes = 384_000) ?: continue
                                val imgBytes = decodeMimeBytes(rawImg, img.encoding)
                                if (imgBytes.isNotEmpty()) {
                                    val b64 = Base64.encodeToString(imgBytes, Base64.NO_WRAP)
                                    val dataUri = "data:${img.mimeType};base64,$b64"
                                    decodedH = decodedH.replace("cid:$cid", dataUri, ignoreCase = true)
                                }
                            }
                        }
                        htmlBody = sanitizeHtmlForViewer(decodedH)
                        if (plainBody.isBlank()) {
                            plainBody = sanitizePlainText(stripHtmlToPlain(decodedH))
                        }
                    }
                }

                if (plainBody.isBlank() && htmlBody.isNullOrBlank()) {
                    val rawText = client.fetchUidSection(serverUid, "TEXT", maxBytes = 262_144).orEmpty()
                    val hdrs = parseHeaders(env.headerBlock)
                    val parsed = parseRecursiveMimeFallback(
                        rawBody = rawText,
                        contentType = hdrs["content-type"].orEmpty(),
                        transferEncoding = hdrs["content-transfer-encoding"].orEmpty()
                    )
                    plainBody = parsed.plainBody
                    htmlBody = parsed.htmlBody
                }

                client.logout()
                val finalPlain = plainBody.trim().ifBlank { "(No text content)" }
                val snippet = finalPlain.replace(Regex("\\s+"), " ").take(140)
                Result.success(FullMessagePayload(finalPlain, htmlBody, snippet, attachments))
            } finally {
                client.closeQuietly()
            }
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun downloadAttachment(
        context: Context,
        account: MailAccount,
        password: String,
        serverUid: Long,
        meta: MailAttachmentMeta,
        serverFolderName: String = "INBOX"
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val host = account.imapHost.ifBlank { presetForProvider(account.provider, account.email).imapHost }
            val client = NativeImapClient(host, account.imapPort)
            try {
                client.connectAndLogin(account.email, password)
                client.selectMailbox(serverFolderName.ifBlank { "INBOX" }, readOnly = true)
                val raw = client.fetchUidSection(serverUid, meta.partId, maxBytes = 10 * 1024 * 1024)
                    ?: throw IOException("Attachment data not found")
                val bytes = decodeMimeBytes(raw, meta.encoding)
                client.logout()
                val dir = File(context.cacheDir, "mail_attachments").apply { mkdirs() }
                val safeName = meta.name.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "attachment_$serverUid" }
                val outFile = File(dir, "${serverUid}_$safeName")
                outFile.writeBytes(bytes)
                Result.success(outFile)
            } finally {
                client.closeQuietly()
            }
        } catch (t: Throwable) {
            Result.failure(t)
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
        try {
            val host = account.smtpHost.ifBlank { presetForProvider(account.provider, account.email).smtpHost }
            val port = account.smtpPort
            val startTls = account.useStartTlsSmtp || port == 587
            val smtp = NativeSmtpClient(host, port, startTls)
            try {
                smtp.connectAndAuth(account.email, password)
                val recipients = parseAddressList(to) + parseAddressList(cc) + parseAddressList(bcc)
                if (recipients.isEmpty()) throw IOException("No valid recipient email address")
                val mimeBytes = buildMimeMessage(context, account, to, cc, subject, body, attachments)
                smtp.sendData(account.email, recipients, mimeBytes)
                smtp.quit()
            } finally {
                smtp.closeQuietly()
            }
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun syncFlagToServer(
        account: MailAccount,
        password: String,
        serverUid: Long,
        flag: MailServerFlag,
        value: Boolean,
        serverFolderName: String = "INBOX"
    ) = withContext(Dispatchers.IO) {
        if (!account.isLiveConnected || serverUid <= 0L) return@withContext
        runCatching {
            val host = account.imapHost.ifBlank { presetForProvider(account.provider, account.email).imapHost }
            val client = NativeImapClient(host, account.imapPort)
            try {
                client.connectAndLogin(account.email, password)
                client.selectMailbox(serverFolderName.ifBlank { "INBOX" }, readOnly = false)
                client.setUidFlag(serverUid, flag.imapToken, value)
                client.logout()
            } finally {
                client.closeQuietly()
            }
        }
    }

    suspend fun moveMessageOnServer(
        account: MailAccount,
        password: String,
        serverUid: Long,
        fromServerFolder: String,
        targetUiFolder: String
    ) = withContext(Dispatchers.IO) {
        if (!account.isLiveConnected || serverUid <= 0L) return@withContext
        runCatching {
            val host = account.imapHost.ifBlank { presetForProvider(account.provider, account.email).imapHost }
            val client = NativeImapClient(host, account.imapPort)
            try {
                client.connectAndLogin(account.email, password)
                val map = discoverStandardFolders(client)
                val destFolder = map[targetUiFolder] ?: return@runCatching
                if (destFolder.equals(fromServerFolder, ignoreCase = true)) return@runCatching
                client.selectMailbox(fromServerFolder.ifBlank { "INBOX" }, readOnly = false)
                client.copyAndDeleteUid(serverUid, destFolder)
                client.logout()
            } finally {
                client.closeQuietly()
            }
        }
    }

    private fun openPlainSocket(host: String, port: Int): Socket {
        val s = Socket()
        s.connect(InetSocketAddress(host, port), 15_000)
        s.soTimeout = 24_000
        return s
    }

    private fun upgradeToTls(rawSocket: Socket, host: String, port: Int): SSLSocket {
        val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
        val ssl = factory.createSocket(rawSocket, host, port, true) as SSLSocket
        ssl.soTimeout = 24_000
        val supported = ssl.supportedProtocols.orEmpty().toSet()
        val preferred = listOf("TLSv1.3", "TLSv1.2").filter { it in supported }
        if (preferred.isNotEmpty()) {
            ssl.enabledProtocols = preferred.toTypedArray()
        }
        runCatching {
            val params = ssl.sslParameters
            params.endpointIdentificationAlgorithm = "HTTPS"
            ssl.sslParameters = params
        }
        ssl.startHandshake()
        return ssl
    }

    private data class RawEnvelope(
        val uid: Long,
        val flags: String,
        val internalDate: String,
        val bodyStructure: String,
        val headerBlock: String
    )

    private class NativeImapClient(
        private val host: String,
        private val port: Int
    ) {
        private var socket: Socket? = null
        private var input: BufferedInputStream? = null
        private var output: BufferedOutputStream? = null
        private var tagSeq = 0

        private fun nextTag(): String = "A%03d".format(++tagSeq)

        private fun resetStreams(s: Socket) {
            socket = s
            input = BufferedInputStream(s.getInputStream(), 32 * 1024)
            output = BufferedOutputStream(s.getOutputStream(), 8 * 1024)
        }

        private fun readAsciiLine(): String {
            val inp = input ?: throw IOException("IMAP stream closed")
            val baos = ByteArrayOutputStream(128)
            while (true) {
                val b = inp.read()
                if (b == -1) {
                    if (baos.size() == 0) throw IOException("Server closed IMAP connection unexpectedly")
                    break
                }
                if (b == '\n'.code) break
                if (b != '\r'.code) baos.write(b)
            }
            return baos.toString(Charsets.ISO_8859_1.name())
        }

        private fun readExactBytes(count: Int): ByteArray {
            val inp = input ?: throw IOException("IMAP stream closed")
            val buf = ByteArray(count)
            var read = 0
            while (read < count) {
                val n = inp.read(buf, read, count - read)
                if (n == -1) throw IOException("Unexpected EOF while reading IMAP literal ($read/$count)")
                read += n
            }
            return buf
        }

        private fun sendRaw(text: String) {
            val out = output ?: throw IOException("IMAP stream closed")
            out.write(text.toByteArray(Charsets.UTF_8))
            out.flush()
        }

        private fun readUntilTag(tag: String): Pair<String, List<String>> {
            val lines = mutableListOf<String>()
            while (true) {
                val line = readAsciiLine()
                if (line.startsWith("$tag ")) return line to lines
                lines += line
            }
        }

        private fun quoteImap(value: String): String =
            "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

        private fun needsLiteral(value: String): Boolean =
            value.any { it == '\r' || it == '\n' || it == '"' || it == '\\' || it.code > 126 }

        fun connectAndLogin(email: String, password: String) {
            val raw = openPlainSocket(host, port)
            val useDirectSsl = port != 143
            if (useDirectSsl) resetStreams(upgradeToTls(raw, host, port)) else resetStreams(raw)

            val greeting = readAsciiLine()
            if (!greeting.startsWith("* OK", ignoreCase = true) && !greeting.startsWith("* PREAUTH", ignoreCase = true)) {
                throw IOException("Unexpected IMAP greeting: $greeting")
            }

            if (!useDirectSsl) {
                val tTls = nextTag()
                sendRaw("$tTls STARTTLS\r\n")
                val (tlsStatus, _) = readUntilTag(tTls)
                if (!tlsStatus.startsWith("$tTls OK", ignoreCase = true)) {
                    throw IOException("STARTTLS rejected: $tlsStatus")
                }
                resetStreams(upgradeToTls(raw, host, port))
            }

            val loginTag = nextTag()
            val loginResult = if (needsLiteral(email) || needsLiteral(password)) {
                val userBytes = email.toByteArray(Charsets.UTF_8)
                val passBytes = password.toByteArray(Charsets.UTF_8)
                sendRaw("$loginTag LOGIN {${userBytes.size}}\r\n")
                val cont1 = readAsciiLine()
                if (!cont1.startsWith("+")) throw IOException("LOGIN rejected: $cont1")
                output!!.write(userBytes)
                sendRaw(" {${passBytes.size}}\r\n")
                val cont2 = readAsciiLine()
                if (!cont2.startsWith("+")) throw IOException("LOGIN rejected: $cont2")
                output!!.write(passBytes)
                sendRaw("\r\n")
                readUntilTag(loginTag).first
            } else {
                sendRaw("$loginTag LOGIN ${quoteImap(email)} ${quoteImap(password)}\r\n")
                readUntilTag(loginTag).first
            }

            if (loginResult.startsWith("$loginTag OK", ignoreCase = true)) return

            val authTag = nextTag()
            val plainPayload = "\u0000$email\u0000$password".toByteArray(Charsets.UTF_8)
            val b64 = Base64.encodeToString(plainPayload, Base64.NO_WRAP)
            sendRaw("$authTag AUTHENTICATE PLAIN\r\n")
            val challenge = readAsciiLine()
            if (challenge.startsWith("+")) {
                sendRaw("$b64\r\n")
                val (authStatus, _) = readUntilTag(authTag)
                if (authStatus.startsWith("$authTag OK", ignoreCase = true)) return
                val cleanErr = authStatus.removePrefix(authTag).trim()
                throw IOException(cleanErr.ifBlank { "Invalid username or password" })
            }

            val cleanLoginErr = loginResult.removePrefix(loginTag).trim()
            throw IOException(cleanLoginErr.ifBlank { "Authentication failed" })
        }

        fun listMailboxes(): List<Pair<String, String>> {
            val tag = nextTag()
            sendRaw("$tag LIST \"\" \"*\"\r\n")
            val (_, lines) = readUntilTag(tag)
            val out = mutableListOf<Pair<String, String>>()
            val re = Regex("""^\*\s+LIST\s+\(([^)]*)\)\s+(?:"[^"]*"|NIL)\s+(.+)$""", RegexOption.IGNORE_CASE)
            for (ln in lines) {
                val m = re.find(ln) ?: continue
                val attrs = m.groupValues[1]
                if (attrs.contains("\\Noselect", ignoreCase = true)) continue
                val name = m.groupValues[2].trim().trim('"')
                if (name.isNotBlank()) out += (attrs to name)
            }
            return out
        }

        fun selectMailbox(mailbox: String, readOnly: Boolean = true): Int {
            val tag = nextTag()
            val cmd = if (readOnly) "EXAMINE" else "SELECT"
            sendRaw("$tag $cmd ${quoteImap(mailbox)}\r\n")
            val (status, lines) = readUntilTag(tag)
            if (!status.startsWith("$tag OK", ignoreCase = true)) {
                throw IOException("Could not open $mailbox: ${status.removePrefix(tag).trim()}")
            }
            var exists = 0
            val existsRegex = Regex("""^\*\s+(\d+)\s+EXISTS\b""", RegexOption.IGNORE_CASE)
            for (ln in lines) {
                existsRegex.find(ln)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { exists = it }
            }
            return exists
        }

        fun uidSearchSince(sinceImapDate: String?): List<Long> {
            val tag = nextTag()
            val criteria = if (sinceImapDate != null) "SINCE $sinceImapDate" else "ALL"
            sendRaw("$tag UID SEARCH $criteria\r\n")
            val (_, lines) = readUntilTag(tag)
            val uids = mutableListOf<Long>()
            for (ln in lines) {
                if (ln.startsWith("* SEARCH", ignoreCase = true)) {
                    ln.removePrefix("* SEARCH").removePrefix("* search").trim()
                        .split(Regex("\\s+"))
                        .mapNotNull { it.toLongOrNull() }
                        .forEach { uids += it }
                }
            }
            return uids
        }

        fun fetchUidFlags(uids: List<Long>): Map<Long, String> {
            if (uids.isEmpty()) return emptyMap()
            val out = LinkedHashMap<Long, String>()
            for (chunk in uids.chunked(60)) {
                val tag = nextTag()
                val set = chunk.joinToString(",")
                sendRaw("$tag UID FETCH $set (UID FLAGS)\r\n")
                val (_, lines) = readUntilTag(tag)
                for (ln in lines) {
                    val u = Regex("""\bUID\s+(\d+)""", RegexOption.IGNORE_CASE).find(ln)?.groupValues?.getOrNull(1)?.toLongOrNull()
                    val f = Regex("""\bFLAGS\s*\(([^)]*)\)""", RegexOption.IGNORE_CASE).find(ln)?.groupValues?.getOrNull(1)
                    if (u != null && f != null) out[u] = f
                }
            }
            return out
        }

        fun fetchHeadersAndStructureByUids(uids: List<Long>): List<RawEnvelope> {
            if (uids.isEmpty()) return emptyList()
            val tag = nextTag()
            val set = uids.joinToString(",")
            val cmd = "$tag UID FETCH $set (UID FLAGS INTERNALDATE BODYSTRUCTURE BODY.PEEK[HEADER.FIELDS (FROM TO CC SUBJECT DATE LIST-UNSUBSCRIBE CONTENT-TYPE CONTENT-TRANSFER-ENCODING)])\r\n"
            sendRaw(cmd)
            return readEnvelopesUntilTag(tag)
        }

        fun fetchSingleHeaderAndStructure(uid: Long): RawEnvelope? =
            fetchHeadersAndStructureByUids(listOf(uid)).firstOrNull()

        private fun readEnvelopesUntilTag(tag: String): List<RawEnvelope> {
            val results = mutableListOf<RawEnvelope>()
            val literalSizeRe = Regex("""\{(\d+)\}\s*$""")

            var curUid = -1L
            var curFlags = ""
            var curDate = ""
            var curMetaLines = StringBuilder()
            var curHeader = ""
            var inFetch = false

            fun flushCurrent() {
                if (inFetch && curUid > 0L) {
                    val bs = extractBodyStructureExpr(curMetaLines.toString())
                    results += RawEnvelope(curUid, curFlags, curDate, bs, curHeader)
                }
                curUid = -1L
                curFlags = ""
                curDate = ""
                curMetaLines = StringBuilder()
                curHeader = ""
                inFetch = false
            }

            while (true) {
                val line = readAsciiLine()
                if (line.startsWith("$tag ")) {
                    flushCurrent()
                    break
                }
                if (line.startsWith("* ") && line.contains(" FETCH ", ignoreCase = true)) {
                    flushCurrent()
                    inFetch = true
                }
                if (inFetch) {
                    curMetaLines.append(line).append(' ')
                    Regex("""\bUID\s+(\d+)""", RegexOption.IGNORE_CASE).find(line)?.groupValues?.getOrNull(1)?.toLongOrNull()?.let { curUid = it }
                    Regex("""\bFLAGS\s*\(([^)]*)\)""", RegexOption.IGNORE_CASE).find(line)?.groupValues?.getOrNull(1)?.let { curFlags = it }
                    Regex("""\bINTERNALDATE\s+"([^"]+)"""", RegexOption.IGNORE_CASE).find(line)?.groupValues?.getOrNull(1)?.let { curDate = it }

                    val litMatch = literalSizeRe.find(line)
                    if (litMatch != null) {
                        val size = litMatch.groupValues[1].toIntOrNull() ?: 0
                        val bytes = if (size > 0) readExactBytes(size) else ByteArray(0)
                        val text = String(bytes, Charsets.UTF_8)
                        if (line.contains("HEADER.FIELDS", ignoreCase = true)) {
                            curHeader = text
                        } else {
                            curMetaLines.append('"').append(text.replace("\"", "")).append("\" ")
                        }
                    }
                }
            }
            return results
        }

        fun fetchUidSection(uid: Long, section: String, maxBytes: Int): String? {
            val tag = nextTag()
            val cmd = "$tag UID FETCH $uid (BODY.PEEK[$section]<0.$maxBytes>)\r\n"
            sendRaw(cmd)
            val literalSizeRe = Regex("""\{(\d+)\}\s*$""")
            var payload: String? = null
            while (true) {
                val line = readAsciiLine()
                if (line.startsWith("$tag ")) break
                val litMatch = literalSizeRe.find(line)
                if (litMatch != null) {
                    val size = litMatch.groupValues[1].toIntOrNull() ?: 0
                    val bytes = if (size > 0) readExactBytes(size) else ByteArray(0)
                    payload = String(bytes, Charsets.ISO_8859_1)
                }
            }
            return payload
        }

        fun setUidFlag(uid: Long, flagToken: String, add: Boolean) {
            val tag = nextTag()
            val op = if (add) "+FLAGS.SILENT" else "-FLAGS.SILENT"
            sendRaw("$tag UID STORE $uid $op ($flagToken)\r\n")
            readUntilTag(tag)
        }

        fun copyAndDeleteUid(uid: Long, destFolder: String) {
            val tCopy = nextTag()
            sendRaw("$tCopy UID COPY $uid ${quoteImap(destFolder)}\r\n")
            val (copyStatus, _) = readUntilTag(tCopy)
            if (copyStatus.startsWith("$tCopy OK", ignoreCase = true)) {
                setUidFlag(uid, "\\Deleted", true)
                val tExp = nextTag()
                sendRaw("$tExp EXPUNGE\r\n")
                readUntilTag(tExp)
            }
        }

        fun logout() {
            runCatching {
                val tag = nextTag()
                sendRaw("$tag LOGOUT\r\n")
                readUntilTag(tag)
            }
        }

        fun closeQuietly() {
            runCatching { socket?.close() }
            socket = null
            input = null
            output = null
        }
    }

    private data class MimePartSpec(
        val sectionId: String,
        val mimeType: String,
        val charset: String,
        val encoding: String,
        val sizeBytes: Long,
        val contentId: String?,
        val filename: String?,
        val isAttachment: Boolean
    )

    private sealed interface SExpr {
        data class Str(val value: String?) : SExpr
        data class Lst(val items: List<SExpr>) : SExpr
    }

    private fun extractBodyStructureExpr(meta: String): String {
        val idx = meta.indexOf("BODYSTRUCTURE", ignoreCase = true)
        if (idx < 0) return ""
        val start = meta.indexOf('(', idx)
        if (start < 0) return ""
        var depth = 0
        var inQuote = false
        var esc = false
        for (i in start until meta.length) {
            val ch = meta[i]
            if (inQuote) {
                if (esc) esc = false
                else if (ch == '\\') esc = true
                else if (ch == '"') inQuote = false
            } else {
                when (ch) {
                    '"' -> inQuote = true
                    '(' -> depth++
                    ')' -> {
                        depth--
                        if (depth == 0) return meta.substring(start, i + 1)
                    }
                }
            }
        }
        return ""
    }

    private fun parseBodyStructure(expr: String): List<MimePartSpec> {
        if (expr.isBlank()) return emptyList()
        var pos = 0
        val n = expr.length

        fun skipWs() { while (pos < n && expr[pos].isWhitespace()) pos++ }

        fun readExpr(): SExpr? {
            skipWs()
            if (pos >= n) return null
            return when (expr[pos]) {
                '(' -> {
                    pos++
                    val list = mutableListOf<SExpr>()
                    while (pos < n) {
                        skipWs()
                        if (pos < n && expr[pos] == ')') { pos++; break }
                        val child = readExpr() ?: break
                        list += child
                    }
                    SExpr.Lst(list)
                }
                '"' -> {
                    pos++
                    val sb = StringBuilder()
                    while (pos < n) {
                        val c = expr[pos++]
                        if (c == '\\' && pos < n) sb.append(expr[pos++])
                        else if (c == '"') break
                        else sb.append(c)
                    }
                    SExpr.Str(sb.toString())
                }
                else -> {
                    val start = pos
                    while (pos < n && !expr[pos].isWhitespace() && expr[pos] != '(' && expr[pos] != ')') pos++
                    val tok = expr.substring(start, pos)
                    if (tok.equals("NIL", ignoreCase = true)) SExpr.Str(null) else SExpr.Str(tok)
                }
            }
        }

        val root = readExpr() as? SExpr.Lst ?: return emptyList()
        val out = mutableListOf<MimePartSpec>()

        fun extractParamsMap(node: SExpr?): Map<String, String> {
            val lst = (node as? SExpr.Lst)?.items ?: return emptyMap()
            val map = LinkedHashMap<String, String>()
            var i = 0
            while (i + 1 < lst.size) {
                val k = (lst[i] as? SExpr.Str)?.value?.lowercase(Locale.US)
                val v = (lst[i + 1] as? SExpr.Str)?.value
                if (!k.isNullOrBlank() && v != null) map[k] = v
                i += 2
            }
            return map
        }

        fun walk(node: SExpr.Lst, prefix: String) {
            val items = node.items
            if (items.isEmpty()) return
            if (items[0] is SExpr.Lst) {
                var partIndex = 0
                for (child in items) {
                    if (child is SExpr.Lst) {
                        partIndex++
                        val sec = if (prefix.isEmpty()) "$partIndex" else "$prefix.$partIndex"
                        walk(child, sec)
                    } else break
                }
                return
            }

            val type = (items.getOrNull(0) as? SExpr.Str)?.value?.lowercase(Locale.US) ?: return
            val subtype = (items.getOrNull(1) as? SExpr.Str)?.value?.lowercase(Locale.US) ?: "plain"
            val params = extractParamsMap(items.getOrNull(2))
            val contentId = (items.getOrNull(3) as? SExpr.Str)?.value?.trim('<', '>')?.takeIf { it.isNotBlank() }
            val encoding = (items.getOrNull(5) as? SExpr.Str)?.value?.lowercase(Locale.US) ?: "7bit"
            val sizeBytes = (items.getOrNull(6) as? SExpr.Str)?.value?.toLongOrNull() ?: 0L

            var disposition: String? = null
            var dispFilename: String? = null
            for (k in 7 until items.size) {
                val cand = items[k] as? SExpr.Lst ?: continue
                val dName = (cand.items.getOrNull(0) as? SExpr.Str)?.value?.lowercase(Locale.US)
                if (dName == "attachment" || dName == "inline") {
                    disposition = dName
                    val dParams = extractParamsMap(cand.items.getOrNull(1))
                    dispFilename = dParams["filename"] ?: dParams["filename*"]
                    break
                }
            }

            val rawFilename = dispFilename ?: params["name"]
            val decodedFilename = rawFilename?.let { decodeRfc2047(it).trim() }?.takeIf { it.isNotBlank() }
            val mimeType = "$type/$subtype"
            val charset = params["charset"] ?: "UTF-8"
            val section = prefix.ifEmpty { "1" }

            val isInlineCidImage = type == "image" && contentId != null && disposition != "attachment"
            val isAttachment = disposition == "attachment" ||
                (decodedFilename != null && !isInlineCidImage && mimeType != "text/plain" && mimeType != "text/html")

            out += MimePartSpec(section, mimeType, charset, encoding, sizeBytes, contentId, decodedFilename, isAttachment)
        }

        walk(root, "")
        return out
    }

    private class NativeSmtpClient(
        private val host: String,
        private val port: Int,
        private val useStartTls: Boolean
    ) {
        private var socket: Socket? = null
        private var input: BufferedInputStream? = null
        private var output: BufferedOutputStream? = null

        private fun resetStreams(s: Socket) {
            socket = s
            input = BufferedInputStream(s.getInputStream(), 8 * 1024)
            output = BufferedOutputStream(s.getOutputStream(), 8 * 1024)
        }

        private fun readLine(): String {
            val inp = input ?: throw IOException("SMTP stream closed")
            val baos = ByteArrayOutputStream(128)
            while (true) {
                val b = inp.read()
                if (b == -1) {
                    if (baos.size() == 0) throw IOException("SMTP server closed connection")
                    break
                }
                if (b == '\n'.code) break
                if (b != '\r'.code) baos.write(b)
            }
            return baos.toString(Charsets.UTF_8.name())
        }

        private fun readReply(): Pair<Int, String> {
            val sb = StringBuilder()
            var code = 0
            while (true) {
                val ln = readLine()
                sb.append(ln).append('\n')
                if (ln.length >= 3) {
                    code = ln.substring(0, 3).toIntOrNull() ?: code
                    if (ln.length == 3 || ln[3] == ' ') break
                } else break
            }
            return code to sb.toString().trim()
        }

        private fun command(cmd: String): Pair<Int, String> {
            val out = output ?: throw IOException("SMTP stream closed")
            out.write((cmd + "\r\n").toByteArray(Charsets.UTF_8))
            out.flush()
            return readReply()
        }

        fun connectAndAuth(email: String, password: String) {
            val raw = openPlainSocket(host, port)
            if (useStartTls) resetStreams(raw) else resetStreams(upgradeToTls(raw, host, port))

            val (gCode, gMsg) = readReply()
            if (gCode !in 200..299) throw IOException("SMTP greeting failed: $gMsg")

            val (e1Code, e1Msg) = command("EHLO mymail.local")
            if (e1Code !in 200..299) throw IOException("EHLO failed: $e1Msg")

            if (useStartTls) {
                val (sCode, sMsg) = command("STARTTLS")
                if (sCode !in 200..299) throw IOException("SMTP STARTTLS failed: $sMsg")
                resetStreams(upgradeToTls(raw, host, port))
                val (e2Code, e2Msg) = command("EHLO mymail.local")
                if (e2Code !in 200..299) throw IOException("Post-TLS EHLO failed: $e2Msg")
            }

            val plainB64 = Base64.encodeToString("\u0000$email\u0000$password".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            val (pCode, _) = command("AUTH PLAIN $plainB64")
            if (pCode in 200..299) return

            val (l1Code, l1Msg) = command("AUTH LOGIN")
            if (l1Code != 334) throw IOException("SMTP Auth rejected: $l1Msg")
            val (l2Code, l2Msg) = command(Base64.encodeToString(email.toByteArray(Charsets.UTF_8), Base64.NO_WRAP))
            if (l2Code != 334) throw IOException("SMTP Username rejected: $l2Msg")
            val (l3Code, l3Msg) = command(Base64.encodeToString(password.toByteArray(Charsets.UTF_8), Base64.NO_WRAP))
            if (l3Code !in 200..299) throw IOException("SMTP Password rejected: $l3Msg")
        }

        fun sendData(fromEmail: String, recipients: List<String>, mimeBytes: ByteArray) {
            val (fCode, fMsg) = command("MAIL FROM:<$fromEmail>")
            if (fCode !in 200..299) throw IOException("MAIL FROM failed: $fMsg")

            for (rcpt in recipients) {
                val (rCode, rMsg) = command("RCPT TO:<$rcpt>")
                if (rCode !in 200..299) throw IOException("RCPT TO <$rcpt> failed: $rMsg")
            }

            val (dCode, dMsg) = command("DATA")
            if (dCode != 354) throw IOException("DATA rejected: $dMsg")

            val out = output ?: throw IOException("SMTP stream closed")
            val text = String(mimeBytes, Charsets.UTF_8)
            val stuffed = text.replace("\r\n.", "\r\n..").let { if (it.startsWith(".")) ".$it" else it }
            out.write(stuffed.toByteArray(Charsets.UTF_8))
            out.write("\r\n.\r\n".toByteArray(Charsets.UTF_8))
            out.flush()

            val (okCode, okMsg) = readReply()
            if (okCode !in 200..299) throw IOException("Message delivery rejected: $okMsg")
        }

        fun quit() { runCatching { command("QUIT") } }

        fun closeQuietly() {
            runCatching { socket?.close() }
            socket = null
            input = null
            output = null
        }
    }

    private fun safeCharset(name: String): Charset = runCatching {
        Charset.forName(name.trim().trim('"'))
    }.getOrDefault(Charsets.UTF_8)

    private fun decodeMimeBytes(rawIso: String, encoding: String): ByteArray {
        val enc = encoding.lowercase(Locale.US)
        return when {
            enc.contains("base64") -> runCatching {
                val clean = rawIso.filter { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' || it == '+' || it == '/' || it == '=' }
                Base64.decode(clean, Base64.DEFAULT)
            }.getOrDefault(rawIso.toByteArray(Charsets.ISO_8859_1))
            enc.contains("quoted-printable") -> decodeQuotedPrintableBytes(rawIso)
            else -> rawIso.toByteArray(Charsets.ISO_8859_1)
        }
    }

    private fun decodeMimeText(rawIso: String, encoding: String, charsetName: String): String {
        val bytes = decodeMimeBytes(rawIso, encoding)
        return String(bytes, safeCharset(charsetName))
    }

    private fun decodeQuotedPrintableBytes(text: String): ByteArray {
        val unfolded = text.replace("=\r\n", "").replace("=\n", "")
        val out = ByteArrayOutputStream(unfolded.length)
        var i = 0
        while (i < unfolded.length) {
            val c = unfolded[i]
            if (c == '=' && i + 2 < unfolded.length) {
                val hex = unfolded.substring(i + 1, i + 3)
                val byteVal = hex.toIntOrNull(16)
                if (byteVal != null) {
                    out.write(byteVal)
                    i += 3
                    continue
                }
            }
            out.write(c.code and 0xFF)
            i += 1
        }
        return out.toByteArray()
    }

    private data class FallbackParsed(val plainBody: String, val htmlBody: String?)

    private fun parseRecursiveMimeFallback(
        rawBody: String,
        contentType: String,
        transferEncoding: String,
        depth: Int = 0
    ): FallbackParsed {
        if (depth > 5) return FallbackParsed(sanitizePlainText(rawBody), null)
        val boundary = Regex("""boundary\s*=\s*"?([^";\r\n]+)"?""", RegexOption.IGNORE_CASE)
            .find(contentType)?.groupValues?.getOrNull(1)?.trim()
            ?: Regex("""boundary\s*=\s*"?([^";\r\n]+)"?""", RegexOption.IGNORE_CASE)
                .find(rawBody.take(1500))?.groupValues?.getOrNull(1)?.trim()

        if (!boundary.isNullOrBlank()) {
            var foundPlain: String? = null
            var foundHtml: String? = null
            for (part in rawBody.split("--$boundary")) {
                val trimmed = part.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("--")) continue
                val splitIdx = trimmed.indexOf("\r\n\r\n").takeIf { it >= 0 }
                    ?: trimmed.indexOf("\n\n").takeIf { it >= 0 }
                    ?: continue
                val hdrText = trimmed.substring(0, splitIdx)
                val bodyText = trimmed.substring(splitIdx).trim()
                val pHdrs = parseHeaders(hdrText)
                val ct = pHdrs["content-type"].orEmpty()
                val cte = pHdrs["content-transfer-encoding"].orEmpty()
                val disp = pHdrs["content-disposition"].orEmpty()
                if (disp.contains("attachment", true)) continue
                val cs = Regex("""charset\s*=\s*"?([^";\s]+)"?""", RegexOption.IGNORE_CASE).find(ct)?.groupValues?.getOrNull(1) ?: "UTF-8"

                when {
                    ct.contains("multipart/", true) -> {
                        val nested = parseRecursiveMimeFallback(bodyText, ct, cte, depth + 1)
                        if (foundPlain.isNullOrBlank() && nested.plainBody.isNotBlank()) foundPlain = nested.plainBody
                        if (foundHtml.isNullOrBlank() && !nested.htmlBody.isNullOrBlank()) foundHtml = nested.htmlBody
                    }
                    ct.contains("text/plain", true) && foundPlain == null -> {
                        foundPlain = sanitizePlainText(decodeMimeText(bodyText, cte, cs))
                    }
                    ct.contains("text/html", true) && foundHtml == null -> {
                        val dec = decodeMimeText(bodyText, cte, cs)
                        foundHtml = sanitizeHtmlForViewer(dec)
                    }
                }
            }
            val plain = foundPlain?.takeIf { it.isNotBlank() }
                ?: foundHtml?.let { sanitizePlainText(stripHtmlToPlain(it)) }.orEmpty()
            return FallbackParsed(plain, foundHtml)
        }

        val cs = Regex("""charset\s*=\s*"?([^";\s]+)"?""", RegexOption.IGNORE_CASE).find(contentType)?.groupValues?.getOrNull(1) ?: "UTF-8"
        val decoded = decodeMimeText(rawBody, transferEncoding, cs)
        return if (contentType.contains("text/html", true) || decoded.contains("<html", true) || decoded.contains("<body", true) || decoded.contains("<table", true)) {
            val cleanHtml = sanitizeHtmlForViewer(decoded)
            FallbackParsed(sanitizePlainText(stripHtmlToPlain(decoded)), cleanHtml)
        } else {
            FallbackParsed(sanitizePlainText(decoded), null)
        }
    }

    private fun sanitizeHtmlForViewer(html: String): String = html
        .replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), "")
        .replace(Regex("<!--\\[if[\\s\\S]*?<!\\[endif\\]-->", RegexOption.IGNORE_CASE), "")
        .replace(Regex("<xml[\\s\\S]*?</xml>", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\son[a-z]+\s*=\s*"[^"]*"""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\son[a-z]+\s*=\s*'[^']*'""", RegexOption.IGNORE_CASE), "")
        .trim()

    private fun stripHtmlToPlain(html: String): String = html
        .replace(Regex("<!--\\[if[\\s\\S]*?<!\\[endif\\]-->", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("<!--[\\s\\S]*?-->"), " ")
        .replace(Regex("<head[\\s\\S]*?</head>", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("<xml[\\s\\S]*?</xml>", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("</p>|</div>|</tr>|</li>|</h[1-6]>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<[^>]+>"), " ")
        .let { decodeHtmlEntities(it) }

    private fun decodeHtmlEntities(s: String): String {
        val base = s
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&rsquo;", "’")
            .replace("&lsquo;", "‘")
            .replace("&rdquo;", "”")
            .replace("&ldquo;", "“")
            .replace("&ndash;", "–")
            .replace("&mdash;", "—")
        return Regex("""&#(x?[0-9a-fA-F]+);""").replace(base) { m ->
            val raw = m.groupValues[1]
            val code = if (raw.startsWith("x", true)) raw.drop(1).toIntOrNull(16) else raw.toIntOrNull(10)
            if (code != null && code in 32..0xFFFF) code.toChar().toString() else " "
        }
    }

    private fun sanitizePlainText(text: String): String {
        val decoded = decodeHtmlEntities(text)
        val out = StringBuilder()
        var inMimeHeaderBlock = false
        for (rawLine in decoded.lines()) {
            val line = rawLine.trimEnd('\r')
            val trimmed = line.trim()

            if (trimmed.startsWith("--") && trimmed.length >= 10 && !trimmed.contains(' ')) {
                inMimeHeaderBlock = true
                continue
            }
            if (inMimeHeaderBlock) {
                if (trimmed.isEmpty()) inMimeHeaderBlock = false
                continue
            }
            if (trimmed.startsWith("Content-Type:", true) ||
                trimmed.startsWith("Content-Transfer-Encoding:", true) ||
                trimmed.startsWith("Content-Disposition:", true) ||
                trimmed.startsWith("Content-ID:", true) ||
                trimmed.startsWith("X-Attachment-Id:", true)
            ) {
                continue
            }
            if (trimmed.length >= 52 && !trimmed.contains(' ') && trimmed.all {
                    it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' || it == '+' || it == '/' || it == '='
                }
            ) {
                continue
            }
            out.append(trimmed).append('\n')
        }
        return out.toString()
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    private fun buildMailItem(
        account: MailAccount,
        folderName: String,
        serverFolderName: String,
        env: RawEnvelope,
        plainBody: String,
        htmlBody: String?,
        attachments: List<MailAttachmentMeta>,
        fullBodyLoaded: Boolean,
        vipEmails: Set<String>
    ): MailItem {
        val headers = parseHeaders(env.headerBlock)
        val fromRaw = decodeRfc2047(headers["from"].orEmpty())
        val (senderName, senderEmail) = parseSender(fromRaw)
        val toEmails = decodeRfc2047(headers["to"].orEmpty()).ifBlank { account.email }
        val subject = decodeHtmlEntities(decodeRfc2047(headers["subject"].orEmpty())).trim().ifBlank { "(No Subject)" }
        val isMailingList = !headers["list-unsubscribe"].isNullOrBlank()

        val finalBody = plainBody.trim().ifBlank { "(Tap to view message)" }
        val snippet = finalBody.replace(Regex("\\s+"), " ").take(140)

        val rxDate = parseDateBestEffort(env.internalDate, headers["date"].orEmpty())
        val rxMillis = rxDate.time
        val isToday = isSameDay(rxMillis, System.currentTimeMillis())
        val tsLabel = formatTimestamp(rxDate, isToday)

        val upperFlags = env.flags.uppercase(Locale.US)
        val isUnread = !upperFlags.contains("\\SEEN")
        val isFlagged = upperFlags.contains("\\FLAGGED")
        val isVip = senderEmail.lowercase() in vipEmails

        val otpInfo = if (folderName == "Inbox") {
            SmartMailIntelligence.detectOtp(subject, finalBody, hasAttachments = attachments.isNotEmpty())
        } else null
        val eventMeta = if (folderName == "Inbox") {
            detectSmartEvent(subject, finalBody, otpInfo?.code)
        } else Triple(null, null, 0)
        val category = classifyCategory(subject, finalBody, senderEmail, isMailingList, eventMeta.first)
        val colorIdx = abs(senderEmail.lowercase().hashCode()) % avatarPalette.size
        val firstAtt = attachments.firstOrNull()

        return MailItem(
            id = "imap_${account.id}_${folderName}_${env.uid}",
            accountId = account.id,
            folderName = folderName,
            senderName = senderName,
            senderEmail = senderEmail,
            toEmails = toEmails,
            subject = subject,
            snippet = snippet,
            body = finalBody,
            timestampLabel = tsLabel,
            receivedAtMillis = rxMillis,
            isToday = isToday,
            isUnread = isUnread,
            isFlagged = isFlagged,
            isVip = isVip,
            isMailingList = isMailingList,
            hasAttachments = attachments.isNotEmpty(),
            attachmentName = firstAtt?.name,
            attachmentSizeLabel = firstAtt?.sizeLabel,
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
                otpInfo != null -> "Valid ${otpInfo.validityLabel}"
                eventMeta.first != null -> eventMeta.second
                else -> null
            },
            avatarColor = avatarPalette[colorIdx],
            serverUid = env.uid,
            serverFolderName = serverFolderName,
            isSample = false,
            htmlBody = htmlBody,
            attachments = attachments,
            fullBodyLoaded = fullBodyLoaded
        )
    }

    private fun parseAddressList(raw: String): List<String> = raw
        .split(",", ";")
        .map { part ->
            val trimmed = part.trim()
            val angle = Regex("<([^>]+)>").find(trimmed)?.groupValues?.getOrNull(1)
            (angle ?: trimmed).trim()
        }
        .filter { it.contains("@") && !it.contains(" ") }
        .distinct()

    private fun encodeHeaderUtf8(value: String): String {
        if (value.all { it.code in 32..126 }) return value
        val b64 = Base64.encodeToString(value.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        return "=?UTF-8?B?$b64?="
    }

    private fun buildMimeMessage(
        context: Context,
        account: MailAccount,
        to: String,
        cc: String,
        subject: String,
        body: String,
        attachments: List<AttachmentDraft>
    ): ByteArray {
        val rfcDate = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.US).format(Date())
        val domain = account.email.substringAfter("@", "mymail.app")
        val msgId = "<${System.currentTimeMillis()}.${abs(subject.hashCode())}@$domain>"
        val sb = StringBuilder()
        sb.append("From: ${encodeHeaderUtf8(account.title)} <${account.email}>\r\n")
        if (to.isNotBlank()) sb.append("To: $to\r\n")
        if (cc.isNotBlank()) sb.append("Cc: $cc\r\n")
        sb.append("Subject: ${encodeHeaderUtf8(subject)}\r\n")
        sb.append("Date: $rfcDate\r\n")
        sb.append("Message-ID: $msgId\r\n")
        sb.append("MIME-Version: 1.0\r\n")

        if (attachments.isEmpty()) {
            sb.append("Content-Type: text/plain; charset=UTF-8\r\n")
            sb.append("Content-Transfer-Encoding: base64\r\n\r\n")
            sb.append(Base64.encodeToString(body.toByteArray(Charsets.UTF_8), Base64.CRLF))
        } else {
            val boundary = "----MyMailV2_${System.currentTimeMillis()}"
            sb.append("Content-Type: multipart/mixed; boundary=\"$boundary\"\r\n\r\n")
            sb.append("--$boundary\r\n")
            sb.append("Content-Type: text/plain; charset=UTF-8\r\n")
            sb.append("Content-Transfer-Encoding: base64\r\n\r\n")
            sb.append(Base64.encodeToString(body.toByteArray(Charsets.UTF_8), Base64.CRLF))
            sb.append("\r\n")

            for (att in attachments) {
                val bytes = readAttachmentBytes(context, att.uriString) ?: continue
                if (bytes.isEmpty()) continue
                val mime = if (att.isImage) "image/jpeg" else "application/octet-stream"
                val safeName = att.name.replace("\"", "")
                sb.append("--$boundary\r\n")
                sb.append("Content-Type: $mime; name=\"$safeName\"\r\n")
                sb.append("Content-Disposition: attachment; filename=\"$safeName\"\r\n")
                sb.append("Content-Transfer-Encoding: base64\r\n\r\n")
                sb.append(Base64.encodeToString(bytes, Base64.CRLF))
                sb.append("\r\n")
            }
            sb.append("--$boundary--\r\n")
        }
        return sb.toString().toByteArray(Charsets.UTF_8)
    }

    private fun readAttachmentBytes(context: Context, uriString: String?): ByteArray? {
        if (uriString.isNullOrBlank()) return null
        return runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file") File(uri.path.orEmpty()).takeIf { it.exists() }?.readBytes()
            else context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull()
    }

    private fun parseHeaders(block: String): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        var lastKey: String? = null
        for (rawLine in block.lines()) {
            val line = rawLine.trimEnd('\r')
            if (line.isEmpty()) continue
            if ((line.startsWith(" ") || line.startsWith("\t")) && lastKey != null) {
                map[lastKey] = map[lastKey].orEmpty() + " " + line.trim()
            } else {
                val idx = line.indexOf(':')
                if (idx > 0) {
                    val key = line.substring(0, idx).trim().lowercase(Locale.US)
                    val value = line.substring(idx + 1).trim()
                    map[key] = value
                    lastKey = key
                }
            }
        }
        return map
    }

    private fun parseSender(fromHeader: String): Pair<String, String> {
        val angleMatch = Regex("""^(.*?)<([^>]+)>""").find(fromHeader)
        if (angleMatch != null) {
            val rawName = angleMatch.groupValues[1].trim().trim('"')
            val email = angleMatch.groupValues[2].trim()
            val name = rawName.ifBlank { email.substringBefore("@").replaceFirstChar { it.uppercase() } }
            return name to email
        }
        val clean = fromHeader.trim().ifBlank { "unknown@sender.com" }
        val name = clean.substringBefore("@").replaceFirstChar { it.uppercase() }
        return name to clean
    }

    private fun decodeRfc2047(input: String): String {
        if (!input.contains("=?")) return input
        val re = Regex("""=\?([^?]+)\?([BbQq])\?([^?]+)\?=""")
        return re.replace(input) { m ->
            val cs = safeCharset(m.groupValues[1])
            val enc = m.groupValues[2].uppercase(Locale.US)
            val payload = m.groupValues[3]
            runCatching {
                if (enc == "B") String(Base64.decode(payload, Base64.DEFAULT), cs)
                else String(decodeQuotedPrintableBytes(payload.replace("_", " ")), cs)
            }.getOrDefault(m.value)
        }
    }

    private fun parseDateBestEffort(internalDate: String, headerDate: String): Date {
        val formats = listOf(
            "dd-MMM-yyyy HH:mm:ss Z",
            "d-MMM-yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, d MMM yyyy HH:mm:ss Z",
            "dd MMM yyyy HH:mm:ss Z"
        )
        for (raw in listOf(internalDate, headerDate)) {
            val clean = raw.replace(Regex("\\s*\\([^)]*\\)\\s*$"), "").trim()
            if (clean.isEmpty()) continue
            for (fmt in formats) {
                val parsed = runCatching {
                    SimpleDateFormat(fmt, Locale.US).apply { timeZone = TimeZone.getDefault() }.parse(clean)
                }.getOrNull()
                if (parsed != null) return parsed
            }
        }
        return Date()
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

    private fun formatByteSize(bytes: Long): String {
        if (bytes <= 0L) return "Attachment"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }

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
