package com.gullycricket.domain.history

import com.gullycricket.domain.match.Match
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.MatchSettings
import com.gullycricket.domain.result.MatchResult

/**
 * A finished match as saved in history (SUM-06): its id and setup, both innings' scores, the
 * result and when it finished. It keeps every recorded event too, so the full scorecard can be
 * worked out again and Undo can take back the last ball.
 */
data class CompletedMatch(
    val match: Match,
    val firstInnings: InningsTotals,
    val secondInnings: InningsTotals,
    val result: MatchResult,
    /** When the match was finished, in milliseconds since 1 January 1970 (UTC). */
    val finishedAtMillis: Long
) {
    val id: MatchId
        get() = match.id

    val settings: MatchSettings
        get() = match.settings
}
