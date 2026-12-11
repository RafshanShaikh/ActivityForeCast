package com.example.activityforecast.domain.repository

import com.example.activityforecast.domain.model.AppResult
import com.example.activityforecast.domain.model.City
import com.example.activityforecast.domain.model.WeatherForecast
import kotlinx.coroutines.flow.Flow

// Defines the data contract for city geocoding, 7-day weather forecasts, and local cache.
// Keeps the domain layer completely decoupled from Retrofit and Room implementations.
interface ActivityForecastRepository {
    suspend fun searchCities(query: String): AppResult<List<City>>

    suspend fun getSevenDayForecast(
        city: City,
        forceRefresh: Boolean = false
    ): AppResult<WeatherForecast>

    fun observeRecentCities(): Flow<List<City>>

    suspend fun saveRecentCity(city: City)
}
