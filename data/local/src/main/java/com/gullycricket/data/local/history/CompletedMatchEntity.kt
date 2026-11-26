package com.gullycricket.data.local.history

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One finished match: one row per match id, so saving a match again replaces its row (SUM-06).
 * The scores and the result have their own columns, so a list of matches needs no decoding; the
 * events are kept as JSON so the full scorecard can be worked out again.
 */
@Entity(
    tableName = CompletedMatchEntity.TABLE,
    indices = [Index(value = [CompletedMatchEntity.FINISHED_AT])]
)
data class CompletedMatchEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    /** Milliseconds since 1970 (UTC). Indexed: lists are newest first. */
    @ColumnInfo(name = FINISHED_AT)
    val finishedAt: Long,
    @ColumnInfo(name = "team_one_name")
    val teamOneName: String,
    @ColumnInfo(name = "team_two_name")
    val teamTwoName: String,
    @ColumnInfo(name = "overs_per_innings")
    val oversPerInnings: Int,
    @ColumnInfo(name = "players_per_side")
    val playersPerSide: Int,
    /** "team_one" or "team_two". */
    @ColumnInfo(name = "batting_first")
    val battingFirst: String,
    /** A JSON array of names in squad order, with "" for a player who wasn't named. */
    @ColumnInfo(name = "team_one_players")
    val teamOnePlayers: String,
    @ColumnInfo(name = "team_two_players")
    val teamTwoPlayers: String,
    /** A JSON array of every event recorded, in order, as the unfinished match saves them. */
    @ColumnInfo(name = "events")
    val events: String,
    @Embedded(prefix = "first_innings_")
    val firstInnings: InningsTotalsColumns,
    @Embedded(prefix = "second_innings_")
    val secondInnings: InningsTotalsColumns,
    /** "won_by_runs", "won_by_wickets" or "tied". */
    @ColumnInfo(name = "result")
    val result: String,
    /** "team_one" or "team_two"; null for a tie. */
    @ColumnInfo(name = "winner")
    val winner: String?,
    /** The winning margin, in runs or wickets; 0 for a tie. */
    @ColumnInfo(name = "margin")
    val margin: Int
) {
    companion object {
        const val TABLE = "completed_matches"
        const val FINISHED_AT = "finished_at"
    }
}

/** One innings' final numbers, stored in its own columns. */
data class InningsTotalsColumns(
    /** "team_one" or "team_two". */
    @ColumnInfo(name = "batting_side")
    val battingSide: String,
    @ColumnInfo(name = "runs")
    val runs: Int,
    @ColumnInfo(name = "wickets")
    val wickets: Int,
    @ColumnInfo(name = "legal_balls")
    val legalBalls: Int,
    @ColumnInfo(name = "wides")
    val wides: Int,
    @ColumnInfo(name = "no_balls")
    val noBalls: Int,
    @ColumnInfo(name = "byes")
    val byes: Int,
    /** "overs_complete", "all_out", "target_reached" or "ended_by_umpire". */
    @ColumnInfo(name = "end_reason")
    val endReason: String
)
