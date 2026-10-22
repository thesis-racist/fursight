package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.ui.components.SmallInfoBadge
import com.thesis.fursight.core.ui.theme.FursightTheme
import com.thesis.fursight.core.util.formatPetAge
import java.util.Calendar
import java.util.Locale

@Composable
internal fun PetProfileSummaryCard(
    pet: Pet,
    isDewormed: Boolean
) {
    val colors = MaterialTheme.colorScheme
    val success = FursightTheme.colors.success
    val speciesLabel = if (pet.species == Species.DOG) "Dog" else "Cat"
    val statusColor = if (pet.vaccinated) success else colors.tertiary

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = colors.surface,
        tonalElevation = 3.dp,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.22f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(colors.surfaceVariant)
            ) {
                if (pet.imageUri.isNullOrBlank()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.primary.copy(alpha = 0.14f)
                        ) {
                            Box(
                                modifier = Modifier.size(96.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Pets,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                    }
                } else {
                    Image(
                        painter = rememberAsyncImagePainter(pet.imageUri),
                        contentDescription = "Pet photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            Column(
                modifier = Modifier.padding(18.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmallInfoBadge(text = speciesLabel)
                    SmallStatusBadge(
                        text = if (pet.vaccinated) "Vaccinated" else "Needs vaccine",
                        background = statusColor.copy(alpha = 0.14f),
                        content = statusColor
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = pet.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = pet.breed,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileMetaChip("Age ${formatPetAge(pet.birthDateMillis)}")
                    ProfileMetaChip("Born ${formatShortBirthDate(pet.birthDateMillis)}")
                    ProfileMetaChip(
                        "Weight ${
                            pet.weightKg?.let {
                                String.format(Locale.US, "%.1f", it)
                            } ?: "—"
                        } kg"
                    )
                    ProfileMetaChip("Sex ${pet.sex}")
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceVariant,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusCheckboxRow(
                            label = "Vaccinated",
                            checked = pet.vaccinated
                        )
                        StatusCheckboxRow(
                            label = "Dewormed",
                            checked = isDewormed
                        )
                    }
                }
            }
        }
    }
}

private fun formatShortBirthDate(birthDateMillis: Long): String {
    val calendar = Calendar.getInstance().apply {
        timeInMillis = birthDateMillis
    }
    val monthNames = listOf(
        "Jan",
        "Feb",
        "Mar",
        "Apr",
        "May",
        "Jun",
        "Jul",
        "Aug",
        "Sep",
        "Oct",
        "Nov",
        "Dec"
    )
    val month = monthNames[calendar.get(Calendar.MONTH)]
    val day = calendar.get(Calendar.DAY_OF_MONTH)
    val year = calendar.get(Calendar.YEAR)
    return "$month $day, $year"
}