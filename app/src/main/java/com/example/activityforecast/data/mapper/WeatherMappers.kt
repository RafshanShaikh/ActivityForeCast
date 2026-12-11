package com.example.activityforecast.data.mapper

import com.example.activityforecast.data.local.entity.CachedCityEntity
import com.example.activityforecast.data.local.entity.CachedForecastEntity
import com.example.activityforecast.data.remote.dto.ForecastResponseDto
import com.example.activityforecast.data.remote.dto.GeocodingCityDto
import com.example.activityforecast.domain.model.City
import com.example.activityforecast.domain.model.DailyWeather
import com.example.activityforecast.domain.model.DataSource
import com.example.activityforecast.domain.model.WeatherForecast
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject

// Serializable snapshot of one day's weather stored inside the Room forecast cache.
// Decouples local cache serialization from Open-Meteo's parallel-array DTO layout.
@Serializable
data class CachedDailyWeatherDto(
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
)

// Translates between Open-Meteo DTOs, Room entities, and pure domain models.
// Centralizes null-safety defaults so corrupted or partial payloads never crash the app.
class WeatherMappers @Inject constructor(
    private val json: Json
) {
    fun toDomainCity(dto: GeocodingCityDto): City = City(
        id = dto.id,
        name = dto.name,
        country = dto.country.orEmpty(),
        countryCode = dto.countryCode.orEmpty(),
        admin1 = dto.admin1,
        latitude = dto.latitude,
        longitude = dto.longitude,
        elevation = dto.elevation ?: 0.0,
        timezone = dto.timezone ?: "auto"
    )

    fun toDomainCity(entity: CachedCityEntity): City = City(
        id = entity.id,
        name = entity.name,
        country = entity.country,
        countryCode = entity.countryCode,
        admin1 = entity.admin1,
        latitude = entity.latitude,
        longitude = entity.longitude,
        elevation = entity.elevation,
        timezone = entity.timezone
    )

    fun toCachedCityEntity(city: City, timestampMillis: Long): CachedCityEntity = CachedCityEntity(
        id = city.id,
        name = city.name,
        country = city.country,
        countryCode = city.countryCode,
        admin1 = city.admin1,
        latitude = city.latitude,
        longitude = city.longitude,
        elevation = city.elevation,
        timezone = city.timezone,
        lastAccessedEpochMillis = timestampMillis
    )

    fun toDomainDailyWeatherList(dto: ForecastResponseDto): List<DailyWeather> {
        val daily = dto.daily ?: return emptyList()
        return daily.time.indices.map { index ->
            DailyWeather(
                date = daily.time[index],
                weatherCode = daily.weatherCode.getOrNull(index) ?: 0,
                tempMaxC = daily.temperature2mMax.getOrNull(index) ?: 15.0,
                tempMinC = daily.temperature2mMin.getOrNull(index) ?: 8.0,
                precipitationSumMm = daily.precipitationSum.getOrNull(index) ?: 0.0,
                precipitationProbabilityMax = daily.precipitationProbabilityMax.getOrNull(index) ?: 0,
                snowfallSumCm = daily.snowfallSum.getOrNull(index) ?: 0.0,
                windSpeedMaxKmh = daily.windSpeed10mMax.getOrNull(index) ?: 0.0,
                windGustsMaxKmh = daily.windGusts10mMax.getOrNull(index) ?: 0.0,
                sunshineDurationSeconds = daily.sunshineDuration.getOrNull(index) ?: 0.0,
                uvIndexMax = daily.uvIndexMax.getOrNull(index) ?: 0.0
            )
        }
    }

    fun toCachedForecastEntity(
        city: City,
        days: List<DailyWeather>,
        fetchedAtEpochMillis: Long
    ): CachedForecastEntity {
        val cachedDays = days.map { day ->
            CachedDailyWeatherDto(
                date = day.date,
                weatherCode = day.weatherCode,
                tempMaxC = day.tempMaxC,
                tempMinC = day.tempMinC,
                precipitationSumMm = day.precipitationSumMm,
                precipitationProbabilityMax = day.precipitationProbabilityMax,
                snowfallSumCm = day.snowfallSumCm,
                windSpeedMaxKmh = day.windSpeedMaxKmh,
                windGustsMaxKmh = day.windGustsMaxKmh,
                sunshineDurationSeconds = day.sunshineDurationSeconds,
                uvIndexMax = day.uvIndexMax
            )
        }
        return CachedForecastEntity(
            cityId = city.id,
            cityName = city.name,
            country = city.country,
            countryCode = city.countryCode,
            admin1 = city.admin1,
            latitude = city.latitude,
            longitude = city.longitude,
            elevation = city.elevation,
            timezone = city.timezone,
            dailyWeatherJson = json.encodeToString(cachedDays),
            fetchedAtEpochMillis = fetchedAtEpochMillis
        )
    }

    fun toDomainForecast(
        entity: CachedForecastEntity,
        fallbackCity: City,
        isStaleFallback: Boolean
    ): WeatherForecast? {
        // Safely decode cached JSON; return null if an old/corrupt record cannot be parsed.
        val cachedDays = runCatching {
            json.decodeFromString<List<CachedDailyWeatherDto>>(entity.dailyWeatherJson)
        }.getOrNull() ?: return null

        if (cachedDays.isEmpty()) return null

        val days = cachedDays.map { dto ->
            DailyWeather(
                date = dto.date,
                weatherCode = dto.weatherCode,
                tempMaxC = dto.tempMaxC,
                tempMinC = dto.tempMinC,
                precipitationSumMm = dto.precipitationSumMm,
                precipitationProbabilityMax = dto.precipitationProbabilityMax,
                snowfallSumCm = dto.snowfallSumCm,
                windSpeedMaxKmh = dto.windSpeedMaxKmh,
                windGustsMaxKmh = dto.windGustsMaxKmh,
                sunshineDurationSeconds = dto.sunshineDurationSeconds,
                uvIndexMax = dto.uvIndexMax
            )
        }

        return WeatherForecast(
            city = fallbackCity.copy(
                elevation = if (fallbackCity.elevation != 0.0) fallbackCity.elevation else entity.elevation
            ),
            days = days,
            fetchedAtEpochMillis = entity.fetchedAtEpochMillis,
            dataSource = DataSource.CACHE,
            isStaleFallback = isStaleFallback
        )
    }
}
