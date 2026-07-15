package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.dashboard.presentation.state.ProfileQuickLogType
import com.thesis.fursight.core.model.LogType as DataLogType

@Composable
internal fun FullScreenPetProfile(
    pet: Pet,
    pets: List<Pet>,
    logs: List<LogEntry>,
    onClose: () -> Unit,
    onEditLog: (LogEntry) -> Unit,
    onLogClick: (ProfileQuickLogType) -> Unit,
    onDeleteLog: (LogEntry) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    val currentPet = remember(pets, pet.id) {
        pets.find { it.id == pet.id } ?: pet
    }

    val petLogs = remember(logs, currentPet.id) {
        logs
            .filter { it.petId == currentPet.id }
            .sortedWith(
                compareByDescending<LogEntry> { it.createdAtMillis }
                    .thenByDescending { it.date }
                    .thenByDescending { it.id }
            )
    }

    val recentLogs = petLogs.take(8)
    val isDewormed = remember(petLogs) { petLogs.any { it.type == DataLogType.DEWORM } }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                PetProfileTopBar(
                    petName = currentPet.name,
                    onBack = onClose
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(16.dp)
            ) {

                PetProfileSummaryCard(
                    pet = currentPet,
                    isDewormed = isDewormed
                )

                Spacer(modifier = Modifier.height(16.dp))

                PetQuickLogSection(
                    petSpecies = currentPet.species,
                    onLogClick = onLogClick
                )

                Spacer(modifier = Modifier.height(16.dp))

                PetRecentLogsSection(
                    petName = currentPet.name,
                    petSpecies = currentPet.species,
                    logs = recentLogs,
                    onEditLog = onEditLog,
                    onDeleteLog = onDeleteLog
                )

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}