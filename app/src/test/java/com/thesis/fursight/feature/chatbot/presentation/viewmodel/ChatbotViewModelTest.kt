package com.thesis.fursight.feature.chatbot.presentation.viewmodel

import com.thesis.fursight.core.domain.PetCareContextProvider
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.chatbot.domain.model.ChatConversation
import com.thesis.fursight.feature.chatbot.domain.model.ChatFeedback
import com.thesis.fursight.feature.chatbot.domain.model.ChatMessage
import com.thesis.fursight.feature.chatbot.domain.model.ChatReply
import com.thesis.fursight.feature.chatbot.domain.model.ChatRole
import com.thesis.fursight.feature.chatbot.domain.repository.PhiRepository
import com.thesis.fursight.test.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatbotViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val contextProvider = object : PetCareContextProvider {
        override val pets = MutableStateFlow<List<Pet>>(emptyList())
        override val selectedPetId = MutableStateFlow<String?>(null)
        override val lastActivePetId = MutableStateFlow<String?>(null)
        override val logs = MutableStateFlow<List<LogEntry>>(emptyList())
    }
    private val repository = mockk<PhiRepository>()

    init {
        coEvery { repository.getConversations() } returns Result.success(emptyList())
    }

    @Test fun `blank message is ignored`() = runTest {
        val viewModel = ChatbotViewModel(contextProvider, repository)
        viewModel.sendMessage(emptySet(), "   ")
        advanceUntilIdle()
        assertEquals(emptyList<ChatMessage>(), viewModel.messages.value)
        coVerify(exactly = 0) { repository.sendMessage(any(), any(), any()) }
    }

    @Test fun `selected pets are sent and answer appears`() = runTest {
        coEvery {
            repository.sendMessage(listOf("pet-1"), "Help", null)
        } returns Result.success(ChatReply("Advice", "chat-1", true))
        val viewModel = ChatbotViewModel(contextProvider, repository)
        viewModel.sendMessage(setOf("pet-1"), " Help ")
        advanceUntilIdle()
        assertEquals(listOf(ChatRole.USER, ChatRole.AI), viewModel.messages.value.map { it.role })
        assertEquals("Help", viewModel.messages.value.first().text)
        assertEquals("Advice", viewModel.messages.value.last().text)
        assertEquals("chat-1", viewModel.activeConversationId.value)
        assertFalse(viewModel.isLoading.value)
        coVerify(exactly = 1) { repository.sendMessage(listOf("pet-1"), "Help", null) }
    }

    @Test fun `question appears while AI response is pending`() = runTest {
        val pendingReply = CompletableDeferred<Result<ChatReply>>()
        coEvery {
            repository.sendMessage(emptyList(), "Question", null)
        } coAnswers { pendingReply.await() }
        val viewModel = ChatbotViewModel(contextProvider, repository)

        viewModel.sendMessage(emptySet(), "Question")
        runCurrent()

        assertTrue(viewModel.isLoading.value)
        assertEquals(listOf(ChatRole.USER), viewModel.messages.value.map { it.role })
        pendingReply.complete(Result.success(ChatReply("Answer", null, false)))
        advanceUntilIdle()
        assertEquals(listOf(ChatRole.USER, ChatRole.AI), viewModel.messages.value.map { it.role })
    }

    @Test fun `follow-up uses saved conversation for continuity`() = runTest {
        coEvery { repository.sendMessage(emptyList(), "First", null) } returns
            Result.success(ChatReply("First answer", "chat-1", true))
        coEvery { repository.sendMessage(emptyList(), "Follow-up", "chat-1") } returns
            Result.success(ChatReply("Second answer", "chat-1", true))
        val viewModel = ChatbotViewModel(contextProvider, repository)

        viewModel.sendMessage(emptySet(), "First")
        advanceUntilIdle()
        viewModel.sendMessage(emptySet(), "Follow-up")
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.sendMessage(emptyList(), "Follow-up", "chat-1") }
    }

    @Test fun `failed request keeps conversation unchanged and reports error`() = runTest {
        coEvery {
            repository.sendMessage(emptyList(), "Question", null)
        } returns Result.failure(IllegalStateException("Offline"))
        val viewModel = ChatbotViewModel(contextProvider, repository)
        viewModel.sendMessage(emptySet(), "Question")
        advanceUntilIdle()
        assertEquals(emptyList<ChatMessage>(), viewModel.messages.value)
        assertEquals("FurSight AI couldn't complete that request. Please try again.", viewModel.errorMessage.value)
        assertNull(viewModel.activeConversationId.value)
        assertFalse(viewModel.isLoading.value)
    }

    @Test fun `saved conversation restores its messages and pet context`() = runTest {
        val saved = listOf(
            ChatMessage(role = ChatRole.USER, text = "How is Bella?", contextPetIds = listOf("pet-1")),
            ChatMessage(role = ChatRole.AI, text = "Review her recent notes.")
        )
        coEvery { repository.getMessages("conversation-1") } returns Result.success(saved)
        val viewModel = ChatbotViewModel(contextProvider, repository)
        var selectedIds: List<String>? = null
        viewModel.openConversation("conversation-1") { selectedIds = it }
        advanceUntilIdle()
        assertEquals(saved, viewModel.messages.value)
        assertEquals(listOf("pet-1"), selectedIds)
        assertEquals("conversation-1", viewModel.activeConversationId.value)
    }

    @Test fun `clear chat resets messages, history, and active conversation for logout`() = runTest {
        coEvery {
            repository.sendMessage(listOf("pet-1"), "Help", null)
        } returns Result.success(ChatReply("Advice", "chat-1", true))
        coEvery { repository.getConversations() } returns Result.success(
            listOf(ChatConversation("chat-1", "Help", "2026-01-01T00:00:00Z"))
        )
        val viewModel = ChatbotViewModel(contextProvider, repository)
        viewModel.sendMessage(setOf("pet-1"), "Help")
        advanceUntilIdle()
        viewModel.refreshHistory()
        advanceUntilIdle()
        assertEquals(listOf(ChatRole.USER, ChatRole.AI), viewModel.messages.value.map { it.role })
        assertEquals(1, viewModel.conversations.value.size)

        viewModel.clearChat()
        advanceUntilIdle()

        assertEquals(emptyList<ChatMessage>(), viewModel.messages.value)
        assertEquals(emptyList<ChatConversation>(), viewModel.conversations.value)
        assertNull(viewModel.activeConversationId.value)
        assertNull(viewModel.errorMessage.value)
        assertFalse(viewModel.isLoading.value)
        assertFalse(viewModel.isHistoryLoading.value)
        assertFalse(viewModel.hasLoadedHistory.value)
    }

    @Test fun `refresh history latches loaded state`() = runTest {
        val viewModel = ChatbotViewModel(contextProvider, repository)

        assertFalse(viewModel.hasLoadedHistory.value)

        viewModel.refreshHistory()
        advanceUntilIdle()

        assertFalse(viewModel.isHistoryLoading.value)
        assertTrue(viewModel.hasLoadedHistory.value)
    }

    @Test fun `clear chat cancels an in-flight reply so it cannot leak into the next session`() = runTest {
        val pendingReply = CompletableDeferred<Result<ChatReply>>()
        coEvery {
            repository.sendMessage(emptyList(), "Question", null)
        } coAnswers { pendingReply.await() }
        val viewModel = ChatbotViewModel(contextProvider, repository)
        viewModel.sendMessage(emptySet(), "Question")
        runCurrent()
        assertTrue(viewModel.isLoading.value)

        viewModel.clearChat()
        advanceUntilIdle()
        pendingReply.complete(Result.success(ChatReply("Answer", "chat-1", true)))
        advanceUntilIdle()

        assertEquals(emptyList<ChatMessage>(), viewModel.messages.value)
        assertNull(viewModel.activeConversationId.value)
        assertFalse(viewModel.isLoading.value)
    }

    @Test fun `feedback toggles on an AI answer and clears on repeat`() = runTest {
        val saved = listOf(
            ChatMessage(role = ChatRole.USER, text = "How is Bella?"),
            ChatMessage(role = ChatRole.AI, text = "Review her notes.", id = "ai-1"),
        )
        coEvery { repository.getMessages("conversation-1") } returns Result.success(saved)
        val viewModel = ChatbotViewModel(contextProvider, repository)
        viewModel.openConversation("conversation-1") { }
        advanceUntilIdle()

        viewModel.toggleFeedback(viewModel.messages.value.last(), ChatFeedback.POSITIVE)
        assertEquals(ChatFeedback.POSITIVE, viewModel.messages.value.last().feedback)

        viewModel.toggleFeedback(viewModel.messages.value.last(), ChatFeedback.POSITIVE)
        assertNull(viewModel.messages.value.last().feedback)
    }

    @Test fun `feedback flips and matches id-less answers`() = runTest {
        coEvery {
            repository.sendMessage(emptyList(), "Question", null)
        } returns Result.success(ChatReply("Advice", "chat-1", true))
        val viewModel = ChatbotViewModel(contextProvider, repository)
        viewModel.sendMessage(emptySet(), "Question")
        advanceUntilIdle()

        viewModel.toggleFeedback(viewModel.messages.value.last(), ChatFeedback.POSITIVE)
        assertEquals(ChatFeedback.POSITIVE, viewModel.messages.value.last().feedback)

        viewModel.toggleFeedback(viewModel.messages.value.last(), ChatFeedback.NEGATIVE)
        assertEquals(ChatFeedback.NEGATIVE, viewModel.messages.value.last().feedback)
    }

    @Test fun `feedback ignores user messages`() = runTest {
        val saved = listOf(
            ChatMessage(role = ChatRole.USER, text = "How is Bella?"),
            ChatMessage(role = ChatRole.AI, text = "Review her notes.", id = "ai-1"),
        )
        coEvery { repository.getMessages("conversation-1") } returns Result.success(saved)
        val viewModel = ChatbotViewModel(contextProvider, repository)
        viewModel.openConversation("conversation-1") { }
        advanceUntilIdle()

        viewModel.toggleFeedback(viewModel.messages.value.first(), ChatFeedback.POSITIVE)
        assertNull(viewModel.messages.value.first().feedback)
        assertNull(viewModel.messages.value.last().feedback)
    }
}
