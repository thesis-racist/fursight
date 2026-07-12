package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.chatbot.domain.model.Pet
import com.thesis.fursight.feature.chatbot.presentation.model.QuickScope

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PetPickerBottomSheet(
    pets: List<Pet>,
    selectedPetIds: Set<String>,
    quickScope: QuickScope,
    sheetState: SheetState,
    onDismiss: () -> Unit,
    onScopeSelected: (QuickScope) -> Unit,
    onTogglePet: (String) -> Unit,
    onClear: () -> Unit,
    onApply: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = "Choose Pets",
                style = MaterialTheme.typography.titleLarge,
                color = colors.onSurface,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Select one pet, many pets, or use quick groups.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            QuickScopeRow(
                selectedScope = quickScope,
                onScopeSelected = onScopeSelected,
                onClear = onClear
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (pets.isEmpty()) {
                EmptyPetState()
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pets.forEach { pet ->
                            PetSelectionCard(
                                pet = pet,
                                selected = pet.id in selectedPetIds,
                                onClick = { onTogglePet(pet.id) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            FilledTonalButton(
                onClick = onApply,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Apply Selection")
            }
        }
    }
}