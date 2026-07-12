package com.thesis.fursight.feature.auth.di

import android.content.Context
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
    // Data sources
    single { SupabaseAuthDataSource() }
    single { SessionStore(androidContext()) }
    single { (context: Context) -> GoogleSignInManager(context) }

    // Repository
    single<AuthRepository> { DefaultAuthRepository(get(), get()) }

    // ViewModel
    viewModel { AuthViewModel(get(), get(), get()) }
}