package com.example.activityforecast.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.activityforecast.data.local.entity.CachedForecastEntity

// Room DAO for persisting and retrieving cached 7-day weather forecasts per city.
// Powers fast repeat loads, offline fallback, and bounded local cache pruning.
@Dao
interface ForecastDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertForecast(forecast: CachedForecastEntity)

    @Query("SELECT * FROM cached_forecasts WHERE cityId = :cityId LIMIT 1")
    suspend fun getForecastForCity(cityId: Long): CachedForecastEntity?

    // Keeps the local forecast cache bounded to the most recently fetched cities.
    @Query(
        """
        DELETE FROM cached_forecasts
        WHERE cityId NOT IN (
            SELECT cityId FROM cached_forecasts
            ORDER BY fetchedAtEpochMillis DESC
            LIMIT :maxEntries
        )
        """
    )
    suspend fun pruneOldForecasts(maxEntries: Int = 30)
}
