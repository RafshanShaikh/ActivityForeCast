package com.example.activityforecast.data.remote.api

import com.example.activityforecast.data.remote.dto.ForecastResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

// Retrofit interface for fetching 7-day daily weather data from Open-Meteo Forecast API.
// Requests only the daily metrics required by the forecast UI and activity scorer.
interface OpenMeteoForecastApi {
    @GET("v1/forecast")
    suspend fun getSevenDayForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("daily") dailyFields: String = DEFAULT_DAILY_FIELDS,
        @Query("forecast_days") forecastDays: Int = 7,
        @Query("timezone") timezone: String = "auto"
    ): ForecastResponseDto

    companion object {
        const val DEFAULT_DAILY_FIELDS =
            "weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum," +
                "precipitation_probability_max,snowfall_sum,wind_speed_10m_max," +
                "wind_gusts_10m_max,sunshine_duration,uv_index_max"
    }
}
