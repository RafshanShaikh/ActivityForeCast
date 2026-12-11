package com.example.activityforecast.domain.model

// Wraps a 7-day daily weather forecast along with its source and freshness metadata.
// Helps the UI distinguish between live network responses and offline cached snapshots.
data class WeatherForecast(
    val city: City,
    val days: List<DailyWeather>,
    val fetchedAtEpochMillis: Long,
    val dataSource: DataSource,
    val isStaleFallback: Boolean = false
)

// Indicates whether the displayed forecast came from Open-Meteo or Room cache.
// Enables clear offline status indicators without leaking storage details into UI.
enum class DataSource {
    NETWORK,
    CACHE
}
