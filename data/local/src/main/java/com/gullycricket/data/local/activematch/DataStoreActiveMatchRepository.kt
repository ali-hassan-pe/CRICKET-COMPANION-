package com.gullycricket.data.local.activematch

import androidx.datastore.core.DataStore
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.ActiveMatchReader
import com.gullycricket.domain.match.ActiveMatchWriter
import com.gullycricket.domain.match.Match
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** Keeps the one unfinished match in DataStore. Saving a new match replaces the old one. */
@Singleton
class DataStoreActiveMatchRepository @Inject constructor(
    private val dataStore: DataStore<StoredActiveMatch>
) : ActiveMatchReader,
    ActiveMatchWriter {

    override fun observeActiveMatch(): Flow<DataResult<Match?>> = dataStore.data
        .map<StoredActiveMatch, DataResult<Match?>> { stored ->
            DataResult.Success(stored.match?.toDomain())
        }
        .catch { exception ->
            if (exception !is IOException) throw exception
            emit(DataResult.Error(AppError.Storage))
        }

    override suspend fun saveActiveMatch(match: Match): DataResult<Unit> =
        write(StoredActiveMatch(match = match.toStored()))

    override suspend fun clearActiveMatch(): DataResult<Unit> = write(StoredActiveMatch())

    private suspend fun write(content: StoredActiveMatch): DataResult<Unit> = try {
        dataStore.updateData { content }
        DataResult.Success(Unit)
    } catch (exception: IOException) {
        DataResult.Error(AppError.Storage)
    }
}
