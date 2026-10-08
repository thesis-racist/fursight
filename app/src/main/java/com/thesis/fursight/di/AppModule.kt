package com.thesis.fursight.di

import com.thesis.fursight.PetCareContextAdapter
import com.thesis.fursight.core.domain.PetCareContextProvider
import com.thesis.fursight.core.network.SupabaseClient
import com.thesis.fursight.core.ui.theme.ThemeViewModel
import com.thesis.fursight.feature.auth.di.authModule
import com.thesis.fursight.feature.calendar.di.calendarModule
import com.thesis.fursight.feature.chatbot.di.chatbotModule
import com.thesis.fursight.feature.dashboard.di.dashboardModule
import com.thesis.fursight.feature.logs.di.logModule
import com.thesis.fursight.feature.notifications.di.notificationModule
import com.thesis.fursight.feature.pets.di.petModule
import com.thesis.fursight.feature.users.di.userModule
import com.thesis.fursight.feature.vets.di.vetModule
import org.koin.android.ext.koin.androidApplication
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single { SupabaseClient.client }
    single { SupabaseClient.auth }
    single { SupabaseClient.postgrest }
    single { SupabaseClient.storage }
    single<PetCareContextProvider> { PetCareContextAdapter(get(), get()) }

    viewModel {
        ThemeViewModel(
            application = androidApplication()
        )
    }
}

val allModules = listOf(
    appModule,
    authModule,
    petModule,
    logModule,
    notificationModule,
    chatbotModule,
    dashboardModule,
    calendarModule,
    userModule,
    vetModule
)
