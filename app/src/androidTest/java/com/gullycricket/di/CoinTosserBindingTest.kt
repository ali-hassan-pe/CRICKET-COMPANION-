package com.gullycricket.di

import com.gullycricket.domain.setup.CoinTosser
import com.gullycricket.domain.setup.SecureRandomCoinTosser
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** The real app must toss with the cryptographic generator, never a weaker one (SET-06). */
@HiltAndroidTest
class CoinTosserBindingTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var coinTosser: CoinTosser

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    @Test
    fun theAppTossesWithTheSecureRandomGenerator() {
        assertTrue(
            "The app's coin tosser is ${coinTosser::class.simpleName}",
            coinTosser is SecureRandomCoinTosser
        )
    }
}
