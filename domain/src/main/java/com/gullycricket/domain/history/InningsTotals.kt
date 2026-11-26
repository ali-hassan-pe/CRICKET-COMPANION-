package com.gullycricket.domain.history

import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.InningsEnd
import com.gullycricket.domain.scoring.InningsState

/**
 * One innings' final numbers (SUM-04). Saved with a finished match, so a list of matches can
 * show the scores without working each match out again.
 */
data class InningsTotals(
    val battingSide: TeamSide,
    val runs: Int,
    val wickets: Int,
    val legalBalls: Int,
    val wides: Int,
    val noBalls: Int,
    val byes: Int,
    val end: InningsEnd
) {
    val extras: Int
        get() = wides + noBalls + byes
}

/** This innings' final numbers, or null while it is still being played. */
fun InningsState.totals(): InningsTotals? {
    val reason = end ?: return null
    return InningsTotals(
        battingSide = battingSide,
        runs = runs,
        wickets = wickets,
        legalBalls = legalBalls,
        wides = wides,
        noBalls = noBalls,
        byes = byes,
        end = reason
    )
}
