package com.gullycricket.testing

import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.history.CompletedMatch
import com.gullycricket.domain.history.CompletedMatchReader
import com.gullycricket.domain.history.CompletedMatchRemover
import com.gullycricket.domain.history.CompletedMatchWriter
import com.gullycricket.domain.match.MatchId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * In-memory stand-in for the history database. Like the real table, it keeps one match per id:
 * saving the same match again replaces it.
 */
class FakeCompletedMatchRepository(vararg initialMatches: CompletedMatch) :
    CompletedMatchReader,
    CompletedMatchWriter,
    CompletedMatchRemover {

    private val matches = MutableStateFlow(initialMatches.associateBy { it.id })
    private val saveRequests = MutableStateFlow(emptyList<CompletedMatch>())

    /** When set, every save fails with this error and history stays as it was. */
    var saveError: AppError? = null

    /** When set, every read fails with this error. */
    var readError: AppError? = null

    /** When set, every delete fails with this error and the match stays. */
    var deleteError: AppError? = null

    /** The matches in history, one per id. */
    val storedMatches: List<CompletedMatch>
        get() = matches.value.values.toList()

    /** Every match passed to [saveCompletedMatch], in order, including failed saves. */
    val savedMatches: List<CompletedMatch>
        get() = saveRequests.value

    override suspend fun saveCompletedMatch(match: CompletedMatch): DataResult<Unit> {
        saveRequests.update { it + match }
        val error = saveError
        if (error != null) return DataResult.Error(error)
        matches.update { it + (match.id to match) }
        return DataResult.Success(Unit)
    }

    override suspend fun findCompletedMatch(id: MatchId): DataResult<CompletedMatch?> {
        val error = readError
        return if (error == null) DataResult.Success(matches.value[id]) else DataResult.Error(error)
    }

    override suspend fun findLatestCompletedMatchId(): DataResult<MatchId?> {
        val error = readError
        if (error != null) return DataResult.Error(error)
        return DataResult.Success(matches.value.values.maxByOrNull { it.finishedAtMillis }?.id)
    }

    override suspend fun deleteCompletedMatch(id: MatchId): DataResult<Unit> {
        val error = deleteError
        if (error != null) return DataResult.Error(error)
        matches.update { it - id }
        return DataResult.Success(Unit)
    }
}
