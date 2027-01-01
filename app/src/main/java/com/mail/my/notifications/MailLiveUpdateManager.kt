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

/**
 * Native Android 16 (API 36+) Live Updates Manager for My Mail v2:
 *  - Uses crisp monochrome `R.drawable.ic_stat_mymail` for the status-bar Live Update pill
 *    AND `R.mipmap.ic_launcher` as `largeIcon` so the expanded card also shows the app logo cleanly!
 *  - Uses Android's native SystemUI chronometer (`setUsesChronometer(true)` + `setChronometerCountDown(true)`
 *    + `setWhen(endTimeMs)` + `setTimeoutAfter(...)`) so countdowns tick smoothly even in background
 *    and NEVER freeze at 38s!
 */
object MailLiveUpdateManager {
    private const val TAG = "MyMailLiveUpdate"
    private const val CHANNEL_ID = "mymail_live_updates_v2"
    private const val CHANNEL_NAME = "Mail Live Updates"

    const val NOTIF_ID_OTP = 2601
    const val NOTIF_ID_UNDO_SEND = 2602
    const val NOTIF_ID_TRANSFER = 2603

    @Volatile var onOtpCopied: ((String) -> Unit)? = null
    @Volatile var onUndoSendFromNotification: (() -> Unit)? = null
    @Volatile var onCancelTransfer: (() -> Unit)? = null

    private val otpRegex = Regex(
        """(?i)(?:otp|code|passcode|pin|verification)[^0-9]{0,18}(\d{4,8})\b|\b(\d{6})\b"""
    )

    fun extractOtpCode(text: String): String? {
        val m = otpRegex.find(text) ?: return null
        return m.groupValues[1].ifBlank { m.groupValues[2] }.takeIf { it.length in 4..8 }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun ensureChannel(context: Context): NotificationManager? {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return null
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Live OTP codes, Undo Send timers, and attachment transfer progress"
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

    /**
     * Posts/updates an Android 16 Live Update pill displaying the OTP code directly in the status bar
     * with a native SystemUI countdown chronometer (never freezes in background!) and one-tap **Copy** button!
     */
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

        val dismissIntent = Intent(context, MailLiveActionReceiver::class.java).apply {
            action = MailLiveActionReceiver.ACTION_CANCEL_LIVE
            putExtra(MailLiveActionReceiver.EXTRA_NOTIF_ID, NOTIF_ID_OTP)
        }
        val dismissPending = PendingIntent.getBroadcast(
            context,
            NOTIF_ID_OTP * 10 + 2,
            dismissIntent,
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
            dismissPending
        ).build()

        val elapsed = (totalSec - remainingSec).coerceIn(0, totalSec)
        val remainingMs = (endTimeMillis - System.currentTimeMillis()).coerceAtLeast(1000L)

        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mymail)
            .setLargeIcon(Icon.createWithResource(context, R.mipmap.ic_launcher))
            .setContentTitle("OTP: $otpCode")
            .setContentText("$sender · Verification Code")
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

        val cancelIntent = Intent(context, MailLiveActionReceiver::class.java).apply {
            action = MailLiveActionReceiver.ACTION_CANCEL_LIVE
            putExtra(MailLiveActionReceiver.EXTRA_NOTIF_ID, NOTIF_ID_TRANSFER)
        }
        val cancelPending = PendingIntent.getBroadcast(
            context,
            NOTIF_ID_TRANSFER * 10 + 1,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cancelAction = Notification.Action.Builder(
            Icon.createWithResource(context, android.R.drawable.ic_menu_close_clear_cancel),
            "Cancel",
            cancelPending
        ).build()

        val verb = if (isUpload) "Uploading" else "Downloading"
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
