package com.thesis.fursight.feature.chatbot.presentation.viewmodel

import com.thesis.fursight.core.domain.PetCareContextProvider
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.chatbot.domain.model.ChatConversation
import com.thesis.fursight.feature.chatbot.domain.model.ChatFeedback
import com.thesis.fursight.feature.chatbot.domain.model.FeedbackReason
import com.thesis.fursight.feature.chatbot.domain.model.ChatMessage
import com.thesis.fursight.feature.chatbot.domain.model.ChatReply
import com.thesis.fursight.feature.chatbot.domain.model.ChatRole
import com.thesis.fursight.feature.chatbot.domain.model.ChatServiceException
import com.thesis.fursight.feature.chatbot.domain.repository.PhiRepository
import com.thesis.fursight.feature.chatbot.presentation.state.NearbyVetClinic
import com.thesis.fursight.feature.chatbot.presentation.state.NearbyVetLookupResult
import com.thesis.fursight.feature.chatbot.presentation.state.NearbyVetSearch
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
import java.net.SocketTimeoutException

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
        coVerify(exactly = 0) { repository.sendMessage(any(), any(), any(), any()) }
    }

    @Test fun `clinic lookup has a transient result separate from model chat history`() = runTest {
        val viewModel = ChatbotViewModel(contextProvider, repository)
        val pending = CompletableDeferred<NearbyVetLookupResult>()
        val question = "Where is the nearest vet?"
        val nearby = NearbyVetLookupResult.Success(listOf(NearbyVetClinic("Sample Clinic", 900)), 20_000)

        assertTrue(viewModel.findNearbyVets(question) { pending.await() })
        assertEquals(NearbyVetSearch(question), viewModel.nearbyVetSearch.value)
        assertTrue(viewModel.isLoading.value)
        pending.complete(nearby)
        advanceUntilIdle()

        assertEquals(NearbyVetSearch(question, nearby), viewModel.nearbyVetSearch.value)
        assertFalse(viewModel.isLoading.value)
        assertTrue(viewModel.messages.value.isEmpty())
        assertNull(viewModel.activeConversationId.value)
        coVerify(exactly = 0) { repository.sendMessage(any(), any(), any(), any()) }
        viewModel.newChat()
        assertNull(viewModel.nearbyVetSearch.value)
    }

    @Test fun `sign out clears an in-flight vet lookup`() = runTest {
        val viewModel = ChatbotViewModel(contextProvider, repository)
        val pending = CompletableDeferred<NearbyVetLookupResult>()
        assertTrue(viewModel.findNearbyVets("Nearest vet") { pending.await() })
        runCurrent()
        viewModel.clearChat()
        pending.complete(NearbyVetLookupResult.PermissionRequired)
        advanceUntilIdle()
        assertNull(viewModel.nearbyVetSearch.value)
        assertFalse(viewModel.isLoading.value)
    }

    @Test fun `selected pets are sent and answer appears`() = runTest {
        coEvery {
            repository.sendMessage(listOf("pet-1"), "Help", null, any())
        } returns Result.success(ChatReply("Advice", "chat-1", true))
        val viewModel = ChatbotViewModel(contextProvider, repository)
        viewModel.sendMessage(setOf("pet-1"), " Help ")
        advanceUntilIdle()
        assertEquals(listOf(ChatRole.USER, ChatRole.AI), viewModel.messages.value.map { it.role })
        assertEquals("Help", viewModel.messages.value.first().text)
        assertEquals("Advice", viewModel.messages.value.last().text)
        assertEquals("chat-1", viewModel.activeConversationId.value)
        assertFalse(viewModel.isLoading.value)
        coVerify(exactly = 1) { repository.sendMessage(listOf("pet-1"), "Help", null, any()) }
    }

    @Test fun `a reply keeps its knowledge-base source and a plain reply has none`() = runTest {
        coEvery { repository.sendMessage(emptyList(), "Why is my dog vomiting?", null, any()) } returns
            Result.success(
                ChatReply(
                    text = "Vomiting has many causes.",
                    conversationId = "chat-1",
                    historySaved = true,
                    sourceCitation = "Merck/Merial Manual for Pet Health - Digestive Disorders of Dogs, p. 312"
                )
            )
        coEvery { repository.sendMessage(emptyList(), "Thanks", "chat-1", any()) } returns
            Result.success(ChatReply("You're welcome.", "chat-1", true))
        val viewModel = ChatbotViewModel(contextProvider, repository)

        viewModel.sendMessage(emptySet(), "Why is my dog vomiting?")
        advanceUntilIdle()
        viewModel.sendMessage(emptySet(), "Thanks")
        advanceUntilIdle()

        val replies = viewModel.messages.value.filter { it.role == ChatRole.AI }
        assertEquals(
            "Merck/Merial Manual for Pet Health - Digestive Disorders of Dogs, p. 312",
            replies.first().sourceCitation
        )
        assertNull(replies.last().sourceCitation)
        assertNull(viewModel.messages.value.first().sourceCitation)
    }

    @Test fun `question appears while AI response is pending`() = runTest {
        val pendingReply = CompletableDeferred<Result<ChatReply>>()
        coEvery {
            repository.sendMessage(emptyList(), "Question", null, any())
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
        coEvery { repository.sendMessage(emptyList(), "First", null, any()) } returns
            Result.success(ChatReply("First answer", "chat-1", true))
        coEvery { repository.sendMessage(emptyList(), "Follow-up", "chat-1", any()) } returns
            Result.success(ChatReply("Second answer", "chat-1", true))
        val viewModel = ChatbotViewModel(contextProvider, repository)

        viewModel.sendMessage(emptySet(), "First")
        advanceUntilIdle()
        viewModel.sendMessage(emptySet(), "Follow-up")
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.sendMessage(emptyList(), "Follow-up", "chat-1", any()) }
    }

    @Test fun `failed request keeps conversation unchanged and reports error`() = runTest {
        coEvery {
            repository.sendMessage(emptyList(), "Question", null, any())
        } returns Result.failure(IllegalStateException("Offline"))
        val viewModel = ChatbotViewModel(contextProvider, repository)
        viewModel.sendMessage(emptySet(), "Question")
        advanceUntilIdle()
        assertEquals(emptyList<ChatMessage>(), viewModel.messages.value)
        assertEquals("FurSight AI couldn't complete that request. Please try again.", viewModel.sendFailure.value?.message)
        assertEquals("Question", viewModel.sendFailure.value?.draft)
        assertNull(viewModel.activeConversationId.value)
        assertFalse(viewModel.isLoading.value)
    }

    @Test fun `a timed out send reuses the same exchange ID on retry`() = runTest {
        val requestIds = mutableListOf<String>()
        coEvery {
            repository.sendMessage(listOf("pet-1"), "Question", null, capture(requestIds))
        } returnsMany listOf(
            Result.failure(SocketTimeoutException()),
            Result.success(ChatReply("Answer", null, false))
        )
        val viewModel = ChatbotViewModel(contextProvider, repository)

        viewModel.sendMessage(setOf("pet-1"), "Question")
        advanceUntilIdle()
        assertEquals("FurSight AI took too long to reply.", viewModel.sendFailure.value?.message)
        assertTrue(viewModel.sendFailure.value?.canRetry == true)

        viewModel.sendMessage(setOf("pet-1"), " Question ")
        advanceUntilIdle()

        assertEquals(2, requestIds.size)
        assertEquals(1, requestIds.distinct().size)
        assertEquals(listOf("Question", "Answer"), viewModel.messages.value.map { it.text })
        assertNull(viewModel.sendFailure.value)
    }

    @Test fun `changing the pet or opening a new chat starts a new exchange`() = runTest {
        val requestIds = mutableListOf<String>()
        coEvery {
            repository.sendMessage(any(), "Question", null, capture(requestIds))
        } returns Result.failure(SocketTimeoutException())
        val viewModel = ChatbotViewModel(contextProvider, repository)

        viewModel.sendMessage(setOf("pet-1"), "Question")
        advanceUntilIdle()
        viewModel.sendMessage(setOf("pet-2"), "Question")
        advanceUntilIdle()
        viewModel.newChat()
        viewModel.sendMessage(setOf("pet-2"), "Question")
        advanceUntilIdle()

        assertEquals(3, requestIds.distinct().size)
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
            repository.sendMessage(listOf("pet-1"), "Help", null, any())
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
    }

    @Test fun `clear chat cancels an in-flight reply so it cannot leak into the next session`() = runTest {
        val pendingReply = CompletableDeferred<Result<ChatReply>>()
        coEvery {
            repository.sendMessage(emptyList(), "Question", null, any())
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

    @Test fun `feedback is saved, removed on repeat and keeps the saved rating`() = runTest {
        val saved = listOf(
            ChatMessage(role = ChatRole.USER, text = "How is Bella?"),
            ChatMessage(role = ChatRole.AI, text = "Review her notes.", id = "ai-1"),
        )
        coEvery { repository.getMessages("conversation-1") } returns Result.success(saved)
        coEvery { repository.setFeedback(any(), any(), any()) } returns Result.success(Unit)
        val viewModel = ChatbotViewModel(contextProvider, repository)
        viewModel.openConversation("conversation-1") { }
        advanceUntilIdle()

        viewModel.toggleFeedback(viewModel.messages.value.last(), ChatFeedback.POSITIVE)
        assertEquals(ChatFeedback.POSITIVE, viewModel.messages.value.last().feedback)
        advanceUntilIdle()
        coVerify { repository.setFeedback("ai-1", null, ChatFeedback.POSITIVE) }

        viewModel.toggleFeedback(viewModel.messages.value.last(), ChatFeedback.POSITIVE)
        advanceUntilIdle()
        assertNull(viewModel.messages.value.last().feedback)
        coVerify { repository.setFeedback("ai-1", ChatFeedback.POSITIVE, null) }
    }

    @Test fun `a new reply carries its saved id so it can be rated and flipped`() = runTest {
        coEvery {
            repository.sendMessage(emptyList(), "Question", null, any())
        } returns Result.success(ChatReply("Advice", "chat-1", true, messageId = "ai-9"))
        coEvery { repository.setFeedback(any(), any(), any()) } returns Result.success(Unit)
        val viewModel = ChatbotViewModel(contextProvider, repository)
        viewModel.sendMessage(emptySet(), "Question")
        advanceUntilIdle()

        viewModel.toggleFeedback(viewModel.messages.value.last(), ChatFeedback.POSITIVE)
        advanceUntilIdle()
        viewModel.toggleFeedback(viewModel.messages.value.last(), ChatFeedback.NEGATIVE)
        advanceUntilIdle()

        assertEquals(ChatFeedback.NEGATIVE, viewModel.messages.value.last().feedback)
        coVerify { repository.setFeedback("ai-9", ChatFeedback.POSITIVE, ChatFeedback.NEGATIVE) }
    }

    @Test fun `a thumbs-down reason is saved, cleared on repeat and only for thumbs-down`() = runTest {
        val saved = listOf(ChatMessage(role = ChatRole.AI, text = "Advice", id = "ai-1", feedback = ChatFeedback.NEGATIVE))
        coEvery { repository.getMessages("conversation-1") } returns Result.success(saved)
        coEvery { repository.setFeedbackReason(any(), any()) } returns Result.success(Unit)
        coEvery { repository.setFeedback(any(), any(), any()) } returns Result.success(Unit)
        val viewModel = ChatbotViewModel(contextProvider, repository)
        viewModel.openConversation("conversation-1") { }
        advanceUntilIdle()

        viewModel.chooseFeedbackReason(viewModel.messages.value.last(), FeedbackReason.TOO_LONG)
        advanceUntilIdle()
        assertEquals(FeedbackReason.TOO_LONG, viewModel.messages.value.last().feedbackReason)
        coVerify { repository.setFeedbackReason("ai-1", FeedbackReason.TOO_LONG) }

        viewModel.chooseFeedbackReason(viewModel.messages.value.last(), FeedbackReason.TOO_LONG)
        advanceUntilIdle()
        assertNull(viewModel.messages.value.last().feedbackReason)
        coVerify { repository.setFeedbackReason("ai-1", null) }

        viewModel.chooseFeedbackReason(viewModel.messages.value.last(), FeedbackReason.INACCURATE)
        advanceUntilIdle()
        // Switching to a thumbs-up clears the reason.
        viewModel.toggleFeedback(viewModel.messages.value.last(), ChatFeedback.POSITIVE)
        advanceUntilIdle()
        assertEquals(ChatFeedback.POSITIVE, viewModel.messages.value.last().feedback)
        assertNull(viewModel.messages.value.last().feedbackReason)
    }

    @Test fun `a reason cannot be set without a thumbs-down`() = runTest {
        val saved = listOf(ChatMessage(role = ChatRole.AI, text = "Advice", id = "ai-1", feedback = ChatFeedback.POSITIVE))
        coEvery { repository.getMessages("conversation-1") } returns Result.success(saved)
        val viewModel = ChatbotViewModel(contextProvider, repository)
        viewModel.openConversation("conversation-1") { }
        advanceUntilIdle()

        viewModel.chooseFeedbackReason(viewModel.messages.value.last(), FeedbackReason.TOO_LONG)
        advanceUntilIdle()

        assertNull(viewModel.messages.value.last().feedbackReason)
        coVerify(exactly = 0) { repository.setFeedbackReason(any(), any()) }
    }

    @Test fun `a failed reason save restores the previous reason`() = runTest {
        val saved = listOf(ChatMessage(
            role = ChatRole.AI, text = "Advice", id = "ai-1",
            feedback = ChatFeedback.NEGATIVE, feedbackReason = FeedbackReason.NOT_HELPFUL
        ))
        coEvery { repository.getMessages("conversation-1") } returns Result.success(saved)
        coEvery { repository.setFeedbackReason(any(), any()) } returns Result.failure(IllegalStateException("offline"))
        val viewModel = ChatbotViewModel(contextProvider, repository)
        viewModel.openConversation("conversation-1") { }
        advanceUntilIdle()

        viewModel.chooseFeedbackReason(viewModel.messages.value.last(), FeedbackReason.INACCURATE)
        advanceUntilIdle()

        assertEquals(FeedbackReason.NOT_HELPFUL, viewModel.messages.value.last().feedbackReason)
        assertEquals("Could not save your feedback. Please try again.", viewModel.errorMessage.value)
    }

    @Test fun `a failed save restores the previous rating and explains`() = runTest {
        val saved = listOf(ChatMessage(role = ChatRole.AI, text = "Advice", id = "ai-1", feedback = ChatFeedback.POSITIVE))
        coEvery { repository.getMessages("conversation-1") } returns Result.success(saved)
        coEvery { repository.setFeedback(any(), any(), any()) } returns Result.failure(IllegalStateException("offline"))
        val viewModel = ChatbotViewModel(contextProvider, repository)
        viewModel.openConversation("conversation-1") { }
        advanceUntilIdle()

        viewModel.toggleFeedback(viewModel.messages.value.last(), ChatFeedback.NEGATIVE)
        advanceUntilIdle()

        assertEquals(ChatFeedback.POSITIVE, viewModel.messages.value.last().feedback)
        assertEquals("Could not save your feedback. Please try again.", viewModel.errorMessage.value)
    }

    @Test fun `an unsaved reply without an id cannot be rated`() = runTest {
        coEvery {
            repository.sendMessage(emptyList(), "Question", null, any())
        } returns Result.success(ChatReply("Advice", null, false))
        val viewModel = ChatbotViewModel(contextProvider, repository)
        viewModel.sendMessage(emptySet(), "Question")
        advanceUntilIdle()

        viewModel.toggleFeedback(viewModel.messages.value.last(), ChatFeedback.POSITIVE)
        advanceUntilIdle()

        assertNull(viewModel.messages.value.last().feedback)
        coVerify(exactly = 0) { repository.setFeedback(any(), any(), any()) }
    }

    @Test fun `an expired session gives a sign in message without an immediate retry action`() = runTest {
        coEvery {
            repository.sendMessage(emptyList(), "Question", null, any())
        } returns Result.failure(
            ChatServiceException("Your session expired. Please sign in again.")
        )
        val viewModel = ChatbotViewModel(contextProvider, repository)
        viewModel.sendMessage(emptySet(), "Question")
        advanceUntilIdle()

        assertEquals("Your session expired. Please sign in again.", viewModel.sendFailure.value?.message)
        assertFalse(viewModel.sendFailure.value?.canRetry == true)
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
