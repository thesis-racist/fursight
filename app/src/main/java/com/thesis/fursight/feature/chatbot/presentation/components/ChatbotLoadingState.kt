package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.runtime.Composable

internal fun shouldShowChatbotSkeleton(
    isHistoryLoading: Boolean,
    hasConversations: Boolean,
    isProfileOpen: Boolean,
    hasSelectedPets: Boolean = false,
    isLoadTimedOut: Boolean = false,
): Boolean {
    if (isProfileOpen) return false
    if (isLoadTimedOut) return false
    if (hasConversations) return false
    if (hasSelectedPets) return false
    return isHistoryLoading
}