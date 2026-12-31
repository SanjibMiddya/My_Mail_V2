package com.mail.my.data.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class MailCategory(val label: String, val tint: Color) {
    ALL("All Mail", Color(0xFF636366)),
    PRIMARY("Primary", Color(0xFF0A84FF)),
    TRANSACTIONS("Transactions", Color(0xFF30D158)),
    UPDATES("Updates", Color(0xFF5E5CE6)),
    PROMOTIONS("Promotions", Color(0xFFFF375F))
}

enum class SearchField(val label: String) {
    TO("To"),
    FROM("From"),
    SUBJECT("Subject"),
    BODY("Body")
}

@Immutable
data class MailItem(
    val id: String,
    val accountId: String,
    val folderName: String,
    val senderName: String,
    val senderEmail: String,
    val toEmails: String,
    val subject: String,
    val snippet: String,
    val body: String,
    val timestampLabel: String,
    val isUnread: Boolean,
    val isFlagged: Boolean = false,
    val hasAttachments: Boolean = false,
    val threadCount: Int = 1,
    val category: MailCategory = MailCategory.PRIMARY,
    val isPriority: Boolean = false,
    val prioritySummary: String? = null,
    val avatarColor: Color = Color(0xFF0A84FF)
) {
    val initials: String
        get() {
            val parts = senderName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (parts.isEmpty()) return "?"
            val a = parts.first().firstOrNull()?.uppercaseChar() ?: '?'
            val b = if (parts.size > 1) parts.last().firstOrNull()?.uppercaseChar()?.toString() ?: "" else ""
            return "$a$b"
        }
}

@Immutable
data class MailAccount(
    val id: String,
    val title: String,
    val email: String,
    val accent: Color,
    val folders: List<String> = listOf("Inbox", "Sent", "Drafts", "Archive", "Junk", "Trash")
)

object SampleMailData {
    val accounts = listOf(
        MailAccount(
            id = "acc_work",
            title = "Work Mail",
            email = "work@example.in",
            accent = Color(0xFF0A84FF)
        ),
        MailAccount(
            id = "acc_personal",
            title = "Personal Gmail",
            email = "personal@gmail.com",
            accent = Color(0xFF30D158)
        )
    )

    val initialMessages = listOf(
        MailItem(
            id = "m1",
            accountId = "acc_personal",
            folderName = "Inbox",
            senderName = "Axis Bank Alerts",
            senderEmail = "alerts@axisbank.com",
            toEmails = "personal@gmail.com",
            subject = "Transaction Alert: UPI payment of ₹1,450.00",
            snippet = "Your account ending 4821 has been debited for ₹1,450.00 via UPI Ref 7012948102.",
            body = "Dear Customer,\n\nYour account ending 4821 has been debited for ₹1,450.00 on 01-Jan-2027 via UPI.\n\nMerchant: Swiggy Instamart\nUPI Ref: 7012948102\nAvailable Balance: ₹48,920.40\n\nIf you did not authorize this transaction, please report it immediately.",
            timestampLabel = "9:42 AM",
            isUnread = true,
            category = MailCategory.TRANSACTIONS,
            isPriority = true,
            prioritySummary = "UPI debit of ₹1,450.00 from account ending 4821 at Swiggy Instamart.",
            avatarColor = Color(0xFF97144D)
        ),
        MailItem(
            id = "m2",
            accountId = "acc_work",
            folderName = "Inbox",
            senderName = "Branch Operations",
            senderEmail = "ops@company.in",
            toEmails = "work@example.in",
            subject = "Q1 Sanction Files — Verification Checklist",
            snippet = "Please verify the updated KYC documents for the three pending files before 4 PM today.",
            body = "Hi,\n\nPlease verify the updated KYC and quotation documents for the three pending sanction files before 4:00 PM today.\n\nLet me know once uploaded so we can clear disbursement before evening.\n\nRegards,\nBranch Operations",
            timestampLabel = "9:15 AM",
            isUnread = true,
            isFlagged = true,
            hasAttachments = true,
            threadCount = 3,
            category = MailCategory.PRIMARY,
            isPriority = true,
            prioritySummary = "Verify KYC & quotations for 3 pending sanction files before 4:00 PM today.",
            avatarColor = Color(0xFF30D158)
        ),
        MailItem(
            id = "m3",
            accountId = "acc_personal",
            folderName = "Inbox",
            senderName = "IRCTC Ticket Confirmation",
            senderEmail = "ticketadmin@irctc.co.in",
            toEmails = "personal@gmail.com",
            subject = "Electronic Reservation Slip — Express (12331)",
            snippet = "PNR 6529401822 confirmed from Howrah Jn (HWH) to Jammu Tawi (JAT) — Coach B4.",
            body = "Dear Passenger,\n\nYour e-ticket for 12331 EXPRESS has been confirmed.\n\nBoarding: Howrah Jn (HWH)\nDestination: Jammu Tawi (JAT)\nDeparture: 23:55 IST\nCoach / Seat: B4 / 24, 25\n\nWish you a safe and pleasant journey!",
            timestampLabel = "8:30 AM",
            isUnread = true,
            hasAttachments = true,
            category = MailCategory.TRANSACTIONS,
            isPriority = true,
            prioritySummary = "Confirmed PNR 6529401822 from Howrah Jn to Jammu Tawi (Coach B4).",
            avatarColor = Color(0xFF0A84FF)
        ),
        MailItem(
            id = "m4",
            accountId = "acc_personal",
            folderName = "Inbox",
            senderName = "GitHub Actions",
            senderEmail = "notifications@github.com",
            toEmails = "personal@gmail.com",
            subject = "[My_Mail_V2] Native Kotlin Compose APK Build Passed",
            snippet = "Workflow Build My Mail v2 Native APK succeeded in 3m 42s on branch main.",
            body = "Run #1 — Build My Mail v2 Native APK\n\nStatus: Succeeded\nBranch: main\nArtifact: MyMail-v2-preview.apk (120Hz AOT Release Build)\n\nAll Kotlin Compose & Liquid Glass shader checks passed with 0 errors.",
            timestampLabel = "Yesterday",
            isUnread = false,
            category = MailCategory.UPDATES,
            avatarColor = Color(0xFF5E5CE6)
        ),
        MailItem(
            id = "m5",
            accountId = "acc_personal",
            folderName = "Inbox",
            senderName = "Receipt Notifications",
            senderEmail = "care@merchant.co",
            toEmails = "personal@gmail.com",
            subject = "Monthly Plan Installment Receipt #4",
            snippet = "Thank you for completing your monthly installment. Your updated statement is attached.",
            body = "Dear Customer,\n\nThank you for completing installment #4 of your 12-month plan.\n\nReceipt No: RCP-2027-01948\nStatus: Credited\n\nWarm regards,\nCustomer Care",
            timestampLabel = "Yesterday",
            isUnread = false,
            hasAttachments = true,
            category = MailCategory.TRANSACTIONS,
            avatarColor = Color(0xFFFF9F0A)
        ),
        MailItem(
            id = "m6",
            accountId = "acc_personal",
            folderName = "Inbox",
            senderName = "Travel Planner",
            senderEmail = "notes@trips.app",
            toEmails = "personal@gmail.com",
            subject = "May Mountain Itinerary & Checklist",
            snippet = "Updated gondola slot timings, houseboat shortlist, and valley route stops.",
            body = "Hello!\n\nWe updated your May itinerary checklist with gondola slot timings, houseboat options, and route stops.\n\nReview it once you are free today.",
            timestampLabel = "31/12/26",
            isUnread = false,
            isFlagged = true,
            threadCount = 2,
            category = MailCategory.PRIMARY,
            avatarColor = Color(0xFFFF375F)
        ),
        MailItem(
            id = "m7",
            accountId = "acc_personal",
            folderName = "Inbox",
            senderName = "Minimalist Store",
            senderEmail = "hello@beminimalist.co",
            toEmails = "personal@gmail.com",
            subject = "New Year Offer — Flat 15% Off Daily Essentials",
            snippet = "Restock your SPF 50 sunscreen and cleanser with complimentary travel minis.",
            body = "Happy New Year!\n\nEnjoy flat 15% off on all daily sunscreens, cleansers, and serums until January 5.",
            timestampLabel = "30/12/26",
            isUnread = false,
            category = MailCategory.PROMOTIONS,
            avatarColor = Color(0xFF636366)
        ),
        MailItem(
            id = "m8",
            accountId = "acc_work",
            folderName = "Sent",
            senderName = "Me",
            senderEmail = "work@example.in",
            toEmails = "team@company.in",
            subject = "Monthly Summary Tracker — December",
            snippet = "Attached is the consolidated monthly summary report for December.",
            body = "Hello Team,\n\nPlease find attached the consolidated monthly summary report for December.\n\nThanks.",
            timestampLabel = "30/12/26",
            isUnread = false,
            hasAttachments = true,
            category = MailCategory.PRIMARY,
            avatarColor = Color(0xFF0A84FF)
        )
    )
}
