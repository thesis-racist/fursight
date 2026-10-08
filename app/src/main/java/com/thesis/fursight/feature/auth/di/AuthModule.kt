package com.thesis.fursight.feature.auth.di

import com.google.firebase.messaging.FirebaseMessaging
import com.thesis.fursight.BuildConfig
import com.thesis.fursight.core.common.notifications.DefaultPushDeviceRepository
import com.thesis.fursight.core.common.notifications.InstallationIdStore
import com.thesis.fursight.core.common.notifications.SupabasePushDeviceDataSource
import com.thesis.fursight.core.domain.CurrentUserProvider
import com.thesis.fursight.core.domain.PushDeviceRepository
import com.thesis.fursight.core.network.SupabaseClient
import com.thesis.fursight.feature.auth.data.remote.GoogleSignInManager
import com.thesis.fursight.feature.auth.data.remote.SupabaseAuthDataSource
import com.thesis.fursight.feature.auth.data.repository.DefaultAuthRepository
import com.thesis.fursight.feature.auth.domain.repository.AuthRepository
import com.thesis.fursight.feature.auth.presentation.viewmodel.AuthViewModel
import com.thesis.fursight.feature.auth.presentation.viewmodel.PushDevicesViewModel
import kotlinx.coroutines.tasks.await
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val authModule = module {
    single { SupabaseAuthDataSource(get()) }
    single { SupabaseClient.sessionStore }
    single { GoogleSignInManager(androidContext(), get()) }

    single<AuthRepository> {
        DefaultAuthRepository(
            authDataSource = get(),
            sessionStore = get(),
            googleSignInManager = get()
        )
    }
    single { InstallationIdStore(androidContext()) }
    single { SupabasePushDeviceDataSource(get(), get()) }
    single<PushDeviceRepository> {
        DefaultPushDeviceRepository(
            auth = get(),
            installationStore = get(),
            dataSource = get(),
            tokenProvider = {
                runCatching {
                    FirebaseMessaging.getInstance().token.await()
                }.getOrNull()
            },
            appVersionProvider = { BuildConfig.VERSION_NAME }
        )
    }
    single<CurrentUserProvider> { get<AuthRepository>() }

    viewModel {
        AuthViewModel(
            authRepository = get()
        )
    }
    viewModel {
        PushDevicesViewModel(
            pushDeviceRepository = get()
        )
    }
}
