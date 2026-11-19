package com.yourcompany.androidbase.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.yourcompany.androidbase.data.local.dao.SampleCacheDao
import com.yourcompany.androidbase.data.local.entity.SampleCacheEntity

@Database(
    entities = [SampleCacheEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sampleCacheDao(): SampleCacheDao
}
