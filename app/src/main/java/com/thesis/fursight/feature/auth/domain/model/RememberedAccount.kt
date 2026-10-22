package com.thesis.fursight.feature.auth.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Non-secret identity shown on the "Welcome back" picker after a user who chose
 * Remember me signs out. It deliberately carries no token or password: tapping a
 * remembered account only pre-fills who is signing in.
 */
@Serializable
data class RememberedAccount(
    val userId: String,
    val email: String,
    val displayName: String? = null,
    val avatarUrl: String? = null,
    val usesGoogle: Boolean = false
) {
    /** Name shown under the tile; falls back to the local part of the email. */
    val label: String
        get() = displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore('@')
}

/** Pure list operations and (de)serialisation for the remembered-account list. */
object RememberedAccounts {
    const val MAX_ACCOUNTS = 5

    /** Adds [account] at the front, replacing any previous entry for the same user. */
    fun upsert(
        current: List<RememberedAccount>,
        account: RememberedAccount
    ): List<RememberedAccount> =
        (listOf(account) + current.filterNot { it.userId == account.userId })
            .take(MAX_ACCOUNTS)

    fun remove(
        current: List<RememberedAccount>,
        userId: String
    ): List<RememberedAccount> = current.filterNot { it.userId == userId }

    fun encode(accounts: List<RememberedAccount>): String =
        Json.encodeToString(accounts)

    /** Corrupt or missing data decodes to an empty list instead of throwing. */
    fun decode(json: String?): List<RememberedAccount> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            Json.decodeFromString<List<RememberedAccount>>(json)
        }.getOrDefault(emptyList())
    }
}
