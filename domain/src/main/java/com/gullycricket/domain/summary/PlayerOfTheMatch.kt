package com.gullycricket.domain.summary

import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.BatterScore
import com.gullycricket.domain.scoring.BowlerFigures

/** The player the points formula picked (see [PlayerOfTheMatchPicker]). */
data class PlayerOfTheMatch(
    val side: TeamSide,
    val player: Int,
    /** Null if the player didn't bat. */
    val batting: BatterScore?,
    /** Null if the player didn't bowl. */
    val bowling: BowlerFigures?,
    val points: Int
)
