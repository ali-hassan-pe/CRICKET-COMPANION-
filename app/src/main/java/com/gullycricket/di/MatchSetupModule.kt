package com.gullycricket.di

import com.gullycricket.domain.match.MatchIdGenerator
import com.gullycricket.domain.match.UuidMatchIdGenerator
import com.gullycricket.domain.setup.CoinTosser
import com.gullycricket.domain.setup.SecureRandomCoinTosser
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.security.SecureRandom
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class MatchSetupModule {

    @Binds
    abstract fun bindCoinTosser(coinTosser: SecureRandomCoinTosser): CoinTosser

    @Binds
    abstract fun bindMatchIdGenerator(generator: UuidMatchIdGenerator): MatchIdGenerator

    companion object {
        /**
         * The toss's randomness: the platform's cryptographic generator, seeded by the operating
         * system. One instance for the whole app; it is thread-safe.
         */
        @Provides
        @Singleton
        fun provideSecureRandom(): SecureRandom = SecureRandom()
    }
}
