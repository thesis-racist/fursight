package com.thesis.fursight.feature.chatbot.presentation.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thesis.fursight.feature.pets.domain.model.Pet
import com.thesis.fursight.feature.pets.domain.model.Species
import com.thesis.fursight.unrefactored.viewmodel.AppViewModel
import com.thesis.fursight.unrefactored.viewmodel.ChatMessage
import com.thesis.fursight.unrefactored.viewmodel.ChatRole
import com.thesis.fursight.feature.chatbot.presentation.components.ChatBubble
import com.thesis.fursight.feature.chatbot.presentation.components.ChatComposer
import com.thesis.fursight.feature.chatbot.presentation.components.CompactSafetyNotice
import com.thesis.fursight.feature.chatbot.presentation.components.EmptyPetState
import com.thesis.fursight.feature.chatbot.presentation.components.FocusChip
import com.thesis.fursight.feature.chatbot.presentation.components.PetPickerBottomSheet
import com.thesis.fursight.feature.chatbot.presentation.components.PetSelectionCard
import com.thesis.fursight.feature.chatbot.presentation.components.PremiumFocusCard
import com.thesis.fursight.feature.chatbot.presentation.components.QuickScopeRow
import com.thesis.fursight.feature.chatbot.presentation.components.TypingBubble
import com.thesis.fursight.feature.chatbot.presentation.components.WelcomeCard

private enum class QuickScope {
    CUSTOM,
    ALL_PETS,
    CATS,
    DOGS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatbotScreen(
    vm: AppViewModel,
    onBack: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val state by vm.state.collectAsState()
    val messages by vm.chatMessages.collectAsState()
    val isAiLoading by vm.isAiLoading.collectAsState()

    val pets = state.pets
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

    LaunchedEffect(pets, state.selectedPetId, state.lastActivePetId) {
        if (selectedPetIds.isEmpty() && pets.isNotEmpty()) {
            val preselected = state.selectedPetId ?: state.lastActivePetId
            if (preselected != null && pets.any { it.id == preselected }) {
                selectedPetIds = setOf(preselected)
                quickScope = QuickScope.CUSTOM
            }
        }
        val validIds = pets.map { it.id }.toSet()
        selectedPetIds = selectedPetIds.filterTo(linkedSetOf()) { it in validIds }
    }

    val selectedPets = pets.filter { it.id in selectedPetIds }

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
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = "FurSight AI",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (selectedPets.isEmpty()) {
                                    "General guidance mode"
                                } else {
                                    "${selectedPets.size} selected for contextual care guidance"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    },
                    modifier = Modifier.statusBarsPadding()
                )
            },
            bottomBar = {
                ChatComposer(
                    value = input,
                    onValueChange = { input = it },
                    onSend = {
                        val userText = input.trim()
                        if (userText.isEmpty()) return@ChatComposer
                        vm.sendAiMessage(
                            selectedPetIds = selectedPetIds,
                            userMessage = userText
                        )
                        input = ""
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 14.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    PremiumFocusCard(
                        pets = pets,
                        selectedPetIds = selectedPetIds,
                        quickScope = quickScope,
                        onScopeSelected = { scope ->
                            quickScope = scope
                            selectedPetIds = when (scope) {
                                QuickScope.ALL_PETS -> pets.map { it.id }.toSet()
                                QuickScope.CATS -> pets.filter { it.species == Species.CAT }.map { it.id }.toSet()
                                QuickScope.DOGS -> pets.filter { it.species == Species.DOG }.map { it.id }.toSet()
                                QuickScope.CUSTOM -> selectedPetIds
                            }
                        },
                        onClear = {
                            quickScope = QuickScope.CUSTOM
                            selectedPetIds = emptySet()
                        },
                        onOpenPicker = { showPetPicker = true }
                    )
                }

                if (messages.isEmpty()) {
                    item {
                        WelcomeCard(selectedPets = selectedPets)
                    }
                }

                itemsIndexed(messages) { _, message ->
                    ChatBubble(message = message)
                }

                if (isAiLoading) {
                    item {
                        TypingBubble()
                    }
                }
            }
        }

        if (showPetPicker) {
            PetPickerBottomSheet(
                pets = pets,
                selectedPetIds = selectedPetIds,
                quickScope = quickScope,
                sheetState = pickerSheetState,
                onDismiss = { showPetPicker = false },
                onScopeSelected = { scope ->
                    quickScope = scope
                    selectedPetIds = when (scope) {
                        QuickScope.ALL_PETS -> pets.map { it.id }.toSet()
                        QuickScope.CATS -> pets.filter { it.species == Species.CAT }.map { it.id }.toSet()
                        QuickScope.DOGS -> pets.filter { it.species == Species.DOG }.map { it.id }.toSet()
                        QuickScope.CUSTOM -> selectedPetIds
                    }
                },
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