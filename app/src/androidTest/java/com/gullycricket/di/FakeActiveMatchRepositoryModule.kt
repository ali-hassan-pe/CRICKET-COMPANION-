package com.gullycricket.di

import com.gullycricket.data.local.di.ActiveMatchRepositoryModule
import com.gullycricket.domain.match.ActiveMatchReader
import com.gullycricket.domain.match.ActiveMatchWriter
import com.gullycricket.testing.FakeActiveMatchRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

/** Instrumented tests use an in-memory repository, so every test starts with no saved match. */
@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [ActiveMatchRepositoryModule::class]
)
object FakeActiveMatchRepositoryModule {

    @Provides
    @Singleton
    fun provideFakeRepository(): FakeActiveMatchRepository = FakeActiveMatchRepository()

    @Provides
    fun provideActiveMatchReader(fake: FakeActiveMatchRepository): ActiveMatchReader = fake

    @Provides
    fun provideActiveMatchWriter(fake: FakeActiveMatchRepository): ActiveMatchWriter = fake
}
