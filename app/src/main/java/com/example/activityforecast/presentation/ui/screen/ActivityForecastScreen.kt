package com.example.activityforecast.presentation.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.activityforecast.R
import com.example.activityforecast.data.local.ThemeMode
import com.example.activityforecast.domain.model.ActivityRecommendation
import com.example.activityforecast.domain.model.ActivityType
import com.example.activityforecast.domain.model.City
import com.example.activityforecast.domain.model.DailyWeather
import com.example.activityforecast.domain.model.DataSource
import com.example.activityforecast.domain.model.DayActivityRanking
import com.example.activityforecast.domain.model.ForecastRecommendation
import com.example.activityforecast.domain.model.SuitabilityTier
import com.example.activityforecast.presentation.state.ActivityForecastUiState
import com.example.activityforecast.presentation.state.ForecastContentState
import com.example.activityforecast.presentation.ui.components.ActivityRankingCard
import com.example.activityforecast.presentation.ui.components.CacheStatusBanner
import com.example.activityforecast.presentation.ui.components.CitySearchBar
import com.example.activityforecast.presentation.ui.components.DateFormatter
import com.example.activityforecast.presentation.ui.components.DaySelectorStrip
import com.example.activityforecast.presentation.ui.components.EmptyCityPrompt
import com.example.activityforecast.presentation.ui.components.ErrorMessageFormatter
import com.example.activityforecast.presentation.ui.components.ForecastErrorState
import com.example.activityforecast.presentation.ui.components.ForecastLoadingState
import com.example.activityforecast.presentation.ui.components.RecentCitiesRow
import com.example.activityforecast.presentation.ui.components.WeatherSummaryHeader
import com.example.activityforecast.presentation.ui.components.WeatherVisuals
import com.example.activityforecast.ui.theme.ActivityForeCastTheme

// Main forecast screen composable displaying city search, 7-day selector, weather summary, and activity rankings.
// Supports Material 3 pull-to-refresh, offline cache indicators, and light/dark theme switching.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityForecastScreen(
    uiState: ActivityForecastUiState,
    onSearchQueryChanged: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSubmitSearch: () -> Unit,
    onRetrySearch: () -> Unit,
    onDismissSearchDropdown: () -> Unit,
    onSelectCity: (City) -> Unit,
    onSelectDay: (Int?) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onDismissRefreshError: () -> Unit,
    onCycleThemeMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val refreshError = uiState.forecastState.refreshError

    // Display transient pull-to-refresh error messages via Snackbar without hiding existing data.
    LaunchedEffect(refreshError) {
        if (refreshError != null) {
            snackbarHostState.showSnackbar(
                message = ErrorMessageFormatter.messageFor(context, refreshError)
            )
            onDismissRefreshError()
        }
    }

    val isRefreshing = uiState.forecastState.isRefreshing

    // Screen scaffold layout container
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            // Top app bar containing app logo, title header, and theme toggle button
            TopAppBar(
                title = {
                    // Header title layout row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // App branding logo image
                        Image(
                            painter = painterResource(id = R.drawable.ic_app_logo),
                            contentDescription = stringResource(R.string.app_logo_content_description),
                            modifier = Modifier.size(30.dp)
                        )
                        // Application title text header
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    // Theme mode toggle icon button
                    ThemeModeToggleButton(
                        themeMode = uiState.themeMode,
                        onClick = onCycleThemeMode
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        // Pull-to-refresh container enabling manual forecast data refresh
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Main vertical scrollable list container
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Search bar input field and suggestion dropdown
                item(key = "search_bar") {
                    CitySearchBar(
                        query = uiState.searchQuery,
                        validationError = uiState.searchValidationError,
                        showMinLengthHelper = uiState.showMinLengthHelper,
                        searchState = uiState.searchState,
                        isDropdownExpanded = uiState.isSearchDropdownExpanded,
                        onQueryChange = onSearchQueryChanged,
                        onClearQuery = onClearSearch,
                        onSubmitSearch = onSubmitSearch,
                        onRetrySearch = onRetrySearch,
                        onDismissDropdown = onDismissSearchDropdown,
                        onSelectCity = onSelectCity
                    )
                }

                if (uiState.recentCities.isNotEmpty()) {
                    // Horizontal row of recently searched cities
                    item(key = "recent_cities") {
                        RecentCitiesRow(
                            recentCities = uiState.recentCities,
                            selectedCityId = uiState.selectedCity?.id,
                            onSelectCity = onSelectCity
                        )
                    }
                }

                when (val content = uiState.forecastState) {
                    ForecastContentState.Empty -> {
                        // Prompt view displayed when no city is currently selected
                        item(key = "empty_prompt") {
                            EmptyCityPrompt(onSelectQuickCity = onSelectCity)
                        }
                    }

                    is ForecastContentState.Loading -> {
                        // Loading indicator card shown while fetching weather forecast
                        item(key = "loading_state") {
                            ForecastLoadingState(city = content.city)
                        }
                    }

                    is ForecastContentState.Error -> {
                        // Error card with retry button shown when initial forecast load fails
                        item(key = "error_state") {
                            ForecastErrorState(
                                city = content.city,
                                error = content.error,
                                onRetry = onRetry
                            )
                        }
                    }

                    is ForecastContentState.Success -> {
                        // Weather forecast, 7-day selector, and activity rankings layout content
                        forecastSuccessContent(
                            content = content,
                            onRefresh = onRefresh,
                            onSelectDay = onSelectDay
                        )
                    }
                }
            }
        }
    }
}

// Emits list items for the success forecast state including cache status, weather header, day strip, and activity cards.
private fun androidx.compose.foundation.lazy.LazyListScope.forecastSuccessContent(
    content: ForecastContentState.Success,
    onRefresh: () -> Unit,
    onSelectDay: (Int?) -> Unit
) {
    val recommendation = content.recommendation
    val selectedDayRanking = content.selectedDayIndex
        ?.let { recommendation.dailyRankings.getOrNull(it) }
    val displayedRankings = selectedDayRanking?.rankings
        ?: recommendation.overallRankings

    // Cache status and offline fallback banner
    item(key = "cache_status_banner") {
        CacheStatusBanner(
            dataSource = recommendation.dataSource,
            isStaleFallback = recommendation.isStaleFallback,
            fetchedAtEpochMillis = recommendation.fetchedAtEpochMillis,
            onRefreshClick = onRefresh
        )
    }

    // Weather summary header card displaying city overview and metrics
    item(key = "weather_summary_header") {
        WeatherSummaryHeader(
            city = recommendation.city,
            days = recommendation.dailyRankings.map { it.day },
            selectedDay = selectedDayRanking?.day
        )
    }

    // Horizontal day selector strip for toggling between 7-day overview and specific days
    item(key = "day_selector_strip") {
        DaySelectorStrip(
            dailyRankings = recommendation.dailyRankings,
            selectedDayIndex = content.selectedDayIndex,
            onSelectDay = onSelectDay
        )
    }

    // Section title row displaying ranking day context and score scale
    item(key = "ranking_section_title") {
        // Section header row container
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Section title text for overall or specific day activity rankings
            Text(
                text = selectedDayRanking?.let {
                    stringResource(
                        R.string.ranking_section_day_title,
                        DateFormatter.formatFullDay(it.day.date)
                    )
                } ?: stringResource(R.string.ranking_section_overall_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            // Score scale indicator text
            Text(
                text = stringResource(R.string.ranking_score_scale),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // List of ranked activity recommendation cards
    items(
        items = displayedRankings,
        key = { "${content.selectedDayIndex ?: "overall"}_${it.activityType.name}" }
    ) { activity ->
        // Individual activity ranking card
        ActivityRankingCard(
            recommendation = activity,
            showBestDayChip = content.selectedDayIndex == null
        )
    }

    // Bottom layout spacer
    item(key = "bottom_spacer") {
        Box(modifier = Modifier.padding(bottom = 16.dp))
    }
}

// Extension property returning whether the current forecast state is actively pull-to-refreshing.
private val ForecastContentState.isRefreshing: Boolean
    get() = (this as? ForecastContentState.Success)?.isRefreshing == true

// Extension property returning any active refresh error message.
private val ForecastContentState.refreshError: com.example.activityforecast.domain.model.AppError?
    get() = (this as? ForecastContentState.Success)?.refreshError

// Toggle button composable switching between System, Light, and Dark theme modes.
@Composable
private fun ThemeModeToggleButton(
    themeMode: ThemeMode,
    onClick: () -> Unit
) {
    val icon = when (themeMode) {
        ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
        ThemeMode.LIGHT -> Icons.Rounded.LightMode
        ThemeMode.DARK -> Icons.Rounded.DarkMode
    }

    val themeLabel = stringResource(WeatherVisuals.labelResFor(themeMode))

    // Theme toggle icon button
    IconButton(onClick = onClick) {
        // Theme mode icon
        Icon(
            imageVector = icon,
            contentDescription = stringResource(R.string.theme_toggle_content_description, themeLabel)
        )
    }
}

@Preview(name = "Light Mode - Ranked Activities", showBackground = true)
@Composable
private fun ActivityForecastScreenLightPreview() {
    ActivityForeCastTheme(darkTheme = false) {
        ActivityForecastScreen(
            uiState = previewSuccessState(ThemeMode.LIGHT),
            onSearchQueryChanged = {},
            onClearSearch = {},
            onSubmitSearch = {},
            onRetrySearch = {},
            onDismissSearchDropdown = {},
            onSelectCity = {},
            onSelectDay = {},
            onRefresh = {},
            onRetry = {},
            onDismissRefreshError = {},
            onCycleThemeMode = {}
        )
    }
}

@Preview(name = "Dark Mode - Ranked Activities", showBackground = true)
@Composable
private fun ActivityForecastScreenDarkPreview() {
    ActivityForeCastTheme(darkTheme = true) {
        ActivityForecastScreen(
            uiState = previewSuccessState(ThemeMode.DARK),
            onSearchQueryChanged = {},
            onClearSearch = {},
            onSubmitSearch = {},
            onRetrySearch = {},
            onDismissSearchDropdown = {},
            onSelectCity = {},
            onSelectDay = {},
            onRefresh = {},
            onRetry = {},
            onDismissRefreshError = {},
            onCycleThemeMode = {}
        )
    }
}

private fun previewSuccessState(themeMode: ThemeMode): ActivityForecastUiState {
    val sampleCity = City(
        id = 1L,
        name = "Lisbon",
        country = "Portugal",
        countryCode = "PT",
        admin1 = "Lisbon",
        latitude = 38.7167,
        longitude = -9.1333,
        elevation = 34.0
    )
    val sampleDay = DailyWeather(
        date = "2026-12-08",
        weatherCode = 1,
        tempMaxC = 21.0,
        tempMinC = 13.0,
        precipitationSumMm = 0.0,
        precipitationProbabilityMax = 10,
        snowfallSumCm = 0.0,
        windSpeedMaxKmh = 19.0,
        windGustsMaxKmh = 28.0,
        sunshineDurationSeconds = 28_800.0,
        uvIndexMax = 5.5
    )
    val rankings = listOf(
        ActivityRecommendation(
            activityType = ActivityType.OUTDOOR_SIGHTSEEING,
            rank = 1,
            score = 94,
            suitability = SuitabilityTier.IDEAL,
            bestDayDate = "2026-12-08",
            reason = "Pleasant 21°C temperatures, dry skies, and 8.0h of sun."
        ),
        ActivityRecommendation(
            activityType = ActivityType.SURFING,
            rank = 2,
            score = 88,
            suitability = SuitabilityTier.IDEAL,
            bestDayDate = "2026-12-08",
            reason = "Warm 21°C weather with steady 19 km/h breezes."
        ),
        ActivityRecommendation(
            activityType = ActivityType.INDOOR_SIGHTSEEING,
            rank = 3,
            score = 46,
            suitability = SuitabilityTier.FAIR,
            bestDayDate = "2026-12-08",
            reason = "Always a reliable option, though crisp sunny weather favors exploring outside."
        ),
        ActivityRecommendation(
            activityType = ActivityType.SKIING,
            rank = 4,
            score = 0,
            suitability = SuitabilityTier.POOR,
            bestDayDate = "2026-12-08",
            reason = "Temperatures up to 21°C are too warm for skiing."
        )
    )
    return ActivityForecastUiState(
        searchQuery = "Lisbon",
        selectedCity = sampleCity,
        recentCities = listOf(sampleCity),
        themeMode = themeMode,
        forecastState = ForecastContentState.Success(
            recommendation = ForecastRecommendation(
                city = sampleCity,
                overallRankings = rankings,
                dailyRankings = listOf(DayActivityRanking(sampleDay, rankings)),
                fetchedAtEpochMillis = System.currentTimeMillis() - 120_000L,
                dataSource = DataSource.NETWORK,
                isStaleFallback = false
            )
        )
    )
}
