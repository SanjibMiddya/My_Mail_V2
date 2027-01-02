package com.mail.my.data.storage

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.mail.my.data.model.LiveUpdateKind
import com.mail.my.data.model.LiveUpdatePreferences
import com.mail.my.data.model.MailAccount
import com.mail.my.data.model.MailAttachmentMeta
import com.mail.my.data.model.MailCategory
import com.mail.my.data.model.MailItem
import com.mail.my.data.contacts.AvatarPriorityPreset
import com.mail.my.data.model.InboxViewMode
import com.mail.my.data.model.MailSyncWindow
import com.mail.my.data.model.SmartMailboxSpec
import io.github.neoruaa.glasmio.core.IosDynamicTypeSize
import com.mail.my.data.model.ThemeMode
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Phase 2 Persistent Local Store:
 *  - Encrypts real mail account passwords via Android Keystore AES-256-GCM (`MyMailV2CredKey`).
 *  - Persists connected accounts, synced real emails (offline cache), VIPs, theme/live-update settings,
 *    and `welcome_completed` so minimizing & reopening from Recents NEVER restarts or loses state!
 */

data class PersistedUiPrefs(
    val dynamicTypeSize: IosDynamicTypeSize = IosDynamicTypeSize.Large,
    val adaptiveGlass: Boolean = true,
    val glassDiffusion: Float = 0.5f,
    val progressiveTopBarBlur: Boolean = true,
    val reduceTransparency: Boolean = false,
    val hdrEffects: Boolean = false,
    val inboxViewMode: InboxViewMode = InboxViewMode.CATEGORIES,
    val showContactPhotos: Boolean = true,
    val avatarPriority: AvatarPriorityPreset = AvatarPriorityPreset.CONTACTS_WA_INTERNET
)

object MailLocalStore {
    private const val PREFS_NAME = "mymail_v2_prefs"
    private const val KEY_ALIAS = "MyMailV2CredKey"
    private const val KEY_WELCOME_DONE = "welcome_completed"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_SHOW_SAMPLES = "show_sample_mails"
    private const val KEY_ACCOUNTS_JSON = "accounts_json"
    private const val KEY_VIPS_JSON = "vips_json"
    private const val KEY_LIVE_PREFS_JSON = "live_prefs_json"
    private const val KEY_PWD_PREFIX = "enc_pwd_"
    private const val KEY_SYNC_WINDOW = "sync_window"
    private const val KEY_LAST_SYNC_MS = "last_sync_ms"
    private const val KEY_NOTIFIED_UIDS = "notified_uid_keys"
    private const val KEY_UI_PREFS_JSON = "ui_prefs_v1_json"
    private const val KEY_SMART_MAILBOXES_JSON = "smart_mailboxes_v1_json"
    private const val MESSAGES_FILE = "cached_messages.json"
    private const val CRASH_FILE = "last_crash_v2.txt"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isWelcomeCompleted(context: Context): Boolean =
        prefs(context).getBoolean(KEY_WELCOME_DONE, false)

    fun setWelcomeCompleted(context: Context, done: Boolean) {
        prefs(context).edit().putBoolean(KEY_WELCOME_DONE, done).apply()
    }

    fun getThemeMode(context: Context): ThemeMode {
        val raw = prefs(context).getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return runCatching { ThemeMode.valueOf(raw ?: ThemeMode.SYSTEM.name) }.getOrDefault(ThemeMode.SYSTEM)
    }

    fun setThemeMode(context: Context, mode: ThemeMode) {
        prefs(context).edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun getShowSampleMails(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_SAMPLES, true)

    fun setShowSampleMails(context: Context, show: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHOW_SAMPLES, show).apply()
    }

    fun getSyncWindow(context: Context): MailSyncWindow {
        val raw = prefs(context).getString(KEY_SYNC_WINDOW, MailSyncWindow.LAST_1_MONTH.name)
        return runCatching { MailSyncWindow.valueOf(raw ?: MailSyncWindow.LAST_1_MONTH.name) }
            .getOrDefault(MailSyncWindow.LAST_1_MONTH)
    }

    fun setSyncWindow(context: Context, window: MailSyncWindow) {
        prefs(context).edit().putString(KEY_SYNC_WINDOW, window.name).commit()
    }

    fun getLastSyncMillis(context: Context): Long =
        prefs(context).getLong(KEY_LAST_SYNC_MS, 0L)

    fun setLastSyncMillis(context: Context, millis: Long) {
        prefs(context).edit().putLong(KEY_LAST_SYNC_MS, millis).apply()
    }

    fun loadNotifiedIds(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_NOTIFIED_UIDS, emptySet())?.toSet() ?: emptySet()

    fun saveNotifiedIds(context: Context, ids: Set<String>) {
        val bounded = if (ids.size > 500) ids.toList().takeLast(500).toSet() else ids
        prefs(context).edit().putStringSet(KEY_NOTIFIED_UIDS, bounded).apply()
    }

    fun loadUiPrefs(context: Context): PersistedUiPrefs {
        val raw = prefs(context).getString(KEY_UI_PREFS_JSON, null) ?: return PersistedUiPrefs()
        return runCatching {
            val o = JSONObject(raw)
            val dts = runCatching { IosDynamicTypeSize.valueOf(o.optString("dts", IosDynamicTypeSize.Large.name)) }
                .getOrDefault(IosDynamicTypeSize.Large)
            val viewMode = runCatching { InboxViewMode.valueOf(o.optString("vm", InboxViewMode.CATEGORIES.name)) }
                .getOrDefault(InboxViewMode.CATEGORIES)
            val avPreset = runCatching { AvatarPriorityPreset.valueOf(o.optString("avp", AvatarPriorityPreset.CONTACTS_WA_INTERNET.name)) }
                .getOrDefault(AvatarPriorityPreset.CONTACTS_WA_INTERNET)
            PersistedUiPrefs(
                dynamicTypeSize = dts,
                adaptiveGlass = o.optBoolean("ag", true),
                glassDiffusion = o.optDouble("gd", 0.5).toFloat().coerceIn(0f, 1f),
                progressiveTopBarBlur = o.optBoolean("pb", true),
                reduceTransparency = o.optBoolean("rt", false),
                hdrEffects = o.optBoolean("hdr", false),
                inboxViewMode = viewMode,
                showContactPhotos = o.optBoolean("scp", true),
                avatarPriority = avPreset
            )
        }.getOrDefault(PersistedUiPrefs())
    }

    fun saveUiPrefs(context: Context, ui: PersistedUiPrefs) {
        val o = JSONObject().apply {
            put("dts", ui.dynamicTypeSize.name)
            put("ag", ui.adaptiveGlass)
            put("gd", ui.glassDiffusion.toDouble())
            put("pb", ui.progressiveTopBarBlur)
            put("rt", ui.reduceTransparency)
            put("hdr", ui.hdrEffects)
            put("vm", ui.inboxViewMode.name)
            put("scp", ui.showContactPhotos)
            put("avp", ui.avatarPriority.name)
        }
        prefs(context).edit().putString(KEY_UI_PREFS_JSON, o.toString()).commit()
    }

    fun loadSmartMailboxes(context: Context, defaults: List<SmartMailboxSpec>): List<SmartMailboxSpec> {
        val raw = prefs(context).getString(KEY_SMART_MAILBOXES_JSON, null) ?: return defaults
        return runCatching {
            val arr = JSONArray(raw)
            val byKey = defaults.associateBy { it.key }
            val ordered = mutableListOf<SmartMailboxSpec>()
            val seen = mutableSetOf<String>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val k = o.optString("k")
                val base = byKey[k] ?: continue
                if (seen.add(k)) {
                    ordered += base.copy(enabled = o.optBoolean("e", base.enabled))
                }
            }
            defaults.forEach { if (it.key !in seen) ordered += it }
            ordered.ifEmpty { defaults }
        }.getOrDefault(defaults)
    }

    fun saveSmartMailboxes(context: Context, list: List<SmartMailboxSpec>) {
        val arr = JSONArray()
        list.forEach { m -> arr.put(JSONObject().put("k", m.key).put("e", m.enabled)) }
        prefs(context).edit().putString(KEY_SMART_MAILBOXES_JSON, arr.toString()).commit()
    }

    fun loadLivePrefs(context: Context): LiveUpdatePreferences {
        val raw = prefs(context).getString(KEY_LIVE_PREFS_JSON, null) ?: return LiveUpdatePreferences()
        return runCatching {
            val o = JSONObject(raw)
            LiveUpdatePreferences(
                masterEnabled = o.optBoolean("master", true),
                newMailNotifications = o.optBoolean("newMail", true),
                otpEnabled = o.optBoolean("otp", true),
                deliveryEnabled = o.optBoolean("delivery", true),
                ticketEnabled = o.optBoolean("ticket", true),
                financeEnabled = o.optBoolean("finance", true),
                autoTrashExpiredOtp = o.optBoolean("autoTrashOtp", false)
            )
        }.getOrDefault(LiveUpdatePreferences())
    }

    fun saveLivePrefs(context: Context, lp: LiveUpdatePreferences) {
        val o = JSONObject().apply {
            put("master", lp.masterEnabled)
            put("newMail", lp.newMailNotifications)
            put("otp", lp.otpEnabled)
            put("delivery", lp.deliveryEnabled)
            put("ticket", lp.ticketEnabled)
            put("finance", lp.financeEnabled)
            put("autoTrashOtp", lp.autoTrashExpiredOtp)
        }
        prefs(context).edit().putString(KEY_LIVE_PREFS_JSON, o.toString()).apply()
    }

    fun loadVips(context: Context): List<Pair<String, String>>? {
        val raw = prefs(context).getString(KEY_VIPS_JSON, null) ?: return null
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                o.optString("n") to o.optString("e")
            }
        }.getOrNull()
    }

    fun saveVips(context: Context, vips: List<Pair<String, String>>) {
        val arr = JSONArray()
        vips.forEach { (n, e) -> arr.put(JSONObject().put("n", n).put("e", e)) }
        prefs(context).edit().putString(KEY_VIPS_JSON, arr.toString()).apply()
    }

    fun loadAccounts(context: Context): List<MailAccount> {
        val raw = prefs(context).getString(KEY_ACCOUNTS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val foldersArr = o.optJSONArray("folders")
                val folders = if (foldersArr != null && foldersArr.length() > 0) {
                    (0 until foldersArr.length()).map { foldersArr.getString(it) }
                } else listOf("Inbox", "Drafts", "Sent", "Junk", "Archive", "Trash")
                MailAccount(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    email = o.getString("email"),
                    provider = o.getString("provider"),
                    accent = Color(o.optInt("accent", 0xFF007AFF.toInt())),
                    imapHost = o.optString("imapHost", ""),
                    imapPort = o.optInt("imapPort", 993),
                    smtpHost = o.optString("smtpHost", ""),
                    smtpPort = o.optInt("smtpPort", 465),
                    useStartTlsSmtp = o.optBoolean("startTls", false),
                    isLiveConnected = o.optBoolean("live", false),
                    folders = folders
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveAccounts(context: Context, accounts: List<MailAccount>) {
        val arr = JSONArray()
        accounts.forEach { a ->
            val o = JSONObject().apply {
                put("id", a.id)
                put("title", a.title)
                put("email", a.email)
                put("provider", a.provider)
                put("accent", a.accent.toArgb())
                put("imapHost", a.imapHost)
                put("imapPort", a.imapPort)
                put("smtpHost", a.smtpHost)
                put("smtpPort", a.smtpPort)
                put("startTls", a.useStartTlsSmtp)
                put("live", a.isLiveConnected)
                put("folders", JSONArray(a.folders))
            }
            arr.put(o)
        }
        prefs(context).edit().putString(KEY_ACCOUNTS_JSON, arr.toString()).commit()
    }

    fun saveAccountPassword(context: Context, accountId: String, password: String) {
        val encoded = encryptString(password)
        prefs(context).edit().putString("$KEY_PWD_PREFIX$accountId", encoded).commit()
    }

    fun getAccountPassword(context: Context, accountId: String): String? {
        val encoded = prefs(context).getString("$KEY_PWD_PREFIX$accountId", null) ?: return null
        return decryptString(encoded)
    }

    fun removeAccountPassword(context: Context, accountId: String) {
        prefs(context).edit().remove("$KEY_PWD_PREFIX$accountId").commit()
    }

    fun saveLastCrash(context: Context, report: String) {
        runCatching {
            File(context.applicationContext.filesDir, CRASH_FILE).writeText(report.take(4000))
        }
    }

    fun loadLastCrash(context: Context): String? = runCatching {
        val f = File(context.applicationContext.filesDir, CRASH_FILE)
        if (f.exists()) f.readText().takeIf { it.isNotBlank() } else null
    }.getOrNull()

    fun clearLastCrash(context: Context) {
        runCatching { File(context.applicationContext.filesDir, CRASH_FILE).delete() }
    }

    fun saveSyncedMessages(context: Context, messages: List<MailItem>) {
        runCatching {
            val realOnly = messages.filter { !it.isSample }.take(1200)
            val arr = JSONArray()
            realOnly.forEach { m ->
                arr.put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("acc", m.accountId)
                        put("fld", m.folderName)
                        put("sn", m.senderName)
                        put("se", m.senderEmail)
                        put("to", m.toEmails)
                        put("sub", m.subject)
                        put("snp", m.snippet)
                        put("bdy", m.body.take(24_000))
                        put("ts", m.timestampLabel)
                        put("rx", m.receivedAtMillis)
                        put("tdy", m.isToday)
                        put("unr", m.isUnread)
                        put("flg", m.isFlagged)
                        put("vip", m.isVip)
                        put("ml", m.isMailingList)
                        put("blk", m.isBlocked)
                        put("hat", m.hasAttachments)
                        if (m.attachmentName != null) put("an", m.attachmentName)
                        if (m.attachmentSizeLabel != null) put("asz", m.attachmentSizeLabel)
                        put("cat", m.category.name)
                        put("pri", m.isPriority)
                        if (m.prioritySummary != null) put("ps", m.prioritySummary)
                        if (m.otpCode != null) put("otp", m.otpCode)
                        if (m.otpExpiresAtMillis != null) put("otpx", m.otpExpiresAtMillis)
                        if (m.liveUpdateKind != null) put("luk", m.liveUpdateKind.name)
                        if (m.liveUpdateBadgeText != null) put("lub", m.liveUpdateBadgeText)
                        put("lup", m.liveUpdateProgressPct)
                        if (m.contextualActionTitle != null) put("ct", m.contextualActionTitle)
                        if (m.contextualActionSubtitle != null) put("cs", m.contextualActionSubtitle)
                        if (m.reminderLabel != null) put("rem", m.reminderLabel)
                        put("col", m.avatarColor.toArgb())
                        put("uid", m.serverUid)
                        put("sfld", m.serverFolderName)
                        if (!m.htmlBody.isNullOrBlank()) put("html", m.htmlBody.take(120_000))
                        put("full", m.fullBodyLoaded)
                        if (m.attachments.isNotEmpty()) {
                            val attArr = JSONArray()
                            m.attachments.forEach { a ->
                                attArr.put(
                                    JSONObject()
                                        .put("p", a.partId)
                                        .put("n", a.name)
                                        .put("m", a.mimeType)
                                        .put("s", a.sizeLabel)
                                        .put("e", a.encoding)
                                )
                            }
                            put("atts", attArr)
                        }
                    }
                )
            }
            File(context.applicationContext.filesDir, MESSAGES_FILE).writeText(arr.toString())
        }
    }

    fun loadSyncedMessages(context: Context): List<MailItem> {
        val dir = context.applicationContext.filesDir
        val primary = File(dir, MESSAGES_FILE)
        val f = if (primary.exists()) {
            primary
        } else {
            val legacy = listOf(
                "cached_messages_v5.json",
                "cached_messages_v4.json",
                "cached_messages_v3.json",
                "cached_messages_v2.json"
            ).map { File(dir, it) }.firstOrNull { it.exists() }
            if (legacy != null) {
                runCatching { legacy.copyTo(primary, overwrite = true) }
                if (primary.exists()) primary else legacy
            } else return emptyList()
        }
        return runCatching {
            val arr = JSONArray(f.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val cat = runCatching { MailCategory.valueOf(o.optString("cat", "PRIMARY")) }
                    .getOrDefault(MailCategory.PRIMARY)
                val luk = o.optString("luk", "").takeIf { it.isNotBlank() }?.let {
                    runCatching { LiveUpdateKind.valueOf(it) }.getOrNull()
                }
                MailItem(
                    id = o.getString("id"),
                    accountId = o.getString("acc"),
                    folderName = o.optString("fld", "Inbox"),
                    senderName = o.optString("sn", "Unknown"),
                    senderEmail = o.optString("se", ""),
                    toEmails = o.optString("to", ""),
                    subject = o.optString("sub", "(No Subject)"),
                    snippet = o.optString("snp", ""),
                    body = o.optString("bdy", ""),
                    timestampLabel = o.optString("ts", ""),
                    receivedAtMillis = o.optLong("rx", System.currentTimeMillis()),
                    isToday = o.optBoolean("tdy", false),
                    isUnread = o.optBoolean("unr", false),
                    isFlagged = o.optBoolean("flg", false),
                    isVip = o.optBoolean("vip", false),
                    isMailingList = o.optBoolean("ml", false),
                    isBlocked = o.optBoolean("blk", false),
                    hasAttachments = o.optBoolean("hat", false),
                    attachmentName = o.optString("an", "").takeIf { it.isNotBlank() },
                    attachmentSizeLabel = o.optString("asz", "").takeIf { it.isNotBlank() },
                    category = cat,
                    isPriority = o.optBoolean("pri", false),
                    prioritySummary = o.optString("ps", "").takeIf { it.isNotBlank() },
                    otpCode = o.optString("otp", "").takeIf { it.isNotBlank() },
                    otpExpiresAtMillis = if (o.has("otpx")) o.optLong("otpx") else null,
                    liveUpdateKind = luk,
                    liveUpdateBadgeText = o.optString("lub", "").takeIf { it.isNotBlank() },
                    liveUpdateProgressPct = o.optInt("lup", 0),
                    contextualActionTitle = o.optString("ct", "").takeIf { it.isNotBlank() },
                    contextualActionSubtitle = o.optString("cs", "").takeIf { it.isNotBlank() },
                    reminderLabel = o.optString("rem", "").takeIf { it.isNotBlank() },
                    avatarColor = Color(o.optInt("col", 0xFF007AFF.toInt())),
                    serverUid = o.optLong("uid", -1L),
                    serverFolderName = o.optString("sfld", "INBOX"),
                    isSample = false,
                    htmlBody = o.optString("html", "").takeIf { it.isNotBlank() },
                    attachments = buildList {
                        val attArr = o.optJSONArray("atts")
                        if (attArr != null) {
                            for (j in 0 until attArr.length()) {
                                val ao = attArr.optJSONObject(j) ?: continue
                                add(
                                    MailAttachmentMeta(
                                        partId = ao.optString("p", "2"),
                                        name = ao.optString("n", "Attachment"),
                                        mimeType = ao.optString("m", "application/octet-stream"),
                                        sizeLabel = ao.optString("s", "File"),
                                        encoding = ao.optString("e", "base64")
                                    )
                                )
                            }
                        }
                    },
                    fullBodyLoaded = o.optBoolean("full", false)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun getOrCreateSecretKey(): SecretKey? = runCatching {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey) ?: run {
            val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            kg.init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
            kg.generateKey()
        }
    }.getOrNull()

    private fun encryptString(plain: String): String {
        val key = getOrCreateSecretKey() ?: return "b64:" + Base64.encodeToString(plain.toByteArray(), Base64.NO_WRAP)
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val enc = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            "gcm:" + Base64.encodeToString(iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(enc, Base64.NO_WRAP)
        }.getOrElse {
            "b64:" + Base64.encodeToString(plain.toByteArray(), Base64.NO_WRAP)
        }
    }

    private fun decryptString(stored: String): String? = runCatching {
        when {
            stored.startsWith("gcm:") -> {
                val parts = stored.split(":")
                val iv = Base64.decode(parts[1], Base64.NO_WRAP)
                val data = Base64.decode(parts[2], Base64.NO_WRAP)
                val key = getOrCreateSecretKey() ?: return null
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
                String(cipher.doFinal(data), Charsets.UTF_8)
            }
            stored.startsWith("b64:") -> String(Base64.decode(stored.removePrefix("b64:"), Base64.NO_WRAP), Charsets.UTF_8)
            else -> stored
        }
    }.getOrNull()
}
