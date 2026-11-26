package com.gullycricket.domain.common

import javax.inject.Inject

/** The phone's clock. */
class SystemTimeClock @Inject constructor() : Clock {
    override fun nowMillis(): Long = System.currentTimeMillis()
}
