package com.example.activityforecast.presentation.viewmodel

import com.example.activityforecast.data.local.ThemeMode
import com.example.activityforecast.data.local.ThemePreferenceStore
import com.example.activityforecast.domain.model.AppError
import com.example.activityforecast.domain.model.AppResult
import com.example.activityforecast.domain.model.City
import com.example.activityforecast.domain.model.DailyWeather
import com.example.activityforecast.domain.model.DataSource
import com.example.activityforecast.domain.model.WeatherForecast
import com.example.activityforecast.domain.repository.ActivityForecastRepository
import com.example.activityforecast.domain.scoring.ActivityScorer
import com.example.activityforecast.domain.usecase.GetActivityForecastUseCase
import com.example.activityforecast.domain.usecase.GetRecentCitiesUseCase
import com.example.activityforecast.domain.usecase.SearchCitiesUseCase
import com.example.activityforecast.domain.validation.CitySearchValidationError
import com.example.activityforecast.domain.validation.CitySearchValidator
import com.example.activityforecast.presentation.state.ForecastContentState
import com.example.activityforecast.presentation.state.SearchUiState
import com.example.activityforecast.util.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

// Unit tests for ActivityForecastViewModel verifying state transitions, search debouncing, forecast loading, and theme preferences.
@OptIn(ExperimentalCoroutinesApi::class)
class ActivityForecastViewModelTest {

    // Swaps Main dispatcher with TestDispatcher to support deterministic coroutine testing
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // Mock dependencies for repository and preference store
    private val repository: ActivityForecastRepository = mock()
    private val themePreferenceStore: ThemePreferenceStore = mock()
    private val validator = CitySearchValidator()
    private val recentCitiesFlow = MutableStateFlow<List<City>>(emptyList())

    private lateinit var viewModel: ActivityForecastViewModel

    // Test fixture: Sample city instance for Lisbon
    private val lisbon = City(
        id = 1L,
        name = "Lisbon",
        country = "Portugal",
        countryCode = "PT",
        latitude = 38.71,
        longitude = -9.13,
        elevation = 34.0
    )

    // Test fixture: Sample 2-day weather forecast
    private val twoDayForecast = WeatherForecast(
        city = lisbon,
        days = listOf(
            DailyWeather(
                date = "2026-12-08",
                weatherCode = 0,
                tempMaxC = 22.0,
                tempMinC = 14.0,
                precipitationSumMm = 0.0,
                precipitationProbabilityMax = 5,
                snowfallSumCm = 0.0,
                windSpeedMaxKmh = 18.0,
                windGustsMaxKmh = 26.0,
                sunshineDurationSeconds = 28_800.0,
                uvIndexMax = 5.0
            ),
            DailyWeather(
                date = "2026-12-09",
                weatherCode = 63,
                tempMaxC = 15.0,
                tempMinC = 10.0,
                precipitationSumMm = 14.0,
                precipitationProbabilityMax = 85,
                snowfallSumCm = 0.0,
                windSpeedMaxKmh = 30.0,
                windGustsMaxKmh = 42.0,
                sunshineDurationSeconds = 3_600.0,
                uvIndexMax = 2.0
            )
        ),
        fetchedAtEpochMillis = 10_000L,
        dataSource = DataSource.NETWORK
    )

    @Before
    fun setUp() {
        // Arrange default mock behaviors for recent cities stream and theme store
        whenever(repository.observeRecentCities()).thenReturn(recentCitiesFlow)
        whenever(themePreferenceStore.getThemeMode()).thenReturn(ThemeMode.SYSTEM)

        // Instantiate ViewModel under test with concrete UseCases and Mockito mocks
        viewModel = ActivityForecastViewModel(
            searchCitiesUseCase = SearchCitiesUseCase(repository, validator),
            getActivityForecastUseCase = GetActivityForecastUseCase(repository, ActivityScorer()),
            getRecentCitiesUseCase = GetRecentCitiesUseCase(repository),
            citySearchValidator = validator,
            themePreferenceStore = themePreferenceStore
        )
    }

    @Test
    fun `debounced city search emits matching results after debounce window`() = runTest {
        // Arrange: Repository returns matching Lisbon city for search query
        whenever(repository.searchCities("Lisbon")).thenReturn(AppResult.Success(listOf(lisbon)))

        // Act: User types partial query "Li", then types complete query "Lisbon" within debounce window
        viewModel.onSearchQueryChanged("Li")
        advanceTimeBy(100L)
        viewModel.onSearchQueryChanged("Lisbon")
        advanceTimeBy(ActivityForecastViewModel.SEARCH_DEBOUNCE_MILLIS + 50L)
        advanceUntilIdle()

        // Assert: Search state emits matching city results and expands suggestion dropdown
        val state = viewModel.uiState.value
        assertNull(state.searchValidationError)
        assertTrue(state.isSearchDropdownExpanded)
        assertEquals(SearchUiState.Results(listOf(lisbon)), state.searchState)
    }

    @Test
    fun `typing digits or invalid symbols sets validation error and blocks API search`() = runTest {
        // Arrange: User enters input containing digits or special symbols

        // Act: User types "Paris123" containing numbers
        viewModel.onSearchQueryChanged("Paris123")
        advanceTimeBy(ActivityForecastViewModel.SEARCH_DEBOUNCE_MILLIS + 50L)
        advanceUntilIdle()

        // Assert: Validation error CONTAINS_NUMBERS is set and search dropdown stays closed
        assertEquals(
            CitySearchValidationError.CONTAINS_NUMBERS,
            viewModel.uiState.value.searchValidationError
        )
        assertFalse(viewModel.uiState.value.isSearchDropdownExpanded)

        // Act: User types "London@#" containing invalid characters
        viewModel.onSearchQueryChanged("London@#")
        advanceTimeBy(ActivityForecastViewModel.SEARCH_DEBOUNCE_MILLIS + 50L)
        advanceUntilIdle()

        // Assert: Validation error INVALID_CHARACTERS is set and API call is blocked
        assertEquals(
            CitySearchValidationError.INVALID_CHARACTERS,
            viewModel.uiState.value.searchValidationError
        )
        verify(repository, never()).searchCities(any())
    }

    @Test
    fun `single letter shows neutral helper until submit promotes TOO_SHORT error`() = runTest {
        // Arrange: User enters a single letter "L"

        // Act: Single character is entered into search field
        viewModel.onSearchQueryChanged("L")
        advanceTimeBy(ActivityForecastViewModel.SEARCH_DEBOUNCE_MILLIS + 50L)
        advanceUntilIdle()

        // Assert: Validation error is null, helper prompt is shown, and API call is skipped
        assertNull(viewModel.uiState.value.searchValidationError)
        assertTrue(viewModel.uiState.value.showMinLengthHelper)
        verify(repository, never()).searchCities(any())

        // Act: User submits search manually with single letter
        viewModel.onSubmitSearch()

        // Assert: Validation error TOO_SHORT is promoted and helper prompt is hidden
        assertEquals(
            CitySearchValidationError.TOO_SHORT,
            viewModel.uiState.value.searchValidationError
        )
        assertFalse(viewModel.uiState.value.showMinLengthHelper)
    }

    @Test
    fun `onRetrySearch re-executes failed query and recovers with city results`() = runTest {
        // Arrange: First search fails with NoInternet, second search succeeds with Lisbon result
        whenever(repository.searchCities("Lisbon"))
            .thenReturn(AppResult.Error(AppError.NoInternet))
            .thenReturn(AppResult.Success(listOf(lisbon)))

        // Act: User searches "Lisbon" resulting in initial network error
        viewModel.onSearchQueryChanged("Lisbon")
        advanceTimeBy(ActivityForecastViewModel.SEARCH_DEBOUNCE_MILLIS + 50L)
        advanceUntilIdle()
        assertEquals(SearchUiState.Error(AppError.NoInternet), viewModel.uiState.value.searchState)

        // Act: User taps retry search action
        viewModel.onRetrySearch()
        advanceUntilIdle()

        // Assert: Search recovers successfully with matching city results
        assertEquals(SearchUiState.Results(listOf(lisbon)), viewModel.uiState.value.searchState)
    }

    @Test
    fun `selecting city loads forecast and allows toggling between overall and daily view`() = runTest {
        // Arrange: Repository returns successful forecast for Lisbon
        whenever(repository.getSevenDayForecast(lisbon, false)).thenReturn(AppResult.Success(twoDayForecast))

        // Act: User selects Lisbon city
        viewModel.onSelectCity(lisbon)
        advanceUntilIdle()

        // Assert: Forecast is loaded, selected day index defaults to null (7-day overview)
        val loadedState = viewModel.uiState.value.forecastState as ForecastContentState.Success
        assertEquals(lisbon, loadedState.recommendation.city)
        assertNull(loadedState.selectedDayIndex)
        assertFalse(viewModel.uiState.value.isSearchDropdownExpanded)

        // Act: User selects specific day index 1
        viewModel.onSelectDay(1)
        val daySelectedState = viewModel.uiState.value.forecastState as ForecastContentState.Success
        assertEquals(1, daySelectedState.selectedDayIndex)

        // Act: User selects null to return to 7-day overview
        viewModel.onSelectDay(null)
        val overallRestored = viewModel.uiState.value.forecastState as ForecastContentState.Success
        assertNull(overallRestored.selectedDayIndex)
    }

    @Test
    fun `pull to refresh offline preserves rankings and exposes dismissible offline notice`() = runTest {
        // Arrange: Initial forecast load succeeds with live data, pull-to-refresh returns stale cached fallback
        whenever(repository.getSevenDayForecast(lisbon, false)).thenReturn(AppResult.Success(twoDayForecast))
        whenever(repository.getSevenDayForecast(lisbon, true)).thenReturn(
            AppResult.Success(twoDayForecast.copy(dataSource = DataSource.CACHE, isStaleFallback = true))
        )

        // Act: City is selected and initial forecast loads
        viewModel.onSelectCity(lisbon)
        advanceUntilIdle()

        // Act: User triggers pull-to-refresh while offline
        viewModel.onRefresh()
        advanceUntilIdle()

        // Assert: Rankings stay visible, stale fallback flag is true, and offline notice is exposed
        val refreshedState = viewModel.uiState.value.forecastState as ForecastContentState.Success
        assertFalse(refreshedState.isRefreshing)
        assertTrue(refreshedState.recommendation.isStaleFallback)
        assertEquals(AppError.NoInternet, refreshedState.refreshError)
        assertEquals(lisbon, refreshedState.recommendation.city)

        // Act: User dismisses refresh error snackbar
        viewModel.onDismissRefreshError()
        val clearedState = viewModel.uiState.value.forecastState as ForecastContentState.Success
        assertNull(clearedState.refreshError)
    }

    @Test
    fun `initial forecast error recovers cleanly when user taps retry`() = runTest {
        // Arrange: First forecast attempt times out, retry attempt succeeds with forecast data
        whenever(repository.getSevenDayForecast(lisbon, false)).thenReturn(AppResult.Error(AppError.Timeout))
        whenever(repository.getSevenDayForecast(lisbon, true)).thenReturn(AppResult.Success(twoDayForecast))

        // Act: City is selected and forecast load encounters timeout error
        viewModel.onSelectCity(lisbon)
        advanceUntilIdle()

        // Assert: Error content state is displayed
        val errorState = viewModel.uiState.value.forecastState as ForecastContentState.Error
        assertEquals(AppError.Timeout, errorState.error)

        // Act: User taps retry button
        viewModel.onRetry()
        advanceUntilIdle()

        // Assert: State recovers cleanly to ForecastContentState.Success
        assertTrue(viewModel.uiState.value.forecastState is ForecastContentState.Success)
    }

    @Test
    fun `onCycleThemeMode cycles through System Light Dark and persists selection`() {
        // Arrange: Theme mode starts at System default
        assertEquals(ThemeMode.SYSTEM, viewModel.uiState.value.themeMode)

        // Act: Theme mode is cycled first time
        viewModel.onCycleThemeMode()

        // Assert: Theme switches to Light and is saved to preferences
        assertEquals(ThemeMode.LIGHT, viewModel.uiState.value.themeMode)
        verify(themePreferenceStore).saveThemeMode(ThemeMode.LIGHT)

        // Act: Theme mode is cycled second time
        viewModel.onCycleThemeMode()

        // Assert: Theme switches to Dark and is saved
        assertEquals(ThemeMode.DARK, viewModel.uiState.value.themeMode)
        verify(themePreferenceStore).saveThemeMode(ThemeMode.DARK)

        // Act: Theme mode is cycled third time
        viewModel.onCycleThemeMode()

        // Assert: Theme switches back to System default and is saved
        assertEquals(ThemeMode.SYSTEM, viewModel.uiState.value.themeMode)
        verify(themePreferenceStore).saveThemeMode(ThemeMode.SYSTEM)
    }
}
