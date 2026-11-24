package com.gullycricket.data.local.activematch

import com.gullycricket.domain.match.Match
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.MatchSettings
import com.gullycricket.domain.match.TeamSide

internal fun Match.toStored(): StoredMatch = StoredMatch(
    id = id.value,
    teamOneName = settings.teamOneName,
    teamTwoName = settings.teamTwoName,
    oversPerInnings = settings.oversPerInnings,
    playersPerSide = settings.playersPerSide,
    battingFirst = settings.battingFirst.toStored()
)

internal fun StoredMatch.toDomain(): Match = Match(
    id = MatchId(id),
    settings = MatchSettings(
        teamOneName = teamOneName,
        teamTwoName = teamTwoName,
        oversPerInnings = oversPerInnings,
        playersPerSide = playersPerSide,
        battingFirst = battingFirst.toDomain()
    )
)

private fun TeamSide.toStored(): StoredTeamSide = when (this) {
    TeamSide.TEAM_ONE -> StoredTeamSide.TEAM_ONE
    TeamSide.TEAM_TWO -> StoredTeamSide.TEAM_TWO
}

private fun StoredTeamSide.toDomain(): TeamSide = when (this) {
    StoredTeamSide.TEAM_ONE -> TeamSide.TEAM_ONE
    StoredTeamSide.TEAM_TWO -> TeamSide.TEAM_TWO
}
