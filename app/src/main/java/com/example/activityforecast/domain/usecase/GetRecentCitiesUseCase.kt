package com.example.activityforecast.domain.usecase

import com.example.activityforecast.domain.model.City
import com.example.activityforecast.domain.repository.ActivityForecastRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

// Exposes a reactive stream of recently viewed cities stored in the offline cache.
// Lets users jump back to previously checked locations with a single tap.
class GetRecentCitiesUseCase @Inject constructor(
    private val repository: ActivityForecastRepository
) {
    operator fun invoke(): Flow<List<City>> = repository.observeRecentCities()
}
