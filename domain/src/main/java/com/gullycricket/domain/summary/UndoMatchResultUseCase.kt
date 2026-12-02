package com.gullycricket.domain.summary

import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.history.CompletedMatchReader
import com.gullycricket.domain.history.CompletedMatchRemover
import com.gullycricket.domain.match.ActiveMatchReader
import com.gullycricket.domain.match.ActiveMatchWriter
import com.gullycricket.domain.match.Match
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.scoring.ScoringEngine
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Undo from the final result (guidelines §7.4): takes back the last thing recorded in a finished
 * match, makes it the unfinished match again, and removes its result from history. The match is
 * saved as unfinished before its result is removed, so a failure part-way never loses it.
 *
 * It never replaces a different match that is being played: that is refused as
 * [AppError.InvalidInput]. Once the writes start they run to the end, even if the screen that
 * asked is closed part-way.
 */
class UndoMatchResultUseCase @Inject constructor(
    private val completedMatchReader: CompletedMatchReader,
    private val completedMatchRemover: CompletedMatchRemover,
    private val activeMatchReader: ActiveMatchReader,
    private val activeMatchWriter: ActiveMatchWriter,
    private val engine: ScoringEngine
) {
    /** Returns the reopened match's id, for the scorepad. */
    suspend operator fun invoke(id: MatchId): DataResult<MatchId> {
        val completed = when (val found = completedMatchReader.findCompletedMatch(id)) {
            is DataResult.Success -> found.data ?: return DataResult.Error(AppError.NotFound)
            is DataResult.Error -> return found
        }
        val active = when (val read = activeMatchReader.observeActiveMatch().first()) {
            is DataResult.Success -> read.data
            is DataResult.Error -> return read
        }
        if (active != null && active.id != id) return DataResult.Error(AppError.InvalidInput)

        val match = completed.match
        val reopened = match.copy(events = engine.undo(match.events))
        return withContext(NonCancellable) { reopen(reopened, id) }
    }

    private suspend fun reopen(reopened: Match, id: MatchId): DataResult<MatchId> {
        when (val saved = activeMatchWriter.saveActiveMatch(reopened)) {
            is DataResult.Success -> Unit
            is DataResult.Error -> return saved
        }
        return when (val removed = completedMatchRemover.deleteCompletedMatch(id)) {
            is DataResult.Success -> DataResult.Success(id)

            is DataResult.Error -> {
                // Put things back: the result stays in history and nothing is being played. If
                // this clear fails too, both stay, which is harmless: finishing the reopened
                // match again replaces its history row.
                activeMatchWriter.clearActiveMatch()
                removed
            }
        }
    }
}
