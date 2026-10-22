package com.thesis.fursight.feature.auth.presentation.state

/** Which auth form the login screen opens on, chosen by the intro or account picker. */
enum class AuthStartMode {
    Login,
    Register,
    ForgotPassword
}
