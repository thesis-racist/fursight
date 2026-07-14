package com.thesis.fursight.feature.logs.data.repository

import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.feature.logs.data.local.LogLocalCache
import com.thesis.fursight.test.testLog
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DefaultLogRepositoryTest {
    private val cache = LogLocalCache()
    private val repository = DefaultLogRepository(cache)

    @Test
    fun `should add log to observable cache`() = runTest {
        repository.addLog(
            petId = "pet-1",
            date = LocalDate.of(2026, 2, 3),
            type = LogType.WEIGHT,
            note = "8.7 kg",
            createdAtMillis = 500L
        )

        val log = repository.observeLogs().value.single()
        assertEquals("pet-1", log.petId)
        assertEquals(LogType.WEIGHT, log.type)
        assertEquals(500L, log.createdAtMillis)
    }

    @Test
    fun `should update and delete logs`() = runTest {
        val log = testLog()
        cache.addLog(log)

        repository.updateLog(log.copy(note = "Updated"))
        assertEquals("Updated", repository.observeLogs().value.single().note)

        repository.deleteLog(log.id)
        assertTrue(repository.observeLogs().value.isEmpty())
    }
}
