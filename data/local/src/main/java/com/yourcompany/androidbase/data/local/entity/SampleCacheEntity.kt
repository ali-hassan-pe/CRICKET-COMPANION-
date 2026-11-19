package com.yourcompany.androidbase.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Sample Room entity for local cache. Replace with your own entities.
 * See PROJECT_GUIDE.md for how to add entities and DAOs.
 */
@Entity(tableName = "sample_cache")
data class SampleCacheEntity(
    @PrimaryKey
    val id: String,
    val value: String,
    val updatedAt: Long = System.currentTimeMillis()
)
