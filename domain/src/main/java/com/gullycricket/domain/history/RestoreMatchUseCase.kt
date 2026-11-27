package com.gullycricket.domain.history

import com.gullycricket.domain.common.DataResult
import javax.inject.Inject

/**
 * HIS-07's Undo: saves a deleted match again. It keeps its id and finish time, so it goes back to
 * the same place in the list, and its events, so its scorecard still opens.
 */
class RestoreMatchUseCase @Inject constructor(private val writer: CompletedMatchWriter) {

    suspend operator fun invoke(match: CompletedMatch): DataResult<Unit> =
        writer.saveCompletedMatch(match)
}
