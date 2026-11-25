package com.gullycricket.domain.match

import java.util.UUID
import javax.inject.Inject

class UuidMatchIdGenerator @Inject constructor() : MatchIdGenerator {
    override fun newId(): MatchId = MatchId(UUID.randomUUID().toString())
}
