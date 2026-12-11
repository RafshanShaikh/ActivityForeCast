package com.example.activityforecast.di

import android.content.Context
import androidx.room.Room
import com.example.activityforecast.data.local.ActivityForecastDatabase
import com.example.activityforecast.data.local.dao.CityDao
import com.example.activityforecast.data.local.dao.ForecastDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

// Provides the singleton Room database instance and its DAOs via Hilt.
// Centralizes offline cache persistence setup in the dependency injection graph.
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private const val DATABASE_NAME = "activity_forecast.db"

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): ActivityForecastDatabase = Room.databaseBuilder(
        context,
        ActivityForecastDatabase::class.java,
        DATABASE_NAME
    ).fallbackToDestructiveMigration(dropAllTables = true).build()

    @Provides
    fun provideCityDao(database: ActivityForecastDatabase): CityDao = database.cityDao()

    @Provides
    fun provideForecastDao(database: ActivityForecastDatabase): ForecastDao = database.forecastDao()
}
