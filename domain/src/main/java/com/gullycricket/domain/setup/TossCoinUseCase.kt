package com.gullycricket.domain.setup

import com.gullycricket.domain.match.TeamSide
import javax.inject.Inject

/** Tosses the coin (SET-06): heads means Team 1 wins the toss, tails means Team 2. */
class TossCoinUseCase @Inject constructor(private val coinTosser: CoinTosser) {
    operator fun invoke(): TeamSide = when (coinTosser.toss()) {
        CoinFace.HEADS -> TeamSide.TEAM_ONE
        CoinFace.TAILS -> TeamSide.TEAM_TWO
    }
}
