package com.gullycricket.domain.history

import com.gullycricket.domain.common.DataResult
import javax.inject.Inject

/** HIS-06: deletes every saved match. The unfinished match, if any, is not history: it stays. */
class ClearMatchHistoryUseCase @Inject constructor(private val cleaner: MatchHistoryCleaner) {

    suspend operator fun invoke(): DataResult<Unit> = cleaner.clearMatchHistory()
}
