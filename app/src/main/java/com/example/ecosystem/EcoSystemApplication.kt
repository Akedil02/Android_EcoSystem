package com.example.ecosystem

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import com.example.ecosystem.di.appModule
import com.example.ecosystem.di.firebaseModule
import com.example.ecosystem.di.networkModule

class EcoSystemApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@EcoSystemApplication)
            modules(networkModule, firebaseModule, appModule)
        }
    }
}
