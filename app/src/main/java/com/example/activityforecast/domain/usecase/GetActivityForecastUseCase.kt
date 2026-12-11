package com.example.activityforecast.domain.usecase

import com.example.activityforecast.domain.model.AppResult
import com.example.activityforecast.domain.model.City
import com.example.activityforecast.domain.model.ForecastRecommendation
import com.example.activityforecast.domain.repository.ActivityForecastRepository
import com.example.activityforecast.domain.scoring.ActivityScorer
import javax.inject.Inject

// Fetches a 7-day weather forecast for a city and produces ranked activity recommendations.
// Also records the selected city in local history for quick offline access later.
class GetActivityForecastUseCase @Inject constructor(
    private val repository: ActivityForecastRepository,
    private val activityScorer: ActivityScorer
) {
    suspend operator fun invoke(
        city: City,
        forceRefresh: Boolean = false
    ): AppResult<ForecastRecommendation> {
        // Persist city selection so it appears in recent chips even if offline later.
        repository.saveRecentCity(city)

        return when (val result = repository.getSevenDayForecast(city, forceRefresh)) {
            is AppResult.Success -> {
                val recommendation = activityScorer.buildRecommendation(result.data)
                AppResult.Success(recommendation)
            }
            is AppResult.Error -> result
        }
    }
}
