package com.gullycricket.testing

import com.gullycricket.domain.history.CompletedMatch
import com.gullycricket.domain.history.totals
import com.gullycricket.domain.result.ResultCalculator

/**
 * This script's match as history saves it once it has finished, with totals and result worked
 * out by the real rules, so they always agree with the events. Fails the test if the match
 * isn't finished.
 */
fun MatchScript.completed(
    id: String = "match-1",
    finishedAtMillis: Long = FakeClock.FIXED_TIME_MILLIS
): CompletedMatch {
    val result = checkNotNull(ResultCalculator().resultOf(state)) { "The match isn't finished" }
    return CompletedMatch(
        match = match(id = id, settings = settings, events = events),
        firstInnings = checkNotNull(state.firstInnings.totals()),
        secondInnings = checkNotNull(state.secondInnings?.totals()),
        result = result,
        finishedAtMillis = finishedAtMillis
    )
}
