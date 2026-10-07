package com.thesis.fursight.core.common.notifications

import android.content.Context
import io.mockk.every
import io.mockk.mockk
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class InstallationIdStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val context = mockk<Context>().also {
        every { it.applicationContext } returns it
    }

    private lateinit var testDir: File

    @Before
    fun setUp() {
        testDir = tempFolder.newFolder("no_backup")
    }

    private fun store() = InstallationIdStore(context, testDir = testDir)

    @Test
    fun `should return the same id across calls`() = runTest {
        val store = store()

        val first = store.getOrCreate()
        val second = store.getOrCreate()

        assertEquals(first, second)
    }

    @Test
    fun `should persist id across store instances`() = runTest {
        val first = store().getOrCreate()
        val second = store().getOrCreate()

        assertEquals(first, second)
    }

    @Test
    fun `peek should return null without creating a file`() = runTest {
        val store = store()

        assertNull(store.peek())
        assertNull(store.peek())
        assertEquals(0, testDir.listFiles()?.size ?: 0)
    }

    @Test
    fun `should regenerate a valid id when the file is corrupt`() = runTest {
        val store = store()
        val original = store.getOrCreate()
        File(testDir, "push_installation_id").writeText("not-a-uuid")

        val regenerated = store.getOrCreate()

        assertNotEquals(original, regenerated)
        assertEquals(regenerated, store.peek())
    }
}