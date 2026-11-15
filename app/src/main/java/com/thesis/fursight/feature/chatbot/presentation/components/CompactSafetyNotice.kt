package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * "General guidance" or "About Cassie" when the answer was about named or picked pets, so the
 * owner can see the AI focused on that pet even while the chip says General guidance.
 */
internal fun replyScopeLabel(petNames: List<String>): String = when {
    petNames.isEmpty() -> "General guidance"
    petNames.size == 1 -> "About ${petNames.single()}"
    petNames.size == 2 -> "About ${petNames[0]} and ${petNames[1]}"
    else -> "About ${petNames[0]}, ${petNames[1]} and ${petNames.size - 2} more"
}

@Composable
fun CompactSafetyNotice(petNames: List<String> = emptyList()) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 44.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Info, contentDescription = null,
            tint = colors.onSurfaceVariant, modifier = Modifier.size(14.dp))
        Text(
            "${replyScopeLabel(petNames)} · For urgent concerns, contact a vet.",
            modifier = Modifier.padding(start = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant
        )
    }
}
