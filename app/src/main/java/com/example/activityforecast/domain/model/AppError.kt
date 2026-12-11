package com.example.activityforecast.domain.model

// Represents typed domain failures so UI layers can render clear recovery messages.
// Avoids leaking raw Retrofit, OkHttp, or Room exceptions into ViewModels.
sealed interface AppError {
    data object NoInternet : AppError
    data object Timeout : AppError
    data class ServerError(val code: Int? = null) : AppError
    data class Unknown(val detail: String? = null) : AppError
}

// Wraps repository and use-case outcomes with explicit success and typed error branches.
// Encourages exhaustive handling across domain and presentation layers.
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val error: AppError) : AppResult<Nothing>
}
