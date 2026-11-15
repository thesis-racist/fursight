package com.thesis.fursight.feature.chatbot.presentation.components

import com.thesis.fursight.feature.chatbot.domain.model.FeedbackReason
import androidx.compose.material3.Text
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.animation.AnimatedVisibility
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiFeedbackRow(
    feedback: ChatFeedback?,
    messageText: String,
    onFeedback: (ChatFeedback) -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** False for a reply that was not saved: there is no message to attach a rating to. */
    canRate: Boolean = true,
    reason: FeedbackReason? = null,
    onReason: (FeedbackReason) -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.padding(start = 44.dp, top = 2.dp)) {
    Row(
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
        // A short thank-you once rated, so the tap clearly did something.
        feedbackThanks(feedback, reason)?.let { thanks ->
            Text(
                thanks,
                modifier = Modifier.padding(start = 4.dp).testTag("ai_feedback_thanks"),
                style = MaterialTheme.typography.labelMedium,
                color = colors.primary,
            )
        }
    }
    // After a thumbs-down, one tap says why (owner decision, 2026-11-13).
    AnimatedVisibility(visible = canRate && feedback == ChatFeedback.NEGATIVE) {
        FlowRow(
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FeedbackReason.entries.forEach { option ->
                FilterChip(
                    selected = reason == option,
                    onClick = { onReason(option) },
                    label = { Text(option.label) },
                    modifier = Modifier.testTag("ai_feedback_reason_${option.name}"),
                )
            }
        }
    }
    }
}

/** "Thanks for the feedback" once rated; after a reason, a note that it helps Furi improve. */
internal fun feedbackThanks(feedback: ChatFeedback?, reason: FeedbackReason?): String? = when {
    feedback == null -> null
    feedback == ChatFeedback.NEGATIVE && reason == null -> "What went wrong?"
    feedback == ChatFeedback.NEGATIVE -> "Thanks, this helps Furi improve"
    else -> "Thanks for the feedback"
}
