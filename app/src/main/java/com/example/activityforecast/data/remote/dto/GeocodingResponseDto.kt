package com.example.activityforecast.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Models the top-level JSON payload returned by Open-Meteo's Geocoding search endpoint.
// The results field can be omitted by the API when no cities match the query.
@Serializable
data class GeocodingResponseDto(
    @SerialName("results")
    val results: List<GeocodingCityDto>? = null
)

// Represents a single city record from the Open-Meteo Geocoding API response.
// Mapped to the pure domain City model before leaving the data layer.
@Serializable
data class GeocodingCityDto(
    @SerialName("id")
    val id: Long,
    @SerialName("name")
    val name: String,
    @SerialName("latitude")
    val latitude: Double,
    @SerialName("longitude")
    val longitude: Double,
    @SerialName("elevation")
    val elevation: Double? = null,
    @SerialName("country")
    val country: String? = null,
    @SerialName("country_code")
    val countryCode: String? = null,
    @SerialName("admin1")
    val admin1: String? = null,
    @SerialName("timezone")
    val timezone: String? = null
)
