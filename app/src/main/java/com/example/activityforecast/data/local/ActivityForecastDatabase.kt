package com.example.activityforecast.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.activityforecast.data.local.dao.CityDao
import com.example.activityforecast.data.local.dao.ForecastDao
import com.example.activityforecast.data.local.entity.CachedCityEntity
import com.example.activityforecast.data.local.entity.CachedForecastEntity

// Main Room database housing cached cities and 7-day weather forecast snapshots.
// Provides offline persistence so users can revisit locations without an internet connection.
@Database(
    entities = [CachedCityEntity::class, CachedForecastEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ActivityForecastDatabase : RoomDatabase() {
    abstract fun cityDao(): CityDao
    abstract fun forecastDao(): ForecastDao
}
