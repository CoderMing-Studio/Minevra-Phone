package com.coderming.minevraphone.data.repository

import com.coderming.minevraphone.data.model.CallLogEntry
import com.coderming.minevraphone.data.model.CallType
import org.junit.Assert.assertEquals
import org.junit.Test

class CallLogGroupingTest {

    private fun entry(id: Long, number: String, name: String? = null, type: CallType = CallType.INCOMING) =
        CallLogEntry(
            id = id,
            number = number,
            formattedNumber = number,
            contactName = name,
            photoUri = null,
            type = type,
            timestamp = 1_700_000_000_000L - id * 1000L,
            durationSeconds = 42L
        )

    @Test
    fun groupConsecutiveCalls_mergesAdjacentSameCallerOnly() {
        val logs = listOf(
            entry(1, "+90 532 111 2233", "John Doe", CallType.MISSED),
            entry(2, "05321112233", "John Doe", CallType.MISSED),
            entry(3, "+905321112233", "John Doe", CallType.OUTGOING),
            entry(4, "+905559998877", "Jane Smith", CallType.INCOMING),
            entry(5, "+905321112233", "John Doe", CallType.INCOMING)
        )

        val grouped = CallLogRepository.groupConsecutiveCalls(logs)

        assertEquals(3, grouped.size)
        assertEquals(3, grouped[0].count)
        assertEquals(1L, grouped[0].representative.id)
        assertEquals(1, grouped[1].count)
        assertEquals("Jane Smith", grouped[1].representative.contactName)
        assertEquals(1, grouped[2].count)
        assertEquals(5L, grouped[2].representative.id)
    }
}
