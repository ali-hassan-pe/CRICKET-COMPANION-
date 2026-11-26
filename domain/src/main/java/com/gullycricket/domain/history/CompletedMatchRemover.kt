package com.gullycricket.domain.history

import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.MatchId

/** Removes a finished match from history, for Undo from the final result (guidelines §7.4). */
interface CompletedMatchRemover {
    /** Removing a match that isn't there still succeeds. */
    suspend fun deleteCompletedMatch(id: MatchId): DataResult<Unit>
}
