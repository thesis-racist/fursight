package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.feature.dashboard.presentation.state.PetLogSection

@Composable
internal fun PetLogFilterBar(
    section: PetLogSection,
    query: String,
    filtersActive: Boolean,
    onSectionChange: (PetLogSection) -> Unit,
    onQueryChange: (String) -> Unit,
    onOpenFilters: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var searchOpen by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(50),
                color = colors.surfaceContainerLow
            ) {
                Row(modifier = Modifier.padding(3.dp)) {
                    PetLogSection.entries.forEach { option ->
                        val selected = section == option
                        Surface(
                            onClick = { onSectionChange(option) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50),
                            color = if (selected) colors.primary else colors.surfaceContainerLow
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    option.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            Surface(
                shape = CircleShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.52f))
            ) {
                IconButton(onClick = { searchOpen = !searchOpen }, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search logs")
                }
            }
            Surface(
                onClick = onOpenFilters,
                shape = RoundedCornerShape(50),
                color = if (filtersActive) colors.primaryContainer else colors.surface,
                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.FilterList,
                        contentDescription = if (filtersActive) "Filter logs, active" else "Filter logs",
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        "Filter",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = searchOpen,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut()
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search notes or log types") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (query.isBlank()) null else {
                    { IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    } }
                },
                singleLine = true,
                shape = RoundedCornerShape(17.dp)
            )
        }
    }
}

internal fun LogType.displayName(): String = when (this) {
    LogType.APPETITE -> "Appetite"
    LogType.STOOL -> "Stool"
    LogType.ENERGY -> "Energy"
    LogType.WEIGHT -> "Weight"
    LogType.VACCINE -> "Vaccine"
    LogType.DEWORM -> "Deworming"
    LogType.NOTES -> "Notes"
}
