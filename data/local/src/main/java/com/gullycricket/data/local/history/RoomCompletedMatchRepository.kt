package com.gullycricket.data.local.history

import android.database.sqlite.SQLiteException
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.common.IoDispatcher
import com.gullycricket.domain.history.CompletedMatch
import com.gullycricket.domain.history.CompletedMatchReader
import com.gullycricket.domain.history.CompletedMatchRemover
import com.gullycricket.domain.history.CompletedMatchWriter
import com.gullycricket.domain.match.MatchId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Finished matches in the Room database. Every call runs on the IO dispatcher, JSON decoding
 * included, so the main thread never waits for it. A database failure, or a row this version of
 * the app can't read, comes back as [AppError.Storage] instead of crashing.
 */
@Singleton
class RoomCompletedMatchRepository @Inject constructor(
    private val dao: CompletedMatchDao,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : CompletedMatchReader,
    CompletedMatchWriter,
    CompletedMatchRemover {

    override suspend fun saveCompletedMatch(match: CompletedMatch): DataResult<Unit> =
        storage { dao.upsert(match.toEntity()) }

    override suspend fun findCompletedMatch(id: MatchId): DataResult<CompletedMatch?> =
        storage { dao.findById(id.value)?.toDomain() }

    override suspend fun findLatestCompletedMatchId(): DataResult<MatchId?> =
        storage { dao.findLatestId()?.let(::MatchId) }

    override suspend fun deleteCompletedMatch(id: MatchId): DataResult<Unit> =
        storage { dao.deleteById(id.value) }

    private suspend fun <T> storage(block: suspend () -> T): DataResult<T> =
        withContext(ioDispatcher) {
            try {
                DataResult.Success(block())
            } catch (exception: SQLiteException) {
                DataResult.Error(AppError.Storage)
            } catch (exception: IllegalArgumentException) {
                // A row this version of the app can't read, for example damaged JSON.
                DataResult.Error(AppError.Storage)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: IllegalStateException) {
                // A database this version can't open, for example one restored from a newer
                // version of the app: Room refuses it rather than guess.
                DataResult.Error(AppError.Storage)
            }
        }
}
