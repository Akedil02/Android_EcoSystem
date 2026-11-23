package com.example.ecosystem.data.repository

import com.example.ecosystem.data.remote.CurrentWeather
import com.example.ecosystem.data.remote.WeatherApi

class WeatherRepository(
    private val api: WeatherApi
) {
    suspend fun getWeather(latitude: Double, longitude: Double): CurrentWeather =
        api.getCurrentWeather(latitude = latitude, longitude = longitude).current
}
