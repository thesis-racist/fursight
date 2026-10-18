package com.thesis.fursight.feature.chatbot.presentation.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.feature.chatbot.presentation.components.ChatComposer
import com.thesis.fursight.feature.chatbot.presentation.components.ChatHistoryScreen
import com.thesis.fursight.feature.chatbot.presentation.components.ChatMessageList
import com.thesis.fursight.feature.chatbot.presentation.components.ChatSkeleton
import com.thesis.fursight.feature.chatbot.presentation.components.ChatbotTopBar
import com.thesis.fursight.feature.chatbot.presentation.components.PetPickerBottomSheet
import com.thesis.fursight.feature.chatbot.presentation.components.shouldShowChatbotSkeleton
import com.thesis.fursight.feature.chatbot.presentation.components.shouldShowSuggestedPrompts
import com.thesis.fursight.feature.chatbot.presentation.state.QuickScope
import com.thesis.fursight.feature.chatbot.presentation.viewmodel.ChatbotViewModel
import coil.compose.AsyncImage
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatbotScreen(
    onBack: () -> Unit,
    initialPetId: String? = null,
    aiSuggestionsEnabled: Boolean = true,
    vm: ChatbotViewModel = koinViewModel()
) {
    val colors = MaterialTheme.colorScheme
    val pets by vm.pets.collectAsState()
    val messages by vm.messages.collectAsState()
    val conversations by vm.conversations.collectAsState()
    val activeConversationId by vm.activeConversationId.collectAsState()
    val isAiLoading by vm.isLoading.collectAsState()
    val isHistoryLoading by vm.isHistoryLoading.collectAsState()
    val hasLoadedHistory by vm.hasLoadedHistory.collectAsState()
    val errorMessage by vm.errorMessage.collectAsState()
    val listState = rememberLazyListState()
    val pickerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var input by rememberSaveable { mutableStateOf("") }
    var pendingDraft by rememberSaveable { mutableStateOf("") }
    var selectedPetIds by rememberSaveable { mutableStateOf(setOf<String>()) }
    val selectedPet = pets.firstOrNull { it.id in selectedPetIds }
    var quickScope by rememberSaveable { mutableStateOf(QuickScope.CUSTOM) }
    var showPetPicker by rememberSaveable { mutableStateOf(false) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var hasSubmittedMessage by rememberSaveable { mutableStateOf(false) }
    var initialSelectionApplied by rememberSaveable(initialPetId) { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()

    BackHandler(enabled = !showPetPicker) {
        if (showHistory) showHistory = false else onBack()
    }

    LaunchedEffect(pets, initialPetId) {
        if (!initialSelectionApplied && initialPetId != null && pets.any { it.id == initialPetId }) {
            selectedPetIds = setOf(initialPetId)
            initialSelectionApplied = true
        }
        val validIds = pets.map { it.id }.toSet()
        selectedPetIds = selectedPetIds.filterTo(linkedSetOf()) { it in validIds }
    }

    LaunchedEffect(messages.size, isAiLoading) {
        if (messages.isNotEmpty() && !showHistory) {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            if (lastVisible >= messages.size - 2 || messages.size <= 2) {
                val lastItem = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                listState.animateScrollToItem(lastItem)
            }
        }
    }

    val applyScope: (QuickScope) -> Unit = { scope ->
        quickScope = scope
        initialSelectionApplied = true
        selectedPetIds = when (scope) {
            QuickScope.ALL_PETS -> pets.map { it.id }.toSet()
            QuickScope.CATS -> pets.filter { it.species == Species.CAT }.map { it.id }.toSet()
            QuickScope.DOGS -> pets.filter { it.species == Species.DOG }.map { it.id }.toSet()
            QuickScope.CUSTOM -> selectedPetIds
        }
    }

    // Show ChatSkeleton only before the first history load completes.
    val hasSelectedPets = selectedPetIds.isNotEmpty()
    if (shouldShowChatbotSkeleton(
        isHistoryLoading = isHistoryLoading,
        hasConversations = conversations.isNotEmpty(),
        isProfileOpen = showHistory,
        hasSelectedPets = hasSelectedPets,
        hasLoadedHistory = hasLoadedHistory,
    )) {
        ChatSkeleton(modifier = Modifier.fillMaxSize())
        return
    }

    if (showHistory) {
        ChatHistoryScreen(
            conversations = conversations,
            isLoading = isHistoryLoading && !hasLoadedHistory,
            onBack = { showHistory = false },
            onNewChat = {
                vm.newChat()
                input = ""
                hasSubmittedMessage = false
                showHistory = false
            },
            onOpen = { id ->
                vm.openConversation(id) { contextIds ->
                    selectedPetIds = contextIds.toSet()
                    initialSelectionApplied = true
                    quickScope = QuickScope.CUSTOM
                    input = ""
                    hasSubmittedMessage = true
                    showHistory = false
                }
            },
            onRename = vm::renameConversation,
            onDelete = vm::deleteConversation
        )
        return
    }

    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(colors.background, colors.surfaceContainerLowest, colors.background))
        )
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                ChatbotTopBar(
                    onBack = onBack,
                    onHistory = {
                        vm.refreshHistory()
                        showHistory = true
                    },
                    onNewChat = {
                        vm.newChat()
                        input = ""
                        hasSubmittedMessage = false
                    }
                )
            },
            bottomBar = {
                ChatComposer(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = selectedPet?.let { "Ask about ${it.name}…" } ?: "Ask FurSight AI…",
                    onSend = {
                        if (input.isNotBlank()) {
                            pendingDraft = input.trim()
                            hasSubmittedMessage = true
                            vm.sendMessage(selectedPetIds, pendingDraft)
                            input = ""
                        }
                    },
                    isLoading = isAiLoading
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val label = when (selectedPetIds.size) {
                        0 -> "General guidance"
                        1 -> "About ${selectedPet?.name ?: "pet"}"
                        else -> "About ${selectedPetIds.size} pets"
                    }
                    Surface(
                        onClick = { showPetPicker = true },
                        enabled = !isAiLoading,
                        modifier = Modifier.weight(1f, fill = false),
                        shape = RoundedCornerShape(24.dp),
                        color = colors.primaryContainer.copy(alpha = 0.6f)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 5.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(32.dp).clip(CircleShape)
                                    .background(colors.surface.copy(alpha = 0.7f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selectedPet?.imageUri.isNullOrBlank()) {
                                    Icon(
                                        if (selectedPet == null) Icons.Default.AutoAwesome else Icons.Default.Pets,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    AsyncImage(
                                        model = selectedPet?.imageUri,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(32.dp).clip(CircleShape)
                                    )
                                }
                            }
                            Text(
                                label,
                                modifier = Modifier.padding(start = 8.dp),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceContainerHigh) {
                        Text(
                            if (activeConversationId != null) "Past chat" else "Temporary chat",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                if (errorMessage != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        color = colors.errorContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                errorMessage.orEmpty(),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onErrorContainer
                            )
                            TextButton(onClick = vm::clearError) { Text("Dismiss") }
                        }
                    }
                }
                ChatMessageList(
                    listState = listState,
                    pets = pets,
                    selectedPetIds = selectedPetIds,
                    messages = messages,
                    isAiLoading = isAiLoading,
                    showSuggestedPrompts = shouldShowSuggestedPrompts(
                        aiSuggestionsEnabled = aiSuggestionsEnabled,
                        hasSubmittedMessage = hasSubmittedMessage,
                        inputBlank = input.isBlank()
                    ),
                    onSuggestedPrompt = { input = it },
                    onFeedback = vm::toggleFeedback,
                    onCopied = {
                        snackbarScope.launch { snackbarHostState.showSnackbar("Message copied") }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (showPetPicker) {
            PetPickerBottomSheet(
                pets = pets,
                selectedPetIds = selectedPetIds,
                quickScope = quickScope,
                sheetState = pickerSheetState,
                onDismiss = { showPetPicker = false },
                onScopeSelected = applyScope,
                onTogglePet = { petId ->
                    quickScope = QuickScope.CUSTOM
                    initialSelectionApplied = true
                    selectedPetIds = if (petId in selectedPetIds) selectedPetIds - petId else selectedPetIds + petId
                },
                onGeneralSelected = {
                    if (selectedPetIds.isNotEmpty()) {
                        vm.newChat()
                        input = ""
                        hasSubmittedMessage = false
                    }
                    quickScope = QuickScope.CUSTOM
                    selectedPetIds = emptySet()
                    initialSelectionApplied = true
                },
                onApply = { showPetPicker = false }
            )
        }
    }

    LaunchedEffect(isAiLoading, errorMessage) {
        if (!isAiLoading && pendingDraft.isNotEmpty()) {
            if (errorMessage != null) input = pendingDraft
            pendingDraft = ""
        }
    }
}