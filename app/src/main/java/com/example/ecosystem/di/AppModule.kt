package com.example.ecosystem.di

import com.example.ecosystem.data.repository.TripRepositoryImpl
import com.example.ecosystem.data.repository.WeatherRepository
import com.example.ecosystem.data.repository.FirebaseAccountRepository
import com.example.ecosystem.domain.repository.AuthRepository
import com.example.ecosystem.domain.repository.TripRepository
import com.example.ecosystem.presentation.viewmodel.AccountCreationViewModel
import com.example.ecosystem.presentation.viewmodel.TripListViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single<TripRepository> { TripRepositoryImpl() }
    single { WeatherRepository(get()) }
    single<AuthRepository> { FirebaseAccountRepository(get()) }
    viewModel { TripListViewModel(get(), get()) }
    viewModel { AccountCreationViewModel(get()) }
}
