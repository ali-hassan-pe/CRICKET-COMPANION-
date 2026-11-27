package com.gullycricket.di

import com.gullycricket.data.local.di.MatchHistoryRepositoryModule
import com.gullycricket.domain.history.MatchHistoryCleaner
import com.gullycricket.domain.history.MatchHistoryReader
import com.gullycricket.testing.FakeCompletedMatchRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn

/**
 * The history list in instrumented tests reads the same in-memory history the Summary saves to,
 * so a match finished in a test shows up in its list at once.
 */
@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [MatchHistoryRepositoryModule::class]
)
object FakeMatchHistoryRepositoryModule {

    @Provides
    fun provideMatchHistoryReader(fake: FakeCompletedMatchRepository): MatchHistoryReader = fake

    @Provides
    fun provideMatchHistoryCleaner(fake: FakeCompletedMatchRepository): MatchHistoryCleaner = fake
}
