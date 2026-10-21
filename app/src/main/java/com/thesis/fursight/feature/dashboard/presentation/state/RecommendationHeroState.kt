package com.thesis.fursight.feature.dashboard.presentation.state

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Pet
import java.time.LocalDate

@Immutable
internal data class RecommendationHeroState(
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

internal fun buildRecommendationHeroState(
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

    pets.associateBy { it.id }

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
                keywords = listOf("lethargic", "weak", "anxiety", "fear", "sad", "anger", "low energy", "not active")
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