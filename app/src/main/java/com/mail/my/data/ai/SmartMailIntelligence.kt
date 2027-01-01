package com.mail.my.data.ai

import com.mail.my.data.model.LiveUpdateKind
import com.mail.my.data.model.MailItem

data class DetectedOtpInfo(
    val code: String,
    val validityMillis: Long,
    val validityLabel: String
)

data class AiEmailSummary(
    val headline: String,
    val bullets: List<String>,
    val actionHint: String? = null
)

data class RedraftedMail(
    val subject: String,
    val body: String
)

enum class WritingToolTone(val label: String, val sfSymbol: String, val subtitle: String) {
    REDRAFT_ALL("Redraft Mail", "wand.and.stars", "Redraft full subject + body together"),
    PROOFREAD("Proofread", "text.badge.checkmark", "Fix grammar, punctuation & clarity"),
    REWRITE("Rewrite", "arrow.counterclockwise", "Polish sentence flow naturally"),
    PROFESSIONAL("Professional", "envelope.fill", "Clear, crisp workplace tone"),
    FRIENDLY("Friendly", "sparkles", "Warm, approachable phrasing"),
    CONCISE("Concise", "text.alignleft", "Shorten to the essential points")
}

/**
 * On-device ultra-fast mail parser + AI assistant bridge (Phase 3 plugs directly into Gemini API!):
 *  1. Detects ANY OTP / 2FA / Security Code — digits, uppercase, lowercase, hyphens, or symbols
 *     (`849206`, `G7@k9P`, `AX-9K2P`, `X9#4mQ`) even when the email never uses the word "OTP"!
 *  2. Extracts natural validity durations (`5 mins`, `10 minutes`, `30 sec`, `2 hours`) or defaults
 *     safely to 1 hour (`60 * 60 * 1000L`) for smart Auto-Trash.
 *  3. Detects Delivery, Flight/Train Ticket, Bank Debit, Bank Credit, and Refund live events.
 *  4. Generates instant AI Unread Summary, Reader Summary, and Compose Writing Tool rewrites.
 */
object SmartMailIntelligence {

    private val verificationContextRegex = Regex(
        """(?i)\b(otp|one[\s-]?time|verification|verify|passcode|security\s+(?:code|key)|login\s+code|sign[\s-]?in|2fa|two[\s-]?factor|auth(?:enticat\w+)?|confirm\s+your|single[\s-]?use|secret\s+code|pin\s+is)\b"""
    )

    // Matches mixed alphanumeric/symbol codes (4..12 chars) near code cues OR standalone strong mixed codes
    private val cueCodeRegex = Regex(
        """(?i)(?:code|key|otp|passcode|pin|token|enter|use)[\s:is-]{1,18}([A-Za-z0-9@#\$%&*!\-]{4,12})(?=\s|$|[.,;)])"""
    )
    private val standaloneMixedOtpRegex = Regex(
        """(?<=\s|^)([A-Za-z0-9@#\$%&*!\-]{5,10})(?=\s|$|[.,;)])"""
    )
    private val validityRegex = Regex(
        """(?i)(?:valid\s+for|expires?\s+in|active\s+for|good\s+for|within|next)\s+(?:the\s+next\s+)?(\d{1,3})\s*(sec(?:ond)?s?|s\b|min(?:ute)?s?|m\b|hr?s?|hours?)"""
    )

    private val commonEnglishWords = setOf(
        "your", "code", "enter", "valid", "within", "minutes", "minute", "hours", "login",
        "please", "verify", "account", "device", "session", "security", "expires", "below",
        "email", "click", "thank", "regards", "hello", "dear", "never", "share", "anyone"
    )

    fun detectOtp(subject: String, body: String): DetectedOtpInfo? {
        val full = "$subject\n$body"
        if (!verificationContextRegex.containsMatchIn(full)) return null

        val candidate = cueCodeRegex.findAll(full)
            .map { it.groupValues[1].trim('-', '.', ',', ':') }
            .firstOrNull { isValidOtpToken(it) }
            ?: standaloneMixedOtpRegex.findAll(full)
                .map { it.groupValues[1].trim('-', '.', ',', ':') }
                .firstOrNull { isValidOtpToken(it) }
            ?: return null

        val (ms, label) = parseValidityDuration(full)
        return DetectedOtpInfo(code = candidate, validityMillis = ms, validityLabel = label)
    }

    private fun isValidOtpToken(token: String): Boolean {
        if (token.length !in 4..12) return false
        if (token.lowercase() in commonEnglishWords) return false
        if (token.contains("http", ignoreCase = true) || token.contains("@gmail") || token.contains(".com")) return false
        val hasDigit = token.any { it.isDigit() }
        val hasLetter = token.any { it.isLetter() }
        val hasSymbol = token.any { !it.isLetterOrDigit() }
        // Accept pure 4-8 digit numeric codes OR any mixed alphanumeric / symbol code with at least 1 digit
        return (hasDigit && token.all { it.isDigit() } && token.length in 4..8) ||
            (hasDigit && (hasLetter || hasSymbol))
    }

    fun parseValidityDuration(text: String): Pair<Long, String> {
        val m = validityRegex.find(text) ?: return (60 * 60_000L to "1 hour (default)")
        val value = m.groupValues[1].toLongOrNull()?.coerceIn(1L, 720L) ?: 60L
        val unit = m.groupValues[2].lowercase()
        return when {
            unit.startsWith("s") -> (value * 1000L) to "${value}s"
            unit.startsWith("h") -> (value * 3_600_000L) to "${value}h"
            else -> (value * 60_000L) to "${value}m"
        }
    }

    fun summarizeUnread(messages: List<MailItem>): AiEmailSummary {
        val unread = messages.filter { it.isUnread && it.folderName == "Inbox" }
        if (unread.isEmpty()) {
            return AiEmailSummary(
                headline = "Inbox Caught Up",
                bullets = listOf("You have no unread messages right now.")
            )
        }
        val bullets = unread.take(4).map { m ->
            when {
                !m.otpCode.isNullOrBlank() -> "${m.senderName}: Verification key ${m.otpCode} ready to copy."
                m.liveUpdateKind == LiveUpdateKind.DELIVERY -> "${m.senderName}: ${m.contextualActionTitle ?: m.subject}."
                m.liveUpdateKind == LiveUpdateKind.BANK_DEBIT -> "${m.senderName}: ${m.liveUpdateBadgeText ?: m.subject}."
                m.liveUpdateKind == LiveUpdateKind.TICKET -> "${m.senderName}: ${m.contextualActionTitle ?: m.subject}."
                !m.prioritySummary.isNullOrBlank() -> "${m.senderName}: ${m.prioritySummary}"
                else -> "${m.senderName}: ${m.subject}"
            }
        }
        val extra = if (unread.size > 4) "Plus ${unread.size - 4} more unread messages." else null
        return AiEmailSummary(
            headline = "AI Summary · ${unread.size} Unread",
            bullets = bullets,
            actionHint = extra
        )
    }

    fun summarizeSingleMessage(message: MailItem): AiEmailSummary {
        val bullets = buildList {
            if (!message.otpCode.isNullOrBlank()) {
                add("Detected verification code: ${message.otpCode}")
            }
            if (!message.contextualActionTitle.isNullOrBlank()) {
                add(message.contextualActionTitle)
            }
            if (message.hasAttachments && !message.attachmentName.isNullOrBlank()) {
                add("Attachment included: ${message.attachmentName} (${message.attachmentSizeLabel ?: "File"})")
            }
            val sentences = message.body
                .replace("\n", " ")
                .split(Regex("(?<=[.!?])\\s+"))
                .map { it.trim() }
                .filter { it.length > 24 && !it.startsWith("Hi ", true) && !it.startsWith("Dear ", true) && !it.startsWith("Best ", true) }
            sentences.take(2).forEach { s ->
                if (none { it.equals(s, ignoreCase = true) }) add(s)
            }
            if (isEmpty()) add(message.snippet)
        }
        val hint = when {
            !message.otpCode.isNullOrBlank() -> "Auto-trash enabled after expiry · Tap Copy anytime."
            message.isVip -> "VIP sender · Quick reply recommended."
            else -> "AI Summary ready (Gemini live API connects in Phase 3)."
        }
        return AiEmailSummary(
            headline = "AI Summary",
            bullets = bullets.take(3),
            actionHint = hint
        )
    }

    /**
     * Gmail-style full email redraft (updates BOTH Subject and Body together when requested!).
     */
    fun applyFullRedraft(rawSubject: String, rawBody: String, tone: WritingToolTone): RedraftedMail {
        val nextBody = applyWritingTool(rawBody, tone)
        val cleanSubj = rawSubject.trim()
        val nextSubject = when (tone) {
            WritingToolTone.REDRAFT_ALL -> {
                if (cleanSubj.isBlank()) {
                    val firstPhrase = rawBody.trim().split(Regex("[.!?\n]")).firstOrNull()?.trim().orEmpty()
                    if (firstPhrase.length >= 6) firstPhrase.take(46).replaceFirstChar { it.uppercase() }
                    else "Follow-up & Next Steps"
                } else {
                    "Update: ${cleanSubj.replaceFirstChar { it.uppercase() }}"
                }
            }
            WritingToolTone.PROFESSIONAL -> {
                if (cleanSubj.isBlank()) "Regarding Your Request"
                else cleanSubj.replaceFirstChar { it.uppercase() }
            }
            WritingToolTone.FRIENDLY -> {
                if (cleanSubj.isBlank()) "Quick Catch-Up!"
                else cleanSubj.replaceFirstChar { it.uppercase() }
            }
            else -> rawSubject
        }
        return RedraftedMail(subject = nextSubject, body = nextBody)
    }

    fun applyWritingTool(rawText: String, tone: WritingToolTone): String {
        val cleaned = rawText.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isBlank()) {
            return when (tone) {
                WritingToolTone.PROFESSIONAL -> "Hi,\n\nI hope you are doing well. Please find the details requested below and let me know if you need any further information.\n\nBest regards,\nSanjib"
                WritingToolTone.FRIENDLY -> "Hey!\n\nHope everything is going great on your end. Just wanted to quickly follow up on this — let me know what works best for you.\n\nCheers,\nSanjib"
                WritingToolTone.CONCISE -> "Hi,\n\nQuick update: everything is ready on my side. Please confirm next steps.\n\nThanks,\nSanjib"
                else -> "Hi,\n\nPlease review this update and share your feedback when convenient.\n\nThanks,\nSanjib"
            }
        }
        val capitalized = cleaned.replaceFirstChar { it.uppercase() }
        val punctuated = if (capitalized.last() in listOf('.', '!', '?')) capitalized else "$capitalized."
        return when (tone) {
            WritingToolTone.REDRAFT_ALL -> "Hi,\n\n$punctuated\n\nPlease let me know your thoughts or if any additional details would be helpful.\n\nBest regards,\nSanjib"
            WritingToolTone.PROOFREAD -> punctuated
            WritingToolTone.REWRITE -> "Hi,\n\n$punctuated\n\nPlease let me know if anything else is needed."
            WritingToolTone.PROFESSIONAL -> "Hello,\n\nI am writing to share an update: $punctuated\n\nPlease let me know if you have any questions or require additional details.\n\nBest regards,\nSanjib"
            WritingToolTone.FRIENDLY -> "Hey there!\n\nJust a quick note — $punctuated Let me know what you think!\n\nBest,\nSanjib"
            WritingToolTone.CONCISE -> punctuated.split(Regex("(?<=[.!?])\\s+")).take(2).joinToString(" ")
        }
    }
}
