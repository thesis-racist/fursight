package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.chatbot.domain.model.ChatConversation
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatHistoryScreen(
    conversations: List<ChatConversation>,
    isLoading: Boolean,
    onBack: () -> Unit,
    onNewChat: () -> Unit,
    onOpen: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<ChatConversation?>(null) }
    var renameText by remember(renameTarget) { mutableStateOf(renameTarget?.title.orEmpty()) }
    var deleteTarget by remember { mutableStateOf<ChatConversation?>(null) }
    val visible = conversations.filter { it.title.contains(query.trim(), ignoreCase = true) }
    val today = LocalDate.now()
    val groups = listOf(
        "Today" to visible.filter { dateOf(it.lastMessageAt) == today },
        "This week" to visible.filter {
            val date = dateOf(it.lastMessageAt)
            date != today && date != null && !date.isBefore(today.minusDays(6))
        },
        "Earlier" to visible.filter {
            val date = dateOf(it.lastMessageAt)
            date == null || date.isBefore(today.minusDays(6))
        }
    )

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text("Your conversations", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to chat")
                    }
                },
                actions = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(onClick = onNewChat, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Default.EditNote, contentDescription = "New chat")
                        }
                        Text("New chat", style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant)
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search conversations") },
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceContainerLow,
                    unfocusedContainerColor = colors.surfaceContainerLow,
                    focusedBorderColor = colors.primary.copy(alpha = 0.55f),
                    unfocusedBorderColor = colors.outlineVariant.copy(alpha = 0.45f)
                )
            )
            when {
                isLoading -> Column(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    Text("Loading conversations…", modifier = Modifier.padding(top = 14.dp),
                        color = colors.onSurfaceVariant)
                }
                visible.isEmpty() -> Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(shape = CircleShape, color = colors.primaryContainer.copy(alpha = 0.55f)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null,
                            tint = colors.primary, modifier = Modifier.padding(16.dp).size(26.dp))
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        if (query.isBlank()) "No saved conversations yet" else "No matching conversations",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        if (query.isBlank()) "Your conversations will appear here after you start a chat."
                        else "Try another search term.",
                        modifier = Modifier.padding(top = 6.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                else -> LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    groups.forEach { (heading, chats) ->
                        if (chats.isNotEmpty()) {
                            item(key = "heading_$heading") {
                                Text(
                                    heading,
                                    modifier = Modifier.padding(top = 22.dp, bottom = 6.dp),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface
                                )
                            }
                            items(chats, key = { it.id }) { conversation ->
                                var menuOpen by remember { mutableStateOf(false) }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onOpen(conversation.id) },
                                    shape = RoundedCornerShape(20.dp),
                                    color = colors.surface,
                                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f))
                                ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 13.dp, horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (colors.background.luminance() < 0.5f)
                                            colors.secondaryContainer else Color(0xFFE9E3FF)
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null,
                                            tint = if (colors.background.luminance() < 0.5f)
                                                colors.onSecondaryContainer else Color(0xFF7665C8),
                                            modifier = Modifier.padding(11.dp).size(20.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            conversation.title,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "Saved conversation",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        formatLastMessage(conversation.lastMessageAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    IconButton(onClick = { menuOpen = true }) {
                                        Icon(Icons.Default.MoreVert, contentDescription = "Options for ${conversation.title}")
                                    }
                                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                        DropdownMenuItem(text = { Text("Rename") }, onClick = {
                                            menuOpen = false
                                            renameTarget = conversation
                                        })
                                        DropdownMenuItem(text = { Text("Delete") }, onClick = {
                                            menuOpen = false
                                            deleteTarget = conversation
                                        })
                                    }
                                }
                                }
                            }
                        }
                    }
                }
            }
            if (visible.isNotEmpty() && query.isBlank()) {
                Text(
                    "Your conversations are saved here.",
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (renameTarget != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename conversation") },
            text = { OutlinedTextField(renameText, onValueChange = { renameText = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    renameTarget?.let { onRename(it.id, renameText) }
                    renameTarget = null
                }, enabled = renameText.trim().isNotEmpty()) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete conversation?") },
            text = { Text("This removes the saved conversation and its messages.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteTarget?.let { onDelete(it.id) }
                    deleteTarget = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }
}

private fun dateOf(value: String): LocalDate? = runCatching {
    Instant.parse(value).atZone(ZoneId.systemDefault()).toLocalDate()
}.getOrElse { runCatching { LocalDate.parse(value.take(10)) }.getOrNull() }

private fun formatLastMessage(value: String): String = runCatching {
    val localTime = Instant.parse(value).atZone(ZoneId.systemDefault())
    val today = LocalDate.now()
    val pattern = when {
        localTime.toLocalDate() == today -> "h:mm a"
        !localTime.toLocalDate().isBefore(today.minusDays(6)) -> "EEE"
        else -> "MMM d"
    }
    localTime.format(DateTimeFormatter.ofPattern(pattern))
}.getOrElse { value.take(10) }
