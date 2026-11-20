package com.thesis.fursight.feature.chatbot.data.repository

import com.thesis.fursight.feature.chatbot.data.remote.PhiRemoteDataSource
import com.thesis.fursight.feature.chatbot.domain.model.ChatFeedback
import com.thesis.fursight.feature.chatbot.domain.model.ChatReply
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DefaultPhiRepositoryTest {
    private val remote = mockk<PhiRemoteDataSource>()
    private val repository = DefaultPhiRepository(remote)

    @Test fun `selected pet IDs and conversation are sent through authenticated backend`() = runTest {
        val requestId = "393a92d6-a3cf-4ede-a485-29a613b20512"
        val expected = ChatReply("Please monitor Bella and call a vet if it worsens.", "chat-1", true)
        coEvery {
            remote.sendMessage(listOf("bella"), "What should I do?", "chat-1", true, requestId)
        } returns Result.success(expected)

        val reply = repository.sendMessage(
            listOf("bella", "bella"),
            "What should I do?",
            "chat-1",
            requestId
        ).getOrThrow()

        assertEquals(expected, reply)
        coVerify(exactly = 1) {
            remote.sendMessage(listOf("bella"), "What should I do?", "chat-1", true, requestId)
        }
    }

    @Test fun `feedback inserts a new rating, updates a changed one and deletes a cleared one`() = runTest {
        coEvery { remote.insertFeedback(any(), any()) } returns Result.success(Unit)
        coEvery { remote.updateFeedback(any(), any()) } returns Result.success(Unit)
        coEvery { remote.deleteFeedback(any()) } returns Result.success(Unit)

        repository.setFeedback("m1", null, ChatFeedback.POSITIVE)
        repository.setFeedback("m1", ChatFeedback.POSITIVE, ChatFeedback.NEGATIVE)
        repository.setFeedback("m1", ChatFeedback.NEGATIVE, null)
        repository.setFeedback("m1", null, null)

        coVerify(exactly = 1) { remote.insertFeedback("m1", ChatFeedback.POSITIVE) }
        coVerify(exactly = 1) { remote.updateFeedback("m1", ChatFeedback.NEGATIVE) }
        coVerify(exactly = 1) { remote.deleteFeedback("m1") }
    }
}
