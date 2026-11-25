package com.gullycricket.domain.match

import com.gullycricket.domain.scoring.MatchEvent

/**
 * A match that has been created and saved: the setup choices and everything the umpire has
 * recorded since, in order. The score is never stored; it is worked out from [events].
 */
data class Match(
    val id: MatchId,
    val settings: MatchSettings,
    val events: List<MatchEvent> = emptyList()
)
