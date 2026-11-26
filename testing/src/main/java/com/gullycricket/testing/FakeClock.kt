package com.gullycricket.testing

import com.gullycricket.domain.common.Clock

/** A clock that shows [now] until a test moves it. */
class FakeClock(var now: Long = FIXED_TIME_MILLIS) : Clock {
    override fun nowMillis(): Long = now

    companion object {
        /** 26 November 2026, 16:45 UTC. */
        const val FIXED_TIME_MILLIS = 1_795_711_500_000L
    }
}
