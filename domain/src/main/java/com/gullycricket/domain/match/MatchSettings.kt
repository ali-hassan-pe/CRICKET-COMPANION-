package com.gullycricket.domain.match

/** What the user chose on the setup screen. */
data class MatchSettings(
    val teamOneName: String,
    val teamTwoName: String,
    val oversPerInnings: Int,
    val playersPerSide: Int,
    val battingFirst: TeamSide,
    /**
     * Player names in squad order, one per player. A blank name means the player was not named;
     * screens show "Player 3" instead. Matches saved before squads existed have empty lists.
     */
    val teamOnePlayers: List<String> = emptyList(),
    val teamTwoPlayers: List<String> = emptyList()
) {
    fun teamName(side: TeamSide): String = when (side) {
        TeamSide.TEAM_ONE -> teamOneName
        TeamSide.TEAM_TWO -> teamTwoName
    }

    fun players(side: TeamSide): List<String> = when (side) {
        TeamSide.TEAM_ONE -> teamOnePlayers
        TeamSide.TEAM_TWO -> teamTwoPlayers
    }

    /** The name typed for [player] (0 is the first) in [side]'s squad, or null if none was. */
    fun playerName(side: TeamSide, player: Int): String? =
        players(side).getOrNull(player)?.takeIf { it.isNotBlank() }
}
