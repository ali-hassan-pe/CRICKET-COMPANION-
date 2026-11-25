package com.gullycricket.domain.scoring

import com.gullycricket.domain.match.Match

/** A saved match together with the score worked out from its events. */
data class ScoredMatch(val match: Match, val state: MatchState)
