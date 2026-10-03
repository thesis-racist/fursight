package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.chatbot.domain.model.ChatMessage

@Composable
internal fun ChatMessageList(
    listState: LazyListState,
    pets: List<Pet>,
    selectedPetIds: Set<String>,
    messages: List<ChatMessage>,
    isAiLoading: Boolean,
    modifier: Modifier = Modifier
) {
    val selectedPet = pets.firstOrNull { it.id in selectedPetIds }

    if (messages.isEmpty() && !isAiLoading) {
        androidx.compose.foundation.layout.Column(
            modifier = modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            Text(
                "What would you like to know?",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                selectedPet?.let { "Ask about ${it.name}'s care, health logs, or vaccines." }
                    ?: "Ask about your pets' care, health logs, or vaccines.",
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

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
        itemsIndexed(messages, key = { index, message -> message.id ?: "message_$index" }) { index, message ->
            ChatBubble(message = message)
            if (index == messages.lastIndex && message.role == com.thesis.fursight.feature.chatbot.domain.model.ChatRole.AI) {
                CompactSafetyNotice()
            }
        }

        if (isAiLoading) {
            item {
                TypingBubble()
            }
        }
    }
}
