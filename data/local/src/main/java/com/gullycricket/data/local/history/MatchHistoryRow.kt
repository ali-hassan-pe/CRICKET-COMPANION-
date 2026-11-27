package com.gullycricket.data.local.history

import androidx.room.ColumnInfo
import androidx.room.Embedded

/**
 * One finished match as the history list reads it: the columns of [CompletedMatchEntity] the list
 * shows, without the squads and events JSON, so hundreds of rows load and decode quickly.
 */
data class MatchHistoryRow(
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = CompletedMatchEntity.FINISHED_AT)
    val finishedAt: Long,
    @ColumnInfo(name = "team_one_name")
    val teamOneName: String,
    @ColumnInfo(name = "team_two_name")
    val teamTwoName: String,
    @ColumnInfo(name = "overs_per_innings")
    val oversPerInnings: Int,
    @ColumnInfo(name = "players_per_side")
    val playersPerSide: Int,
    @Embedded(prefix = "first_innings_")
    val firstInnings: InningsTotalsColumns,
    @Embedded(prefix = "second_innings_")
    val secondInnings: InningsTotalsColumns,
    @ColumnInfo(name = "result")
    val result: String,
    @ColumnInfo(name = "winner")
    val winner: String?,
    @ColumnInfo(name = "margin")
    val margin: Int
)
