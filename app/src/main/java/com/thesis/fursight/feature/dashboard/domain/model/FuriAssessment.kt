package com.thesis.fursight.feature.dashboard.domain.model

import com.thesis.fursight.core.model.LogType

internal enum class FuriPetStatus(val label: String, val attentionRank: Int) {
    URGENT("Urgent", 0),
    NEEDS_ATTENTION("Needs Attention", 1),
    FOR_MONITORING("For Monitoring", 2),
    NOT_ENOUGH_INFORMATION("Not Enough Information", 3),
    NO_CONCERNS_REPORTED("No Concerns Reported", 4)
}

internal data class FuriAssessment(
    val status: FuriPetStatus,
    val observation: String,
    val nextStep: String,
    val evidence: String? = null,
    val isFallback: Boolean = false,
    val nextCheck: LogType? = null
)
