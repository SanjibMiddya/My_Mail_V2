package com.mail.my.data.contacts

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.provider.ContactsContract
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class ContactPhoneEntry(
    val number: String,
    val label: String
)

@Immutable
data class DeviceContactDetails(
    val contactId: Long,
    val displayName: String,
    val photo: ImageBitmap? = null,
    val phones: List<ContactPhoneEntry> = emptyList(),
    val emails: List<String> = emptyList(),
    val addresses: List<String> = emptyList(),
    val birthday: String? = null
)

@Immutable
data class EmailSuggestion(
    val name: String,
    val email: String,
    val fromDeviceContacts: Boolean = false
)

object DeviceContactsRepository {

    fun hasContactsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    /**
     * Fetches all device contacts that have an email address (for To/CC/BCC autocomplete & avatar caching).
     */
    suspend fun loadAllEmailContacts(context: Context): List<EmailSuggestion> = withContext(Dispatchers.IO) {
        if (!hasContactsPermission(context)) return@withContext emptyList()
        val seen = LinkedHashSet<String>()
        val results = mutableListOf<EmailSuggestion>()
        runCatching {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Email.DISPLAY_NAME_PRIMARY,
                ContactsContract.CommonDataKinds.Email.ADDRESS
            )
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Email.DISPLAY_NAME_PRIMARY} ASC"
            )?.use { c ->
                val nameIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.DISPLAY_NAME_PRIMARY)
                val emailIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
                while (c.moveToNext() && results.size < 250) {
                    val addr = if (emailIdx >= 0) c.getString(emailIdx)?.trim().orEmpty() else ""
                    if (addr.isBlank() || !seen.add(addr.lowercase())) continue
                    val name = (if (nameIdx >= 0) c.getString(nameIdx)?.trim() else null)
                        ?.takeIf { it.isNotBlank() } ?: addr.substringBefore("@")
                    results += EmailSuggestion(name = name, email = addr, fromDeviceContacts = true)
                }
            }
        }
        results
    }

    /**
     * Loads email -> photo bitmap map for Inbox / Reader automatic contact photo avatars!
     */
    suspend fun loadAvatarMapForEmails(context: Context, emails: Set<String>): Map<String, ImageBitmap> =
        withContext(Dispatchers.IO) {
            if (!hasContactsPermission(context) || emails.isEmpty()) return@withContext emptyMap()
            val normalized = emails.map { it.trim().lowercase() }.toSet()
            val out = mutableMapOf<String, ImageBitmap>()
            runCatching {
                val projection = arrayOf(
                    ContactsContract.CommonDataKinds.Email.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Email.ADDRESS
                )
                context.contentResolver.query(
                    ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                    projection,
                    null,
                    null,
                    null
                )?.use { c ->
                    val idIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.CONTACT_ID)
                    val addrIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
                    while (c.moveToNext()) {
                        val addr = if (addrIdx >= 0) c.getString(addrIdx)?.trim()?.lowercase().orEmpty() else ""
                        if (addr !in normalized || addr in out) continue
                        val cid = if (idIdx >= 0) c.getLong(idIdx) else continue
                        loadContactPhoto(context, cid)?.let { out[addr] = it }
                    }
                }
            }
            out
        }

    /**
     * Looks up full contact profile by unique Email ID (Photo, all Phones, all Emails, Addresses, Birthday)!
     */
    suspend fun findByEmail(context: Context, email: String): DeviceContactDetails? = withContext(Dispatchers.IO) {
        if (!hasContactsPermission(context) || email.isBlank()) return@withContext null
        val targetEmail = email.trim().lowercase()
        var contactId: Long? = null
        var displayName: String? = null

        runCatching {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Email.CONTACT_ID,
                ContactsContract.CommonDataKinds.Email.DISPLAY_NAME_PRIMARY,
                ContactsContract.CommonDataKinds.Email.ADDRESS
            )
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                projection,
                "LOWER(${ContactsContract.CommonDataKinds.Email.ADDRESS}) = ?",
                arrayOf(targetEmail),
                null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val idIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.CONTACT_ID)
                    val nameIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.DISPLAY_NAME_PRIMARY)
                    if (idIdx >= 0) contactId = c.getLong(idIdx)
                    if (nameIdx >= 0) displayName = c.getString(nameIdx)
                }
            }
        }

        val cid = contactId ?: return@withContext null
        val idArg = arrayOf(cid.toString())

        val photo = loadContactPhoto(context, cid)

        // All phone numbers
        val phones = mutableListOf<ContactPhoneEntry>()
        val seenNums = mutableSetOf<String>()
        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.TYPE,
                    ContactsContract.CommonDataKinds.Phone.LABEL
                ),
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                idArg,
                null
            )?.use { c ->
                val numIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val typeIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.TYPE)
                val lblIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LABEL)
                while (c.moveToNext()) {
                    val raw = if (numIdx >= 0) c.getString(numIdx)?.trim().orEmpty() else ""
                    val digits = raw.filter { it.isDigit() }
                    if (raw.isBlank() || (digits.isNotEmpty() && !seenNums.add(digits))) continue
                    val type = if (typeIdx >= 0) c.getInt(typeIdx) else ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                    val custom = if (lblIdx >= 0) c.getString(lblIdx) else null
                    val label = ContactsContract.CommonDataKinds.Phone.getTypeLabel(context.resources, type, custom).toString()
                    phones += ContactPhoneEntry(number = raw, label = label)
                }
            }
        }

        // All emails
        val emails = mutableListOf<String>()
        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Email.ADDRESS),
                "${ContactsContract.CommonDataKinds.Email.CONTACT_ID} = ?",
                idArg,
                null
            )?.use { c ->
                val idx = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
                while (c.moveToNext()) {
                    val a = if (idx >= 0) c.getString(idx)?.trim().orEmpty() else ""
                    if (a.isNotBlank() && emails.none { it.equals(a, ignoreCase = true) }) emails += a
                }
            }
        }

        // All addresses
        val addresses = mutableListOf<String>()
        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.StructuredPostal.FORMATTED_ADDRESS),
                "${ContactsContract.CommonDataKinds.StructuredPostal.CONTACT_ID} = ?",
                idArg,
                null
            )?.use { c ->
                val idx = c.getColumnIndex(ContactsContract.CommonDataKinds.StructuredPostal.FORMATTED_ADDRESS)
                while (c.moveToNext()) {
                    val addr = if (idx >= 0) c.getString(idx)?.trim().orEmpty() else ""
                    if (addr.isNotBlank() && addr !in addresses) addresses += addr
                }
            }
        }

        // Birthday
        var birthday: String? = null
        runCatching {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Event.START_DATE),
                "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ? AND ${ContactsContract.CommonDataKinds.Event.TYPE} = ?",
                arrayOf(
                    cid.toString(),
                    ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE,
                    ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY.toString()
                ),
                null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(ContactsContract.CommonDataKinds.Event.START_DATE)
                    if (idx >= 0) birthday = c.getString(idx)?.trim()?.takeIf { it.isNotBlank() }
                }
            }
        }

        DeviceContactDetails(
            contactId = cid,
            displayName = displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@"),
            photo = photo,
            phones = phones,
            emails = emails.ifEmpty { listOf(email) },
            addresses = addresses,
            birthday = birthday
        )
    }

    private fun loadContactPhoto(context: Context, contactId: Long): ImageBitmap? {
        return runCatching {
            val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId)
            ContactsContract.Contacts.openContactPhotoInputStream(context.contentResolver, uri, true)?.use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
    }
}
