package com.thesis.fursight.feature.logs.di

import com.thesis.fursight.feature.logs.data.local.LogLocalCache
import com.thesis.fursight.feature.logs.data.repository.DefaultLogRepository
import com.thesis.fursight.feature.logs.domain.repository.LogRepository
import com.thesis.fursight.feature.logs.presentation.viewmodel.LogsViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val logModule = module {
    single { LogLocalCache() }
    single<LogRepository> { DefaultLogRepository(get()) }
    viewModel {
        LogsViewModel(
            logRepository = get()
        )
    }
}
