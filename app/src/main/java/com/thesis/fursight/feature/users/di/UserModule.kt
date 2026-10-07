package com.thesis.fursight.feature.users.di

import com.thesis.fursight.core.domain.AiSuggestionsProvider
import com.thesis.fursight.core.domain.NotificationDeliveryPreferenceProvider
import com.thesis.fursight.feature.users.data.local.UserPreferencesStore
import com.thesis.fursight.feature.users.data.local.UserProfileStore
import com.thesis.fursight.feature.users.data.remote.SupabaseAccountDeletionDataSource
import com.thesis.fursight.feature.users.data.remote.SupabaseUserProfileDataSource
import com.thesis.fursight.feature.users.data.repository.DefaultUserProfileRepository
import com.thesis.fursight.feature.users.domain.repository.UserProfileRepository
import com.thesis.fursight.feature.users.presentation.viewmodel.ProfileViewModel
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

private const val ACCOUNT_DELETION_TIMEOUT_SECONDS = 30L

/**
 * Qualifier for the account-deletion HTTP client. It is deliberately short so a
 * hung delete-account call fails fast, and it must not be shared with the Phi
 * client: Koin resolves an unqualified `OkHttpClient` to the later-registered
 * module, which would silently drop Phi's 135s read timeout to 30s.
 */
val ACCOUNT_DELETION_CLIENT = named("accountDeletionHttpClient")

val userModule = module {
    single {
        SupabaseUserProfileDataSource(
            auth = get(),
            postgrest = get(),
            storage = get()
        )
    }
    single { UserProfileStore(androidContext()) }
    single { UserPreferencesStore(androidContext()) }
    single<AiSuggestionsProvider> { get<UserPreferencesStore>() }
    single<NotificationDeliveryPreferenceProvider> { get<UserPreferencesStore>() }
    single(ACCOUNT_DELETION_CLIENT) {
        OkHttpClient.Builder()
            .callTimeout(ACCOUNT_DELETION_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .connectTimeout(ACCOUNT_DELETION_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(ACCOUNT_DELETION_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }
    single {
        SupabaseAccountDeletionDataSource(
            auth = get(),
            client = get(ACCOUNT_DELETION_CLIENT)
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
