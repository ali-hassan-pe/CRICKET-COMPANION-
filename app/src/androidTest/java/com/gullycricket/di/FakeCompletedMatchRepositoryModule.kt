package com.gullycricket.di

import com.gullycricket.data.local.di.CompletedMatchRepositoryModule
import com.gullycricket.domain.history.CompletedMatchReader
import com.gullycricket.domain.history.CompletedMatchRemover
import com.gullycricket.domain.history.CompletedMatchWriter
import com.gullycricket.testing.FakeCompletedMatchRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

/** Instrumented tests use an in-memory history, so every test starts with no finished matches. */
@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [CompletedMatchRepositoryModule::class]
)
object FakeCompletedMatchRepositoryModule {

    @Provides
    @Singleton
    fun provideFakeHistory(): FakeCompletedMatchRepository = FakeCompletedMatchRepository()

    @Provides
    fun provideCompletedMatchReader(fake: FakeCompletedMatchRepository): CompletedMatchReader = fake

    @Provides
    fun provideCompletedMatchWriter(fake: FakeCompletedMatchRepository): CompletedMatchWriter = fake

    @Provides
    fun provideCompletedMatchRemover(fake: FakeCompletedMatchRepository): CompletedMatchRemover =
        fake
}
