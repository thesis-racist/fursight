package com.thesis.fursight.feature.dashboard.domain.model

import java.time.LocalDate

enum class CareFollowUpAction {
    COMPLETED,
    RESCHEDULED
}

data class CareFollowUpUpdate(
    val careId: String,
    val action: CareFollowUpAction,
    val outcome: String,
    val scheduledDueOn: LocalDate,
    val loggedOn: LocalDate,
    val nextDueOn: LocalDate? = null
) {
    init {
        require(careId.isNotBlank())
        require(outcome.trim().length in 1..1_200)
        when (action) {
            CareFollowUpAction.COMPLETED -> require(nextDueOn == null)
            CareFollowUpAction.RESCHEDULED -> require(nextDueOn != null && !nextDueOn.isBefore(loggedOn))
        }
    }
}
