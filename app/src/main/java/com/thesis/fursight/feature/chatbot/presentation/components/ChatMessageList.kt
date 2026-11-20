package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.ui.theme.rememberAmbientMotionEnabled
import com.thesis.fursight.feature.chatbot.domain.model.ChatFeedback
import com.thesis.fursight.feature.chatbot.domain.model.FeedbackReason
import com.thesis.fursight.feature.chatbot.domain.model.ChatMessage
import com.thesis.fursight.feature.chatbot.domain.model.ChatRole
import com.thesis.fursight.feature.chatbot.presentation.state.NearbyVetSearch

@Composable
internal fun ChatMessageList(
    listState: LazyListState,
    pets: List<Pet>,
    selectedPetIds: Set<String>,
    messages: List<ChatMessage>,
    isAiLoading: Boolean,
    showSuggestedPrompts: Boolean,
    onSuggestedPrompt: (String) -> Unit,
    onFeedback: (ChatMessage, ChatFeedback) -> Unit,
    onFeedbackReason: (ChatMessage, FeedbackReason) -> Unit = { _, _ -> },
    onCopied: () -> Unit,
    modifier: Modifier = Modifier,
    nearbyVetSearch: NearbyVetSearch? = null,
    onFindNearbyVets: (() -> Unit)? = null
) {
    val selectedPets = pets.filter { it.id in selectedPetIds }
    val motionEnabled = rememberAmbientMotionEnabled()
    val clipboardManager = LocalClipboardManager.current

    if (messages.isEmpty() && !isAiLoading && nearbyVetSearch == null) {
        Column(
            modifier = modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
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
                    when (selectedPets.size) {
                        0 -> "Ask a general question about dog or cat care."
                        1 -> "Ask about ${selectedPets.first().name}'s care or recent health logs."
                        else -> "Ask about your selected pets and their recent health logs."
                    },
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            AnimatedVisibility(
                visible = showSuggestedPrompts,
                enter = fadeIn(tween(if (motionEnabled) 180 else 0)) +
                    expandVertically(tween(if (motionEnabled) 220 else 0)),
                exit = fadeOut(tween(if (motionEnabled) 110 else 0)) +
                    shrinkVertically(tween(if (motionEnabled) 160 else 0))
            ) {
                SuggestedQuestions(selectedPets = selectedPets, onChoose = onSuggestedPrompt)
            }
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
            Column {
                ChatBubble(message = message)
                if (message.role == ChatRole.AI) {
                    ReplySourceLine(message.sourceCitation)
                    AiFeedbackRow(
                        feedback = message.feedback,
                        messageText = message.text,
                        canRate = message.id != null,
                        onFeedback = { feedback -> onFeedback(message, feedback) },
                        reason = message.feedbackReason,
                        onReason = { reason -> onFeedbackReason(message, reason) },
                        onCopy = { text ->
                            clipboardManager.setText(AnnotatedString(text))
                            onCopied()
                        },
                    )
                }
            }
            if (index == messages.lastIndex && message.role == ChatRole.AI && nearbyVetSearch == null) {
                CompactSafetyNotice(
                    petNames = message.contextPetIds.mapNotNull { id -> pets.firstOrNull { it.id == id }?.name }
                )
            }
        }

        if (nearbyVetSearch != null) {
            item(key = "nearby_vet_search") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    ChatBubble(ChatMessage(role = ChatRole.USER, text = nearbyVetSearch.request))
                    NearbyVetSearchCard(
                        result = nearbyVetSearch.result,
                        onFindNearbyVets = onFindNearbyVets,
                        modifier = Modifier.padding(start = 44.dp)
                    )
                }
            }
        } else if (isAiLoading) {
            item {
                TypingBubble()
            }
        }
    }
}
