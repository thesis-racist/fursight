package com.thesis.fursight.feature.users.presentation.state

import com.thesis.fursight.feature.users.domain.model.UserProfile

data class ProfileUiState(
    val profile: UserProfile? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)
