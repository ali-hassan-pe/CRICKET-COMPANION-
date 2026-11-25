package com.gullycricket.data.local.activematch

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * What is written to disk for the unfinished match. Any field added later must have a default
 * value, so files saved by an older version of the app can still be read.
 */
@Serializable
data class StoredActiveMatch(val match: StoredMatch? = null)

@Serializable
data class StoredMatch(
    val id: String,
    val teamOneName: String,
    val teamTwoName: String,
    val oversPerInnings: Int,
    val playersPerSide: Int,
    val battingFirst: StoredTeamSide
)

@Serializable
enum class StoredTeamSide {
    @SerialName("team_one")
    TEAM_ONE,

    @SerialName("team_two")
    TEAM_TWO
}
