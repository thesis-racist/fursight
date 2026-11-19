package com.thesis.fursight.feature.users.di

import com.thesis.fursight.feature.users.data.local.UserPreferencesStore
import com.thesis.fursight.feature.users.data.local.UserProfileStore
import com.thesis.fursight.feature.users.data.remote.SupabaseAccountDeletionDataSource
import com.thesis.fursight.feature.users.data.remote.SupabaseAccountAgreementDataSource
import com.thesis.fursight.feature.users.data.remote.SupabaseUserProfileDataSource
import com.thesis.fursight.feature.users.data.repository.DefaultUserProfileRepository
import com.thesis.fursight.feature.users.domain.repository.UserProfileRepository
import com.thesis.fursight.feature.users.domain.repository.AccountAgreementRepository
import com.thesis.fursight.feature.users.presentation.viewmodel.AccountAgreementViewModel
import com.thesis.fursight.feature.users.presentation.viewmodel.ProfileViewModel
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

private const val ACCOUNT_DELETION_TIMEOUT_SECONDS = 30L

val userModule = module {
    single<AccountAgreementRepository> { SupabaseAccountAgreementDataSource(get(), get(), get()) }
    viewModel { AccountAgreementViewModel(get()) }
    single {
        SupabaseUserProfileDataSource(
            auth = get(),
            postgrest = get(),
            storage = get()
        )
    }
    single { UserProfileStore(androidContext()) }
    single { UserPreferencesStore(androidContext()) }
    single {
        OkHttpClient.Builder()
            .callTimeout(ACCOUNT_DELETION_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .connectTimeout(ACCOUNT_DELETION_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(ACCOUNT_DELETION_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }
    single {
        SupabaseAccountDeletionDataSource(
            auth = get(),
            client = get()
        )
    }
    single<UserProfileRepository> {
        DefaultUserProfileRepository(
            context = androidContext(),
            localStore = get(),
            remoteDataSource = get(),
            accountDeletionDataSource = get()
        )
    }
    viewModel {
        ProfileViewModel(
            currentUserProvider = get(),
            profileRepository = get(),
            preferencesStore = get()
        )
    }
}
