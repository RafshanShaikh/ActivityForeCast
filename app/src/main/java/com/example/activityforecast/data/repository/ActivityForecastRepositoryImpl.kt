package com.example.activityforecast.data.repository

import com.example.activityforecast.data.local.dao.CityDao
import com.example.activityforecast.data.local.dao.ForecastDao
import com.example.activityforecast.data.mapper.ErrorMapper
import com.example.activityforecast.data.mapper.WeatherMappers
import com.example.activityforecast.data.remote.api.OpenMeteoForecastApi
import com.example.activityforecast.data.remote.api.OpenMeteoGeocodingApi
import com.example.activityforecast.data.util.TimeProvider
import com.example.activityforecast.di.IoDispatcher
import com.example.activityforecast.domain.model.AppError
import com.example.activityforecast.domain.model.AppResult
import com.example.activityforecast.domain.model.City
import com.example.activityforecast.domain.model.DataSource
import com.example.activityforecast.domain.model.WeatherForecast
import com.example.activityforecast.domain.repository.ActivityForecastRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

// Repository implementation coordinating Open-Meteo REST API requests with Room database offline caching.
// Provides a 30-minute cache TTL, handles offline fallbacks gracefully, and executes IO tasks on the IO dispatcher.
@Singleton
class ActivityForecastRepositoryImpl @Inject constructor(
    private val geocodingApi: OpenMeteoGeocodingApi,
    private val forecastApi: OpenMeteoForecastApi,
    private val cityDao: CityDao,
    private val forecastDao: ForecastDao,
    private val mappers: WeatherMappers,
    private val errorMapper: ErrorMapper,
    private val timeProvider: TimeProvider,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ActivityForecastRepository {

    // Searches matching cities via Open-Meteo Geocoding API, falling back to local Room history if offline
    override suspend fun searchCities(query: String): AppResult<List<City>> =
        withContext(ioDispatcher) {
            try {
                // Perform remote geocoding REST API call
                val response = geocodingApi.searchCities(name = query)
                val cities = response.results.orEmpty().map(mappers::toDomainCity)
                AppResult.Success(cities)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                // On network failure or offline state, check local Room database for matching recent cities
                val cachedMatches = cityDao.searchCachedCities(query).map(mappers::toDomainCity)
                if (cachedMatches.isNotEmpty()) {
                    AppResult.Success(cachedMatches)
                } else {
                    AppResult.Error(errorMapper.map(throwable))
                }
            }
        }

    // Retrieves 7-day weather forecast for a city, checking Room cache TTL before invoking Open-Meteo API
    override suspend fun getSevenDayForecast(
        city: City,
        forceRefresh: Boolean
    ): AppResult<WeatherForecast> = withContext(ioDispatcher) {
        val now = timeProvider.nowEpochMillis()
        
        // Query local Room database for existing cached forecast entity
        val cachedEntity = forecastDao.getForecastForCity(city.id)
        val cachedForecast = cachedEntity?.let { entity ->
            mappers.toDomainForecast(entity, fallbackCity = city, isStaleFallback = false)
        }

        // Return fresh cached forecast if within 30-minute TTL unless user triggered pull-to-refresh
        val isCacheFresh = cachedForecast != null && (now - cachedForecast.fetchedAtEpochMillis) <= CACHE_TTL_MILLIS
        if (!forceRefresh && isCacheFresh) {
            return@withContext AppResult.Success(cachedForecast)
        }

        try {
            // Fetch live 7-day weather forecast from Open-Meteo API
            val response = forecastApi.getSevenDayForecast(
                latitude = city.latitude,
                longitude = city.longitude
            )
            val days = mappers.toDomainDailyWeatherList(response)
            if (days.isEmpty()) {
                return@withContext cachedForecast?.copy(isStaleFallback = true)
                    ?.let { AppResult.Success(it) }
                    ?: AppResult.Error(AppError.Unknown("Forecast data was empty."))
            }

            // Enrich city elevation metric from forecast response if geocoding elevation was zero
            val enrichedCity = city.copy(
                elevation = if (city.elevation != 0.0) city.elevation else (response.elevation ?: 0.0),
                timezone = response.timezone ?: city.timezone
            )

            // Save fresh network forecast into Room DB and prune old entries
            forecastDao.upsertForecast(
                mappers.toCachedForecastEntity(
                    city = enrichedCity,
                    days = days,
                    fetchedAtEpochMillis = now
                )
            )
            forecastDao.pruneOldForecasts(MAX_CACHED_FORECASTS)
            //  Return fresh network forecast
            AppResult.Success(
                WeatherForecast(
                    city = enrichedCity,
                    days = days,
                    fetchedAtEpochMillis = now,
                    dataSource = DataSource.NETWORK,
                    isStaleFallback = false
                )
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Throwable) {
            //  OFFLINE FALLBACK: If network request fails (offline), return cached forecast marked as stale!
            if (cachedForecast != null) {
                AppResult.Success(cachedForecast.copy(isStaleFallback = true))
            } else {
                AppResult.Error(errorMapper.map(throwable))
            }
        }
    }

    // Exposes a reactive stream of recent cities stored in Room database
    override fun observeRecentCities(): Flow<List<City>> {
        return cityDao.observeRecentCities().map { entities ->
            entities.map(mappers::toDomainCity)
        }
    }

    // Persists a newly accessed city into Room database for quick offline access
    override suspend fun saveRecentCity(city: City) = withContext(ioDispatcher) {
        cityDao.upsertCity(
            mappers.toCachedCityEntity(
                city = city,
                timestampMillis = timeProvider.nowEpochMillis()
            )
        )
    }

    companion object {
        // Cache time-to-live set to 30 minutes
        const val CACHE_TTL_MILLIS: Long = 30 * 60 * 1000L
        // Maximum number of cached city forecasts kept in Room database
        const val MAX_CACHED_FORECASTS: Int = 30
    }
}
