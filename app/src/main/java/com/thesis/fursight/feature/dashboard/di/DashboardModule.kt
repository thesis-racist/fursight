package com.thesis.fursight.feature.dashboard.di

import com.thesis.fursight.feature.dashboard.presentation.viewmodel.HomeViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val dashboardModule = module {
    viewModel { HomeViewModel(get(), get(), get()) }
}