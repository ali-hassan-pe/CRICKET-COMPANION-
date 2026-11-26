package com.gullycricket.data.local.di

import com.gullycricket.data.local.history.RoomCompletedMatchRepository
import com.gullycricket.domain.history.CompletedMatchReader
import com.gullycricket.domain.history.CompletedMatchRemover
import com.gullycricket.domain.history.CompletedMatchWriter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Kept apart from the database module so UI tests can swap in a fake history. */
@Module
@InstallIn(SingletonComponent::class)
abstract class CompletedMatchRepositoryModule {

    @Binds
    abstract fun bindCompletedMatchReader(
        repository: RoomCompletedMatchRepository
    ): CompletedMatchReader

    @Binds
    abstract fun bindCompletedMatchWriter(
        repository: RoomCompletedMatchRepository
    ): CompletedMatchWriter

    @Binds
    abstract fun bindCompletedMatchRemover(
        repository: RoomCompletedMatchRepository
    ): CompletedMatchRemover
}
