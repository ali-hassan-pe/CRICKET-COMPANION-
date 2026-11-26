package com.gullycricket.domain.scoring

/** A batter's runs per 100 balls, as the scorecard shows it. */
object StrikeRate {

    private const val PER_BALLS = 100
    private const val TENTHS = 10

    /**
     * runs × 100 ÷ balls, in tenths and rounded half up, so it needs no floating point: 28 runs
     * off 11 balls is 2545, shown as 254.5. Null when the batter hasn't faced a ball.
     */
    fun tenths(runs: Int, balls: Int): Int? {
        if (balls <= 0) return null
        val scaled = runs * PER_BALLS * TENTHS
        return (2 * scaled + balls) / (2 * balls)
    }
}
