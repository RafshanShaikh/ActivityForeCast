package com.example.activityforecast.domain.model

// Captures the daily weather forecast metrics for a single calendar date.
// These normalized values drive both the forecast UI and activity scoring logic.
data class DailyWeather(
    val date: String,
    val weatherCode: Int,
    val tempMaxC: Double,
    val tempMinC: Double,
    val precipitationSumMm: Double,
    val precipitationProbabilityMax: Int,
    val snowfallSumCm: Double,
    val windSpeedMaxKmh: Double,
    val windGustsMaxKmh: Double,
    val sunshineDurationSeconds: Double,
    val uvIndexMax: Double
) {
    val sunshineHours: Double
        get() = (sunshineDurationSeconds / 3600.0).coerceAtLeast(0.0)

    // Maps standard WMO weather interpretation codes into simplified categories.
    val condition: WeatherCondition
        get() = WeatherCondition.fromWmoCode(weatherCode)
}

// Groups Open-Meteo WMO weather codes into readable weather conditions.
// Used by the scoring engine and UI icons without coupling to raw API codes.
enum class WeatherCondition(val label: String) {
    CLEAR("Clear"),
    PARTLY_CLOUDY("Partly Cloudy"),
    FOG("Foggy"),
    DRIZZLE("Drizzle"),
    RAIN("Rain"),
    SNOW("Snow"),
    THUNDERSTORM("Thunderstorm");

    companion object {
        fun fromWmoCode(code: Int): WeatherCondition = when (code) {
            0 -> CLEAR
            1, 2, 3 -> PARTLY_CLOUDY
            45, 48 -> FOG
            51, 53, 55, 56, 57 -> DRIZZLE
            61, 63, 65, 66, 67, 80, 81, 82 -> RAIN
            71, 73, 75, 77, 85, 86 -> SNOW
            95, 96, 99 -> THUNDERSTORM
            else -> PARTLY_CLOUDY
        }
    }
}
