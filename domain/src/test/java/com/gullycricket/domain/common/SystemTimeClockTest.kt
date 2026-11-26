package com.gullycricket.domain.common

import org.junit.Assert.assertTrue
import org.junit.Test

class SystemTimeClockTest {

    @Test
    fun `the clock reads the phone's current time`() {
        val before = System.currentTimeMillis()

        val now = SystemTimeClock().nowMillis()

        assertTrue(now in before..System.currentTimeMillis())
    }
}
