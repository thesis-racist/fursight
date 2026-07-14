package com.thesis.fursight.feature.pets.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.pets.presentation.state.ManagePetsViewMode

@Composable
internal fun ViewModeToggle(
    viewMode: ManagePetsViewMode,
    onViewModeChange: (ManagePetsViewMode) -> Unit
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
                onClick = { onViewModeChange(ManagePetsViewMode.LIST) },
                modifier = Modifier.size(42.dp),
                colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (viewMode == ManagePetsViewMode.LIST) {
                        colors.primary.copy(alpha = 0.14f)
                    } else {
                        Color.Transparent
                    },
                    contentColor = if (viewMode == ManagePetsViewMode.LIST) {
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
                onClick = { onViewModeChange(ManagePetsViewMode.GRID) },
                modifier = Modifier.size(42.dp),
                colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (viewMode == ManagePetsViewMode.GRID) {
                        colors.primary.copy(alpha = 0.14f)
                    } else {
                        Color.Transparent
                    },
                    contentColor = if (viewMode == ManagePetsViewMode.GRID) {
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