package com.gullycricket.domain.history

import com.gullycricket.domain.common.DataResult
import kotlinx.coroutines.flow.Flow

/** Watches the finished matches saved on this phone (HIS-02, HIS-03). */
interface MatchHistoryReader {
    /**
     * Every finished match, newest first, and again whenever one is saved or deleted. A storage
     * failure is emitted as an error and ends the flow: collect it again to try again.
     */
    fun observeMatchHistory(): Flow<DataResult<List<MatchHistoryEntry>>>
}
