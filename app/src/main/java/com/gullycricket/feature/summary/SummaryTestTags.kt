package com.gullycricket.feature.summary

/** Tags UI tests and the performance script use to find Summary nodes (guidelines §3). */
object SummaryTestTags {
    const val SCREEN = "summary_screen"
    const val CONTENT = "summary_content"

    /** The scrolling list: the whole result on a phone, the scorecards in landscape. */
    const val SCROLL = "summary_scroll"

    /** In landscape, the scrolling half with the result. */
    const val RESULT_PANE = "summary_result_pane"
    const val PROFILE_BUTTON = "summary_profile_button"
    const val LOADING = "summary_loading"
    const val ERROR = "summary_error"
    const val ERROR_RETRY = "summary_error_retry"
    const val ERROR_BACK = "summary_error_back"

    const val RESULT_CARD = "summary_result_card"
    const val HEADLINE = "summary_headline"
    const val SAVED = "summary_saved"
    const val FINISH = "summary_finish"
    const val LAST_BALL = "summary_last_ball"
    const val FORMAT = "summary_format"
    const val FINISHED_AT = "summary_finished_at"
    const val PLAYER_OF_THE_MATCH = "summary_player_of_the_match"
    const val NEW_MATCH = "summary_new_match"
    const val HISTORY = "summary_history"

    const val UNDO_BUTTON = "summary_undo_button"
    const val UNDO_DIALOG = "summary_undo_dialog"
    const val UNDO_CONFIRM = "summary_undo_confirm"
    const val UNDO_DISMISS = "summary_undo_dismiss"

    fun innings(number: Int): String = "summary_innings_$number"

    fun inningsHeader(number: Int): String = "summary_innings_header_$number"

    fun inningsScore(number: Int): String = "summary_innings_score_$number"

    fun winnerChip(number: Int): String = "summary_innings_winner_$number"

    fun extras(number: Int): String = "summary_innings_extras_$number"

    fun batter(innings: Int, player: Int): String = "summary_batter_${innings}_$player"

    fun bowler(innings: Int, player: Int): String = "summary_bowler_${innings}_$player"
}
