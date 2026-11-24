package com.gullycricket.domain.setup

import com.gullycricket.domain.common.CricketConstants.MAX_OVERS
import com.gullycricket.domain.common.CricketConstants.MAX_PLAYERS_PER_SIDE
import com.gullycricket.domain.common.CricketConstants.MAX_TEAM_NAME_LENGTH
import com.gullycricket.domain.common.CricketConstants.MIN_OVERS
import com.gullycricket.domain.common.CricketConstants.MIN_PLAYERS_PER_SIDE
import com.gullycricket.domain.match.MatchSettings
import javax.inject.Inject

/**
 * Checks the setup form (SET-02, SET-03, SET-04). Names are checked after [TeamNameRules.normalize],
 * so spacing never decides the outcome, and two names that differ only in case are the same name.
 */
class MatchSetupValidator @Inject constructor() {

    fun validate(settings: MatchSettings): MatchSetupValidation {
        val teamOneName = TeamNameRules.normalize(settings.teamOneName)
        val teamTwoName = TeamNameRules.normalize(settings.teamTwoName)
        val namesMatch = teamOneName.isNotEmpty() &&
            TeamNameRules.sameTeam(teamOneName, teamTwoName)

        return MatchSetupValidation(
            teamOneNameError = teamNameError(teamOneName, namesMatch),
            teamTwoNameError = teamNameError(teamTwoName, namesMatch),
            oversInRange = settings.oversPerInnings in MIN_OVERS..MAX_OVERS,
            playersInRange = settings.playersPerSide in MIN_PLAYERS_PER_SIDE..MAX_PLAYERS_PER_SIDE
        )
    }

    private fun teamNameError(normalizedName: String, namesMatch: Boolean): TeamNameError? = when {
        normalizedName.isEmpty() -> TeamNameError.BLANK
        TeamNameRules.length(normalizedName) > MAX_TEAM_NAME_LENGTH -> TeamNameError.TOO_LONG
        namesMatch -> TeamNameError.SAME_AS_OTHER_TEAM
        else -> null
    }
}
