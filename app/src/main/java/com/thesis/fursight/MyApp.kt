package com.thesis.fursight

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.thesis.fursight.core.network.SupabaseClient
import com.thesis.fursight.di.allModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()

        SupabaseClient.initialize(this)
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    "medical_reminders",
                    "FurSight alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }

        startKoin {
            androidContext(this@MyApp)
            modules(allModules)
        }
    }
}
