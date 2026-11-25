package com.gullycricket.domain.match

import com.gullycricket.domain.common.DataResult
import javax.inject.Inject

/**
 * Throws away the unfinished match: the trash button on Setup's resume card, and "Quit match" on
 * the scorepad (SCO-08).
 */
class DiscardActiveMatchUseCase @Inject constructor(
    private val activeMatchWriter: ActiveMatchWriter
) {
    suspend operator fun invoke(): DataResult<Unit> = activeMatchWriter.clearActiveMatch()
}
