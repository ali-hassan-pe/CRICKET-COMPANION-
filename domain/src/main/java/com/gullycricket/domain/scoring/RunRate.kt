package com.gullycricket.domain.scoring

import com.gullycricket.domain.common.CricketConstants

/** Runs per over, as the scoreboard shows it. */
object RunRate {

    private const val HUNDREDTHS = 100

    /**
     * runs × 6 ÷ legal balls, in hundredths and rounded half up, so it needs no floating point:
     * 45 runs off 26 balls is 1038, shown as 10.38. No balls gives 0 (the spec's "0.00").
     */
    fun hundredths(runs: Int, legalBalls: Int): Int {
        if (legalBalls <= 0) return 0
        val scaled = runs * CricketConstants.BALLS_PER_OVER * HUNDREDTHS
        return (2 * scaled + legalBalls) / (2 * legalBalls)
    }
}
