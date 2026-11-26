package com.gullycricket.domain.history

import com.gullycricket.domain.common.DataResult

/** Saves finished matches. Saving a match again replaces it: one row per match id (SUM-06). */
interface CompletedMatchWriter {
    suspend fun saveCompletedMatch(match: CompletedMatch): DataResult<Unit>
}
