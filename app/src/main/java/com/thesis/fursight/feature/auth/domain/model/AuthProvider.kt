package com.thesis.fursight.feature.auth.domain.model

/**
 * Enum representing the authentication provider used by the user.
 */
enum class AuthProvider {
    /** User signed up with email and password */
    EMAIL,

    /** User signed in with Google */
    GOOGLE
}