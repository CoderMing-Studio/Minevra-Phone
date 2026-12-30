package com.coderming.minevraphone.data.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class T9MatcherTest {

    @Test
    fun toT9Digits_mapsLettersAndTurkishCharacters() {
        assertEquals("5646", T9Matcher.toT9Digits("John"))
        assertEquals("22452", T9Matcher.toT9Digits("Çağla"))
        assertEquals("476245", T9Matcher.toT9Digits("İsmail"))
    }

    @Test
    fun matches_byT9NameAndWordInitials() {
        assertTrue(T9Matcher.matches("5646", "John Doe", listOf("+15550001111"), enableT9 = true))
        assertTrue(T9Matcher.matches("53", "John Doe", listOf("+15550001111"), enableT9 = true))
        assertTrue(T9Matcher.matches("363", "John Doe", listOf("+15550001111"), enableT9 = true))
    }

    @Test
    fun matches_byPhoneNumberEvenWhenT9Disabled() {
        assertTrue(T9Matcher.matches("55501", "Alice", listOf("+90 555 019 2837"), enableT9 = false))
        assertFalse(T9Matcher.matches("25423", "Alice", listOf("+90 555 019 2837"), enableT9 = false))
    }

    @Test
    fun matches_byPlainTextName() {
        assertTrue(T9Matcher.matches("cagla", "Çağla Yılmaz", listOf("+905321234567"), enableT9 = true))
        assertFalse(T9Matcher.matches("mehmet", "Çağla Yılmaz", listOf("+905321234567"), enableT9 = true))
    }
}
