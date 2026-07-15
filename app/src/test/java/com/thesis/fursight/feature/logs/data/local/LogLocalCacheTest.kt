package com.thesis.fursight.feature.logs.data.local

import com.thesis.fursight.test.testLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LogLocalCacheTest {
    @Test
    fun `should add a log with an existing timestamp unchanged`() {
        val cache = LogLocalCache()
        val log = testLog(createdAtMillis = 123L)

        cache.addLog(log)

        assertEquals(listOf(log), cache.logs.value)
    }

    @Test
    fun `should stamp a log when timestamp is not positive`() {
        val cache = LogLocalCache()
        val log = testLog(createdAtMillis = 0L)

        cache.addLog(log)

        assertTrue(cache.logs.value.single().createdAtMillis > 0L)
    }

    @Test
    fun `should update matching log only`() {
        val cache = LogLocalCache()
        val first = testLog(id = "one", note = "Before")
        val second = testLog(id = "two", note = "Other")
        cache.addLog(first)
        cache.addLog(second)

        cache.updateLog(first.copy(note = "After"))

        assertEquals("After", cache.logs.value.first { it.id == "one" }.note)
        assertEquals("Other", cache.logs.value.first { it.id == "two" }.note)
    }

    @Test
    fun `should delete matching log`() {
        val cache = LogLocalCache()
        cache.addLog(testLog(id = "one"))
        cache.addLog(testLog(id = "two"))

        cache.deleteLog("one")

        assertEquals(listOf("two"), cache.logs.value.map { it.id })
    }
}
