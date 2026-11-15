package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/**
 * Care Score: how well the owner is caring for each pet, kept separate from the pet's health.
 *
 * Per pet: 50% daily-check coverage, 25% follow-through after a concern, 25% scheduled care on
 * time. A component with nothing to measure hands its share to the others.
 */
private const val COVERAGE_WEIGHT = 0.5
private const val FOLLOW_UP_WEIGHT = 0.25
private const val SCHEDULED_WEIGHT = 0.25
private const val FOLLOW_UP_DAYS = 2L
private const val STREAK_SCAN_DAYS = 60
internal const val STREAK_MIN_CHECKS = 2
internal const val LOAD_BONUS_PER_PET = 2
internal const val LOAD_BONUS_MAX = 8
internal const val LOAD_BONUS_FLOOR = 50

internal enum class CareBand(val label: String, val floor: Int) {
    EXCELLENT("Excellent", 85),
    GOOD("Good", 70),
    NEEDS_CONSISTENCY("Needs consistency", 50),
    FALLING_BEHIND("Falling behind", 0)
}

internal enum class CaretakerLoad(val label: String) {
    SOLO("Solo caretaker"),
    MULTI("Multi-pet caretaker"),
    PACK("Pack leader")
}

internal data class PetCareScore(
    val petId: String,
    val score: Int,
    val coverage: Int,
    val followThrough: Int?,
    val scheduledCare: Int?
)

internal data class OwnerCareScore(
    val score: Int,
    val band: CareBand,
    val pets: List<PetCareScore>,
    val loadBonus: Int,
    val maxLoadBonus: Int,
    val isLoadBonusActive: Boolean,
    val load: CaretakerLoad,
    val pointsToNextBand: Int?,
    val nextBand: CareBand?
)

internal enum class CareBadge(val label: String) {
    TOP_TIER("Care 85+"),
    WEEK_STREAK("7 day streak"),
    VACCINES("Vaccines"),
    PACK_LEADER("Pack leader")
}

internal fun careBand(score: Int): CareBand =
    CareBand.entries.first { score >= it.floor }

private val concernCodes = mapOf(
    LogType.STOOL to setOf("BLOOD_PRESENT", "DIARRHEA", "MUCUS_PRESENT", "LOOSE"),
    LogType.APPETITE to setOf("VERY_POOR", "LOW"),
    LogType.ENERGY to setOf("FEAR", "ANXIETY", "ANGER", "LETHARGIC")
)

internal fun isConcernLog(log: LogEntry): Boolean =
    concernCodes[log.type]?.contains(log.categoryCode) == true

private val dailyCheckTypes = setOf(LogType.APPETITE, LogType.STOOL, LogType.ENERGY)

internal fun dailyChecksLogged(petId: String, date: LocalDate, logs: List<LogEntry>): Int =
    logs.asSequence()
        .filter { it.petId == petId && it.date == date && it.type in dailyCheckTypes }
        .map { it.type }
        .distinct()
        .count()

internal fun petCareScore(
    pet: Pet,
    window: WellnessWindow,
    logs: List<LogEntry>,
    care: List<UpcomingCare>,
    today: LocalDate
): PetCareScore {
    val petLogs = logs.filter { it.petId == pet.id }
    var covered = 0.0
    var weight = 0.0
    for (index in 0 until window.days) {
        val w = if (index >= 7) 0.5 else 1.0
        covered += w * dailyChecksLogged(pet.id, today.minusDays(index.toLong()), petLogs) / DAILY_CHECK_COUNT
        weight += w
    }
    val coverage = (covered / weight * 100).roundToInt()

    val windowStart = today.minusDays((window.days - 1).toLong())
    val concerns = petLogs.filter {
        isConcernLog(it) && !it.date.isBefore(windowStart) && !it.date.isAfter(today)
    }
    val judged = concerns.mapNotNull { concern ->
        val followed = petLogs.any { other ->
            other.id != concern.id && (
                other.respondsToLogId == concern.id || (
                    other.type == concern.type &&
                        other.createdAtMillis > concern.createdAtMillis &&
                        ChronoUnit.DAYS.between(concern.date, other.date) in 0..FOLLOW_UP_DAYS
                    )
                )
        }
        when {
            followed -> true
            ChronoUnit.DAYS.between(concern.date, today) > FOLLOW_UP_DAYS -> false
            else -> null
        }
    }
    val followThrough = judged.takeIf { it.isNotEmpty() }
        ?.let { results -> (results.count { it } * 100.0 / results.size).roundToInt() }

    val dueSoFar = care.filter { it.petId == pet.id && !it.dueOn.isAfter(today) }
    val scheduledCare = dueSoFar.takeIf { it.isNotEmpty() }?.let { items ->
        val overdue = items.count { it.dueOn.isBefore(today) }
        ((items.size - overdue) * 100.0 / items.size).roundToInt()
    }

    val parts = listOfNotNull(
        COVERAGE_WEIGHT to coverage,
        followThrough?.let { FOLLOW_UP_WEIGHT to it },
        scheduledCare?.let { SCHEDULED_WEIGHT to it }
    )
    val totalWeight = parts.sumOf { it.first }
    val score = (parts.sumOf { it.first * it.second } / totalWeight).roundToInt()
    return PetCareScore(pet.id, score, coverage, followThrough, scheduledCare)
}

internal fun ownerCareScore(
    pets: List<Pet>,
    window: WellnessWindow,
    logs: List<LogEntry>,
    care: List<UpcomingCare>,
    today: LocalDate
): OwnerCareScore? {
    if (pets.isEmpty()) return null
    val perPet = pets.map { petCareScore(it, window, logs, care, today) }
    val scores = perPet.map { it.score }
    val lowest = scores.min()
    val maxBonus = minOf(LOAD_BONUS_MAX, LOAD_BONUS_PER_PET * (pets.size - 1))
    val bonusActive = maxBonus > 0 && lowest >= LOAD_BONUS_FLOOR
    val bonus = if (bonusActive) maxBonus else 0
    val total = (0.7 * scores.average() + 0.3 * lowest + bonus).roundToInt().coerceIn(0, 100)
    val band = careBand(total)
    val next = CareBand.entries.getOrNull(band.ordinal - 1)
    return OwnerCareScore(
        score = total,
        band = band,
        pets = perPet,
        loadBonus = bonus,
        maxLoadBonus = maxBonus,
        isLoadBonusActive = bonusActive,
        load = when {
            pets.size == 1 -> CaretakerLoad.SOLO
            pets.size <= 3 -> CaretakerLoad.MULTI
            else -> CaretakerLoad.PACK
        },
        pointsToNextBand = next?.let { it.floor - total },
        nextBand = next
    )
}

/**
 * Days in a row, counting back from today, on which every pet had at least two of its three
 * daily checks. Today only joins the run once it qualifies, so an unfinished morning never
 * breaks a streak.
 */
internal fun careStreak(pets: List<Pet>, logs: List<LogEntry>, today: LocalDate): Int {
    if (pets.isEmpty()) return 0
    fun qualifies(date: LocalDate) = pets.all { dailyChecksLogged(it.id, date, logs) >= STREAK_MIN_CHECKS }
    var day = if (qualifies(today)) today else today.minusDays(1)
    var streak = 0
    while (streak < STREAK_SCAN_DAYS && qualifies(day)) {
        streak++
        day = day.minusDays(1)
    }
    return streak
}

internal fun earnedBadges(
    pets: List<Pet>,
    owner: OwnerCareScore?,
    streak: Int,
    logs: List<LogEntry>,
    care: List<UpcomingCare>,
    today: LocalDate
): Set<CareBadge> = buildSet {
    if (owner == null) return@buildSet
    if (owner.score >= CareBand.EXCELLENT.floor) add(CareBadge.TOP_TIER)
    if (streak >= 7) add(CareBadge.WEEK_STREAK)
    if (pets.all { vaccinePoints(it, logs, care, today) == 5 }) add(CareBadge.VACCINES)
    if (pets.size >= 4 && owner.isLoadBonusActive) add(CareBadge.PACK_LEADER)
}
