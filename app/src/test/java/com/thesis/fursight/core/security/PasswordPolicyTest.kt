package com.thesis.fursight.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordPolicyTest {
    @Test
    fun `accepts password matching hosted auth policy`() {
        assertTrue(PasswordPolicy.isValid("FurSight9!"))
        assertNull(PasswordPolicy.validationError("FurSight9!"))
    }

    @Test
    fun `accepts every symbol allowed by hosted auth policy`() {
        val allowedSymbols = "!@#\$%^&*()_+-=[]{};'\\:\"|<>?,./`~"

        allowedSymbols.forEach { symbol ->
            assertTrue(
                "Expected hosted symbol '$symbol' to be accepted",
                PasswordPolicy.isValid("FurSight9$symbol")
            )
        }
    }

    @Test
    fun `rejects password shorter than ten characters`() {
        assertFalse(PasswordPolicy.isValid("Fur9!"))
    }

    @Test
    fun `rejects password without lowercase letter`() {
        assertFalse(PasswordPolicy.isValid("FURSIGHT99!"))
    }

    @Test
    fun `rejects password without uppercase letter`() {
        assertFalse(PasswordPolicy.isValid("fursight99!"))
    }

    @Test
    fun `rejects password without ASCII number`() {
        assertFalse(PasswordPolicy.isValid("FurSight!!"))
        assertFalse(PasswordPolicy.isValid("FurSight٩!"))
    }

    @Test
    fun `rejects password without allowed symbol`() {
        assertFalse(PasswordPolicy.isValid("FurSight99"))
        assertFalse(PasswordPolicy.isValid("FurSight9£"))
    }

    @Test
    fun `rejects non ASCII letter classes`() {
        assertFalse(PasswordPolicy.isValid("FÜRSIGHT9!"))
        assertFalse(PasswordPolicy.isValid("fürsight9!"))
    }

    @Test
    fun `returns one stable public requirement message`() {
        assertEquals(
            PasswordPolicy.REQUIREMENTS_MESSAGE,
            PasswordPolicy.validationError("weak")
        )
    }
}
