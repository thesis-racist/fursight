package com.thesis.fursight.feature.chatbot.presentation.components

import com.thesis.fursight.feature.chatbot.presentation.components.shouldShowChatbotSkeleton
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatbotLoadingStateTest {

    @Test
    fun `should show skeleton while history loading and no conversations`() {
        assertTrue(
            shouldShowChatbotSkeleton(
                isHistoryLoading = true,
                hasConversations = false,
                isProfileOpen = false,
            ),
        )
    }

    @Test
    fun `should show skeleton while any history loading and no conversations`() {
        assertTrue(
            shouldShowChatbotSkeleton(
                isHistoryLoading = true,
                hasConversations = false,
                isProfileOpen = false,
            ),
        )
    }

    @Test
    fun `should hide skeleton when all history loads finished`() {
        assertFalse(
            shouldShowChatbotSkeleton(
                isHistoryLoading = false,
                hasConversations = false,
                isProfileOpen = false,
            ),
        )
    }

    @Test
    fun `should hide skeleton when conversations are present`() {
        assertFalse(
            shouldShowChatbotSkeleton(
                isHistoryLoading = true,
                hasConversations = true,
                isProfileOpen = false,
            ),
        )
    }

    @Test
    fun `should hide skeleton when profile is open`() {
        assertFalse(
            shouldShowChatbotSkeleton(
                isHistoryLoading = true,
                hasConversations = false,
                isProfileOpen = true,
            ),
        )
    }

    @Test
    fun `should hide skeleton when history loads finished empty`() {
        assertFalse(
            shouldShowChatbotSkeleton(
                isHistoryLoading = false,
                hasConversations = false,
                isProfileOpen = false,
            ),
        )
    }

    @Test
    fun `should abandon skeleton when load timeout elapses`() {
        assertFalse(
            shouldShowChatbotSkeleton(
                isHistoryLoading = true,
                hasConversations = false,
                isProfileOpen = false,
                isLoadTimedOut = true,
            ),
        )
    }

    @Test
    fun `should keep skeleton before timeout elapses`() {
        assertTrue(
            shouldShowChatbotSkeleton(
                isHistoryLoading = true,
                hasConversations = false,
                isProfileOpen = false,
                isLoadTimedOut = false,
            ),
        )
    }

    @Test
    fun `should hide skeleton when pets are selected even if history loading`() {
        assertFalse(
            shouldShowChatbotSkeleton(
                isHistoryLoading = true,
                hasConversations = false,
                isProfileOpen = false,
                hasSelectedPets = true,
            ),
        )
    }

    @Test
    fun `should hide skeleton when pets selected and history finished`() {
        assertFalse(
            shouldShowChatbotSkeleton(
                isHistoryLoading = false,
                hasConversations = false,
                isProfileOpen = false,
                hasSelectedPets = true,
            ),
        )
    }

    @Test
    fun `should hide skeleton on settled empty refresh even while reloading`() {
        assertFalse(
            shouldShowChatbotSkeleton(
                isHistoryLoading = true,
                hasConversations = false,
                isProfileOpen = false,
                hasLoadedHistory = true,
            ),
        )
    }

}