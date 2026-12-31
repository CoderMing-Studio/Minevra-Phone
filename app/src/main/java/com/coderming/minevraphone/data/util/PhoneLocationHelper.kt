package com.coderming.minevraphone.data.util

object PhoneLocationHelper {

    fun resolveLocation(number: String): String {
        val clean = T9Matcher.stripPhoneNumber(number)
        if (clean.isEmpty()) return ""
        return when {
            clean.startsWith("+90") || clean.startsWith("0090") || (clean.startsWith("05") && clean.length >= 10) -> "Türkiye"
            clean.startsWith("+1") -> "United States"
            clean.startsWith("+44") -> "United Kingdom"
            clean.startsWith("+49") -> "Germany"
            clean.startsWith("+33") -> "France"
            clean.startsWith("+39") -> "Italy"
            clean.startsWith("+34") -> "Spain"
            clean.startsWith("+31") -> "Netherlands"
            clean.startsWith("+86") -> "China"
            clean.startsWith("+81") -> "Japan"
            clean.startsWith("+82") -> "South Korea"
            clean.startsWith("+971") -> "UAE"
            clean.startsWith("+966") -> "Saudi Arabia"
            clean.startsWith("+7") -> "Russia"
            clean.startsWith("+30") -> "Greece"
            clean.startsWith("+994") -> "Azerbaijan"
            clean.startsWith("0") && clean.length >= 10 -> "Türkiye"
            else -> ""
        }
    }
}
