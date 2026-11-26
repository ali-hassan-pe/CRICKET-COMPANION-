package com.gullycricket.domain.history

import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.MatchId

/** Finds finished matches saved on this phone. */
interface CompletedMatchReader {
    /** The finished match with [id], or null if it isn't in history. */
    suspend fun findCompletedMatch(id: MatchId): DataResult<CompletedMatch?>

    /** The id of the match that finished most recently, or null when history is empty. */
    suspend fun findLatestCompletedMatchId(): DataResult<MatchId?>
}
