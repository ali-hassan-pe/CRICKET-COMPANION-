package com.gullycricket.domain.scoring

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The scorecard's strike rate: runs per 100 balls, to one decimal place. */
class StrikeRateTest {

    @Test
    fun `strike rate is runs per hundred balls in tenths`() {
        assertEquals(2545, StrikeRate.tenths(runs = 28, balls = 11))
        assertEquals(1000, StrikeRate.tenths(runs = 6, balls = 6))
        assertEquals(0, StrikeRate.tenths(runs = 0, balls = 4))
    }

    @Test
    fun `strike rate rounds half up`() {
        // 1 off 3 is 33.33..., 2 off 3 is 66.66..., 1 off 8 is 12.5 exactly.
        assertEquals(333, StrikeRate.tenths(runs = 1, balls = 3))
        assertEquals(667, StrikeRate.tenths(runs = 2, balls = 3))
        assertEquals(125, StrikeRate.tenths(runs = 1, balls = 8))
    }

    @Test
    fun `a batter who hasn't faced a ball has no strike rate`() {
        assertNull(StrikeRate.tenths(runs = 0, balls = 0))
    }
}
