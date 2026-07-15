package com.thesis.fursight.feature.chatbot.di

import com.thesis.fursight.feature.chatbot.data.remote.PhiRemoteDataSource
import com.thesis.fursight.feature.chatbot.data.repository.DefaultPhiRepository
import com.thesis.fursight.feature.chatbot.domain.repository.PhiRepository
import com.thesis.fursight.feature.chatbot.presentation.viewmodel.ChatbotViewModel
import okhttp3.OkHttpClient
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val chatbotModule = module {
    single { OkHttpClient() }
    single {
        PhiRemoteDataSource(
            auth = get(),
            client = get()
        )
    }
    single<PhiRepository> {
        DefaultPhiRepository(
            remoteDataSource = get()
        )
    }
    viewModel {
        ChatbotViewModel(
            contextProvider = get(),
            phiRepository = get()
        )
    }
}
