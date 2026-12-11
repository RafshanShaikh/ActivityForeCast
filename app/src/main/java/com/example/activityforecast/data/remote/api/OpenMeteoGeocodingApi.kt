package com.example.activityforecast.data.remote.api

import com.example.activityforecast.data.remote.dto.GeocodingResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

// Retrofit interface for searching cities via the Open-Meteo Geocoding API.
// Kept interface-based so repository tests can easily mock API responses with Mockito.
interface OpenMeteoGeocodingApi {
    @GET("v1/search")
    suspend fun searchCities(
        @Query("name") name: String,
        @Query("count") count: Int = 8,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json"
    ): GeocodingResponseDto
}
