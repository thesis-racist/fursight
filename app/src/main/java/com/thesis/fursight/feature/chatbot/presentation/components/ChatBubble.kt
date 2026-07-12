package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.chatbot.domain.model.ChatMessage
import com.thesis.fursight.feature.chatbot.domain.model.ChatRole
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateContentSize

@Composable
fun ChatBubble(
    message: ChatMessage
) {
    val colors = MaterialTheme.colorScheme
    val isUser = message.role == ChatRole.USER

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
                        color = colors.primary.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.08f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier
                                .size(34.dp)
                                .padding(7.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(
                        topStart = 22.dp,
                        topEnd = 22.dp,
                        bottomStart = if (isUser) 22.dp else 8.dp,
                        bottomEnd = if (isUser) 8.dp else 22.dp
                    ),
                    color = if (isUser) colors.primary else colors.surface.copy(alpha = 0.96f),
                    border = if (isUser) null else BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f)),
                    tonalElevation = if (isUser) 0.dp else 1.dp,
                    shadowElevation = 0.dp
                ) {
                    Text(
                        text = message.text,
                        color = if (isUser) colors.onPrimary else colors.onSurface,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}