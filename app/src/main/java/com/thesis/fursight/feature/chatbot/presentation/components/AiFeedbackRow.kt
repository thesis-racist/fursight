package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.chatbot.domain.model.ChatFeedback

@Composable
fun AiFeedbackRow(
    feedback: ChatFeedback?,
    messageText: String,
    onFeedback: (ChatFeedback) -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** False for a reply that was not saved: there is no message to attach a rating to. */
    canRate: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier.padding(start = 44.dp, top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (canRate) {
        IconButton(
            onClick = { onFeedback(ChatFeedback.POSITIVE) },
            modifier = Modifier
                .size(48.dp)
                .testTag("ai_feedback_positive")
                .semantics { selected = feedback == ChatFeedback.POSITIVE },
        ) {
            Icon(
                imageVector = if (feedback == ChatFeedback.POSITIVE) {
                    Icons.Rounded.ThumbUp
                } else {
                    Icons.Outlined.ThumbUp
                },
                contentDescription = "Mark response helpful",
                tint = if (feedback == ChatFeedback.POSITIVE) {
                    colors.primary
                } else {
                    colors.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp),
            )
        }
        IconButton(
            onClick = { onFeedback(ChatFeedback.NEGATIVE) },
            modifier = Modifier
                .size(48.dp)
                .testTag("ai_feedback_negative")
                .semantics { selected = feedback == ChatFeedback.NEGATIVE },
        ) {
            Icon(
                imageVector = if (feedback == ChatFeedback.NEGATIVE) {
                    Icons.Rounded.ThumbDown
                } else {
                    Icons.Outlined.ThumbDown
                },
                contentDescription = "Mark response unhelpful",
                tint = if (feedback == ChatFeedback.NEGATIVE) {
                    colors.primary
                } else {
                    colors.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp),
            )
        }
        }
        IconButton(
            onClick = { onCopy(messageText) },
            modifier = Modifier
                .size(48.dp)
                .testTag("ai_copy"),
        ) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Copy response",
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
