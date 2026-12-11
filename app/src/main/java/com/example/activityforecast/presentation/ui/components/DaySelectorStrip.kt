package com.example.activityforecast.presentation.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.activityforecast.R
import com.example.activityforecast.domain.model.DayActivityRanking
import kotlin.math.roundToInt

// Horizontal selector strip for switching between 7-day overall overview and specific day forecasts.
@Composable
fun DaySelectorStrip(
    dailyRankings: List<DayActivityRanking>,
    selectedDayIndex: Int?,
    onSelectDay: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    // Horizontal scrollable list row container for day chip cards
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        // Overall 7-day overview chip item
        item(key = "overall_7_days") {
            val isSelected = selectedDayIndex == null
            // Day selector chip card for 7-day overview
            DayChipCard(
                isSelected = isSelected,
                topLabel = stringResource(R.string.day_strip_7_days),
                subLabel = stringResource(R.string.day_strip_overall),
                icon = {
                    // Calendar overview vector icon
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = stringResource(R.string.day_strip_overview_content_description),
                        tint = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(22.dp)
                    )
                },
                bottomLabel = stringResource(R.string.day_strip_all),
                onClick = { onSelectDay(null) }
            )
        }

        // Individual daily forecast chip items
        itemsIndexed(
            items = dailyRankings,
            key = { _, item -> item.day.date }
        ) { index, item ->
            val isSelected = selectedDayIndex == index
            val day = item.day
            // Day selector chip card for a specific weekday
            DayChipCard(
                isSelected = isSelected,
                topLabel = DateFormatter.formatShortWeekday(day.date),
                subLabel = DateFormatter.formatShortMonthDay(day.date),
                icon = {
                    // Weather condition vector icon
                    Icon(
                        imageVector = WeatherVisuals.iconFor(day.condition),
                        contentDescription = stringResource(WeatherVisuals.labelResFor(day.condition)),
                        tint = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(22.dp)
                    )
                },
                bottomLabel = stringResource(
                    R.string.day_strip_temp_high_low,
                    day.tempMaxC.roundToInt(),
                    day.tempMinC.roundToInt()
                ),
                onClick = { onSelectDay(index) }
            )
        }
    }
}

// Individual day selector chip card displaying weekday, date, weather icon, and temperature range.
@Composable
private fun DayChipCard(
    isSelected: Boolean,
    topLabel: String,
    subLabel: String,
    icon: @Composable () -> Unit,
    bottomLabel: String,
    onClick: () -> Unit
) {
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    // Day chip surface container
    Surface(
        modifier = Modifier
            .width(78.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        tonalElevation = if (isSelected) 3.dp else 1.dp
    ) {
        // Vertical content alignment column
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Weekday header text label
            Text(
                text = topLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor
            )
            // Short month and day date text
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.78f)
            )
            // Weather icon composable
            icon()
            // High/low temperature preview text label
            Text(
                text = bottomLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = contentColor
            )
        }
    }
}
