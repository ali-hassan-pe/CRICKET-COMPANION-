package com.gullycricket.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.gullycricket.data.local.history.CompletedMatchDao
import com.gullycricket.data.local.history.CompletedMatchEntity
import com.gullycricket.data.local.history.MatchHistoryDao

/**
 * The app's Room database. Version 1 holds finished matches (Screen 3); Match History (Screen 4)
 * reads the same table. The unfinished match lives in DataStore instead.
 */
@Database(entities = [CompletedMatchEntity::class], version = 1, exportSchema = true)
abstract class CricketCompanionDatabase : RoomDatabase() {
    abstract fun completedMatchDao(): CompletedMatchDao

    /** Screen 4's list queries: new queries on the same table, so the schema is unchanged. */
    abstract fun matchHistoryDao(): MatchHistoryDao
}
