package com.gullycricket.domain.history

import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.result.MatchResult

/**
 * A finished match as the history list shows it (HIS-02): the teams, the format, both innings'
 * totals, the result and when it finished. Lighter than [CompletedMatch]: no squads and no
 * events, so hundreds of them load quickly. The full match is read only when it is opened.
 */
data class MatchHistoryEntry(
    val id: MatchId,
    val teamOneName: String,
    val teamTwoName: String,
    val oversPerInnings: Int,
    val playersPerSide: Int,
    val firstInnings: InningsTotals,
    val secondInnings: InningsTotals,
    val result: MatchResult,
    /** When the match finished, in milliseconds since 1 January 1970 (UTC). */
    val finishedAtMillis: Long
) {
    fun teamName(side: TeamSide): String = when (side) {
        TeamSide.TEAM_ONE -> teamOneName
        TeamSide.TEAM_TWO -> teamTwoName
    }
}

/** This finished match as a history list entry. */
fun CompletedMatch.toHistoryEntry(): MatchHistoryEntry = MatchHistoryEntry(
    id = id,
    teamOneName = settings.teamOneName,
    teamTwoName = settings.teamTwoName,
    oversPerInnings = settings.oversPerInnings,
    playersPerSide = settings.playersPerSide,
    firstInnings = firstInnings,
    secondInnings = secondInnings,
    result = result,
    finishedAtMillis = finishedAtMillis
)
