package com.gullycricket.feature.setup

import android.os.Parcelable
import com.gullycricket.domain.common.CricketConstants
import com.gullycricket.domain.match.MatchSettings
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.setup.TossDecision
import kotlinx.parcelize.Parcelize

/**
 * What the user has typed and picked. It is kept in SavedStateHandle, so it survives rotation
 * and process death (SET-09). The `edited` flags make a name error appear only after the user
 * has typed in that field (SET-02).
 */
@Parcelize
internal data class SetupForm(
    val teamOneName: String = "",
    val teamTwoName: String = "",
    val teamOneEdited: Boolean = false,
    val teamTwoEdited: Boolean = false,
    val overs: Int = CricketConstants.DEFAULT_OVERS,
    val playersPerSide: Int = CricketConstants.DEFAULT_PLAYERS_PER_SIDE,
    val battingFirst: TeamSide = TeamSide.TEAM_ONE,
    /** The last toss, shown on the toss card. Null until a toss is decided (SET-06). */
    val tossWinner: TeamSide? = null,
    val tossDecision: TossDecision? = null,
    /**
     * Optional player names, one slot for every possible player. Lowering the players per side
     * keeps the names in the slots past the new count, so raising it again brings them back.
     */
    val teamOnePlayers: List<String> = blankSquad(),
    val teamTwoPlayers: List<String> = blankSquad(),
    val teamOneSquadOpen: Boolean = false,
    val teamTwoSquadOpen: Boolean = false
) : Parcelable {

    fun toMatchSettings(): MatchSettings = MatchSettings(
        teamOneName = teamOneName,
        teamTwoName = teamTwoName,
        oversPerInnings = overs,
        playersPerSide = playersPerSide,
        battingFirst = battingFirst,
        teamOnePlayers = teamOnePlayers.take(playersPerSide),
        teamTwoPlayers = teamTwoPlayers.take(playersPerSide)
    )

    fun players(side: TeamSide): List<String> = when (side) {
        TeamSide.TEAM_ONE -> teamOnePlayers
        TeamSide.TEAM_TWO -> teamTwoPlayers
    }

    fun isSquadOpen(side: TeamSide): Boolean = when (side) {
        TeamSide.TEAM_ONE -> teamOneSquadOpen
        TeamSide.TEAM_TWO -> teamTwoSquadOpen
    }

    fun withPlayerName(side: TeamSide, index: Int, name: String): SetupForm {
        if (index !in players(side).indices) return this
        val names = players(side).toMutableList().apply { set(index, name) }
        return when (side) {
            TeamSide.TEAM_ONE -> copy(teamOnePlayers = names)
            TeamSide.TEAM_TWO -> copy(teamTwoPlayers = names)
        }
    }

    fun withSquadToggled(side: TeamSide): SetupForm = when (side) {
        TeamSide.TEAM_ONE -> copy(teamOneSquadOpen = !teamOneSquadOpen)
        TeamSide.TEAM_TWO -> copy(teamTwoSquadOpen = !teamTwoSquadOpen)
    }
}

private fun blankSquad(): List<String> = List(CricketConstants.MAX_PLAYERS_PER_SIDE) { "" }
