package com.gullycricket.testing

import com.gullycricket.domain.match.Match
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.MatchSettings
import com.gullycricket.domain.match.TeamSide

/** Valid setup values; override only what a test cares about. */
fun matchSettings(
    teamOneName: String = "Gully Boys",
    teamTwoName: String = "Royal Challengers",
    oversPerInnings: Int = 5,
    playersPerSide: Int = 6,
    battingFirst: TeamSide = TeamSide.TEAM_ONE
): MatchSettings = MatchSettings(
    teamOneName = teamOneName,
    teamTwoName = teamTwoName,
    oversPerInnings = oversPerInnings,
    playersPerSide = playersPerSide,
    battingFirst = battingFirst
)

fun match(id: String = "match-1", settings: MatchSettings = matchSettings()): Match =
    Match(id = MatchId(id), settings = settings)
