package com.gullycricket.domain.setup

import java.security.SecureRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * SET-06: the toss is fair. Tests stay deterministic (guidelines §7.2): they use scripted bits,
 * or a SecureRandom started from a fixed seed, never live randomness.
 */
class SecureRandomCoinTosserTest {

    @Test
    fun `every toss takes one fresh bit, true is heads and false is tails`() {
        val tosser = SecureRandomCoinTosser(ScriptedSecureRandom(true, false, false, true, true))

        val faces = List(5) { tosser.toss() }

        assertEquals(
            listOf(CoinFace.HEADS, CoinFace.TAILS, CoinFace.TAILS, CoinFace.HEADS, CoinFace.HEADS),
            faces
        )
    }

    @Test
    fun `over many tosses heads and tails come up equally often`() {
        val faces = tossMany()

        val headsShare = faces.count { it == CoinFace.HEADS }.toDouble() / faces.size

        assertTrue("heads came up ${percent(headsShare)}", headsShare in EVEN_SPLIT)
    }

    @Test
    fun `each toss is independent of the one before`() {
        val faces = tossMany()

        val changes = faces.zipWithNext().count { (previous, next) -> previous != next }
        val changeShare = changes.toDouble() / (faces.size - 1)

        // A pattern such as "Team 1, then Team 2, then Team 1" would push this far from 50%.
        assertTrue(
            "the result changed ${percent(changeShare)} of the time",
            changeShare in EVEN_SPLIT
        )
    }

    @Test
    fun `every run of three tosses is equally likely`() {
        val faces = tossMany()

        val runs = faces.windowed(size = 3).groupingBy { it }.eachCount()
        val expected = (faces.size - 2) / PATTERNS_OF_THREE.toDouble()
        val chiSquare = runs.values.sumOf { count -> (count - expected).let { it * it / expected } }

        assertEquals("some runs of three never came up", PATTERNS_OF_THREE, runs.size)
        assertTrue("runs of three are uneven (chi-square $chiSquare)", chiSquare < CHI_SQUARE_LIMIT)
    }

    @Test
    fun `streaks stay as short as a fair coin makes them`() {
        val faces = tossMany()

        var longest = 1
        var current = 1
        faces.zipWithNext().forEach { (previous, next) ->
            current = if (previous == next) current + 1 else 1
            longest = maxOf(longest, current)
        }

        // A fair coin's longest streak in 100,000 tosses is about 17.
        assertTrue("longest streak was $longest", longest in FAIR_LONGEST_STREAK)
    }

    private fun tossMany(): List<CoinFace> {
        // SHA1PRNG started from a fixed seed repeats exactly, so this test never flakes.
        val seeded = SecureRandom.getInstance(SEEDED_ALGORITHM).apply { setSeed(SEED) }
        val tosser = SecureRandomCoinTosser(seeded)
        return List(TOSSES) { tosser.toss() }
    }

    private fun percent(share: Double) = "%.2f%%".format(share * PERCENT)

    /** Hands out the given bits in order. */
    private class ScriptedSecureRandom(vararg bits: Boolean) : SecureRandom() {
        private val remaining = ArrayDeque(bits.toList())

        override fun nextBoolean(): Boolean = remaining.removeFirst()
    }

    private companion object {
        const val TOSSES = 100_000
        const val SEEDED_ALGORITHM = "SHA1PRNG"
        const val SEED = 20_261_124L
        const val PERCENT = 100

        /** ±1% around 50%: over six standard deviations for 100,000 tosses. */
        val EVEN_SPLIT = 0.49..0.51

        /** Heads/tails patterns three tosses long: 2 × 2 × 2. */
        const val PATTERNS_OF_THREE = 8

        /** Chi-square for 7 degrees of freedom at the 0.1% level. */
        const val CHI_SQUARE_LIMIT = 24.32

        val FAIR_LONGEST_STREAK = 10..30
    }
}
