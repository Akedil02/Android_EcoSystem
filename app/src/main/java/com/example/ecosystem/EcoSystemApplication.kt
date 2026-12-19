package com.example.ecosystem

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import com.example.ecosystem.di.appModule
import com.example.ecosystem.di.firebaseModule
import com.example.ecosystem.di.networkModule

class EcoSystemApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel("ecosystem_updates", "Ecosystem updates", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        startKoin {
            androidLogger()
            androidContext(this@EcoSystemApplication)
            modules(networkModule, firebaseModule, appModule)
        }
    }
}
