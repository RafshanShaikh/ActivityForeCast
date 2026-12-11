package com.example.activityforecast.domain.usecase

import com.example.activityforecast.domain.model.AppError
import com.example.activityforecast.domain.model.AppResult
import com.example.activityforecast.domain.model.City
import com.example.activityforecast.domain.model.DailyWeather
import com.example.activityforecast.domain.model.DataSource
import com.example.activityforecast.domain.model.WeatherForecast
import com.example.activityforecast.domain.repository.ActivityForecastRepository
import com.example.activityforecast.domain.scoring.ActivityScorer
import com.example.activityforecast.domain.validation.CitySearchValidator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

// Unit tests validating domain use case orchestration and input guardrails.
class UseCasesTest {

    private val repository: ActivityForecastRepository = mock()
    private val validator = CitySearchValidator()
    private val scorer = ActivityScorer()

    // Test fixture: Sample city instance for Lisbon
    private val sampleCity = City(
        id = 10L,
        name = "Lisbon",
        country = "Portugal",
        latitude = 38.71,
        longitude = -9.13,
        elevation = 34.0
    )

    @Test
    fun `SearchCitiesUseCase skips repository for short, numeric, or malformed queries`() = runTest {
        // Arrange: Instantiate SearchCitiesUseCase with repository and validator
        val useCase = SearchCitiesUseCase(repository, validator)

        // Act: Invoke search use case with invalid or short queries
        assertEquals(AppResult.Success(emptyList<City>()), useCase(" a "))
        assertEquals(AppResult.Success(emptyList<City>()), useCase("Paris123"))
        assertEquals(AppResult.Success(emptyList<City>()), useCase("London@#"))
        assertEquals(AppResult.Success(emptyList<City>()), useCase("---"))

        // Assert: Repository search is never called for invalid inputs
        verify(repository, never()).searchCities(any())
    }

    @Test
    fun `SearchCitiesUseCase normalizes whitespace and delegates valid input to repository`() = runTest {
        // Arrange: Repository returns matching city list for normalized query "New York"
        val useCase = SearchCitiesUseCase(repository, validator)
        whenever(repository.searchCities("New York")).thenReturn(AppResult.Success(listOf(sampleCity)))

        // Act: Invoke search use case with extra whitespace "  New   York  "
        val result = useCase("  New   York  ")

        // Assert: Whitespace is normalized and search is delegated to repository
        assertEquals(AppResult.Success(listOf(sampleCity)), result)
        verify(repository).searchCities("New York")
    }

    @Test
    fun `GetActivityForecastUseCase saves recent city and computes ranked activities`() = runTest {
        // Arrange: Repository returns 1-day forecast for Lisbon
        val useCase = GetActivityForecastUseCase(repository, scorer)
        val forecast = WeatherForecast(
            city = sampleCity,
            days = listOf(
                DailyWeather(
                    date = "2026-12-08",
                    weatherCode = 0,
                    tempMaxC = 21.0,
                    tempMinC = 13.0,
                    precipitationSumMm = 0.0,
                    precipitationProbabilityMax = 5,
                    snowfallSumCm = 0.0,
                    windSpeedMaxKmh = 18.0,
                    windGustsMaxKmh = 25.0,
                    sunshineDurationSeconds = 28_800.0,
                    uvIndexMax = 5.0
                )
            ),
            fetchedAtEpochMillis = 1234L,
            dataSource = DataSource.NETWORK
        )
        whenever(repository.getSevenDayForecast(sampleCity, false)).thenReturn(AppResult.Success(forecast))

        // Act: Invoke GetActivityForecastUseCase
        val result = useCase(sampleCity, forceRefresh = false)

        // Assert: Selected city is saved to recent history and 4 activities are scored
        verify(repository).saveRecentCity(sampleCity)
        assertTrue(result is AppResult.Success)
        val recommendation = (result as AppResult.Success).data
        assertEquals(4, recommendation.overallRankings.size)
        assertEquals(1, recommendation.dailyRankings.size)
    }

    @Test
    fun `GetActivityForecastUseCase propagates repository errors`() = runTest {
        // Arrange: Repository returns network error for forecast load
        val useCase = GetActivityForecastUseCase(repository, scorer)
        whenever(repository.getSevenDayForecast(sampleCity, true)).thenReturn(AppResult.Error(AppError.NoInternet))

        // Act: Invoke GetActivityForecastUseCase with forceRefresh true
        val result = useCase(sampleCity, forceRefresh = true)

        // Assert: Recent city is saved and error is propagated cleanly
        verify(repository).saveRecentCity(sampleCity)
        assertEquals(AppResult.Error(AppError.NoInternet), result)
    }
}
