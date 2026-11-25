package com.gullycricket.domain.match

/** Creates ids for new matches. An interface so tests can use fixed ids. */
interface MatchIdGenerator {
    fun newId(): MatchId
}
