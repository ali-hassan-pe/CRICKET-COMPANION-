package com.gullycricket.domain.scoring

import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.ActiveMatchReader
import com.gullycricket.domain.match.MatchId
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Opens the match the scorepad was given, with its score worked out from the saved events. */
class LoadMatchUseCase @Inject constructor(
    private val activeMatchReader: ActiveMatchReader,
    private val engine: ScoringEngine
) {
    suspend operator fun invoke(id: MatchId): DataResult<ScoredMatch> =
        when (val result = activeMatchReader.observeActiveMatch().first()) {
            is DataResult.Success -> {
                val match = result.data
                if (match == null || match.id != id) {
                    DataResult.Error(AppError.NotFound)
                } else {
                    DataResult.Success(
                        ScoredMatch(match, engine.replay(match.settings, match.events))
                    )
                }
            }

            is DataResult.Error -> result
        }
}
