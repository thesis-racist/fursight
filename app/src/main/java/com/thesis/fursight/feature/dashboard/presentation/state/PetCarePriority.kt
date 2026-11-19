package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.BreedWeightRange
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.util.PetWeightAssessment
import com.thesis.fursight.core.util.PetWeightStatus
import com.thesis.fursight.core.util.assessPetWeight
import com.thesis.fursight.feature.dashboard.domain.model.FuriAssessment
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import java.time.LocalDate

internal enum class CarePriority(val sectionTitle: String) {
    ATTENTION("Needs a closer look"),
    FOLLOW_UP("Care follow-up"),
    CHECK_IN("Ready for your care"),
    ON_TRACK("On track")
}

/**
 * How strongly a concern should be shown. A single off day is something to watch (amber);
 * only a serious sign, a sign that repeats on another day, or several signs at once is urgent (red).
 */
internal enum class ConcernLevel { OBSERVE, URGENT }

internal data class PetCareCardState(
    val pet: Pet,
    val priority: CarePriority,
    val headline: String,
    val detail: String,
    val sortScore: Int,
    val hasScheduledDueCare: Boolean = false,
    val sourceLogId: String? = null,
    val weightAssessment: PetWeightAssessment? = null,
    // Actionable guidance for an ATTENTION pet ("Needs a closer look"); null otherwise.
    val recommendation: String? = null,
    val concernLevel: ConcernLevel? = null,
    /** The pet's tone and state: the one health signal every chip, colour and face reads. */
    val health: PetTone? = null,
    val furiAssessment: FuriAssessment? = null
) {
    val healthState: PetHealthState?
        get() = if (isUrgent) PetHealthState.URGENT else health?.state

    val displayStatus: String get() = healthState?.label ?: "Not Assessed"

    val furiObservation: String? get() = (furiAssessment?.evidence ?: furiAssessment?.observation)
        ?.takeUnless { isUrgent }
    val furiNextStep: String? get() = when {
        isUrgent -> "Seek immediate veterinary care."
        else -> furiAssessment?.nextStep
    }

    val isUrgent: Boolean get() = concernLevel == ConcernLevel.URGENT || health?.state == PetHealthState.URGENT

    val statusTitle: String get() = healthState?.label ?: when {
        priority != CarePriority.ATTENTION -> priority.sectionTitle
        isUrgent -> "Needs a closer look"
        else -> "Observe"
    }
}

private data class CareSignal(
    val score: Int,
    val detail: String,
    val sourceLogId: String?,
    val recommendation: String,
    val level: ConcernLevel = ConcernLevel.OBSERVE
)

/** A sign seen again within this many days is a pattern, not a one-off. */
private const val RECURRENCE_WINDOW_DAYS = 2L

/**
 * A daily-check concern stays current for this many calendar days (today and the two days
 * before), then expires on its own, so a forgotten log cannot flag a pet forever (owner
 * decision, 2026-11-13). A newer normal log of the same check still clears it sooner.
 * `pet-care-chat` uses the same window.
 */
internal const val CONCERN_WINDOW_DAYS = 3L

internal fun isConcernCurrent(logDate: LocalDate, today: LocalDate): Boolean =
    !logDate.isBefore(today.minusDays(CONCERN_WINDOW_DAYS - 1)) && !logDate.isAfter(today)

/** Mucus, diarrhea, very poor appetite and blood; two of these at once are urgent. */
private const val SEVERE_SIGN_SCORE = 75

private fun recursOnAnotherDay(
    latest: LogEntry,
    history: List<LogEntry>,
    codes: Set<String>
): Boolean = history.any {
    it.type == latest.type && it.categoryCode in codes && it.date != latest.date &&
        !it.date.isBefore(latest.date.minusDays(RECURRENCE_WINDOW_DAYS)) && !it.date.isAfter(latest.date)
}

/**
 * Names what is off instead of a generic "Check in", so the headline matches the status chip:
 * an Observe concern is "a little off", an urgent one "needs a closer look".
 */
internal fun concernHeadline(name: String, type: LogType?, level: ConcernLevel): String {
    val subject = when (type) {
        LogType.STOOL -> "$name's stool"
        LogType.APPETITE -> "$name's appetite"
        else -> null
    }
    return when {
        level == ConcernLevel.URGENT && subject != null -> "$subject needs a closer look"
        level == ConcernLevel.URGENT -> "$name needs a closer look"
        subject != null -> "$subject is a little off"
        else -> "$name seems a little off"
    }
}

internal fun prioritizePetsForCare(
    pets: List<Pet>,
    logs: List<LogEntry>,
    today: LocalDate = LocalDate.now(),
    upcomingCare: List<UpcomingCare> = emptyList(),
    weightRangeForPet: (Pet) -> BreedWeightRange? = { null }
): List<PetCareCardState> {
    // A pet is only "on track" once something has been logged for it today.
    val todayByPet = logs
        .filter { it.date == today }
        .groupBy { it.petId }
    val historyByPet = logs.filter { !it.date.isAfter(today) }.groupBy { it.petId }

    return pets.map { pet ->
        val todayLogs = todayByPet[pet.id].orEmpty()
        val latestWeightLog = historyByPet[pet.id].orEmpty()
            .asSequence()
            .filter { log ->
                log.type == LogType.WEIGHT &&
                    log.date == today &&
                    log.numericValue?.let { it.isFinite() && it > 0.0 } == true
            }
            .maxWithOrNull(
                compareBy<LogEntry> { it.date }
                    .thenBy { it.createdAtMillis }
                    .thenBy { it.id }
            )
        val petForWeightAssessment = latestWeightLog?.numericValue?.let { loggedWeight ->
            pet.copy(weightKg = loggedWeight)
        } ?: pet
        val weightAssessment = assessPetWeight(petForWeightAssessment, weightRangeForPet(pet), today)
        val dueCare = upcomingCare.asSequence()
            .filter { it.petId == pet.id && !it.dueOn.isAfter(today) }
            .minWithOrNull(compareBy<UpcomingCare> { it.dueOn }.thenBy { it.id })
        val latestByType = historyByPet[pet.id].orEmpty().groupBy { it.type }.values.mapNotNull { sameType ->
            sameType.maxWithOrNull(
                compareBy<LogEntry> { it.date }
                    .thenBy { it.createdAtMillis }
                    .thenBy { it.id }
            )
        }
        val history = historyByPet[pet.id].orEmpty()
        // The latest log of each check decides; it only counts while it is recent.
        val signals = latestByType.filter { isConcernCurrent(it.date, today) }.mapNotNull { log ->
            when (log.type) {
                LogType.STOOL -> when (log.categoryCode) {
                    "BLOOD_PRESENT" -> CareSignal(
                        100,
                        "The latest stool log notes blood.",
                        log.id,
                        "Blood in stool can be serious. Contact your vet soon and keep " +
                            "${pet.name} hydrated and comfortable in the meantime.",
                        ConcernLevel.URGENT
                    )
                    "DIARRHEA" -> if (recursOnAnotherDay(log, history, setOf("DIARRHEA", "BLOOD_PRESENT"))) {
                        CareSignal(
                            95,
                            "Diarrhea has been logged on more than one day.",
                            log.id,
                            "Diarrhea that keeps coming back needs a vet's advice. Keep ${pet.name} " +
                                "drinking and call your vet today.",
                            ConcernLevel.URGENT
                        )
                    } else {
                        CareSignal(
                            90,
                            "The latest stool log notes diarrhea.",
                            log.id,
                            "Make sure ${pet.name} has plenty of fresh water and a gentle diet. " +
                                "If the diarrhea lasts more than a day, check in with your vet."
                        )
                    }
                    "MUCUS_PRESENT" -> CareSignal(
                        75,
                        "The latest stool log notes mucus.",
                        log.id,
                        "Mucus can point to an upset tummy. Keep an eye on ${pet.name}'s next " +
                            "few stools and call your vet if it keeps showing up."
                    )
                    "LOOSE" -> CareSignal(
                        65,
                        "The latest stool log notes a change.",
                        log.id,
                        "Stick to ${pet.name}'s regular food and watch the next few stools. " +
                            "Reach out to your vet if things don't settle soon."
                    )
                    else -> null
                }
                LogType.APPETITE -> when (log.categoryCode) {
                    "VERY_POOR" -> {
                        val recurring = recursOnAnotherDay(log, history, setOf("VERY_POOR"))
                        CareSignal(
                            if (recurring) 92 else 85,
                            if (recurring) "${pet.name} has eaten very little on more than one day."
                            else "The latest appetite log shows very poor intake.",
                            log.id,
                            "${pet.name} has barely eaten. Offer a favourite food, keep an eye on " +
                                "water intake, and contact your vet if it continues.",
                            if (recurring) ConcernLevel.URGENT else ConcernLevel.OBSERVE
                        )
                    }
                    "LOW" -> CareSignal(
                        60,
                        "The latest appetite log shows a change.",
                        log.id,
                        "Try smaller, tempting meals for ${pet.name} and keep an eye on their " +
                            "appetite over the next day."
                    )
                    else -> null
                }
                LogType.ENERGY -> when (log.categoryCode) {
                    "LETHARGIC" -> {
                        val recurring = recursOnAnotherDay(log, history, setOf("LETHARGIC"))
                        CareSignal(
                            if (recurring) 80 else 55,
                            if (recurring) "${pet.name} has been tired on more than one day."
                            else "The latest energy log shows ${pet.name} is tired.",
                            log.id,
                            "Let ${pet.name} rest with water nearby. Contact your vet if the " +
                                "tiredness lasts more than a day or comes with other changes.",
                            if (recurring) ConcernLevel.URGENT else ConcernLevel.OBSERVE
                        )
                    }
                    "FEAR", "ANXIETY", "ANGER" ->
                        CareSignal(
                            50,
                            "The latest behavior log shows a change.",
                            log.id,
                            "${pet.name} seems a little off. Offer a calm, quiet space and gentle " +
                                "reassurance, and watch for any other changes."
                        )
                    else -> null
                }
                else -> null
            }
        }
        // Two clear signs at once (for example diarrhea and very poor appetite) are urgent together.
        val severeSigns = signals.count { it.score >= SEVERE_SIGN_SCORE }
        val concern = signals.maxByOrNull { it.score }?.let { top ->
            if (severeSigns >= 2) top.copy(level = ConcernLevel.URGENT) else top
        }
        val weightConcern = weightAssessment?.let { assessment ->
            when (assessment.status) {
                PetWeightStatus.BELOW_EXPECTED_RANGE -> CareSignal(
                    70,
                    "${pet.name}'s weight looks low for this breed.",
                    latestWeightLog?.id,
                    "${pet.name}'s weight looks low for this breed. Review meal portions and " +
                        "check with your vet if it keeps dropping."
                )
                PetWeightStatus.ABOVE_EXPECTED_RANGE -> CareSignal(
                    70,
                    if (assessment.expectedRange == null) {
                        "${pet.name}'s weight looks unusually high."
                    } else {
                        "${pet.name}'s weight looks high for this breed."
                    },
                    latestWeightLog?.id,
                    if (assessment.expectedRange == null) {
                        "${pet.name}'s weight looks unusually high. Double-check the figure, then " +
                            "review portions and daily activity with your vet."
                    } else {
                        "${pet.name}'s weight looks high for this breed. Review portions and daily " +
                            "activity, and ask your vet for a healthy target weight."
                    }
                )
                else -> null
            }
        }
        // Weight is mention-only (owner decision, 2026-11-13): it can lead the card and a
        // Reminder when nothing else is off, but it never sets the concern level, so it never
        // changes the pet's health state. A daily-check concern always wins the headline.
        val highestConcern = concern ?: weightConcern

        when {
            highestConcern != null -> PetCareCardState(
                pet = pet,
                priority = CarePriority.ATTENTION,
                headline = if (highestConcern === weightConcern) {
                    "Review ${pet.name}'s weight"
                } else {
                    concernHeadline(pet.name, history.firstOrNull { it.id == highestConcern.sourceLogId }?.type,
                        highestConcern.level)
                },
                detail = highestConcern.detail,
                sortScore = highestConcern.score,
                sourceLogId = highestConcern.sourceLogId,
                weightAssessment = weightAssessment,
                recommendation = highestConcern.recommendation,
                concernLevel = concern?.level
            )
            dueCare != null -> PetCareCardState(
                pet = pet,
                priority = CarePriority.FOLLOW_UP,
                headline = if (dueCare.dueOn.isBefore(today))
                    "Review ${pet.name}'s overdue care"
                else "${pet.name} has care due today",
                detail = dueCare.title,
                sortScore = if (dueCare.dueOn.isBefore(today)) 55 else 45,
                hasScheduledDueCare = true,
                weightAssessment = weightAssessment
            )
            todayLogs.isEmpty() -> PetCareCardState(
                pet = pet,
                priority = CarePriority.CHECK_IN,
                headline = "Time for ${pet.name}'s care today",
                detail = "Nothing has been logged for ${pet.name} yet today.",
                sortScore = 20,
                weightAssessment = weightAssessment
            )
            else -> PetCareCardState(
                pet = pet,
                priority = CarePriority.ON_TRACK,
                headline = "${pet.name}'s care at a glance",
                detail = "Recent logs are ready to review.",
                sortScore = 10,
                weightAssessment = weightAssessment
            )
        }
    }.map { card ->
        card.copy(
            health = petTone(
                card.pet, historyByPet[card.pet.id].orEmpty(), today, upcomingCare,
                weightRangeForPet(card.pet), card.concernLevel
            )
        )
    }.sortedWith(
        compareByDescending<PetCareCardState> { it.sortScore }
            .thenBy { it.pet.name.lowercase() }
            .thenBy { it.pet.id }
    )
}
