package com.thesis.fursight.feature.chatbot.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.feature.chatbot.presentation.components.ChatComposer
import com.thesis.fursight.feature.chatbot.presentation.components.ChatMessageList
import com.thesis.fursight.feature.chatbot.presentation.components.ChatbotTopBar
import com.thesis.fursight.feature.chatbot.presentation.components.PetPickerBottomSheet
import com.thesis.fursight.feature.chatbot.presentation.state.QuickScope
import com.thesis.fursight.feature.chatbot.presentation.viewmodel.ChatbotViewModel
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatbotScreen(
    onBack: () -> Unit,
    vm: ChatbotViewModel = koinViewModel()
) {
    val colors = MaterialTheme.colorScheme
    val pets by vm.pets.collectAsState()
    val selectedPetId by vm.selectedPetId.collectAsState()
    val lastActivePetId by vm.lastActivePetId.collectAsState()
    val messages by vm.messages.collectAsState()
    val isAiLoading by vm.isLoading.collectAsState()
    val listState = rememberLazyListState()
    val pickerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var input by rememberSaveable { mutableStateOf("") }
    var selectedPetIds by rememberSaveable { mutableStateOf(setOf<String>()) }
    var quickScope by rememberSaveable { mutableStateOf(QuickScope.CUSTOM) }
    var showPetPicker by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(messages.size, isAiLoading) {
        val lastIndex = messages.lastIndex
        if (lastIndex >= 0) {
            listState.animateScrollToItem(lastIndex + 2)
        }
    }

    LaunchedEffect(pets, selectedPetId, lastActivePetId) {
        if (selectedPetIds.isEmpty() && pets.isNotEmpty()) {
            val preselected = selectedPetId ?: lastActivePetId
            if (preselected != null && pets.any { it.id == preselected }) {
                selectedPetIds = setOf(preselected)
                quickScope = QuickScope.CUSTOM
            }
        }
        val validIds = pets.map { it.id }.toSet()
        selectedPetIds = selectedPetIds.filterTo(linkedSetOf()) { it in validIds }
    }

    val selectedPets = pets.filter { it.id in selectedPetIds }

    val applyScope: (QuickScope) -> Unit = { scope ->
        quickScope = scope

        selectedPetIds = when (scope) {
            QuickScope.ALL_PETS -> {
                pets
                    .map { it.id }
                    .toSet()
            }

            QuickScope.CATS -> {
                pets
                    .filter { it.species == Species.CAT }
                    .map { it.id }
                    .toSet()
            }

            QuickScope.DOGS -> {
                pets
                    .filter { it.species == Species.DOG }
                    .map { it.id }
                    .toSet()
            }

            QuickScope.CUSTOM -> {
                selectedPetIds
            }
        }
    }

    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            colors.background,
            colors.surfaceContainerLowest,
            colors.background
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                ChatbotTopBar(
                    selectedPetCount = selectedPets.size,
                    onBack = onBack
                )
            },
            bottomBar = {
                ChatComposer(
                    value = input,
                    onValueChange = { input = it },
                    onSend = {
                        val userText = input.trim()
                        if (userText.isEmpty()) return@ChatComposer
                        vm.sendMessage(
                            selectedPetIds = selectedPetIds,
                            userMessage = userText
                        )
                        input = ""
                    }
                )
            }
        ) { padding ->
            ChatMessageList(
                listState = listState,
                pets = pets,
                selectedPets = selectedPets,
                selectedPetIds = selectedPetIds,
                quickScope = quickScope,
                messages = messages,
                isAiLoading = isAiLoading,
                onScopeSelected = applyScope,
                onClearSelection = {
                    quickScope = QuickScope.CUSTOM
                    selectedPetIds = emptySet()
                },
                onOpenPetPicker = {
                    showPetPicker = true
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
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
                    selectedPetIds = if (petId in selectedPetIds) {
                        selectedPetIds - petId
                    } else {
                        selectedPetIds + petId
                    }
                },
                onClear = {
                    quickScope = QuickScope.CUSTOM
                    selectedPetIds = emptySet()
                },
                onApply = { showPetPicker = false }
            )
        }
    }
}