package com.gullycricket.domain.match

/** One of the two teams, in the order they were entered on the setup screen. */
enum class TeamSide {
    TEAM_ONE,
    TEAM_TWO;

    val opponent: TeamSide
        get() = when (this) {
            TEAM_ONE -> TEAM_TWO
            TEAM_TWO -> TEAM_ONE
        }
}
