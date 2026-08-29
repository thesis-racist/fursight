package com.thesis.fursight.feature.vets.di

import com.thesis.fursight.feature.vets.data.remote.SupabaseVetDataSource
import com.thesis.fursight.feature.vets.data.repository.DefaultVetRepository
import com.thesis.fursight.feature.vets.domain.repository.VetRepository
import com.thesis.fursight.feature.vets.presentation.viewmodel.VetsViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val vetModule = module {
    single {
        SupabaseVetDataSource(
            auth = get(),
            // OkHttpClient is declared as a single in chatbotModule;
            // Koin resolves it globally so no re-declaration is needed here.
            client = get()
        )
    }
    single<VetRepository> {
        DefaultVetRepository(
            remoteDataSource = get()
        )
    }
    viewModel {
        VetsViewModel(
            vetRepository = get()
        )
    }
}