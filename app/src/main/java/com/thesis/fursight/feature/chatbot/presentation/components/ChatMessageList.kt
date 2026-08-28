package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.chatbot.domain.model.ChatMessage
import com.thesis.fursight.feature.chatbot.presentation.state.QuickScope

@Composable
internal fun ChatMessageList(
    listState: LazyListState,
    pets: List<Pet>,
    selectedPetIds: Set<String>,
    quickScope: QuickScope,
    messages: List<ChatMessage>,
    isAiLoading: Boolean,
    onScopeSelected: (QuickScope) -> Unit,
    onClearSelection: () -> Unit,
    onOpenPetPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedPets = pets.filter { it.id in selectedPetIds }

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = 14.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            PremiumFocusCard(
                pets = pets,
                selectedPetIds = selectedPetIds,
                quickScope = quickScope,
                onScopeSelected = onScopeSelected,
                onClear = onClearSelection,
                onOpenPicker = onOpenPetPicker
            )
        }

        if (messages.isEmpty()) {
            item {
                WelcomeCard(selectedPets = selectedPets)
            }
        }

        itemsIndexed(messages) { _, message ->
            ChatBubble(message = message)
        }

        if (isAiLoading) {
            item {
                TypingBubble()
            }
        }
    }
}