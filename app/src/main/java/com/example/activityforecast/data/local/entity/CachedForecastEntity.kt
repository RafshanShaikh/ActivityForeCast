package com.example.activityforecast.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

// Room entity storing the latest 7-day weather forecast snapshot for a city.
// Persists daily metrics as compact JSON along with a timestamp for cache freshness checks.
@Entity(tableName = "cached_forecasts")
data class CachedForecastEntity(
    @PrimaryKey
    val cityId: Long,
    val cityName: String,
    val country: String,
    val countryCode: String,
    val admin1: String?,
    val latitude: Double,
    val longitude: Double,
    val elevation: Double,
    val timezone: String,
    val dailyWeatherJson: String,
    val fetchedAtEpochMillis: Long
)
