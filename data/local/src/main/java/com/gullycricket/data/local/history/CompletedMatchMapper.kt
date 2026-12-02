package com.gullycricket.data.local.history

import com.gullycricket.data.local.activematch.StoredEvent
import com.gullycricket.data.local.activematch.toDomain
import com.gullycricket.data.local.activematch.toStored
import com.gullycricket.domain.history.CompletedMatch
import com.gullycricket.domain.history.InningsTotals
import com.gullycricket.domain.match.Match
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.MatchSettings
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.result.MatchResult
import com.gullycricket.domain.scoring.InningsEnd
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

// Maps a finished match to its row and back. Reading a row this version of the app can't
// understand (damaged JSON, an unknown code) throws IllegalArgumentException, which the
// repository reports as a storage error.

// Every field is written, defaults included, so changing a default later can't change what a
// saved match means. Fields this version doesn't know (from a newer one) are skipped.
private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}
private val namesSerializer = ListSerializer(String.serializer())
private val eventsSerializer = ListSerializer(StoredEvent.serializer())

internal fun CompletedMatch.toEntity(): CompletedMatchEntity {
    val settings = match.settings
    return CompletedMatchEntity(
        id = id.value,
        finishedAt = finishedAtMillis,
        teamOneName = settings.teamOneName,
        teamTwoName = settings.teamTwoName,
        oversPerInnings = settings.oversPerInnings,
        playersPerSide = settings.playersPerSide,
        battingFirst = settings.battingFirst.code,
        teamOnePlayers = json.encodeToString(namesSerializer, settings.teamOnePlayers),
        teamTwoPlayers = json.encodeToString(namesSerializer, settings.teamTwoPlayers),
        events = json.encodeToString(eventsSerializer, match.events.map { it.toStored() }),
        firstInnings = firstInnings.toColumns(),
        secondInnings = secondInnings.toColumns(),
        result = result.code,
        winner = result.winnerCode,
        margin = result.margin
    )
}

internal fun CompletedMatchEntity.toDomain(): CompletedMatch = CompletedMatch(
    match = Match(
        id = MatchId(id),
        settings = MatchSettings(
            teamOneName = teamOneName,
            teamTwoName = teamTwoName,
            oversPerInnings = oversPerInnings,
            playersPerSide = playersPerSide,
            battingFirst = teamSide(battingFirst),
            teamOnePlayers = json.decodeFromString(namesSerializer, teamOnePlayers),
            teamTwoPlayers = json.decodeFromString(namesSerializer, teamTwoPlayers)
        ),
        events = json.decodeFromString(eventsSerializer, events).map { it.toDomain() }
    ),
    firstInnings = firstInnings.toDomain(),
    secondInnings = secondInnings.toDomain(),
    result = matchResult(result, winner, margin),
    finishedAtMillis = finishedAt
)

private fun InningsTotals.toColumns(): InningsTotalsColumns = InningsTotalsColumns(
    battingSide = battingSide.code,
    runs = runs,
    wickets = wickets,
    legalBalls = legalBalls,
    wides = wides,
    noBalls = noBalls,
    byes = byes,
    endReason = end.code
)

internal fun InningsTotalsColumns.toDomain(): InningsTotals = InningsTotals(
    battingSide = teamSide(battingSide),
    runs = runs,
    wickets = wickets,
    legalBalls = legalBalls,
    wides = wides,
    noBalls = noBalls,
    byes = byes,
    end = inningsEnd(endReason)
)

// The codes written to the table. They never change, even if the Kotlin names do.

private const val TEAM_ONE = "team_one"
private const val TEAM_TWO = "team_two"
private const val WON_BY_RUNS = "won_by_runs"
private const val WON_BY_WICKETS = "won_by_wickets"
private const val TIED = "tied"
private const val OVERS_COMPLETE = "overs_complete"
private const val ALL_OUT = "all_out"
private const val TARGET_REACHED = "target_reached"
private const val ENDED_BY_UMPIRE = "ended_by_umpire"
private const val NO_MARGIN = 0

private val TeamSide.code: String
    get() = when (this) {
        TeamSide.TEAM_ONE -> TEAM_ONE
        TeamSide.TEAM_TWO -> TEAM_TWO
    }

internal fun teamSide(code: String?): TeamSide = when (code) {
    TEAM_ONE -> TeamSide.TEAM_ONE
    TEAM_TWO -> TeamSide.TEAM_TWO
    else -> throw IllegalArgumentException("Unknown team side: $code")
}

private val InningsEnd.code: String
    get() = when (this) {
        InningsEnd.OVERS_COMPLETE -> OVERS_COMPLETE
        InningsEnd.ALL_OUT -> ALL_OUT
        InningsEnd.TARGET_REACHED -> TARGET_REACHED
        InningsEnd.ENDED_BY_UMPIRE -> ENDED_BY_UMPIRE
    }

private fun inningsEnd(code: String): InningsEnd = when (code) {
    OVERS_COMPLETE -> InningsEnd.OVERS_COMPLETE
    ALL_OUT -> InningsEnd.ALL_OUT
    TARGET_REACHED -> InningsEnd.TARGET_REACHED
    ENDED_BY_UMPIRE -> InningsEnd.ENDED_BY_UMPIRE
    else -> throw IllegalArgumentException("Unknown innings end: $code")
}

private val MatchResult.code: String
    get() = when (this) {
        is MatchResult.WonByRuns -> WON_BY_RUNS
        is MatchResult.WonByWickets -> WON_BY_WICKETS
        MatchResult.Tied -> TIED
    }

private val MatchResult.winnerCode: String?
    get() = when (this) {
        is MatchResult.WonByRuns -> winner.code
        is MatchResult.WonByWickets -> winner.code
        MatchResult.Tied -> null
    }

private val MatchResult.margin: Int
    get() = when (this) {
        is MatchResult.WonByRuns -> runs
        is MatchResult.WonByWickets -> wickets
        MatchResult.Tied -> NO_MARGIN
    }

internal fun matchResult(code: String, winner: String?, margin: Int): MatchResult = when (code) {
    WON_BY_RUNS -> MatchResult.WonByRuns(winner = teamSide(winner), runs = margin)
    WON_BY_WICKETS -> MatchResult.WonByWickets(winner = teamSide(winner), wickets = margin)
    TIED -> MatchResult.Tied
    else -> throw IllegalArgumentException("Unknown result: $code")
}
