package com.gullycricket.domain.common

/** The current time. An interface so tests can fix it (guidelines §7.2). */
interface Clock {
    /** Milliseconds since 1 January 1970, UTC. */
    fun nowMillis(): Long
}
