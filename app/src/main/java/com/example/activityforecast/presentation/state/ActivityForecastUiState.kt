package com.example.activityforecast.presentation.state

import com.example.activityforecast.data.local.ThemeMode
import com.example.activityforecast.domain.model.AppError
import com.example.activityforecast.domain.model.City
import com.example.activityforecast.domain.model.ForecastRecommendation
import com.example.activityforecast.domain.validation.CitySearchValidationError

// Holds the complete immutable UI state rendered by the main ActivityForecastScreen.
// Centralizes search input, validation feedback, recent history, forecast data, and theme state.
data class ActivityForecastUiState(
    val searchQuery: String = "",
    val searchValidationError: CitySearchValidationError? = null,
    val showMinLengthHelper: Boolean = false,
    val isSearchDropdownExpanded: Boolean = false,
    val searchState: SearchUiState = SearchUiState.Idle,
    val recentCities: List<City> = emptyList(),
    val selectedCity: City? = null,
    val forecastState: ForecastContentState = ForecastContentState.Empty,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)

// Represents the explicit lifecycle of the city search dropdown results.
// Eliminates ambiguous boolean flags while typing, loading, or encountering search errors.
sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data class Results(val cities: List<City>) : SearchUiState
    data class Empty(val query: String) : SearchUiState
    data class Error(val error: AppError) : SearchUiState
}

// Represents the explicit content states for the 7-day activity recommendation panel.
// Keeps existing content visible during pull-to-refresh while surfacing transient errors.
sealed interface ForecastContentState {
    data object Empty : ForecastContentState
    data class Loading(val city: City) : ForecastContentState
    data class Success(
        val recommendation: ForecastRecommendation,
        val selectedDayIndex: Int? = null,
        val isRefreshing: Boolean = false,
        val refreshError: AppError? = null
    ) : ForecastContentState
    data class Error(val city: City, val error: AppError) : ForecastContentState
}
