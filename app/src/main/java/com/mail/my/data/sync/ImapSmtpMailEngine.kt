package com.mail.my.data.sync

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.Color
import com.mail.my.data.ai.SmartMailIntelligence
import com.mail.my.data.model.AttachmentDraft
import com.mail.my.data.model.LiveUpdateKind
import com.mail.my.data.model.MailAccount
import com.mail.my.data.model.MailCategory
import com.mail.my.data.model.MailItem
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

/**
 * Phase 2 100% Pure Kotlin Native Android TLS IMAP4rev1 + SMTP Engine:
 *  - Uses Android's native `javax.net.ssl.SSLSocketFactory` + `java.net.Socket` directly.
 *  - ZERO Jakarta Mail / Eclipse Angus Mail / ServiceLoader / EventQueue thread crashes!
 *  - Supports SSL/TLS (993/465) AND STARTTLS (143/587), IMAP LOGIN + AUTHENTICATE PLAIN,
 *    SMTP AUTH PLAIN + AUTH LOGIN, RFC 2047 headers, Quoted-Printable/Base64 MIME decoding,
 *    multipart attachments, server flag sync, and automatic OTP/Delivery/Ticket/Bank detection!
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

    // -------------------------------------------------------------------------
    // Public Phase 2 API
    // -------------------------------------------------------------------------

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
                client.selectInbox()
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
        maxMessages: Int = 35
    ): Result<List<MailItem>> = withContext(Dispatchers.IO) {
        try {
            val host = account.imapHost.ifBlank { presetForProvider(account.provider, account.email).imapHost }
            val client = NativeImapClient(host, account.imapPort)
            val synced = mutableListOf<MailItem>()
            try {
                client.connectAndLogin(account.email, password)
                val total = client.selectInbox()
                if (total > 0) {
                    val start = (total - maxMessages + 1).coerceAtLeast(1)
                    val rawMessages = client.fetchRange(start, total)
                    for (raw in rawMessages.sortedByDescending { it.uid }) {
                        runCatching {
                            synced += mapRawToMailItem(account, "Inbox", raw, vipEmails)
                        }
                    }
                }
                client.logout()
            } finally {
                client.closeQuietly()
            }
            Result.success(synced)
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
        value: Boolean
    ) = withContext(Dispatchers.IO) {
        if (!account.isLiveConnected || serverUid <= 0L) return@withContext
        runCatching {
            val host = account.imapHost.ifBlank { presetForProvider(account.provider, account.email).imapHost }
            val client = NativeImapClient(host, account.imapPort)
            try {
                client.connectAndLogin(account.email, password)
                client.selectInbox(readOnly = false)
                client.setUidFlag(serverUid, flag.imapToken, value)
                client.logout()
            } finally {
                client.closeQuietly()
            }
        }
    }

    // -------------------------------------------------------------------------
    // Native Android TLS Socket Helper (SNI + TLSv1.2/1.3)
    // -------------------------------------------------------------------------

    private fun openPlainSocket(host: String, port: Int): Socket {
        val s = Socket()
        s.connect(InetSocketAddress(host, port), 15_000)
        s.soTimeout = 18_000
        return s
    }

    private fun upgradeToTls(rawSocket: Socket, host: String, port: Int): SSLSocket {
        val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
        val ssl = factory.createSocket(rawSocket, host, port, true) as SSLSocket
        ssl.soTimeout = 18_000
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

    // -------------------------------------------------------------------------
    // Pure Kotlin RFC 3501 IMAP4rev1 Client
    // -------------------------------------------------------------------------

    private data class RawImapMessage(
        val uid: Long,
        val flags: String,
        val internalDate: String,
        val headerBlock: String,
        val bodySnippet: String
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
            input = BufferedInputStream(s.getInputStream(), 16 * 1024)
            output = BufferedOutputStream(s.getOutputStream(), 8 * 1024)
        }

        private fun readAsciiLine(): String {
            val inp = input ?: throw IOException("IMAP stream closed")
            val baos = ByteArrayOutputStream(128)
            var prev = -1
            while (true) {
                val b = inp.read()
                if (b == -1) {
                    if (baos.size() == 0) throw IOException("Server closed IMAP connection unexpectedly")
                    break
                }
                if (b == '\n'.code) {
                    break
                }
                if (b != '\r'.code) {
                    baos.write(b)
                }
                prev = b
            }
            return baos.toString(Charsets.UTF_8.name())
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
                if (line.startsWith("$tag ")) {
                    return line to lines
                }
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
            if (useDirectSsl) {
                resetStreams(upgradeToTls(raw, host, port))
            } else {
                resetStreams(raw)
            }

            // Read server greeting (* OK ...)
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

            // Primary: IMAP LOGIN (with safe synchronizing literal if password has special chars)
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

            if (loginResult.startsWith("$loginTag OK", ignoreCase = true)) {
                return
            }

            // Fallback: AUTHENTICATE PLAIN (for servers requiring SASL PLAIN)
            val authTag = nextTag()
            val plainPayload = "\u0000$email\u0000$password".toByteArray(Charsets.UTF_8)
            val b64 = Base64.encodeToString(plainPayload, Base64.NO_WRAP)
            sendRaw("$authTag AUTHENTICATE PLAIN\r\n")
            val challenge = readAsciiLine()
            if (challenge.startsWith("+")) {
                sendRaw("$b64\r\n")
                val (authStatus, _) = readUntilTag(authTag)
                if (authStatus.startsWith("$authTag OK", ignoreCase = true)) {
                    return
                }
                val cleanErr = authStatus.removePrefix(authTag).trim()
                throw IOException(cleanErr.ifBlank { "Invalid username or password" })
            }

            val cleanLoginErr = loginResult.removePrefix(loginTag).trim()
            throw IOException(cleanLoginErr.ifBlank { "Authentication failed" })
        }

        fun selectInbox(readOnly: Boolean = true): Int {
            val tag = nextTag()
            val cmd = if (readOnly) "EXAMINE INBOX" else "SELECT INBOX"
            sendRaw("$tag $cmd\r\n")
            val (status, lines) = readUntilTag(tag)
            if (!status.startsWith("$tag OK", ignoreCase = true)) {
                throw IOException("Could not open INBOX: ${status.removePrefix(tag).trim()}")
            }
            var exists = 0
            val existsRegex = Regex("""^\*\s+(\d+)\s+EXISTS\b""", RegexOption.IGNORE_CASE)
            for (ln in lines) {
                existsRegex.find(ln)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { exists = it }
            }
            return exists
        }

        fun fetchRange(start: Int, end: Int): List<RawImapMessage> {
            val tag = nextTag()
            val cmd = "$tag FETCH $start:$end (UID FLAGS INTERNALDATE BODY.PEEK[HEADER.FIELDS (FROM TO SUBJECT DATE LIST-UNSUBSCRIBE CONTENT-TYPE)] BODY.PEEK[TEXT]<0.16384>)\r\n"
            sendRaw(cmd)

            val results = mutableListOf<RawImapMessage>()
            val literalSizeRe = Regex("""\{(\d+)\}\s*$""")

            var curUid = -1L
            var curFlags = ""
            var curDate = ""
            var curHeader = ""
            var curBody = ""
            var inFetch = false

            fun flushCurrent() {
                if (inFetch && curUid > 0L) {
                    results += RawImapMessage(curUid, curFlags, curDate, curHeader, curBody)
                }
                curUid = -1L
                curFlags = ""
                curDate = ""
                curHeader = ""
                curBody = ""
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
                    parseFetchMeta(line)?.let { (u, f, d) ->
                        if (u > 0L) curUid = u
                        if (f.isNotEmpty()) curFlags = f
                        if (d.isNotEmpty()) curDate = d
                    }

                    val litMatch = literalSizeRe.find(line)
                    if (litMatch != null) {
                        val size = litMatch.groupValues[1].toIntOrNull() ?: 0
                        val bytes = if (size > 0) readExactBytes(size) else ByteArray(0)
                        val text = String(bytes, Charsets.UTF_8)
                        val upper = line.uppercase(Locale.US)
                        when {
                            upper.contains("HEADER.FIELDS") -> curHeader = text
                            upper.contains("[TEXT]") -> curBody = text
                            curHeader.isEmpty() -> curHeader = text
                            else -> curBody = text
                        }
                    }
                }
            }
            return results
        }

        private fun parseFetchMeta(line: String): Triple<Long, String, String>? {
            val uid = Regex("""\bUID\s+(\d+)""", RegexOption.IGNORE_CASE).find(line)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: -1L
            val flags = Regex("""\bFLAGS\s*\(([^)]*)\)""", RegexOption.IGNORE_CASE).find(line)?.groupValues?.getOrNull(1) ?: ""
            val date = Regex("""\bINTERNALDATE\s+"([^"]+)"""", RegexOption.IGNORE_CASE).find(line)?.groupValues?.getOrNull(1) ?: ""
            if (uid <= 0L && flags.isEmpty() && date.isEmpty()) return null
            return Triple(uid, flags, date)
        }

        fun setUidFlag(uid: Long, flagToken: String, add: Boolean) {
            val tag = nextTag()
            val op = if (add) "+FLAGS.SILENT" else "-FLAGS.SILENT"
            sendRaw("$tag UID STORE $uid $op ($flagToken)\r\n")
            readUntilTag(tag)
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

    // -------------------------------------------------------------------------
    // Pure Kotlin RFC 5321 SMTP Client (SSL 465 + STARTTLS 587)
    // -------------------------------------------------------------------------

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
            if (useStartTls) {
                resetStreams(raw)
            } else {
                resetStreams(upgradeToTls(raw, host, port))
            }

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

            // Try AUTH PLAIN first, fallback to AUTH LOGIN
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
            // Dot-stuff lines starting with '.'
            val text = String(mimeBytes, Charsets.UTF_8)
            val stuffed = text.replace("\r\n.", "\r\n..").let { if (it.startsWith(".")) ".$it" else it }
            out.write(stuffed.toByteArray(Charsets.UTF_8))
            out.write("\r\n.\r\n".toByteArray(Charsets.UTF_8))
            out.flush()

            val (okCode, okMsg) = readReply()
            if (okCode !in 200..299) throw IOException("Message delivery rejected: $okMsg")
        }

        fun quit() {
            runCatching { command("QUIT") }
        }

        fun closeQuietly() {
            runCatching { socket?.close() }
            socket = null
            input = null
            output = null
        }
    }

    // -------------------------------------------------------------------------
    // MIME Builder (Sending) & MIME/Header Parser (Receiving)
    // -------------------------------------------------------------------------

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
            if (uri.scheme == "file") {
                File(uri.path.orEmpty()).takeIf { it.exists() }?.readBytes()
            } else {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
        }.getOrNull()
    }

    private fun mapRawToMailItem(
        account: MailAccount,
        folderName: String,
        raw: RawImapMessage,
        vipEmails: Set<String>
    ): MailItem {
        val headers = parseHeaders(raw.headerBlock)
        val fromRaw = decodeRfc2047(headers["from"].orEmpty())
        val (senderName, senderEmail) = parseSender(fromRaw)
        val toEmails = decodeRfc2047(headers["to"].orEmpty()).ifBlank { account.email }
        val subject = decodeRfc2047(headers["subject"].orEmpty()).trim().ifBlank { "(No Subject)" }
        val contentType = headers["content-type"].orEmpty()
        val isMailingList = !headers["list-unsubscribe"].isNullOrBlank()

        val (cleanBody, attName) = extractReadableBody(raw.bodySnippet, contentType)
        val finalBody = cleanBody.trim().ifBlank { "(No preview available)" }
        val snippet = finalBody.replace(Regex("\\s+"), " ").take(140)

        val rxDate = parseDateBestEffort(raw.internalDate, headers["date"].orEmpty())
        val rxMillis = rxDate.time
        val isToday = isSameDay(rxMillis, System.currentTimeMillis())
        val tsLabel = formatTimestamp(rxDate, isToday)

        val upperFlags = raw.flags.uppercase(Locale.US)
        val isUnread = !upperFlags.contains("\\SEEN")
        val isFlagged = upperFlags.contains("\\FLAGGED")
        val isVip = senderEmail.lowercase() in vipEmails

        val otpInfo = SmartMailIntelligence.detectOtp(subject, finalBody)
        val eventMeta = detectSmartEvent(subject, finalBody, otpInfo?.code)
        val category = classifyCategory(subject, finalBody, senderEmail, isMailingList, eventMeta.first)
        val colorIdx = abs(senderEmail.lowercase().hashCode()) % avatarPalette.size

        return MailItem(
            id = "imap_${account.id}_${folderName}_${raw.uid}",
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
            hasAttachments = attName != null,
            attachmentName = attName,
            attachmentSizeLabel = if (attName != null) "Attachment" else null,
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
            serverUid = raw.uid,
            isSample = false
        )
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
            val charsetName = m.groupValues[1]
            val enc = m.groupValues[2].uppercase(Locale.US)
            val payload = m.groupValues[3]
            val cs = runCatching { Charset.forName(charsetName) }.getOrDefault(Charsets.UTF_8)
            runCatching {
                if (enc == "B") {
                    String(Base64.decode(payload, Base64.DEFAULT), cs)
                } else {
                    decodeQuotedPrintable(payload.replace("_", " "), cs)
                }
            }.getOrDefault(m.value)
        }
    }

    private fun decodeQuotedPrintable(text: String, charset: Charset = Charsets.UTF_8): String {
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
            out.write(c.code)
            i += 1
        }
        return String(out.toByteArray(), charset)
    }

    private fun extractReadableBody(rawBody: String, topContentType: String): Pair<String, String?> {
        val attName = Regex("""filename\s*=\s*"?([^";\r\n]+)"?""", RegexOption.IGNORE_CASE)
            .find(rawBody)?.groupValues?.getOrNull(1)?.trim()

        val boundary = Regex("""boundary\s*=\s*"?([^";\r\n]+)"?""", RegexOption.IGNORE_CASE)
            .find(topContentType)?.groupValues?.getOrNull(1)?.trim()
            ?: Regex("""boundary\s*=\s*"?([^";\r\n]+)"?""", RegexOption.IGNORE_CASE)
                .find(rawBody.take(1200))?.groupValues?.getOrNull(1)?.trim()

        if (!boundary.isNullOrBlank()) {
            val parts = rawBody.split("--$boundary")
            var plainText: String? = null
            var htmlText: String? = null
            for (part in parts) {
                val trimmed = part.trim()
                if (trimmed.isEmpty() || trimmed == "--") continue
                val splitIdx = trimmed.indexOf("\r\n\r\n").takeIf { it >= 0 }
                    ?: trimmed.indexOf("\n\n").takeIf { it >= 0 }
                    ?: continue
                val pHeaders = parseHeaders(trimmed.substring(0, splitIdx))
                val pBodyRaw = trimmed.substring(splitIdx).trim()
                val ct = pHeaders["content-type"].orEmpty().lowercase(Locale.US)
                val cte = pHeaders["content-transfer-encoding"].orEmpty().lowercase(Locale.US)
                if (ct.contains("multipart/")) {
                    val nested = extractReadableBody(pBodyRaw, ct)
                    if (plainText == null && nested.first.isNotBlank()) plainText = nested.first
                    continue
                }
                val decoded = decodeTransferBody(pBodyRaw, cte)
                when {
                    ct.contains("text/plain") && plainText == null -> plainText = decoded
                    ct.contains("text/html") && htmlText == null -> htmlText = stripHtml(decoded)
                }
            }
            val chosen = plainText?.takeIf { it.isNotBlank() } ?: htmlText
            if (!chosen.isNullOrBlank()) return chosen to attName
        }

        val cleaned = if (rawBody.contains("<html", true) || rawBody.contains("<div", true) || rawBody.contains("<p>", true)) {
            stripHtml(decodeQuotedPrintable(rawBody))
        } else {
            decodeQuotedPrintable(rawBody)
        }
        return cleaned to attName
    }

    private fun decodeTransferBody(raw: String, cte: String): String = when {
        cte.contains("base64") -> runCatching {
            val clean = raw.replace(Regex("\\s+"), "")
            String(Base64.decode(clean, Base64.DEFAULT), Charsets.UTF_8)
        }.getOrDefault(raw)
        cte.contains("quoted-printable") -> decodeQuotedPrintable(raw)
        else -> raw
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
        .replace("&#39;", "'")
        .replace(Regex("[ \\t]+"), " ")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()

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
