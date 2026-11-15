package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.BreedWeightRange
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Pet tone and state: the single health signal behind every colour, chip and mood face.
 *
 * Each day with a daily check gets a target (0-100). The tone is a replay of the last 14 days
 * that moves toward each target gradually, falling faster than it recovers, so one bad day
 * nudges the colour and a sustained slide keeps pulling it. Silent days hold the tone and
 * lower the confidence instead. The state reads the tone together with its direction.
 *
 * Spec: `.agents/pet-tone-and-state-spec.md`.
 */
internal enum class PetHealthState(val label: String) {
    THRIVING("Doing great"),
    STEADY("Doing well"),
    DRIFTING("Drifting"),
    OBSERVE("Observe"),
    CONCERN("Needs a closer look"),
    URGENT("Contact your vet"),
    RECOVERING("Recovering"),
    QUIET("Quiet");

    /** States that ask the owner to look: they pulse and are shown with an icon and label. */
    val needsLook: Boolean get() = this == OBSERVE || this == CONCERN || this == URGENT
}

internal enum class ToneDirection { RISING, STEADY, FALLING }

/** One day's graded colour, newest-first in [PetTone.days]. Codes match the AI payload. */
internal enum class ToneGrade(val code: Char) {
    GREEN('G'), LIME('L'), AMBER('A'), ORANGE('O'), RED('R');

    companion object {
        fun of(target: Int): ToneGrade = when {
            target >= 80 -> GREEN
            target >= 62 -> LIME
            target >= 45 -> AMBER
            target >= 25 -> ORANGE
            else -> RED
        }
    }
}

internal data class PetTone(
    /** Smoothed health, 0-100; null when the last 14 days hold no daily check. */
    val tone: Int?,
    /** 1.0 when recently logged, fading to [MIN_CONFIDENCE] after several silent days. */
    val confidence: Float,
    val state: PetHealthState,
    val direction: ToneDirection,
    /** The daily check pulling the tone down (2 points or less on 3 of the last 5 days). */
    val driver: WellnessFactor?,
    val silentDays: Int,
    /** Today first, then the 13 earlier days; null days had no daily check. */
    val days: List<ToneGrade?>,
    val daysInState: Int
)

internal const val TONE_WINDOW_DAYS = MAX_WINDOW_DAYS
internal const val MIN_CONFIDENCE = 0.35f
private const val ALPHA_DOWN = 0.40
private const val ALPHA_UP = 0.25
private const val BLOOD_TONE = 15.0
private const val AMBER_CAP = 59.0
private const val HYSTERESIS = 4
private const val SLOPE_DAYS = 3
private const val SLOPE_TRIGGER = 6
private const val QUIET_AFTER_DAYS = 4
private const val OBSERVE_TO_CONCERN_DAYS = 3
private const val DRIVER_LOOKBACK = 5
private const val DRIVER_MIN_DAYS = 3
private const val URGENT_FLAG_DAYS = 2L
private val dailyFactors = listOf(WellnessFactor.APPETITE, WellnessFactor.STOOL, WellnessFactor.ENERGY)

/**
 * The day's health target: 80% the average of the checks actually logged (a half-logged day
 * is not a sad day) and 20% vaccines, capped by the same red flags as the Wellness Score.
 * Null when no daily check was logged. Weight is left out: it is mention-only and never moves
 * the health state (owner decision, 2026-11-13), and `pet-care-chat` computes the same target.
 */
internal fun toneTarget(day: DailyWellness): Int? {
    val logged = dailyFactors.mapNotNull { factor -> day.factors[factor]?.takeIf { it > 0 } }
    if (logged.isEmpty()) return null
    val checks = logged.average() * 20.0
    val carry = day.factors[WellnessFactor.VACCINES]?.let { it * 20.0 } ?: checks
    val target = 0.8 * checks + 0.2 * carry
    return minOf(target, (day.redFlag?.cap ?: 100).toDouble()).roundToInt()
}

private fun levelFor(tone: Int, previous: PetHealthState?): PetHealthState {
    // Levels from best to worst with their lower bounds.
    val levels = listOf(
        PetHealthState.THRIVING to 85,
        PetHealthState.STEADY to 65,
        PetHealthState.OBSERVE to 45,
        PetHealthState.CONCERN to 30,
        PetHealthState.URGENT to 0
    )
    val raw = levels.first { tone >= it.second }.first
    val prevLevel = previous?.let { prev ->
        when (prev) {
            PetHealthState.DRIFTING -> PetHealthState.STEADY
            PetHealthState.RECOVERING -> PetHealthState.OBSERVE
            PetHealthState.QUIET -> null
            else -> prev
        }
    } ?: return raw
    val rawIndex = levels.indexOfFirst { it.first == raw }
    val prevIndex = levels.indexOfFirst { it.first == prevLevel }
    // Hysteresis: climbing back to a better level needs the tone clear of the boundary by a few
    // points, so a tone hovering on a line does not flip the state every day.
    if (rawIndex < prevIndex) {
        val boundary = levels[prevIndex - 1].second
        if (tone < boundary + HYSTERESIS) return prevLevel
    }
    return raw
}

/**
 * Replays the last [TONE_WINDOW_DAYS] days oldest to newest. Deterministic and stateless, so
 * every device (and the AI context) reaches the same tone from the same logs.
 *
 * [concernLevel] is the current concern from the care-priority rules: an urgent concern makes
 * the state urgent and any concern holds it at Observe or worse, so the chip, the headline and
 * the colour can never disagree.
 */
internal fun petTone(
    pet: Pet,
    logs: List<LogEntry>,
    today: LocalDate,
    care: List<UpcomingCare> = emptyList(),
    weightRange: BreedWeightRange? = null,
    concernLevel: ConcernLevel? = null
): PetTone {
    val petLogs = logs.filter { it.petId == pet.id && !it.date.isAfter(today) }
    val days = (TONE_WINDOW_DAYS - 1 downTo 0).map { today.minusDays(it.toLong()) }
    var tone: Double? = null
    var amberLock: WellnessFactor? = null
    var silent = 0
    var state: PetHealthState? = null
    var daysInState = 0
    var observeRun = 0
    var worstRecent = 0
    val tones = mutableListOf<Double?>()
    val grades = mutableListOf<ToneGrade?>()
    val dayScores = mutableListOf<DailyWellness>()

    days.forEach { date ->
        val day = dailyWellness(pet, date, petLogs, care, weightRange)
        dayScores += day
        val target = toneTarget(day)
        grades += target?.let(ToneGrade::of)
        if (target == null) {
            if (tone != null) silent++
        } else {
            silent = 0
            val current = tone
            tone = if (current == null) {
                target.toDouble()
            } else {
                val alpha = if (target < current) ALPHA_DOWN else ALPHA_UP
                current + alpha * (target - current)
            }
            // Amber flags hold the tone at 59 until a normal log of that same check.
            when (day.redFlag) {
                RedFlag.DIARRHEA -> amberLock = WellnessFactor.STOOL
                RedFlag.VERY_POOR_APPETITE -> amberLock = WellnessFactor.APPETITE
                else -> amberLock?.let { lock -> if ((day.factors[lock] ?: 0) >= 4) amberLock = null }
            }
            if (amberLock != null) tone = minOf(tone!!, AMBER_CAP)
            if (day.redFlag == RedFlag.BLOOD_IN_STOOL) tone = minOf(tone!!, BLOOD_TONE)
        }
        tones += tone

        val currentTone = tone?.roundToInt()
        val next = if (currentTone == null) {
            PetHealthState.QUIET
        } else {
            val back = tones.getOrNull(tones.size - 1 - SLOPE_DAYS)
            val slope = back?.let { currentTone - it.roundToInt() } ?: 0
            // A direction needs two moves in a row: one bad day is a nudge, not a trend.
            val t1 = tones.getOrNull(tones.size - 2)
            val t2 = tones.getOrNull(tones.size - 3)
            val falling = t1 != null && t2 != null && tone!! < t1 - 0.5 && t1 < t2 - 0.5
            val rising = t1 != null && t2 != null && tone!! > t1 + 0.5 && t1 > t2 + 0.5
            var level = levelFor(currentTone, state)
            if (level == PetHealthState.OBSERVE) observeRun++ else observeRun = 0
            if (level == PetHealthState.OBSERVE && observeRun >= OBSERVE_TO_CONCERN_DAYS && slope <= 0) {
                level = PetHealthState.CONCERN
            }
            worstRecent = if (level.ordinal >= PetHealthState.OBSERVE.ordinal &&
                level != PetHealthState.QUIET) 7 else maxOf(0, worstRecent - 1)
            when {
                silent >= QUIET_AFTER_DAYS -> PetHealthState.QUIET
                (level == PetHealthState.THRIVING || level == PetHealthState.STEADY) &&
                    falling && slope <= -SLOPE_TRIGGER -> PetHealthState.DRIFTING
                level != PetHealthState.URGENT && level != PetHealthState.CONCERN &&
                    currentTone < 80 && rising && slope >= SLOPE_TRIGGER && worstRecent > 0 &&
                    state?.let { it.needsLook || it == PetHealthState.RECOVERING } == true ->
                    PetHealthState.RECOVERING
                else -> level
            }
        }
        daysInState = if (next == state) daysInState + 1 else 1
        state = next
    }

    val bloodRecently = petLogs.any {
        it.type == LogType.STOOL && it.categoryCode == "BLOOD_PRESENT" &&
            !it.date.isBefore(today.minusDays(URGENT_FLAG_DAYS))
    }
    var finalState = state ?: PetHealthState.QUIET
    finalState = when {
        bloodRecently || concernLevel == ConcernLevel.URGENT -> PetHealthState.URGENT
        concernLevel == ConcernLevel.OBSERVE && !finalState.needsLook -> PetHealthState.OBSERVE
        else -> finalState
    }
    if (finalState != state) daysInState = 1

    val newest = tones.last()
    val slope = tones.getOrNull(tones.size - 1 - SLOPE_DAYS)?.let { back ->
        newest?.let { (it - back).roundToInt() }
    } ?: 0
    val direction = when {
        slope >= SLOPE_TRIGGER -> ToneDirection.RISING
        slope <= -SLOPE_TRIGGER -> ToneDirection.FALLING
        else -> ToneDirection.STEADY
    }
    val recent = dayScores.takeLast(DRIVER_LOOKBACK)
    val driver = dailyFactors
        .map { factor -> factor to recent.count { (it.factors[factor] ?: 0) in 1..2 } }
        .filter { it.second >= DRIVER_MIN_DAYS }
        .maxByOrNull { it.second }?.first

    return PetTone(
        tone = newest?.roundToInt(),
        confidence = toneConfidence(silent),
        state = finalState,
        direction = direction,
        driver = driver,
        silentDays = if (newest == null) TONE_WINDOW_DAYS else silent,
        days = grades.reversed(),
        daysInState = daysInState
    )
}

/**
 * How urgently a state asks for the owner's attention, most urgent first. Recovering pets
 * still need watching, and Quiet pets need a check-in, so both come before Doing well (Steady) and Doing great (Thriving).
 */
internal val PetHealthState.attentionRank: Int
    get() = when (this) {
        PetHealthState.URGENT -> 0
        PetHealthState.CONCERN -> 1
        PetHealthState.OBSERVE -> 2
        PetHealthState.DRIFTING -> 3
        PetHealthState.RECOVERING -> 4
        PetHealthState.QUIET -> 5
        PetHealthState.STEADY -> 6
        PetHealthState.THRIVING -> 7
    }

/**
 * Orders pets by health state, most urgent first (Home carousel and View all). Within a state:
 * the stronger concern or care need first, then the lower tone, then name.
 */
internal fun orderCardsByHealthState(cards: List<PetCareCardState>): List<PetCareCardState> =
    cards.sortedWith(
        compareBy<PetCareCardState> { it.health?.state?.attentionRank ?: PetHealthState.QUIET.attentionRank }
            .thenByDescending { it.sortScore }
            .thenBy { it.health?.tone ?: Int.MAX_VALUE }
            .thenBy { it.pet.name.lowercase() }
            .thenBy { it.pet.id }
    )

/**
 * The ring fill for each state (owner decision, 2026-11-13): a fixed amount, so a state that
 * needs more attention always looks emptier and the ring can never disagree with the order.
 * Quiet is empty (drawn as a grey dashed ring).
 */
internal val PetHealthState.ringFill: Float
    get() = when (this) {
        PetHealthState.THRIVING -> 1f
        PetHealthState.STEADY -> 0.80f
        PetHealthState.RECOVERING -> 0.65f
        PetHealthState.DRIFTING -> 0.60f
        PetHealthState.OBSERVE -> 0.45f
        PetHealthState.CONCERN -> 0.30f
        PetHealthState.URGENT -> 0.15f
        PetHealthState.QUIET -> 0f
    }

/** Full confidence for 0-1 silent days, then fading linearly to [MIN_CONFIDENCE] at 5. */
internal fun toneConfidence(silentDays: Int): Float = when {
    silentDays <= 1 -> 1f
    silentDays >= 5 -> MIN_CONFIDENCE
    else -> 1f - (silentDays - 1) * (1f - MIN_CONFIDENCE) / 4f
}
