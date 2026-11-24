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

    /** An innings ends when this many wickets fall: everyone is out but the last batter. */
    fun wicketsToAllOut(playersPerSide: Int): Int = playersPerSide - 1
}
