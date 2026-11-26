package com.gullycricket.domain.common

/** Every cricket number the app uses, in one place (guidelines §4). */
object CricketConstants {
    const val BALLS_PER_OVER = 6

    const val MIN_OVERS = 1

    /** 25, not the spec's 20: the user chose the neon design's range on 2026-11-24. */
    const val MAX_OVERS = 25
    const val DEFAULT_OVERS = 5

    /** The overs offered as one-tap choices beside the slider, as in the neon design. */
    val OVERS_QUICK_PICKS = listOf(4, 5, 8, 10, 12, 16, 20)

    const val MIN_PLAYERS_PER_SIDE = 2
    const val MAX_PLAYERS_PER_SIDE = 11
    const val DEFAULT_PLAYERS_PER_SIDE = 6

    const val MAX_TEAM_NAME_LENGTH = 20

    /** Player names follow the same length rule as team names. */
    const val MAX_PLAYER_NAME_LENGTH = 20

    /** The runs one tap on the keypad can add off the bat (SCO-03). */
    val SCORING_RUNS = listOf(0, 1, 2, 3, 4, 6)

    /** Boundaries: four along the ground, six over the rope. */
    const val FOUR = 4
    const val SIX = 6

    /** A wide or a no ball adds one run and is bowled again (the spec's rules table). */
    const val WIDE_RUNS = 1
    const val NO_BALL_RUNS = 1

    /** Byes are picked from 1 to 4 runs; 4 means the ball ran away to the boundary. */
    const val MIN_BYES = 1
    const val MAX_BYES = 4

    /** An innings ends when this many wickets fall: everyone is out but the last batter. */
    fun wicketsToAllOut(playersPerSide: Int): Int = playersPerSide - 1

    /** Legal balls in a full innings: overs × 6. */
    fun ballsInInnings(overs: Int): Int = overs * BALLS_PER_OVER

    // Player of the match (Summary): points for each contribution, simple enough to explain.

    const val POINTS_PER_RUN = 1

    /** Bonus points for a boundary, on top of its runs. */
    const val POINTS_PER_FOUR = 1
    const val POINTS_PER_SIX = 2
    const val POINTS_PER_WICKET = 25
    const val POINTS_PER_MAIDEN = 12
}
