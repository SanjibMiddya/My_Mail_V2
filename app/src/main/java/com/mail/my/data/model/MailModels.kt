package com.mail.my.data.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class MailCategory(val label: String, val sfSymbol: String) {
    ALL("All", "tray.full"),
    PRIMARY("Primary", "person.fill"),
    TRANSACTIONS("Orders", "cart.fill"),
    UPDATES("Updates", "bell.fill"),
    PROMOTIONS("Promos", "megaphone.fill")
}

enum class SearchScope(val label: String) {
    ALL("All"),
    FROM("From"),
    SUBJECT("Subject"),
    BODY("Body")
}

@Immutable
data class MailAccount(
    val id: String,
    val title: String,
    val email: String,
    val accent: Color,
    val folders: List<String> = listOf("Inbox", "Sent", "Drafts", "Archive", "Trash")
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
    val isUnread: Boolean = false,
    val isFlagged: Boolean = false,
    val hasAttachments: Boolean = false,
    val attachmentName: String? = null,
    val category: MailCategory = MailCategory.PRIMARY,
    val isPriority: Boolean = false,
    val prioritySummary: String? = null,
    val avatarColor: Color = Color(0xFF007AFF)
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

object SampleMailData {
    val accounts = listOf(
        MailAccount(
            id = "acc_work",
            title = "Work Mail",
            email = "work@mymail.app",
            accent = Color(0xFF007AFF)
        ),
        MailAccount(
            id = "acc_personal",
            title = "Personal",
            email = "personal@mymail.app",
            accent = Color(0xFF34C759)
        )
    )

    val initialMessages = listOf(
        MailItem(
            id = "m1",
            accountId = "acc_work",
            senderName = "Aarav Sen",
            senderEmail = "aarav.sen@finops.in",
            subject = "Q1 EV Fleet Sanction Approval",
            snippet = "Final delivery order and insurance endorsement are attached for review before 4 PM.",
            body = "Hi,\n\nThe Q1 commercial EV fleet sanction has been approved. Please review the attached Delivery Order and confirm the NACH mandate status before 4:00 PM today.\n\nBest regards,\nAarav",
            timestampLabel = "9:42 AM",
            isUnread = true,
            isFlagged = true,
            hasAttachments = true,
            attachmentName = "EV_Sanction_DO_2027.pdf",
            category = MailCategory.PRIMARY,
            isPriority = true,
            prioritySummary = "Delivery Order & NACH mandate sign-off requested before 4:00 PM.",
            avatarColor = Color(0xFF007AFF)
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
            isUnread = true,
            hasAttachments = true,
            attachmentName = "Boarding_Itinerary.pdf",
            category = MailCategory.TRANSACTIONS,
            isPriority = true,
            prioritySummary = "Confirmed CCU → SXR itinerary (PNR K9X4LM) with e-ticket attached.",
            avatarColor = Color(0xFF5856D6)
        ),
        MailItem(
            id = "m3",
            accountId = "acc_work",
            senderName = "GitHub Actions",
            senderEmail = "noreply@github.com",
            subject = "[My_Mail_V2] Native Glasmio Build Passed",
            snippet = "Workflow Build My Mail v2 Native APK completed cleanly in 42s.",
            body = "Run #303 succeeded on branch main.\n\nArtifact: MyMail-v2-preview.apk\nFramework: Glasmio 0.1.8 Liquid Glass\nStatus: Signed & Ready.",
            timestampLabel = "Yesterday",
            isUnread = false,
            category = MailCategory.UPDATES,
            avatarColor = Color(0xFF34C759)
        ),
        MailItem(
            id = "m4",
            accountId = "acc_personal",
            senderName = "Axis Bank Alerts",
            senderEmail = "alerts@axisbank.com",
            subject = "Monthly Statement Ready",
            snippet = "Your Neo Visa Credit Card statement for December is now available to view.",
            body = "Dear Cardholder,\n\nYour monthly statement is ready. Total amount due and minimum due details are summarized inside your banking app.\n\nThank you for banking with us.",
            timestampLabel = "Yesterday",
            isUnread = true,
            hasAttachments = true,
            attachmentName = "Statement_Dec.pdf",
            category = MailCategory.TRANSACTIONS,
            avatarColor = Color(0xFFFF9500)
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
            isUnread = false,
            isFlagged = true,
            category = MailCategory.PRIMARY,
            avatarColor = Color(0xFFFF2D55)
        ),
        MailItem(
            id = "m6",
            accountId = "acc_personal",
            senderName = "Apple Design Notes",
            senderEmail = "news@design.apple.com",
            subject = "Crafting Fluid Optical Interfaces",
            snippet = "Explore continuous corners, real-time refraction, and tactile spring physics.",
            body = "Discover how optical glass surfaces, continuous squircle geometry, and responsive gesture handoffs keep focus on content.",
            timestampLabel = "Tue",
            isUnread = false,
            category = MailCategory.PROMOTIONS,
            avatarColor = Color(0xFFAF52DE)
        ),
        MailItem(
            id = "m7",
            accountId = "acc_work",
            senderName = "Shriram Operations",
            senderEmail = "ops@shriramgreen.in",
            subject = "Dealer Onboarding Batch #14",
            snippet = "Three new commercial EV dealer codes have been activated for Howrah branch.",
            body = "Team,\n\nDealer codes for batch #14 are now live in ZIVA LOS. You can begin lead entries and CRIF checks immediately.\n\nRegards,\nOperations Desk",
            timestampLabel = "Mon",
            isUnread = false,
            category = MailCategory.UPDATES,
            avatarColor = Color(0xFF007AFF)
        ),
        MailItem(
            id = "m8",
            accountId = "acc_personal",
            senderName = "IRCTC Rail Connect",
            senderEmail = "ticketadmin@irctc.co.in",
            subject = "Journey Reminder · Himgiri Express",
            snippet = "Group itinerary reference saved for Howrah to Jammu Tawi departure.",
            body = "Dear Passenger,\n\nThis is a reminder for your saved group booking checklist on 12331 Himgiri Express from Howrah Jn (HWH) to Jammu Tawi (JAT).\n\nWish you a safe journey!",
            timestampLabel = "Sun",
            isUnread = true,
            isFlagged = true,
            category = MailCategory.TRANSACTIONS,
            avatarColor = Color(0xFF30B0C7)
        ),
        MailItem(
            id = "m9",
            accountId = "acc_personal",
            senderName = "BookStore Kolkata",
            senderEmail = "orders@college-street.in",
            subject = "Dispatched: Byomkesh & Feluda Collection",
            snippet = "Your paperback order has been packed and handed over to courier.",
            body = "Hello,\n\nYour order containing Byomkesh Bakshi Omnibus and Feluda Samagra has been dispatched and will arrive within 2 business days.\n\nHappy reading!",
            timestampLabel = "Dec 28",
            isUnread = false,
            category = MailCategory.TRANSACTIONS,
            avatarColor = Color(0xFFFF9500)
        ),
        MailItem(
            id = "m10",
            accountId = "acc_work",
            senderName = "Cloud Security Notice",
            senderEmail = "security@mymail.app",
            subject = "New Sign-in from Redmi Note 13 Pro+",
            snippet = "Verified hardware-backed session active on HyperOS 3.",
            body = "A sign-in to your My Mail workspace was verified from Redmi Note 13 Pro+ 5G (Howrah, West Bengal). No action is required if this was you.",
            timestampLabel = "Dec 26",
            isUnread = false,
            category = MailCategory.UPDATES,
            avatarColor = Color(0xFF34C759)
        )
    )
}
