package com.mail.my.notifications

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast

/**
 * Handles one-tap actions straight from New Mail Notifications & Android 16 Live Update pills:
 *  - Copy OTP -> copies code to clipboard and dismisses Live Update
 *  - Mark Read -> marks email read in-app & cancels the notification
 *  - Undo Send -> triggers active in-app undo callback
 *  - Dismiss / Cancel -> cancels any active Live Update notification
 */
class MailLiveActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, -1)

        when (intent.action) {
            ACTION_COPY_OTP -> {
                val otp = intent.getStringExtra(EXTRA_OTP_CODE).orEmpty()
                if (otp.isNotBlank()) {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("OTP Code", otp))
                    Toast.makeText(context, "OTP $otp copied", Toast.LENGTH_SHORT).show()
                }
                if (notifId > 0) nm?.cancel(notifId)
                MailLiveUpdateManager.onOtpCopied?.invoke(otp)
            }

            ACTION_MARK_READ -> {
                val mailId = intent.getStringExtra(EXTRA_MAIL_ID).orEmpty()
                if (notifId > 0) nm?.cancel(notifId)
                if (mailId.isNotBlank()) {
                    MailLiveUpdateManager.onMarkReadFromNotification?.invoke(mailId)
                }
            }

            ACTION_UNDO_SEND -> {
                if (notifId > 0) nm?.cancel(notifId)
                MailLiveUpdateManager.onUndoSendFromNotification?.invoke()
            }

            ACTION_CANCEL_LIVE -> {
                if (notifId > 0) nm?.cancel(notifId)
                MailLiveUpdateManager.onCancelTransfer?.invoke()
            }
        }
    }

    companion object {
        const val ACTION_COPY_OTP = "com.mail.my.ACTION_COPY_OTP"
        const val ACTION_MARK_READ = "com.mail.my.ACTION_MARK_READ"
        const val ACTION_UNDO_SEND = "com.mail.my.ACTION_UNDO_SEND"
        const val ACTION_CANCEL_LIVE = "com.mail.my.ACTION_CANCEL_LIVE"
        const val EXTRA_OTP_CODE = "extra_otp_code"
        const val EXTRA_MAIL_ID = "extra_mail_id"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
    }
}
