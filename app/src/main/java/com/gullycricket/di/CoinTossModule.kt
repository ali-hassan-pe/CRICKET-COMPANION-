package com.gullycricket.di

import com.gullycricket.domain.setup.CoinTosser
import com.gullycricket.domain.setup.SecureRandomCoinTosser
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.security.SecureRandom
import javax.inject.Singleton

/**
 * The toss (SET-06), in a module of its own so a test can swap in a coin it controls without
 * replacing anything else. The real app must keep the cryptographic generator: CoinTosserBindingTest.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class CoinTossModule {

    @Binds
    abstract fun bindCoinTosser(coinTosser: SecureRandomCoinTosser): CoinTosser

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
