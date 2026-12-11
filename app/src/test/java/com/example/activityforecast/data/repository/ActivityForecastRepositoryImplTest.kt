package com.example.activityforecast.data.repository

import com.example.activityforecast.data.local.dao.CityDao
import com.example.activityforecast.data.local.dao.ForecastDao
import com.example.activityforecast.data.local.entity.CachedCityEntity
import com.example.activityforecast.data.mapper.ErrorMapper
import com.example.activityforecast.data.mapper.WeatherMappers
import com.example.activityforecast.data.remote.api.OpenMeteoForecastApi
import com.example.activityforecast.data.remote.api.OpenMeteoGeocodingApi
import com.example.activityforecast.data.remote.dto.DailyForecastDto
import com.example.activityforecast.data.remote.dto.ForecastResponseDto
import com.example.activityforecast.data.remote.dto.GeocodingCityDto
import com.example.activityforecast.data.remote.dto.GeocodingResponseDto
import com.example.activityforecast.data.util.TimeProvider
import com.example.activityforecast.domain.model.AppError
import com.example.activityforecast.domain.model.AppResult
import com.example.activityforecast.domain.model.City
import com.example.activityforecast.domain.model.DailyWeather
import com.example.activityforecast.domain.model.DataSource
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.net.SocketTimeoutException
import java.net.UnknownHostException

// Unit tests for ActivityForecastRepositoryImpl verifying Retrofit network calls, Room cache TTL, and offline fallbacks.
class ActivityForecastRepositoryImplTest {

    // Mock API, DAO, and TimeProvider dependencies
    private val geocodingApi: OpenMeteoGeocodingApi = mock()
    private val forecastApi: OpenMeteoForecastApi = mock()
    private val cityDao: CityDao = mock()
    private val forecastDao: ForecastDao = mock()
    private val timeProvider: TimeProvider = mock()

    // Concrete serializers, mappers, and coroutine test dispatcher
    private val json = Json { ignoreUnknownKeys = true }
    private val mappers = WeatherMappers(json)
    private val errorMapper = ErrorMapper()
    private val testDispatcher = StandardTestDispatcher()

    private lateinit var repository: ActivityForecastRepositoryImpl

    // Test fixture: Sample city for Zurich
    private val sampleCity = City(
        id = 100L,
        name = "Zurich",
        country = "Switzerland",
        countryCode = "CH",
        admin1 = "Zurich",
        latitude = 47.37,
        longitude = 8.54,
        elevation = 408.0
    )

    // Test fixture: Sample daily weather day
    private val sampleDay = DailyWeather(
        date = "2026-12-08",
        weatherCode = 1,
        tempMaxC = 8.0,
        tempMinC = 1.0,
        precipitationSumMm = 0.0,
        precipitationProbabilityMax = 15,
        snowfallSumCm = 0.0,
        windSpeedMaxKmh = 12.0,
        windGustsMaxKmh = 20.0,
        sunshineDurationSeconds = 18_000.0,
        uvIndexMax = 2.0
    )

    @Before
    fun setUp() {
        // Instantiate Repository implementation under test with mocked dependencies
        repository = ActivityForecastRepositoryImpl(
            geocodingApi = geocodingApi,
            forecastApi = forecastApi,
            cityDao = cityDao,
            forecastDao = forecastDao,
            mappers = mappers,
            errorMapper = errorMapper,
            timeProvider = timeProvider,
            ioDispatcher = testDispatcher
        )
    }

    @Test
    fun `searchCities returns mapped domain cities from geocoding API`() = runTest(testDispatcher) {
        // Arrange: Mock Open-Meteo geocoding API response for Zurich
        whenever(geocodingApi.searchCities(name = eq("Zurich"), count = any(), language = any(), format = any()))
            .thenReturn(
                GeocodingResponseDto(
                    results = listOf(
                        GeocodingCityDto(
                            id = 100L,
                            name = "Zurich",
                            latitude = 47.37,
                            longitude = 8.54,
                            elevation = 408.0,
                            country = "Switzerland",
                            countryCode = "CH",
                            admin1 = "Zurich"
                        )
                    )
                )
            )

        // Act: Execute city search query "Zurich"
        val result = repository.searchCities("Zurich")

        // Assert: Mapped domain city is returned with correct elevation metric
        assertTrue(result is AppResult.Success)
        val cities = (result as AppResult.Success).data
        assertEquals(1, cities.size)
        assertEquals("Zurich", cities.first().name)
        assertEquals(408.0, cities.first().elevation, 0.01)
    }

    @Test
    fun `searchCities falls back to cached cities when offline`() = runTest(testDispatcher) {
        // Arrange: Network geocoding throws UnknownHostException (offline), local Room DB returns matching cached city
        whenever(geocodingApi.searchCities(name = eq("Zur"), count = any(), language = any(), format = any()))
            .thenAnswer { throw UnknownHostException("offline") }
        whenever(cityDao.searchCachedCities("Zur")).thenReturn(
            listOf(
                CachedCityEntity(
                    id = 100L,
                    name = "Zurich",
                    country = "Switzerland",
                    countryCode = "CH",
                    admin1 = "Zurich",
                    latitude = 47.37,
                    longitude = 8.54,
                    elevation = 408.0,
                    timezone = "Europe/Zurich",
                    lastAccessedEpochMillis = 5000L
                )
            )
        )

        // Act: Search cities while offline
        val result = repository.searchCities("Zur")

        // Assert: Offline fallback matches returned from local Room database
        assertTrue(result is AppResult.Success)
        assertEquals("Zurich", (result as AppResult.Success).data.first().name)
    }

    @Test
    fun `searchCities returns NoInternet error when offline and cache has no matches`() = runTest(testDispatcher) {
        // Arrange: Network is offline and Room database has no matching cached cities
        whenever(geocodingApi.searchCities(name = eq("Atlantis"), count = any(), language = any(), format = any()))
            .thenAnswer { throw UnknownHostException("offline") }
        whenever(cityDao.searchCachedCities("Atlantis")).thenReturn(emptyList())

        // Act: Search city with empty local cache
        val result = repository.searchCities("Atlantis")

        // Assert: AppResult.Error(AppError.NoInternet) is returned
        assertEquals(AppResult.Error(AppError.NoInternet), result)
    }

    @Test
    fun `getSevenDayForecast serves fresh cache without calling forecast API`() = runTest(testDispatcher) {
        // Arrange: Room DB contains fresh cached forecast fetched 5 minutes ago (within 30-min TTL)
        val now = 1_000_000L
        val cachedEntity = mappers.toCachedForecastEntity(
            city = sampleCity,
            days = listOf(sampleDay),
            fetchedAtEpochMillis = now - 5 * 60 * 1000L
        )
        whenever(timeProvider.nowEpochMillis()).thenReturn(now)
        whenever(forecastDao.getForecastForCity(sampleCity.id)).thenReturn(cachedEntity)

        // Act: Fetch forecast with forceRefresh = false
        val result = repository.getSevenDayForecast(sampleCity, forceRefresh = false)

        // Assert: Fresh cached forecast is returned immediately without calling Open-Meteo REST API
        assertTrue(result is AppResult.Success)
        val forecast = (result as AppResult.Success).data
        assertEquals(DataSource.CACHE, forecast.dataSource)
        assertFalse(forecast.isStaleFallback)
        verify(forecastApi, never()).getSevenDayForecast(any(), any(), any(), any(), any())
    }

    @Test
    fun `getSevenDayForecast bypasses fresh cache on forceRefresh and updates Room`() = runTest(testDispatcher) {
        // Arrange: Room DB has cached data, user triggers pull-to-refresh (forceRefresh = true)
        val now = 2_000_000L
        val cachedEntity = mappers.toCachedForecastEntity(
            city = sampleCity,
            days = listOf(sampleDay),
            fetchedAtEpochMillis = now - 60_000L
        )
        whenever(timeProvider.nowEpochMillis()).thenReturn(now)
        whenever(forecastDao.getForecastForCity(sampleCity.id)).thenReturn(cachedEntity)
        whenever(forecastApi.getSevenDayForecast(eq(sampleCity.latitude), eq(sampleCity.longitude), any(), any(), any()))
            .thenReturn(sampleForecastResponseDto())

        // Act: Fetch forecast with forceRefresh = true
        val result = repository.getSevenDayForecast(sampleCity, forceRefresh = true)

        // Assert: Live network forecast is fetched, saved to Room DB, and old records pruned
        assertTrue(result is AppResult.Success)
        val forecast = (result as AppResult.Success).data
        assertEquals(DataSource.NETWORK, forecast.dataSource)
        assertFalse(forecast.isStaleFallback)
        verify(forecastDao).upsertForecast(any())
        verify(forecastDao).pruneOldForecasts(ActivityForecastRepositoryImpl.MAX_CACHED_FORECASTS)
    }

    @Test
    fun `getSevenDayForecast falls back to stale cache when network times out`() = runTest(testDispatcher) {
        // Arrange: Room DB has expired cache (>30 min old), network request throws SocketTimeoutException
        val now = 5_000_000L
        val expiredCache = mappers.toCachedForecastEntity(
            city = sampleCity,
            days = listOf(sampleDay),
            fetchedAtEpochMillis = now - (ActivityForecastRepositoryImpl.CACHE_TTL_MILLIS + 60_000L)
        )
        whenever(timeProvider.nowEpochMillis()).thenReturn(now)
        whenever(forecastDao.getForecastForCity(sampleCity.id)).thenReturn(expiredCache)
        whenever(forecastApi.getSevenDayForecast(eq(sampleCity.latitude), eq(sampleCity.longitude), any(), any(), any()))
            .thenAnswer { throw SocketTimeoutException("timeout") }

        // Act: Fetch forecast during network timeout
        val result = repository.getSevenDayForecast(sampleCity, forceRefresh = false)

        // Assert: Stale cached forecast is served as fallback with isStaleFallback = true
        assertTrue(result is AppResult.Success)
        val forecast = (result as AppResult.Success).data
        assertEquals(DataSource.CACHE, forecast.dataSource)
        assertTrue(forecast.isStaleFallback)
    }

    @Test
    fun `getSevenDayForecast returns Timeout error when network fails and cache is empty`() = runTest(testDispatcher) {
        // Arrange: Network times out and local Room cache is empty
        whenever(timeProvider.nowEpochMillis()).thenReturn(5_000_000L)
        whenever(forecastDao.getForecastForCity(sampleCity.id)).thenReturn(null)
        whenever(forecastApi.getSevenDayForecast(eq(sampleCity.latitude), eq(sampleCity.longitude), any(), any(), any()))
            .thenAnswer { throw SocketTimeoutException("timeout") }

        // Act: Fetch forecast with empty cache and timed-out network
        val result = repository.getSevenDayForecast(sampleCity, forceRefresh = false)

        // Assert: AppResult.Error(AppError.Timeout) is returned
        assertEquals(AppResult.Error(AppError.Timeout), result)
    }

    // Helper: Creates sample Open-Meteo REST API forecast DTO response
    private fun sampleForecastResponseDto(): ForecastResponseDto = ForecastResponseDto(
        latitude = sampleCity.latitude,
        longitude = sampleCity.longitude,
        elevation = sampleCity.elevation,
        timezone = "Europe/Zurich",
        daily = DailyForecastDto(
            time = listOf("2026-12-08"),
            weatherCode = listOf(1),
            temperature2mMax = listOf(9.5),
            temperature2mMin = listOf(2.0),
            precipitationSum = listOf(0.0),
            precipitationProbabilityMax = listOf(10),
            snowfallSum = listOf(0.0),
            windSpeed10mMax = listOf(14.0),
            windGusts10mMax = listOf(22.0),
            sunshineDuration = listOf(21_600.0),
            uvIndexMax = listOf(2.5)
        )
    )
}
