package com.thesis.fursight.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ReproductiveStatusTest {
    private fun allowed(sex: String?) = ReproductiveStatus.entries.filter { it.fitsSex(sex) }

    @Test
    fun `a male pet can be neutered or intact, never spayed`() {
        assertEquals(listOf(ReproductiveStatus.NEUTERED, ReproductiveStatus.INTACT), allowed("Male"))
    }

    @Test
    fun `a female pet can be spayed or intact, never neutered`() {
        assertEquals(listOf(ReproductiveStatus.SPAYED, ReproductiveStatus.INTACT), allowed("Female"))
    }

    @Test
    fun `every status is open before a sex is chosen`() {
        assertEquals(ReproductiveStatus.entries, allowed(""))
        assertEquals(ReproductiveStatus.entries, allowed(null))
    }
}
