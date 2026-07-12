package com.thesis.fursight.feature.logs.di

import com.thesis.fursight.feature.logs.data.local.LogLocalCache
import com.thesis.fursight.feature.logs.data.repository.DefaultLogRepository
import com.thesis.fursight.feature.logs.domain.repository.LogRepository
import org.koin.dsl.module

val logModule = module {
    single { LogLocalCache() }
    single<LogRepository> { DefaultLogRepository(get()) }
}