package com.coderming.minevraphone.data.util

import java.text.Normalizer

object T9Matcher {

    private val charToDigitMap: Map<Char, Char> = mapOf(
        'A' to '2', 'B' to '2', 'C' to '2',
        'D' to '3', 'E' to '3', 'F' to '3',
        'G' to '4', 'H' to '4', 'I' to '4',
        'J' to '5', 'K' to '5', 'L' to '5',
        'M' to '6', 'N' to '6', 'O' to '6',
        'P' to '7', 'Q' to '7', 'R' to '7', 'S' to '7',
        'T' to '8', 'U' to '8', 'V' to '8',
        'W' to '9', 'X' to '9', 'Y' to '9', 'Z' to '9'
    )

    fun normalizeForSearch(input: String): String {
        val replaced = input
            .replace('ı', 'i')
            .replace('İ', 'I')
            .replace('ğ', 'g')
            .replace('Ğ', 'G')
            .replace('ü', 'u')
            .replace('Ü', 'U')
            .replace('ş', 's')
            .replace('Ş', 'S')
            .replace('ö', 'o')
            .replace('Ö', 'O')
            .replace('ç', 'c')
            .replace('Ç', 'C')
        val decomposed = Normalizer.normalize(replaced, Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }

    fun toT9Digits(text: String): String {
        val normalized = normalizeForSearch(text).uppercase()
        val sb = StringBuilder(normalized.length)
        for (c in normalized) {
            when {
                c in '0'..'9' -> sb.append(c)
                charToDigitMap.containsKey(c) -> sb.append(charToDigitMap[c])
            }
        }
        return sb.toString()
    }

    fun stripPhoneNumber(number: String): String {
        return buildString(number.length) {
            for (c in number) {
                if (c.isDigit() || c == '+' || c == '*' || c == '#') {
                    append(c)
                }
            }
        }
    }

    fun isPureDialQuery(query: String): Boolean {
        return query.isNotBlank() && query.all { it.isDigit() || it == '+' || it == '*' || it == '#' }
    }

    /**
     * Matches [name] or [numbers] against [query].
     * Supports:
     * 1. Direct substring match on normalized name (for text search).
     * 2. Direct digit substring match on phone numbers.
     * 3. T9 matching on full name or word initials/prefixes when [enableT9] is true.
     */
    fun matches(
        query: String,
        name: String?,
        numbers: List<String>,
        enableT9: Boolean = true
    ): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return true

        val normalizedQuery = normalizeForSearch(trimmed).lowercase()
        val normalizedName = name?.let { normalizeForSearch(it).lowercase() }.orEmpty()

        // 1. Plain text name match
        if (normalizedName.isNotEmpty() && normalizedName.contains(normalizedQuery)) {
            return true
        }

        // 2. Phone number match
        val queryDigits = stripPhoneNumber(trimmed)
        if (queryDigits.isNotEmpty()) {
            val numberMatch = numbers.any { num ->
                val clean = stripPhoneNumber(num)
                clean.contains(queryDigits) || clean.removePrefix("+").contains(queryDigits.removePrefix("+"))
            }
            if (numberMatch) return true
        }

        // 3. T9 matching on contact name
        if (enableT9 && normalizedName.isNotEmpty() && isPureDialQuery(trimmed)) {
            val pureDigits = trimmed.filter { it.isDigit() }
            if (pureDigits.isEmpty()) return false

            val fullT9 = toT9Digits(normalizedName)
            if (fullT9.contains(pureDigits)) return true

            // Match across word boundaries (e.g., "JD" -> "53" matches "John Doe")
            val words = normalizedName.split(Regex("\\s+")).filter { it.isNotEmpty() }
            val initialsT9 = words.mapNotNull { word ->
                toT9Digits(word.take(1)).firstOrNull()
            }.joinToString("")
            if (initialsT9.contains(pureDigits)) return true

            // Match starting from any word
            for (word in words) {
                if (toT9Digits(word).startsWith(pureDigits)) return true
            }
        }

        return false
    }
}
