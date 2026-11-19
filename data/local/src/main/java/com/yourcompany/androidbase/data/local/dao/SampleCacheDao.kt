package com.yourcompany.androidbase.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.yourcompany.androidbase.data.local.entity.SampleCacheEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SampleCacheDao {

    @Query("SELECT * FROM sample_cache WHERE id = :id")
    fun getById(id: String): Flow<SampleCacheEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SampleCacheEntity)

    @Query("DELETE FROM sample_cache WHERE id = :id")
    suspend fun deleteById(id: String)
}
