package com.thesis.fursight.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test
    fun `checklist starts unsatisfied for blank password`() {
        val items = PasswordStrengthPolicy.checklist("")

        assertEquals(3, items.size)
        items.forEach { assertFalse(it.satisfied) }
    }

    @Test
    fun `checklist length rule requires eight characters`() {
        assertFalse(
            PasswordStrengthPolicy.checklist("furs")[0].satisfied
        )
        assertTrue(
            PasswordStrengthPolicy.checklist("fursight")[0].satisfied
        )
    }

    @Test
    fun `checklist digit rule requires letters and a digit`() {
        val withDigit = PasswordStrengthPolicy.checklist("fursight9")
        assertTrue(withDigit[1].satisfied)
        assertFalse(withDigit[2].satisfied)

        val digitsOnly = PasswordStrengthPolicy.checklist("12345678")
        assertTrue(digitsOnly[0].satisfied)
        assertFalse(digitsOnly[1].satisfied)
    }

    @Test
    fun `checklist complexity rule accepts uppercase or symbol`() {
        assertTrue(
            PasswordStrengthPolicy.checklist("FurSight9")
                .all { it.satisfied }
        )
        assertTrue(
            PasswordStrengthPolicy.checklist("fursight9!")
                .all { it.satisfied }
        )
        assertFalse(
            PasswordStrengthPolicy.checklist("fursight9")
                .all { it.satisfied }
        )
    }

    @Test
    fun `meets policy accepts exactly eight characters`() {
        assertTrue(PasswordStrengthPolicy.meetsPolicy("fursight"))
        assertTrue(PasswordStrengthPolicy.meetsPolicy("12345678"))
    }

    @Test
    fun `meets policy rejects fewer than eight characters`() {
        assertFalse(PasswordStrengthPolicy.meetsPolicy(""))
        assertFalse(PasswordStrengthPolicy.meetsPolicy("fursig"))
        assertFalse(PasswordStrengthPolicy.meetsPolicy("1234567"))
    }

    @Test
    fun `meets policy accepts letter only and digit only passwords`() {
        assertTrue(PasswordStrengthPolicy.meetsPolicy("abcdefgh"))
        assertTrue(PasswordStrengthPolicy.meetsPolicy("87654321"))
    }

    @Test
    fun `meets policy ignores the advisory checklist rules`() {
        val letterOnly = "abcdefgh"
        assertFalse(
            PasswordStrengthPolicy.checklist(letterOnly)
                .all { it.satisfied }
        )
        assertTrue(PasswordStrengthPolicy.meetsPolicy(letterOnly))
    }
}
