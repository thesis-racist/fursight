package com.thesis.fursight.feature.dashboard.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.logs.domain.model.LogEntry
import com.thesis.fursight.feature.logs.domain.model.LogType
import com.thesis.fursight.feature.pets.domain.model.Pet
import java.time.LocalDate
import com.thesis.fursight.feature.dashboard.presentation.components.RecommendationChip
import com.thesis.fursight.feature.dashboard.presentation.components.SlimOverviewStat
import com.thesis.fursight.feature.dashboard.presentation.components.SlimPetCareOverviewCard

@Immutable
data class RecommendationHeroState(
    val title: String,
    val subtitle: String,
    val helperText: String,
    val chips: List<String>,
    val accentColor: Color
)

private enum class RecommendationPriority(
    val score: Int
) {
    STOOL_CONCERN(100),
    APPETITE_CONCERN(90),
    ENERGY_CONCERN(80),
    WEIGHT_CONCERN(70),
    VACCINE_DUE(60),
    NO_LOGS(20),
    HEALTHY(10)
}

private data class PrioritizedRecommendation(
    val priority: RecommendationPriority,
    val petName: String?,
    val title: String,
    val subtitle: String,
    val helperText: String,
    val chips: List<String>,
    val accentColor: Color
)

fun buildRecommendationHeroState(
    pets: List<Pet>,
    logs: List<LogEntry>
): RecommendationHeroState {
    if (pets.isEmpty()) {
        return RecommendationHeroState(
            title = "Add your first pet",
            subtitle = "Start building your pet profile.",
            helperText = "Recommendations will appear here once a pet is added.",
            chips = listOf("No pets yet"),
            accentColor = Color(0xFF7C8CF8)
        )
    }

    val candidates: MutableList<PrioritizedRecommendation> = mutableListOf()

    val recentLogs: List<LogEntry> = logs.filter { entry ->
        entry.date >= LocalDate.now().minusDays(7)
    }

    val petById: Map<String, Pet> = pets.associateBy { it.id }

    for (pet in pets) {
        val petLogs: List<LogEntry> = recentLogs.filter { entry ->
            entry.petId == pet.id
        }

        val appetiteLogs: List<LogEntry> = petLogs.filter { entry ->
            entry.type == LogType.APPETITE
        }

        val stoolLogs: List<LogEntry> = petLogs.filter { entry ->
            entry.type == LogType.STOOL
        }

        val energyLogs: List<LogEntry> = petLogs.filter { entry ->
            entry.type == LogType.ENERGY
        }

        val lowAppetiteCount: Int = appetiteLogs.count { entry ->
            containsAny(
                text = entry.note,
                keywords = listOf("very poor", "poor", "low", "didn't eat", "didnt eat", "not eating", "hasn't eaten", "hasnt eaten")
            )
        }

        val stoolConcernCount: Int = stoolLogs.count { entry ->
            containsAny(
                text = entry.note,
                keywords = listOf("diarrhea", "loose", "bloody", "blood", "mucus", "watery")
            )
        }

        val energyConcernCount: Int = energyLogs.count { entry ->
            containsAny(
                text = entry.note,
                keywords = listOf("lethargic", "weak", "anxiety", "fear", "anger", "low energy", "not active")
            )
        }

        if (stoolConcernCount > 0) {
            candidates += PrioritizedRecommendation(
                priority = RecommendationPriority.STOOL_CONCERN,
                petName = pet.name,
                title = "${pet.name}'s stool needs attention",
                subtitle = "Recent logs show changes that may need closer monitoring.",
                helperText = "View a recommendation to help guide the next steps for ${pet.name}.",
                chips = listOf("Stool concern", "Recent logs"),
                accentColor = Color(0xFFEF6C57)
            )
        }

        if (lowAppetiteCount > 0) {
            candidates += PrioritizedRecommendation(
                priority = RecommendationPriority.APPETITE_CONCERN,
                petName = pet.name,
                title = "${pet.name} hasn't eaten much",
                subtitle = "Low appetite was recorded recently.",
                helperText = "View a recommendation to help support ${pet.name}'s feeding routine.",
                chips = listOf("Low appetite", "Recent logs"),
                accentColor = Color(0xFFF59E0B)
            )
        }

        if (energyConcernCount > 0) {
            candidates += PrioritizedRecommendation(
                priority = RecommendationPriority.ENERGY_CONCERN,
                petName = pet.name,
                title = "${pet.name} seems a bit off today",
                subtitle = "Recent logs show a change in energy or behavior.",
                helperText = "Check a recommendation for guidance based on ${pet.name}'s recent activity.",
                chips = listOf("Energy change", "Behavior"),
                accentColor = Color(0xFF8B5CF6)
            )
        }

        if (!pet.vaccinated) {
            candidates += PrioritizedRecommendation(
                priority = RecommendationPriority.VACCINE_DUE,
                petName = pet.name,
                title = "${pet.name} may need a vaccine follow-up",
                subtitle = "A vaccination update may be needed.",
                helperText = "Check guidance to help keep ${pet.name} protected.",
                chips = listOf("Vaccine follow-up"),
                accentColor = Color(0xFF3B82F6)
            )
        }

        if (petLogs.isEmpty()) {
            candidates += PrioritizedRecommendation(
                priority = RecommendationPriority.NO_LOGS,
                petName = pet.name,
                title = "No updates for ${pet.name} yet",
                subtitle = "Start logging daily activity.",
                helperText = "Add logs to unlock personalized recommendations for ${pet.name}.",
                chips = listOf("No recent logs"),
                accentColor = Color(0xFF64748B)
            )
        }
    }

    val multiPetVaccineDue: List<Pet> = pets.filter { pet -> !pet.vaccinated }
    if (multiPetVaccineDue.size >= 2) {
        candidates += PrioritizedRecommendation(
            priority = RecommendationPriority.VACCINE_DUE,
            petName = null,
            title = "${multiPetVaccineDue.size} pets may need vaccine follow-up",
            subtitle = "Some vaccination records may need updating.",
            helperText = "Review recommendations to help keep their preventive care on track.",
            chips = listOf("${multiPetVaccineDue.size} pets affected", "Preventive care"),
            accentColor = Color(0xFF3B82F6)
        )
    }

    val best: PrioritizedRecommendation? = candidates.maxByOrNull { recommendation ->
        recommendation.priority.score
    }

    if (best != null) {
        return RecommendationHeroState(
            title = best.title,
            subtitle = best.subtitle,
            helperText = best.helperText,
            chips = best.chips,
            accentColor = best.accentColor
        )
    }

    val petCountText: String = if (pets.size == 1) "1 pet" else "${pets.size} pets"

    return RecommendationHeroState(
        title = if (pets.size == 1) "${pets.first().name} is doing well today" else "Your pets are doing well today",
        subtitle = "Everything looks good based on recent records.",
        helperText = "View a recommendation to help maintain their daily care routine.",
        chips = listOf(petCountText, "Up to date"),
        accentColor = Color(0xFF10B981)
    )
}

private fun containsAny(
    text: String,
    keywords: List<String>
): Boolean {
    val normalizedText: String = text.lowercase()
    return keywords.any { keyword ->
        normalizedText.contains(keyword.lowercase())
    }
}

@Composable
fun AccurateAiRecommendationHeroCard(
    state: RecommendationHeroState,
    onOpenRecommendation: () -> Unit,
    onOpenRecords: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val brush = Brush.linearGradient(
        colors = listOf(
            state.accentColor.copy(alpha = 0.20f),
            colors.surface,
            colors.surface
        )
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        color = colors.surface,
        tonalElevation = 5.dp,
        shadowElevation = 5.dp,
        border = BorderStroke(
            1.dp,
            state.accentColor.copy(alpha = 0.24f)
        )
    ) {
        Column(
            modifier = Modifier
                .background(brush)
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = state.accentColor.copy(alpha = 0.14f)
                ) {
                    Box(
                        modifier = Modifier.size(52.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Recommendation",
                            tint = state.accentColor,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FurSight AI",
                        style = MaterialTheme.typography.labelLarge,
                        color = state.accentColor,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = state.subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = state.helperText,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.chips.forEach { chipText ->
                    RecommendationChip(
                        text = chipText,
                        accentColor = state.accentColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenRecommendation,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = state.accentColor,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Open Recommendation",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}