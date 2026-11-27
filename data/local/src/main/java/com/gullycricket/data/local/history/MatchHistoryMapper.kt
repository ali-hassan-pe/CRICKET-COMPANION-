package com.gullycricket.data.local.history

import com.gullycricket.domain.history.MatchHistoryEntry
import com.gullycricket.domain.match.MatchId

/**
 * One history row as a list entry, read with the same stored codes as a full match. A row this
 * version of the app can't understand (an unknown code) throws IllegalArgumentException.
 */
internal fun MatchHistoryRow.toHistoryEntry(): MatchHistoryEntry = MatchHistoryEntry(
    id = MatchId(id),
    teamOneName = teamOneName,
    teamTwoName = teamTwoName,
    oversPerInnings = oversPerInnings,
    playersPerSide = playersPerSide,
    firstInnings = firstInnings.toDomain(),
    secondInnings = secondInnings.toDomain(),
    result = matchResult(result, winner, margin),
    finishedAtMillis = finishedAt
)
