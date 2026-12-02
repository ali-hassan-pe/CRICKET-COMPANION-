package com.gullycricket.domain.history

import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.MatchId
import javax.inject.Inject

/**
 * HIS-07: deletes one finished match and hands it back whole, events included, so Undo can put it
 * back exactly as it was. Succeeds with null when there is nothing to put back: the match was
 * already gone, or it couldn't be read (a damaged row can still be deleted, just not undone).
 */
class DeleteMatchUseCase @Inject constructor(
    private val reader: CompletedMatchReader,
    private val remover: CompletedMatchRemover
) {
    suspend operator fun invoke(id: MatchId): DataResult<CompletedMatch?> {
        val match = when (val found = reader.findCompletedMatch(id)) {
            is DataResult.Success -> found.data ?: return DataResult.Success(null)
            is DataResult.Error -> null
        }
        return when (val deleted = remover.deleteCompletedMatch(id)) {
            is DataResult.Success -> DataResult.Success(match)
            is DataResult.Error -> deleted
        }
    }
}
