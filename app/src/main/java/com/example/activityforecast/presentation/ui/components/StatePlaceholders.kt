package com.example.activityforecast.presentation.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.activityforecast.R
import com.example.activityforecast.domain.model.AppError
import com.example.activityforecast.domain.model.City

// Provides curated starter cities so first-time users can explore diverse climates in one tap.
// Covers alpine, coastal, mild urban, and rainy environments to showcase all four activities.
object StarterCities {
    val presets: List<City> = listOf(
        City(
            id = 2657928L,
            name = "Zermatt",
            country = "Switzerland",
            countryCode = "CH",
            admin1 = "Valais",
            latitude = 46.0207,
            longitude = 7.7491,
            elevation = 1608.0
        ),
        City(
            id = 5856195L,
            name = "Honolulu",
            country = "United States",
            countryCode = "US",
            admin1 = "Hawaii",
            latitude = 21.3069,
            longitude = -157.8583,
            elevation = 6.0
        ),
        City(
            id = 2267057L,
            name = "Lisbon",
            country = "Portugal",
            countryCode = "PT",
            admin1 = "Lisbon",
            latitude = 38.7167,
            longitude = -9.1333,
            elevation = 34.0
        ),
        City(
            id = 2643743L,
            name = "London",
            country = "United Kingdom",
            countryCode = "GB",
            admin1 = "England",
            latitude = 51.5085,
            longitude = -0.1257,
            elevation = 25.0
        )
    )
}

// Reusable onboarding card displayed before any city is selected by the user.
// Guides the user to search above or tap one of the preset destinations across climates.
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmptyCityPrompt(
    onSelectQuickCity: (City) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Explore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = stringResource(R.string.empty_prompt_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.empty_prompt_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.empty_prompt_quick_destinations),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StarterCities.presets.forEach { city ->
                    AssistChip(
                        onClick = { onSelectQuickCity(city) },
                        label = {
                            Text(
                                stringResource(
                                    R.string.city_with_country_code,
                                    city.name,
                                    city.countryCode
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}

// Reusable loading state shown while fetching a newly selected city's 7-day forecast.
// Displays the target city name so users know which location is currently being evaluated.
@Composable
fun ForecastLoadingState(
    city: City,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CircularProgressIndicator()
            Text(
                text = stringResource(R.string.loading_forecast_title, city.name),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.loading_forecast_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

// Reusable error state card shown when no live or cached forecast can be retrieved.
// Presents a human-friendly failure explanation along with a prominent retry button.
@Composable
fun ForecastErrorState(
    city: City,
    error: AppError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.errorContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = ErrorMessageFormatter.titleFor(error),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(
                    R.string.error_forecast_city_message,
                    city.name,
                    ErrorMessageFormatter.messageFor(error)
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(18.dp)
                )
                Text(stringResource(R.string.action_try_again))
            }
        }
    }
}
