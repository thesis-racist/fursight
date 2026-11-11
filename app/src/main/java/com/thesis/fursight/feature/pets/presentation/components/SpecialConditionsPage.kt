package com.thesis.fursight.feature.pets.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Accessible
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.ui.theme.FursightTheme
import com.thesis.fursight.feature.pets.domain.model.ConditionCategory
import com.thesis.fursight.feature.pets.domain.model.ConditionSeverity
import com.thesis.fursight.feature.pets.domain.model.MAX_CONDITION_AVOID_LENGTH
import com.thesis.fursight.feature.pets.domain.model.MAX_CONDITION_NAME_LENGTH
import com.thesis.fursight.feature.pets.domain.model.MAX_CONDITION_NOTES_LENGTH
import com.thesis.fursight.feature.pets.domain.model.PetCondition
import java.time.LocalDate
import java.util.UUID

internal fun ConditionCategory.icon(): ImageVector = when (this) {
    ConditionCategory.ALLERGY -> Icons.Rounded.Warning
    ConditionCategory.CHRONIC -> Icons.Rounded.Favorite
    ConditionCategory.DIET -> Icons.Rounded.Restaurant
    ConditionCategory.MOBILITY -> Icons.Rounded.Accessible
    ConditionCategory.BEHAVIOUR -> Icons.Rounded.Psychology
    ConditionCategory.OTHER -> Icons.Rounded.Info
}

/** Special conditions: allergies, chronic illnesses, diet, mobility and handling needs. */
@Composable
internal fun SpecialConditionsPage(
    pet: Pet,
    conditions: List<PetCondition>,
    isLoading: Boolean,
    isSaving: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onSave: (PetCondition, isNew: Boolean, onSaved: () -> Unit) -> Unit,
    onDelete: (PetCondition, onDeleted: () -> Unit) -> Unit,
    onClearError: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var editing by remember { mutableStateOf<PetCondition?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<PetCondition?>(null) }
    val active = conditions.filter { it.isActive }
    val resolved = conditions.filterNot { it.isActive }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("special_conditions_page"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "add") {
            Button(onClick = { onClearError(); adding = true }, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add allergy or condition")
            }
        }
        item(key = "intro") {
            PassportHint("Things to always keep in mind for ${pet.name}. Active conditions show on the pet profile " +
                "and help FurSight AI avoid unsafe suggestions.")
        }
        when {
            isLoading && conditions.isEmpty() -> item(key = "loading") {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            errorMessage != null && conditions.isEmpty() -> item(key = "error") {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(errorMessage, color = colors.onSurfaceVariant)
                    OutlinedButton(onClick = onRetry) { Text("Try again") }
                }
            }
            conditions.isEmpty() -> item(key = "empty") {
                Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("No special conditions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    PassportHint("Add allergies, long-term illnesses, diet needs or handling notes.")
                }
            }
            else -> {
                if (active.isNotEmpty()) {
                    item(key = "active_title") { PassportSectionLabel("Active") }
                    items(active, key = { it.id }) { condition ->
                        ConditionCard(condition) { onClearError(); editing = condition }
                    }
                }
                if (resolved.isNotEmpty()) {
                    item(key = "resolved_title") { PassportSectionLabel("No longer active", Modifier.padding(top = 8.dp)) }
                    items(resolved, key = { it.id }) { condition ->
                        ConditionCard(condition) { onClearError(); editing = condition }
                    }
                }
            }
        }
    }

    if (adding || editing != null) {
        ConditionForm(
            pet = pet, condition = editing, isSaving = isSaving, errorMessage = errorMessage,
            onDismiss = { adding = false; editing = null; onClearError() },
            onSave = { condition -> onSave(condition, editing == null) { adding = false; editing = null } },
            onDelete = editing?.let { current -> { deleting = current } }
        )
    }
    deleting?.let { condition ->
        AlertDialog(
            onDismissRequest = { if (!isSaving) deleting = null },
            title = { Text("Delete \"${condition.name}\"?") },
            text = { Text("If it no longer applies, you can mark it as no longer active instead and keep it on record.") },
            confirmButton = {
                TextButton(enabled = !isSaving, onClick = {
                    onDelete(condition) { deleting = null; editing = null }
                }) { Text("Delete", color = colors.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }, enabled = !isSaving) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ConditionCard(condition: PetCondition, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val status = FursightTheme.colors
    val accent = when {
        !condition.isActive -> colors.outlineVariant
        condition.severity == ConditionSeverity.SEVERE -> status.attention
        condition.category == ConditionCategory.ALLERGY -> status.warning
        else -> colors.primary
    }
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
        color = colors.surface, border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center) {
                Icon(condition.category.icon(), contentDescription = null, tint = accent)
            }
            Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(condition.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(listOfNotNull(condition.category.label, condition.severity?.label,
                    condition.sinceOn?.let { "since ${it.format(PassportDateFormat)}" }).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                if (condition.avoid.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                        Text(" Avoid: ${condition.avoid}", style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (condition.isActive) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(13.dp),
                            tint = if (condition.shareWithAi) colors.primary else colors.onSurfaceVariant)
                        Text(if (condition.shareWithAi) " Shared with FurSight AI" else " Not shared with FurSight AI",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (condition.shareWithAi) colors.primary else colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConditionForm(
    pet: Pet,
    condition: PetCondition?,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (PetCondition) -> Unit,
    onDelete: (() -> Unit)?
) {
    val colors = MaterialTheme.colorScheme
    var category by rememberSaveable { mutableStateOf(condition?.category ?: ConditionCategory.ALLERGY) }
    var name by rememberSaveable { mutableStateOf(condition?.name.orEmpty()) }
    var severity by rememberSaveable { mutableStateOf(condition?.severity) }
    var since by rememberSaveable { mutableStateOf(condition?.sinceOn?.toString()) }
    var active by rememberSaveable { mutableStateOf(condition?.isActive ?: true) }
    var avoid by rememberSaveable { mutableStateOf(condition?.avoid.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(condition?.notes.orEmpty()) }
    var share by rememberSaveable { mutableStateOf(condition?.shareWithAi ?: true) }

    Dialog(onDismissRequest = { if (!isSaving) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(colors.background).statusBarsPadding().navigationBarsPadding().imePadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss, enabled = !isSaving) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(if (condition == null) "Add special condition" else "Edit condition", modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (onDelete != null) {
                    IconButton(onClick = onDelete, enabled = !isSaving) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete condition", tint = colors.error)
                    }
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                verticalArrangement = FieldSpacing) {
                PassportSectionLabel("Type")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConditionCategory.entries.forEach { option ->
                        FilterChip(selected = option == category, onClick = { category = option },
                            label = { Text(option.label) },
                            leadingIcon = { Icon(option.icon(), contentDescription = null, modifier = Modifier.size(18.dp)) })
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it.take(MAX_CONDITION_NAME_LENGTH) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Name") },
                    placeholder = { Text(if (category == ConditionCategory.ALLERGY) "e.g. Chicken allergy" else "e.g. Hip dysplasia") },
                    shape = RoundedCornerShape(16.dp))
                PassportSectionLabel("Severity")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConditionSeverity.entries.forEach { option ->
                        FilterChip(selected = severity == option, onClick = { severity = if (severity == option) null else option },
                            label = { Text(option.label) })
                    }
                }
                PassportDateField("Since", since?.let(LocalDate::parse), "Optional", onPick = { since = it.toString() },
                    max = LocalDate.now(), onClear = { since = null })
                OutlinedTextField(value = avoid, onValueChange = { avoid = it.take(MAX_CONDITION_AVOID_LENGTH) },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Keep away from (optional)") },
                    placeholder = { Text("e.g. chicken, beef, grass pollen") }, shape = RoundedCornerShape(16.dp))
                OutlinedTextField(value = notes, onValueChange = { notes = it.take(MAX_CONDITION_NOTES_LENGTH) },
                    modifier = Modifier.fillMaxWidth(), minLines = 3, maxLines = 6,
                    label = { Text("Notes (optional)") }, shape = RoundedCornerShape(16.dp))
                SwitchRow("Still active", "Turn off when ${pet.name} no longer has this. It stays on record.", active) {
                    active = it
                }
                SwitchRow("Share with FurSight AI",
                    "FurSight AI uses this to keep its advice safe, for example avoiding foods ${pet.name} is allergic to.",
                    share) { share = it }
                errorMessage?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall) }
            }
            Surface(color = colors.surface, shadowElevation = 6.dp) {
                Button(
                    onClick = {
                        onSave(PetCondition(
                            id = condition?.id ?: UUID.randomUUID().toString(), petId = pet.id, category = category,
                            name = name.trim(), severity = severity, sinceOn = since?.let(LocalDate::parse),
                            isActive = active, avoid = avoid, notes = notes, shareWithAi = share
                        ))
                    },
                    enabled = name.isNotBlank() && !isSaving,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    shape = RoundedCornerShape(17.dp)
                ) { Text(if (isSaving) "Saving…" else if (condition == null) "Save condition" else "Save changes") }
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            PassportHint(description)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
