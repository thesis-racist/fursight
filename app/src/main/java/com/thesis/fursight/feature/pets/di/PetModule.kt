package com.thesis.fursight.feature.pets.di

import com.thesis.fursight.feature.pets.data.local.PetLocalCache
import com.thesis.fursight.feature.pets.data.remote.SupabaseBreedDataSource
import com.thesis.fursight.feature.pets.data.remote.SupabasePetDataSource
import com.thesis.fursight.feature.pets.data.remote.SupabaseVaccinationDataSource
import com.thesis.fursight.feature.pets.data.repository.DefaultPetRepository
import com.thesis.fursight.feature.pets.domain.repository.BreedCatalogRepository
import com.thesis.fursight.feature.pets.domain.repository.PetRepository
import com.thesis.fursight.feature.pets.domain.repository.VaccinationRepository
import com.thesis.fursight.feature.pets.presentation.viewmodel.PetsViewModel
import com.thesis.fursight.feature.pets.presentation.viewmodel.VaccinationViewModel
import com.thesis.fursight.feature.pets.data.remote.SupabaseHealthPassportDataSource
import com.thesis.fursight.core.domain.PetConditionsProvider
import com.thesis.fursight.feature.pets.domain.repository.HealthPassportRepository
import com.thesis.fursight.feature.pets.presentation.viewmodel.HealthPassportViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val petModule = module {
    single { PetLocalCache() }
    single {
        SupabasePetDataSource(
            auth = get(),
            postgrest = get(),
            storage = get()
        )
    }
    single<PetRepository> {
        DefaultPetRepository(
            remoteDataSource = get(),
            localCache = get(),
            context = get()
        )
    }
    single<BreedCatalogRepository> { SupabaseBreedDataSource(auth = get(), client = get()) }
    viewModel {
        PetsViewModel(
            petRepository = get(),
            breedCatalogRepository = get()
        )
    }
    single<VaccinationRepository> { SupabaseVaccinationDataSource(auth = get(), postgrest = get()) }
    viewModel { VaccinationViewModel(repository = get()) }
    single {
        SupabaseHealthPassportDataSource(auth = get(), postgrest = get(), storage = get(), context = get())
    }
    single<HealthPassportRepository> { get<SupabaseHealthPassportDataSource>() }
    // Other features read active conditions only through this core contract.
    single<PetConditionsProvider> { get<SupabaseHealthPassportDataSource>() }
    viewModel { HealthPassportViewModel(repository = get()) }
}
