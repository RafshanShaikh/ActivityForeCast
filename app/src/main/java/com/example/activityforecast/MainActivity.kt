package com.example.activityforecast

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.activityforecast.data.local.ThemeMode
import com.example.activityforecast.presentation.ui.screen.ActivityForecastScreen
import com.example.activityforecast.presentation.viewmodel.ActivityForecastViewModel
import com.example.activityforecast.ui.theme.ActivityForeCastTheme
import dagger.hilt.android.AndroidEntryPoint

// Main activity entry point hosting the Jetpack Compose UI.
// Handles Hilt dependency injection, observes ViewModel state, and configures edge-to-edge system bars.
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Enable edge-to-edge drawing so app content flows under status and navigation bars.
        enableEdgeToEdge()
        
        setContent {
            val viewModel: ActivityForecastViewModel = hiltViewModel()
            
            // Safely observe UI state from StateFlow aware of the activity lifecycle.
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            // Resolve whether to display light or dark mode based on user setting or system preference.
            val useDarkTheme = when (uiState.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // Sync status and navigation bar icon contrast whenever dark mode state changes.
            DisposableEffect(useDarkTheme) {
                val style = if (useDarkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }

            // Application theme wrapper supplying color scheme and typography
            ActivityForeCastTheme(darkTheme = useDarkTheme) {
                // Main screen composable rendering search, weather, and activity rankings
                ActivityForecastScreen(
                    uiState = uiState,
                    onSearchQueryChanged = viewModel::onSearchQueryChanged,
                    onClearSearch = viewModel::onClearSearch,
                    onSubmitSearch = viewModel::onSubmitSearch,
                    onRetrySearch = viewModel::onRetrySearch,
                    onDismissSearchDropdown = viewModel::onDismissSearchDropdown,
                    onSelectCity = viewModel::onSelectCity,
                    onSelectDay = viewModel::onSelectDay,
                    onRefresh = viewModel::onRefresh,
                    onRetry = viewModel::onRetry,
                    onDismissRefreshError = viewModel::onDismissRefreshError,
                    onCycleThemeMode = viewModel::onCycleThemeMode
                )
            }
        }
    }
}
