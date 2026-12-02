package com.gullycricket.di

import com.gullycricket.domain.match.MatchIdGenerator
import com.gullycricket.domain.match.UuidMatchIdGenerator
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class MatchSetupModule {

    @Binds
    abstract fun bindMatchIdGenerator(generator: UuidMatchIdGenerator): MatchIdGenerator
}
