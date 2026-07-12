package com.thesis.fursight.feature.auth.domain.usecase

import com.thesis.fursight.feature.auth.domain.repository.AuthRepository

/**
 * Use case for signing in with email and password.
 */
class SignInUseCase(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(email: String, password: String): Result<Unit> {
        return repository.signIn(email, password)
    }
}