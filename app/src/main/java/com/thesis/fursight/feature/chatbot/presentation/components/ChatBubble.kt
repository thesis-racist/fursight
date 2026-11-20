package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.chatbot.domain.model.ChatMessage
import com.thesis.fursight.feature.chatbot.domain.model.ChatRole
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val DIAGNOSIS_DISCLAIMER = "This is a general information, not a diagnosis"
private const val LEGACY_DIAGNOSIS_DISCLAIMER = "This is general information, not a diagnosis."

internal data class ChatReplyDisplayText(val answer: String, val disclaimer: String? = null)

internal fun splitChatReplyDisplayText(text: String): ChatReplyDisplayText {
    val trimmed = text.lineSequence().map { line ->
        line.split(Regex("\\s*\\|\\s*")).filterNot { part ->
            part.trim().removePrefix("-").trim().matches(
                Regex("(?:Direction|Main driver|Days without a daily check|Last 14 days)[: ].*", RegexOption.IGNORE_CASE)
            )
        }.joinToString(" ")
    }.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trimEnd()
    val finalLine = trimmed.substringAfterLast('\n').trim()
    return when (finalLine) {
        DIAGNOSIS_DISCLAIMER, LEGACY_DIAGNOSIS_DISCLAIMER ->
            ChatReplyDisplayText(trimmed.substringBeforeLast('\n', "").trimEnd(), finalLine)
        else -> ChatReplyDisplayText(trimmed)
    }
}

@Composable
fun ChatBubble(
    message: ChatMessage
) {
    val colors = MaterialTheme.colorScheme
    val isUser = message.role == ChatRole.USER
    val display = if (isUser) ChatReplyDisplayText(message.text) else splitChatReplyDisplayText(message.text)

    val bubbleColor = if (isUser) colors.secondaryContainer else colors.surfaceContainerHigh

    AnimatedVisibility(
        visible = true,
        enter = fadeIn(animationSpec = tween(180)) + expandVertically(animationSpec = tween(220)),
        exit = fadeOut(animationSpec = tween(120))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isUser) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.tertiaryContainer,
                        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.3f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.onTertiaryContainer,
                            modifier = Modifier
                                .size(34.dp)
                                .padding(7.dp)
                        )
                    }
                }

                Column(horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
                    Surface(
                        modifier = Modifier.widthIn(max = 300.dp),
                        shape = RoundedCornerShape(
                            topStart = 22.dp,
                            topEnd = 22.dp,
                            bottomStart = if (isUser) 22.dp else 8.dp,
                            bottomEnd = if (isUser) 8.dp else 22.dp
                        ),
                        color = bubbleColor,
                        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.25f)),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (display.answer.isNotEmpty()) {
                                Text(
                                    text = display.answer,
                                    color = colors.onSurface,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            display.disclaimer?.let { disclaimer ->
                                Text(
                                    text = disclaimer,
                                    modifier = Modifier.testTag("ai_reply_disclaimer"),
                                    color = colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    message.createdAt?.let { timestamp ->
                        val displayTime = runCatching {
                            Instant.parse(timestamp).atZone(ZoneId.systemDefault())
                                .format(DateTimeFormatter.ofPattern("h:mm a"))
                        }.getOrNull()
                        if (displayTime != null) {
                            Text(
                                displayTime,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
            }
        }
    }
}
