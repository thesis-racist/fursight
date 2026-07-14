package com.thesis.fursight.feature.auth.presentation.state

/**
 * Current step in the email authentication flow.
 */
enum class EmailAuthStep {
    None,
    RegistrationOtp,
    LoginNeedsVerification,
    Complete
}
