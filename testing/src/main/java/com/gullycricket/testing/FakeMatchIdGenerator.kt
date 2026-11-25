package com.gullycricket.testing

import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.MatchIdGenerator

/** Hands out predictable ids: "match-1", "match-2", and so on. */
class FakeMatchIdGenerator : MatchIdGenerator {
    private var created = 0

    override fun newId(): MatchId {
        created += 1
        return MatchId("match-$created")
    }
}
