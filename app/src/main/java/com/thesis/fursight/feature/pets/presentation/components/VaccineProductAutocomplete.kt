package com.thesis.fursight.feature.pets.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.feature.pets.domain.model.VaccineProducts

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VaccineProductAutocomplete(
    value: String,
    vaccineType: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    species: Species? = null,
    required: Boolean = false
) {
    var expanded by remember(vaccineType) { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val suggestions = remember(vaccineType, value, species) {
        VaccineProducts.suggestions(vaccineType, value, species)
    }
    val showCustom = value.isNotBlank() && suggestions.none { it.equals(value.trim(), ignoreCase = true) }
    val showMenu = enabled && expanded && (suggestions.isNotEmpty() || showCustom)

    Column(modifier) {
        ExposedDropdownMenuBox(expanded = showMenu, onExpandedChange = { expanded = it }) {
            OutlinedTextField(
                value = value,
                onValueChange = { if (it.length <= 200) { onValueChange(it); expanded = true } },
                label = {
                    if (required) {
                        Row {
                            Text("Brand / product name ")
                            Text("*", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text("Brand / product name · optional")
                    }
                },
                placeholder = { Text("Start typing a product name") },
                singleLine = true,
                enabled = enabled,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { expanded = false; focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth().testTag("vaccine_product")
                    .onFocusChanged { expanded = it.isFocused }
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
            )
            ExposedDropdownMenu(expanded = showMenu, onDismissRequest = { expanded = false }) {
                suggestions.forEach { suggestion ->
                    DropdownMenuItem(
                        text = { Text(suggestion) },
                        onClick = { onValueChange(suggestion); expanded = false; focusManager.clearFocus() }
                    )
                }
                if (showCustom) DropdownMenuItem(
                    text = { Text("Use “${value.trim()}” as entered") },
                    onClick = { onValueChange(value.trim()); expanded = false; focusManager.clearFocus() }
                )
            }
        }
        Text("Copy the name from the card or sticker. You can enter a name that isn't listed.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
