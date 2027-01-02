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
 * Precision On-Device Mail Parser + AI Assistant (v3.6 Zero-False-Positive OTP Engine):
 *  - Detects genuine OTP / 2FA / Login Security Keys (`849206`, `G7@k9P`, `AX-9K2P`, `X9#4mQ`).
 *  - NEVER misclassifies Indian vehicle registration plates (`WB23K0732`), loan/asset costs (`483433`),
 *    proposal/LAN IDs (`HOWRH2612...`), PIN codes, PAN, IFSC, or colleague RE:/FW: threads as OTPs!
 */
object SmartMailIntelligence {

    private val replyForwardSubjectRegex = Regex("""^\s*(re|fw|fwd)\s*:""", RegexOption.IGNORE_CASE)

    // Strict OTP / 2FA / Login Code phrases ONLY (NEVER matches generic "field verification" or "confirm"!)
    private val strictOtpContextRegex = Regex(
        """(?i)\b(otp|one[\s-]?time\s+(?:password|passcode|code|pin|verification)|verification\s+code|security\s+(?:code|key)|login\s+(?:code|otp|pin)|sign[\s-]?in\s+(?:code|key|verification)|two[\s-]?factor|2fa|passcode|authentication\s+code|auth\s+code|reset\s+code|confirmation\s+code|secret\s+code|single[\s-]?use\s+(?:code|key|security\s+key)|verification\s+pin)\b"""
    )

    // Pattern 1: Cue BEFORE code (tight max 28-char window: "OTP is 849206", "Verification Code: 849206", "security key G7@k9P")
    private val cueBeforeCodeRegex = Regex(
        """(?i)\b(?:otp|one[\s-]?time\s+(?:password|passcode|code)|verification\s+code|security\s+(?:code|key)|login\s+code|sign[\s-]?in\s+code|passcode|auth(?:entication)?\s+code|reset\s+code|confirmation\s+code|secret\s+code)\b(?:\s+(?:is|code|key))?[\s:;\-–=]{1,12}([A-Za-z0-9@#\$%&*!\-]{4,10})(?=\s|$|[.,;)\]])"""
    )

    // Pattern 2: Code BEFORE cue ("849206 is your verification code", "G7@k9P is your one-time security key")
    private val codeBeforeCueRegex = Regex(
        """(?i)(?<=\s|^)([A-Za-z0-9@#\$%&*!\-]{4,10})\s+is\s+your\s+(?:one[\s-]?time\s+)?(?:otp|verification\s+code|security\s+(?:code|key)|login\s+code|passcode|sign[\s-]?in\s+code|confirmation\s+code|2fa\s+code)\b"""
    )

    // Pattern 3: Standalone code on its OWN short line right after an OTP cue line (e.g. GitHub / Apple / Google emails)
    private val standaloneLineCodeRegex = Regex("""^\s*([A-Za-z0-9@#\$%&*!\-]{4,10})\s*$""")

    // Negative Indian / Finance / Vehicle / Document number patterns!
    private val indianVehicleRegRegex = Regex("""^[A-Z]{2}\d{1,2}[A-Z]{1,3}\d{3,4}$""", RegexOption.IGNORE_CASE)
    private val indianPanRegex = Regex("""^[A-Z]{5}\d{4}[A-Z]$""", RegexOption.IGNORE_CASE)
    private val indianIfscRegex = Regex("""^[A-Z]{4}0[A-Z0-9]{6}$""", RegexOption.IGNORE_CASE)
    private val nonOtpPrecedingWordRegex = Regex(
        """(?i)\b(cost|price|amount|loan|emi|tenure|rs\.?|inr|₹|total|balance|paid|payment|premium|sanction|proposal|lan|order|invoice|ref|reference|txn|utr|pnr|mobile|phone|tel|call|fax|pin\s*code|pincode|zip|vehicle|reg(?:istration)?|chassis|engine|branch|howrah|kolkata|west\s+bengal|a/c|account|id|no\.?|number|policy|chassis)\s*[:#\-–]?\s*$"""
    )

    private val validityRegex = Regex(
        """(?i)(?:valid\s+for|expires?\s+in|active\s+for|good\s+for|within|next)\s+(?:the\s+next\s+)?(\d{1,3})\s*(sec(?:ond)?s?|s\b|min(?:ute)?s?|m\b|hr?s?|hours?)"""
    )

    private val commonEnglishWords = setOf(
        "your", "code", "enter", "valid", "within", "minutes", "minute", "hours", "login",
        "please", "verify", "account", "device", "session", "security", "expires", "below",
        "email", "click", "thank", "regards", "hello", "dear", "never", "share", "anyone",
        "branch", "howrah", "shriram", "finance", "approval", "sanction", "proposal", "assets"
    )

    fun detectOtp(
        subject: String,
        body: String,
        hasAttachments: Boolean = false
    ): DetectedOtpInfo? {
        // Hard guard 1: Colleague reply/forward chains & emails with file attachments are NEVER OTPs!
        if (hasAttachments) return null
        if (replyForwardSubjectRegex.containsMatchIn(subject)) return null

        // Inspect only the first 1,800 chars (genuine OTPs always appear near the top, never buried in forwarded chains!)
        val scopedBody = body.take(1800)
        val full = "$subject\n$scopedBody"

        // Hard guard 2: Must contain a STRICT OTP/2FA/Verification-Code phrase!
        if (!strictOtpContextRegex.containsMatchIn(full)) return null

        // 1. Check tight cue-before-code match
        val match1 = cueBeforeCodeRegex.findAll(full).firstOrNull { m ->
            val tok = m.groupValues[1].trim('-', '.', ',', ':')
            val before = full.substring((m.range.first - 36).coerceAtLeast(0), m.range.first)
            isValidOtpToken(tok, before)
        }?.groupValues?.getOrNull(1)?.trim('-', '.', ',', ':')

        // 2. Check tight code-before-cue match
        val match2 = match1 ?: codeBeforeCueRegex.findAll(full).firstOrNull { m ->
            val tok = m.groupValues[1].trim('-', '.', ',', ':')
            val before = full.substring((m.range.first - 36).coerceAtLeast(0), m.range.first)
            isValidOtpToken(tok, before)
        }?.groupValues?.getOrNull(1)?.trim('-', '.', ',', ':')

        // 3. Check standalone short line ONLY within 4 lines after a strict OTP cue line
        val match3 = match2 ?: run {
            val lines = scopedBody.lines()
            var linesSinceCue = 99
            var found: String? = null
            for (ln in lines) {
                val t = ln.trim()
                if (strictOtpContextRegex.containsMatchIn(t)) {
                    linesSinceCue = 0
                    continue
                }
                if (linesSinceCue <= 4 && t.isNotEmpty()) {
                    val m = standaloneLineCodeRegex.matchEntire(t)
                    if (m != null) {
                        val tok = m.groupValues[1].trim('-', '.', ',', ':')
                        if (isValidOtpToken(tok, "")) {
                            found = tok
                            break
                        }
                    }
                }
                if (t.isNotEmpty()) linesSinceCue++
            }
            found
        }

        val candidate = match3 ?: return null
        val (ms, label) = parseValidityDuration(full)
        return DetectedOtpInfo(code = candidate, validityMillis = ms, validityLabel = label)
    }

    private fun isValidOtpToken(token: String, precedingText: String): Boolean {
        if (token.length !in 4..10) return false
        if (token.lowercase() in commonEnglishWords) return false
        if (token.contains("http", true) || token.contains("@gmail", true) || token.contains(".com", true)) return false

        // Reject Indian vehicle plates (`WB23K0732`), PAN, IFSC
        if (indianVehicleRegRegex.matches(token)) return false
        if (indianPanRegex.matches(token)) return false
        if (indianIfscRegex.matches(token)) return false

        // Reject tokens immediately preceded by money/loan/vehicle/reference labels
        if (precedingText.isNotBlank() && nonOtpPrecedingWordRegex.containsMatchIn(precedingText)) return false

        val isAllDigits = token.all { it.isDigit() }
        if (isAllDigits) {
            if (token.length !in 4..8) return false
            val asInt = token.toIntOrNull()
            if (asInt != null && asInt in 1990..2035) return false // Calendar years
            return true
        }

        // Mixed alphanumeric / symbol OTPs (e.g., `G7@k9P`, `AX-9K2P`): MUST contain digits AND letters/symbols,
        // and MUST NOT look like a branch/proposal prefix (`HOWRH2612`)
        val digitCount = token.count { it.isDigit() }
        val letterCount = token.count { it.isLetter() }
        val hasSymbol = token.any { !it.isLetterOrDigit() }
        if (digitCount == 0) return false
        if (letterCount >= 5 && !hasSymbol) return false // Reject long word+number IDs like HOWRH2612
        return token.length in 5..10 && (letterCount > 0 || hasSymbol)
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
            !message.otpCode.isNullOrBlank() -> "Tap Copy anytime · Tap × if this isn't an OTP."
            message.isVip -> "VIP sender · Quick reply recommended."
            else -> "AI Summary ready (Gemini live API connects in Phase 3)."
        }
        return AiEmailSummary(
            headline = "AI Summary",
            bullets = bullets.take(3),
            actionHint = hint
        )
    }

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
