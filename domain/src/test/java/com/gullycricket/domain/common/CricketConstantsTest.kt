package com.gullycricket.domain.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CricketConstantsTest {

    @Test
    fun `a side is all out one wicket before everyone has batted`() {
        assertEquals(5, CricketConstants.wicketsToAllOut(6))
        assertEquals(1, CricketConstants.wicketsToAllOut(CricketConstants.MIN_PLAYERS_PER_SIDE))
        assertEquals(10, CricketConstants.wicketsToAllOut(CricketConstants.MAX_PLAYERS_PER_SIDE))
    }

    @Test
    fun `every one-tap overs choice is a format the slider also allows`() {
        CricketConstants.OVERS_QUICK_PICKS.forEach { overs ->
            assertTrue(
                "$overs overs is offered but out of range",
                overs in CricketConstants.MIN_OVERS..CricketConstants.MAX_OVERS
            )
        }
    }

    @Test
    fun `the default overs and players sit inside their own limits`() {
        assertTrue(
            CricketConstants.DEFAULT_OVERS in
                CricketConstants.MIN_OVERS..CricketConstants.MAX_OVERS
        )
        assertTrue(
            CricketConstants.DEFAULT_PLAYERS_PER_SIDE in
                CricketConstants.MIN_PLAYERS_PER_SIDE..CricketConstants.MAX_PLAYERS_PER_SIDE
        )
    }
}
