package com.thesis.fursight.core.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.thesis.fursight.feature.auth.domain.repository.AuthRepository
import com.thesis.fursight.feature.chatbot.data.repository.LegacyPhiRepository
import com.thesis.fursight.feature.logs.data.repository.Repository
import com.thesis.fursight.feature.pets.data.PetRepository
import com.thesis.fursight.feature.users.data.UserProfileRepository
import com.thesis.fursight.unrefactored.viewmodel.SessionViewModel

class ViewModelFactory(
    private val application: Application,
    private val repository: Repository,
    private val petRepository: PetRepository,
    private val phiRepository: LegacyPhiRepository,
    private val authRepository: AuthRepository,
    private val profileRepository: UserProfileRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(AppViewModel::class.java) -> {
                AppViewModel(
                    application = application,
                    repository = repository,
                    petRepository = petRepository,
                    phiRepository = phiRepository
                ) as T
            }

            modelClass.isAssignableFrom(SessionViewModel::class.java) -> {
                SessionViewModel(
                    app = application,
                    authRepository = authRepository,
                    profileRepository = profileRepository
                ) as T
            }

            else -> {
                throw IllegalArgumentException(
                    "Unknown ViewModel class: ${modelClass.name}"
                )
            }
        }
    }
}
