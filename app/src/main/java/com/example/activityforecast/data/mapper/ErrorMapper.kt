package com.example.activityforecast.data.mapper

import com.example.activityforecast.domain.model.AppError
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject

// Converts low-level networking and serialization exceptions into typed domain errors.
// Ensures user-facing screens show clear, actionable recovery messages for every failure.
class ErrorMapper @Inject constructor() {
    fun map(throwable: Throwable): AppError = when (throwable) {
        is UnknownHostException,
        is ConnectException -> AppError.NoInternet
        is SocketTimeoutException -> AppError.Timeout
        is HttpException -> AppError.ServerError(throwable.code())
        is SerializationException -> AppError.Unknown("Unexpected response format from weather service.")
        is IOException -> AppError.NoInternet
        else -> AppError.Unknown(throwable.message)
    }
}
