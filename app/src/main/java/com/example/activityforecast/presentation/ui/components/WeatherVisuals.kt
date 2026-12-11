package com.example.activityforecast.presentation.ui.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DownhillSkiing
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Museum
import androidx.compose.material.icons.rounded.Surfing
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.activityforecast.R
import com.example.activityforecast.data.local.ThemeMode
import com.example.activityforecast.domain.model.ActivityType
import com.example.activityforecast.domain.model.SuitabilityTier
import com.example.activityforecast.domain.model.WeatherCondition
import com.example.activityforecast.ui.theme.LocalExtendedColors

// Maps domain weather conditions, activities, tiers, and theme modes to Compose visuals and string resources.
// Keeps UI labels localized via strings.xml while keeping pure domain enums free of Android imports.
object WeatherVisuals {

    fun iconFor(condition: WeatherCondition): ImageVector = when (condition) {
        WeatherCondition.CLEAR -> Icons.Rounded.WbSunny
        WeatherCondition.PARTLY_CLOUDY -> Icons.Rounded.WbCloudy
        WeatherCondition.FOG -> Icons.Rounded.Cloud
        WeatherCondition.DRIZZLE -> Icons.Rounded.Grain
        WeatherCondition.RAIN -> Icons.Rounded.Umbrella
        WeatherCondition.SNOW -> Icons.Rounded.AcUnit
        WeatherCondition.THUNDERSTORM -> Icons.Rounded.Thunderstorm
    }

    fun iconFor(activityType: ActivityType): ImageVector = when (activityType) {
        ActivityType.SKIING -> Icons.Rounded.DownhillSkiing
        ActivityType.SURFING -> Icons.Rounded.Surfing
        ActivityType.OUTDOOR_SIGHTSEEING -> Icons.AutoMirrored.Rounded.DirectionsWalk
        ActivityType.INDOOR_SIGHTSEEING -> Icons.Rounded.Museum
    }

    @StringRes
    fun labelResFor(activityType: ActivityType): Int = when (activityType) {
        ActivityType.SKIING -> R.string.activity_skiing
        ActivityType.SURFING -> R.string.activity_surfing
        ActivityType.OUTDOOR_SIGHTSEEING -> R.string.activity_outdoor_sightseeing
        ActivityType.INDOOR_SIGHTSEEING -> R.string.activity_indoor_sightseeing
    }

    @StringRes
    fun labelResFor(tier: SuitabilityTier): Int = when (tier) {
        SuitabilityTier.IDEAL -> R.string.suitability_ideal
        SuitabilityTier.GOOD -> R.string.suitability_good
        SuitabilityTier.FAIR -> R.string.suitability_fair
        SuitabilityTier.POOR -> R.string.suitability_poor
    }

    @StringRes
    fun labelResFor(condition: WeatherCondition): Int = when (condition) {
        WeatherCondition.CLEAR -> R.string.weather_clear
        WeatherCondition.PARTLY_CLOUDY -> R.string.weather_partly_cloudy
        WeatherCondition.FOG -> R.string.weather_fog
        WeatherCondition.DRIZZLE -> R.string.weather_drizzle
        WeatherCondition.RAIN -> R.string.weather_rain
        WeatherCondition.SNOW -> R.string.weather_snow
        WeatherCondition.THUNDERSTORM -> R.string.weather_thunderstorm
    }

    @StringRes
    fun labelResFor(themeMode: ThemeMode): Int = when (themeMode) {
        ThemeMode.SYSTEM -> R.string.theme_mode_system
        ThemeMode.LIGHT -> R.string.theme_mode_light
        ThemeMode.DARK -> R.string.theme_mode_dark
    }

    @Composable
    fun accentColorFor(activityType: ActivityType): Color {
        val extended = LocalExtendedColors.current
        return when (activityType) {
            ActivityType.SKIING -> extended.skiing
            ActivityType.SURFING -> extended.surfing
            ActivityType.OUTDOOR_SIGHTSEEING -> extended.outdoor
            ActivityType.INDOOR_SIGHTSEEING -> extended.indoor
        }
    }

    @Composable
    fun tierColorFor(tier: SuitabilityTier): Color {
        val extended = LocalExtendedColors.current
        return when (tier) {
            SuitabilityTier.IDEAL -> extended.ideal
            SuitabilityTier.GOOD -> extended.good
            SuitabilityTier.FAIR -> extended.fair
            SuitabilityTier.POOR -> extended.poor
        }
    }
}
