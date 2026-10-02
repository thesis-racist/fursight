package com.thesis.fursight.feature.chatbot.data.repository

import com.thesis.fursight.feature.chatbot.data.remote.PhiRemoteDataSource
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
        val expected = ChatReply("Please monitor Bella and call a vet if it worsens.", "chat-1", true)
        coEvery {
            remote.sendMessage(listOf("bella"), "What should I do?", "chat-1", true)
        } returns Result.success(expected)

        val reply = repository.sendMessage(
            listOf("bella", "bella"),
            "What should I do?",
            "chat-1"
        ).getOrThrow()

        assertEquals(expected, reply)
        coVerify(exactly = 1) {
            remote.sendMessage(listOf("bella"), "What should I do?", "chat-1", true)
        }
    }
}
