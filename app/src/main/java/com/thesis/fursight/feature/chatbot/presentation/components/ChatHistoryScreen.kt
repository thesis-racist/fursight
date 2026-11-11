package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.chatbot.domain.model.ChatConversation
import com.thesis.fursight.feature.chatbot.presentation.state.ChatHistoryFilter
import com.thesis.fursight.feature.chatbot.presentation.state.ChatHistoryFilterOption
import com.thesis.fursight.feature.chatbot.presentation.state.chatHistoryFilterOptions
import com.thesis.fursight.feature.chatbot.presentation.state.conversationPetLabel
import com.thesis.fursight.feature.chatbot.presentation.state.conversationTimeLabel
import com.thesis.fursight.feature.chatbot.presentation.state.filterConversations
import com.thesis.fursight.feature.chatbot.presentation.state.groupConversations
import java.time.LocalDate
import java.time.ZoneId

/**
 * Saved FurSight AI conversations, organised for finding things again: a pet filter row,
 * search across titles, replies and pet names, date groups, and rows that show which pets
 * a chat was about and how it ended.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun ChatHistoryScreen(
    conversations: List<ChatConversation>,
    isLoading: Boolean,
    onBack: () -> Unit,
    onNewChat: () -> Unit,
    onOpen: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    pets: List<Pet> = emptyList()
) {
    val colors = MaterialTheme.colorScheme
    var query by rememberSaveable { mutableStateOf("") }
    var filterKey by rememberSaveable { mutableStateOf(FILTER_ALL) }
    var renameTarget by remember { mutableStateOf<ChatConversation?>(null) }
    var renameText by remember(renameTarget) { mutableStateOf(renameTarget?.title.orEmpty()) }
    var deleteTarget by remember { mutableStateOf<ChatConversation?>(null) }

    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val petsById = remember(pets) { pets.associateBy { it.id } }
    val petNamesById = remember(pets) { pets.associate { it.id to it.name } }
    val options = remember(conversations, pets) { chatHistoryFilterOptions(conversations, pets) }
    // A pet filter whose pet no longer has conversations falls back to All.
    val filter = options.firstOrNull { it.filter.key() == filterKey }?.filter ?: ChatHistoryFilter.All
    val visible = remember(conversations, filter, query, petNamesById) {
        filterConversations(conversations, filter, query, petNamesById)
    }
    val groups = remember(visible, today) { groupConversations(visible, today, zone) }
    val isNarrowed = filter != ChatHistoryFilter.All || query.isNotBlank()

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Chat history", fontWeight = FontWeight.Bold)
                        if (conversations.isNotEmpty()) {
                            Text(
                                "${conversations.size} saved conversation${if (conversations.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to chat")
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = onNewChat,
                        modifier = Modifier.padding(end = 8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New chat")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("chat_history_search"),
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                placeholder = { Text("Search titles, replies or pet names") },
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceContainerLow,
                    unfocusedContainerColor = colors.surfaceContainerLow,
                    focusedBorderColor = colors.primary.copy(alpha = 0.55f),
                    unfocusedBorderColor = colors.outlineVariant.copy(alpha = 0.45f)
                )
            )
            if (options.size > 1) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(options, key = { it.filter.key() }) { option ->
                        HistoryFilterChip(
                            option = option,
                            selected = option.filter == filter,
                            onClick = { filterKey = option.filter.key() }
                        )
                    }
                }
            }
            if (isNarrowed && !isLoading) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        resultSummary(visible.size, filter, query, petNamesById),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        query = ""
                        filterKey = FILTER_ALL
                    }) { Text("Clear") }
                }
            }
            when {
                isLoading -> ChatSkeleton(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                visible.isEmpty() -> HistoryEmptyState(
                    hasAny = conversations.isNotEmpty(),
                    filter = filter,
                    query = query,
                    petNamesById = petNamesById,
                    onClear = {
                        query = ""
                        filterKey = FILTER_ALL
                    },
                    onNewChat = onNewChat,
                    modifier = Modifier.weight(1f)
                )
                else -> LazyColumn(
                    modifier = Modifier.weight(1f).testTag("chat_history_list"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    groups.forEach { group ->
                        stickyHeader(key = "heading_${group.title}") {
                            Text(
                                group.title,
                                modifier = Modifier.fillMaxWidth()
                                    .background(colors.background)
                                    .padding(top = 16.dp, bottom = 6.dp, start = 4.dp),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurfaceVariant
                            )
                        }
                        items(group.conversations, key = { it.id }) { conversation ->
                            ConversationRow(
                                conversation = conversation,
                                pets = conversation.petIds.mapNotNull { petsById[it] },
                                petLabel = conversationPetLabel(conversation.petIds, petNamesById),
                                timeLabel = conversationTimeLabel(conversation.lastMessageAt, today, zone),
                                onOpen = { onOpen(conversation.id) },
                                onRename = { renameTarget = conversation },
                                onDelete = { deleteTarget = conversation },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename conversation") },
            text = {
                OutlinedTextField(
                    renameText,
                    onValueChange = { renameText = it.take(120) },
                    singleLine = true,
                    supportingText = { Text("${renameText.length}/120") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRename(target.id, renameText)
                    renameTarget = null
                }, enabled = renameText.trim().isNotEmpty()) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete this conversation?") },
            text = {
                Text("\"${target.title}\" and all its messages will be removed. This can't be undone.")
            },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(target.id)
                    deleteTarget = null
                }) { Text("Delete", color = colors.error) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }
}

private const val FILTER_ALL = "all"
private const val FILTER_GENERAL = "general"

private fun ChatHistoryFilter.key(): String = when (this) {
    ChatHistoryFilter.All -> FILTER_ALL
    ChatHistoryFilter.General -> FILTER_GENERAL
    is ChatHistoryFilter.ForPet -> "pet_$petId"
}

private fun resultSummary(
    count: Int,
    filter: ChatHistoryFilter,
    query: String,
    petNamesById: Map<String, String>
): String {
    val noun = "conversation${if (count == 1) "" else "s"}"
    val scope = when (filter) {
        ChatHistoryFilter.All -> ""
        ChatHistoryFilter.General -> " with general questions"
        is ChatHistoryFilter.ForPet -> " about ${petNamesById[filter.petId] ?: "this pet"}"
    }
    val search = if (query.isNotBlank()) " matching \"${query.trim()}\"" else ""
    return "$count $noun$scope$search"
}

@Composable
private fun HistoryFilterChip(option: ChatHistoryFilterOption, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text("${option.label} · ${option.count}", maxLines = 1) },
        leadingIcon = {
            when {
                option.pet != null -> PetAvatar(option.pet, size = 22)
                option.filter == ChatHistoryFilter.General ->
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                else -> Unit
            }
        },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = Modifier.semantics {
            contentDescription = "${option.label}, ${option.count} conversation${if (option.count == 1) "" else "s"}"
        }
    )
}

@Composable
private fun PetAvatar(pet: Pet, size: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier.size(size.dp).clip(CircleShape).background(colors.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (pet.imageUri.isNullOrBlank()) {
            Icon(Icons.Rounded.Pets, contentDescription = null, tint = colors.onPrimaryContainer,
                modifier = Modifier.size((size * 0.55f).dp))
        } else {
            AsyncImage(model = pet.imageUri, contentDescription = null,
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

/** Pet photos (up to two, overlapped) for a pet chat; the AI sparkle for a general one. */
@Composable
private fun ConversationAvatar(pets: List<Pet>) {
    val colors = MaterialTheme.colorScheme
    // A fixed-width slot keeps every title aligned, whether a row shows one avatar or two.
    Box(Modifier.width(52.dp), contentAlignment = Alignment.CenterStart) { ConversationAvatarContent(pets, colors) }
}

@Composable
private fun ConversationAvatarContent(pets: List<Pet>, colors: androidx.compose.material3.ColorScheme) {
    when {
        pets.isEmpty() -> Surface(shape = CircleShape, color = colors.tertiaryContainer) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.onTertiaryContainer,
                modifier = Modifier.padding(12.dp).size(20.dp))
        }
        pets.size == 1 -> PetAvatar(pets.first(), size = 44)
        else -> Box(Modifier.size(width = 52.dp, height = 44.dp)) {
            PetAvatar(pets[1], size = 34, modifier = Modifier.align(Alignment.TopEnd))
            Box(
                Modifier.align(Alignment.BottomStart).size(38.dp).clip(CircleShape)
                    .background(colors.surface).padding(2.dp)
            ) { PetAvatar(pets[0], size = 34) }
        }
    }
}

@Composable
private fun ConversationRow(
    conversation: ChatConversation,
    pets: List<Pet>,
    petLabel: String?,
    timeLabel: String,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    var menuOpen by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        onClick = onOpen,
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            ConversationAvatar(pets)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        conversation.title,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (timeLabel.isNotEmpty()) {
                        Text(
                            timeLabel,
                            modifier = Modifier.padding(start = 8.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                conversation.preview?.let { preview ->
                    Text(
                        preview.replace(Regex("\\s+"), " "),
                        modifier = Modifier.padding(top = 3.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val meta = listOfNotNull(
                    petLabel ?: "General guidance",
                    conversation.messageCount.takeIf { it > 0 }?.let { "$it message${if (it == 1) "" else "s"}" }
                ).joinToString(" · ")
                Text(
                    meta,
                    modifier = Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = if (petLabel != null) colors.primary else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Options for ${conversation.title}")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text("Rename") }, onClick = {
                        menuOpen = false
                        onRename()
                    })
                    DropdownMenuItem(text = { Text("Delete", color = colors.error) }, onClick = {
                        menuOpen = false
                        onDelete()
                    })
                }
            }
        }
    }
}

@Composable
private fun HistoryEmptyState(
    hasAny: Boolean,
    filter: ChatHistoryFilter,
    query: String,
    petNamesById: Map<String, String>,
    onClear: () -> Unit,
    onNewChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(shape = CircleShape, color = colors.primaryContainer.copy(alpha = 0.55f)) {
            Icon(
                if (hasAny) Icons.Rounded.Search else Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.padding(16.dp).size(26.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            when {
                !hasAny -> "No saved conversations yet"
                query.isNotBlank() -> "Nothing matches \"${query.trim()}\""
                filter is ChatHistoryFilter.ForPet ->
                    "No conversations about ${petNamesById[filter.petId] ?: "this pet"} yet"
                else -> "No conversations here yet"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Text(
            if (hasAny) "Try another word, or clear the filter to see every conversation."
            else "Ask FurSight AI a question and your conversations will be saved here.",
            modifier = Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        if (hasAny) {
            TextButton(onClick = onClear) { Text("Clear search and filter") }
        } else {
            FilledTonalButton(onClick = onNewChat) { Text("Start a chat") }
        }
    }
}
