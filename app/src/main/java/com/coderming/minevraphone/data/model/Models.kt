package com.coderming.minevraphone.data.model

import android.telecom.PhoneAccountHandle

enum class CallType {
    INCOMING,
    OUTGOING,
    MISSED,
    REJECTED,
    BLOCKED,
    VOICEMAIL,
    UNKNOWN
}

data class CallLogEntry(
    val id: Long,
    val number: String,
    val formattedNumber: String,
    val contactName: String?,
    val photoUri: String?,
    val type: CallType,
    val timestamp: Long,
    val durationSeconds: Long,
    val phoneAccountId: String? = null,
    val simSlotIndex: Int? = null
) {
    val displayTitle: String
        get() = contactName?.takeIf { it.isNotBlank() }
            ?: formattedNumber.takeIf { it.isNotBlank() }
            ?: number
}

data class GroupedCallLog(
    val representative: CallLogEntry,
    val entries: List<CallLogEntry>
) {
    val count: Int get() = entries.size
    val key: String get() = "${representative.id}_${entries.size}"
}

data class PhoneNumber(
    val number: String,
    val normalizedNumber: String,
    val label: String = "Mobile",
    val isPrimary: Boolean = false
)

data class Contact(
    val id: Long,
    val lookupKey: String,
    val displayName: String,
    val phoneNumbers: List<PhoneNumber>,
    val photoUri: String?,
    val isStarred: Boolean,
    val sortKey: String
) {
    val primaryNumber: String
        get() = phoneNumbers.firstOrNull { it.isPrimary }?.number
            ?: phoneNumbers.firstOrNull()?.number
            ?: ""

    val indexLetter: String
        get() {
            val ch = sortKey.trim().firstOrNull()?.uppercaseChar() ?: '#'
            return if (ch in 'A'..'Z') ch.toString() else "#"
        }
}

data class SimAccount(
    val handle: PhoneAccountHandle,
    val handleId: String,
    val displayName: String,
    val slotIndex: Int,
    val carrierName: String
)

data class BlockedNumber(
    val id: Long,
    val number: String,
    val originalNumber: String
)

data class RecordingFile(
    val fileName: String,
    val filePath: String,
    val displayLabel: String,
    val timestamp: Long,
    val sizeBytes: Long
)

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class RecentsFilter {
    ALL,
    MISSED,
    OUTGOING,
    ANSWERED,
    UNKNOWN_NUMBERS
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dialpadTonesEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val t9SearchEnabled: Boolean = true,
    val autoRecordEnabled: Boolean = false,
    val identifyNumbersEnabled: Boolean = true,
    val showLocationEnabled: Boolean = true,
    val autoAnswerEnabled: Boolean = false,
    val raiseToAnswerEnabled: Boolean = false,
    val preferredSimHandleId: String? = null
)
