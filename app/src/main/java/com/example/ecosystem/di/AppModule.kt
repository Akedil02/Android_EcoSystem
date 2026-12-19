package com.example.ecosystem.di

import com.example.ecosystem.data.repository.TripRepositoryImpl
import com.example.ecosystem.data.repository.WeatherRepository
import com.example.ecosystem.data.repository.FirebaseAccountRepository
import com.example.ecosystem.data.repository.FirestoreTripRepository
import com.example.ecosystem.domain.repository.AuthRepository
import com.example.ecosystem.domain.repository.CloudTripRepository
import com.example.ecosystem.domain.repository.TripRepository
import com.example.ecosystem.presentation.viewmodel.AuthViewModel
import com.example.ecosystem.presentation.viewmodel.TripListViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single<TripRepository> { TripRepositoryImpl() }
    single { WeatherRepository(get()) }
    single<AuthRepository> { FirebaseAccountRepository(get(), get(), get()) }
    single<CloudTripRepository> { FirestoreTripRepository(get(), get()) }
    viewModel {
        val auth = get<AuthRepository>()
        val preferences = androidContext().getSharedPreferences("rides_${auth.currentUserId}", 0)
        TripListViewModel(get(), get(), get(), preferences, auth.currentEmail.orEmpty(), get())
    }
    viewModel { AuthViewModel(get()) }
}
