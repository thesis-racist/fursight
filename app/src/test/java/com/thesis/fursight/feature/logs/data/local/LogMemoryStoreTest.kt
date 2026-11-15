package com.thesis.fursight.feature.logs.data.local

import com.thesis.fursight.test.testLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LogMemoryStoreTest {
    @Test
    fun `should replace and sort logs newest first`() {
        val store = LogMemoryStore()
        val older = testLog(
            id = "older",
            date = LocalDate.of(2026, 1, 1),
            createdAtMillis = 200L
        )
        val newer = testLog(
            id = "newer",
            date = LocalDate.of(2026, 1, 2),
            createdAtMillis = 100L
        )

        store.replaceAll(
            listOf(
                older,
                newer
            )
        )

        assertEquals(
            listOf(
                "newer",
                "older"
            ),
            store.logs.value.map { it.id }
        )
    }

    @Test
    fun `should add logs in display order`() {
        val store = LogMemoryStore()
        store.add(
            testLog(
                id = "first",
                createdAtMillis = 100L
            )
        )
        store.add(
            testLog(
                id = "second",
                createdAtMillis = 200L
            )
        )

        assertEquals(
            listOf(
                "second",
                "first"
            ),
            store.logs.value.map { it.id }
        )
    }

    @Test
    fun `should update only the note`() {
        val store = LogMemoryStore()
        val log = testLog(
            categoryCode = "NORMAL",
            numericValue = 3.0
        )
        store.add(log)

        store.updateNote(
            logId = log.id,
            note = "Updated"
        )

        val updated = store.logs.value.single()
        assertEquals("Updated", updated.note)
        assertEquals("NORMAL", updated.categoryCode)
        assertEquals(3.0, updated.numericValue)
    }

    @Test
    fun `should replace an edited log in place`() {
        val store = LogMemoryStore()
        store.add(testLog(id = "one"))
        store.add(testLog(id = "two", categoryCode = "LOW", numericValue = 2.0))

        store.replace(testLog(id = "two", categoryCode = "GOOD", numericValue = 4.0, note = "Good"))

        assertEquals(listOf("one", "two"), store.logs.value.map { it.id })
        assertEquals("GOOD", store.logs.value.last().categoryCode)
        assertEquals(4.0, store.logs.value.last().numericValue)
    }

    @Test
    fun `should remove and clear logs`() {
        val store = LogMemoryStore()
        store.add(testLog(id = "one"))
        store.add(testLog(id = "two"))

        store.remove("one")
        assertEquals(
            listOf("two"),
            store.logs.value.map { it.id }
        )

        store.clear()
        assertTrue(store.logs.value.isEmpty())
    }
}
