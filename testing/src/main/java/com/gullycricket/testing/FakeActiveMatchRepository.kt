package com.gullycricket.testing

import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.ActiveMatchReader
import com.gullycricket.domain.match.ActiveMatchWriter
import com.gullycricket.domain.match.Match
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory stand-in for the DataStore repository. Holds at most one unfinished match. */
class FakeActiveMatchRepository(initialMatch: Match? = null) :
    ActiveMatchReader,
    ActiveMatchWriter {

    private val activeMatch = MutableStateFlow(initialMatch)
    private val saveRequests = mutableListOf<Match>()

    /** When set, every save fails with this error and the stored match stays as it was. */
    var saveError: AppError? = null

    /** Every match passed to [saveActiveMatch], in order, including failed saves. */
    val savedMatches: List<Match>
        get() = saveRequests.toList()

    val currentMatch: Match?
        get() = activeMatch.value

    /** When set, reading the match fails with this error. */
    var readError: AppError? = null

    override fun observeActiveMatch(): Flow<DataResult<Match?>> = activeMatch.map { match ->
        val error = readError
        if (error == null) DataResult.Success(match) else DataResult.Error(error)
    }

    /** When set, [clearActiveMatch] fails with this error and the match stays. */
    var clearError: AppError? = null

    /** How many times [clearActiveMatch] was called, including failed calls. */
    var clearRequests: Int = 0
        private set

    override suspend fun clearActiveMatch(): DataResult<Unit> {
        clearRequests++
        val error = clearError
        if (error != null) return DataResult.Error(error)
        activeMatch.value = null
        return DataResult.Success(Unit)
    }

    /** How long each save takes, in virtual time, to test what happens while one is running. */
    var saveDelayMillis: Long = 0

    override suspend fun saveActiveMatch(match: Match): DataResult<Unit> {
        if (saveDelayMillis > 0) delay(saveDelayMillis)
        saveRequests += match
        val error = saveError
        if (error != null) return DataResult.Error(error)
        activeMatch.value = match
        return DataResult.Success(Unit)
    }
}
