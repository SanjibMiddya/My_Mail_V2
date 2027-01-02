package com.mail.my.data.contacts

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Environment
import android.provider.ContactsContract
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

enum class AvatarPriorityPreset(val label: String, val description: String) {
    CONTACTS_WA_INTERNET(
        "Contacts → WhatsApp → Internet",
        "Device Contacts & linked WhatsApp first, then Gravatar & Company Logo"
    ),
    WA_CONTACTS_INTERNET(
        "WhatsApp → Contacts → Internet",
        "WhatsApp profile photos first, then Device Contacts, then Gravatar & Brand Logo"
    ),
    INTERNET_FIRST(
        "Internet → Contacts → WhatsApp",
        "Gravatar & Company Logo first, then Device Contacts & WhatsApp"
    ),
    CONTACTS_ONLY(
        "Device Contacts Only",
        "Offline only — never fetch Gravatar or company logos from internet"
    )
}

/**
 * Priority-Ordered Multi-Source Sender Avatar Engine with Persistent Disk Cache (`filesDir/avatar_cache/`):
 *  - Loads cached PNGs from disk instantly on app open (< 2ms, zero flicker).
 *  - Resolves missing avatars strictly by user's selected priority preset:
 *      1. Device Contacts (high-res `DISPLAY_PHOTO` via Email OR linked WhatsApp RawContact)
 *      2. WhatsApp Profile Photos (linked RawContact + `/Android/media/com.whatsapp/.../WhatsApp Profile Photos`)
 *      3. Gravatar (`https://www.gravatar.com/avatar/<md5>?s=160&d=404`)
 *      4. Brand / Company Logo (`logo.clearbit.com` -> Google S2 Favicon 128px; skips generic freemail)
 *  - Caches negative misses for 24h so offline/repeated launches never stall or hammer the network!
 */
object SenderAvatarResolver {

    private const val CACHE_DIR_NAME = "avatar_cache_v1"
    private const val NEGATIVE_TTL_MS = 24 * 60 * 60_000L

    private val freemailDomains = setOf(
        "gmail.com", "googlemail.com", "yahoo.com", "yahoo.co.in", "yahoo.in",
        "outlook.com", "hotmail.com", "live.com", "msn.com",
        "icloud.com", "me.com", "mac.com", "rediffmail.com", "proton.me", "protonmail.com"
    )

    private fun cacheDir(context: Context): File =
        File(context.applicationContext.filesDir, CACHE_DIR_NAME).apply { mkdirs() }

    private fun md5Hex(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun avatarFile(context: Context, email: String): File =
        File(cacheDir(context), "${md5Hex(email.trim().lowercase(Locale.US))}.png")

    private fun missFile(context: Context, email: String): File =
        File(cacheDir(context), "${md5Hex(email.trim().lowercase(Locale.US))}.miss")

    fun clearDiskCache(context: Context) {
        runCatching {
            cacheDir(context).listFiles()?.forEach { it.delete() }
        }
    }

    /** Instant disk-only load so Inbox avatars appear on Frame 1 without waiting for network! */
    suspend fun loadCachedDiskAvatars(context: Context, emails: Set<String>): Map<String, ImageBitmap> =
        withContext(Dispatchers.IO) {
            val out = mutableMapOf<String, ImageBitmap>()
            for (raw in emails) {
                val key = raw.trim().lowercase(Locale.US)
                if (key.isBlank() || key in out) continue
                val f = avatarFile(context, key)
                if (f.exists() && f.length() > 64L) {
                    runCatching { BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() }
                        .getOrNull()?.let { out[key] = it }
                }
            }
            out
        }

    /**
     * Resolves all sender avatars in exact priority order and caches resolved bitmaps to disk.
     * `senderPhonesHint`: optional map of `email.lowercase() -> extracted phone digits` from mail signatures!
     */
    suspend fun resolveAvatarsForEmails(
        context: Context,
        emails: Set<String>,
        preset: AvatarPriorityPreset,
        senderPhonesHint: Map<String, String> = emptyMap(),
        forceRefresh: Boolean = false
    ): Map<String, ImageBitmap> = withContext(Dispatchers.IO) {
        if (emails.isEmpty()) return@withContext emptyMap()
        val normalized = emails.map { it.trim().lowercase(Locale.US) }.filter { it.isNotBlank() }.toSet()
        val out = mutableMapOf<String, ImageBitmap>()

        // 1. Load already-cached PNGs unless forceRefresh
        if (!forceRefresh) {
            out.putAll(loadCachedDiskAvatars(context, normalized))
        }

        val pending = normalized.filter { it !in out }
        if (pending.isEmpty()) return@withContext out

        // Preload Contacts email->contactId & phone map once for O(1) lookup
        val contactMap = loadContactIndex(context, pending.toSet())
        val waMediaDir = findWhatsAppProfilePhotoDir()

        for (email in pending) {
            if (!forceRefresh) {
                val mf = missFile(context, email)
                if (mf.exists() && (System.currentTimeMillis() - mf.lastModified()) < NEGATIVE_TTL_MS) {
                    continue
                }
            }

            val bmp = resolveSingleBitmap(
                context = context,
                email = email,
                preset = preset,
                contactInfo = contactMap[email],
                hintDigits = senderPhonesHint[email],
                waMediaDir = waMediaDir
            )

            if (bmp != null) {
                saveBitmapToDisk(context, email, bmp)
                runCatching { missFile(context, email).delete() }
                out[email] = bmp.asImageBitmap()
            } else {
                runCatching { missFile(context, email).writeText("0") }
            }
        }
        out
    }

    private data class IndexedContact(
        val contactId: Long,
        val displayName: String,
        val phoneDigits: List<String>
    )

    private fun loadContactIndex(context: Context, emails: Set<String>): Map<String, IndexedContact> {
        if (!DeviceContactsRepository.hasContactsPermission(context) || emails.isEmpty()) return emptyMap()
        val idByEmail = mutableMapOf<String, Pair<Long, String>>()
        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Email.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Email.DISPLAY_NAME_PRIMARY,
                    ContactsContract.CommonDataKinds.Email.ADDRESS
                ),
                null,
                null,
                null
            )?.use { c ->
                val idIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.CONTACT_ID)
                val nameIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.DISPLAY_NAME_PRIMARY)
                val addrIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
                while (c.moveToNext()) {
                    val addr = if (addrIdx >= 0) c.getString(addrIdx)?.trim()?.lowercase(Locale.US).orEmpty() else ""
                    if (addr !in emails || addr in idByEmail) continue
                    val cid = if (idIdx >= 0) c.getLong(idIdx) else continue
                    val dName = (if (nameIdx >= 0) c.getString(nameIdx) else null).orEmpty()
                    idByEmail[addr] = cid to dName
                }
            }
        }

        val out = mutableMapOf<String, IndexedContact>()
        for ((email, pair) in idByEmail) {
            val (cid, dName) = pair
            val digits = mutableListOf<String>()
            runCatching {
                context.contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                    "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                    arrayOf(cid.toString()),
                    null
                )?.use { c ->
                    val nIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    while (c.moveToNext()) {
                        val d = (if (nIdx >= 0) c.getString(nIdx) else null)?.filter { it.isDigit() }.orEmpty()
                        if (d.length >= 10) digits += d.takeLast(10)
                    }
                }
            }
            out[email] = IndexedContact(cid, dName, digits.distinct())
        }
        return out
    }

    private fun resolveSingleBitmap(
        context: Context,
        email: String,
        preset: AvatarPriorityPreset,
        contactInfo: IndexedContact?,
        hintDigits: String?,
        waMediaDir: File?
    ): Bitmap? {
        val sources: List<() -> Bitmap?> = when (preset) {
            AvatarPriorityPreset.CONTACTS_WA_INTERNET -> listOf(
                { fetchFromDeviceContact(context, contactInfo) },
                { fetchFromWhatsApp(context, contactInfo, hintDigits, waMediaDir) },
                { fetchFromGravatar(email) },
                { fetchFromBrandLogo(email) }
            )
            AvatarPriorityPreset.WA_CONTACTS_INTERNET -> listOf(
                { fetchFromWhatsApp(context, contactInfo, hintDigits, waMediaDir) },
                { fetchFromDeviceContact(context, contactInfo) },
                { fetchFromGravatar(email) },
                { fetchFromBrandLogo(email) }
            )
            AvatarPriorityPreset.INTERNET_FIRST -> listOf(
                { fetchFromGravatar(email) },
                { fetchFromBrandLogo(email) },
                { fetchFromDeviceContact(context, contactInfo) },
                { fetchFromWhatsApp(context, contactInfo, hintDigits, waMediaDir) }
            )
            AvatarPriorityPreset.CONTACTS_ONLY -> listOf(
                { fetchFromDeviceContact(context, contactInfo) }
            )
        }
        for (provider in sources) {
            val bmp = runCatching { provider() }.getOrNull()
            if (bmp != null && bmp.width >= 16 && bmp.height >= 16) return bmp
        }
        return null
    }

    /** Source 1: Android Device Contacts High-Res Photo */
    private fun fetchFromDeviceContact(context: Context, info: IndexedContact?): Bitmap? {
        val cid = info?.contactId ?: return null
        val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, cid)
        return ContactsContract.Contacts.openContactPhotoInputStream(context.contentResolver, uri, true)?.use {
            BitmapFactory.decodeStream(it)
        }
    }

    /**
     * Source 2: WhatsApp Profile Photos:
     *  a) Looks up Contact ID by phone digits (catches WhatsApp-linked Contacts when email wasn't saved on that contact!)
     *  b) Checks `/sdcard/Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Profile Photos` if All Files Access is granted!
     */
    private fun fetchFromWhatsApp(
        context: Context,
        info: IndexedContact?,
        hintDigits: String?,
        waMediaDir: File?
    ): Bitmap? {
        val candidatePhones = buildList {
            info?.phoneDigits?.forEach { add(it) }
            val cleanHint = hintDigits?.filter { it.isDigit() }.orEmpty()
            if (cleanHint.length >= 10) add(cleanHint.takeLast(10))
        }.distinct()

        // 2a. Match phone digits in ContactsContract (finds WhatsApp-synced contact even if email wasn't stored on that contact!)
        if (info == null && candidatePhones.isNotEmpty() && DeviceContactsRepository.hasContactsPermission(context)) {
            for (tenDigit in candidatePhones) {
                runCatching {
                    val lookupUri = android.net.Uri.withAppendedPath(
                        ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                        android.net.Uri.encode(tenDigit)
                    )
                    context.contentResolver.query(
                        lookupUri,
                        arrayOf(ContactsContract.PhoneLookup._ID),
                        null,
                        null,
                        null
                    )?.use { c ->
                        if (c.moveToFirst()) {
                            val cid = c.getLong(0)
                            val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, cid)
                            val bmp = ContactsContract.Contacts.openContactPhotoInputStream(context.contentResolver, uri, true)?.use {
                                BitmapFactory.decodeStream(it)
                            }
                            if (bmp != null) return bmp
                        }
                    }
                }
            }
        }

        // 2b. Check WhatsApp Profile Photos folder if accessible on device storage
        if (waMediaDir != null && waMediaDir.exists() && waMediaDir.canRead()) {
            val files = waMediaDir.listFiles().orEmpty()
            if (files.isNotEmpty()) {
                val matchKeys = buildList {
                    candidatePhones.forEach { add(it) }
                    info?.displayName?.trim()?.takeIf { it.length >= 3 }?.let { add(it.lowercase(Locale.US)) }
                }
                for (f in files) {
                    if (!f.isFile) continue
                    val fname = f.name.lowercase(Locale.US)
                    if (matchKeys.any { fname.contains(it) }) {
                        val bmp = BitmapFactory.decodeFile(f.absolutePath)
                        if (bmp != null) return bmp
                    }
                }
            }
        }
        return null
    }

    private fun findWhatsAppProfilePhotoDir(): File? {
        if (!Environment.isExternalStorageManager()) return null
        val root = Environment.getExternalStorageDirectory()
        val candidates = listOf(
            File(root, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Profile Photos"),
            File(root, "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/WhatsApp Business Profile Photos"),
            File(root, "WhatsApp/Media/WhatsApp Profile Photos")
        )
        return candidates.firstOrNull { it.exists() && it.isDirectory && it.canRead() }
    }

    /** Source 3: Gravatar exact email match (`d=404` -> zero fake default icons!) */
    private fun fetchFromGravatar(email: String): Bitmap? {
        val hash = md5Hex(email.trim().lowercase(Locale.US))
        return downloadBitmap("https://www.gravatar.com/avatar/$hash?s=160&d=404")
    }

    /** Source 4: Brand / Company Logo for corporate & service domains (skips generic freemail!) */
    private fun fetchFromBrandLogo(email: String): Bitmap? {
        val rawDomain = email.substringAfter("@", "").trim().lowercase(Locale.US)
        if (rawDomain.isBlank() || !rawDomain.contains(".") || rawDomain in freemailDomains) return null

        // Map internal mail alias domains to their public brand domain for crisp official logos
        val domain = when (rawDomain) {
            "shriramfinance.me" -> "shriramfinance.in"
            else -> rawDomain
        }

        // Try Clearbit high-res logo first, fallback to Google high-res 128px favicon
        val clearbit = downloadBitmap("https://logo.clearbit.com/$domain?size=128")
        if (clearbit != null && clearbit.width >= 32) return clearbit

        val favicon = downloadBitmap("https://www.google.com/s2/favicons?domain=$domain&sz=128")
        // Google returns a tiny 16x16 globe icon when a domain has no favicon -> reject <= 24px!
        return if (favicon != null && favicon.width >= 32 && favicon.height >= 32) favicon else null
    }

    private fun downloadBitmap(urlStr: String): Bitmap? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4500
                readTimeout = 4500
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "MyMailV2/3.8")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            conn.inputStream.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    private fun saveBitmapToDisk(context: Context, email: String, bmp: Bitmap) {
        runCatching {
            val scaled = if (bmp.width > 192 || bmp.height > 192) {
                val ratio = 192f / maxOf(bmp.width, bmp.height).coerceAtLeast(1)
                Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * ratio).toInt().coerceAtLeast(32),
                    (bmp.height * ratio).toInt().coerceAtLeast(32),
                    true
                )
            } else bmp
            FileOutputStream(avatarFile(context, email)).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 92, out)
            }
        }
    }
}
