package com.thesis.fursight.feature.dashboard.di

import com.thesis.fursight.feature.dashboard.data.remote.SupabaseUpcomingCareDataSource
import com.thesis.fursight.feature.dashboard.data.remote.SupabaseFuriAssessmentDataSource
import com.thesis.fursight.feature.dashboard.data.remote.SupabaseFuriInterventionDataSource
import com.thesis.fursight.feature.dashboard.domain.repository.FuriAssessmentRepository
import com.thesis.fursight.feature.dashboard.domain.repository.FuriInterventionRepository
import com.thesis.fursight.feature.dashboard.domain.repository.UpcomingCareRepository
import com.thesis.fursight.feature.dashboard.presentation.viewmodel.FuriAssessmentViewModel
import com.thesis.fursight.feature.dashboard.presentation.viewmodel.FuriInterventionViewModel
import com.thesis.fursight.feature.dashboard.presentation.viewmodel.HomeCareViewModel
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val dashboardModule = module {
    single<UpcomingCareRepository> { SupabaseUpcomingCareDataSource(get(), get()) }
    viewModel { HomeCareViewModel(get()) }
    single<FuriAssessmentRepository> {
        val client = get<OkHttpClient>().newBuilder()
            .callTimeout(140, TimeUnit.SECONDS)
            .readTimeout(135, TimeUnit.SECONDS)
            .build()
        SupabaseFuriAssessmentDataSource(get(), client)
    }
    viewModel { FuriAssessmentViewModel(get()) }
    single<FuriInterventionRepository> { SupabaseFuriInterventionDataSource(get(), get()) }
    viewModel { FuriInterventionViewModel(get()) }
}
