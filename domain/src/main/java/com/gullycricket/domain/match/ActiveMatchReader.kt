package com.gullycricket.domain.match

import com.gullycricket.domain.common.DataResult
import kotlinx.coroutines.flow.Flow

/** Reads the one unfinished match, if there is one. */
interface ActiveMatchReader {
    /** Emits the unfinished match (null when there is none), and again whenever it changes. */
    fun observeActiveMatch(): Flow<DataResult<Match?>>
}
