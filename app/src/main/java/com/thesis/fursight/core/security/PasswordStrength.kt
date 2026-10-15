package com.thesis.fursight.core.security

enum class PasswordStrength {
    WEAK,
    MODERATE,
    STRONG
}

data class ChecklistItem(
    val label: String,
    val satisfied: Boolean
)

object PasswordStrengthPolicy {
    const val MIN_LENGTH = 8

    const val CHECKLIST_LENGTH = "Password must be at least 8 characters"

    const val CHECKLIST_DIGIT = "Letters and a number"

    const val CHECKLIST_COMPLEXITY = "An uppercase letter or a symbol"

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

    fun checklist(password: String): List<ChecklistItem> = listOf(
        ChecklistItem(
            label = CHECKLIST_LENGTH,
            satisfied = password.length >= MIN_LENGTH
        ),
        ChecklistItem(
            label = CHECKLIST_DIGIT,
            satisfied = password.any { it.isLetter() } &&
                password.any { it.isDigit() }
        ),
        ChecklistItem(
            label = CHECKLIST_COMPLEXITY,
            satisfied = password.any { it.isUpperCase() } ||
                password.any { !it.isLetter() && !it.isDigit() }
        )
    )

    /**
     * The hosted project rejects passwords shorter than [MIN_LENGTH] and imposes no
     * character requirements, so length is the only rule that may block submission.
     * The remaining [checklist] entries stay advisory: they guide the user toward a
     * stronger password without rejecting one the backend would accept.
     */
    fun meetsPolicy(password: String): Boolean =
        password.length >= MIN_LENGTH
}
