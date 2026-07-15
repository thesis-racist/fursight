package com.thesis.fursight.feature.auth.presentation.state


enum class EmailAuthStep {
    None,
    RegistrationOtp,
    LoginNeedsVerification,
    Complete
}
