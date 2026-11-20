package com.thesis.fursight.feature.logs.data.repository

import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.feature.logs.data.local.LogMemoryStore
import com.thesis.fursight.feature.logs.data.remote.SupabaseLogDataSource
import com.thesis.fursight.test.testLog
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DefaultLogRepositoryTest {
    private val remoteDataSource =
        mockk<SupabaseLogDataSource>()

    private val memoryStore =
        LogMemoryStore()

    private val repository =
        DefaultLogRepository(
            remoteDataSource = remoteDataSource,
            memoryStore = memoryStore
        )

    private val draft =
        LogDraft(
            petId = "pet-1",
            date = LocalDate.of(2026, 7, 16),
            type = LogType.STOOL,
            categoryCode = "NORMAL",
            note = "Normal"
        )

    @Test
    fun `should load remote logs into memory`() =
        runTest {
            val log = testLog()
            coEvery {
                remoteDataSource
                    .getLogsForCurrentUser()
            } returns Result.success(
                listOf(log)
            )

            val result = repository.loadLogs()

            assertTrue(result.isSuccess)
            assertEquals(
                listOf(log),
                repository.logs.value
            )
        }

    @Test
    fun `should preserve memory when loading fails`() =
        runTest {
            val existing = testLog()
            memoryStore.add(existing)
            coEvery {
                remoteDataSource
                    .getLogsForCurrentUser()
            } returns Result.failure(
                IllegalStateException("offline")
            )

            val result = repository.loadLogs()

            assertTrue(result.isFailure)
            assertEquals(
                listOf(existing),
                repository.logs.value
            )
        }

    @Test
    fun `a refresh started before a save keeps the new log and loads the older history`() = runTest {
        val older = testLog(id = "older")
        val saved = testLog(id = "saved")
        val staleSnapshot = CompletableDeferred<List<LogEntry>>()
        var loads = 0
        coEvery { remoteDataSource.getLogsForCurrentUser() } coAnswers {
            Result.success(if (++loads == 1) staleSnapshot.await() else listOf(saved, older))
        }
        coEvery { remoteDataSource.createLog(draft) } returns Result.success(saved)
        val refresh = async(start = CoroutineStart.UNDISPATCHED) { repository.loadLogs() }

        repository.addLog(draft)
        assertEquals(listOf(saved), repository.logs.value)
        staleSnapshot.complete(listOf(older))

        assertEquals(listOf(saved, older), refresh.await().getOrThrow())
        assertEquals(setOf(saved, older), repository.logs.value.toSet())
        assertEquals(2, loads)
    }

    @Test
    fun `clearing logs invalidates a refresh and a write already in flight`() = runTest {
        val resumeResponse = CompletableDeferred<Unit>()
        val log = testLog()
        coEvery { remoteDataSource.getLogsForCurrentUser() } coAnswers {
            resumeResponse.await()
            Result.success(listOf(log))
        }
        coEvery { remoteDataSource.createLog(draft) } coAnswers {
            resumeResponse.await()
            Result.success(log)
        }
        val refresh = async(start = CoroutineStart.UNDISPATCHED) { repository.loadLogs() }
        val write = async(start = CoroutineStart.UNDISPATCHED) { repository.addLog(draft) }

        repository.clearLogs()
        resumeResponse.complete(Unit)

        assertTrue(runCatching { refresh.await() }.exceptionOrNull() is CancellationException)
        assertTrue(runCatching { write.await() }.exceptionOrNull() is CancellationException)
        assertTrue(repository.logs.value.isEmpty())
    }

    @Test
    fun `should add a log only after remote success`() =
        runTest {
            val created = testLog(
                type = LogType.STOOL,
                categoryCode = "NORMAL",
                numericValue = null
            )
            coEvery {
                remoteDataSource.createLog(draft)
            } returns Result.success(created)

            val result = repository.addLog(draft)

            assertTrue(result.isSuccess)
            assertEquals(
                listOf(created),
                repository.logs.value
            )
        }

    @Test
    fun `should sync a passport log by medical record id`() = runTest {
        val recordId = "medical-record-1"
        val syncDraft = LogDraft(
            petId = "pet-1",
            date = LocalDate.of(2026, 7, 17),
            type = LogType.VACCINE,
            note = "Rabies given · Provider: Vet clinic",
            medicalRecordId = recordId
        )
        val synchronized = testLog(
            id = "linked-log",
            date = syncDraft.date,
            type = LogType.VACCINE,
            categoryCode = null,
            numericValue = null,
            note = syncDraft.note
        ).copy(medicalRecordId = recordId)
        memoryStore.add(synchronized.copy(note = "Old title given"))
        coEvery { remoteDataSource.syncMedicalRecordLog(syncDraft) } returns Result.success(synchronized)

        val result = repository.syncMedicalRecordLog(syncDraft)

        assertTrue(result.isSuccess)
        assertEquals(listOf(synchronized), repository.logs.value)
    }

    @Test
    fun `should not add a log after remote failure`() =
        runTest {
            coEvery {
                remoteDataSource.createLog(draft)
            } returns Result.failure(
                IllegalStateException("offline")
            )

            val result = repository.addLog(draft)

            assertTrue(result.isFailure)
            assertTrue(
                repository.logs.value.isEmpty()
            )
        }

    @Test
    fun `should save an edited value and note and replace the projected log`() =
        runTest {
            val original = testLog(type = LogType.STOOL, categoryCode = "DIARRHEA", numericValue = null, note = "Diarrhea")
            val updated = original.copy(categoryCode = "NORMAL", note = "Normal • Better today")
            memoryStore.add(original)
            coEvery {
                remoteDataSource.updateLogValue(original.id, "NORMAL", null, "Normal • Better today")
            } returns Result.success(updated)

            repository.updateLog(updated)

            assertEquals("NORMAL", repository.logs.value.single().categoryCode)
            assertEquals("Normal • Better today", repository.logs.value.single().note)
        }

    @Test
    fun `should synchronize a successful delete`() =
        runTest {
            val log = testLog()
            memoryStore.add(log)
            coEvery {
                remoteDataSource.deleteLog(log.id)
            } returns Result.success(Unit)

            repository.deleteLog(log.id)

            assertTrue(
                repository.logs.value.isEmpty()
            )
            coVerify(exactly = 1) {
                remoteDataSource.deleteLog(log.id)
            }
        }

    @Test
    fun `should clear the in-memory projection`() {
        memoryStore.add(testLog())

        repository.clearLogs()

        assertTrue(repository.logs.value.isEmpty())
    }
}
