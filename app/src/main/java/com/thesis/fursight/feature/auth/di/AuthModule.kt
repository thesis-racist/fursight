package com.thesis.fursight.feature.auth.di

import com.thesis.fursight.core.domain.CurrentUserProvider
import com.thesis.fursight.core.network.SupabaseClient
import com.thesis.fursight.feature.auth.data.local.AuthEntryStore
import com.thesis.fursight.feature.auth.data.local.SessionStore
import com.thesis.fursight.feature.auth.data.remote.GoogleSignInManager
import com.thesis.fursight.feature.auth.data.remote.SupabaseAuthDataSource
import com.thesis.fursight.feature.auth.data.repository.DefaultAuthRepository
import com.thesis.fursight.feature.auth.domain.repository.AuthRepository
import com.thesis.fursight.feature.auth.presentation.viewmodel.AuthEntryViewModel
import com.thesis.fursight.feature.auth.presentation.viewmodel.AuthViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val authModule = module {
    single { SupabaseAuthDataSource(get()) }
    single { SupabaseClient.sessionStore }
    single { GoogleSignInManager(androidContext(), get()) }
    single { AuthEntryStore(androidContext()) }

    single<AuthRepository> {
        DefaultAuthRepository(
            authDataSource = get(),
            sessionStore = get(),
            googleSignInManager = get()
        )
    }
    single<CurrentUserProvider> { get<AuthRepository>() }

    viewModel {
        AuthViewModel(
            authRepository = get()
        )
    }

    viewModel {
        val sessionStore = get<SessionStore>()
        AuthEntryViewModel(
            store = get(),
            hasPersistedSession = { sessionStore.hasPersistedSession() }
        )
    }
}
