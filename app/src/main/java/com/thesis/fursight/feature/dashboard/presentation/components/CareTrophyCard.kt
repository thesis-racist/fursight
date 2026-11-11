package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.ui.theme.FursightTheme
import com.thesis.fursight.core.ui.theme.rememberAmbientMotionEnabled
import com.thesis.fursight.feature.dashboard.presentation.state.CareBadge
import com.thesis.fursight.feature.dashboard.presentation.state.CareQuest
import com.thesis.fursight.feature.dashboard.presentation.state.OwnerCareScore
import com.thesis.fursight.feature.dashboard.presentation.state.PetCareScore
import com.thesis.fursight.feature.dashboard.presentation.state.careBand

/** Home card for the owner's Care Score: trophy tier, pet load and badges. Tap for each pet's score. */
@Composable
internal fun CareTrophyCard(
    owner: OwnerCareScore,
    badges: Set<CareBadge>,
    pets: List<Pet>,
    modifier: Modifier = Modifier,
    nextStep: CareQuest? = null
) {
    val colors = MaterialTheme.colorScheme
    val accent = careBandColor(owner.band)
    val container = careBandContainer(owner.band)
    val motion = rememberAmbientMotionEnabled()
    val shownScore by animateIntAsState(
        targetValue = owner.score,
        animationSpec = tween(if (motion) 700 else 0),
        label = "Care score"
    )
    val progress by animateFloatAsState(
        targetValue = owner.score / 100f,
        animationSpec = tween(if (motion) 700 else 0),
        label = "Care progress"
    )
    var showBreakdown by rememberSaveable { mutableStateOf(false) }

    Surface(
        onClick = { showBreakdown = true },
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f)),
        shadowElevation = 3.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier.size(60.dp).background(container, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = accent,
                        modifier = Modifier.size(34.dp))
                }
                Column(
                    modifier = Modifier.weight(1f).semantics {
                        contentDescription = "Care Score ${owner.score}, ${owner.band.label}"
                    }
                ) {
                    Text("Care Trophy", style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(shownScore.toString(), style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold, color = colors.onSurface)
                        Surface(shape = RoundedCornerShape(50), color = container) {
                            Text(owner.band.label, style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold, color = colors.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                maxLines = 1)
                        }
                    }
                    // Point at the next action, not at a tier name: "39 points to Needs
                    // consistency" told owners where they were short, not what to do.
                    Text(
                        when {
                            owner.nextBand == null -> "Top tier reached. Keep it up!"
                            nextStep != null -> "Next: ${nextStep.title.replaceFirstChar { it.lowercase() }}"
                            else -> "${owner.pointsToNextBand} points to the next tier"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text("7 days", style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant, modifier = Modifier.align(Alignment.Top))
            }
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                .background(colors.surfaceContainerHigh)) {
                Box(Modifier.fillMaxWidth(progress).height(8.dp).clip(RoundedCornerShape(50))
                    .background(accent))
            }
            Surface(shape = RoundedCornerShape(16.dp), color = colors.surfaceContainerLow) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = colors.primary,
                        modifier = Modifier.size(20.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Caring for ${pets.size} pet${if (pets.size == 1) "" else "s"} · ${owner.load.label}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface
                        )
                        Text(loadBonusText(owner), style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                CareBadge.entries.forEach { badge ->
                    BadgeMedal(badge, earned = badge in badges, modifier = Modifier.weight(1f))
                }
            }
        }
    }

    if (showBreakdown) {
        CareScoreBreakdownSheet(owner = owner, pets = pets, onDismiss = { showBreakdown = false })
    }
}

private fun loadBonusText(owner: OwnerCareScore): String = when {
    owner.maxLoadBonus == 0 -> "One pet, one routine. Each extra pet adds a load bonus."
    owner.isLoadBonusActive ->
        "Load bonus +${owner.loadBonus}. Every pet is at Care 50 or above."
    else -> "Load bonus +${owner.maxLoadBonus} unlocks when every pet reaches Care 50."
}

private fun badgeIcon(badge: CareBadge): ImageVector = when (badge) {
    CareBadge.TOP_TIER -> Icons.Rounded.EmojiEvents
    CareBadge.WEEK_STREAK -> Icons.Rounded.LocalFireDepartment
    CareBadge.VACCINES -> Icons.Rounded.Vaccines
    CareBadge.PACK_LEADER -> Icons.Rounded.Groups
}

@Composable
private fun BadgeMedal(badge: CareBadge, earned: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val status = FursightTheme.colors
    Column(
        modifier = modifier.semantics {
            contentDescription = "${badge.label} badge, ${if (earned) "earned" else "locked"}"
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (earned) status.warningContainer else colors.surfaceContainerLow,
            border = BorderStroke(
                if (earned) 2.dp else 1.dp,
                if (earned) status.warning else colors.outlineVariant
            )
        ) {
            Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                Icon(
                    if (earned) badgeIcon(badge) else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (earned) status.warning else colors.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        Text(badge.label, style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 1,
            overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CareScoreBreakdownSheet(owner: OwnerCareScore, pets: List<Pet>, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val namesById = pets.associate { it.id to it.name }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Your Care Score", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "How consistently you cared for each pet over the last 7 days. It is 70% your " +
                    "pets' average and 30% your lowest pet, plus a load bonus for each extra pet.",
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant
            )
            owner.pets.sortedBy { it.score }.forEach { pet ->
                PetCareRow(namesById[pet.petId] ?: "Pet", pet)
            }
            Spacer(Modifier.size(4.dp))
        }
    }
}

@Composable
private fun PetCareRow(name: String, score: PetCareScore) {
    val colors = MaterialTheme.colorScheme
    val band = careBand(score.score)
    val accent = careBandColor(band)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${score.score} · ${band.label}", style = MaterialTheme.typography.labelLarge,
                color = accent, fontWeight = FontWeight.SemiBold)
        }
        Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
            .background(colors.surfaceContainerHigh)) {
            Box(Modifier.fillMaxWidth(score.score / 100f).height(7.dp).clip(RoundedCornerShape(50))
                .background(accent))
        }
        Text(
            "Daily checks ${score.coverage}% · Follow-up " +
                (score.followThrough?.let { "$it%" } ?: "nothing to follow up") +
                " · Scheduled care " + (score.scheduledCare?.let { "$it%" } ?: "none due"),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
    }
}
