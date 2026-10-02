package com.thesis.fursight.feature.calendar.di

import com.thesis.fursight.feature.calendar.data.remote.SupabaseCalendarCareDataSource
import com.thesis.fursight.feature.calendar.domain.repository.CalendarCareRepository
import com.thesis.fursight.feature.calendar.presentation.viewmodel.CalendarCareViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val calendarModule = module {
    single<CalendarCareRepository> { SupabaseCalendarCareDataSource(get(), get()) }
    viewModel { CalendarCareViewModel(get()) }
}
