package com.jrb.divishare.utils

// Mirrors the server policy: 8 to 72 bytes, with uppercase, lowercase, digit and special character
private const val PASSWORD_MIN_LENGTH = 8
private const val PASSWORD_MAX_BYTES = 72

enum class PasswordRule(val isMet: (String) -> Boolean) {
    LENGTH({ it.length >= PASSWORD_MIN_LENGTH && it.encodeToByteArray().size <= PASSWORD_MAX_BYTES }),
    UPPERCASE({ pw -> pw.any { it.isUpperCase() } }),
    LOWERCASE({ pw -> pw.any { it.isLowerCase() } }),
    DIGIT({ pw -> pw.any { it.isDigit() } }),
    SPECIAL({ pw -> pw.any { !it.isLetterOrDigit() && !it.isWhitespace() } })
}

fun isStrongPassword(password: String): Boolean = PasswordRule.entries.all { it.isMet(password) }
