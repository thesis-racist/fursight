package com.thesis.fursight.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PasswordStrengthTest {
    @Test
    fun `returns null for blank password`() {
        assertNull(PasswordStrengthPolicy.evaluate(""))
        assertNull(PasswordStrengthPolicy.evaluate("        "))
    }

    @Test
    fun `returns null before eight characters`() {
        assertNull(PasswordStrengthPolicy.evaluate("abc"))
        assertNull(PasswordStrengthPolicy.evaluate("Fur9!"))
        assertNull(PasswordStrengthPolicy.evaluate("abcdefg"))
    }

    @Test
    fun `detects at exactly eight characters`() {
        assertEquals(
            PasswordStrength.WEAK,
            PasswordStrengthPolicy.evaluate("fursight")
        )
    }

    @Test
    fun `classifies letters only as weak`() {
        assertEquals(
            PasswordStrength.WEAK,
            PasswordStrengthPolicy.evaluate("FurSight")
        )
        assertEquals(
            PasswordStrength.WEAK,
            PasswordStrengthPolicy.evaluate("PASSWORD")
        )
    }

    @Test
    fun `classifies digits without uppercase or symbol as moderate`() {
        assertEquals(
            PasswordStrength.MODERATE,
            PasswordStrengthPolicy.evaluate("fursight9")
        )
    }

    @Test
    fun `classifies combinations without digits as moderate`() {
        assertEquals(
            PasswordStrength.MODERATE,
            PasswordStrengthPolicy.evaluate("password!")
        )
        assertEquals(
            PasswordStrength.MODERATE,
            PasswordStrengthPolicy.evaluate("abc!defgh")
        )
    }

    @Test
    fun `classifies digits without letters as moderate`() {
        assertEquals(
            PasswordStrength.MODERATE,
            PasswordStrengthPolicy.evaluate("12345678")
        )
    }

    @Test
    fun `classifies digits with uppercase as strong`() {
        assertEquals(
            PasswordStrength.STRONG,
            PasswordStrengthPolicy.evaluate("FurSight9")
        )
    }

    @Test
    fun `classifies digits with symbol as strong`() {
        assertEquals(
            PasswordStrength.STRONG,
            PasswordStrengthPolicy.evaluate("fursight9!")
        )
    }

    @Test
    fun `classifies digits with uppercase and symbol as strong`() {
        assertEquals(
            PasswordStrength.STRONG,
            PasswordStrengthPolicy.evaluate("Fur9!abc")
        )
    }
}
