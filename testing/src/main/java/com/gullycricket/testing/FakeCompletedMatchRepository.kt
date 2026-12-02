package com.gullycricket.testing

import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.history.CompletedMatch
import com.gullycricket.domain.history.CompletedMatchReader
import com.gullycricket.domain.history.CompletedMatchRemover
import com.gullycricket.domain.history.CompletedMatchWriter
import com.gullycricket.domain.history.MatchHistoryCleaner
import com.gullycricket.domain.history.MatchHistoryEntry
import com.gullycricket.domain.history.MatchHistoryReader
import com.gullycricket.domain.history.toHistoryEntry
import com.gullycricket.domain.match.MatchId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * In-memory stand-in for the history database. Like the real table, it keeps one match per id:
 * saving the same match again replaces it. Its list is live, newest first, like Room's.
 */
class FakeCompletedMatchRepository(vararg initialMatches: CompletedMatch) :
    CompletedMatchReader,
    CompletedMatchWriter,
    CompletedMatchRemover,
    MatchHistoryReader,
    MatchHistoryCleaner {

    private val matches = MutableStateFlow(initialMatches.associateBy { it.id })
    private val saveRequests = MutableStateFlow(emptyList<CompletedMatch>())

    /** When set, every save fails with this error and history stays as it was. */
    var saveError: AppError? = null

    /** When set, every read fails with this error. */
    var readError: AppError? = null

    /** When set, every delete fails with this error and the match stays. */
    var deleteError: AppError? = null

    /**
     * When set, watching the list fails with this error and the watch ends, as it does when the
     * database can't be read. Watching again reads this again.
     */
    var historyError: AppError? = null

    /** When set, clearing history fails with this error and every match stays. */
    var clearError: AppError? = null

    /** The matches in history, one per id. */
    val storedMatches: List<CompletedMatch>
        get() = matches.value.values.toList()

    /** Every match passed to [saveCompletedMatch], in order, including failed saves. */
    val savedMatches: List<CompletedMatch>
        get() = saveRequests.value

    /** How long each save takes, in virtual time, to test what happens while one is running. */
    var saveDelayMillis: Long = 0

    override suspend fun saveCompletedMatch(match: CompletedMatch): DataResult<Unit> {
        if (saveDelayMillis > 0) delay(saveDelayMillis)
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

    override fun observeMatchHistory(): Flow<DataResult<List<MatchHistoryEntry>>> = flow {
        val error = historyError
        if (error != null) {
            emit(DataResult.Error(error))
        } else {
            emitAll(
                matches.map { stored ->
                    DataResult.Success(
                        stored.values
                            .sortedByDescending { it.finishedAtMillis }
                            .map { it.toHistoryEntry() }
                    )
                }
            )
        }
    }

    override suspend fun clearMatchHistory(): DataResult<Unit> {
        val error = clearError
        if (error != null) return DataResult.Error(error)
        matches.value = emptyMap()
        return DataResult.Success(Unit)
    }
}
