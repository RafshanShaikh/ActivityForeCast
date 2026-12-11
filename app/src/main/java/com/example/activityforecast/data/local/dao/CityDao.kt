package com.example.activityforecast.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.activityforecast.data.local.entity.CachedCityEntity
import kotlinx.coroutines.flow.Flow

// Room DAO for reading and updating the user's recently viewed cities cache.
// Supports offline city lookup when the device cannot reach the Geocoding API.
@Dao
interface CityDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCity(city: CachedCityEntity)

    @Query("SELECT * FROM cached_cities ORDER BY lastAccessedEpochMillis DESC LIMIT :limit")
    fun observeRecentCities(limit: Int = 8): Flow<List<CachedCityEntity>>

    @Query("SELECT * FROM cached_cities WHERE name LIKE '%' || :query || '%' ORDER BY lastAccessedEpochMillis DESC LIMIT 8")
    suspend fun searchCachedCities(query: String): List<CachedCityEntity>
}
