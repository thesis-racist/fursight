package com.thesis.fursight.feature.chatbot.presentation.viewmodel

import com.thesis.fursight.core.domain.AI_SUGGESTIONS_DEFAULT_ENABLED
import com.thesis.fursight.core.domain.AiSuggestionsProvider
import com.thesis.fursight.core.domain.PetCareContextProvider
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.Pet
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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

    private val suggestionsFlow = MutableStateFlow(AI_SUGGESTIONS_DEFAULT_ENABLED)
    private val suggestionsProvider = object : AiSuggestionsProvider {
        override val enabled: Flow<Boolean> = suggestionsFlow
        override suspend fun setEnabled(enabled: Boolean) {
            suggestionsFlow.value = enabled
        }
    }

    init {
        coEvery { repository.getConversations() } returns Result.success(emptyList())
    }

    private fun viewModel() = ChatbotViewModel(contextProvider, repository, suggestionsProvider)

    @Test fun `blank message is ignored`() = runTest {
        val viewModel = viewModel()
        viewModel.sendMessage(emptySet(), "   ")
        advanceUntilIdle()
        assertEquals(emptyList<ChatMessage>(), viewModel.messages.value)
        coVerify(exactly = 0) { repository.sendMessage(any(), any(), any()) }
    }

    @Test fun `selected pets are sent and answer appears`() = runTest {
        coEvery {
            repository.sendMessage(listOf("pet-1"), "Help", null)
        } returns Result.success(ChatReply("Advice", "chat-1", true))
        val viewModel = viewModel()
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
        val viewModel = viewModel()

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
        val viewModel = viewModel()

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
        val viewModel = viewModel()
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
        val viewModel = viewModel()
        var selectedIds: List<String>? = null
        viewModel.openConversation("conversation-1") { selectedIds = it }
        advanceUntilIdle()
        assertEquals(saved, viewModel.messages.value)
        assertEquals(listOf("pet-1"), selectedIds)
        assertEquals("conversation-1", viewModel.activeConversationId.value)
    }

    @Test fun `suggestions are enabled by default`() = runTest {
        val viewModel = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.suggestionsEnabled.collect()
        }
        advanceUntilIdle()

        assertTrue(viewModel.suggestionsEnabled.value)
    }

    @Test fun `disabling suggestions persists through the provider`() = runTest {
        val viewModel = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.suggestionsEnabled.collect()
        }
        advanceUntilIdle()

        viewModel.setSuggestionsEnabled(false)
        advanceUntilIdle()

        assertFalse(viewModel.suggestionsEnabled.value)
        assertFalse(suggestionsFlow.value)
    }

    @Test fun `enabling suggestions persists through the provider`() = runTest {
        suggestionsFlow.value = false
        val viewModel = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.suggestionsEnabled.collect()
        }
        advanceUntilIdle()

        viewModel.setSuggestionsEnabled(true)
        advanceUntilIdle()

        assertTrue(viewModel.suggestionsEnabled.value)
        assertTrue(suggestionsFlow.value)
    }
}
