package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.BreedWeightRange
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.util.PetWeightStatus
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import com.thesis.fursight.test.testLog
import com.thesis.fursight.test.testPet
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PetCarePriorityTest {
    private val today = LocalDate.of(2026, 9, 24)

    @Test
    fun `pets with concerning recent logs appear before follow ups and check ins`() {
        val pets = listOf(
            testPet(id = "healthy", name = "Alfie"),
            testPet(id = "check-in", name = "Basil"),
            testPet(id = "follow-up", name = "Coco"),
            testPet(id = "concern", name = "Daisy")
        )
        val logs = listOf(
            testLog(id = "healthy-log", petId = "healthy", date = today),
            testLog(
                id = "concern-log",
                petId = "concern",
                date = today,
                type = LogType.STOOL,
                categoryCode = "BLOOD_PRESENT"
            )
        )

        val care = UpcomingCare("care", "follow-up", "Rabies", "VACCINATION", today)
        val cards = prioritizePetsForCare(pets, logs, today, listOf(care))

        assertEquals(listOf("concern", "follow-up", "check-in", "healthy"), cards.map { it.pet.id })
        assertEquals(CarePriority.ATTENTION, cards.first().priority)
        assertTrue(cards.first().detail.contains("blood"))
        assertEquals("concern-log", cards.first().sourceLogId)
    }

    @Test
    fun `an attention stool concern carries an actionable recommendation`() {
        val pet = testPet(id = "pet", name = "Daisy")
        val logs = listOf(
            testLog(
                id = "concern-log",
                petId = pet.id,
                date = today,
                type = LogType.STOOL,
                categoryCode = "BLOOD_PRESENT"
            )
        )

        val card = prioritizePetsForCare(listOf(pet), logs, today).single()

        assertEquals(CarePriority.ATTENTION, card.priority)
        val recommendation = card.recommendation
        assertTrue("expected a recommendation", recommendation != null)
        assertTrue(recommendation!!.contains("vet"))
        assertTrue(recommendation.contains("Daisy"))
    }

    @Test
    fun `a very poor appetite concern recommends monitoring and a vet`() {
        val pet = testPet(id = "pet", name = "Bella")
        val logs = listOf(
            testLog(
                id = "appetite-log",
                petId = pet.id,
                date = today,
                type = LogType.APPETITE,
                categoryCode = "VERY_POOR",
                numericValue = 1.0
            )
        )

        val card = prioritizePetsForCare(listOf(pet), logs, today).single()

        assertEquals(CarePriority.ATTENTION, card.priority)
        assertTrue(card.recommendation?.contains("vet") == true)
    }

    @Test
    fun `an above range weight concern recommends reviewing portions`() {
        val pet = testPet(name = "Bella").copy(breed = "Beagle", weightKg = 12.0)
        val weightLog = testLog(
            id = "high-weight",
            petId = pet.id,
            date = today,
            type = LogType.WEIGHT,
            numericValue = 600.0,
            unit = "kg"
        )

        val card = prioritizePetsForCare(
            pets = listOf(pet),
            logs = listOf(weightLog),
            today = today,
            weightRangeForPet = { BreedWeightRange(9.0, 14.0) }
        ).single()

        assertEquals(CarePriority.ATTENTION, card.priority)
        assertEquals(PetWeightStatus.ABOVE_EXPECTED_RANGE, card.weightAssessment?.status)
        assertTrue(card.recommendation?.contains("portions") == true)
    }

    @Test
    fun `non attention cards carry no recommendation`() {
        val pet = testPet(id = "pet", name = "Bella")
        val onTrack = prioritizePetsForCare(
            listOf(pet),
            listOf(testLog(id = "today", petId = pet.id, date = today)),
            today
        ).single()
        val checkIn = prioritizePetsForCare(
            listOf(pet),
            listOf(testLog(id = "yesterday", petId = pet.id, date = today.minusDays(1))),
            today
        ).single()

        assertEquals(CarePriority.ON_TRACK, onTrack.priority)
        assertEquals(null, onTrack.recommendation)
        assertEquals(CarePriority.CHECK_IN, checkIn.priority)
        assertEquals(null, checkIn.recommendation)
    }

    @Test
    fun `a concern expires after the three day window`() {
        val pets = listOf(
            testPet(id = "lower", name = "Zoe"),
            testPet(id = "higher", name = "Amy"),
            testPet(id = "old", name = "Milo")
        )
        val logs = listOf(
            testLog(id = "lower-log", petId = "lower", date = today, categoryCode = "LOW"),
            testLog(id = "higher-low", petId = "higher", date = today, categoryCode = "LOW"),
            testLog(
                id = "higher-blood",
                petId = "higher",
                date = today,
                type = LogType.STOOL,
                categoryCode = "BLOOD_PRESENT"
            ),
            testLog(
                id = "old-blood",
                petId = "old",
                date = today.minusDays(8),
                type = LogType.STOOL,
                categoryCode = "BLOOD_PRESENT"
            )
        )

        val cards = prioritizePetsForCare(pets, logs, today)

        // Blood 8 days ago with no stool log since no longer flags Milo (owner decision,
        // 2026-11-13): a forgotten log cannot keep a pet on "Contact your vet" forever.
        assertEquals(listOf("higher", "lower", "old"), cards.map { it.pet.id })
        val old = cards.single { it.pet.id == "old" }
        assertEquals(CarePriority.CHECK_IN, old.priority)
        assertEquals(null, old.concernLevel)
        assertTrue(old.health?.state != PetHealthState.URGENT)
    }

    @Test
    fun `a concern from two days ago still counts`() {
        val pet = testPet(id = "pet", name = "Bella")
        val logs = listOf(
            testLog(id = "low", petId = pet.id, date = today.minusDays(2), categoryCode = "LOW")
        )

        val card = prioritizePetsForCare(listOf(pet), logs, today).single()

        assertEquals(CarePriority.ATTENTION, card.priority)
        assertEquals(ConcernLevel.OBSERVE, card.concernLevel)
        assertTrue(card.health?.state?.needsLook == true)
    }

    @Test
    fun `an off weight is mentioned but never changes the state`() {
        val pet = testPet(name = "Bella").copy(breed = "Beagle", weightKg = 30.0)
        val logs = (0L..6L).flatMap { daysAgo ->
            val date = today.minusDays(daysAgo)
            listOf(
                testLog(id = "a$daysAgo", petId = pet.id, date = date, categoryCode = "GOOD"),
                testLog(id = "s$daysAgo", petId = pet.id, date = date,
                    type = LogType.STOOL, categoryCode = "NORMAL"),
                testLog(id = "e$daysAgo", petId = pet.id, date = date,
                    type = LogType.ENERGY, categoryCode = "JOY")
            )
        }

        val card = prioritizePetsForCare(
            listOf(pet), logs, today, weightRangeForPet = { BreedWeightRange(9.0, 14.0) }
        ).single()

        assertEquals(CarePriority.ATTENTION, card.priority)
        assertEquals("Review Bella's weight", card.headline)
        assertEquals(null, card.concernLevel)
        assertTrue(card.health?.state?.needsLook == false)
    }

    @Test
    fun `a daily check concern leads the card over an off weight`() {
        val pet = testPet(name = "Bella").copy(breed = "Beagle", weightKg = 30.0)
        val logs = listOf(
            testLog(id = "low", petId = pet.id, date = today, categoryCode = "LOW")
        )

        val card = prioritizePetsForCare(
            listOf(pet), logs, today, weightRangeForPet = { BreedWeightRange(9.0, 14.0) }
        ).single()

        assertEquals("Bella's appetite is a little off", card.headline)
        assertEquals(ConcernLevel.OBSERVE, card.concernLevel)
    }

    @Test
    fun `newer normal update clears an older concern of the same type`() {
        val pet = testPet(id = "pet", name = "Bella")
        val logs = listOf(
            testLog(id = "diarrhea", petId = "pet", date = today.minusDays(30),
                type = LogType.STOOL, categoryCode = "DIARRHEA", createdAtMillis = 100L),
            testLog(id = "normal", petId = "pet", date = today,
                type = LogType.STOOL, categoryCode = "NORMAL", createdAtMillis = 200L)
        )

        val card = prioritizePetsForCare(listOf(pet), logs, today).single()

        assertEquals(CarePriority.ON_TRACK, card.priority)
        assertEquals(null, card.sourceLogId)
    }

    @Test
    fun `concerning follow up resolves the older entry while moving attention to the new one`() {
        val pet = testPet(id = "pet", name = "Bella")
        val previous = testLog(id = "previous", petId = pet.id, date = today,
            type = LogType.STOOL, categoryCode = "DIARRHEA", createdAtMillis = 100L)
        val followUp = testLog(id = "follow-up", petId = pet.id, date = today,
            type = LogType.STOOL, categoryCode = "DIARRHEA", createdAtMillis = 200L)
            .copy(respondsToLogId = previous.id)

        val card = prioritizePetsForCare(listOf(pet), listOf(previous, followUp), today).single()

        assertEquals(CarePriority.ATTENTION, card.priority)
        assertEquals(followUp.id, card.sourceLogId)
        assertEquals(previous.id, followUp.respondsToLogId)
    }

    @Test
    fun `pet logged earlier in the week is ready for care until something is logged today`() {
        val pet = testPet(id = "pet", name = "Bella")
        val yesterday = testLog(id = "yesterday", petId = pet.id, date = today.minusDays(1))

        val card = prioritizePetsForCare(listOf(pet), listOf(yesterday), today).single()

        assertEquals(CarePriority.CHECK_IN, card.priority)
        assertEquals("Ready for your care", card.priority.sectionTitle)
        assertEquals("Time for Bella's care today", card.headline)
        assertEquals("Nothing has been logged for Bella yet today.", card.detail)
    }

    @Test
    fun `one diarrhea log is worth watching, not urgent`() {
        val pet = testPet(id = "pet", name = "Bella")
        val log = testLog(id = "d1", petId = pet.id, date = today, type = LogType.STOOL,
            categoryCode = "DIARRHEA", numericValue = null)

        val card = prioritizePetsForCare(listOf(pet), listOf(log), today).single()

        assertEquals(CarePriority.ATTENTION, card.priority)
        assertEquals(ConcernLevel.OBSERVE, card.concernLevel)
        assertEquals("Observe", card.statusTitle)
        assertEquals("Bella's stool is a little off", card.headline)
    }

    @Test
    fun `diarrhea on a second day becomes urgent`() {
        val pet = testPet(id = "pet", name = "Bella")
        val logs = listOf(
            testLog(id = "d1", petId = pet.id, date = today.minusDays(1), type = LogType.STOOL,
                categoryCode = "DIARRHEA", numericValue = null, createdAtMillis = 100L),
            testLog(id = "d2", petId = pet.id, date = today, type = LogType.STOOL,
                categoryCode = "DIARRHEA", numericValue = null, createdAtMillis = 200L)
        )

        val card = prioritizePetsForCare(listOf(pet), logs, today).single()

        assertTrue(card.isUrgent)
        // The chip reads the pet's state; an urgent concern makes the state urgent.
        assertEquals(PetHealthState.URGENT, card.health?.state)
        assertEquals("Contact your vet", card.statusTitle)
        assertEquals("Bella's stool needs a closer look", card.headline)
        assertEquals("Diarrhea has been logged on more than one day.", card.detail)
    }

    @Test
    fun `an old diarrhea log outside the window does not escalate a new one`() {
        val pet = testPet(id = "pet", name = "Bella")
        val logs = listOf(
            testLog(id = "d1", petId = pet.id, date = today.minusDays(5), type = LogType.STOOL,
                categoryCode = "DIARRHEA", numericValue = null, createdAtMillis = 100L),
            testLog(id = "d2", petId = pet.id, date = today, type = LogType.STOOL,
                categoryCode = "DIARRHEA", numericValue = null, createdAtMillis = 200L)
        )

        assertEquals(ConcernLevel.OBSERVE, prioritizePetsForCare(listOf(pet), logs, today).single().concernLevel)
    }

    @Test
    fun `blood is urgent at once and two severe signs together are urgent`() {
        val pet = testPet(id = "pet", name = "Bella")
        val blood = testLog(id = "b", petId = pet.id, date = today, type = LogType.STOOL,
            categoryCode = "BLOOD_PRESENT", numericValue = null)
        assertTrue(prioritizePetsForCare(listOf(pet), listOf(blood), today).single().isUrgent)

        val combined = listOf(
            testLog(id = "d", petId = pet.id, date = today, type = LogType.STOOL,
                categoryCode = "DIARRHEA", numericValue = null),
            testLog(id = "a", petId = pet.id, date = today, type = LogType.APPETITE,
                categoryCode = "VERY_POOR", numericValue = 1.0)
        )
        assertTrue(prioritizePetsForCare(listOf(pet), combined, today).single().isUrgent)
    }

    @Test
    fun `mild signs together stay worth watching`() {
        val pet = testPet(id = "pet", name = "Bella")
        val logs = listOf(
            testLog(id = "l", petId = pet.id, date = today, type = LogType.APPETITE,
                categoryCode = "LOW", numericValue = 2.0),
            testLog(id = "x", petId = pet.id, date = today, type = LogType.ENERGY,
                categoryCode = "ANXIETY", numericValue = null)
        )

        assertEquals(ConcernLevel.OBSERVE, prioritizePetsForCare(listOf(pet), logs, today).single().concernLevel)
    }

    @Test
    fun `a tired energy log asks for a closer look`() {
        val pet = testPet(id = "pet", name = "Bella")
        val tired = testLog(id = "tired", petId = pet.id, date = today, type = LogType.ENERGY,
            categoryCode = "LETHARGIC", numericValue = null)

        val card = prioritizePetsForCare(listOf(pet), listOf(tired), today).single()

        assertEquals(CarePriority.ATTENTION, card.priority)
        assertEquals("tired", card.sourceLogId)
        assertEquals("The latest energy log shows Bella is tired.", card.detail)
    }

    @Test
    fun `any non concerning log today puts the pet on track`() {
        val pet = testPet(id = "pet", name = "Bella")
        val todayLog = testLog(id = "today", petId = pet.id, date = today, type = LogType.ENERGY,
            categoryCode = "ENERGETIC", numericValue = null)

        val card = prioritizePetsForCare(listOf(pet), listOf(todayLog), today).single()

        assertEquals(CarePriority.ON_TRACK, card.priority)
    }

    @Test
    fun `future dated logs do not count as today's care`() {
        val pet = testPet(id = "pet", name = "Bella")
        val tomorrow = testLog(id = "tomorrow", petId = pet.id, date = today.plusDays(1))

        val card = prioritizePetsForCare(listOf(pet), listOf(tomorrow), today).single()

        assertEquals(CarePriority.CHECK_IN, card.priority)
    }

    @Test
    fun `overdue medical care moves a pet ahead of routine check ins`() {
        val pets = listOf(
            testPet(id = "routine", name = "Alfie"),
            testPet(id = "due", name = "Bella")
        )
        val care = listOf(
            UpcomingCare(
                id = "record-1",
                petId = "due",
                title = "Rabies vaccine",
                recordType = "vaccine",
                dueOn = today.minusDays(2)
            )
        )

        val cards = prioritizePetsForCare(pets, emptyList(), today, care)

        assertEquals(listOf("due", "routine"), cards.map { it.pet.id })
        assertEquals(CarePriority.FOLLOW_UP, cards.first().priority)
        assertTrue(cards.first().hasScheduledDueCare)
        assertTrue(cards.first().headline.contains("overdue"))
    }

    @Test
    fun `extreme profile weight creates an attention care flag`() {
        val pet = testPet(name = "Bella").copy(weightKg = 600.0)

        val card = prioritizePetsForCare(listOf(pet), emptyList(), today).single()

        assertEquals(CarePriority.ATTENTION, card.priority)
        assertTrue(card.detail.contains("unusually high"))
        assertEquals(PetWeightStatus.ABOVE_EXPECTED_RANGE, card.weightAssessment?.status)
    }

    @Test
    fun `unusual weight log flags an existing pet even when profile weight is normal`() {
        val pet = testPet(name = "Bella").copy(breed = "Beagle", weightKg = 12.0)
        val weightLog = testLog(
            id = "high-weight",
            petId = pet.id,
            date = today,
            type = LogType.WEIGHT,
            numericValue = 600.0,
            unit = "kg"
        )

        val card = prioritizePetsForCare(
            pets = listOf(pet),
            logs = listOf(weightLog),
            today = today,
            weightRangeForPet = { BreedWeightRange(9.0, 14.0) }
        ).single()

        assertEquals(CarePriority.ATTENTION, card.priority)
        assertTrue(card.headline.contains("weight"))
        assertEquals(PetWeightStatus.ABOVE_EXPECTED_RANGE, card.weightAssessment?.status)
        assertEquals(weightLog.id, card.sourceLogId)
    }

    @Test
    fun `older weight log does not override the current profile weight`() {
        val pet = testPet(name = "Bella").copy(breed = "Beagle", weightKg = 12.0)
        val oldWeightLog = testLog(
            id = "old-high-weight",
            petId = pet.id,
            date = today.minusDays(1),
            type = LogType.WEIGHT,
            numericValue = 600.0,
            unit = "kg"
        )

        val todayLog = testLog(id = "today-appetite", petId = pet.id, date = today)

        val card = prioritizePetsForCare(
            pets = listOf(pet),
            logs = listOf(oldWeightLog, todayLog),
            today = today,
            weightRangeForPet = { BreedWeightRange(9.0, 14.0) }
        ).single()

        assertEquals(CarePriority.ON_TRACK, card.priority)
        assertEquals(PetWeightStatus.WITHIN_EXPECTED_RANGE, card.weightAssessment?.status)
        assertEquals(null, card.sourceLogId)
    }
}
