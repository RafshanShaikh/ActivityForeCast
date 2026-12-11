package com.example.activityforecast.presentation.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.activityforecast.R
import com.example.activityforecast.domain.model.City

// Renders a horizontal row of recently viewed cities stored in the offline Room database.
@Composable
fun RecentCitiesRow(
    recentCities: List<City>,
    selectedCityId: Long?,
    onSelectCity: (City) -> Unit,
    modifier: Modifier = Modifier
) {
    if (recentCities.isEmpty()) return

    // Recent cities column container
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Section header label text
        Text(
            text = stringResource(R.string.recent_cities_title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        // Horizontal scrollable list container for recent city chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(recentCities, key = { it.id }) { city ->
                val isSelected = city.id == selectedCityId
                // Clickable filter chip representing a recent city
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectCity(city) },
                    label = {
                        // City name and country code label text
                        Text(
                            text = if (city.countryCode.isNotBlank()) {
                                stringResource(
                                    R.string.city_with_country_code,
                                    city.name,
                                    city.countryCode
                                )
                            } else {
                                city.name
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    leadingIcon = {
                        // Recent history icon
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
        }
    }
}
