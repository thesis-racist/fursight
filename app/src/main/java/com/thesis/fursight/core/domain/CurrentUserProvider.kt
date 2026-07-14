package com.thesis.fursight.core.domain

import com.thesis.fursight.core.model.AuthenticatedUser

interface CurrentUserProvider {
    fun getCurrentUser(): AuthenticatedUser?
}
