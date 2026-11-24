package com.gullycricket.domain.setup

import com.gullycricket.domain.match.TeamSide
import javax.inject.Inject

/** Works out who bats first from the toss winner's choice (SET-06). */
class DecideBattingFirstUseCase @Inject constructor() {
    operator fun invoke(tossWinner: TeamSide, decision: TossDecision): TeamSide = when (decision) {
        TossDecision.BAT -> tossWinner
        TossDecision.BOWL -> tossWinner.opponent
    }
}
