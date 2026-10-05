package com.thesis.fursight.feature.users.di

import com.thesis.fursight.core.domain.AiSuggestionsProvider
import com.thesis.fursight.feature.users.data.local.UserProfileStore
import com.thesis.fursight.feature.users.data.remote.SupabaseUserProfileDataSource
import com.thesis.fursight.feature.users.data.repository.DefaultUserProfileRepository
import com.thesis.fursight.feature.users.domain.repository.UserProfileRepository
import com.thesis.fursight.feature.users.presentation.viewmodel.ProfileViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val userModule = module {
    single {
        SupabaseUserProfileDataSource(
            auth = get(),
            postgrest = get(),
            storage = get()
        )
    }
    single { UserProfileStore(androidContext()) }
    single<UserProfileRepository> {
        DefaultUserProfileRepository(
            context = androidContext(),
            localStore = get(),
            remoteDataSource = get()
        )
    }
    viewModel {
        ProfileViewModel(
            currentUserProvider = get(),
            profileRepository = get(),
            aiSuggestionsProvider = get<AiSuggestionsProvider>()
        )
    }
}
