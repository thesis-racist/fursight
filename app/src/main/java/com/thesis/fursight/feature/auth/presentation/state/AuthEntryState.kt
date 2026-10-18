package com.thesis.fursight.feature.auth.presentation.state

import com.thesis.fursight.feature.auth.domain.model.RememberedAccount

/** Which entry screen a signed-out user should land on. */
data class AuthEntryState(
    val introSeen: Boolean,
    val accounts: List<RememberedAccount>
)
