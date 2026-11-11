package com.thesis.fursight.core.ui.logging.quicklog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.ui.logging.formatLogTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The owner's own words in a saved note: the part after the generated "Label • " prefix. */
internal fun ownNote(log: LogEntry): String {
    val raw = log.note.trim()
    val separator = raw.indexOf('•')
    return if (separator >= 0) raw.substring(separator + 1).trim() else ""
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PremiumQuickLogSheet(
    pet: Pet,
    category: QuickLogCategory,
    onDismiss: () -> Unit,
    onSaveEmotion: (PetEmotion, String) -> Unit,
    onSaveAppetite: (AppetiteLevel, String) -> Unit,
    onSaveWeight: (String, String) -> Unit,
    onSaveStool: (StoolLevel, String) -> Unit,
    onSaveVaccine: (VaccineLogAction, String) -> Unit,
    recommendation: String? = null,
    onAskAi: (() -> Unit)? = null,
    /** When set, the sheet edits this saved log: its value and note start filled in. */
    editing: LogEntry? = null
) {
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val code = editing?.categoryCode
    var emotion by remember { mutableStateOf(PetEmotion.entries.firstOrNull { it.name == code } ?: PetEmotion.JOY) }
    var appetite by remember { mutableStateOf(AppetiteLevel.entries.firstOrNull { it.name == code } ?: AppetiteLevel.NORMAL) }
    var stool by remember { mutableStateOf(StoolLevel.entries.firstOrNull { it.name == code } ?: StoolLevel.NORMAL) }
    var vaccineAction by remember { mutableStateOf(VaccineLogAction.VACCINATED) }
    var weight by remember {
        mutableStateOf(editing?.numericValue?.takeIf { editing.type == LogType.WEIGHT }
            ?.let { String.format(Locale.US, "%.1f", it) }.orEmpty())
    }
    var note by remember { mutableStateOf(editing?.let(::ownNote).orEmpty()) }
    // Nothing is pre-chosen for a new log: a one-tap save must never record a healthy value the
    // owner did not pick. An edit starts from the value that was already saved.
    var picked by remember { mutableStateOf(editing != null) }
    val needsPick = category == QuickLogCategory.EMOTION ||
        category == QuickLogCategory.APPETITE || category == QuickLogCategory.STOOL
    val canSave = when (category) {
        QuickLogCategory.WEIGHT -> weight.trim().toDoubleOrNull()?.let { it > 0.0 } == true
        else -> !needsPick || picked
    }
    val pickedLabel = when (category) {
        QuickLogCategory.EMOTION -> emotion.label
        QuickLogCategory.APPETITE -> appetite.label
        QuickLogCategory.STOOL -> stool.label
        else -> null
    }
    val categoryName = when (category) {
        QuickLogCategory.EMOTION -> "Energy & mood"
        QuickLogCategory.APPETITE -> "Appetite"
        QuickLogCategory.STOOL -> "Stool"
        QuickLogCategory.WEIGHT -> "Weight"
        QuickLogCategory.VACCINE -> "Vaccine & deworming"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = null
    ) {
        Column(modifier = Modifier.fillMaxWidth().imePadding().fillMaxHeight(0.88f)) {
            Box(
                modifier = Modifier.padding(top = 10.dp).size(width = 38.dp, height = 5.dp)
                    .align(Alignment.CenterHorizontally)
                    .background(colors.outlineVariant, CircleShape)
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 22.dp, bottom = 10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (editing != null) "Edit ${categoryName.lowercase()}" else "$categoryName update",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        when {
                            editing != null -> "For ${pet.name} · " +
                                editing.date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())) +
                                " · " + formatLogTime(editing)
                            category == QuickLogCategory.VACCINE -> "For ${pet.name}"
                            else -> "For ${pet.name} · Today"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close update")
                }
            }
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                recommendation?.let { advice ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.primaryContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "💡 Recommendation",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.onPrimaryContainer
                            )
                            Text(
                                advice,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onPrimaryContainer
                            )
                            if (onAskAi != null) {
                                TextButton(
                                    onClick = onAskAi,
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text("Ask FurSight AI", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                Text(
                    if (editing != null) when (category) {
                        QuickLogCategory.WEIGHT -> "Correct the weight saved for this day."
                        else -> "Choose what this log should say instead."
                    } else when (category) {
                        QuickLogCategory.EMOTION -> "How is ${pet.name} feeling today?"
                        QuickLogCategory.APPETITE -> "How was ${pet.name}'s appetite?"
                        QuickLogCategory.STOOL -> "How was ${pet.name}'s stool?"
                        QuickLogCategory.WEIGHT -> "Record ${pet.name}'s current weight."
                        QuickLogCategory.VACCINE -> "What care would you like to record for ${pet.name}?"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                when (category) {
                    QuickLogCategory.EMOTION -> EmotionSwipeSelector(
                        pet = pet, selectedEmotion = emotion, onSelectedEmotion = { emotion = it },
                        onPick = { picked = true }
                    )
                    QuickLogCategory.APPETITE -> AppetiteSwipeSelector(
                        selected = appetite, onSelected = { appetite = it },
                        onPick = { picked = true }
                    )
                    QuickLogCategory.STOOL -> StoolSwipeSelector(
                        selected = stool, onSelected = { stool = it },
                        onPick = { picked = true }
                    )
                    QuickLogCategory.WEIGHT -> OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Weight in kilograms") },
                        placeholder = { Text("Example: 4.6") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp)
                    )
                    QuickLogCategory.VACCINE -> Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VaccineLogAction.entries.forEach { action ->
                            val selected = vaccineAction == action
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable { vaccineAction = action },
                                shape = RoundedCornerShape(17.dp),
                                color = if (selected) colors.primaryContainer else colors.surfaceContainerLow,
                                border = BorderStroke(1.dp,
                                    if (selected) colors.primary else colors.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = selected, onClick = { vaccineAction = action })
                                    Spacer(Modifier.width(8.dp))
                                    Text(action.label, style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(LogDraft.MAX_NOTE_LENGTH - 100) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Optional note") },
                    placeholder = { Text("Add context you may want to remember") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(18.dp)
                )
                Spacer(Modifier.height(8.dp))
            }
            Surface(color = colors.surface, shadowElevation = 6.dp) {
                Button(
                    onClick = {
                        when (category) {
                            QuickLogCategory.EMOTION -> onSaveEmotion(emotion, note.trim())
                            QuickLogCategory.APPETITE -> onSaveAppetite(appetite, note.trim())
                            QuickLogCategory.STOOL -> onSaveStool(stool, note.trim())
                            QuickLogCategory.WEIGHT -> onSaveWeight(weight.trim(), note.trim())
                            QuickLogCategory.VACCINE -> onSaveVaccine(vaccineAction, note.trim())
                        }
                    },
                    enabled = canSave,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    shape = RoundedCornerShape(17.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null)
                    Text(
                        when {
                            category == QuickLogCategory.VACCINE &&
                                vaccineAction == VaccineLogAction.VACCINATED -> "Choose vaccine"
                            needsPick && !picked -> "Swipe or tap to choose"
                            editing != null && pickedLabel != null -> "Save changes · $pickedLabel"
                            editing != null -> "Save changes"
                            pickedLabel != null -> "Save · $pickedLabel"
                            else -> "Save update"
                        },
                        modifier = Modifier.padding(start = 7.dp)
                    )
                }
            }
        }
    }
}
