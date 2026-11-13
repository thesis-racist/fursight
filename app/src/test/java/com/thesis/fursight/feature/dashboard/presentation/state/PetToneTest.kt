package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.test.testLog
import com.thesis.fursight.test.testPet
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PetToneTest {
    private val today = LocalDate.of(2026, 11, 11)
    private val pet = testPet(id = "mochi", name = "Mochi")

    private fun day(daysAgo: Int, appetite: String?, stool: String?, energy: String?): List<LogEntry> {
        val date = today.minusDays(daysAgo.toLong())
        return listOfNotNull(
            appetite?.let { LogType.APPETITE to it },
            stool?.let { LogType.STOOL to it },
            energy?.let { LogType.ENERGY to it }
        ).mapIndexed { i, (type, code) ->
            testLog(id = "$type-$date", petId = pet.id, date = date, type = type, categoryCode = code,
                numericValue = null, createdAtMillis = 1_000L * (TONE_WINDOW_DAYS - daysAgo) + i)
        }
    }

    private fun good(daysAgo: Int) = day(daysAgo, "GOOD", "NORMAL", "JOY")

    /** Appetite low, stool loose, fearful: a clearly worse day without any red flag. Target 57. */
    private fun rough(daysAgo: Int) = day(daysAgo, "LOW", "LOOSE", "FEAR")

    @Test
    fun `a healthy fortnight is thriving and green`() {
        val tone = petTone(pet, (0..13).flatMap(::good), today)

        assertEquals(100, tone.tone)
        assertEquals(PetHealthState.THRIVING, tone.state)
        assertEquals(ToneGrade.GREEN, tone.days.first())
        assertEquals(1f, tone.confidence)
    }

    @Test
    fun `one off day nudges the tone but raises no flag`() {
        val logs = (1..13).flatMap(::good) + day(0, "LOW", "SOFT", "JOY")

        val tone = petTone(pet, logs, today)

        assertTrue("Tone moved down a little: ${tone.tone}", tone.tone!! in 86..99)
        assertEquals(PetHealthState.THRIVING, tone.state)
    }

    @Test
    fun `a sustained slide drifts first and then needs observing`() {
        val drifting = petTone(pet, (3..13).flatMap(::good) + rough(2) + rough(1), today.minusDays(1))
        assertEquals(PetHealthState.DRIFTING, drifting.state)
        assertEquals(ToneDirection.FALLING, drifting.direction)

        val observe = petTone(pet, (4..13).flatMap(::good) + (0..3).flatMap(::rough), today)
        assertEquals(PetHealthState.OBSERVE, observe.state)
    }

    @Test
    fun `blood snaps the tone to red and stays urgent`() {
        val logs = (1..13).flatMap(::good) + day(0, "GOOD", "BLOOD_PRESENT", "JOY")

        val tone = petTone(pet, logs, today)

        assertTrue(tone.tone!! <= 15)
        assertEquals(PetHealthState.URGENT, tone.state)
    }

    @Test
    fun `recovery after a red day climbs back gradually, not to green at once`() {
        val logs = (4..13).flatMap(::good) + day(3, "GOOD", "BLOOD_PRESENT", "JOY") + (0..2).flatMap(::good)

        val tone = petTone(pet, logs, today.plusDays(0))

        assertTrue("Still below green after three good days: ${tone.tone}", tone.tone!! < 80)
        assertEquals(ToneDirection.RISING, tone.direction)
        assertEquals(PetHealthState.RECOVERING, tone.state)
    }

    @Test
    fun `silent days hold the tone, fade confidence and turn quiet`() {
        val logs = (5..13).flatMap(::good)

        val tone = petTone(pet, logs, today)

        assertEquals(100, tone.tone)
        assertEquals(5, tone.silentDays)
        assertEquals(MIN_CONFIDENCE, tone.confidence)
        assertEquals(PetHealthState.QUIET, tone.state)
        assertNull(tone.days.first())
    }

    @Test
    fun `a half logged day does not lower the tone`() {
        val logs = (1..13).flatMap(::good) + day(0, "GOOD", null, null)

        assertEquals(100, petTone(pet, logs, today).tone)
    }

    @Test
    fun `no logs at all is quiet with no tone`() {
        val tone = petTone(pet, emptyList(), today)

        assertNull(tone.tone)
        assertEquals(PetHealthState.QUIET, tone.state)
    }

    @Test
    fun `an urgent concern makes the state urgent and any concern holds observe`() {
        val logs = (0..13).flatMap(::good)

        assertEquals(PetHealthState.URGENT, petTone(pet, logs, today, concernLevel = ConcernLevel.URGENT).state)
        assertEquals(PetHealthState.OBSERVE, petTone(pet, logs, today, concernLevel = ConcernLevel.OBSERVE).state)
    }

    @Test
    fun `diarrhea holds the tone at observe until a normal stool`() {
        val logs = (1..13).flatMap(::good) + day(0, "GOOD", "DIARRHEA", "JOY")

        val tone = petTone(pet, logs, today)

        assertTrue(tone.tone!! <= 59)
        assertEquals(PetHealthState.OBSERVE, tone.state)
    }

    @Test
    fun `the driver is the check that has been low on most recent days`() {
        val logs = (3..13).flatMap(::good) + (0..2).flatMap { day(it, "LOW", "NORMAL", "JOY") }

        assertEquals(WellnessFactor.APPETITE, petTone(pet, logs, today).driver)
    }

    @Test
    fun `confidence fades linearly between one and five silent days`() {
        assertEquals(1f, toneConfidence(1))
        assertEquals(MIN_CONFIDENCE, toneConfidence(5))
        assertTrue(toneConfidence(3) in MIN_CONFIDENCE..1f)
    }

    @Test
    fun `the carousel orders pets by how much their state needs attention`() {
        val thriving = testPet(id = "thriving", name = "A")
        val urgent = testPet(id = "urgent", name = "B")
        val quiet = testPet(id = "quiet", name = "C")
        val observe = testPet(id = "observe", name = "D")
        val logs = (0..13).flatMap { d -> day(d, "GOOD", "NORMAL", "JOY").map { it.copy(petId = "thriving", id = "t$d${it.id}") } } +
            testLog(id = "u", petId = "urgent", date = today, type = LogType.STOOL, categoryCode = "BLOOD_PRESENT",
                numericValue = null) +
            testLog(id = "o", petId = "observe", date = today, type = LogType.STOOL, categoryCode = "DIARRHEA",
                numericValue = null)
        val cards = prioritizePetsForCare(listOf(thriving, urgent, quiet, observe), logs, today)

        val ordered = orderCardsByHealthState(cards)

        assertEquals(listOf("urgent", "observe", "quiet", "thriving"), ordered.map { it.pet.id })
        assertEquals(PetHealthState.THRIVING, ordered.last().health?.state)
    }

    @Test
    fun `the ring fill always shrinks as the state needs more attention`() {
        val byRank = PetHealthState.entries.sortedBy { it.attentionRank }.filter { it != PetHealthState.QUIET }
        val fills = byRank.map { it.ringFill }
        assertEquals(fills.sorted(), fills)
        assertEquals(0.15f, PetHealthState.URGENT.ringFill)
        assertEquals(1f, PetHealthState.THRIVING.ringFill)
        assertEquals(0f, PetHealthState.QUIET.ringFill)
    }

    @Test
    fun `an urgent pet with a high tone still shows a nearly empty ring`() {
        val logs = (1..13).flatMap(::good) + day(0, "GOOD", "BLOOD_PRESENT", "JOY")
        val card = prioritizePetsForCare(listOf(pet), logs, today).single()
        assertEquals(PetHealthState.URGENT, card.health?.state)
        assertEquals(PetHealthState.URGENT.ringFill, card.health!!.state.ringFill)
    }

    @Test
    fun `pets in the same state lead with the stronger concern, then the lower tone`() {
        val strong = testPet(id = "strong", name = "Zed")
        val mild = testPet(id = "mild", name = "Amy")
        val logs = listOf(
            testLog(id = "d", petId = "strong", date = today, type = LogType.STOOL, categoryCode = "DIARRHEA",
                numericValue = null),
            testLog(id = "l", petId = "mild", date = today, type = LogType.APPETITE, categoryCode = "LOW",
                numericValue = null)
        )
        val ordered = orderCardsByHealthState(prioritizePetsForCare(listOf(mild, strong), logs, today))
        assertEquals(PetHealthState.OBSERVE, ordered[0].health?.state)
        assertEquals(PetHealthState.OBSERVE, ordered[1].health?.state)
        assertEquals(listOf("strong", "mild"), ordered.map { it.pet.id })
    }

    @Test
    fun `weight no longer moves the tone`() {
        val heavy = pet.copy(breed = "Beagle", weightKg = 40.0)
        val logs = (0..13).flatMap(::good)
        val withRange = petTone(heavy, logs, today, weightRange = com.thesis.fursight.core.model.BreedWeightRange(9.0, 14.0))
        val withoutRange = petTone(heavy, logs, today)
        assertEquals(withoutRange.tone, withRange.tone)
        assertEquals(withoutRange.state, withRange.state)
    }
}
