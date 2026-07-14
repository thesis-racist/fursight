package com.thesis.fursight.feature.auth.di

import com.thesis.fursight.core.domain.CurrentUserProvider
import com.thesis.fursight.feature.auth.data.local.SessionStore
import com.thesis.fursight.feature.auth.data.remote.GoogleSignInManager
import com.thesis.fursight.feature.auth.data.remote.SupabaseAuthDataSource
import com.thesis.fursight.feature.auth.data.repository.DefaultAuthRepository
import com.thesis.fursight.feature.auth.domain.repository.AuthRepository
import com.thesis.fursight.feature.auth.presentation.viewmodel.AuthViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val authModule = module {
    single { SupabaseAuthDataSource() }
    single { SessionStore(androidContext()) }
    single { GoogleSignInManager(androidContext(), get()) }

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
}
