package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.domain.ActiveConditionSummary
import com.thesis.fursight.core.ui.theme.FursightTheme

/** Active special conditions at a glance on the pet profile; a tap opens the Care Passport. */
@Composable
internal fun PetConditionChips(
    conditions: List<ActiveConditionSummary>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = FursightTheme.colors
    val colors = MaterialTheme.colorScheme
    LazyRow(
        modifier = modifier.fillMaxWidth().semantics {
            contentDescription = "Special conditions: " + conditions.joinToString { it.name }
        },
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(conditions, key = { it.name }) { condition ->
            val accent = when {
                condition.isSevere -> status.attention
                condition.isAllergy -> status.warning
                else -> colors.primary
            }
            Surface(onClick = onClick, shape = RoundedCornerShape(50), color = accent.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (condition.isAllergy) Icons.Rounded.Warning else Icons.Rounded.Favorite,
                        contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                    Text(
                        "  " + condition.name + (condition.avoid.takeIf { it.isNotBlank() }?.let { " · avoid $it" } ?: ""),
                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface, maxLines = 1
                    )
                }
            }
        }
    }
}
