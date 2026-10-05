package com.thesis.fursight.feature.chatbot.di

import com.thesis.fursight.core.domain.AiSuggestionsProvider
import com.thesis.fursight.feature.chatbot.data.local.ChatSuggestionPrefsStore
import com.thesis.fursight.feature.chatbot.data.remote.PhiRemoteDataSource
import com.thesis.fursight.feature.chatbot.data.repository.DefaultPhiRepository
import com.thesis.fursight.feature.chatbot.domain.repository.PhiRepository
import com.thesis.fursight.feature.chatbot.presentation.viewmodel.ChatbotViewModel
import okhttp3.OkHttpClient
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module
import java.util.concurrent.TimeUnit

val chatbotModule = module {
    single {
        OkHttpClient.Builder()
            .callTimeout(140, TimeUnit.SECONDS)
            .readTimeout(135, TimeUnit.SECONDS)
            .build()
    }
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
    single<AiSuggestionsProvider> { ChatSuggestionPrefsStore(androidContext()) }
    viewModel {
        ChatbotViewModel(
            contextProvider = get(),
            phiRepository = get(),
            aiSuggestionsProvider = get<AiSuggestionsProvider>()
        )
    }
}
