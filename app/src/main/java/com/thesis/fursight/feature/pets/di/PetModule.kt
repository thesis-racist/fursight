package com.thesis.fursight.feature.pets.di

import com.thesis.fursight.feature.pets.data.local.PetLocalCache
import com.thesis.fursight.feature.pets.data.repository.DefaultPetRepository
import com.thesis.fursight.feature.pets.domain.repository.PetRepository
import org.koin.dsl.module

val petModule = module {
    single { PetLocalCache() }
    single<PetRepository> { DefaultPetRepository(get(), get()) }
}