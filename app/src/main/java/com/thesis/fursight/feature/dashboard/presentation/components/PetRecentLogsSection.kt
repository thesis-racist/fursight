package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.ui.logging.PetLogCard
import com.thesis.fursight.core.ui.logging.SwipeToDeleteLogCard

@Composable
internal fun PetRecentLogsSection(
    petName: String,
    petSpecies: Species,
    logs: List<LogEntry>,
    onEditLog: (LogEntry) -> Unit,
    onDeleteLog: (LogEntry) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        tonalElevation = 3.dp,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Recent Logs",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Latest activity for ${petName}.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (logs.isEmpty()) {
                Text(
                    text = "No logs yet for this pet. Quick logs you add here will also appear in Calendar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            } else {
                logs.forEachIndexed { index, log ->
                    key(log.id) {
                        SwipeToDeleteLogCard(
                            log = log,
                            onDelete = { onDeleteLog(log) }
                        ) {
                            PetLogCard(
                                modifier = Modifier.fillMaxWidth(),
                                log = log,
                                petSpecies = petSpecies,
                                onEditClick = { onEditLog(log) }
                            )
                        }
                    }
                    if (index != logs.lastIndex) {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}