package com.gullycricket.data.local.history

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * The history list's queries (Screen 4), on Screen 3's table. Deleting one match stays with
 * [CompletedMatchDao.deleteById].
 */
@Dao
interface MatchHistoryDao {

    /**
     * Every finished match, newest first, and again whenever the table changes (HIS-03). The
     * newest-first order uses the index on finished_at.
     */
    @Query(
        "SELECT id, finished_at, team_one_name, team_two_name, overs_per_innings, " +
            "players_per_side, " +
            "first_innings_batting_side, first_innings_runs, first_innings_wickets, " +
            "first_innings_legal_balls, first_innings_wides, first_innings_no_balls, " +
            "first_innings_byes, first_innings_end_reason, " +
            "second_innings_batting_side, second_innings_runs, second_innings_wickets, " +
            "second_innings_legal_balls, second_innings_wides, second_innings_no_balls, " +
            "second_innings_byes, second_innings_end_reason, " +
            "result, winner, margin " +
            "FROM completed_matches ORDER BY finished_at DESC"
    )
    fun observeAll(): Flow<List<MatchHistoryRow>>

    /** HIS-06. */
    @Query("DELETE FROM completed_matches")
    suspend fun deleteAll()
}
