package com.thesis.fursight.di

import android.content.Context
import com.thesis.fursight.core.network.SupabaseClient
import com.thesis.fursight.feature.logs.data.repository.Repository
import com.thesis.fursight.feature.logs.data.local.LogLocalCache
import com.thesis.fursight.feature.pets.data.local.PetLocalCache
import com.thesis.fursight.feature.pets.data.PetRepository
import com.thesis.fursight.feature.users.data.local.UserProfileStore
import com.thesis.fursight.feature.users.data.UserProfileRepository
import com.thesis.fursight.feature.chatbot.data.repository.PhiRepository as LegacyPhiRepository
import com.thesis.fursight.feature.auth.di.authModule
import com.thesis.fursight.feature.pets.di.petModule
import com.thesis.fursight.feature.logs.di.logModule
import com.thesis.fursight.feature.chatbot.di.chatbotModule
import com.thesis.fursight.feature.users.di.userModule
import com.thesis.fursight.feature.dashboard.di.dashboardModule
import com.thesis.fursight.feature.vets.di.vetsModule
import com.thesis.fursight.feature.calendar.di.calendarModule
import com.thesis.fursight.unrefactored.viewmodel.AppViewModel
import com.thesis.fursight.unrefactored.viewmodel.SessionViewModel
import org.koin.android.ext.koin.androidApplication
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

/**
 * Core/shared bindings + legacy ViewModel wiring.
 * Feature-specific bindings are in their respective di/ modules.
 */
val appModule = module {
    // ===== Supabase Clients (shared across features) =====
    single { SupabaseClient.client }
    single { SupabaseClient.auth }
    single { SupabaseClient.postgrest }
    single { SupabaseClient.storage }

    // ===== DataStore Stores (shared) =====
    single { UserProfileStore(androidContext()) }

    // ===== Data Sources (shared) =====
    single { PetLocalCache() }
    single { LogLocalCache() }

    // ===== Legacy Repositories (used by AppViewModel/SessionViewModel) =====
    single { UserProfileRepository() }
    single { PetRepository() }
    single { Repository() }
    single { LegacyPhiRepository() }

    // ===== Legacy ViewModels (live production code, see Phase 2) =====
    viewModel { AppViewModel(get(), get(), get()) }
    viewModel { SessionViewModel(androidApplication(), get(), get()) }
}

/**
 * Complete list of all Koin modules for the application.
 */
val allModules = listOf(
    appModule,
    authModule,
    petModule,
    logModule,
    chatbotModule,
    userModule,
    dashboardModule,
    vetsModule,
    calendarModule
)