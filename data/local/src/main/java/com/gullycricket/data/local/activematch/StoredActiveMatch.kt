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
    val battingFirst: StoredTeamSide,
    val teamOnePlayers: List<String> = emptyList(),
    val teamTwoPlayers: List<String> = emptyList(),
    /** Everything the umpire recorded, in order. The score is worked out from these. */
    val events: List<StoredEvent> = emptyList()
)

@Serializable
enum class StoredTeamSide {
    @SerialName("team_one")
    TEAM_ONE,

    @SerialName("team_two")
    TEAM_TWO
}

/** One recorded event, written as `{"type":"runs","runs":4}`. */
@Serializable
sealed interface StoredEvent {
    @Serializable
    @SerialName("runs")
    data class Runs(val runs: Int) : StoredEvent

    @Serializable
    @SerialName("byes")
    data class Byes(val runs: Int) : StoredEvent

    @Serializable
    @SerialName("wide")
    data object Wide : StoredEvent

    @Serializable
    @SerialName("no_ball")
    data object NoBall : StoredEvent

    @Serializable
    @SerialName("wicket")
    data class Wicket(
        val dismissal: StoredDismissal,
        val batterOut: StoredBatterEnd = StoredBatterEnd.STRIKER
    ) : StoredEvent

    @Serializable
    @SerialName("openers")
    data class Openers(val striker: Int, val nonStriker: Int) : StoredEvent

    @Serializable
    @SerialName("bowler")
    data class Bowler(val bowler: Int) : StoredEvent

    @Serializable
    @SerialName("new_batter")
    data class NewBatter(val batter: Int) : StoredEvent

    @Serializable
    @SerialName("swap_strike")
    data object SwapStrike : StoredEvent

    @Serializable
    @SerialName("end_innings")
    data object EndInnings : StoredEvent

    @Serializable
    @SerialName("start_second_innings")
    data object StartSecondInnings : StoredEvent
}

@Serializable
enum class StoredDismissal {
    @SerialName("bowled")
    BOWLED,

    @SerialName("caught")
    CAUGHT,

    @SerialName("lbw")
    LBW,

    @SerialName("stumped")
    STUMPED,

    @SerialName("run_out")
    RUN_OUT,

    @SerialName("hit_wicket")
    HIT_WICKET
}

@Serializable
enum class StoredBatterEnd {
    @SerialName("striker")
    STRIKER,

    @SerialName("non_striker")
    NON_STRIKER
}
