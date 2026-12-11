package com.example.activityforecast.domain.usecase

import com.example.activityforecast.domain.model.AppResult
import com.example.activityforecast.domain.model.City
import com.example.activityforecast.domain.repository.ActivityForecastRepository
import com.example.activityforecast.domain.validation.CitySearchValidationResult
import com.example.activityforecast.domain.validation.CitySearchValidator
import javax.inject.Inject

// Validates user search input and queries the repository for matching cities.
// Guards the API layer against blank, too-short, numeric, or malformed search queries.
class SearchCitiesUseCase @Inject constructor(
    private val repository: ActivityForecastRepository,
    private val validator: CitySearchValidator
) {
    suspend operator fun invoke(rawQuery: String): AppResult<List<City>> {
        return when (val validation = validator.validate(rawQuery)) {
            is CitySearchValidationResult.Valid -> repository.searchCities(validation.normalizedQuery)
            CitySearchValidationResult.Empty,
            is CitySearchValidationResult.Invalid -> AppResult.Success(emptyList())
        }
    }
}
