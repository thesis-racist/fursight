package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.material3.Surface
import androidx.compose.material3.icons.Icons
import androidx.compose.material3.icons.filled.GridView
import androidx.compose.material3.icons.filled.ViewAgenda
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

@Composable
fun ViewToggleButton(
    current: PetViewMode,
    onChange: (PetViewMode) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceVariant,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilledTonalIconButton(
                onClick = { onChange(PetViewMode.LIST) },
                modifier = Modifier.size(42.dp),
                colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (current == PetViewMode.LIST) {
                        colors.primary.copy(alpha = 0.14f)
                    } else {
                        Color.Transparent
                    },
                    contentColor = if (current == PetViewMode.LIST) {
                        colors.primary
                    } else {
                        colors.onSurfaceVariant
                    }
                )
            ) {
                Icon(
                    imageVector = Icons.Default.ViewAgenda,
                    contentDescription = "List view"
                )
            }

            FilledTonalIconButton(
                onClick = { onChange(PetViewMode.GRID) },
                modifier = Modifier.size(42.dp),
                colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (current == PetViewMode.GRID) {
                        colors.primary.copy(alpha = 0.14f)
                    } else {
                        Color.Transparent
                    },
                    contentColor = if (current == PetViewMode.GRID) {
                        colors.primary
                    } else {
                        colors.onSurfaceVariant
                    }
                )
            ) {
                Icon(
                    imageVector = Icons.Default.GridView,
                    contentDescription = "Grid view"
                )
            }
        }
    }
}