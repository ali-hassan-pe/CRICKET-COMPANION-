package com.gullycricket.data.local.di

import com.gullycricket.data.local.activematch.DataStoreActiveMatchRepository
import com.gullycricket.domain.match.ActiveMatchReader
import com.gullycricket.domain.match.ActiveMatchWriter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Kept apart from the storage module so UI tests can swap in a fake repository. */
@Module
@InstallIn(SingletonComponent::class)
abstract class ActiveMatchRepositoryModule {

    @Binds
    abstract fun bindActiveMatchReader(
        repository: DataStoreActiveMatchRepository
    ): ActiveMatchReader

    @Binds
    abstract fun bindActiveMatchWriter(
        repository: DataStoreActiveMatchRepository
    ): ActiveMatchWriter
}
