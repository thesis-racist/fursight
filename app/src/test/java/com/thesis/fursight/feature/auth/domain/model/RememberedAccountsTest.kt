package com.thesis.fursight.feature.auth.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RememberedAccountsTest {
    private fun account(id: String, name: String? = null) = RememberedAccount(
        userId = id,
        email = "$id@example.com",
        displayName = name
    )

    @Test
    fun `upsert puts the newest account first`() {
        val result = RememberedAccounts.upsert(listOf(account("a")), account("b"))

        assertEquals(listOf("b", "a"), result.map { it.userId })
    }

    @Test
    fun `upsert replaces an existing account instead of duplicating it`() {
        val result = RememberedAccounts.upsert(
            listOf(account("a", "Old"), account("b")),
            account("a", "New")
        )

        assertEquals(listOf("a", "b"), result.map { it.userId })
        assertEquals("New", result.first().displayName)
    }

    @Test
    fun `upsert keeps at most the maximum number of accounts`() {
        val many = (1..RememberedAccounts.MAX_ACCOUNTS).map { account("u$it") }

        val result = RememberedAccounts.upsert(many, account("new"))

        assertEquals(RememberedAccounts.MAX_ACCOUNTS, result.size)
        assertEquals("new", result.first().userId)
    }

    @Test
    fun `remove drops only the matching account`() {
        val result = RememberedAccounts.remove(listOf(account("a"), account("b")), "a")

        assertEquals(listOf("b"), result.map { it.userId })
    }

    @Test
    fun `encode and decode round trip`() {
        val accounts = listOf(
            RememberedAccount("1", "a@example.com", "Ann", "https://x/y.jpg", true),
            account("2")
        )

        assertEquals(accounts, RememberedAccounts.decode(RememberedAccounts.encode(accounts)))
    }

    @Test
    fun `decode tolerates missing and corrupt data`() {
        assertTrue(RememberedAccounts.decode(null).isEmpty())
        assertTrue(RememberedAccounts.decode("").isEmpty())
        assertTrue(RememberedAccounts.decode("not json").isEmpty())
    }

    @Test
    fun `label falls back to the email local part`() {
        assertEquals("Ann", account("x", "Ann").label)
        assertEquals("x", account("x", "  ").label)
        assertEquals("x", account("x").label)
    }
}
