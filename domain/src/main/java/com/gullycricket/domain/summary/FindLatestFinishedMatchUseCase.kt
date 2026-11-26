package com.gullycricket.domain.summary

import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.history.CompletedMatchReader
import com.gullycricket.domain.match.MatchId
import javax.inject.Inject

/** The match the Summary tab opens from Setup: the one that finished most recently. */
class FindLatestFinishedMatchUseCase @Inject constructor(
    private val completedMatchReader: CompletedMatchReader
) {
    /** Null when no match has finished yet. */
    suspend operator fun invoke(): DataResult<MatchId?> =
        completedMatchReader.findLatestCompletedMatchId()
}
