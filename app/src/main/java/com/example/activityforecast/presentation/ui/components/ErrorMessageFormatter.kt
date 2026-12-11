package com.example.activityforecast.presentation.ui.components

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.example.activityforecast.R
import com.example.activityforecast.domain.model.AppError
import com.example.activityforecast.domain.validation.CitySearchValidationError
import com.example.activityforecast.domain.validation.CitySearchValidator

// Translates typed domain errors and input validation failures into localized UI strings.
// Reads copy from strings.xml so error phrasing stays consistent and ready for translation.
object ErrorMessageFormatter {

    fun titleFor(context: Context, error: AppError): String = when (error) {
        AppError.NoInternet -> context.getString(R.string.error_no_internet_title)
        AppError.Timeout -> context.getString(R.string.error_timeout_title)
        is AppError.ServerError -> context.getString(R.string.error_server_title)
        is AppError.Unknown -> context.getString(R.string.error_unknown_title)
    }

    fun messageFor(context: Context, error: AppError): String = when (error) {
        AppError.NoInternet -> context.getString(R.string.error_no_internet_message)
        AppError.Timeout -> context.getString(R.string.error_timeout_message)
        is AppError.ServerError -> {
            val code = error.code
            if (code != null) {
                context.getString(R.string.error_server_message_with_code, code)
            } else {
                context.getString(R.string.error_server_message)
            }
        }
        is AppError.Unknown ->
            error.detail?.takeIf { it.isNotBlank() } ?: context.getString(R.string.error_unknown_message)
    }

    fun validationMessageFor(context: Context, error: CitySearchValidationError): String = when (error) {
        CitySearchValidationError.TOO_SHORT ->
            context.getString(R.string.validation_too_short, CitySearchValidator.MIN_LETTER_COUNT)
        CitySearchValidationError.TOO_LONG ->
            context.getString(R.string.validation_too_long, CitySearchValidator.MAX_QUERY_LENGTH)
        CitySearchValidationError.CONTAINS_NUMBERS ->
            context.getString(R.string.validation_contains_numbers)
        CitySearchValidationError.INVALID_CHARACTERS ->
            context.getString(R.string.validation_invalid_characters)
        CitySearchValidationError.NO_LETTERS ->
            context.getString(R.string.validation_no_letters)
    }

    @Composable
    fun titleFor(error: AppError): String = titleFor(LocalContext.current, error)

    @Composable
    fun messageFor(error: AppError): String = messageFor(LocalContext.current, error)

    @Composable
    fun validationMessageFor(error: CitySearchValidationError): String =
        validationMessageFor(LocalContext.current, error)
}
