package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thesis.fursight.core.ui.theme.FursightTheme
import com.thesis.fursight.feature.dashboard.presentation.state.CarePriority
import com.thesis.fursight.feature.dashboard.presentation.state.PetCareCardState
import com.thesis.fursight.feature.dashboard.presentation.state.PetMoodState

@Composable
internal fun PetCareCarousel(
    cards: List<PetCareCardState>,
    onPetSelected: (PetCareCardState) -> Unit,
    onViewAll: () -> Unit,
    onAddPet: () -> Unit,
    moodByPetId: Map<String, PetMoodState> = emptyMap(),
    focusedPetId: String? = null,
    onFocusedPetChange: (String) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (cards.isEmpty()) {
            EmptyPetCareCard(onAddPet = onAddPet)
        } else {
            // The carousel remembers the pet, not the position: when the state order changes
            // (for example right after logging), it stays on the same pet.
            val currentIndex = carouselIndexFor(cards, focusedPetId)
            var hasSwiped by rememberSaveable { mutableStateOf(false) }
            StackedPetCards(
                cards = cards,
                currentIndex = currentIndex,
                onIndexChange = {
                    if (it != currentIndex) hasSwiped = true
                    cards.getOrNull(it)?.let { card -> onFocusedPetChange(card.pet.id) }
                },
                onPetSelected = onPetSelected,
                moodByPetId = moodByPetId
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
                                            petStateAccent(cards[index]).copy(alpha = if (active) 1f else 0.45f),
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
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null,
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
    enabled: Boolean = true,
    mood: PetMoodState? = null
) {
    val colors = MaterialTheme.colorScheme
    val accent by animateColorAsState(petStateAccent(card), tween(600), label = "Pet state")
    val hasPhoto = !card.pet.imageUri.isNullOrBlank()
    val headlineColor = if (hasPhoto) FursightTheme.colors.onImage else colors.onSurface
    val detailColor = if (hasPhoto) FursightTheme.colors.onImage.copy(alpha = 0.9f) else colors.onSurfaceVariant
    val isAttentionCue = card.isAttentionCue
    val faceState = card.health?.moodState() ?: mood
    val pulse = careHintPulseState(enabled && isAttentionCue)

    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(306.dp)
            .drawWithContent {
                drawContent()
                val inset = 2.dp.toPx()
                val borderSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val corner = CornerRadius(27.dp.toPx())
                if (isAttentionCue && pulse.value > 0f) {
                    drawRoundRect(
                        color = accent.copy(alpha = 0.20f * pulse.value),
                        topLeft = Offset(inset, inset),
                        size = borderSize,
                        cornerRadius = corner,
                        style = Stroke(width = 13.dp.toPx())
                    )
                }
                drawRoundRect(
                    color = accent.copy(alpha = if (isAttentionCue) 0.88f else 0.40f),
                    topLeft = Offset(inset, inset),
                    size = borderSize,
                    cornerRadius = corner,
                    style = Stroke(width = if (isAttentionCue) 2.dp.toPx() else 1.dp.toPx())
                )
            },
        shape = RoundedCornerShape(28.dp),
        color = colors.surface,
        shadowElevation = 8.dp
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
                                FursightTheme.colors.imageScrim.copy(alpha = 0.88f)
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
                        Icons.Rounded.Pets,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                Surface(
                    modifier = Modifier.drawWithContent {
                        drawContent()
                        if (isAttentionCue && enabled) {
                            drawRoundRect(
                                color = accent.copy(alpha = 0.45f + 0.45f * pulse.value),
                                cornerRadius = CornerRadius(18.dp.toPx()),
                                style = Stroke(width = (1.5f + pulse.value * 2f).dp.toPx())
                            )
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = when {
                        hasPhoto -> colors.surface.copy(alpha = 0.94f)
                        else -> accent.copy(alpha = 0.17f)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Pets,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            card.statusTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1
                        )
                    }
                }
                    Spacer(modifier = Modifier.weight(1f))
                    faceState?.let { state ->
                        Surface(shape = CircleShape, color = colors.surface.copy(alpha = 0.96f)) {
                            PetMoodFace(
                                state = state,
                                modifier = Modifier.padding(3.dp),
                                color = if (card.health != null) accent else moodColor(state.mood)
                            )
                        }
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
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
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
                imageVector = Icons.Rounded.Pets,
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
internal fun carePriorityAccent(priority: CarePriority): Color {
    val status = FursightTheme.colors
    return when (priority) {
        CarePriority.ATTENTION -> status.attention
        CarePriority.FOLLOW_UP -> status.warning
        CarePriority.CHECK_IN -> status.info
        CarePriority.ON_TRACK -> MaterialTheme.colorScheme.primary
    }
}

/**
 * Pet state accents follow the categorical state so an overridden Observe/Urgent state cannot look
 * healthy because its continuous tone is still high. Tone remains the ring progress and wellness
 * history colour. Cards without a tone fall back to their care priority.
 */
@Composable
internal fun petStateAccent(card: PetCareCardState): Color = card.health?.let { health ->
    petStateColor(health.state)
} ?: when {
    card.priority == CarePriority.ATTENTION && !card.isUrgent -> FursightTheme.colors.warning
    else -> carePriorityAccent(card.priority)
}

/** Only states that ask the owner to look pulse; a pet that is simply unlogged stays calm. */
internal val PetCareCardState.isAttentionCue: Boolean
    get() = health?.state?.needsLook ?: (priority != CarePriority.ON_TRACK)

/** The carousel position of [focusedPetId], or the first card when it is unknown or gone. */
internal fun carouselIndexFor(cards: List<PetCareCardState>, focusedPetId: String?): Int =
    cards.indexOfFirst { it.pet.id == focusedPetId }.takeIf { it >= 0 } ?: 0
