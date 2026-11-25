package com.gullycricket.testing

import com.gullycricket.domain.match.Match
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.MatchSettings
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.MatchEvent

/** Valid setup values; override only what a test cares about. */
fun matchSettings(
    teamOneName: String = "Gully Boys",
    teamTwoName: String = "Royal Challengers",
    oversPerInnings: Int = 5,
    playersPerSide: Int = 6,
    battingFirst: TeamSide = TeamSide.TEAM_ONE,
    teamOnePlayers: List<String> = emptyList(),
    teamTwoPlayers: List<String> = emptyList()
): MatchSettings = MatchSettings(
    teamOneName = teamOneName,
    teamTwoName = teamTwoName,
    oversPerInnings = oversPerInnings,
    playersPerSide = playersPerSide,
    battingFirst = battingFirst,
    teamOnePlayers = teamOnePlayers,
    teamTwoPlayers = teamTwoPlayers
)

fun match(
    id: String = "match-1",
    settings: MatchSettings = matchSettings(),
    events: List<MatchEvent> = emptyList()
): Match = Match(id = MatchId(id), settings = settings, events = events)
