package com.coderming.minevraphone.data.repository

import android.content.ContentValues
import android.content.Context
import android.provider.BlockedNumberContract
import com.coderming.minevraphone.data.model.BlockedNumber
import com.coderming.minevraphone.data.util.T9Matcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BlockedNumbersRepository(private val context: Context) {

    private val localPrefs =
        context.getSharedPreferences("minevra_blocked_numbers", Context.MODE_PRIVATE)

    private fun canUseSystemBlocklist(): Boolean = runCatching {
        BlockedNumberContract.canCurrentUserBlockNumbers(context)
    }.getOrDefault(false)

    suspend fun getBlockedNumbers(): List<BlockedNumber> = withContext(Dispatchers.IO) {
        val result = mutableListOf<BlockedNumber>()
        val seen = HashSet<String>()

        if (canUseSystemBlocklist()) {
            runCatching {
                context.contentResolver.query(
                    BlockedNumberContract.BlockedNumbers.CONTENT_URI,
                    arrayOf(
                        BlockedNumberContract.BlockedNumbers.COLUMN_ID,
                        BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER,
                        BlockedNumberContract.BlockedNumbers.COLUMN_E164_NUMBER
                    ),
                    null,
                    null,
                    "${BlockedNumberContract.BlockedNumbers.COLUMN_ID} DESC"
                )?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(0)
                        val original = cursor.getString(1).orEmpty()
                        val e164 = cursor.getString(2).orEmpty().ifBlank { original }
                        val normalized = T9Matcher.stripPhoneNumber(original.ifBlank { e164 })
                        if (normalized.isNotEmpty() && seen.add(normalized)) {
                            result.add(
                                BlockedNumber(
                                    id = id,
                                    number = e164,
                                    originalNumber = original.ifBlank { e164 }
                                )
                            )
                        }
                    }
                }
            }
        }

        // Merge local fallback list
        val localSet = localPrefs.getStringSet(KEY_LOCAL_BLOCKED, emptySet()).orEmpty()
        localSet.forEachIndexed { index, num ->
            val normalized = T9Matcher.stripPhoneNumber(num)
            if (normalized.isNotEmpty() && seen.add(normalized)) {
                result.add(
                    BlockedNumber(
                        id = -(index + 1L),
                        number = normalized,
                        originalNumber = num
                    )
                )
            }
        }

        result
    }

    suspend fun blockNumber(number: String): Boolean = withContext(Dispatchers.IO) {
        val trimmed = number.trim()
        if (trimmed.isEmpty()) return@withContext false

        // Always persist locally for CallScreeningService fallback
        val current = localPrefs.getStringSet(KEY_LOCAL_BLOCKED, emptySet()).orEmpty().toMutableSet()
        current.add(trimmed)
        localPrefs.edit().putStringSet(KEY_LOCAL_BLOCKED, current).apply()

        if (canUseSystemBlocklist()) {
            runCatching {
                val values = ContentValues().apply {
                    put(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER, trimmed)
                }
                context.contentResolver.insert(BlockedNumberContract.BlockedNumbers.CONTENT_URI, values)
            }
        }
        true
    }

    suspend fun unblockNumber(number: String): Boolean = withContext(Dispatchers.IO) {
        val normalizedTarget = T9Matcher.stripPhoneNumber(number)
        if (normalizedTarget.isEmpty()) return@withContext false

        val current = localPrefs.getStringSet(KEY_LOCAL_BLOCKED, emptySet()).orEmpty().toMutableSet()
        current.removeAll { T9Matcher.stripPhoneNumber(it) == normalizedTarget }
        localPrefs.edit().putStringSet(KEY_LOCAL_BLOCKED, current).apply()

        if (canUseSystemBlocklist()) {
            runCatching {
                BlockedNumberContract.unblock(context, number)
            }
        }
        true
    }

    suspend fun isNumberBlocked(number: String): Boolean = withContext(Dispatchers.IO) {
        val target = T9Matcher.stripPhoneNumber(number)
        if (target.isEmpty()) return@withContext false

        if (canUseSystemBlocklist()) {
            val systemBlocked = runCatching {
                BlockedNumberContract.isBlocked(context, number)
            }.getOrDefault(false)
            if (systemBlocked) return@withContext true
        }

        val localSet = localPrefs.getStringSet(KEY_LOCAL_BLOCKED, emptySet()).orEmpty()
        localSet.any {
            val clean = T9Matcher.stripPhoneNumber(it)
            clean == target || (clean.length >= 7 && target.length >= 7 && clean.takeLast(7) == target.takeLast(7))
        }
    }

    companion object {
        private const val KEY_LOCAL_BLOCKED = "local_blocked_numbers"
    }
}
