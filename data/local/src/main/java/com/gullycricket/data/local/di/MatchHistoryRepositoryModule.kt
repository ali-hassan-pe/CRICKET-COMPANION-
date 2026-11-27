package com.gullycricket.data.local.di

import com.gullycricket.data.local.history.RoomMatchHistoryRepository
import com.gullycricket.domain.history.MatchHistoryCleaner
import com.gullycricket.domain.history.MatchHistoryReader
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Kept apart from the database module so UI tests can swap in a fake history. */
@Module
@InstallIn(SingletonComponent::class)
abstract class MatchHistoryRepositoryModule {

    @Binds
    abstract fun bindMatchHistoryReader(repository: RoomMatchHistoryRepository): MatchHistoryReader

    @Binds
    abstract fun bindMatchHistoryCleaner(
        repository: RoomMatchHistoryRepository
    ): MatchHistoryCleaner
}
