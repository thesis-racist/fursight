package com.thesis.fursight.feature.auth.domain.model

/**
 * Pure-Kotlin failure types for auth operations.
 * The data layer maps AuthRestException to these so no SDK type
 * crosses the domain boundary. The ViewModel maps these to
 * user-facing strings.
 */
sealed class AuthFailure(message: String) : Exception(message) {
    class InvalidCredentials : AuthFailure("invalid_credentials")
    class EmailNotConfirmed : AuthFailure("email_not_confirmed")
    class InvalidOrExpiredOtp : AuthFailure("otp_expired")
    class RateLimited : AuthFailure("over_rate_limit")
    class NetworkUnavailable : AuthFailure("network_unavailable")
    class WeakPassword : AuthFailure("weak_password")
    class EmailAlreadyRegistered : AuthFailure("email_already_registered")
    /** The user dismissed a provider picker; not an error, so no message is shown. */
    class Cancelled : AuthFailure("cancelled")
}