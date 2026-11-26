package com.gullycricket.data.local.history

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface CompletedMatchDao {

    /** Adds the match, or replaces the row with the same id. */
    @Upsert
    suspend fun upsert(match: CompletedMatchEntity)

    @Query("SELECT * FROM completed_matches WHERE id = :id")
    suspend fun findById(id: String): CompletedMatchEntity?

    @Query("SELECT id FROM completed_matches ORDER BY finished_at DESC LIMIT 1")
    suspend fun findLatestId(): String?

    @Query("DELETE FROM completed_matches WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM completed_matches")
    suspend fun count(): Int
}
