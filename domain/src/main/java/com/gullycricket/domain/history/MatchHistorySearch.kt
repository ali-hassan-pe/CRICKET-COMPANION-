package com.gullycricket.domain.history

import com.gullycricket.domain.setup.TeamNameRules

/**
 * Narrows the history list to what was searched for: the design's search box and team filters.
 * A match is kept when one of its teams contains the typed [text] and, if a [team] is picked,
 * that team played in it. Case and extra spaces never matter, in any script.
 */
class MatchHistoryFilter(text: String = "", private val team: String? = null) {

    private val text = TeamNameRules.normalize(text)

    /** True when something is typed or a team is picked, so some matches may be hidden. */
    val isActive: Boolean
        get() = text.isNotEmpty() || team != null

    fun keeps(entry: MatchHistoryEntry): Boolean =
        (team == null || entry.playedBy(team)) && (text.isEmpty() || entry.mentions(text))

    private fun MatchHistoryEntry.playedBy(team: String): Boolean =
        TeamNameRules.sameTeam(teamOneName, team) || TeamNameRules.sameTeam(teamTwoName, team)

    private fun MatchHistoryEntry.mentions(text: String): Boolean =
        teamOneName.contains(text, ignoreCase = true) ||
            teamTwoName.contains(text, ignoreCase = true)
}

/** A team that played at least one saved match: one team filter. */
data class HistoryTeam(
    /** The name as the team's most recent match spells it. */
    val name: String,
    val matches: Int
)

/**
 * Every team in [entries] (newest first), for the team filters: the teams with the most matches
 * first, then the ones that played most recently. Names that differ only in case or spacing are
 * one team.
 */
fun teamsIn(entries: List<MatchHistoryEntry>): List<HistoryTeam> = entries
    // Every team that played each match, newest match first.
    .flatMap { entry -> listOf(entry.teamOneName, entry.teamTwoName).distinctBy(::teamKey) }
    .withIndex()
    // In order of first appearance, so each group starts with the team's most recent match.
    .groupBy { (_, name) -> teamKey(name) }
    .values
    .sortedWith(
        compareByDescending<List<IndexedValue<String>>> { it.size }.thenBy { it.first().index }
    )
    .map { appearances ->
        HistoryTeam(name = appearances.first().value, matches = appearances.size)
    }

/** One key per team, however its name was typed. */
private fun teamKey(name: String): String = TeamNameRules.normalize(name).lowercase()
