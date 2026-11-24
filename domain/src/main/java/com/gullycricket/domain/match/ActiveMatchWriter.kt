package com.gullycricket.domain.match

import com.gullycricket.domain.common.DataResult

/** Saves the one unfinished match. Saving a new match replaces the old one. */
interface ActiveMatchWriter {
    suspend fun saveActiveMatch(match: Match): DataResult<Unit>

    /** Removes the unfinished match, if any. Clearing when there is none still succeeds. */
    suspend fun clearActiveMatch(): DataResult<Unit>
}
