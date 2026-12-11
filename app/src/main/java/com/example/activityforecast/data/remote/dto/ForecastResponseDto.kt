package com.example.activityforecast.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Models the top-level JSON payload returned by Open-Meteo's Forecast API endpoint.
// Contains parallel daily metric arrays aligned by index across the 7-day horizon.
@Serializable
data class ForecastResponseDto(
    @SerialName("latitude")
    val latitude: Double? = null,
    @SerialName("longitude")
    val longitude: Double? = null,
    @SerialName("elevation")
    val elevation: Double? = null,
    @SerialName("timezone")
    val timezone: String? = null,
    @SerialName("daily")
    val daily: DailyForecastDto? = null
)

// Holds parallel daily weather arrays returned under Open-Meteo's daily JSON object.
// Nullable element types protect against occasional missing readings from the API.
@Serializable
data class DailyForecastDto(
    @SerialName("time")
    val time: List<String> = emptyList(),
    @SerialName("weather_code")
    val weatherCode: List<Int?> = emptyList(),
    @SerialName("temperature_2m_max")
    val temperature2mMax: List<Double?> = emptyList(),
    @SerialName("temperature_2m_min")
    val temperature2mMin: List<Double?> = emptyList(),
    @SerialName("precipitation_sum")
    val precipitationSum: List<Double?> = emptyList(),
    @SerialName("precipitation_probability_max")
    val precipitationProbabilityMax: List<Int?> = emptyList(),
    @SerialName("snowfall_sum")
    val snowfallSum: List<Double?> = emptyList(),
    @SerialName("wind_speed_10m_max")
    val windSpeed10mMax: List<Double?> = emptyList(),
    @SerialName("wind_gusts_10m_max")
    val windGusts10mMax: List<Double?> = emptyList(),
    @SerialName("sunshine_duration")
    val sunshineDuration: List<Double?> = emptyList(),
    @SerialName("uv_index_max")
    val uvIndexMax: List<Double?> = emptyList()
)
