package com.thesis.fursight.core.security

object PasswordPolicy {
    const val MIN_LENGTH = 10

    const val REQUIREMENTS_MESSAGE =
        "Use at least 10 characters with uppercase, lowercase, number, and symbol."

    private const val ALLOWED_SYMBOLS =
        "!@#\$%^&*()_+-=[]{};'\\:\"|<>?,./`~"

    fun validationError(password: String): String? {
        val meetsRequirements =
            password.length >= MIN_LENGTH &&
                password.any { it in 'a'..'z' } &&
                password.any { it in 'A'..'Z' } &&
                password.any { it in '0'..'9' } &&
                password.any { it in ALLOWED_SYMBOLS }

        return REQUIREMENTS_MESSAGE.takeUnless { meetsRequirements }
    }

    fun isValid(password: String): Boolean =
        validationError(password) == null
}
