package com.gullycricket.data.local.di

import android.content.Context
import androidx.room.Room
import com.gullycricket.data.local.database.CricketCompanionDatabase
import com.gullycricket.data.local.history.CompletedMatchDao
import com.gullycricket.data.local.history.MatchHistoryDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object HistoryDatabaseModule {

    private const val DATABASE_FILE = "cricket_companion.db"

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CricketCompanionDatabase =
        Room.databaseBuilder(context, CricketCompanionDatabase::class.java, DATABASE_FILE).build()

    @Provides
    fun provideCompletedMatchDao(database: CricketCompanionDatabase): CompletedMatchDao =
        database.completedMatchDao()

    @Provides
    fun provideMatchHistoryDao(database: CricketCompanionDatabase): MatchHistoryDao =
        database.matchHistoryDao()
}
