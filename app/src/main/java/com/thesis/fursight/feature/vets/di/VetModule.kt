package com.thesis.fursight.feature.vets.di

<<<<<<< HEAD
import com.thesis.fursight.feature.vets.data.remote.SupabaseVetClinicDataSource
import com.thesis.fursight.feature.vets.domain.repository.VetClinicRepository
import com.thesis.fursight.feature.vets.presentation.viewmodel.VetClinicViewModel
=======
import com.thesis.fursight.feature.vets.data.remote.SupabaseVetDataSource
import com.thesis.fursight.feature.vets.data.repository.DefaultVetRepository
import com.thesis.fursight.feature.vets.domain.repository.VetRepository
import com.thesis.fursight.feature.vets.presentation.viewmodel.VetsViewModel
>>>>>>> 379e2cda774e4cfc0ac91afa8b346230255f335f
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val vetModule = module {
<<<<<<< HEAD
    single<VetClinicRepository> { SupabaseVetClinicDataSource(get(), get()) }
    viewModel { VetClinicViewModel(get()) }
}
=======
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
>>>>>>> 379e2cda774e4cfc0ac91afa8b346230255f335f
