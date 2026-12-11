package com.example.activityforecast.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.activityforecast.data.local.ThemePreferenceStore
import com.example.activityforecast.domain.model.AppError
import com.example.activityforecast.domain.model.AppResult
import com.example.activityforecast.domain.model.City
import com.example.activityforecast.domain.model.ForecastRecommendation
import com.example.activityforecast.domain.usecase.GetActivityForecastUseCase
import com.example.activityforecast.domain.usecase.GetRecentCitiesUseCase
import com.example.activityforecast.domain.usecase.SearchCitiesUseCase
import com.example.activityforecast.domain.validation.CitySearchValidationError
import com.example.activityforecast.domain.validation.CitySearchValidationResult
import com.example.activityforecast.domain.validation.CitySearchValidator
import com.example.activityforecast.presentation.state.ActivityForecastUiState
import com.example.activityforecast.presentation.state.ForecastContentState
import com.example.activityforecast.presentation.state.SearchUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

// ViewModel managing state for city search, 7-day weather forecast loading, pull-to-refresh, and theme preferences.
// Exposes a single immutable StateFlow so the Compose UI renders predictable state transitions.
@OptIn(FlowPreview::class)
@HiltViewModel
class ActivityForecastViewModel @Inject constructor(
    private val searchCitiesUseCase: SearchCitiesUseCase,
    private val getActivityForecastUseCase: GetActivityForecastUseCase,
    private val getRecentCitiesUseCase: GetRecentCitiesUseCase,
    private val citySearchValidator: CitySearchValidator,
    private val themePreferenceStore: ThemePreferenceStore,
) : ViewModel() {

    // Backing mutable StateFlow holding the single source of UI truth, initialized with saved theme preference
    private val _uiState = MutableStateFlow(
        ActivityForecastUiState(themeMode = themePreferenceStore.getThemeMode())
    )
    // Public immutable StateFlow observed safely by the UI layer
    val uiState: StateFlow<ActivityForecastUiState> = _uiState.asStateFlow()

    // Backing flow for debouncing keystrokes entered into the search bar
    private val searchQueryFlow = MutableStateFlow("")
    
    // Coroutine job references for cancelling stale network requests when new actions occur
    private var activeForecastJob: Job? = null
    private var manualSearchJob: Job? = null

    init {
        // Start observing recent city history and debounced search inputs upon ViewModel creation
        observeRecentCities()
        observeDebouncedSearch()
    }

    // Observes recent cities stored in the offline Room cache and updates the UI chip row reactively
    private fun observeRecentCities() {
        viewModelScope.launch {
            getRecentCitiesUseCase().collect { cities ->
                _uiState.update { it.copy(recentCities = cities) }
            }
        }
    }

    // Debounces query keystrokes by 350ms so rapid typing does not flood the geocoding REST API
    private fun observeDebouncedSearch() {
        viewModelScope.launch {
            searchQueryFlow
                .debounce(SEARCH_DEBOUNCE_MILLIS.milliseconds)
                .distinctUntilChanged()
                .collectLatest { query ->
                    if (query.isBlank()) return@collectLatest
                    executeCitySearch(query)
                }
        }
    }

    // Executes city geocoding search after validation passes, updating search dropdown UI state
    private suspend fun executeCitySearch(query: String) {
        val validation = citySearchValidator.validate(query)
        if (validation !is CitySearchValidationResult.Valid) {
            return
        }

        // Emit loading state for search dropdown suggestions
        _uiState.update {
            it.copy(
                searchState = SearchUiState.Loading,
                isSearchDropdownExpanded = true
            )
        }

        // Call geocoding use case and update UI state with matching cities or error feedback
        when (val result = searchCitiesUseCase(validation.normalizedQuery)) {
            is AppResult.Success -> {
                val nextSearchState = if (result.data.isEmpty()) {
                    SearchUiState.Empty(validation.normalizedQuery) // "No matching cities found"
                } else {
                    SearchUiState.Results(result.data) // List of matching cities
                }
                _uiState.update {
                    it.copy(
                        searchState = nextSearchState,
                        isSearchDropdownExpanded = true
                    )
                }
            }
            is AppResult.Error -> {
                _uiState.update {
                    it.copy(
                        searchState = SearchUiState.Error(result.error),
                        isSearchDropdownExpanded = true
                    )
                }
            }
        }
    }

    // Called whenever the user edits text in the city search bar input field
    fun onSearchQueryChanged(query: String) {
        manualSearchJob?.cancel()
        when (val validation = citySearchValidator.validate(query)) {
            CitySearchValidationResult.Empty -> {
                _uiState.update {
                    it.copy(
                        searchQuery = query,
                        searchValidationError = null,
                        showMinLengthHelper = false,
                        isSearchDropdownExpanded = false,
                        searchState = SearchUiState.Idle
                    )
                }
                searchQueryFlow.value = ""
            }
            is CitySearchValidationResult.Invalid -> {
                // Display neutral helper for short single letters without triggering error borders
                val isTooShort = validation.error == CitySearchValidationError.TOO_SHORT
                _uiState.update {
                    it.copy(
                        searchQuery = query,
                        searchValidationError = if (isTooShort) null else validation.error,
                        showMinLengthHelper = isTooShort,
                        isSearchDropdownExpanded = false,
                        searchState = SearchUiState.Idle
                    )
                }
                searchQueryFlow.value = ""
            }
            is CitySearchValidationResult.Valid -> {
                _uiState.update {
                    it.copy(
                        searchQuery = query,
                        searchValidationError = null,
                        showMinLengthHelper = false
                    )
                }
                searchQueryFlow.value = validation.normalizedQuery
            }
        }
    }

    // Triggered when user presses search IME action on the soft keyboard
    fun onSubmitSearch() {
        val currentState = _uiState.value
        when (val validation = citySearchValidator.validate(currentState.searchQuery)) {
            CitySearchValidationResult.Empty -> {
                _uiState.update {
                    it.copy(
                        searchValidationError = CitySearchValidationError.TOO_SHORT,
                        showMinLengthHelper = false,
                        isSearchDropdownExpanded = false
                    )
                }
            }
            is CitySearchValidationResult.Invalid -> {
                _uiState.update {
                    it.copy(
                        searchValidationError = validation.error,
                        showMinLengthHelper = false,
                        isSearchDropdownExpanded = false,
                        searchState = SearchUiState.Idle
                    )
                }
            }
            is CitySearchValidationResult.Valid -> {
                val firstResult = (currentState.searchState as? SearchUiState.Results)?.cities?.firstOrNull()
                if (firstResult != null) {
                    onSelectCity(firstResult)
                } else {
                    onRetrySearch()
                }
            }
        }
    }

    // Manually retries city search without waiting for debounce duration
    fun onRetrySearch() {
        val currentQuery = _uiState.value.searchQuery
        val validation = citySearchValidator.validate(currentQuery)
        if (validation !is CitySearchValidationResult.Valid) {
            if (validation is CitySearchValidationResult.Invalid) {
                _uiState.update {
                    it.copy(
                        searchValidationError = validation.error,
                        showMinLengthHelper = false,
                        isSearchDropdownExpanded = false
                    )
                }
            }
            return
        }

        manualSearchJob?.cancel()
        manualSearchJob = viewModelScope.launch {
            executeCitySearch(validation.normalizedQuery)
        }
    }

    // Clears search bar text and resets dropdown state to idle
    fun onClearSearch() {
        manualSearchJob?.cancel()
        _uiState.update {
            it.copy(
                searchQuery = "",
                searchValidationError = null,
                showMinLengthHelper = false,
                searchState = SearchUiState.Idle,
                isSearchDropdownExpanded = false
            )
        }
        searchQueryFlow.value = ""
    }

    // Dismisses search suggestion dropdown when tapping outside or choosing a city
    fun onDismissSearchDropdown() {
        _uiState.update { it.copy(isSearchDropdownExpanded = false) }
    }

    // Handles selecting a city from suggestions or recent chips, initiating forecast retrieval
    fun onSelectCity(city: City) {
        manualSearchJob?.cancel()
        searchQueryFlow.value = ""
        _uiState.update {
            it.copy(
                searchQuery = city.name,
                searchValidationError = null,
                showMinLengthHelper = false,
                isSearchDropdownExpanded = false,
                searchState = SearchUiState.Idle,
                selectedCity = city
            )
        }
        loadForecast(city = city, forceRefresh = false)
    }

    // Switches selected day index in the 7-day strip (null = 7-day overview)
    fun onSelectDay(dayIndex: Int?) {
        _uiState.update { state ->
            val current = state.forecastState
            if (current is ForecastContentState.Success) {
                val safeIndex = dayIndex?.takeIf { it in current.recommendation.dailyRankings.indices }
                state.copy(forecastState = current.copy(selectedDayIndex = safeIndex))
            } else {
                state
            }
        }
    }

    // Triggers pull-to-refresh for the currently selected city, bypassing fresh cache
    fun onRefresh() {
        val city = _uiState.value.selectedCity ?: return
        loadForecast(city = city, forceRefresh = true)
    }

    // Retries forecast loading after encountering an error
    fun onRetry() {
        val city = _uiState.value.selectedCity ?: return
        loadForecast(city = city, forceRefresh = true)
    }

    // Clears transient offline refresh error snackbar notice
    fun onDismissRefreshError() {
        _uiState.update { state ->
            val current = state.forecastState
            if (current is ForecastContentState.Success) {
                state.copy(forecastState = current.copy(refreshError = null))
            } else {
                state
            }
        }
    }

    // Cycles theme setting (System -> Light -> Dark -> System) and persists preference
    fun onCycleThemeMode() {
        val nextMode = _uiState.value.themeMode.next()
        themePreferenceStore.saveThemeMode(nextMode)
        _uiState.update { it.copy(themeMode = nextMode) }
    }

    private fun loadForecast(city: City, forceRefresh: Boolean) {
        activeForecastJob?.cancel() // Cancel any in-flight forecast loading coroutine

        activeForecastJob = viewModelScope.launch {
            val existingState = _uiState.value.forecastState

            //Check if this is a pull-to-refresh request on existing data for the same city
            val isPullToRefresh = forceRefresh &&
                existingState is ForecastContentState.Success &&
                existingState.recommendation.city.id == city.id

            //Update UI state immediately to show the pull-to-refresh spinning wheel
            _uiState.update { state ->
                state.copy(
                    forecastState = if (isPullToRefresh) {
                        // Keep existing weather rankings visible on screen while spinner rotates!
                        existingState.copy(isRefreshing = true, refreshError = null)
                    } else {
                        // Otherwise show full-screen loading skeleton for initial city select
                        ForecastContentState.Loading(city)
                    }
                )
            }

            //Call domain UseCase with forceRefresh = true
            when (val result = getActivityForecastUseCase(city = city, forceRefresh = forceRefresh)) {
                is AppResult.Success -> handleForecastSuccess(
                    recommendation = result.data,
                    isPullToRefresh = isPullToRefresh,
                    existingState = existingState as? ForecastContentState.Success
                )
                is AppResult.Error -> handleForecastError(
                    city = city,
                    error = result.error,
                    isPullToRefresh = isPullToRefresh,
                    existingState = existingState as? ForecastContentState.Success
                )
            }
        }
    }

    private fun handleForecastSuccess(
        recommendation: ForecastRecommendation,
        isPullToRefresh: Boolean,
        existingState: ForecastContentState.Success?
    ) {
        //Preserve the user's selected day chip index (e.g. if they were viewing Tuesday)
        val preservedDay = if (isPullToRefresh) {
            existingState?.selectedDayIndex?.takeIf { it in recommendation.dailyRankings.indices }
        } else {
            null
        }
        //If pull-to-refresh returned a stale cached fallback, flag NoInternet error for Snackbar
        val offlineRefreshNotice = if (isPullToRefresh && recommendation.isStaleFallback) {
            AppError.NoInternet
        } else {
            null
        }
        //Emit updated Success state to UI
        _uiState.update {
            it.copy(
                selectedCity = recommendation.city,
                forecastState = ForecastContentState.Success(
                    recommendation = recommendation,
                    selectedDayIndex = preservedDay,
                    isRefreshing = false,  // Stop the pull-to-refresh spinning indicator
                    refreshError = offlineRefreshNotice // Set error notice if offline
                )
            )
        }
    }

    private fun handleForecastError(
        city: City,
        error: AppError,
        isPullToRefresh: Boolean,
        existingState: ForecastContentState.Success?
    ) {
        _uiState.update { state ->
            state.copy(
                forecastState = if (isPullToRefresh && existingState != null) {
                    existingState.copy(isRefreshing = false, refreshError = error)
                } else {
                    ForecastContentState.Error(city, error)
                }
            )
        }
    }

    companion object {
        const val SEARCH_DEBOUNCE_MILLIS = 350L
    }
}
