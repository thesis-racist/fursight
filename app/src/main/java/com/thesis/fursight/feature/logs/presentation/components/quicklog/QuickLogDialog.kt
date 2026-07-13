package com.thesis.fursight.feature.logs.presentation.components.quicklog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.thesis.fursight.feature.dashboard.presentation.screen.AppetiteLevel
import com.thesis.fursight.feature.dashboard.presentation.screen.PetEmotion
import com.thesis.fursight.feature.dashboard.presentation.screen.QuickLogCategory
import com.thesis.fursight.feature.dashboard.presentation.screen.StoolLevel
import com.thesis.fursight.feature.dashboard.presentation.screen.VaccineLogAction
import com.thesis.fursight.feature.pets.domain.model.Pet

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuickLogDialog(
    pet: Pet,
    category: QuickLogCategory,
    onDismiss: () -> Unit,
    onSaveEmotion: (PetEmotion, String) -> Unit,
    onSaveAppetite: (AppetiteLevel, String) -> Unit,
    onSaveWeight: (String, String) -> Unit,
    onSaveStool: (StoolLevel, String) -> Unit,
    onSaveVaccine: (VaccineLogAction, String) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    var selectedEmotion by remember { mutableStateOf(PetEmotion.JOY) }
    var selectedAppetite by remember { mutableStateOf(AppetiteLevel.NORMAL) }
    var selectedStool by remember { mutableStateOf(StoolLevel.NORMAL) }
    var selectedVaccineAction by remember { mutableStateOf(VaccineLogAction.VACCINATED) }
    var weightText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val canSave = when (category) {
        QuickLogCategory.WEIGHT -> weightText.trim().toDoubleOrNull() != null
        else -> true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text(
                    text = when (category) {
                        QuickLogCategory.EMOTION -> "Quick Emotion Log"
                        QuickLogCategory.APPETITE -> "Quick Appetite Log"
                        QuickLogCategory.STOOL -> "Quick Stool Log"
                        QuickLogCategory.WEIGHT -> "Quick Weight Log"
                        QuickLogCategory.VACCINE -> "Quick Vaccine Log"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "For ${pet.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        },
        text = {
            Column {
                when (category) {
                    QuickLogCategory.EMOTION -> {
                        Text(
                            text = "How does ${pet.name} feel today?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        EmotionSwipeSelector(
                            pet = pet,
                            selectedEmotion = selectedEmotion,
                            onSelectedEmotion = { selectedEmotion = it }
                        )
                    }

                    QuickLogCategory.APPETITE -> {
                        Text(
                            text = "How was ${pet.name}'s appetite today?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        AppetiteSwipeSelector(
                            selected = selectedAppetite,
                            onSelected = { selectedAppetite = it }
                        )
                    }

                    QuickLogCategory.STOOL -> {
                        Text(
                            text = "How was ${pet.name}'s stool today?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        StoolSwipeSelector(
                            selected = selectedStool,
                            onSelected = { selectedStool = it }
                        )
                    }

                    QuickLogCategory.WEIGHT -> {
                        Text(
                            text = "Enter ${pet.name}'s current weight in kilograms.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { weightText = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Weight (kg)") },
                            placeholder = { Text("Example: 4.6") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(16.dp)
                        )
                    }

                    QuickLogCategory.VACCINE -> {
                        Text(
                            text = "Choose what was done for ${pet.name} today.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surfaceVariant,
                            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.22f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                VaccineLogAction.entries.forEachIndexed { index, action ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedVaccineAction = action }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = selectedVaccineAction == action,
                                            onCheckedChange = { selectedVaccineAction = action },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = colors.primary,
                                                uncheckedColor = colors.outline
                                            )
                                        )

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Text(
                                            text = action.label,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = colors.onSurface,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    if (index != VaccineLogAction.entries.lastIndex) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Optional note") },
                    placeholder = {
                        Text(
                            when (category) {
                                QuickLogCategory.EMOTION -> "Example: nervous during thunder"
                                QuickLogCategory.APPETITE -> "Example: ate half of the meal"
                                QuickLogCategory.STOOL -> "Example: happened after changing food"
                                QuickLogCategory.WEIGHT -> "Example: weighed after breakfast"
                                QuickLogCategory.VACCINE -> "Example: anti-rabies at city vet"
                            }
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (category) {
                        QuickLogCategory.EMOTION -> onSaveEmotion(selectedEmotion, note.trim())
                        QuickLogCategory.APPETITE -> onSaveAppetite(selectedAppetite, note.trim())
                        QuickLogCategory.STOOL -> onSaveStool(selectedStool, note.trim())
                        QuickLogCategory.WEIGHT -> onSaveWeight(weightText.trim(), note.trim())
                        QuickLogCategory.VACCINE -> onSaveVaccine(selectedVaccineAction, note.trim())
                    }
                },
                enabled = canSave,
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Save Log")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}