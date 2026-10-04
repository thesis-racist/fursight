package com.thesis.fursight.feature.vets.di

import com.thesis.fursight.feature.vets.data.remote.SupabaseVetClinicDataSource
import com.thesis.fursight.feature.vets.domain.repository.VetClinicRepository
import com.thesis.fursight.feature.vets.presentation.viewmodel.VetClinicViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val vetModule = module {
    single<VetClinicRepository> { SupabaseVetClinicDataSource(get(), get()) }
    viewModel { VetClinicViewModel(get()) }
}
