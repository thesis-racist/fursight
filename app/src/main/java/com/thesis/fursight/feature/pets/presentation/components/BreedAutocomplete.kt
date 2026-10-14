
package com.thesis.fursight.feature.pets.presentation.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp

private const val MAX_BREED_SUGGESTIONS = 10

internal fun breedSuggestions(
    query: String,
    options: List<String>,
    limit: Int = MAX_BREED_SUGGESTIONS
): List<String> {
    val trimmedQuery = query.trim()
    if (trimmedQuery.isEmpty()) return options.take(limit)
    return options
        .filter { option -> option.startsWith(trimmedQuery, ignoreCase = true) }
        .take(limit)
}

internal fun syncBreedFieldValue(
    current: TextFieldValue,
    externalText: String
): TextFieldValue {
    if (current.text == externalText) {
        return current
    }
    return TextFieldValue(
        text = externalText,
        selection = TextRange(externalText.length)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BreedAutocomplete(
    label: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var fieldValue by remember { mutableStateOf(syncBreedFieldValue(TextFieldValue(), value)) }

    LaunchedEffect(value) {
        fieldValue = syncBreedFieldValue(fieldValue, value)
    }

    val suggestions = remember(fieldValue.text, options) {
        breedSuggestions(fieldValue.text, options)
    }

    ExposedDropdownMenuBox(
        expanded = expanded && suggestions.isNotEmpty(),
        onExpandedChange = {
            if (it) expanded = true
        }
    ) {
        OutlinedTextField(
            value = fieldValue,
            onValueChange = {
                fieldValue = it
                onValueChange(it.text)
                expanded = true
            },
            label = { Text(label) },
            singleLine = true,
            modifier = Modifier
                .onFocusChanged { focus ->
                    if (focus.isFocused) expanded = true
                }
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                .fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        )

        ExposedDropdownMenu(
            expanded = expanded && suggestions.isNotEmpty(),
            onDismissRequest = { expanded = false }
        ) {
            suggestions.forEach { suggestion ->
                DropdownMenuItem(
                    text = { Text(suggestion) },
                    onClick = {
                        onValueChange(suggestion)
                        expanded = false
                    }
                )
            }
        }
    }
}