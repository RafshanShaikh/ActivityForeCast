package com.example.activityforecast.domain.scoring

import com.example.activityforecast.domain.model.ActivityRecommendation
import com.example.activityforecast.domain.model.ActivityType
import com.example.activityforecast.domain.model.City
import com.example.activityforecast.domain.model.DailyWeather
import com.example.activityforecast.domain.model.DayActivityRanking
import com.example.activityforecast.domain.model.ForecastRecommendation
import com.example.activityforecast.domain.model.SuitabilityTier
import com.example.activityforecast.domain.model.WeatherCondition
import com.example.activityforecast.domain.model.WeatherForecast
import javax.inject.Inject
import kotlin.math.roundToInt

// Pure domain scoring engine that evaluates 7-day weather forecasts and ranks travel activities.
// Computes scores from 0 to 100 for Skiing, Surfing, Outdoor Sightseeing, and Indoor Sightseeing.
class ActivityScorer @Inject constructor() {

    // Builds complete 7-day forecast recommendations containing daily and overall activity rankings
    fun buildRecommendation(forecast: WeatherForecast): ForecastRecommendation {
        // Compute activity rankings for each day in the 7-day forecast window
        val dailyRankings = forecast.days.map { day ->
            DayActivityRanking(
                day = day,
                rankings = rankDay(forecast.city, day)
            )
        }

        // Aggregate daily rankings into a single 7-day overall activity recommendation
        val overallRankings = aggregateOverallRankings(forecast.city, dailyRankings)

        return ForecastRecommendation(
            city = forecast.city,
            overallRankings = overallRankings,
            dailyRankings = dailyRankings,
            fetchedAtEpochMillis = forecast.fetchedAtEpochMillis,
            dataSource = forecast.dataSource,
            isStaleFallback = forecast.isStaleFallback
        )
    }

    // Ranks all four activities for a single day based on weather metrics and city geography
    fun rankDay(city: City, day: DailyWeather): List<ActivityRecommendation> {
        val rawScores = listOf(
            scoreSkiing(city, day),
            scoreSurfing(city, day),
            scoreOutdoorSightseeing(day),
            scoreIndoorSightseeing(day)
        )
        return assignRanks(rawScores)
    }

    // Aggregates 7 daily rankings into an overall weekly recommendation.
    // Blends weekly average score (65% weight) with peak day score (35% weight) so prime windows stand out.
    private fun aggregateOverallRankings(
        city: City,
        dailyRankings: List<DayActivityRanking>
    ): List<ActivityRecommendation> {
        if (dailyRankings.isEmpty()) return emptyList()

        val aggregated = ActivityType.entries.map { activityType ->
            val dailyEntries = dailyRankings.mapNotNull { dayRanking ->
                dayRanking.rankings.firstOrNull { it.activityType == activityType }
                    ?.let { dayRanking.day to it }
            }

            // Blend 65% weekly average with 35% best single day score
            val averageScore = dailyEntries.map { it.second.score }.average()
            val bestEntry = dailyEntries.maxBy { it.second.score }
            val blendedScore = (averageScore * 0.65 + bestEntry.second.score * 0.35)
                .roundToInt()
                .coerceIn(0, 100)

            ActivityRecommendation(
                activityType = activityType,
                rank = 0,
                score = blendedScore,
                suitability = SuitabilityTier.fromScore(blendedScore),
                bestDayDate = bestEntry.first.date,
                reason = buildWeeklySummaryReason(
                    city = city,
                    activityType = activityType,
                    bestDay = bestEntry.first,
                    score = blendedScore
                )
            )
        }

        return assignRanks(aggregated)
    }

    // Assigns ranks 1 through 4 sorted by score descending, breaking ties deterministically by activity order
    private fun assignRanks(items: List<ActivityRecommendation>): List<ActivityRecommendation> {
        return items
            .sortedWith(compareByDescending<ActivityRecommendation> { it.score }.thenBy { it.activityType.ordinal })
            .mapIndexed { index, item -> item.copy(rank = index + 1) }
    }

    // Business logic scoring formula for Skiing (0 to 100):
    // Evaluates freezing temperatures, fresh snowfall, alpine elevation, rain penalties, and gales.
    private fun scoreSkiing(city: City, day: DailyWeather): ActivityRecommendation {
        var score = 10

        // Cold temperatures preserve snowpack and indicate viable ski conditions
        score += when {
            day.tempMaxC <= 0.0 -> 35
            day.tempMaxC <= 4.0 -> 22
            day.tempMaxC <= 8.0 -> 6
            day.tempMaxC > 12.0 -> -25
            else -> -8
        }

        // Fresh snowfall is the strongest positive signal for skiing
        score += when {
            day.snowfallSumCm >= 10.0 -> 35
            day.snowfallSumCm >= 2.0 -> 25
            day.snowfallSumCm > 0.0 -> 15
            day.tempMinC <= -2.0 && city.elevation >= 800.0 -> 12
            else -> 0
        }

        // Higher mountainous elevations increase the likelihood of open ski slopes
        score += when {
            city.elevation >= 1200.0 -> 15
            city.elevation >= 600.0 -> 8
            else -> 0
        }

        if (day.precipitationSumMm >= 5.0 && day.snowfallSumCm == 0.0) score -= 25
        if (day.windGustsMaxKmh >= 65.0) score -= 20
        else if (day.windGustsMaxKmh >= 45.0) score -= 8
        if (day.condition == WeatherCondition.THUNDERSTORM) score -= 30

        val clamped = score.coerceIn(0, 100)
        val reason = when {
            day.snowfallSumCm >= 2.0 && day.tempMaxC <= 4.0 ->
                "Fresh snowfall (${formatDecimal(day.snowfallSumCm)} cm) with crisp winter highs of ${day.tempMaxC.roundToInt()}°C."
            day.tempMaxC <= 2.0 && city.elevation >= 800.0 ->
                "Sub-zero alpine air at ${city.elevation.roundToInt()} m helps preserve snow cover."
            day.tempMaxC > 12.0 ->
                "Temperatures up to ${day.tempMaxC.roundToInt()}°C are too warm for skiing."
            day.windGustsMaxKmh >= 65.0 ->
                "High wind gusts (${day.windGustsMaxKmh.roundToInt()} km/h) may restrict slopes."
            else ->
                "Limited snow expected with highs near ${day.tempMaxC.roundToInt()}°C."
        }

        return ActivityRecommendation(
            activityType = ActivityType.SKIING,
            rank = 0,
            score = clamped,
            suitability = SuitabilityTier.fromScore(clamped),
            bestDayDate = day.date,
            reason = reason
        )
    }

    private fun scoreSurfing(city: City, day: DailyWeather): ActivityRecommendation {
        var score = 25

        // Forecast API lacks ocean swell data, so low elevation acts as a coastal proxy.
        score += when {
            city.elevation <= 80.0 -> 20
            city.elevation <= 250.0 -> 5
            city.elevation > 400.0 -> -35
            else -> -12
        }

        score += when {
            day.tempMaxC in 18.0..30.0 -> 25
            day.tempMaxC in 13.0..34.0 -> 14
            day.tempMaxC < 8.0 -> -20
            else -> 0
        }

        // Moderate breezes support wind-driven waves, while gales create hazardous chop.
        score += when {
            day.windSpeedMaxKmh in 12.0..32.0 -> 22
            day.windSpeedMaxKmh in 8.0..40.0 -> 12
            day.windSpeedMaxKmh < 8.0 -> -5
            day.windSpeedMaxKmh > 45.0 || day.windGustsMaxKmh > 60.0 -> -25
            else -> 0
        }

        if (day.condition == WeatherCondition.THUNDERSTORM) score -= 45
        if (day.precipitationSumMm >= 15.0) score -= 15
        if (day.sunshineHours >= 5.0) score += 8

        val clamped = score.coerceIn(0, 100)
        val reason = when {
            day.condition == WeatherCondition.THUNDERSTORM ->
                "Thunderstorms make water activities unsafe."
            city.elevation > 400.0 ->
                "High inland elevation (${city.elevation.roundToInt()} m) suggests no nearby surf coast."
            day.windSpeedMaxKmh > 45.0 || day.windGustsMaxKmh > 60.0 ->
                "Strong winds (${day.windSpeedMaxKmh.roundToInt()} km/h) may create rough, blown-out surf."
            day.tempMaxC in 16.0..32.0 && day.windSpeedMaxKmh in 12.0..35.0 ->
                "Warm ${day.tempMaxC.roundToInt()}°C weather with steady ${day.windSpeedMaxKmh.roundToInt()} km/h breezes."
            day.tempMaxC < 10.0 ->
                "Chilly ${day.tempMaxC.roundToInt()}°C temperatures require heavy wetsuit gear."
            else ->
                "Light winds (${day.windSpeedMaxKmh.roundToInt()} km/h) and ${day.tempMaxC.roundToInt()}°C highs offer modest surf potential."
        }

        return ActivityRecommendation(
            activityType = ActivityType.SURFING,
            rank = 0,
            score = clamped,
            suitability = SuitabilityTier.fromScore(clamped),
            bestDayDate = day.date,
            reason = reason
        )
    }

    private fun scoreOutdoorSightseeing(day: DailyWeather): ActivityRecommendation {
        var score = 50

        score += when {
            day.tempMaxC in 14.0..27.0 -> 25
            day.tempMaxC in 8.0..32.0 -> 12
            day.tempMaxC < 0.0 || day.tempMaxC > 37.0 -> -25
            else -> -10
        }

        score += when {
            day.sunshineHours >= 7.0 -> 18
            day.sunshineHours >= 4.0 -> 10
            day.sunshineHours < 1.5 -> -8
            else -> 0
        }

        score += when {
            day.precipitationSumMm >= 15.0 -> -35
            day.precipitationSumMm >= 4.0 -> -22
            day.precipitationSumMm >= 0.5 -> -10
            else -> 5
        }

        if (day.precipitationProbabilityMax >= 70) score -= 10
        if (day.condition == WeatherCondition.THUNDERSTORM) score -= 35
        if (day.windSpeedMaxKmh >= 40.0) score -= 15
        else if (day.windSpeedMaxKmh >= 28.0) score -= 6

        val clamped = score.coerceIn(0, 100)
        val reason = when {
            day.condition == WeatherCondition.THUNDERSTORM ->
                "Thunderstorms and rain make walking tours unpleasant."
            day.precipitationSumMm >= 5.0 ->
                "Rain expected (${formatDecimal(day.precipitationSumMm)} mm) may interrupt outdoor plans."
            day.tempMaxC in 14.0..27.0 && day.precipitationSumMm < 1.0 && day.sunshineHours >= 5.0 ->
                "Pleasant ${day.tempMaxC.roundToInt()}°C temperatures, dry skies, and ${formatDecimal(day.sunshineHours)}h of sun."
            day.tempMaxC > 34.0 ->
                "High heat (${day.tempMaxC.roundToInt()}°C) makes midday outdoor exploring tiring."
            day.tempMaxC < 4.0 ->
                "Cold ${day.tempMaxC.roundToInt()}°C highs call for warm layers outdoors."
            else ->
                "${day.condition.label} skies around ${day.tempMaxC.roundToInt()}°C with manageable wind."
        }

        return ActivityRecommendation(
            activityType = ActivityType.OUTDOOR_SIGHTSEEING,
            rank = 0,
            score = clamped,
            suitability = SuitabilityTier.fromScore(clamped),
            bestDayDate = day.date,
            reason = reason
        )
    }

    private fun scoreIndoorSightseeing(day: DailyWeather): ActivityRecommendation {
        // Museums, galleries, and cafes stay reliably enjoyable regardless of weather.
        var score = 54

        // Avoid double-counting snowfall as rain since Open-Meteo precipitation includes snowmelt.
        val isRainDominant = day.snowfallSumCm < 2.0
        score += when {
            day.condition == WeatherCondition.THUNDERSTORM -> 34
            isRainDominant && day.precipitationSumMm >= 12.0 -> 28
            isRainDominant && day.precipitationSumMm >= 3.0 -> 18
            isRainDominant && day.precipitationSumMm >= 0.5 -> 8
            day.snowfallSumCm >= 15.0 -> 14
            day.snowfallSumCm >= 5.0 -> 8
            else -> 0
        }

        score += when {
            day.tempMaxC < 4.0 || day.tempMaxC > 34.0 -> 16
            day.tempMaxC < 10.0 || day.tempMaxC > 30.0 -> 8
            else -> 0
        }

        if (day.sunshineHours < 2.0) score += 8
        if (day.windSpeedMaxKmh >= 35.0) score += 8

        // Nudge slightly lower on pristine sunny days so outdoor activities naturally top the list.
        if (day.precipitationSumMm < 0.5 && day.tempMaxC in 16.0..27.0 && day.sunshineHours >= 7.0) {
            score -= 8
        }

        val clamped = score.coerceIn(0, 100)
        val reason = when {
            day.condition == WeatherCondition.THUNDERSTORM ->
                "Stormy weather makes museums, galleries, and indoor spots the smartest choice."
            day.precipitationSumMm >= 4.0 ->
                "Rainy conditions (${formatDecimal(day.precipitationSumMm)} mm) favor sheltered indoor venues."
            day.tempMaxC < 4.0 ->
                "Freezing outdoor temperatures make cozy indoor sightseeing inviting."
            day.tempMaxC > 34.0 ->
                "Air-conditioned indoor attractions offer relief from ${day.tempMaxC.roundToInt()}°C heat."
            clamped <= 52 ->
                "Always a reliable option, though crisp sunny weather favors exploring outside."
            else ->
                "Great fallback for museums, cafes, and local cultural landmarks."
        }

        return ActivityRecommendation(
            activityType = ActivityType.INDOOR_SIGHTSEEING,
            rank = 0,
            score = clamped,
            suitability = SuitabilityTier.fromScore(clamped),
            bestDayDate = day.date,
            reason = reason
        )
    }

    private fun buildWeeklySummaryReason(
        city: City,
        activityType: ActivityType,
        bestDay: DailyWeather,
        score: Int
    ): String = when (activityType) {
        ActivityType.SKIING -> when {
            score >= 70 -> "Strong winter conditions with peak snowfall/cold around ${bestDay.tempMaxC.roundToInt()}°C."
            score >= 45 -> "Moderate cold spells possible, though snow coverage may be limited."
            else -> "Forecast looks too mild or dry this week for skiing."
        }
        ActivityType.SURFING -> when {
            city.elevation > 400.0 -> "Inland elevation (${city.elevation.roundToInt()} m) limits coastal surf suitability."
            score >= 70 -> "Warm temperatures and favorable winds point to promising surf windows."
            score >= 45 -> "Fair wind and temperature windows on select days this week."
            else -> "Cool temperatures, storms, or unfavorable winds reduce surf appeal."
        }
        ActivityType.OUTDOOR_SIGHTSEEING -> when {
            score >= 75 -> "Mostly comfortable, bright conditions across the week for walking and landmarks."
            score >= 55 -> "Several pleasant windows for outdoor sightseeing between shifting skies."
            else -> "Rain, wind, or temperature extremes may limit comfortable outdoor touring."
        }
        ActivityType.INDOOR_SIGHTSEEING -> when {
            score >= 75 -> "Wet, stormy, or extreme weather this week makes indoor attractions the top pick."
            score >= 58 -> "Mixed weather across the week pairs well with museums and indoor spots."
            else -> "Solid backup option, though outdoor weather is especially inviting this week."
        }
    }

    private fun formatDecimal(value: Double): String = "%.1f".format(value)
}
