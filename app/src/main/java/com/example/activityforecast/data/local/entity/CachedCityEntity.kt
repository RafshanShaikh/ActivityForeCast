package com.example.activityforecast.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

// Room entity storing recently selected cities for quick offline access and history chips.
// Tracks lastAccessedEpochMillis so the most recently viewed cities appear first.
@Entity(tableName = "cached_cities")
data class CachedCityEntity(
    @PrimaryKey
    val id: Long,
    val name: String,
    val country: String,
    val countryCode: String,
    val admin1: String?,
    val latitude: Double,
    val longitude: Double,
    val elevation: Double,
    val timezone: String,
    val lastAccessedEpochMillis: Long
)
