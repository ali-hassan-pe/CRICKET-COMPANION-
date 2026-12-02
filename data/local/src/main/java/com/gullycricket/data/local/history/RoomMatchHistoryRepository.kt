package com.gullycricket.data.local.history

import android.database.sqlite.SQLiteException
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.common.IoDispatcher
import com.gullycricket.domain.history.MatchHistoryCleaner
import com.gullycricket.domain.history.MatchHistoryEntry
import com.gullycricket.domain.history.MatchHistoryReader
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * The history list from the Room database (Screen 4). The list follows the table as matches are
 * saved and deleted, and the rows are mapped on the IO dispatcher. A database failure comes back
 * as [AppError.Storage]; a single row this version of the app can't read is left out, so one bad
 * row never hides the rest of history (and Clear history still removes it).
 */
@Singleton
class RoomMatchHistoryRepository @Inject constructor(
    private val dao: MatchHistoryDao,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : MatchHistoryReader,
    MatchHistoryCleaner {

    override fun observeMatchHistory(): Flow<DataResult<List<MatchHistoryEntry>>> = dao
        .observeAll()
        .map<List<MatchHistoryRow>, DataResult<List<MatchHistoryEntry>>> { rows ->
            DataResult.Success(rows.mapNotNull { it.toEntryOrNull() })
        }
        .catch { exception ->
            // A database failure, or one this version can't open: a storage error.
            if (!exception.isStorageFailure()) throw exception
            emit(DataResult.Error(AppError.Storage))
        }
        .flowOn(ioDispatcher)

    override suspend fun clearMatchHistory(): DataResult<Unit> = withContext(ioDispatcher) {
        try {
            dao.deleteAll()
            DataResult.Success(Unit)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: RuntimeException) {
            if (!exception.isStorageFailure()) throw exception
            DataResult.Error(AppError.Storage)
        }
    }

    /** A database failure, or a database this version of the app can't open. */
    private fun Throwable.isStorageFailure(): Boolean =
        this is SQLiteException || (this is IllegalStateException && this !is CancellationException)

    private fun MatchHistoryRow.toEntryOrNull(): MatchHistoryEntry? = try {
        toHistoryEntry()
    } catch (exception: IllegalArgumentException) {
        null
    }
}
