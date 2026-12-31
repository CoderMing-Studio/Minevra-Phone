package com.coderming.minevraphone.data.repository

import android.Manifest
import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.coderming.minevraphone.data.model.Contact
import com.coderming.minevraphone.data.model.ContactDraft
import com.coderming.minevraphone.data.model.LabeledField
import com.coderming.minevraphone.data.model.PhoneNumber
import com.coderming.minevraphone.data.util.T9Matcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ContactsRepository(private val context: Context) {

    suspend fun getContacts(): List<Contact> = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return@withContext emptyList()
        }

        val contactMap = LinkedHashMap<Long, MutableContactBuilder>()

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER,
            ContactsContract.CommonDataKinds.Phone.TYPE,
            ContactsContract.CommonDataKinds.Phone.LABEL,
            ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
            ContactsContract.CommonDataKinds.Phone.STARRED,
            ContactsContract.CommonDataKinds.Phone.SORT_KEY_PRIMARY
        )

        val sortOrder = "${ContactsContract.CommonDataKinds.Phone.SORT_KEY_PRIMARY} ASC"

        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val lookupIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val normIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER)
                val typeIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.TYPE)
                val labelIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LABEL)
                val primaryIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY)
                val photoIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                val starredIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.STARRED)
                val sortIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.SORT_KEY_PRIMARY)

                while (cursor.moveToNext()) {
                    val contactId = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    val number = if (numIdx >= 0) cursor.getString(numIdx).orEmpty().trim() else ""
                    if (number.isEmpty()) continue

                    val normalized = if (normIdx >= 0) {
                        cursor.getString(normIdx).orEmpty().ifBlank { T9Matcher.stripPhoneNumber(number) }
                    } else {
                        T9Matcher.stripPhoneNumber(number)
                    }

                    val type = if (typeIdx >= 0) cursor.getInt(typeIdx) else ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                    val customLabel = if (labelIdx >= 0) cursor.getString(labelIdx) else null
                    val label = ContactsContract.CommonDataKinds.Phone.getTypeLabel(
                        context.resources,
                        type,
                        customLabel
                    ).toString()

                    val builder = contactMap.getOrPut(contactId) {
                        val displayName = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                        val sortKey = if (sortIdx >= 0) cursor.getString(sortIdx).orEmpty().ifBlank { displayName } else displayName
                        MutableContactBuilder(
                            id = contactId,
                            lookupKey = if (lookupIdx >= 0) cursor.getString(lookupIdx).orEmpty() else "",
                            displayName = displayName.ifBlank { number },
                            photoUri = if (photoIdx >= 0) cursor.getString(photoIdx) else null,
                            isStarred = if (starredIdx >= 0) cursor.getInt(starredIdx) == 1 else false,
                            sortKey = sortKey
                        )
                    }

                    val alreadyAdded = builder.numbers.any {
                        T9Matcher.stripPhoneNumber(it.number) == T9Matcher.stripPhoneNumber(number)
                    }
                    if (!alreadyAdded) {
                        builder.numbers.add(
                            PhoneNumber(
                                number = number,
                                normalizedNumber = normalized,
                                label = label,
                                type = type,
                                isPrimary = if (primaryIdx >= 0) cursor.getInt(primaryIdx) == 1 else false
                            )
                        )
                    }
                }
            }
        }

        contactMap.values.map { it.build() }
    }

    suspend fun loadContactDraft(contactId: Long): ContactDraft = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return@withContext ContactDraft(contactId = contactId)
        }

        var firstName = ""
        var lastName = ""
        var company = ""
        var jobTitle = ""
        var nickname = ""
        var birthday = ""
        var note = ""
        var photoUri: String? = null
        val phones = mutableListOf<LabeledField>()
        val emails = mutableListOf<LabeledField>()
        val addresses = mutableListOf<LabeledField>()
        val websites = mutableListOf<String>()

        runCatching {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(
                    ContactsContract.Data.MIMETYPE,
                    ContactsContract.Data.DATA1,
                    ContactsContract.Data.DATA2,
                    ContactsContract.Data.DATA3,
                    ContactsContract.Data.DATA4,
                    ContactsContract.Contacts.PHOTO_URI
                ),
                "${ContactsContract.Data.CONTACT_ID} = ?",
                arrayOf(contactId.toString()),
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val mime = cursor.getString(0).orEmpty()
                    val d1 = cursor.getString(1).orEmpty()
                    val d2 = cursor.getString(2).orEmpty()
                    val d3 = cursor.getString(3).orEmpty()
                    val d4 = cursor.getString(4).orEmpty()
                    if (photoUri == null) photoUri = cursor.getString(5)

                    when (mime) {
                        ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE -> {
                            firstName = d2.ifBlank { d1 }
                            lastName = d3
                        }
                        ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE -> {
                            company = d1
                            jobTitle = d4
                        }
                        ContactsContract.CommonDataKinds.Nickname.CONTENT_ITEM_TYPE -> {
                            nickname = d1
                        }
                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE -> {
                            val type = d2.toIntOrNull() ?: ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                            val label = ContactsContract.CommonDataKinds.Phone.getTypeLabel(context.resources, type, d3).toString().lowercase()
                            if (d1.isNotBlank()) phones.add(LabeledField(d1, label, type))
                        }
                        ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE -> {
                            val type = d2.toIntOrNull() ?: ContactsContract.CommonDataKinds.Email.TYPE_HOME
                            val label = ContactsContract.CommonDataKinds.Email.getTypeLabel(context.resources, type, d3).toString().lowercase()
                            if (d1.isNotBlank()) emails.add(LabeledField(d1, label, type))
                        }
                        ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE -> {
                            val type = d2.toIntOrNull() ?: ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY
                            if (type == ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY && d1.isNotBlank()) {
                                birthday = d1
                            }
                        }
                        ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE -> {
                            val type = d2.toIntOrNull() ?: ContactsContract.CommonDataKinds.StructuredPostal.TYPE_HOME
                            val label = ContactsContract.CommonDataKinds.StructuredPostal.getTypeLabel(context.resources, type, d3).toString().lowercase()
                            if (d1.isNotBlank()) addresses.add(LabeledField(d1, label, type))
                        }
                        ContactsContract.CommonDataKinds.Website.CONTENT_ITEM_TYPE -> {
                            if (d1.isNotBlank()) websites.add(d1)
                        }
                        ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE -> {
                            if (d1.isNotBlank()) note = d1
                        }
                    }
                }
            }
        }

        ContactDraft(
            contactId = contactId,
            firstName = firstName,
            lastName = lastName,
            company = company,
            jobTitle = jobTitle,
            nickname = nickname,
            phones = phones.ifEmpty { listOf(LabeledField("", "mobile", ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)) },
            emails = emails,
            birthday = birthday,
            addresses = addresses,
            websites = websites,
            note = note,
            photoUri = photoUri
        )
    }

    suspend fun saveContactDraft(draft: ContactDraft): Boolean = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return@withContext false
        }

        val fullName = listOf(draft.firstName.trim(), draft.lastName.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")
        val validPhones = draft.phones.filter { it.value.isNotBlank() }
        val validEmails = draft.emails.filter { it.value.isNotBlank() }
        val validAddresses = draft.addresses.filter { it.value.isNotBlank() }
        val validWebsites = draft.websites.filter { it.isNotBlank() }

        if (fullName.isBlank() && draft.company.isBlank() && validPhones.isEmpty() && validEmails.isEmpty()) {
            return@withContext false
        }

        val ops = ArrayList<ContentProviderOperation>()
        val existingRawId = draft.contactId?.let { findRawContactId(it) }

        if (existingRawId != null) {
            // Clear existing editable mime rows for this raw contact and re-insert cleanly
            val editableMimes = listOf(
                ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.Nickname.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.Website.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE
            )
            val placeholders = editableMimes.joinToString(",") { "?" }
            ops.add(
                ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                    .withSelection(
                        "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} IN ($placeholders)",
                        (listOf(existingRawId.toString()) + editableMimes).toTypedArray()
                    )
                    .build()
            )
            if (draft.photoBytes != null) {
                ops.add(
                    ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                        .withSelection(
                            "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                            arrayOf(existingRawId.toString(), ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE)
                        )
                        .build()
                )
            }
        } else {
            ops.add(
                ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                    .build()
            )
        }

        fun newDataInsert(): ContentProviderOperation.Builder {
            val builder = ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
            return if (existingRawId != null) {
                builder.withValue(ContactsContract.Data.RAW_CONTACT_ID, existingRawId)
            } else {
                builder.withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
            }
        }

        if (fullName.isNotBlank()) {
            ops.add(
                newDataInsert()
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, fullName)
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.GIVEN_NAME, draft.firstName.trim())
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.FAMILY_NAME, draft.lastName.trim())
                    .build()
            )
        }

        if (draft.company.isNotBlank() || draft.jobTitle.isNotBlank()) {
            ops.add(
                newDataInsert()
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Organization.COMPANY, draft.company.trim())
                    .withValue(ContactsContract.CommonDataKinds.Organization.TITLE, draft.jobTitle.trim())
                    .withValue(ContactsContract.CommonDataKinds.Organization.TYPE, ContactsContract.CommonDataKinds.Organization.TYPE_WORK)
                    .build()
            )
        }

        if (draft.nickname.isNotBlank()) {
            ops.add(
                newDataInsert()
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Nickname.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Nickname.NAME, draft.nickname.trim())
                    .build()
            )
        }

        validPhones.forEach { phone ->
            ops.add(
                newDataInsert()
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, phone.value.trim())
                    .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, phone.type)
                    .build()
            )
        }

        validEmails.forEach { email ->
            ops.add(
                newDataInsert()
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Email.ADDRESS, email.value.trim())
                    .withValue(ContactsContract.CommonDataKinds.Email.TYPE, email.type)
                    .build()
            )
        }

        if (draft.birthday.isNotBlank()) {
            ops.add(
                newDataInsert()
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Event.START_DATE, draft.birthday.trim())
                    .withValue(ContactsContract.CommonDataKinds.Event.TYPE, ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY)
                    .build()
            )
        }

        validAddresses.forEach { address ->
            ops.add(
                newDataInsert()
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.StructuredPostal.FORMATTED_ADDRESS, address.value.trim())
                    .withValue(ContactsContract.CommonDataKinds.StructuredPostal.TYPE, address.type)
                    .build()
            )
        }

        validWebsites.forEach { site ->
            ops.add(
                newDataInsert()
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Website.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Website.URL, site.trim())
                    .build()
            )
        }

        if (draft.note.isNotBlank()) {
            ops.add(
                newDataInsert()
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Note.NOTE, draft.note.trim())
                    .build()
            )
        }

        if (draft.photoBytes != null && draft.photoBytes.isNotEmpty()) {
            ops.add(
                newDataInsert()
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Photo.PHOTO, draft.photoBytes)
                    .build()
            )
        }

        runCatching {
            context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
            true
        }.getOrDefault(false)
    }

    private fun findRawContactId(contactId: Long): Long? {
        return runCatching {
            context.contentResolver.query(
                ContactsContract.RawContacts.CONTENT_URI,
                arrayOf(ContactsContract.RawContacts._ID),
                "${ContactsContract.RawContacts.CONTACT_ID} = ?",
                arrayOf(contactId.toString()),
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else null
            }
        }.getOrNull()
    }

    suspend fun findContactByNumber(phoneNumber: String): Contact? = withContext(Dispatchers.IO) {
        if (phoneNumber.isBlank()) return@withContext null
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return@withContext null
        }

        val lookupUri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phoneNumber)
        )
        val projection = arrayOf(
            ContactsContract.PhoneLookup._ID,
            ContactsContract.PhoneLookup.LOOKUP_KEY,
            ContactsContract.PhoneLookup.DISPLAY_NAME,
            ContactsContract.PhoneLookup.PHOTO_URI,
            ContactsContract.PhoneLookup.STARRED
        )

        runCatching {
            context.contentResolver.query(lookupUri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(0)
                    val lookupKey = cursor.getString(1).orEmpty()
                    val name = cursor.getString(2).orEmpty()
                    val photoUri = cursor.getString(3)
                    val starred = cursor.getInt(4) == 1
                    return@withContext Contact(
                        id = id,
                        lookupKey = lookupKey,
                        displayName = name,
                        phoneNumbers = listOf(
                            PhoneNumber(
                                number = phoneNumber,
                                normalizedNumber = T9Matcher.stripPhoneNumber(phoneNumber),
                                isPrimary = true
                            )
                        ),
                        photoUri = photoUri,
                        isStarred = starred,
                        sortKey = name
                    )
                }
            }
        }
        null
    }

    suspend fun setStarred(contactId: Long, starred: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return@withContext false
        }
        runCatching {
            val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId)
            val values = ContentValues().apply {
                put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0)
            }
            context.contentResolver.update(uri, values, null, null) > 0
        }.getOrDefault(false)
    }

    suspend fun deleteContact(contactId: Long): Boolean = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return@withContext false
        }
        runCatching {
            val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId)
            context.contentResolver.delete(uri, null, null) > 0
        }.getOrDefault(false)
    }

    private class MutableContactBuilder(
        val id: Long,
        val lookupKey: String,
        val displayName: String,
        val photoUri: String?,
        val isStarred: Boolean,
        val sortKey: String,
        val numbers: MutableList<PhoneNumber> = mutableListOf()
    ) {
        fun build() = Contact(
            id = id,
            lookupKey = lookupKey,
            displayName = displayName,
            phoneNumbers = numbers.toList(),
            photoUri = photoUri,
            isStarred = isStarred,
            sortKey = sortKey
        )
    }
}
