package com.gullycricket.domain.summary

import com.gullycricket.domain.scoring.Chase

/** How the match ended: the details under the result headline. */
data class FinishDetails(
    /** Legal balls the chasing side had left when it passed the target; null if it didn't. */
    val ballsToSpare: Int?,
    /** What the chasing side needed before the final ball; null if the umpire ended the match. */
    val beforeLastBall: Chase?,
    /** Who hit the winning runs; null unless the chasing side won with runs off the bat. */
    val winningHit: WinningHit?
)

/** The batter who hit the winning runs, and how many they hit off that ball. */
data class WinningHit(val batter: Int, val runs: Int)
