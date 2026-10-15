package com.thesis.fursight.feature.notifications.di

import com.thesis.fursight.feature.notifications.data.repository.SupabaseNotificationRepository
import com.thesis.fursight.feature.notifications.data.push.PushRegistration
import com.thesis.fursight.feature.notifications.domain.repository.NotificationRepository
import com.thesis.fursight.feature.notifications.presentation.viewmodel.NotificationsViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val notificationModule = module {
    single { PushRegistration(androidContext(), get(), get()) }
    single<NotificationRepository> { SupabaseNotificationRepository(get(), get(), get()) }
    viewModel { NotificationsViewModel(get()) }
}
