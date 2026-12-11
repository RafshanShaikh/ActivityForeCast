package com.example.activityforecast.domain.model

// Enumerates the four core travel activities ranked by the recommendation engine.
// Each activity carries a clean display label used across screens and summaries.
enum class ActivityType(val displayName: String) {
    SKIING("Skiing"),
    SURFING("Surfing"),
    OUTDOOR_SIGHTSEEING("Outdoor Sightseeing"),
    INDOOR_SIGHTSEEING("Indoor Sightseeing")
}

// Categorizes a numeric 0-100 suitability score into a quick visual badge tier.
// Keeps score thresholds consistent between the domain scorer and Compose UI.
enum class SuitabilityTier(val label: String) {
    IDEAL("Ideal"),
    GOOD("Good"),
    FAIR("Fair"),
    POOR("Poor");

    companion object {
        fun fromScore(score: Int): SuitabilityTier = when {
            score >= 78 -> IDEAL
            score >= 58 -> GOOD
            score >= 38 -> FAIR
            else -> POOR
        }
    }
}
