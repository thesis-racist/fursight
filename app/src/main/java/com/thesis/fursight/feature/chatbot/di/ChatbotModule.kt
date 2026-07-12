package com.thesis.fursight.feature.chatbot.di

import com.thesis.fursight.feature.chatbot.data.repository.DefaultPhiRepository
import com.thesis.fursight.feature.chatbot.data.repository.PhiRepository as LegacyPhiRepository
import com.thesis.fursight.feature.chatbot.domain.repository.PhiRepository
import org.koin.dsl.module

val chatbotModule = module {
    single { LegacyPhiRepository() }
    single<PhiRepository> { DefaultPhiRepository(get()) }
}