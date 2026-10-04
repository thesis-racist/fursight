package com.thesis.fursight.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailPolicyTest {
    @Test
    fun `accepts standard email address`() {
        assertTrue(EmailPolicy.isValid("user@example.com"))
        assertNull(EmailPolicy.validationError("user@example.com"))
    }

    @Test
    fun `accepts uppercase email address`() {
        assertTrue(EmailPolicy.isValid("User@Example.COM"))
    }

    @Test
    fun `accepts dots and plus signs in local part`() {
        assertTrue(EmailPolicy.isValid("first.last+tag@example.com"))
    }

    @Test
    fun `accepts subdomain addresses`() {
        assertTrue(EmailPolicy.isValid("user@mail.example.com"))
    }

    @Test
    fun `accepts email with surrounding whitespace`() {
        assertTrue(EmailPolicy.isValid("  user@example.com  "))
    }

    @Test
    fun `rejects blank email`() {
        assertFalse(EmailPolicy.isValid(""))
        assertFalse(EmailPolicy.isValid("   "))
        assertFalse(EmailPolicy.isValid("\t"))
    }

    @Test
    fun `rejects email without at sign`() {
        assertFalse(EmailPolicy.isValid("userexample.com"))
    }

    @Test
    fun `rejects email without domain extension`() {
        assertFalse(EmailPolicy.isValid("user@example"))
    }

    @Test
    fun `rejects email with spaces inside`() {
        assertFalse(EmailPolicy.isValid("user name@example.com"))
        assertFalse(EmailPolicy.isValid("user@exa mple.com"))
    }

    @Test
    fun `rejects email with multiple at signs`() {
        assertFalse(EmailPolicy.isValid("user@@example.com"))
        assertFalse(EmailPolicy.isValid("user@exa@mple.com"))
    }

    @Test
    fun `rejects email with newline inside`() {
        assertFalse(EmailPolicy.isValid("user@exa\nmple.com"))
    }

    @Test
    fun `rejects non ascii domain`() {
        assertFalse(EmailPolicy.isValid("user@exämple.com"))
    }

    @Test
    fun `returns one stable public message`() {
        assertEquals(
            EmailPolicy.INVALID_EMAIL_MESSAGE,
            EmailPolicy.validationError("not-an-email")
        )
    }
}