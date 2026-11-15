package com.thesis.fursight.feature.notifications.presentation.viewmodel

import com.thesis.fursight.feature.notifications.domain.model.AppNotification
import com.thesis.fursight.feature.notifications.domain.repository.NotificationRepository
import com.thesis.fursight.test.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModelTest {
    @get:Rule val dispatcherRule = MainDispatcherRule()
    private val repository = mockk<NotificationRepository>()
    private val unread = AppNotification("one", "Care due", "Check-up", "MEDICAL_DUE", "2026-10-08T00:00:00Z", false)
    private val read = unread.copy(id = "two", isRead = true)

    @Test
    fun `loads notifications and marks only unread items`() = runTest {
        coEvery { repository.load() } returns Result.success(listOf(unread, read))
        coEvery { repository.markAllRead(listOf("one")) } returns Result.success(Unit)
        val viewModel = NotificationsViewModel(repository)

        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(2, viewModel.items.value.size)

        viewModel.markAllRead()
        advanceUntilIdle()
        assertTrue(viewModel.items.value.all { it.isRead })
        coVerify(exactly = 1) { repository.markAllRead(listOf("one")) }
    }

    @Test
    fun `dismiss removes at once and restores when the server refuses`() = runTest {
        coEvery { repository.load() } returns Result.success(listOf(unread, read))
        coEvery { repository.dismiss(listOf("one")) } returns Result.success(Unit)
        coEvery { repository.dismiss(listOf("two")) } returns Result.failure(Exception())
        val viewModel = NotificationsViewModel(repository)
        viewModel.refresh()
        advanceUntilIdle()

        viewModel.dismiss("one")
        assertEquals(listOf("two"), viewModel.items.value.map { it.id })
        advanceUntilIdle()
        assertEquals(listOf("two"), viewModel.items.value.map { it.id })

        viewModel.dismiss("two")
        advanceUntilIdle()
        assertEquals(listOf("two"), viewModel.items.value.map { it.id })
        assertEquals("Could not remove this notification.", viewModel.error.value)
    }

    @Test
    fun `failed read keeps unread status and shows error`() = runTest {
        coEvery { repository.load() } returns Result.success(listOf(unread))
        coEvery { repository.markRead("one") } returns Result.failure(Exception())
        val viewModel = NotificationsViewModel(repository)
        viewModel.refresh()
        advanceUntilIdle()

        viewModel.markRead("one")
        advanceUntilIdle()
        assertEquals(false, viewModel.items.value.single().isRead)
        assertEquals("Could not mark this notification as read.", viewModel.error.value)
    }
}
