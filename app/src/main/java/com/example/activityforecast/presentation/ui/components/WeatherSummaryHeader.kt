package com.example.activityforecast.presentation.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.activityforecast.R
import com.example.activityforecast.domain.model.City
import com.example.activityforecast.domain.model.DailyWeather
import kotlin.math.roundToInt

// Weather summary header card presenting city details, elevation badge, and weather metric pill grid.
@Composable
fun WeatherSummaryHeader(
    city: City,
    days: List<DailyWeather>,
    selectedDay: DailyWeather?,
    modifier: Modifier = Modifier
) {
    // Card background surface container
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 2.dp
    ) {
        // Vertical layout column for city title and metric grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // City title and elevation badge header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // City name and location subtitle column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // City name headline text
                    Text(
                        text = city.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (city.locationSubtitle.isNotBlank()) {
                        // Country and state subtitle text
                        Text(
                            text = city.locationSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    // Weather outlook header text label
                    Text(
                        text = selectedDay?.let {
                            stringResource(
                                R.string.outlook_day_condition,
                                DateFormatter.formatFullDay(it.date),
                                stringResource(WeatherVisuals.labelResFor(it.condition))
                            )
                        } ?: stringResource(R.string.outlook_next_7_days),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (city.elevation != 0.0) {
                    // Elevation chip surface container
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        // Elevation icon and text row layout
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Landscape elevation icon
                            Icon(
                                imageVector = Icons.Rounded.Landscape,
                                contentDescription = stringResource(R.string.elevation_content_description),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            // Elevation value text in meters
                            Text(
                                text = stringResource(
                                    R.string.elevation_meters,
                                    city.elevation.roundToInt()
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            if (selectedDay != null) {
                // Single day metric grid layout
                SingleDayMetricGrid(day = selectedDay)
            } else if (days.isNotEmpty()) {
                // 7-day weekly metric grid layout
                WeeklyMetricGrid(days = days)
            }
        }
    }
}

// Single day metric pill grid layout.
@Composable
private fun SingleDayMetricGrid(day: DailyWeather) {
    // Vertical column container for 2x2 metric pills
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Temperature and wind metrics row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Temperature high/low metric pill
            WeatherMetricPill(
                icon = Icons.Rounded.Thermostat,
                label = stringResource(R.string.metric_high_low),
                value = stringResource(
                    R.string.metric_temp_pair,
                    day.tempMaxC.roundToInt(),
                    day.tempMinC.roundToInt()
                ),
                modifier = Modifier.weight(1f)
            )
            // Maximum wind speed metric pill
            WeatherMetricPill(
                icon = Icons.Rounded.Air,
                label = stringResource(R.string.metric_max_wind),
                value = stringResource(R.string.metric_wind_kmh, day.windSpeedMaxKmh.roundToInt()),
                modifier = Modifier.weight(1f)
            )
        }
        // Precipitation and sunshine/snowfall metrics row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Rainfall probability and volume metric pill
            WeatherMetricPill(
                icon = Icons.Rounded.WaterDrop,
                label = stringResource(R.string.metric_rain_with_prob, day.precipitationProbabilityMax),
                value = stringResource(R.string.metric_rain_mm, day.precipitationSumMm),
                modifier = Modifier.weight(1f)
            )
            if (day.snowfallSumCm > 0.0) {
                // Snowfall volume metric pill
                WeatherMetricPill(
                    icon = Icons.Rounded.AcUnit,
                    label = stringResource(R.string.metric_snowfall),
                    value = stringResource(R.string.metric_snow_cm, day.snowfallSumCm),
                    modifier = Modifier.weight(1f)
                )
            } else {
                // Sunshine duration metric pill
                WeatherMetricPill(
                    icon = Icons.Rounded.WbSunny,
                    label = stringResource(R.string.metric_sunshine),
                    value = stringResource(R.string.metric_sunshine_hrs, day.sunshineHours),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// 7-day weekly metric pill grid layout.
@Composable
private fun WeeklyMetricGrid(days: List<DailyWeather>) {
    val maxTemp = days.maxOf { it.tempMaxC }.roundToInt()
    val minTemp = days.minOf { it.tempMinC }.roundToInt()
    val totalRain = days.sumOf { it.precipitationSumMm }
    val totalSnow = days.sumOf { it.snowfallSumCm }
    val avgWind = days.map { it.windSpeedMaxKmh }.average().roundToInt()
    val avgSun = days.map { it.sunshineHours }.average()

    // Vertical column container for 2x2 weekly summary metric pills
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Temperature range and average wind metrics row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Weekly temperature range metric pill
            WeatherMetricPill(
                icon = Icons.Rounded.Thermostat,
                label = stringResource(R.string.metric_temp_range_label),
                value = stringResource(R.string.metric_temp_range, minTemp, maxTemp),
                modifier = Modifier.weight(1f)
            )
            // Average maximum wind metric pill
            WeatherMetricPill(
                icon = Icons.Rounded.Air,
                label = stringResource(R.string.metric_avg_max_wind),
                value = stringResource(R.string.metric_wind_kmh, avgWind),
                modifier = Modifier.weight(1f)
            )
        }
        // Total precipitation and sunshine/snowfall metrics row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Total weekly rainfall metric pill
            WeatherMetricPill(
                icon = Icons.Rounded.WaterDrop,
                label = stringResource(R.string.metric_total_rain),
                value = stringResource(R.string.metric_rain_mm, totalRain),
                modifier = Modifier.weight(1f)
            )
            if (totalSnow > 0.0) {
                // Total weekly snowfall metric pill
                WeatherMetricPill(
                    icon = Icons.Rounded.AcUnit,
                    label = stringResource(R.string.metric_total_snow),
                    value = stringResource(R.string.metric_snow_cm, totalSnow),
                    modifier = Modifier.weight(1f)
                )
            } else {
                // Average daily sunshine metric pill
                WeatherMetricPill(
                    icon = Icons.Rounded.WbSunny,
                    label = stringResource(R.string.metric_avg_sunshine),
                    value = stringResource(R.string.metric_sunshine_hrs_per_day, avgSun),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
