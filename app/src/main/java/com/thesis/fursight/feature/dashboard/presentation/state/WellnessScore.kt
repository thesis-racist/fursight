package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.BreedWeightRange
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.util.PetWeightStatus
import com.thesis.fursight.core.util.assessPetWeight
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pet Wellness Score: how the pet itself is doing, built only from structured health-log codes.
 *
 * Five factors are worth 20% each. Appetite, stool and energy are daily checks: a missing one
 * earns 0 and caps the day. Weight and vaccines carry over between days. Logs older than
 * [MAX_WINDOW_DAYS] never count anywhere.
 */
internal const val MAX_WINDOW_DAYS = 14
internal const val DAILY_CHECK_COUNT = 3
private const val FACTOR_MAX = 5

/** A standing factor (weight) that cannot be judged: shown as "–" and left out of the score. */
internal const val NOT_MEASURED = 0

internal enum class WellnessWindow(val days: Int, val label: String) {
    TODAY(1, "Today"),
    WEEK(7, "7D"),
    FORTNIGHT(14, "14D")
}

internal enum class WellnessFactor(val label: String, val logType: LogType) {
    APPETITE("Appetite", LogType.APPETITE),
    STOOL("Stool", LogType.STOOL),
    ENERGY("Energy", LogType.ENERGY),
    WEIGHT("Weight", LogType.WEIGHT),
    VACCINES("Vaccines", LogType.VACCINE)
}

internal enum class WellnessBand(val label: String) {
    THRIVING("Thriving"),
    FAIR("Fair"),
    OBSERVE("Observe"),
    NEEDS_ATTENTION("Needs attention")
}

/** Health signs that cap the day. Only blood is urgent (red); the others hold the day at Observe (amber). */
internal enum class RedFlag(val cap: Int, val message: String, val isUrgent: Boolean) {
    BLOOD_IN_STOOL(39, "Blood in stool is a red flag. Contact your vet soon.", true),
    DIARRHEA(59, "Diarrhea keeps the score at Observe until a normal stool is logged.", false),
    VERY_POOR_APPETITE(59, "Very poor appetite keeps the score at Observe.", false)
}

/** One scored day for one pet. [score] is null when none of the daily checks were logged. */
internal data class DailyWellness(
    val date: LocalDate,
    val score: Int?,
    val points: Int,
    val checksLogged: Int,
    val redFlag: RedFlag?,
    val factors: Map<WellnessFactor, Int>
) {
    val isIncomplete: Boolean get() = score != null && checksLogged < DAILY_CHECK_COUNT && redFlag == null
    val completenessCap: Int? get() = completenessCap(checksLogged)
}

internal data class WellnessSummary(
    val window: WellnessWindow,
    /** Null when there is nothing to score in this window. */
    val score: Int?,
    val band: WellnessBand?,
    /** True when missing logs, not the pet's health, are what hold the number down. */
    val isIncomplete: Boolean,
    val daysLogged: Int,
    val checksLoggedToday: Int,
    val redFlag: RedFlag?,
    /** Points before the completeness cap; only meaningful for [WellnessWindow.TODAY]. */
    val uncappedPoints: Int?,
    /** Latest 1-5 value per factor within the window, 0 when nothing was logged. */
    val factors: Map<WellnessFactor, Int>,
    /** Today first, then the 13 earlier days; null days had no daily checks. */
    val dailyScores: List<Int?>,
    /** Last 7 days against the 7 before them; null when there is no earlier data. */
    val trendDelta: Int?,
    /** Consecutive days, counting back from today, with no daily check logged. */
    val silentDays: Int
)

internal fun wellnessBand(score: Int): WellnessBand = when {
    score >= 80 -> WellnessBand.THRIVING
    score >= 60 -> WellnessBand.FAIR
    score >= 40 -> WellnessBand.OBSERVE
    else -> WellnessBand.NEEDS_ATTENTION
}

internal fun completenessCap(checksLogged: Int): Int? = when (checksLogged) {
    3 -> 100
    2 -> 79
    1 -> 59
    else -> null
}

internal fun appetitePoints(code: String?): Int = when (code) {
    "VERY_POOR" -> 1
    "LOW" -> 2
    "NORMAL" -> 4
    "GOOD", "VERY_GOOD" -> 5
    else -> 0
}

internal fun stoolPoints(code: String?): Int = when (code) {
    "NORMAL" -> 5
    "SOFT" -> 4
    "HARD", "LOOSE" -> 3
    "MUCUS_PRESENT", "DIARRHEA" -> 2
    "BLOOD_PRESENT" -> 1
    else -> 0
}

/** Energy logs store a mood; calm, happy and energetic moods score well, tiredness scores lowest. */
internal fun energyPoints(code: String?): Int = when (code) {
    "ENERGETIC", "JOY", "LOVE" -> 5
    "ANXIETY" -> 3
    "FEAR", "ANGER" -> 2
    "LETHARGIC" -> 1
    else -> 0
}

internal fun weightPoints(
    pet: Pet,
    weightKg: Double?,
    range: BreedWeightRange?,
    date: LocalDate
): Int {
    val weight = weightKg?.takeIf { it.isFinite() && it > 0.0 } ?: return NOT_MEASURED
    // Without a breed reference (or a birth date) the weight cannot be judged, so it is left
    // out of the score instead of earning full marks it has not shown.
    val assessment = assessPetWeight(pet.copy(weightKg = weight), range, date)
        ?: return NOT_MEASURED
    return when (assessment.status) {
        PetWeightStatus.NO_REFERENCE -> NOT_MEASURED
        PetWeightStatus.WITHIN_EXPECTED_RANGE,
        PetWeightStatus.GROWING -> FACTOR_MAX
        PetWeightStatus.ABOVE_EXPECTED_RANGE,
        PetWeightStatus.BELOW_EXPECTED_RANGE -> {
            val expected = assessment.expectedRange ?: return 1
            val edge = if (weight < expected.minimumKg) expected.minimumKg else expected.maximumKg
            val offBy = abs(weight - edge) / edge
            when {
                offBy <= 0.10 -> 3
                offBy <= 0.25 -> 2
                else -> 1
            }
        }
    }
}

/** Complete when marked vaccinated with nothing overdue; partial when some protection is on record. */
internal fun vaccinePoints(
    pet: Pet,
    logs: List<LogEntry>,
    care: List<UpcomingCare>,
    date: LocalDate
): Int {
    val hasRecord = logs.any { it.petId == pet.id && it.type == LogType.VACCINE && !it.date.isAfter(date) }
    val hasOverdue = care.any {
        it.petId == pet.id && it.recordType == "VACCINATION" && it.dueOn.isBefore(date)
    }
    return when {
        pet.vaccinated && !hasOverdue -> FACTOR_MAX
        pet.vaccinated || hasRecord -> 3
        else -> 1
    }
}

private fun List<LogEntry>.latestOfType(type: LogType): LogEntry? =
    filter { it.type == type }.maxWithOrNull(
        compareBy<LogEntry> { it.date }.thenBy { it.createdAtMillis }.thenBy { it.id }
    )

internal fun dailyWellness(
    pet: Pet,
    date: LocalDate,
    logs: List<LogEntry>,
    care: List<UpcomingCare> = emptyList(),
    weightRange: BreedWeightRange? = null
): DailyWellness {
    val petLogs = logs.filter { it.petId == pet.id }
    val dayLogs = petLogs.filter { it.date == date }
    val appetite = dayLogs.latestOfType(LogType.APPETITE)
    val stool = dayLogs.latestOfType(LogType.STOOL)
    val energy = dayLogs.latestOfType(LogType.ENERGY)
    val latestWeighIn = petLogs.filter {
        it.type == LogType.WEIGHT && !it.date.isAfter(date) &&
            !it.date.isBefore(date.minusDays((MAX_WINDOW_DAYS - 1).toLong()))
    }.latestOfType(LogType.WEIGHT)
    val factors = linkedMapOf(
        WellnessFactor.APPETITE to appetitePoints(appetite?.categoryCode),
        WellnessFactor.STOOL to stoolPoints(stool?.categoryCode),
        WellnessFactor.ENERGY to energyPoints(energy?.categoryCode),
        WellnessFactor.WEIGHT to weightPoints(pet, latestWeighIn?.numericValue ?: pet.weightKg, weightRange, date),
        WellnessFactor.VACCINES to vaccinePoints(pet, petLogs, care, date)
    )
    val checks = listOfNotNull(appetite, stool, energy).size
    // A missing daily check still counts as 0 (the completeness gate handles it); an
    // unmeasured weight is excluded from the denominator.
    val scored = factors.filterKeys { it != WellnessFactor.WEIGHT || factors.getValue(it) != NOT_MEASURED }
    val points = (scored.values.sum() * 100.0 / (scored.size * FACTOR_MAX)).roundToInt()
    // Points and the amber flags follow the latest log, so a normal stool resolves diarrhea.
    // Blood is different: if it was logged at any time that day the day stays red, so a
    // normal evening stool can never hide blood seen that morning.
    val bloodToday = dayLogs.any { it.type == LogType.STOOL && it.categoryCode == "BLOOD_PRESENT" }
    val redFlag = when {
        bloodToday -> RedFlag.BLOOD_IN_STOOL
        stool?.categoryCode == "DIARRHEA" -> RedFlag.DIARRHEA
        appetite?.categoryCode == "VERY_POOR" -> RedFlag.VERY_POOR_APPETITE
        else -> null
    }
    val score = completenessCap(checks)?.let { cap -> minOf(points, cap, redFlag?.cap ?: 100) }
    return DailyWellness(date, score, points, checks, redFlag, factors)
}

internal fun wellnessSummary(
    pet: Pet,
    window: WellnessWindow,
    logs: List<LogEntry>,
    today: LocalDate,
    care: List<UpcomingCare> = emptyList(),
    weightRange: BreedWeightRange? = null
): WellnessSummary {
    val days = (0 until MAX_WINDOW_DAYS).map {
        dailyWellness(pet, today.minusDays(it.toLong()), logs, care, weightRange)
    }
    val scores = days.map { it.score }
    val todayWellness = days.first()
    val silentDays = scores.indexOfFirst { it != null }.let { if (it < 0) MAX_WINDOW_DAYS else it }
    val windowDays = days.take(window.days)
    val factors = WellnessFactor.entries.associateWith { factor ->
        when (factor) {
            WellnessFactor.WEIGHT, WellnessFactor.VACCINES -> todayWellness.factors.getValue(factor)
            else -> windowDays.firstOrNull { (it.factors[factor] ?: 0) > 0 }?.factors?.get(factor) ?: 0
        }
    }
    val hasAnyData = scores.any { it != null }
    val daysLogged = windowDays.count { it.score != null }
    val score: Int?
    val isIncomplete: Boolean
    val redFlag: RedFlag?
    when (window) {
        WellnessWindow.TODAY -> {
            score = todayWellness.score
            redFlag = todayWellness.redFlag
            isIncomplete = todayWellness.isIncomplete
        }
        else -> {
            redFlag = todayWellness.redFlag
            // Health, not effort: only logged days count. Missed days are the Care Score's
            // job, so a healthy but under-logged pet is not shown as unwell.
            score = weightedLoggedAverage(scores, window.days)?.roundToInt()
            isIncomplete = hasAnyData && daysLogged <= window.days * 0.6
        }
    }
    val recentWeek = scores.take(7).filterNotNull()
    val earlierWeek = scores.subList(7, MAX_WINDOW_DAYS).filterNotNull()
    val trendDelta = if (recentWeek.isNotEmpty() && earlierWeek.isNotEmpty()) {
        (recentWeek.average() - earlierWeek.average()).roundToInt()
    } else {
        null
    }
    return WellnessSummary(
        window = window,
        score = score,
        band = score?.let(::wellnessBand),
        isIncomplete = isIncomplete,
        daysLogged = daysLogged,
        checksLoggedToday = todayWellness.checksLogged,
        redFlag = redFlag,
        uncappedPoints = if (window == WellnessWindow.TODAY && todayWellness.score != null) {
            todayWellness.points
        } else {
            null
        },
        factors = factors,
        dailyScores = scores,
        trendDelta = trendDelta,
        silentDays = silentDays
    )
}

/**
 * Average of the logged days in the window. Days 1-7 count fully and days 8-14 count half, so
 * older days fade instead of dropping off. Null when nothing was logged in the window.
 */
private fun weightedLoggedAverage(scores: List<Int?>, days: Int): Double? {
    var total = 0.0
    var weight = 0.0
    for (index in 0 until days) {
        val score = scores[index] ?: continue
        val w = if (index >= 7) 0.5 else 1.0
        total += score * w
        weight += w
    }
    return if (weight == 0.0) null else total / weight
}

/**
 * The pet's mood face on Home. It shows health, not effort: today's score, or the most recent
 * logged day in the last week, so skipped days do not make the face look sad.
 */
internal enum class PetMood { HAPPY, SMILE, NEUTRAL, SAD, UNKNOWN }

internal data class PetMoodState(
    val mood: PetMood,
    val score: Int?,
    /** Fixed ring fill for a health state; null falls back to the score. */
    val ringFill: Float? = null,
    /** Spoken instead of the score when the face shows a health state. */
    val stateLabel: String? = null
)

internal fun petMood(
    pet: Pet,
    logs: List<LogEntry>,
    today: LocalDate,
    care: List<UpcomingCare> = emptyList(),
    weightRange: BreedWeightRange? = null
): PetMoodState {
    val dailyFactors = listOf(WellnessFactor.APPETITE, WellnessFactor.STOOL, WellnessFactor.ENERGY)
    val score = (0 until WellnessWindow.WEEK.days).asSequence()
        .map { dailyWellness(pet, today.minusDays(it.toLong()), logs, care, weightRange) }
        .firstOrNull { it.checksLogged > 0 }
        ?.let { day ->
            // Average only the checks that were logged, so a half-finished day is not a sad day.
            val logged = dailyFactors.mapNotNull { factor -> day.factors[factor]?.takeIf { it > 0 } }
            val health = (logged.average() * 100 / FACTOR_MAX).roundToInt()
            minOf(health, day.redFlag?.cap ?: 100)
        }
    val mood = when {
        score == null -> PetMood.UNKNOWN
        score >= 80 -> PetMood.HAPPY
        score >= 65 -> PetMood.SMILE
        score >= 50 -> PetMood.NEUTRAL
        else -> PetMood.SAD
    }
    return PetMoodState(mood, score)
}
