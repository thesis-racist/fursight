package com.thesis.fursight.feature.calendar.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.ui.theme.FursightTheme
import com.thesis.fursight.feature.calendar.presentation.state.CalendarAgendaItem
import com.thesis.fursight.feature.calendar.presentation.state.CalendarMarker
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Coral: Color @Composable @ReadOnlyComposable get() = FursightTheme.colors.attention
private val Violet: Color @Composable @ReadOnlyComposable get() = FursightTheme.colors.info
private val AgendaTimeFormat = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())

@Composable
internal fun CalendarAgendaCard(
    item: CalendarAgendaItem,
    pet: Pet?,
    date: LocalDate,
    onEdit: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val accent = when (item.marker) {
        CalendarMarker.CARE -> Coral
        CalendarMarker.LOG -> colors.primary
        CalendarMarker.NOTE -> Violet
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.13f))
    ) {
        Row(
            modifier = Modifier.background(Brush.horizontalGradient(listOf(
                accent.copy(alpha = 0.10f), accent.copy(alpha = 0.035f)
            ))).padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(Modifier.size(46.dp).clip(CircleShape)
                .background(accent.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                if (pet?.imageUri.isNullOrBlank()) {
                    Icon(Icons.Rounded.Pets, contentDescription = null, tint = accent)
                } else {
                    AsyncImage(model = pet?.imageUri, contentDescription = null,
                        contentScale = ContentScale.Crop, modifier = Modifier.size(46.dp))
                }
            }
            Box(Modifier.size(37.dp).clip(RoundedCornerShape(12.dp))
                .background(accent), contentAlignment = Alignment.Center) {
                Icon(when (item.marker) {
                    CalendarMarker.CARE -> Icons.Rounded.Vaccines
                    CalendarMarker.LOG -> Icons.Rounded.FavoriteBorder
                    CalendarMarker.NOTE -> Icons.AutoMirrored.Rounded.Notes
                }, contentDescription = null, tint = colors.surface, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(buildString {
                    append(pet?.name ?: "Pet")
                    append(" · ")
                    append(if (item.marker == CalendarMarker.CARE) {
                        when {
                            date.isBefore(LocalDate.now()) -> "Past due"
                            date == LocalDate.now() -> "Due today"
                            else -> item.detail
                        }
                    } else item.detail)
                    item.scheduledTime?.let { append(" · "); append(it.format(AgendaTimeFormat)) }
                }, style = MaterialTheme.typography.bodySmall,
                    color = if (item.marker == CalendarMarker.CARE && !date.isAfter(LocalDate.now()))
                        accent else colors.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (onEdit != null) {
                IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit ${item.title}",
                        tint = colors.onSurfaceVariant)
                }
            }
            if (onRemove != null) {
                IconButton(onClick = onRemove, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove ${item.title}",
                        tint = colors.error)
                }
            }
        }
    }
}
