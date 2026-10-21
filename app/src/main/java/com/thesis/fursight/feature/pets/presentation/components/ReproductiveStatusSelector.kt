package com.thesis.fursight.feature.pets.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.ReproductiveStatus
import com.thesis.fursight.core.ui.components.icon
import com.thesis.fursight.core.ui.components.pressScale

@Composable
fun ReproductiveStatusSelector(
    selected: ReproductiveStatus?,
    onSelect: (ReproductiveStatus?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Reproductive status", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup().testTag("reproductive_status_options"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReproductiveStatus.entries.forEach { option ->
                StatusOption(
                    status = option,
                    isSelected = option == selected,
                    onClick = { onSelect(if (option == selected) null else option) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatusOption(
    status: ReproductiveStatus,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val container by animateColorAsState(
        if (isSelected) colors.primaryContainer else colors.surface, tween(180), label = "Status container"
    )
    val content by animateColorAsState(
        if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant, tween(180), label = "Status content"
    )
    val border by animateColorAsState(
        if (isSelected) colors.primary else colors.outlineVariant, tween(180), label = "Status border"
    )
    Surface(
        modifier = modifier.pressScale(interactionSource).selectable(
            selected = isSelected,
            interactionSource = interactionSource,
            indication = null,
            role = Role.RadioButton,
            onClick = onClick
        ),
        shape = RoundedCornerShape(16.dp),
        color = container,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, border)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                if (isSelected) Icons.Rounded.CheckCircle else status.icon,
                contentDescription = null, tint = if (isSelected) colors.primary else content,
                modifier = Modifier.size(26.dp)
            )
            Text(status.label, style = MaterialTheme.typography.labelLarge, color = content,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
        }
    }
}
