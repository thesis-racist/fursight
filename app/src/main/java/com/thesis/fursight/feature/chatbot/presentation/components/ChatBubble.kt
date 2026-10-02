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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.chatbot.domain.model.ChatMessage
import com.thesis.fursight.feature.chatbot.domain.model.ChatRole
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun ChatBubble(
    message: ChatMessage
) {
    val colors = MaterialTheme.colorScheme
    val isUser = message.role == ChatRole.USER

    val isDark = colors.background.luminance() < 0.5f
    val bubbleColor = when {
        isUser -> if (isDark) colors.primaryContainer else Color(0xFFE5F5F1)
        isDark -> colors.surfaceContainerHigh
        else -> Color(0xFFF1EEFF)
    }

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
                        color = if (isDark) colors.secondaryContainer else Color(0xFFE9E3FF),
                        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.3f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (isDark) colors.onSecondaryContainer else Color(0xFF7665C8),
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
                        Text(
                            text = message.text,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            color = colors.onSurface,
                            style = MaterialTheme.typography.bodyMedium
                        )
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
