package com.gullycricket.domain.match

import com.gullycricket.domain.common.DataResult
import javax.inject.Inject

/** Throws away the unfinished match, from the trash button on the resume card. */
class DiscardActiveMatchUseCase @Inject constructor(
    private val activeMatchWriter: ActiveMatchWriter
) {
    suspend operator fun invoke(): DataResult<Unit> = activeMatchWriter.clearActiveMatch()
}
