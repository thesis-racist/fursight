package com.thesis.fursight.core.security

enum class PasswordStrength {
    WEAK,
    MODERATE,
    STRONG
}

object PasswordStrengthPolicy {
    const val MIN_LENGTH = 8

    const val TOO_SHORT_MESSAGE =
        "Password should have at least $MIN_LENGTH characters."

    fun evaluate(password: String): PasswordStrength? {
        if (password.isBlank() || password.length < MIN_LENGTH) return null
        if (password.all { it.isLetter() }) return PasswordStrength.WEAK

        val hasLetter = password.any { it.isLetter() }
        val hasDigit = password.any { it.isDigit() }
        val hasUppercase = password.any { it.isUpperCase() }
        val hasSymbol = password.any { !it.isLetter() && !it.isDigit() }

        return if (hasLetter && hasDigit && (hasUppercase || hasSymbol)) {
            PasswordStrength.STRONG
        } else {
            PasswordStrength.MODERATE
        }
    }
}
