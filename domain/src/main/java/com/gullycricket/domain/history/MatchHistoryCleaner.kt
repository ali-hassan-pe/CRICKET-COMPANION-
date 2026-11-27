package com.gullycricket.domain.history

import com.gullycricket.domain.common.DataResult

/**
 * Deletes every finished match at once (HIS-06). Deleting one match is [CompletedMatchRemover]'s
 * job.
 */
interface MatchHistoryCleaner {
    suspend fun clearMatchHistory(): DataResult<Unit>
}
