package com.thesis.fursight.feature.logs.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.calendar.presentation.screen.appetiteIconFromNote
import com.thesis.fursight.feature.calendar.presentation.screen.energyEmotionIconFromNote
import com.thesis.fursight.feature.calendar.presentation.screen.stoolIconFromNote
import com.thesis.fursight.feature.dashboard.presentation.screen.formatLogDate
import com.thesis.fursight.feature.dashboard.presentation.screen.formatLogTime
import com.thesis.fursight.feature.logs.domain.model.LogEntry
import com.thesis.fursight.feature.pets.domain.model.Species
import com.thesis.fursight.feature.logs.domain.model.LogType as DataLogType

@Composable
internal fun PetLogCard(
    modifier: Modifier = Modifier,
    log: LogEntry,
    petSpecies: Species,
    onEditClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val typeText = log.type.name.replace("_", " ")
    val noteText = log.note.ifBlank { "No details provided." }

    val logIconVector: ImageVector? = when (log.type) {
        DataLogType.WEIGHT -> Icons.Default.ShowChart
        DataLogType.VACCINE -> Icons.Default.Vaccines
        DataLogType.DEWORM -> Icons.Default.Vaccines
        else -> null
    }

    val logIconRes: Int? = when (log.type) {
        DataLogType.APPETITE -> appetiteIconFromNote(log.note)
        DataLogType.STOOL -> stoolIconFromNote(log.note)
        DataLogType.ENERGY -> energyEmotionIconFromNote(
            note = log.note,
            species = petSpecies,
        )
        else -> null
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceVariant,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surface.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.18f))
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                logIconRes != null -> {
                                    Image(
                                        painter = painterResource(id = logIconRes),
                                        contentDescription = typeText,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                                logIconVector != null -> {
                                    Icon(
                                        imageVector = logIconVector,
                                        contentDescription = typeText,
                                        tint = colors.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                else -> {
                                    Icon(
                                        imageVector = Icons.Default.Pets,
                                        contentDescription = typeText,
                                        tint = colors.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = typeText,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = colors.primary.copy(alpha = 0.10f)
                            ) {
                                Text(
                                    text = formatLogTime(log.createdAtMillis),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Text(
                                text = formatLogDate(log.createdAtMillis),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }

                onEditClick?.let { onEdit ->
                    TextButton(onClick = onEdit) {
                        Text("Edit")
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = noteText,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}