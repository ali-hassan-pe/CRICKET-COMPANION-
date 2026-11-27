package com.gullycricket.domain.history

import com.gullycricket.domain.common.DataResult
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * HIS-02 and HIS-03: every saved match, newest first, updated by itself as matches are saved or
 * deleted. The order is checked here as well, so it never depends on how storage sorts.
 */
class ObserveMatchHistoryUseCase @Inject constructor(private val reader: MatchHistoryReader) {

    operator fun invoke(): Flow<DataResult<List<MatchHistoryEntry>>> =
        reader.observeMatchHistory().map { result ->
            when (result) {
                is DataResult.Success ->
                    DataResult.Success(result.data.sortedByDescending { it.finishedAtMillis })

                is DataResult.Error -> result
            }
        }
}
