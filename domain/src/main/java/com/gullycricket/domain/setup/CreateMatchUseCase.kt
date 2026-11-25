package com.gullycricket.domain.setup

import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.ActiveMatchWriter
import com.gullycricket.domain.match.Match
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.MatchIdGenerator
import com.gullycricket.domain.match.MatchSettings
import javax.inject.Inject

/**
 * Creates a new match (SET-07): checks the settings, tidies the team and player names, and saves
 * the match as the unfinished match, replacing any older one (SET-08). Returns the new match id.
 */
class CreateMatchUseCase @Inject constructor(
    private val validator: MatchSetupValidator,
    private val activeMatchWriter: ActiveMatchWriter,
    private val matchIdGenerator: MatchIdGenerator
) {
    suspend operator fun invoke(settings: MatchSettings): DataResult<MatchId> {
        val cleanedSettings = settings.copy(
            teamOneName = TeamNameRules.normalize(settings.teamOneName),
            teamTwoName = TeamNameRules.normalize(settings.teamTwoName),
            teamOnePlayers = squad(settings.teamOnePlayers, settings.playersPerSide),
            teamTwoPlayers = squad(settings.teamTwoPlayers, settings.playersPerSide)
        )
        if (!validator.validate(cleanedSettings).isValid) {
            return DataResult.Error(AppError.InvalidInput)
        }

        val match = Match(id = matchIdGenerator.newId(), settings = cleanedSettings)
        return when (val saved = activeMatchWriter.saveActiveMatch(match)) {
            is DataResult.Success -> DataResult.Success(match.id)
            is DataResult.Error -> saved
        }
    }

    /** Exactly one tidied name per player; places nobody named stay blank. */
    private fun squad(names: List<String>, playersPerSide: Int): List<String> =
        List(playersPerSide.coerceAtLeast(0)) { index ->
            TeamNameRules.normalize(names.getOrElse(index) { "" })
        }
}
