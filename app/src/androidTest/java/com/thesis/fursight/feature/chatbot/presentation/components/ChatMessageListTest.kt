package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thesis.fursight.core.ui.theme.AppTheme
import com.thesis.fursight.feature.chatbot.domain.model.ChatFeedback
import com.thesis.fursight.feature.chatbot.domain.model.ChatMessage
import com.thesis.fursight.feature.chatbot.domain.model.ChatRole
import com.thesis.fursight.feature.chatbot.presentation.state.NearbyVetClinic
import com.thesis.fursight.feature.chatbot.presentation.state.NearbyVetLookupResult
import com.thesis.fursight.feature.chatbot.presentation.state.NearbyVetSearch
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ChatMessageListTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun setContent(
        showSuggestions: Boolean,
        messages: List<ChatMessage> = emptyList(),
        nearbyVetSearch: NearbyVetSearch? = null,
        onFindNearbyVets: (() -> Unit)? = null
    ) {
        composeRule.setContent {
            AppTheme {
                ChatMessageList(
                    listState = rememberLazyListState(),
                    pets = emptyList(),
                    selectedPetIds = emptySet(),
                    messages = messages,
                    isAiLoading = false,
                    showSuggestedPrompts = showSuggestions,
                    onSuggestedPrompt = { },
                    onFeedback = { _, _ -> },
                    onCopied = { },
                    nearbyVetSearch = nearbyVetSearch,
                    onFindNearbyVets = onFindNearbyVets
                )
            }
        }
    }

    @Test
    fun test_suggested_prompts_are_shown_when_enabled() {
        setContent(showSuggestions = true)

        composeRule.onNodeWithText(suggestedQuestions(emptyList()).first())
            .assertIsDisplayed()
    }

    @Test
    fun test_suggested_prompts_are_hidden_when_disabled() {
        setContent(showSuggestions = false)

        suggestedQuestions(emptyList()).forEach { question ->
            composeRule.onNodeWithText(question).assertDoesNotExist()
        }
    }

    @Test
    fun test_health_disclaimer_has_its_own_text_below_the_answer() {
        val disclaimer = "This is a general information, not a diagnosis"
        val answer = "Offer fresh water and keep a record of her appetite."
        setContent(
            showSuggestions = false,
            messages = listOf(
                ChatMessage(
                    role = ChatRole.AI,
                    text = "$answer\n\n$disclaimer",
                    id = "ai-1",
                    sourceCitation = "Merck/Merial Manual for Pet Health, p. 312"
                )
            )
        )

        composeRule.onNodeWithText(answer).assertIsDisplayed()
        composeRule.onNodeWithTag("ai_reply_disclaimer").assertTextEquals(disclaimer).assertIsDisplayed()
        composeRule.onNodeWithTag("ai_reply_source").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_copy").assertIsDisplayed()
        composeRule.onNodeWithText("$answer\n\n$disclaimer").assertDoesNotExist()
    }

    @Test
    fun test_nearby_clinic_lookup_shows_real_result_and_map_action() {
        var mapOpens = 0
        val request = "Find a vet near me"
        setContent(
            showSuggestions = false,
            nearbyVetSearch = NearbyVetSearch(
                request = request,
                result = NearbyVetLookupResult.Success(
                    clinics = listOf(NearbyVetClinic(name = "Hilltop Animal Clinic", distanceMeters = 450)),
                    radiusMeters = 20_000
                )
            ),
            onFindNearbyVets = { mapOpens++ }
        )

        composeRule.onNodeWithText(request).assertIsDisplayed()
        composeRule.onNodeWithText("Hilltop Animal Clinic").assertIsDisplayed()
        composeRule.onNodeWithText("450 m").assertIsDisplayed()
        composeRule.onNodeWithText("View on map").performClick()

        assertEquals(1, mapOpens)
        composeRule.onNodeWithTag("ai_reply_disclaimer").assertDoesNotExist()
    }

    @Test
    fun test_feedback_buttons_show_for_ai_and_report_taps() {
        val messages = listOf(
            ChatMessage(role = ChatRole.USER, text = "Hello"),
            ChatMessage(role = ChatRole.AI, text = "Hi there", id = "ai-1"),
        )
        var tapped: Pair<ChatMessage, ChatFeedback>? = null
        var copiedCount = 0
        composeRule.setContent {
            AppTheme {
                ChatMessageList(
                    listState = rememberLazyListState(),
                    pets = emptyList(),
                    selectedPetIds = emptySet(),
                    messages = messages,
                    isAiLoading = false,
                    showSuggestedPrompts = false,
                    onSuggestedPrompt = { },
                    onFeedback = { message, feedback -> tapped = message to feedback },
                    onCopied = { copiedCount += 1 },
                )
            }
        }

        composeRule.onNodeWithTag("ai_feedback_positive").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_feedback_negative").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_copy").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Mark response helpful").performClick()

        assertEquals(messages.last() to ChatFeedback.POSITIVE, tapped)
        assertEquals(0, copiedCount)

        composeRule.onNodeWithContentDescription("Copy response").performClick()

        assertEquals(1, copiedCount)
    }

    @Test
    fun test_source_line_shows_only_under_a_reply_that_has_one() {
        val citation = "Merck/Merial Manual for Pet Health - Digestive Disorders of Dogs, p. 312"
        composeRule.setContent {
            AppTheme {
                ChatMessageList(
                    listState = rememberLazyListState(),
                    pets = emptyList(),
                    selectedPetIds = emptySet(),
                    messages = listOf(
                        ChatMessage(role = ChatRole.USER, text = "Why is my dog vomiting?"),
                        ChatMessage(
                            role = ChatRole.AI,
                            text = "Vomiting has many causes.",
                            id = "ai-1",
                            sourceCitation = citation
                        ),
                        ChatMessage(role = ChatRole.USER, text = "Thanks"),
                        ChatMessage(role = ChatRole.AI, text = "You're welcome.", id = "ai-2"),
                    ),
                    isAiLoading = false,
                    showSuggestedPrompts = false,
                    onSuggestedPrompt = { },
                    onFeedback = { _, _ -> },
                    onCopied = { },
                )
            }
        }

        composeRule.onNodeWithText("Source: $citation").assertIsDisplayed()
        assertEquals(1, composeRule.onAllNodesWithTag("ai_reply_source").fetchSemanticsNodes().size)
    }

    @Test
    fun test_copy_button_reports_ai_text() {
        var copied: String? = null
        composeRule.setContent {
            AppTheme {
                AiFeedbackRow(
                    feedback = null,
                    messageText = "Hi there",
                    onFeedback = { },
                    onCopy = { copied = it },
                )
            }
        }

        composeRule.onNodeWithTag("ai_copy").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Copy response").performClick()

        assertEquals("Hi there", copied)
    }
}
