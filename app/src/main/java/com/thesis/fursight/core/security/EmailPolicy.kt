package com.thesis.fursight.core.security

object EmailPolicy {
    const val INVALID_EMAIL_MESSAGE =
        "Please enter a valid email address"

    private val PATTERN = Regex(
        "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    )

    fun validationError(email: String): String? {
        val normalized = email.trim()
        val isValid = normalized.isNotBlank() &&
            PATTERN.matches(normalized)

        return INVALID_EMAIL_MESSAGE.takeUnless { isValid }
    }

    fun isValid(email: String): Boolean =
        validationError(email) == null
}