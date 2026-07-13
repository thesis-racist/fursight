package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.rememberAsyncImagePainter
import com.thesis.fursight.core.ui.components.SmallInfoBadge
import com.thesis.fursight.core.ui.viewmodel.AppViewModel
import com.thesis.fursight.feature.dashboard.presentation.screen.ProfileQuickLogType
import com.thesis.fursight.feature.dashboard.presentation.screen.energyIconResForSpecies
import com.thesis.fursight.feature.dashboard.presentation.screen.formatPetAge
import com.thesis.fursight.feature.dashboard.presentation.screen.formatShortBirthDate
import com.thesis.fursight.feature.logs.domain.model.LogEntry
import com.thesis.fursight.feature.logs.presentation.components.PetLogCard
import com.thesis.fursight.feature.logs.presentation.components.SwipeToDeleteLogCard
import com.thesis.fursight.feature.logs.presentation.components.quicklog.QuickLogGrid
import com.thesis.fursight.feature.pets.domain.model.Pet
import com.thesis.fursight.feature.pets.domain.model.Species
import java.util.Locale
import com.thesis.fursight.feature.logs.domain.model.LogType as DataLogType

@Composable
internal fun FullScreenPetProfile(
    pet: Pet,
    vm: AppViewModel,
    onClose: () -> Unit,
    onEditLog: (LogEntry) -> Unit,
    onLogClick: (ProfileQuickLogType) -> Unit,
    onDeleteLog: (LogEntry) -> Unit
) {
    val state by vm.state.collectAsState()
    val colors = MaterialTheme.colorScheme
    val success = Color(0xFF22C55E)

    val currentPet = remember(state.pets, pet.id) {
        state.pets.find { it.id == pet.id } ?: pet
    }

    val petLogs = remember(state.logs, currentPet.id) {
        state.logs
            .filter { it.petId == currentPet.id }
            .sortedWith(
                compareByDescending<LogEntry> { it.createdAtMillis }
                    .thenByDescending { it.date }
                    .thenByDescending { it.id }
            )
    }

    val recentLogs = petLogs.take(8)
    val speciesLabel = if (currentPet.species == Species.DOG) "Dog" else "Cat"
    val statusColor = if (currentPet.vaccinated) success else colors.tertiary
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.background)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = currentPet.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.onBackground,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Profile and logs",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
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
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = colors.surface,
                    tonalElevation = 3.dp,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.22f))
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .background(colors.surfaceVariant)
                        ) {
                            if (currentPet.imageUri.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.primary.copy(alpha = 0.14f)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(96.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Pets,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(40.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Image(
                                    painter = rememberAsyncImagePainter(currentPet.imageUri),
                                    contentDescription = "Pet photo",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(18.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SmallInfoBadge(text = speciesLabel)
                                SmallStatusBadge(
                                    text = if (currentPet.vaccinated) "Vaccinated" else "Needs vaccine",
                                    background = statusColor.copy(alpha = 0.14f),
                                    content = statusColor
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = currentPet.name,
                                style = MaterialTheme.typography.headlineSmall,
                                color = colors.onSurface,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = currentPet.breed,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ProfileMetaChip("Age ${formatPetAge(currentPet.birthDateMillis)}")
                                ProfileMetaChip("Born ${formatShortBirthDate(currentPet.birthDateMillis)}")
                                ProfileMetaChip(
                                    "Weight ${
                                        currentPet.weightKg?.let {
                                            String.format(Locale.US, "%.1f", it)
                                        } ?: "—"
                                    } kg"
                                )
                                ProfileMetaChip("Sex ${currentPet.sex}")
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.surfaceVariant,
                                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.22f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    StatusCheckboxRow(
                                        label = "Vaccinated",
                                        checked = currentPet.vaccinated
                                    )
                                    StatusCheckboxRow(
                                        label = "Dewormed",
                                        checked = isDewormed
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surface,
                    tonalElevation = 3.dp,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.22f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Quick Logs",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Tap a log type to quickly save today’s update.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        QuickLogGrid(
                            petSpecies = pet.species,
                            onAppetite = {
                                onLogClick(ProfileQuickLogType.Appetite)
                            },
                            onStool = {
                                onLogClick(ProfileQuickLogType.Stool)
                            },
                            onEnergy = {
                                onLogClick(ProfileQuickLogType.Energy)
                            },
                            onWeight = {
                                onLogClick(ProfileQuickLogType.Weight)
                            },
                            onVaccine = {
                                onLogClick(ProfileQuickLogType.VaccineDeworm)
                            },
                            energyIconResForSpecies = {
                                energyIconResForSpecies(it)
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surface,
                    tonalElevation = 3.dp,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.22f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Recent Logs",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Latest activity for ${currentPet.name}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (recentLogs.isEmpty()) {
                            Text(
                                text = "No logs yet for this pet. Quick logs you add here will also appear in Calendar.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        } else {
                            recentLogs.forEachIndexed { index, log ->
                                key(log.id) {
                                    SwipeToDeleteLogCard(
                                        log = log,
                                        onDelete = { onDeleteLog(log) }
                                    ) {
                                        PetLogCard(
                                            modifier = Modifier.fillMaxWidth(),
                                            log = log,
                                            petSpecies = currentPet.species,
                                            onEditClick = { onEditLog(log) }
                                        )
                                    }
                                }
                                if (index != recentLogs.lastIndex) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}