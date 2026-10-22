package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatbotTopBar(
    onBack: () -> Unit,
    onHistory: () -> Unit,
    onNewChat: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            titleContentColor = colors.onBackground,
            navigationIconContentColor = colors.onBackground
        ),
        navigationIcon = {
            FilledTonalIconButton(
                onClick = onBack,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = colors.surface.copy(alpha = 0.92f),
                    contentColor = colors.onSurface
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back"
                )
            }
        },
        title = {
            Text("FurSight AI", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        },
        actions = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onHistory, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.History, contentDescription = "Conversation history")
                }
                Text("", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onNewChat, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.EditNote, contentDescription = "New chat")
                }
                Text("", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
        }
    )
}
