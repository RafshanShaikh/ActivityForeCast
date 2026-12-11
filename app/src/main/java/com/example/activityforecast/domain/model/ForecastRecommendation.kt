package com.example.activityforecast.domain.model

// Bundles the 7-day overall activity ranking together with each individual day's ranking.
// Acts as the primary domain output consumed by the presentation layer.
data class ForecastRecommendation(
    val city: City,
    val overallRankings: List<ActivityRecommendation>,
    val dailyRankings: List<DayActivityRanking>,
    val fetchedAtEpochMillis: Long,
    val dataSource: DataSource,
    val isStaleFallback: Boolean
)

// Pairs one day's weather conditions with that day's ranked list of activities.
// Allows users to tap any day in the 7-day strip and inspect tailored scores.
data class DayActivityRanking(
    val day: DailyWeather,
    val rankings: List<ActivityRecommendation>
)
