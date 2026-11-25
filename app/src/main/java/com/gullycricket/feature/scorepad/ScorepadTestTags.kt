package com.gullycricket.feature.scorepad

import com.gullycricket.domain.scoring.BatterEnd
import com.gullycricket.domain.scoring.Dismissal

/** Tags UI tests and the performance script use to find scorepad nodes (guidelines §3). */
object ScorepadTestTags {
    const val SCREEN = "scorepad_screen"
    const val CONTENT = "scorepad_content"
    const val INFO = "scorepad_info"
    const val PROFILE_BUTTON = "scorepad_profile_button"
    const val LOADING = "scorepad_loading"
    const val ERROR = "scorepad_error"
    const val ERROR_BACK = "scorepad_error_back"

    const val STATUS = "scorepad_status"
    const val STATUS_UNDO = "scorepad_status_undo"
    const val HEADER = "scorepad_header"
    const val TARGET = "scorepad_target"
    const val OTHER_INNINGS = "scorepad_other_innings"
    const val SCORE = "scorepad_score"
    const val OVERS = "scorepad_overs"
    const val MAX_OVERS = "scorepad_max_overs"
    const val CHASE = "scorepad_chase"
    const val RUN_RATE = "scorepad_run_rate"
    const val REQUIRED_RATE = "scorepad_required_rate"
    const val EXTRAS = "scorepad_extras"
    const val STRIKER = "scorepad_striker"
    const val NON_STRIKER = "scorepad_non_striker"
    const val BOWLER = "scorepad_bowler"
    const val THIS_OVER = "scorepad_this_over"
    const val THIS_OVER_SUMMARY = "scorepad_this_over_summary"

    const val DECK = "scorepad_deck"
    const val KEYPAD = "scorepad_keypad"
    const val WIDE = "scorepad_wide"
    const val NO_BALL = "scorepad_no_ball"
    const val BYES = "scorepad_byes"
    const val WICKET = "scorepad_wicket"
    const val UNDO = "scorepad_undo"
    const val MENU_BUTTON = "scorepad_menu_button"
    const val MENU_SWAP = "scorepad_menu_swap"
    const val MENU_END_INNINGS = "scorepad_menu_end_innings"
    const val MENU_QUIT = "scorepad_menu_quit"

    const val PICKER = "scorepad_picker"
    const val PICKER_UNDO = "scorepad_picker_undo"
    const val PICK_CANCEL = "scorepad_pick_cancel"
    const val DISMISSAL_PICKER = "scorepad_dismissal_picker"
    const val RUN_OUT_PICKER = "scorepad_run_out_picker"
    const val BYES_PICKER = "scorepad_byes_picker"

    const val BREAK_PANEL = "scorepad_break_panel"
    const val START_SECOND_INNINGS = "scorepad_start_second_innings"
    const val BREAK_UNDO = "scorepad_break_undo"
    const val MATCH_OVER = "scorepad_match_over"
    const val VIEW_SUMMARY = "scorepad_view_summary"

    const val END_INNINGS_DIALOG = "scorepad_end_innings_dialog"
    const val END_INNINGS_CONFIRM = "scorepad_end_innings_confirm"
    const val QUIT_DIALOG = "scorepad_quit_dialog"
    const val QUIT_CONFIRM = "scorepad_quit_confirm"
    const val DIALOG_DISMISS = "scorepad_dialog_dismiss"

    fun runs(runs: Int): String = "scorepad_runs_$runs"

    fun ball(index: Int): String = "scorepad_ball_$index"

    fun player(pick: PlayerPick, player: Int): String =
        "scorepad_pick_${pick.name.lowercase()}_$player"

    fun dismissal(dismissal: Dismissal): String = "scorepad_dismissal_${dismissal.name.lowercase()}"

    fun runOut(batter: BatterEnd): String = "scorepad_run_out_${batter.name.lowercase()}"

    fun byes(runs: Int): String = "scorepad_byes_$runs"
}
