package com.gullycricket.domain.match

/** What the user chose on the setup screen. */
data class MatchSettings(
    val teamOneName: String,
    val teamTwoName: String,
    val oversPerInnings: Int,
    val playersPerSide: Int,
    val battingFirst: TeamSide
)
