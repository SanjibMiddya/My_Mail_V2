package com.mail.my.data.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import io.github.neoruaa.glasmio.core.IosDynamicTypeSize

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class InboxViewMode(val label: String) {
    CATEGORIES("Categories"),
    LIST("List View")
}

enum class MailSyncWindow(val label: String, val daysBack: Int?, val maxPerFolder: Int) {
    LAST_1_MONTH("Last 1 Month", 30, 90),
    LAST_3_MONTHS("Last 3 Months", 90, 160),
    LAST_6_MONTHS("Last 6 Months", 180, 220),
    LAST_1_YEAR("Last 1 Year", 365, 300),
    ALL_MAIL("All Mail", null, 450)
}

enum class LiveUpdateKind(val label: String, val sfSymbol: String, val accentColor: Color) {
    OTP("OTP & 2FA", "key.fill", Color(0xFF0A84FF)),
    DELIVERY("Delivery & Orders", "shippingbox.fill", Color(0xFFFF9500)),
    TICKET("Tickets & Travel", "airplane", Color(0xFF5856D6)),
    BANK_DEBIT("Bank Debit", "creditcard.fill", Color(0xFFFF3B30)),
    BANK_CREDIT("Bank Credit", "indianrupeesign.circle", Color(0xFF34C759)),
    REFUND("Refunds", "arrow.uturn.backward", Color(0xFF30B0C7))
}

@Immutable
data class LiveUpdatePreferences(
    val masterEnabled: Boolean = true,
    val newMailNotifications: Boolean = true,
    val otpEnabled: Boolean = true,
    val deliveryEnabled: Boolean = true,
    val ticketEnabled: Boolean = true,
    val financeEnabled: Boolean = true,
    val autoTrashExpiredOtp: Boolean = false
)

enum class MailCategory(
    val label: String,
    val sfSymbol: String,
    val accentColor: Color,
    val bannerTitle: String,
    val bannerBody: String
) {
    PRIMARY(
        label = "Primary",
        sfSymbol = "person.fill",
        accentColor = Color(0xFF007AFF),
        bannerTitle = "Messages that Matter Most",
        bannerBody = "Important personal conversations and time-sensitive notifications appear here."
    ),
    TRANSACTIONS(
        label = "Transactions",
        sfSymbol = "cart.fill",
        accentColor = Color(0xFF34C759),
        bannerTitle = "Receipts, Orders, and Deliveries",
        bannerBody = "Keep track of your orders, bookings, bank alerts, and delivery notices."
    ),
    UPDATES(
        label = "Updates",
        sfSymbol = "bell.fill",
        accentColor = Color(0xFF5856D6),
        bannerTitle = "News, Subscriptions, and Social",
        bannerBody = "Stay updated with newsletters, security alerts, and automated notices."
    ),
    PROMOTIONS(
        label = "Promotions",
        sfSymbol = "megaphone.fill",
        accentColor = Color(0xFFFF2D55),
        bannerTitle = "Special Offers, Deals, and More",
        bannerBody = "See what's new from businesses and organizations you recognize."
    ),
    ALL(
        label = "All Mail",
        sfSymbol = "tray.full",
        accentColor = Color(0xFF8E8E93),
        bannerTitle = "See All Messages",
        bannerBody = "Show messages from every category listed together for a quick glance."
    )
}

enum class SearchMailboxScope(val label: String) {
    ALL_MAILBOXES("All Mailboxes"),
    CURRENT_MAILBOX("Current Mailbox")
}

enum class SearchFilterToken(val label: String, val sfSymbol: String) {
    UNREAD("Unread", "envelope.badge"),
    FLAGGED("Flagged", "flag.fill"),
    ATTACHMENTS("Has Attachments", "paperclip"),
    VIP("VIP", "star.fill"),
    TODAY("Today", "calendar")
}

@Immutable
data class MailFilterConfig(
    val unreadOnly: Boolean = false,
    val flaggedOnly: Boolean = false,
    val toMeOnly: Boolean = false,
    val ccMeOnly: Boolean = false,
    val attachmentsOnly: Boolean = false,
    val vipOnly: Boolean = false,
    val todayOnly: Boolean = false
) {
    val isActive: Boolean
        get() = unreadOnly || flaggedOnly || toMeOnly || ccMeOnly || attachmentsOnly || vipOnly || todayOnly

    val summaryLabel: String
        get() = buildList {
            if (unreadOnly) add("Unread")
            if (flaggedOnly) add("Flagged")
            if (toMeOnly) add("To: Me")
            if (ccMeOnly) add("Cc: Me")
            if (attachmentsOnly) add("Attachments")
            if (vipOnly) add("VIP")
            if (todayOnly) add("Today")
        }.joinToString(", ")
}

@Immutable
data class SmartMailboxSpec(
    val key: String,
    val title: String,
    val sfSymbol: String,
    val tint: Color,
    val enabled: Boolean = true
)

@Immutable
data class MailAccount(
    val id: String,
    val title: String,
    val email: String,
    val provider: String,
    val accent: Color,
    val imapHost: String = "",
    val imapPort: Int = 993,
    val smtpHost: String = "",
    val smtpPort: Int = 465,
    val useStartTlsSmtp: Boolean = false,
    val isLiveConnected: Boolean = false,
    val folders: List<String> = listOf("Inbox", "Drafts", "Sent", "Junk", "Archive", "Trash")
)

@Immutable
data class AttachmentDraft(
    val id: String,
    val name: String,
    val sizeLabel: String,
    val isImage: Boolean,
    val uriString: String? = null
)

@Immutable
data class DraftSnapshot(
    val id: String,
    val fromAccountId: String,
    val to: String,
    val cc: String = "",
    val bcc: String = "",
    val subject: String,
    val body: String,
    val attachments: List<AttachmentDraft> = emptyList()
)

@Immutable
data class MailAttachmentMeta(
    val partId: String,
    val name: String,
    val mimeType: String = "application/octet-stream",
    val sizeLabel: String = "File",
    val encoding: String = "base64"
)

@Immutable
data class MailItem(
    val id: String,
    val accountId: String,
    val folderName: String = "Inbox",
    val senderName: String,
    val senderEmail: String,
    val toEmails: String = "me@mymail.app",
    val subject: String,
    val snippet: String,
    val body: String,
    val timestampLabel: String,
    val receivedAtMillis: Long = System.currentTimeMillis(),
    val isToday: Boolean = false,
    val isUnread: Boolean = false,
    val isFlagged: Boolean = false,
    val isVip: Boolean = false,
    val isMailingList: Boolean = false,
    val isBlocked: Boolean = false,
    val hasAttachments: Boolean = false,
    val attachmentName: String? = null,
    val attachmentSizeLabel: String? = null,
    val category: MailCategory = MailCategory.PRIMARY,
    val isPriority: Boolean = false,
    val prioritySummary: String? = null,
    val otpCode: String? = null,
    val otpExpiresAtMillis: Long? = null,
    val liveUpdateKind: LiveUpdateKind? = null,
    val liveUpdateBadgeText: String? = null,
    val liveUpdateProgressPct: Int = 0,
    val contextualActionTitle: String? = null,
    val contextualActionSubtitle: String? = null,
    val reminderLabel: String? = null,
    val avatarColor: Color = Color(0xFF007AFF),
    val serverUid: Long = -1L,
    val serverFolderName: String = "INBOX",
    val isSample: Boolean = false,
    val htmlBody: String? = null,
    val attachments: List<MailAttachmentMeta> = emptyList(),
    val fullBodyLoaded: Boolean = false
) {
    val initials: String
        get() = senderName
            .trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "M" }
}

val DynamicTypeOptions = listOf(
    IosDynamicTypeSize.Small,
    IosDynamicTypeSize.Medium,
    IosDynamicTypeSize.Large,
    IosDynamicTypeSize.XLarge,
    IosDynamicTypeSize.XXLarge
)

object SampleMailData {
    val initialSmartMailboxes = listOf(
        SmartMailboxSpec("all_inboxes", "All Inboxes", "tray.2", Color(0xFF007AFF), true),
        SmartMailboxSpec("vip", "VIP", "star.fill", Color(0xFFFF9500), true),
        SmartMailboxSpec("flagged", "Flagged", "flag.fill", Color(0xFFFF9500), true),
        SmartMailboxSpec("unread", "Unread", "envelope.badge", Color(0xFF007AFF), true),
        SmartMailboxSpec("remind_me", "Remind Me", "clock.fill", Color(0xFF5856D6), true),
        SmartMailboxSpec("attachments", "Attachments", "paperclip", Color(0xFF007AFF), true),
        SmartMailboxSpec("send_later", "Send Later", "paperplane.fill", Color(0xFF007AFF), false),
        SmartMailboxSpec("today", "Today", "calendar", Color(0xFF007AFF), false)
    )

    val initialAccounts = listOf(
        MailAccount(
            id = "acc_work",
            title = "Work Mail",
            email = "sanjib@shriramgreen.in",
            provider = "Google",
            accent = Color(0xFF007AFF)
        ),
        MailAccount(
            id = "acc_personal",
            title = "Personal Gmail",
            email = "sanjib.middya@gmail.com",
            provider = "Google",
            accent = Color(0xFF34C759)
        )
    )

    val initialVips = listOf(
        "Aarav Sen" to "aarav.sen@finops.in",
        "Riya Mukherjee" to "riya.m@branchops.in"
    )

    fun createInitialMessages(nowMs: Long = System.currentTimeMillis()): List<MailItem> = listOf(
        MailItem(
            id = "m_otp_mixed",
            accountId = "acc_work",
            senderName = "GitHub Security",
            senderEmail = "noreply@github.com",
            subject = "Device Sign-in Verification",
            snippet = "Enter security key G7@k9P to authorize your new session. Valid for 5 minutes.",
            body = "Hi Sanjib,\n\nA new sign-in requires confirmation. Use the single-use security key below:\n\nG7@k9P\n\nThis key stays active for the next 5 minutes and will automatically expire afterward.\n\nGitHub Trust & Safety",
            timestampLabel = "Just Now",
            receivedAtMillis = nowMs,
            isToday = true,
            isUnread = true,
            category = MailCategory.PRIMARY,
            isPriority = true,
            prioritySummary = "Mixed-character 2FA key G7@k9P · auto-trashes in 5 minutes.",
            otpCode = "G7@k9P",
            otpExpiresAtMillis = nowMs + 5 * 60_000L,
            liveUpdateKind = LiveUpdateKind.OTP,
            liveUpdateBadgeText = "G7@k9P",
            contextualActionTitle = "Security Key · G7@k9P",
            contextualActionSubtitle = "Auto-trashes after 5m expiry",
            isSample = true,
            avatarColor = Color(0xFF5856D6)
        ),
        MailItem(
            id = "m_otp",
            accountId = "acc_personal",
            senderName = "Axis Bank Security",
            senderEmail = "alerts@axisbank.com",
            subject = "Verification Code: 849206",
            snippet = "Your one-time verification code is 849206. Valid for the next 5 minutes.",
            body = "Dear Customer,\n\nUse the one-time password (OTP) 849206 to verify your Neo Visa Card login on My Mail.\n\nThis code expires in 5 minutes. Do not share this code with anyone.\n\nRegards,\nAxis Bank Security Team",
            timestampLabel = "2m ago",
            receivedAtMillis = nowMs - 120_000L,
            isToday = true,
            isUnread = true,
            category = MailCategory.PRIMARY,
            isPriority = true,
            prioritySummary = "One-time verification code 849206 · expires in 5 minutes.",
            otpCode = "849206",
            otpExpiresAtMillis = nowMs + 3 * 60_000L,
            liveUpdateKind = LiveUpdateKind.OTP,
            liveUpdateBadgeText = "849206",
            contextualActionTitle = "Verification Code · 849206",
            contextualActionSubtitle = "Tap Copy or Pin to Android 16 Live Update",
            isSample = true,
            avatarColor = Color(0xFFAF52DE)
        ),
        MailItem(
            id = "m1",
            accountId = "acc_work",
            senderName = "Aarav Sen",
            senderEmail = "aarav.sen@finops.in",
            subject = "Q1 EV Fleet Sanction Approval",
            snippet = "Final delivery order and insurance endorsement are attached for review before 4 PM.",
            body = "Hi Sanjib,\n\nThe Q1 commercial EV fleet sanction has been approved for Howrah branch. Please review the attached Delivery Order and confirm the eNACH mandate status before 4:00 PM today.\n\nBest regards,\nAarav",
            timestampLabel = "9:42 AM",
            receivedAtMillis = nowMs - 3_600_000L,
            isToday = true,
            isUnread = true,
            isFlagged = true,
            isVip = true,
            hasAttachments = true,
            attachmentName = "EV_Sanction_DO_2027.pdf",
            attachmentSizeLabel = "2.4 MB",
            category = MailCategory.PRIMARY,
            isPriority = true,
            prioritySummary = "Delivery Order & eNACH sign-off requested before 4:00 PM.",
            isSample = true,
            avatarColor = Color(0xFF007AFF)
        ),
        MailItem(
            id = "m_delivery",
            accountId = "acc_personal",
            senderName = "Amazon India",
            senderEmail = "shipment-tracking@amazon.in",
            subject = "Out for Delivery · Byomkesh Omnibus",
            snippet = "Your package is out for delivery in Howrah and will arrive by 6:00 PM today.",
            body = "Hello Sanjib,\n\nYour order #408-9217482 (Byomkesh Bakshi & Feluda Collection) is out for delivery with our courier partner in Ramrajatala, Howrah.\n\nExpected arrival: Today before 6:00 PM.",
            timestampLabel = "9:10 AM",
            receivedAtMillis = nowMs - 5_400_000L,
            isToday = true,
            isUnread = true,
            category = MailCategory.TRANSACTIONS,
            liveUpdateKind = LiveUpdateKind.DELIVERY,
            liveUpdateBadgeText = "Out for Delivery",
            liveUpdateProgressPct = 78,
            contextualActionTitle = "Out for Delivery · Byomkesh Omnibus",
            contextualActionSubtitle = "Arriving Today by 6:00 PM · Howrah",
            isSample = true,
            avatarColor = Color(0xFFFF9500)
        ),
        MailItem(
            id = "m_bank_debit",
            accountId = "acc_personal",
            senderName = "SBI Alerts",
            senderEmail = "alerts@sbi.co.in",
            subject = "UPI Debit Alert · ₹1,250.00",
            snippet = "₹1,250.00 debited from your SBI A/c XX4821 towards Swiggy UPI Ref 70192831.",
            body = "Dear Customer,\n\nYour State Bank of India A/c XX4821 has been debited for ₹1,250.00 on 02 Jan 2027 via UPI (Ref: 70192831).\n\nIf not done by you, report immediately.",
            timestampLabel = "8:45 AM",
            receivedAtMillis = nowMs - 7_200_000L,
            isToday = true,
            isUnread = true,
            category = MailCategory.TRANSACTIONS,
            liveUpdateKind = LiveUpdateKind.BANK_DEBIT,
            liveUpdateBadgeText = "₹1,250 Debited",
            liveUpdateProgressPct = 100,
            contextualActionTitle = "₹1,250.00 Debited · SBI A/c XX4821",
            contextualActionSubtitle = "Swiggy UPI · Ref 70192831",
            isSample = true,
            avatarColor = Color(0xFFFF3B30)
        ),
        MailItem(
            id = "m_refund",
            accountId = "acc_personal",
            senderName = "Flipkart Payments",
            senderEmail = "no-reply@flipkart.com",
            subject = "Refund Credited · ₹899.00",
            snippet = "Your refund of ₹899.00 has been credited back to your Axis Neo Visa Card.",
            body = "Hi Sanjib,\n\nGood news! Your refund of ₹899.00 for Order OD33109482 has been processed and credited to your Axis Bank Neo Visa Card.",
            timestampLabel = "8:20 AM",
            receivedAtMillis = nowMs - 9_000_000L,
            isToday = true,
            isUnread = false,
            category = MailCategory.TRANSACTIONS,
            liveUpdateKind = LiveUpdateKind.REFUND,
            liveUpdateBadgeText = "₹899 Refunded",
            liveUpdateProgressPct = 100,
            contextualActionTitle = "₹899.00 Refund Credited",
            contextualActionSubtitle = "Axis Neo Visa Card · Completed",
            isSample = true,
            avatarColor = Color(0xFF30B0C7)
        ),
        MailItem(
            id = "m2",
            accountId = "acc_personal",
            senderName = "IndiGo Airlines",
            senderEmail = "reservations@goindigo.in",
            subject = "Booking Confirmed · CCU to SXR",
            snippet = "Your May Kashmir itinerary is confirmed. Web check-in opens 48 hours before departure.",
            body = "Hello,\n\nYour flight booking from Kolkata (CCU) to Srinagar (SXR) is confirmed.\n\nPNR: K9X4LM\nDeparture: May 2027\nBaggage: 15 kg Check-in + 7 kg Cabin\n\nHave a pleasant journey!",
            timestampLabel = "8:15 AM",
            receivedAtMillis = nowMs - 10_800_000L,
            isToday = true,
            isUnread = true,
            hasAttachments = true,
            attachmentName = "Boarding_Itinerary.pdf",
            attachmentSizeLabel = "840 KB",
            category = MailCategory.TRANSACTIONS,
            liveUpdateKind = LiveUpdateKind.TICKET,
            liveUpdateBadgeText = "CCU → SXR",
            liveUpdateProgressPct = 45,
            contextualActionTitle = "Flight CCU → SXR · PNR K9X4LM",
            contextualActionSubtitle = "May 2027 · Confirmed Booking",
            isSample = true,
            avatarColor = Color(0xFF5856D6)
        ),
        MailItem(
            id = "m3",
            accountId = "acc_work",
            senderName = "GitHub Actions",
            senderEmail = "noreply@github.com",
            subject = "[My_Mail_V2] Native Glasmio Build Passed",
            snippet = "Workflow Build My Mail v2 Native APK completed cleanly in 42s.",
            body = "Run #320 succeeded on branch main.\n\nArtifact: MyMail-v2-preview.apk\nFramework: Glasmio 0.1.8 Liquid Glass\nStatus: Signed & Ready.",
            timestampLabel = "Yesterday",
            receivedAtMillis = nowMs - 86_400_000L,
            isUnread = false,
            isMailingList = true,
            category = MailCategory.UPDATES,
            isSample = true,
            avatarColor = Color(0xFF34C759)
        ),
        MailItem(
            id = "m4",
            accountId = "acc_personal",
            senderName = "IRCTC Rail Connect",
            senderEmail = "ticketadmin@irctc.co.in",
            subject = "Ticket Confirmed · 12331 Himgiri Express",
            snippet = "Group ticket confirmed for Howrah Jn to Jammu Tawi departure on Apr 30, 2027.",
            body = "Dear Passenger,\n\nYour e-ticket on 12331 Himgiri Express from Howrah Jn (HWH) to Jammu Tawi (JAT) is confirmed.\n\nPNR: 6521849012\nCoach: B4 · Departure: 23:55",
            timestampLabel = "Yesterday",
            receivedAtMillis = nowMs - 90_000_000L,
            isUnread = true,
            isFlagged = true,
            category = MailCategory.TRANSACTIONS,
            liveUpdateKind = LiveUpdateKind.TICKET,
            liveUpdateBadgeText = "12331 Himgiri",
            liveUpdateProgressPct = 35,
            contextualActionTitle = "12331 Himgiri Express · HWH → JAT",
            contextualActionSubtitle = "PNR 6521849012 · Confirmed",
            isSample = true,
            avatarColor = Color(0xFF30B0C7)
        ),
        MailItem(
            id = "m5",
            accountId = "acc_work",
            senderName = "Riya Mukherjee",
            senderEmail = "riya.m@branchops.in",
            subject = "Solar Loan Inspection Checklist",
            snippet = "Sharing the updated field verification sheet for tomorrow's site visits.",
            body = "Hi,\n\nPlease find the updated solar financing checklist for tomorrow's field visits. Let me know if any dealer code needs priority onboarding.\n\nThanks,\nRiya",
            timestampLabel = "Wed",
            receivedAtMillis = nowMs - 172_800_000L,
            isUnread = false,
            isFlagged = true,
            isVip = true,
            reminderLabel = "Tonight · 8:00 PM",
            category = MailCategory.PRIMARY,
            isSample = true,
            avatarColor = Color(0xFFFF2D55)
        ),
        MailItem(
            id = "m6",
            accountId = "acc_personal",
            senderName = "Artsy Weekly",
            senderEmail = "info@artsy.net",
            subject = "Recommended for You · Contemporary Works",
            snippet = "Discover fresh finds and new favorites curated for your collection.",
            body = "Discover fresh finds and new favorites curated weekly from galleries worldwide.\n\nExplore new exhibitions, curated picks, and editorial stories.",
            timestampLabel = "Tue",
            receivedAtMillis = nowMs - 259_200_000L,
            isUnread = false,
            isMailingList = true,
            category = MailCategory.PROMOTIONS,
            isSample = true,
            avatarColor = Color(0xFFFF2D55)
        )
    )
}
