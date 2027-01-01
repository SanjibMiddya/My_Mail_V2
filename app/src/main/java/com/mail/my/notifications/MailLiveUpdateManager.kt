package com.mail.my.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.core.content.ContextCompat
import com.mail.my.MainActivity
import com.mail.my.R
import com.mail.my.data.model.LiveUpdateKind

/**
 * Full Android 16 (API 36+) Live Updates Suite for My Mail v2:
 *  - Crisp monochrome `R.drawable.ic_stat_mymail` status-bar pill + app `largeIcon` on expanded card.
 *  - Native SystemUI chronometer countdown (`setUsesChronometer + setChronometerCountDown + setWhen`) ->
 *    NEVER freezes in background!
 *  - Supports:
 *      1. OTP / 2FA Verification Codes (any digits/letters/symbols + one-tap Copy button!)
 *      2. Delivery & Order Tracking (segmented `ProgressStyle` bar)
 *      3. Flight / Train Ticket Confirmations (PNR & route pill)
 *      4. Bank Debit / Credit & Refund Alerts (2-min auto-dismiss smart pill)
 *      5. Undo Send 8s Countdown & Document Save Progress
 */
object MailLiveUpdateManager {
    private const val TAG = "MyMailLiveUpdate"
    private const val CHANNEL_ID = "mymail_live_updates_v2"
    private const val CHANNEL_NAME = "Mail Live Updates"

    const val NOTIF_ID_OTP = 2601
    const val NOTIF_ID_UNDO_SEND = 2602
    const val NOTIF_ID_TRANSFER = 2603
    const val NOTIF_ID_DELIVERY = 2604
    const val NOTIF_ID_TICKET = 2605
    const val NOTIF_ID_FINANCE = 2606

    @Volatile var onOtpCopied: ((String) -> Unit)? = null
    @Volatile var onUndoSendFromNotification: (() -> Unit)? = null
    @Volatile var onCancelTransfer: (() -> Unit)? = null

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    private fun ensureChannel(context: Context): NotificationManager? {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return null
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Live OTP codes, deliveries, tickets, bank alerts, Undo Send & file saves"
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            nm.createNotificationChannel(ch)
        }
        return nm
    }

    private fun contentOpenIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            100,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun dismissPendingIntent(context: Context, notifId: Int): PendingIntent {
        val intent = Intent(context, MailLiveActionReceiver::class.java).apply {
            action = MailLiveActionReceiver.ACTION_CANCEL_LIVE
            putExtra(MailLiveActionReceiver.EXTRA_NOTIF_ID, notifId)
        }
        return PendingIntent.getBroadcast(
            context,
            notifId * 10 + 9,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun applyAndroid16LiveUpdatePromotions(
        builder: Notification.Builder,
        shortCriticalText: String,
        progress: Int,
        maxProgress: Int,
        segmentColor: Int
    ) {
        builder.setOngoing(true)
        builder.setOnlyAlertOnce(true)
        builder.setCategory(Notification.CATEGORY_PROGRESS)
        builder.setColorized(false)
        builder.addExtras(
            Bundle().apply {
                putBoolean("android.requestPromotedOngoing", true)
            }
        )

        if (Build.VERSION.SDK_INT >= 36) {
            runCatching {
                val m = Notification.Builder::class.java.getMethod("setShortCriticalText", CharSequence::class.java)
                m.invoke(builder, shortCriticalText)
            }.onFailure { Log.d(TAG, "setShortCriticalText fallback: ${it.message}") }

            runCatching {
                val psClass = Class.forName("android.app.Notification\$ProgressStyle")
                val segClass = Class.forName("android.app.Notification\$ProgressStyle\$Segment")
                val ps = psClass.getDeclaredConstructor().newInstance()
                val seg = segClass.getDeclaredConstructor(Int::class.javaPrimitiveType).newInstance(maxProgress.coerceAtLeast(1))
                segClass.getMethod("setColor", Int::class.javaPrimitiveType).invoke(seg, segmentColor)
                psClass.getMethod("setProgressSegments", List::class.java).invoke(ps, listOf(seg))
                psClass.getMethod("setProgress", Int::class.javaPrimitiveType).invoke(ps, progress.coerceIn(0, maxProgress))
                psClass.getMethod("setStyledByProgress", Boolean::class.javaPrimitiveType).invoke(ps, true)
                builder.setStyle(ps as Notification.Style)
            }.onFailure {
                builder.setProgress(maxProgress, progress, false)
            }
        } else {
            builder.setProgress(maxProgress, progress, false)
        }
    }

    fun showOtpLiveUpdate(
        context: Context,
        sender: String,
        otpCode: String,
        endTimeMillis: Long,
        remainingSec: Int = 120,
        totalSec: Int = 120
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        val nm = ensureChannel(context) ?: return false

        val copyIntent = Intent(context, MailLiveActionReceiver::class.java).apply {
            action = MailLiveActionReceiver.ACTION_COPY_OTP
            putExtra(MailLiveActionReceiver.EXTRA_OTP_CODE, otpCode)
            putExtra(MailLiveActionReceiver.EXTRA_NOTIF_ID, NOTIF_ID_OTP)
        }
        val copyPending = PendingIntent.getBroadcast(
            context,
            NOTIF_ID_OTP * 10 + 1,
            copyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val copyAction = Notification.Action.Builder(
            Icon.createWithResource(context, android.R.drawable.ic_menu_edit),
            "Copy $otpCode",
            copyPending
        ).build()

        val dismissAction = Notification.Action.Builder(
            Icon.createWithResource(context, android.R.drawable.ic_menu_close_clear_cancel),
            "Dismiss",
            dismissPendingIntent(context, NOTIF_ID_OTP)
        ).build()

        val elapsed = (totalSec - remainingSec).coerceIn(0, totalSec)
        val remainingMs = (endTimeMillis - System.currentTimeMillis()).coerceAtLeast(1000L)

        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mymail)
            .setLargeIcon(Icon.createWithResource(context, R.mipmap.ic_launcher))
            .setContentTitle("Code: $otpCode")
            .setContentText("$sender · Verification")
            .setSubText("Live OTP")
            .setWhen(endTimeMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setTimeoutAfter(remainingMs)
            .setContentIntent(contentOpenIntent(context))
            .addAction(copyAction)
            .addAction(dismissAction)
            .setColor(0xFF0A84FF.toInt())

        applyAndroid16LiveUpdatePromotions(
            builder = builder,
            shortCriticalText = otpCode,
            progress = elapsed,
            maxProgress = totalSec.coerceAtLeast(1),
            segmentColor = 0xFF0A84FF.toInt()
        )
        nm.notify(NOTIF_ID_OTP, builder.build())
        return true
    }

    /**
     * Posts a rich Android 16 Live Update for Delivery, Ticket, Bank Debit, Bank Credit, or Refund!
     */
    fun showSmartEventLiveUpdate(
        context: Context,
        kind: LiveUpdateKind,
        title: String,
        subtitle: String,
        shortPillText: String,
        progressPct: Int = 100
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        val nm = ensureChannel(context) ?: return false

        val (notifId, colorInt, timeoutMs) = when (kind) {
            LiveUpdateKind.DELIVERY -> Triple(NOTIF_ID_DELIVERY, 0xFFFF9500.toInt(), 30 * 60_000L)
            LiveUpdateKind.TICKET -> Triple(NOTIF_ID_TICKET, 0xFF5856D6.toInt(), 60 * 60_000L)
            LiveUpdateKind.BANK_DEBIT -> Triple(NOTIF_ID_FINANCE, 0xFFFF3B30.toInt(), 2 * 60_000L)
            LiveUpdateKind.BANK_CREDIT -> Triple(NOTIF_ID_FINANCE, 0xFF34C759.toInt(), 2 * 60_000L)
            LiveUpdateKind.REFUND -> Triple(NOTIF_ID_FINANCE, 0xFF30B0C7.toInt(), 2 * 60_000L)
            LiveUpdateKind.OTP -> Triple(NOTIF_ID_OTP, 0xFF0A84FF.toInt(), 5 * 60_000L)
        }

        val dismissAction = Notification.Action.Builder(
            Icon.createWithResource(context, android.R.drawable.ic_menu_close_clear_cancel),
            "Dismiss",
            dismissPendingIntent(context, notifId)
        ).build()

        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mymail)
            .setLargeIcon(Icon.createWithResource(context, R.mipmap.ic_launcher))
            .setContentTitle(title)
            .setContentText(subtitle)
            .setSubText(kind.label)
            .setTimeoutAfter(timeoutMs)
            .setContentIntent(contentOpenIntent(context))
            .addAction(dismissAction)
            .setColor(colorInt)

        applyAndroid16LiveUpdatePromotions(
            builder = builder,
            shortCriticalText = shortPillText.take(14),
            progress = progressPct.coerceIn(5, 100),
            maxProgress = 100,
            segmentColor = colorInt
        )
        nm.notify(notifId, builder.build())
        return true
    }

    fun showUndoSendLiveUpdate(
        context: Context,
        subject: String,
        endTimeMillis: Long,
        remainingSec: Int,
        totalSec: Int = 8
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        val nm = ensureChannel(context) ?: return false

        val undoIntent = Intent(context, MailLiveActionReceiver::class.java).apply {
            action = MailLiveActionReceiver.ACTION_UNDO_SEND
            putExtra(MailLiveActionReceiver.EXTRA_NOTIF_ID, NOTIF_ID_UNDO_SEND)
        }
        val undoPending = PendingIntent.getBroadcast(
            context,
            NOTIF_ID_UNDO_SEND * 10 + 1,
            undoIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val undoAction = Notification.Action.Builder(
            Icon.createWithResource(context, android.R.drawable.ic_menu_revert),
            "Undo",
            undoPending
        ).build()

        val progress = (totalSec - remainingSec).coerceIn(0, totalSec)
        val remainingMs = (endTimeMillis - System.currentTimeMillis()).coerceAtLeast(1000L)

        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mymail)
            .setLargeIcon(Icon.createWithResource(context, R.mipmap.ic_launcher))
            .setContentTitle("Sending Mail")
            .setContentText(subject)
            .setSubText("Tap Undo to cancel")
            .setWhen(endTimeMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setTimeoutAfter(remainingMs)
            .setContentIntent(contentOpenIntent(context))
            .addAction(undoAction)
            .setColor(0xFF34C759.toInt())

        applyAndroid16LiveUpdatePromotions(
            builder = builder,
            shortCriticalText = "Send ${remainingSec}s",
            progress = progress,
            maxProgress = totalSec.coerceAtLeast(1),
            segmentColor = 0xFF34C759.toInt()
        )
        nm.notify(NOTIF_ID_UNDO_SEND, builder.build())
        return true
    }

    fun showTransferLiveUpdate(
        context: Context,
        fileName: String,
        progressPct: Int,
        isUpload: Boolean = false
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        val nm = ensureChannel(context) ?: return false

        val cancelAction = Notification.Action.Builder(
            Icon.createWithResource(context, android.R.drawable.ic_menu_close_clear_cancel),
            "Cancel",
            dismissPendingIntent(context, NOTIF_ID_TRANSFER)
        ).build()

        val verb = if (isUpload) "Uploading" else "Saving"
        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mymail)
            .setLargeIcon(Icon.createWithResource(context, R.mipmap.ic_launcher))
            .setContentTitle("$verb $fileName")
            .setContentText("$progressPct% complete")
            .setContentIntent(contentOpenIntent(context))
            .addAction(cancelAction)
            .setColor(0xFF5856D6.toInt())

        applyAndroid16LiveUpdatePromotions(
            builder = builder,
            shortCriticalText = "$progressPct%",
            progress = progressPct.coerceIn(0, 100),
            maxProgress = 100,
            segmentColor = 0xFF5856D6.toInt()
        )
        nm.notify(NOTIF_ID_TRANSFER, builder.build())
        return true
    }

    fun cancel(context: Context, notifId: Int) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.cancel(notifId)
    }
}
