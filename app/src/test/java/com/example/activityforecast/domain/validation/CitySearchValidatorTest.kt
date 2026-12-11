package com.example.activityforecast.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Test

// Unit tests verifying city search validation guard clauses and edge cases.
class CitySearchValidatorTest {

    private val validator = CitySearchValidator()

    @Test
    fun `empty and whitespace-only inputs return Empty`() {
        // Arrange: Empty and blank whitespace query strings

        // Act & Assert: Validate empty strings return CitySearchValidationResult.Empty
        assertEquals(CitySearchValidationResult.Empty, validator.validate(""))
        assertEquals(CitySearchValidationResult.Empty, validator.validate("     "))
    }

    @Test
    fun `valid city names with punctuation, unicode, and extra spaces pass normalized`() {
        // Arrange & Act & Assert: Valid city names with punctuation and extra spaces return normalized Valid results
        assertEquals(CitySearchValidationResult.Valid("Lisbon"), validator.validate("Lisbon"))
        assertEquals(CitySearchValidationResult.Valid("San Francisco"), validator.validate("   San    Francisco   "))
        assertEquals(CitySearchValidationResult.Valid("Saint-Tropez"), validator.validate("Saint-Tropez"))
        assertEquals(CitySearchValidationResult.Valid("Coeur d'Alene"), validator.validate("Coeur d'Alene"))
        assertEquals(CitySearchValidationResult.Valid("St. Louis"), validator.validate("St. Louis"))
        assertEquals(CitySearchValidationResult.Valid("London, UK"), validator.validate("London, UK"))
        assertEquals(CitySearchValidationResult.Valid("Zürich"), validator.validate("Zürich"))
        assertEquals(CitySearchValidationResult.Valid("São Paulo"), validator.validate("São Paulo"))
        assertEquals(CitySearchValidationResult.Valid("東京"), validator.validate("東京"))
    }

    @Test
    fun `queries containing numbers fail with CONTAINS_NUMBERS`() {
        // Arrange & Act & Assert: Input strings containing numbers fail validation
        assertEquals(
            CitySearchValidationResult.Invalid(CitySearchValidationError.CONTAINS_NUMBERS),
            validator.validate("12345")
        )
        assertEquals(
            CitySearchValidationResult.Invalid(CitySearchValidationError.CONTAINS_NUMBERS),
            validator.validate("Paris123")
        )
        assertEquals(
            CitySearchValidationResult.Invalid(CitySearchValidationError.CONTAINS_NUMBERS),
            validator.validate("District 9")
        )
    }

    @Test
    fun `queries with special characters or emojis fail with INVALID_CHARACTERS`() {
        // Arrange & Act & Assert: Inputs containing special symbols or emojis fail validation
        assertEquals(
            CitySearchValidationResult.Invalid(CitySearchValidationError.INVALID_CHARACTERS),
            validator.validate("London@!")
        )
        assertEquals(
            CitySearchValidationResult.Invalid(CitySearchValidationError.INVALID_CHARACTERS),
            validator.validate("Berlin#$")
        )
        assertEquals(
            CitySearchValidationResult.Invalid(CitySearchValidationError.INVALID_CHARACTERS),
            validator.validate("Tokyo 🗼")
        )
        assertEquals(
            CitySearchValidationResult.Invalid(CitySearchValidationError.INVALID_CHARACTERS),
            validator.validate("Rome; DROP TABLE")
        )
    }

    @Test
    fun `punctuation-only input fails with NO_LETTERS`() {
        // Arrange & Act & Assert: Punctuation-only queries fail with NO_LETTERS
        assertEquals(
            CitySearchValidationResult.Invalid(CitySearchValidationError.NO_LETTERS),
            validator.validate("---")
        )
        assertEquals(
            CitySearchValidationResult.Invalid(CitySearchValidationError.NO_LETTERS),
            validator.validate(".., '")
        )
    }

    @Test
    fun `fewer than two letters fails with TOO_SHORT`() {
        // Arrange & Act & Assert: Queries with fewer than 2 letters fail with TOO_SHORT
        assertEquals(
            CitySearchValidationResult.Invalid(CitySearchValidationError.TOO_SHORT),
            validator.validate("L")
        )
        assertEquals(
            CitySearchValidationResult.Invalid(CitySearchValidationError.TOO_SHORT),
            validator.validate("A.")
        )
    }

    @Test
    fun `queries exceeding max length fail with TOO_LONG while exact boundary passes`() {
        // Arrange: Exact boundary query length and over-max length query string
        val exactMax = "a".repeat(CitySearchValidator.MAX_QUERY_LENGTH)
        val overMax = "a".repeat(CitySearchValidator.MAX_QUERY_LENGTH + 1)

        // Act & Assert: Exact max length passes, exceeding max length returns TOO_LONG error
        assertEquals(CitySearchValidationResult.Valid(exactMax), validator.validate(exactMax))
        assertEquals(
            CitySearchValidationResult.Invalid(CitySearchValidationError.TOO_LONG),
            validator.validate(overMax)
        )
    }
}
