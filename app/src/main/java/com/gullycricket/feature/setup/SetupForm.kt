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
    val tossDecision: TossDecision? = null
) : Parcelable {

    fun toMatchSettings(): MatchSettings = MatchSettings(
        teamOneName = teamOneName,
        teamTwoName = teamTwoName,
        oversPerInnings = overs,
        playersPerSide = playersPerSide,
        battingFirst = battingFirst
    )
}
