package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thesis.fursight.feature.dashboard.presentation.state.CarePriority
import com.thesis.fursight.feature.dashboard.presentation.state.PetCareCardState

@Composable
internal fun PetCareCarousel(
    cards: List<PetCareCardState>,
    onPetSelected: (PetCareCardState) -> Unit,
    onViewAll: () -> Unit,
    onAddPet: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (cards.isEmpty()) {
            EmptyPetCareCard(onAddPet = onAddPet)
        } else {
            val cardIds = cards.map { it.pet.id }
            var currentIndex by rememberSaveable(cardIds) { mutableIntStateOf(0) }
            var hasSwiped by rememberSaveable(cardIds) { mutableStateOf(false) }
            StackedPetCards(
                cards = cards,
                currentIndex = currentIndex,
                onIndexChange = {
                    if (it != currentIndex) hasSwiped = true
                    currentIndex = it
                },
                onPetSelected = onPetSelected
            )
            Box(modifier = Modifier.fillMaxWidth()) {
                if (cards.size > 1) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (cards.size > 6) {
                            Text(
                                text = "${currentIndex + 1} of ${cards.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant
                            )
                        } else {
                            cards.indices.forEach { index ->
                                val active = index == currentIndex
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .size(if (active) 9.dp else 7.dp)
                                        .background(
                                            if (active) colors.primary else colors.outlineVariant,
                                            CircleShape
                                        )
                                )
                            }
                        }
                    }
                }
                TextButton(
                    onClick = onViewAll,
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Text("View all")
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null,
                        modifier = Modifier.size(17.dp))
                }
            }
            if (cards.size > 1 && !hasSwiped) {
                Text(
                    text = "Swipe to see another pet",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

@Composable
internal fun PetCareCard(
    card: PetCareCardState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    val accent = careAccent(card.priority)
    val hasPhoto = !card.pet.imageUri.isNullOrBlank()
    val headlineColor = if (hasPhoto) Color.White else colors.onSurface
    val detailColor = if (hasPhoto) Color.White.copy(alpha = 0.9f) else colors.onSurfaceVariant
    val pulse = careHintPulse(enabled && card.priority != CarePriority.ON_TRACK)
    val hintStrength = if (card.priority == CarePriority.ATTENTION) 1f else 0.55f

    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(306.dp)
            .graphicsLayer {
                scaleX = 1f + pulse * hintStrength * 0.008f
                scaleY = 1f + pulse * hintStrength * 0.008f
            },
        shape = RoundedCornerShape(28.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f + pulse * hintStrength * 0.4f)),
        shadowElevation = 6.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasPhoto) {
                AsyncImage(
                    model = card.pet.imageUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp))
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.08f),
                                Color.Black.copy(alpha = 0.04f),
                                Color(0xFF0B2030).copy(alpha = 0.88f)
                            )
                        )
                    )
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.linearGradient(
                            listOf(accent.copy(alpha = 0.18f), colors.surface, colors.surface)
                        )
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Pets,
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.16f),
                        modifier = Modifier.size(150.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (hasPhoto) colors.surface.copy(alpha = 0.92f)
                        else accent.copy(alpha = 0.13f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.Pets,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            card.priority.sectionTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column {
                        Text(
                            card.pet.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = headlineColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            card.pet.breed,
                            style = MaterialTheme.typography.bodySmall,
                            color = detailColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        card.headline,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = headlineColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        card.detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = detailColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Button(
                        onClick = onClick,
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            if (card.priority == CarePriority.ATTENTION) "Review & update"
                            else "View " + card.pet.name + "'s logs",
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyPetCareCard(onAddPet: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.25f)),
        tonalElevation = 3.dp,
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(colors.primary.copy(alpha = 0.13f), colors.surface)
                    )
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Pets,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = "Start with your first pet",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
            Text(
                text = "Add a pet to track daily care, review logs, and get guidance from FurSight AI.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Button(onClick = onAddPet, modifier = Modifier.fillMaxWidth()) {
                Text("Add pet")
            }
        }
    }
}

@Composable
internal fun careAccent(priority: CarePriority): Color {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    return when (priority) {
        CarePriority.ATTENTION -> if (dark) Color(0xFFFF8A75) else Color(0xFFB94F3D)
        CarePriority.FOLLOW_UP -> if (dark) Color(0xFFFBBF57) else Color(0xFF9A6512)
        CarePriority.CHECK_IN -> if (dark) Color(0xFF9DA9FF) else Color(0xFF596ACB)
        CarePriority.ON_TRACK -> colors.primary
    }
}
