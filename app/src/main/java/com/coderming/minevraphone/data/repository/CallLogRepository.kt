package com.coderming.minevraphone.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import androidx.core.content.ContextCompat
import com.coderming.minevraphone.data.model.CallLogEntry
import com.coderming.minevraphone.data.model.CallType
import com.coderming.minevraphone.data.model.GroupedCallLog
import com.coderming.minevraphone.data.util.T9Matcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CallLogRepository(private val context: Context) {

    @SuppressLint("MissingPermission")
    suspend fun getCallLogs(limit: Int = 300): List<CallLogEntry> = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return@withContext emptyList()
        }

        val entries = mutableListOf<CallLogEntry>()
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_FORMATTED_NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.CACHED_PHOTO_URI,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
            CallLog.Calls.PHONE_ACCOUNT_ID
        )

        val sortOrder = "${CallLog.Calls.DATE} DESC"

        runCatching {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(CallLog.Calls._ID)
                val numIdx = cursor.getColumnIndex(CallLog.Calls.NUMBER)
                val fmtIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_FORMATTED_NUMBER)
                val nameIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val photoIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_PHOTO_URI)
                val typeIdx = cursor.getColumnIndex(CallLog.Calls.TYPE)
                val dateIdx = cursor.getColumnIndex(CallLog.Calls.DATE)
                val durIdx = cursor.getColumnIndex(CallLog.Calls.DURATION)
                val accIdx = cursor.getColumnIndex(CallLog.Calls.PHONE_ACCOUNT_ID)

                var count = 0
                while (cursor.moveToNext() && count < limit) {
                    val number = if (numIdx >= 0) cursor.getString(numIdx).orEmpty() else ""
                    val formatted = if (fmtIdx >= 0) cursor.getString(fmtIdx).orEmpty() else number
                    val rawType = if (typeIdx >= 0) cursor.getInt(typeIdx) else 0

                    entries.add(
                        CallLogEntry(
                            id = if (idIdx >= 0) cursor.getLong(idIdx) else count.toLong(),
                            number = number,
                            formattedNumber = formatted.ifBlank { number },
                            contactName = if (nameIdx >= 0) cursor.getString(nameIdx) else null,
                            photoUri = if (photoIdx >= 0) cursor.getString(photoIdx) else null,
                            type = mapCallType(rawType),
                            timestamp = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L,
                            durationSeconds = if (durIdx >= 0) cursor.getLong(durIdx) else 0L,
                            phoneAccountId = if (accIdx >= 0) cursor.getString(accIdx) else null
                        )
                    )
                    count++
                }
            }
        }

        entries
    }

    suspend fun getCallLogsForNumber(number: String): List<CallLogEntry> = withContext(Dispatchers.IO) {
        val target = T9Matcher.stripPhoneNumber(number)
        if (target.isEmpty()) return@withContext emptyList()
        getCallLogs(limit = 500).filter { entry ->
            val clean = T9Matcher.stripPhoneNumber(entry.number)
            clean == target || (clean.length >= 7 && target.length >= 7 && clean.takeLast(7) == target.takeLast(7))
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun deleteCallLogEntry(id: Long): Boolean = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALL_LOG)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return@withContext false
        }
        runCatching {
            context.contentResolver.delete(
                CallLog.Calls.CONTENT_URI,
                "${CallLog.Calls._ID} = ?",
                arrayOf(id.toString())
            ) > 0
        }.getOrDefault(false)
    }

    private fun mapCallType(rawType: Int): CallType = when (rawType) {
        CallLog.Calls.INCOMING_TYPE -> CallType.INCOMING
        CallLog.Calls.OUTGOING_TYPE -> CallType.OUTGOING
        CallLog.Calls.MISSED_TYPE -> CallType.MISSED
        CallLog.Calls.REJECTED_TYPE -> CallType.REJECTED
        CallLog.Calls.BLOCKED_TYPE -> CallType.BLOCKED
        CallLog.Calls.VOICEMAIL_TYPE -> CallType.VOICEMAIL
        else -> CallType.UNKNOWN
    }

    companion object {
        /**
         * Smart Grouping: merges consecutive calls from the same normalized number
         * (e.g., "John Doe (3)"), preserving chronological order.
         */
        fun groupConsecutiveCalls(entries: List<CallLogEntry>): List<GroupedCallLog> {
            if (entries.isEmpty()) return emptyList()

            val result = mutableListOf<GroupedCallLog>()
            var currentGroup = mutableListOf(entries.first())

            for (i in 1 until entries.size) {
                val prev = currentGroup.last()
                val curr = entries[i]
                if (isSameCaller(prev, curr)) {
                    currentGroup.add(curr)
                } else {
                    result.add(GroupedCallLog(representative = currentGroup.first(), entries = currentGroup.toList()))
                    currentGroup = mutableListOf(curr)
                }
            }
            result.add(GroupedCallLog(representative = currentGroup.first(), entries = currentGroup.toList()))
            return result
        }

        private fun isSameCaller(a: CallLogEntry, b: CallLogEntry): Boolean {
            val numA = T9Matcher.stripPhoneNumber(a.number)
            val numB = T9Matcher.stripPhoneNumber(b.number)
            if (numA.isEmpty() && numB.isEmpty()) {
                return a.contactName == b.contactName
            }
            if (numA == numB) return true
            if (numA.length >= 7 && numB.length >= 7) {
                return numA.takeLast(7) == numB.takeLast(7)
            }
            return false
        }
    }
}
