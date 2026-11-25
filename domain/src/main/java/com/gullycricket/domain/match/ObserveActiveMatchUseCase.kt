package com.gullycricket.domain.match

import com.gullycricket.domain.common.DataResult
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveActiveMatchUseCase @Inject constructor(
    private val activeMatchReader: ActiveMatchReader
) {
    operator fun invoke(): Flow<DataResult<Match?>> = activeMatchReader.observeActiveMatch()
}
