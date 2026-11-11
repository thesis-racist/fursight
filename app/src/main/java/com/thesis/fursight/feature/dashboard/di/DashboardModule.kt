package com.thesis.fursight.feature.dashboard.di

import com.thesis.fursight.feature.dashboard.data.remote.SupabaseUpcomingCareDataSource
import com.thesis.fursight.feature.dashboard.domain.repository.UpcomingCareRepository
import com.thesis.fursight.feature.dashboard.presentation.viewmodel.HomeCareViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val dashboardModule = module {
    single<UpcomingCareRepository> { SupabaseUpcomingCareDataSource(get(), get()) }
    viewModel { HomeCareViewModel(get(), getOrNull()) }
}
