package com.example.activityforecast.domain.model

// Represents a searchable city returned by the Open-Meteo geocoding service.
// Holds coordinates and elevation needed to fetch forecasts and rank activities.
data class City(
    val id: Long,
    val name: String,
    val country: String,
    val countryCode: String = "",
    val admin1: String? = null,
    val latitude: Double,
    val longitude: Double,
    val elevation: Double = 0.0,
    val timezone: String = "auto"
) {
    // Formats a readable location subtitle such as "Colorado, United States".
    val locationSubtitle: String
        get() = listOfNotNull(
            admin1?.takeIf { it.isNotBlank() && !it.equals(name, ignoreCase = true) },
            country.takeIf { it.isNotBlank() }
        ).joinToString(", ")
}
