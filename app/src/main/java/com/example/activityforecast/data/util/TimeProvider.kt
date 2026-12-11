package com.example.activityforecast.data.util

import javax.inject.Inject

// Abstracts wall-clock timestamps so cache freshness logic stays deterministic in tests.
// Production builds use SystemTimeProvider while unit tests can supply mocked clocks.
interface TimeProvider {
    fun nowEpochMillis(): Long
}

// Default TimeProvider backed by System.currentTimeMillis for runtime cache checks.
// Injected into the repository via Hilt so callers never read system time directly.
class SystemTimeProvider @Inject constructor() : TimeProvider {
    override fun nowEpochMillis(): Long = System.currentTimeMillis()
}
