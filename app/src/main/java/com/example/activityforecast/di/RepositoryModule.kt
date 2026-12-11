package com.example.activityforecast.di

import com.example.activityforecast.data.local.ThemePreferenceStore
import com.example.activityforecast.data.local.ThemePreferences
import com.example.activityforecast.data.repository.ActivityForecastRepositoryImpl
import com.example.activityforecast.data.util.SystemTimeProvider
import com.example.activityforecast.data.util.TimeProvider
import com.example.activityforecast.domain.repository.ActivityForecastRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

// Binds concrete data-layer implementations to their domain and utility interfaces.
// Allows tests to swap implementations without changing domain or presentation code.
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindActivityForecastRepository(
        impl: ActivityForecastRepositoryImpl
    ): ActivityForecastRepository

    @Binds
    @Singleton
    abstract fun bindTimeProvider(
        impl: SystemTimeProvider
    ): TimeProvider

    @Binds
    @Singleton
    abstract fun bindThemePreferenceStore(
        impl: ThemePreferences
    ): ThemePreferenceStore
}
