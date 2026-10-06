package com.thesis.fursight.feature.chatbot.di

import com.thesis.fursight.core.domain.AiSuggestionsProvider
import com.thesis.fursight.feature.chatbot.data.remote.PhiRemoteDataSource
import com.thesis.fursight.feature.chatbot.data.repository.DefaultPhiRepository
import com.thesis.fursight.feature.chatbot.domain.repository.PhiRepository
import com.thesis.fursight.feature.chatbot.presentation.viewmodel.ChatbotViewModel
import okhttp3.OkHttpClient
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import java.util.concurrent.TimeUnit

/**
 * Qualifier for the Phi HTTP client. Phi responses are slow, so this client
 * carries a 135s read timeout; it must stay distinct from the short-timeout
 * account-deletion client or Koin's single-winner resolution would silently
 * shorten it and fail legitimate AI requests.
 */
val PHI_CLIENT = named("phiHttpClient")

val chatbotModule = module {
    single(PHI_CLIENT) {
        OkHttpClient.Builder()
            .callTimeout(140, TimeUnit.SECONDS)
            .readTimeout(135, TimeUnit.SECONDS)
            .build()
    }
    single {
        PhiRemoteDataSource(
            auth = get(),
            client = get(PHI_CLIENT)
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
            phiRepository = get(),
            aiSuggestionsProvider = get<AiSuggestionsProvider>()
        )
    }
}
