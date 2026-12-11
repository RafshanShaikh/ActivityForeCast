package com.example.activityforecast.domain.validation

import javax.inject.Inject

// Enumerates specific validation failures for the city search input field.
// Allows the UI to display tailored, user-friendly guidance without hardcoded domain strings.
enum class CitySearchValidationError {
    TOO_SHORT,
    TOO_LONG,
    CONTAINS_NUMBERS,
    INVALID_CHARACTERS,
    NO_LETTERS
}

// Represents the outcome of validating raw user text typed into the city search field.
// Carries a whitespace-normalized query when valid so downstream API calls stay clean.
sealed interface CitySearchValidationResult {
    data object Empty : CitySearchValidationResult
    data class Valid(val normalizedQuery: String) : CitySearchValidationResult
    data class Invalid(val error: CitySearchValidationError) : CitySearchValidationResult
}

// Validates user input entered into the city search field before making any geocoding API calls.
// Ensures queries contain valid Unicode letters and punctuation while blocking digits and invalid symbols.
class CitySearchValidator @Inject constructor() {

    // Validates raw input text and returns a validation result (Empty, Invalid with error enum, or Valid with clean query)
    fun validate(rawQuery: String): CitySearchValidationResult {
        // Block excessively long input strings immediately
        if (rawQuery.length > MAX_QUERY_LENGTH) {
            return CitySearchValidationResult.Invalid(CitySearchValidationError.TOO_LONG)
        }

        // Trim outer whitespace and collapse multiple internal spaces into a single space
        val normalized = rawQuery.trim().replace(MULTIPLE_SPACES_REGEX, " ")
        if (normalized.isEmpty()) {
            return CitySearchValidationResult.Empty
        }

        // Check character constraints using guard clauses
        val letterCount = normalized.count { it.isLetter() }
        return when {
            normalized.any { it.isDigit() } -> CitySearchValidationResult.Invalid(CitySearchValidationError.CONTAINS_NUMBERS)
            !ALLOWED_CITY_PATTERN.matches(normalized) -> CitySearchValidationResult.Invalid(CitySearchValidationError.INVALID_CHARACTERS)
            letterCount == 0 -> CitySearchValidationResult.Invalid(CitySearchValidationError.NO_LETTERS)
            letterCount < MIN_LETTER_COUNT -> CitySearchValidationResult.Invalid(CitySearchValidationError.TOO_SHORT)
            else -> CitySearchValidationResult.Valid(normalized)
        }
    }

    companion object {
        const val MIN_LETTER_COUNT = 2
        const val MAX_QUERY_LENGTH = 60

        // Permits Unicode letters, spaces, hyphens, apostrophes, periods, and commas (e.g. "St. Louis, US").
        private val ALLOWED_CITY_PATTERN = Regex("^[\\p{L}\\s\\-'’.,]+$")
        private val MULTIPLE_SPACES_REGEX = Regex("\\s+")
    }
}
