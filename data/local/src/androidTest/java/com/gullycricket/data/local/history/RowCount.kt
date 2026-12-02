package com.gullycricket.data.local.history

import com.gullycricket.data.local.database.CricketCompanionDatabase

/** How many finished matches the table holds. */
internal fun CricketCompanionDatabase.finishedMatchRows(): Int =
    query("SELECT COUNT(*) FROM completed_matches", null).use { cursor ->
        cursor.moveToFirst()
        cursor.getInt(0)
    }
