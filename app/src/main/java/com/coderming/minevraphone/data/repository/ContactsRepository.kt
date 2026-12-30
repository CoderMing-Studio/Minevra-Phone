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
                                isPrimary = if (primaryIdx >= 0) cursor.getInt(primaryIdx) == 1 else false
                            )
                        )
                    }
                }
            }
        }

        contactMap.values.map { it.build() }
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

    suspend fun createContact(name: String, phoneNumber: String): Boolean = withContext(Dispatchers.IO) {
        if (name.isBlank() || phoneNumber.isBlank()) return@withContext false
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return@withContext false
        }

        val ops = ArrayList<ContentProviderOperation>()
        ops.add(
            ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                .build()
        )
        ops.add(
            ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                .withValue(
                    ContactsContract.Data.MIMETYPE,
                    ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
                )
                .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, name.trim())
                .build()
        )
        ops.add(
            ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                .withValue(
                    ContactsContract.Data.MIMETYPE,
                    ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                )
                .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, phoneNumber.trim())
                .withValue(
                    ContactsContract.CommonDataKinds.Phone.TYPE,
                    ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                )
                .build()
        )

        runCatching {
            context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
            true
        }.getOrDefault(false)
    }

    suspend fun updateContact(contactId: Long, newName: String, newPhone: String): Boolean =
        withContext(Dispatchers.IO) {
            if (newName.isBlank() || newPhone.isBlank()) return@withContext false
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                return@withContext false
            }

            runCatching {
                val nameValues = ContentValues().apply {
                    put(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, newName.trim())
                }
                context.contentResolver.update(
                    ContactsContract.Data.CONTENT_URI,
                    nameValues,
                    "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                    arrayOf(
                        contactId.toString(),
                        ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
                    )
                )

                val phoneValues = ContentValues().apply {
                    put(ContactsContract.CommonDataKinds.Phone.NUMBER, newPhone.trim())
                }
                context.contentResolver.update(
                    ContactsContract.Data.CONTENT_URI,
                    phoneValues,
                    "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                    arrayOf(
                        contactId.toString(),
                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                    )
                )
                true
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
