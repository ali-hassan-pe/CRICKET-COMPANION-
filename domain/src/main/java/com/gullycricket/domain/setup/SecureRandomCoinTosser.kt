package com.gullycricket.domain.setup

import java.security.SecureRandom
import javax.inject.Inject

/**
 * Tosses a fair coin (SET-06).
 *
 * Each toss takes one fresh bit from [SecureRandom], the platform's cryptographic random number
 * generator. The operating system seeds it from its own entropy, never from the clock or from the
 * app's start-up state, so a toss cannot be predicted from earlier tosses and the same results
 * never repeat across app launches. One unbiased bit gives heads and tails exactly even odds.
 */
class SecureRandomCoinTosser @Inject constructor(private val random: SecureRandom) : CoinTosser {
    override fun toss(): CoinFace = if (random.nextBoolean()) CoinFace.HEADS else CoinFace.TAILS
}
