package com.mail.my.notifications

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.mail.my.data.model.LiveUpdateKind
import com.mail.my.data.storage.MailLocalStore
import com.mail.my.data.sync.ImapSmtpMailEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Native Android `JobService` (ZERO extra dependencies) for automatic background IMAP sync:
 *  - Runs every 15 minutes when any network is available (persisted across reboot).
 *  - Delta-syncs connected accounts, saves new emails to local cache, and posts real
 *    New Mail Notifications + Android 16 Live Updates for new OTP / Delivery / Ticket / Bank alerts!
 */
class MailSyncJobService : JobService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var runningJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        val ctx = applicationContext
        runningJob?.cancel()
        runningJob = serviceScope.launch {
            try {
                val accounts = MailLocalStore.loadAccounts(ctx).filter { it.isLiveConnected }
                if (accounts.isEmpty()) return@launch

                val livePrefs = MailLocalStore.loadLivePrefs(ctx)
                val syncWindow = MailLocalStore.getSyncWindow(ctx)
                val vips = MailLocalStore.loadVips(ctx)?.map { it.second.lowercase() }?.toSet() ?: emptySet()
                val existing = MailLocalStore.loadSyncedMessages(ctx)
                val existingById = existing.associateBy { it.id }
                val notifiedIds = MailLocalStore.loadNotifiedIds(ctx).toMutableSet()
                val firstBaseline = notifiedIds.isEmpty() && existing.isEmpty()

                val allFetched = mutableListOf<com.mail.my.data.model.MailItem>()
                for (acc in accounts) {
                    val pwd = MailLocalStore.getAccountPassword(ctx, acc.id) ?: continue
                    val res = ImapSmtpMailEngine.syncAccount(
                        account = acc,
                        password = pwd,
                        vipEmails = vips,
                        syncWindow = syncWindow,
                        existingCacheById = existingById,
                        includeSecondaryFolders = false // Fast Inbox check in background!
                    )
                    res.onSuccess { list -> allFetched.addAll(list) }
                }

                if (allFetched.isNotEmpty()) {
                    val fetchedMap = allFetched.associateBy { it.id }
                    val merged = (allFetched + existing.filter { it.id !in fetchedMap })
                        .sortedByDescending { it.receivedAtMillis }
                    MailLocalStore.saveSyncedMessages(ctx, merged)
                    MailLocalStore.setLastSyncMillis(ctx, System.currentTimeMillis())

                    if (firstBaseline) {
                        notifiedIds.addAll(allFetched.map { it.id })
                        MailLocalStore.saveNotifiedIds(ctx, notifiedIds)
                    } else {
                        val brandNewUnread = allFetched.filter { m ->
                            m.folderName == "Inbox" && m.isUnread && m.id !in notifiedIds
                        }
                        if (brandNewUnread.isNotEmpty()) {
                            notifiedIds.addAll(brandNewUnread.map { it.id })
                            MailLocalStore.saveNotifiedIds(ctx, notifiedIds)

                            if (livePrefs.newMailNotifications) {
                                MailLiveUpdateManager.showNewMailBatchNotifications(ctx, brandNewUnread)
                            }
                            if (livePrefs.masterEnabled) {
                                val topOtp = brandNewUnread.firstOrNull { !it.otpCode.isNullOrBlank() }
                                if (topOtp?.otpCode != null && livePrefs.otpEnabled) {
                                    val endMs = System.currentTimeMillis() + 120_000L
                                    MailLiveUpdateManager.showOtpLiveUpdate(ctx, topOtp.senderName, topOtp.otpCode, endMs, 120, 120)
                                } else {
                                    val topEvt = brandNewUnread.firstOrNull { it.liveUpdateKind != null }
                                    val kind = topEvt?.liveUpdateKind
                                    if (topEvt != null && kind != null) {
                                        val enabled = when (kind) {
                                            LiveUpdateKind.DELIVERY -> livePrefs.deliveryEnabled
                                            LiveUpdateKind.TICKET -> livePrefs.ticketEnabled
                                            LiveUpdateKind.BANK_DEBIT, LiveUpdateKind.BANK_CREDIT, LiveUpdateKind.REFUND -> livePrefs.financeEnabled
                                            LiveUpdateKind.OTP -> livePrefs.otpEnabled
                                        }
                                        if (enabled) {
                                            MailLiveUpdateManager.showSmartEventLiveUpdate(
                                                context = ctx,
                                                kind = kind,
                                                title = topEvt.contextualActionTitle ?: topEvt.subject,
                                                subtitle = topEvt.contextualActionSubtitle ?: topEvt.snippet,
                                                shortPillText = topEvt.liveUpdateBadgeText ?: kind.label,
                                                progressPct = topEvt.liveUpdateProgressPct.coerceIn(10, 100)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
                // Never crash background sync service
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        runningJob?.cancel()
        return true
    }

    companion object {
        private const val JOB_ID = 9271

        fun schedulePeriodicSync(context: Context) {
            runCatching {
                val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
                val existing = scheduler.getPendingJob(JOB_ID)
                if (existing != null) return
                val component = ComponentName(context.applicationContext, MailSyncJobService::class.java)
                val info = JobInfo.Builder(JOB_ID, component)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(15 * 60_000L)
                    .setPersisted(true)
                    .build()
                scheduler.schedule(info)
            }
        }
    }
}
