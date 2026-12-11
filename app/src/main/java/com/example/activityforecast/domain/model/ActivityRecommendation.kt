package com.example.activityforecast.domain.model

// Holds the ranked suitability result for a single activity over a day or week.
// Includes the numeric score, tier label, best matching day, and weather rationale.
data class ActivityRecommendation(
    val activityType: ActivityType,
    val rank: Int,
    val score: Int,
    val suitability: SuitabilityTier,
    val bestDayDate: String?,
    val reason: String
)
