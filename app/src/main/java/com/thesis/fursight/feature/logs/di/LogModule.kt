package com.thesis.fursight.feature.logs.di

import com.thesis.fursight.feature.logs.data.local.LogMemoryStore
import com.thesis.fursight.feature.logs.data.remote.SupabaseLogDataSource
import com.thesis.fursight.feature.logs.data.repository.DefaultLogRepository
import com.thesis.fursight.feature.logs.domain.repository.LogRepository
import com.thesis.fursight.feature.logs.presentation.viewmodel.LogsViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val logModule = module {
    single {
        SupabaseLogDataSource(
            auth = get(),
            postgrest = get()
        )
    }
    single {
        LogMemoryStore()
    }
    single<LogRepository> {
        DefaultLogRepository(
            remoteDataSource = get(),
            memoryStore = get()
        )
    }
    viewModel {
        LogsViewModel(
            logRepository = get()
        )
    }
}
