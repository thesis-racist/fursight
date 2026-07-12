package com.thesis.fursight.feature.dashboard.presentation.screen

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.rememberAsyncImagePainter
import com.thesis.fursight.R
import com.thesis.fursight.feature.logs.domain.model.LogEntry
import com.thesis.fursight.feature.pets.domain.model.Pet
import com.thesis.fursight.feature.pets.domain.model.Species
import com.thesis.fursight.unrefactored.viewmodel.AppViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale
import kotlin.math.absoluteValue
import com.thesis.fursight.feature.logs.domain.model.LogType as DataLogType
import com.thesis.fursight.feature.dashboard.presentation.component.AppetiteSwipeCard
import com.thesis.fursight.feature.dashboard.presentation.component.AppetiteSwipeSelector
import com.thesis.fursight.feature.dashboard.presentation.component.CompactStatCard
import com.thesis.fursight.feature.dashboard.presentation.component.DashboardLoadingScreen
import com.thesis.fursight.feature.dashboard.presentation.component.DashboardOverviewCard
import com.thesis.fursight.feature.dashboard.presentation.component.DashboardScaffold
import com.thesis.fursight.feature.dashboard.presentation.component.EditLogDialog
import com.thesis.fursight.feature.dashboard.presentation.component.EmotionSwipeCard
import com.thesis.fursight.feature.dashboard.presentation.component.EmotionSwipeSelector
import com.thesis.fursight.feature.dashboard.presentation.component.FullScreenPetProfile
import com.thesis.fursight.feature.dashboard.presentation.component.HomeEmptyStateCard
import com.thesis.fursight.feature.dashboard.presentation.component.ModernPetGridCard
import com.thesis.fursight.feature.dashboard.presentation.component.ModernPetListCard
import com.thesis.fursight.feature.dashboard.presentation.component.PetFilterChips
import com.thesis.fursight.feature.dashboard.presentation.component.PetLogCard
import com.thesis.fursight.feature.dashboard.presentation.component.PremiumPetCardContainer
import com.thesis.fursight.feature.dashboard.presentation.component.PremiumQuickActionCard
import com.thesis.fursight.feature.dashboard.presentation.component.PremiumSectionShell
import com.thesis.fursight.feature.dashboard.presentation.component.PremiumToggleChip
import com.thesis.fursight.feature.dashboard.presentation.component.ProfileMetaChip
import com.thesis.fursight.feature.dashboard.presentation.component.QuickActionsRow
import com.thesis.fursight.feature.dashboard.presentation.component.QuickLogActionCard
import com.thesis.fursight.feature.dashboard.presentation.component.QuickLogChip
import com.thesis.fursight.feature.dashboard.presentation.component.QuickLogDialog
import com.thesis.fursight.feature.dashboard.presentation.component.QuickLogGrid
import com.thesis.fursight.feature.dashboard.presentation.component.SmallInfoBadge
import com.thesis.fursight.feature.dashboard.presentation.component.SmallStatusBadge
import com.thesis.fursight.feature.dashboard.presentation.component.StatusCheckboxRow
import com.thesis.fursight.feature.dashboard.presentation.component.StoolSwipeCard
import com.thesis.fursight.feature.dashboard.presentation.component.StoolSwipeSelector
import com.thesis.fursight.feature.dashboard.presentation.component.SwipePageIndicator
import com.thesis.fursight.feature.dashboard.presentation.component.SwipeToDeleteLogCard
import com.thesis.fursight.feature.dashboard.presentation.component.ViewToggleButton

enum class ProfileQuickLogType { Appetite, Stool, Energy, Weight, VaccineDeworm }

enum class PetViewMode {
    GRID,
    LIST
}

private enum class PetFilter {
    ALL, DOGS, CATS, VACCINATED, NEEDS_VACCINE
}

enum class QuickLogCategory {
    EMOTION,
    APPETITE,
    STOOL,
    WEIGHT,
    VACCINE
}

enum class StoolLevel(val label: String) {
    NORMAL("Normal"),
    SOFT("Soft"),
    LOOSE("Loose"),
    DIARRHEA("Diarrhea"),
    HARD("Hard"),
    BLOOD_PRESENT("Blood present"),
    MUCUS_PRESENT("Mucus present")
}

enum class PetEmotion(
    val label: String,
    val catEmoji: String,
    val dogEmoji: String
) {
    JOY("Joy", "😺", "😄"),
    FEAR("Fear", "😿", "😨"),
    ANGER("Anger", "😾", "😠"),
    ANXIETY("Anxiety", "🙀", "😬"),
    LOVE("Affection", "😻", "🥰")
}

private fun energyIconResForSpecies(species: Species): Int = when (species) {
    Species.DOG -> R.drawable.ic_energy_dog
    Species.CAT -> R.drawable.ic_energy_cat
}

private fun appetiteIconFromNote(note: String): Int {
    val value = note.lowercase()
    return when {
        "very poor" in value -> R.drawable.ic_appetite_very_poor
        "very good" in value -> R.drawable.ic_appetite_very_good
        "low" in value -> R.drawable.ic_appetite_low
        "good" in value -> R.drawable.ic_appetite_good
        "normal" in value -> R.drawable.ic_appetite_normal
        else -> R.drawable.ic_appetite_normal
    }
}

private fun stoolIconFromNote(note: String): Int {
    val value = note.lowercase()
    return when {
        "blood" in value -> R.drawable.ic_stool_blood
        "mucus" in value -> R.drawable.ic_stool_mucus
        "diarrhea" in value -> R.drawable.ic_stool_diarrhea
        "loose" in value -> R.drawable.ic_stool_loose
        "soft" in value -> R.drawable.ic_stool_soft
        "hard" in value -> R.drawable.ic_stool_hard
        "normal" in value -> R.drawable.ic_stool_normal
        else -> R.drawable.ic_stool_normal
    }
}

private fun energyEmotionIconFromNote(note: String, species: Species): Int {
    val value = note.lowercase()
    return when (species) {
        Species.CAT -> when {
            "joy" in value -> R.drawable.cat_joy
            "fear" in value || "sad" in value -> R.drawable.cat_sad
            "anger" in value -> R.drawable.cat_anger
            "anxiety" in value -> R.drawable.cat_anxiety
            "love" in value || "affection" in value -> R.drawable.cat_love
            else -> energyIconResForSpecies(species)
        }
        Species.DOG -> when {
            "joy" in value -> R.drawable.dog_joy
            "fear" in value || "sad" in value -> R.drawable.dog_sad
            "anger" in value -> R.drawable.dog_anger
            "anxiety" in value -> R.drawable.dog_anxiety
            "love" in value || "affection" in value -> R.drawable.dog_love
            else -> energyIconResForSpecies(species)
        }
    }
}

enum class AppetiteLevel(
    val label: String,
    val score: Int
) {
    VERY_POOR("Very poor", 1),
    LOW("Low", 2),
    NORMAL("Normal", 3),
    GOOD("Good", 4),
    VERY_GOOD("Very good", 5)
}

enum class VaccineLogAction(val label: String) {
    VACCINATED("Vaccinated"),
    DEWORMED("Dewormed")
}

private data class EmotionUiModel(
    val emotion: PetEmotion,
    val title: String,
    val description: String,
    val accent: Color
)

private data class AppetiteUiModel(
    val level: AppetiteLevel,
    val title: String,
    val subtitle: String,
    @DrawableRes val iconRes: Int
)

private data class StoolUiModel(
    val level: StoolLevel,
    val title: String,
    val subtitle: String,
    @DrawableRes val iconRes: Int
)

private fun emotionUiModel(emotion: PetEmotion): EmotionUiModel = when (emotion) {
    PetEmotion.JOY -> EmotionUiModel(
        emotion = emotion,
        title = "Joy",
        description = "Playful, relaxed, and feeling good.",
        accent = Color(0xFFFFC857)
    )
    PetEmotion.FEAR -> EmotionUiModel(
        emotion = emotion,
        title = "Fear",
        description = "Sad, uneasy, or needing comfort.",
        accent = Color(0xFF7AA2F7)
    )
    PetEmotion.ANGER -> EmotionUiModel(
        emotion = emotion,
        title = "Anger",
        description = "Irritated, defensive, or tense.",
        accent = Color(0xFFE57373)
    )
    PetEmotion.ANXIETY -> EmotionUiModel(
        emotion = emotion,
        title = "Anxiety",
        description = "Restless, worried, or stressed.",
        accent = Color(0xFF9FA8DA)
    )
    PetEmotion.LOVE -> EmotionUiModel(
        emotion = emotion,
        title = "Affection",
        description = "Clingy, sweet, and seeking comfort.",
        accent = Color(0xFFF48FB1)
    )
}

private fun appetiteUiModel(level: AppetiteLevel): AppetiteUiModel = when (level) {
    AppetiteLevel.VERY_POOR -> AppetiteUiModel(
        level = level,
        title = "Very poor",
        subtitle = "Barely ate or refused food",
        iconRes = R.drawable.ic_appetite_very_poor
    )
    AppetiteLevel.LOW -> AppetiteUiModel(
        level = level,
        title = "Low",
        subtitle = "Ate only a small amount",
        iconRes = R.drawable.ic_appetite_low
    )
    AppetiteLevel.NORMAL -> AppetiteUiModel(
        level = level,
        title = "Normal",
        subtitle = "Usual appetite today",
        iconRes = R.drawable.ic_appetite_normal
    )
    AppetiteLevel.GOOD -> AppetiteUiModel(
        level = level,
        title = "Good",
        subtitle = "Ate well without concern",
        iconRes = R.drawable.ic_appetite_good
    )
    AppetiteLevel.VERY_GOOD -> AppetiteUiModel(
        level = level,
        title = "Very good",
        subtitle = "Strong appetite today",
        iconRes = R.drawable.ic_appetite_very_good
    )
}

private fun stoolUiModel(level: StoolLevel): StoolUiModel = when (level) {
    StoolLevel.NORMAL -> StoolUiModel(
        level = level,
        title = "Normal",
        subtitle = "Healthy and expected",
        iconRes = R.drawable.ic_stool_normal
    )
    StoolLevel.SOFT -> StoolUiModel(
        level = level,
        title = "Soft",
        subtitle = "Softer than usual",
        iconRes = R.drawable.ic_stool_soft
    )
    StoolLevel.LOOSE -> StoolUiModel(
        level = level,
        title = "Loose",
        subtitle = "Less formed than normal",
        iconRes = R.drawable.ic_stool_loose
    )
    StoolLevel.DIARRHEA -> StoolUiModel(
        level = level,
        title = "Diarrhea",
        subtitle = "Watery or frequent stool",
        iconRes = R.drawable.ic_stool_diarrhea
    )
    StoolLevel.HARD -> StoolUiModel(
        level = level,
        title = "Hard",
        subtitle = "Dry or difficult to pass",
        iconRes = R.drawable.ic_stool_hard
    )
    StoolLevel.BLOOD_PRESENT -> StoolUiModel(
        level = level,
        title = "Blood present",
        subtitle = "Visible blood noticed",
        iconRes = R.drawable.ic_stool_blood
    )
    StoolLevel.MUCUS_PRESENT -> StoolUiModel(
        level = level,
        title = "Mucus present",
        subtitle = "Visible mucus noticed",
        iconRes = R.drawable.ic_stool_mucus
    )
}

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onGoManage: () -> Unit,
    onOpenAi: () -> Unit,
    onFindVet: () -> Unit,
    onOpenCalendar: () -> Unit,
    viewMode: PetViewMode,
    onViewModeChange: (PetViewMode) -> Unit
) {
    val state by vm.state.collectAsState()
    val colors = MaterialTheme.colorScheme
    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            colors.background,
            colors.surfaceContainerLowest,
            colors.background
        )
    )

    var selectedFilter by remember { mutableStateOf(PetFilter.ALL) }
    var selectedPet by remember { mutableStateOf<Pet?>(null) }
    var quickLogPet by remember { mutableStateOf<Pet?>(null) }
    var quickLogCategory by remember { mutableStateOf<QuickLogCategory?>(null) }
    var editingLog by remember { mutableStateOf<LogEntry?>(null) }
    var permissionsAsked by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {}

    val photosPermission =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES
        else Manifest.permission.READ_EXTERNAL_STORAGE

    val photosLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {}

    LaunchedEffect(Unit) {
        if (!permissionsAsked) {
            locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            photosLauncher.launch(photosPermission)
            permissionsAsked = true
        }
    }

    val vaccinesDue = state.pets.count { !it.vaccinated }

    val attentionNeeded = remember(state.logs, state.pets) {
        val recentLogs = state.logs.filter { entry ->
            entry.date >= LocalDate.now().minusDays(7)
        }

        val flaggedLogsCount = recentLogs.count { entry ->
            when (entry.type) {
                DataLogType.APPETITE -> {
                    entry.note.contains("very poor", ignoreCase = true) ||
                            entry.note.contains("low", ignoreCase = true)
                }
                DataLogType.STOOL -> {
                    entry.note.contains("diarrhea", ignoreCase = true) ||
                            entry.note.contains("blood", ignoreCase = true) ||
                            entry.note.contains("mucus", ignoreCase = true) ||
                            entry.note.contains("loose", ignoreCase = true)
                }
                DataLogType.ENERGY -> {
                    entry.note.contains("fear", ignoreCase = true) ||
                            entry.note.contains("anxiety", ignoreCase = true) ||
                            entry.note.contains("anger", ignoreCase = true)
                }
                else -> false
            }
        }

        vaccinesDue + flaggedLogsCount
    }

    val recommendationState = remember(state.pets, state.logs) {
        buildRecommendationHeroState(state.pets, state.logs)
    }

    val filteredPets = remember(state.pets, selectedFilter) {
        when (selectedFilter) {
            PetFilter.ALL -> state.pets
            PetFilter.DOGS -> state.pets.filter { it.species == Species.DOG }
            PetFilter.CATS -> state.pets.filter { it.species == Species.CAT }
            PetFilter.VACCINATED -> state.pets.filter { it.vaccinated }
            PetFilter.NEEDS_VACCINE -> state.pets.filter { !it.vaccinated }
        }
    }

    val gridRows = remember(filteredPets) { filteredPets.chunked(2) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        Scaffold(
            containerColor = Color.Transparent
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {


                item {
                    AccurateAiRecommendationHeroCard(
                        state = recommendationState,
                        onOpenRecommendation = onOpenAi,
                        onOpenRecords = onOpenCalendar
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }

                item {
                    SlimPetCareOverviewCard(
                        petCount = state.pets.size,
                        attentionNeeded = attentionNeeded,
                        dueVaccines = vaccinesDue
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }

                item {
                    QuickActionsRow(
                        onRecords = onOpenCalendar,
                        onFindVet = onFindVet,
                        onAiCare = onOpenAi
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }

                item {
                    PremiumSectionShell {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pets",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = "${filteredPets.size} visible",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }

                            ViewToggleButton(
                                current = viewMode,
                                onChange = onViewModeChange
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            TextButton(onClick = onGoManage) {
                                Text("Manage")
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        PetFilterChips(
                            selected = selectedFilter,
                            onSelected = { selectedFilter = it }
                        )
                    }
                }

                when {
                    state.pets.isEmpty() -> {
                        item {
                            HomeEmptyStateCard(
                                title = "No pets added yet",
                                subtitle = "Add your first dog or cat to begin tracking care and logs.",
                                onGoManage = onGoManage
                            )
                        }
                    }

                    filteredPets.isEmpty() -> {
                        item {
                            HomeEmptyStateCard(
                                title = "No matching pets",
                                subtitle = "Try another filter to view more pets.",
                                onGoManage = null
                            )
                        }
                    }

                    viewMode == PetViewMode.LIST -> {
                        items(filteredPets, key = { it.id }) { pet ->
                            ModernPetListCard(
                                pet = pet,
                                onClick = {
                                    vm.selectPet(pet.id)
                                    selectedPet = pet
                                }
                            )
                        }
                    }

                    else -> {
                        items(gridRows) { rowPets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowPets.forEach { pet ->
                                    ModernPetGridCard(
                                        pet = pet,
                                        onClick = {
                                            vm.selectPet(pet.id)
                                            selectedPet = pet
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                if (rowPets.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedPet?.let { pet ->
        val latestPet = state.pets.find { it.id == pet.id } ?: pet
        FullScreenPetProfile(
            pet = latestPet,
            vm = vm,
            onClose = { selectedPet = null },
            onEditLog = { editingLog = it },
            onDeleteLog = { vm.deleteLog(it.id) },
            onLogClick = { logType ->
                when (logType) {
                    ProfileQuickLogType.Appetite -> {
                        quickLogPet = pet
                        quickLogCategory = QuickLogCategory.APPETITE
                    }
                    ProfileQuickLogType.Energy -> {
                        quickLogPet = pet
                        quickLogCategory = QuickLogCategory.EMOTION
                    }
                    ProfileQuickLogType.Weight -> {
                        quickLogPet = pet
                        quickLogCategory = QuickLogCategory.WEIGHT
                    }
                    ProfileQuickLogType.VaccineDeworm -> {
                        quickLogPet = pet
                        quickLogCategory = QuickLogCategory.VACCINE
                    }
                    ProfileQuickLogType.Stool -> {
                        quickLogPet = pet
                        quickLogCategory = QuickLogCategory.STOOL
                    }
                }
            }
        )
    }

    quickLogPet?.let { pet ->
        val latestPet = state.pets.find { it.id == pet.id } ?: pet
        quickLogCategory?.let { category ->
            QuickLogDialog(
                pet = latestPet,
                category = category,
                onDismiss = {
                    quickLogPet = null
                    quickLogCategory = null
                },
                onSaveEmotion = { emotion, note ->
                    val speciesLabel = if (pet.species == Species.CAT) "cat" else "dog"
                    val emoji = if (pet.species == Species.CAT) emotion.catEmoji else emotion.dogEmoji
                    val finalNote = "$emoji ${emotion.label} ($speciesLabel)${if (note.isNotBlank()) " • $note" else ""}"

                    vm.addLog(
                        petId = pet.id,
                        date = LocalDate.now(),
                        type = DataLogType.ENERGY,
                        note = finalNote
                    )

                    quickLogPet = null
                    quickLogCategory = null
                },
                onSaveAppetite = { appetite, note ->
                    val finalNote = "${appetite.label} (${appetite.score}/5)${if (note.isNotBlank()) " • $note" else ""}"

                    vm.addLog(
                        petId = pet.id,
                        date = LocalDate.now(),
                        type = DataLogType.APPETITE,
                        note = finalNote
                    )

                    quickLogPet = null
                    quickLogCategory = null
                },
                onSaveWeight = { weightText, note ->
                    val weightValue = weightText.toDoubleOrNull()
                    if (weightValue != null) {
                        val finalNote = "${weightText} kg${if (note.isNotBlank()) " • $note" else ""}"

                        vm.addLog(
                            petId = latestPet.id,
                            date = LocalDate.now(),
                            type = DataLogType.WEIGHT,
                            note = finalNote
                        )

                        vm.updatePet(latestPet.copy(weightKg = weightValue))
                    }

                    quickLogPet = null
                    quickLogCategory = null
                },
                onSaveStool = { stool, note ->
                    val finalNote = "${stool.label}${if (note.isNotBlank()) " • $note" else ""}"

                    vm.addLog(
                        petId = latestPet.id,
                        date = LocalDate.now(),
                        type = DataLogType.STOOL,
                        note = finalNote
                    )

                    quickLogPet = null
                    quickLogCategory = null
                },
                onSaveVaccine = { action, note ->
                    val finalNote = "${action.label} today${if (note.isNotBlank()) " • $note" else ""}"
                    val dataType = when (action) {
                        VaccineLogAction.VACCINATED -> DataLogType.VACCINE
                        VaccineLogAction.DEWORMED -> DataLogType.DEWORM
                    }

                    vm.addLog(
                        petId = latestPet.id,
                        date = LocalDate.now(),
                        type = dataType,
                        note = finalNote
                    )

                    if (action == VaccineLogAction.VACCINATED && !latestPet.vaccinated) {
                        vm.updatePet(latestPet.copy(vaccinated = true))
                    }

                    quickLogPet = null
                    quickLogCategory = null
                }
            )
        }
    }

    editingLog?.let { log ->
        EditLogDialog(
            log = log,
            onDismiss = { editingLog = null },
            onSave = { updatedNote ->
                vm.updateLog(log.copy(note = updatedNote))
                editingLog = null
            }
        )
    }
}

private fun formatLogDate(createdAtMillis: Long): String {
    val dateTime = Instant.ofEpochMilli(createdAtMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDateTime()

    return dateTime.format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
}

private fun formatLogTime(createdAtMillis: Long): String {
    val dateTime = Instant.ofEpochMilli(createdAtMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDateTime()

    return dateTime.format(DateTimeFormatter.ofPattern("h:mm a"))
}

private fun emotionImageRes(
    pet: Pet,
    emotion: PetEmotion
): Int {
    return when (pet.species) {
        Species.CAT -> when (emotion) {
            PetEmotion.JOY -> R.drawable.cat_joy
            PetEmotion.FEAR -> R.drawable.cat_sad
            PetEmotion.ANGER -> R.drawable.cat_anger
            PetEmotion.ANXIETY -> R.drawable.cat_anxiety
            PetEmotion.LOVE -> R.drawable.cat_love
        }

        Species.DOG -> when (emotion) {
            PetEmotion.JOY -> R.drawable.dog_joy
            PetEmotion.FEAR -> R.drawable.dog_sad
            PetEmotion.ANGER -> R.drawable.dog_anger
            PetEmotion.ANXIETY -> R.drawable.dog_anxiety
            PetEmotion.LOVE -> R.drawable.dog_love
        }
    }
}

private fun formatShortBirthDate(birthDateMillis: Long): String {
    val calendar = Calendar.getInstance().apply {
        timeInMillis = birthDateMillis
    }
    val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val month = monthNames[calendar.get(Calendar.MONTH)]
    val day = calendar.get(Calendar.DAY_OF_MONTH)
    val year = calendar.get(Calendar.YEAR)
    return "$month $day, $year"
}

private fun formatPetAge(birthDateMillis: Long): String {
    val birthCalendar = Calendar.getInstance().apply {
        timeInMillis = birthDateMillis
    }
    val todayCalendar = Calendar.getInstance()

    var years = todayCalendar.get(Calendar.YEAR) - birthCalendar.get(Calendar.YEAR)
    var months = todayCalendar.get(Calendar.MONTH) - birthCalendar.get(Calendar.MONTH)
    val days = todayCalendar.get(Calendar.DAY_OF_MONTH) - birthCalendar.get(Calendar.DAY_OF_MONTH)

    if (days < 0) {
        months -= 1
    }

    if (months < 0) {
        years -= 1
        months += 12
    }

    if (years < 0) years = 0

    return if (years == 0) {
        when {
            months <= 0 -> "0 mo"
            months == 1 -> "1 mo"
            else -> "$months mos"
        }
    } else {
        if (months <= 0) {
            if (years == 1) "1 yr" else "$years yrs"
        } else {
            val yearsText = if (years == 1) "1 yr" else "$years yrs"
            val monthsText = if (months == 1) "1 mo" else "$months mos"
            "$yearsText $monthsText"
        }
    }
}