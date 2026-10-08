package com.thesis.fursight

import android.app.Application
import com.thesis.fursight.core.common.notifications.createMedicalRemindersChannel
import com.thesis.fursight.core.network.SupabaseClient
import com.thesis.fursight.di.allModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()

        createMedicalRemindersChannel(this)
        SupabaseClient.initialize(this)

        startKoin {
            androidContext(this@MyApp)
            modules(allModules)
        }
    }
}
