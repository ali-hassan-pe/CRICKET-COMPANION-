package com.gullycricket.domain.setup

import com.gullycricket.domain.match.TeamSide
import com.gullycricket.testing.FakeCoinTosser
import org.junit.Assert.assertEquals
import org.junit.Test

/** SET-06: coin toss. */
class TossTest {

    private val coinTosser = FakeCoinTosser()
    private val tossCoin = TossCoinUseCase(coinTosser)
    private val decideBattingFirst = DecideBattingFirstUseCase()

    @Test
    fun `heads gives the toss to Team 1`() {
        coinTosser.nextFace = CoinFace.HEADS

        assertEquals(TeamSide.TEAM_ONE, tossCoin())
    }

    @Test
    fun `tails gives the toss to Team 2`() {
        coinTosser.nextFace = CoinFace.TAILS

        assertEquals(TeamSide.TEAM_TWO, tossCoin())
    }

    @Test
    fun `choosing bat makes the toss winner bat first`() {
        assertEquals(TeamSide.TEAM_ONE, decideBattingFirst(TeamSide.TEAM_ONE, TossDecision.BAT))
        assertEquals(TeamSide.TEAM_TWO, decideBattingFirst(TeamSide.TEAM_TWO, TossDecision.BAT))
    }

    @Test
    fun `choosing bowl makes the other team bat first`() {
        assertEquals(TeamSide.TEAM_TWO, decideBattingFirst(TeamSide.TEAM_ONE, TossDecision.BOWL))
        assertEquals(TeamSide.TEAM_ONE, decideBattingFirst(TeamSide.TEAM_TWO, TossDecision.BOWL))
    }
}
