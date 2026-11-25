package com.gullycricket.feature.setup

import com.gullycricket.domain.match.TeamSide

/** Tags UI tests use to find setup screen nodes (guidelines §3). */
object SetupTestTags {
    const val SCREEN = "setup_screen"
    const val CONTENT = "setup_content"
    const val PROFILE_BUTTON = "setup_profile_button"
    const val RESUME_CARD = "setup_resume_card"
    const val RESUME_BUTTON = "setup_resume_button"
    const val DISCARD_BUTTON = "setup_discard_button"
    const val DISCARD_DIALOG = "setup_discard_dialog"
    const val DISCARD_CONFIRM = "setup_discard_confirm"
    const val HERO_BANNER = "setup_hero_banner"
    const val FORMAT_TAG = "setup_format_tag"
    const val OVERS_VALUE = "setup_overs_value"
    const val OVERS_LABEL = "setup_overs_label"
    const val OVERS_SLIDER = "setup_overs_slider"
    const val PLAYERS_DECREASE = "setup_players_decrease"
    const val PLAYERS_INCREASE = "setup_players_increase"
    const val PLAYERS_VALUE = "setup_players_value"
    const val ALL_OUT_RULE = "setup_all_out_rule"
    const val TOSS_BUTTON = "setup_toss_button"
    const val TOSS_SUMMARY = "setup_toss_summary"
    const val TOSS_DIALOG = "setup_toss_dialog"
    const val TOSS_BAT = "setup_toss_bat"
    const val TOSS_BOWL = "setup_toss_bowl"
    const val START_BUTTON = "setup_start_button"
    const val START_HINT = "setup_start_hint"
    const val REPLACE_DIALOG = "setup_replace_dialog"
    const val REPLACE_CONFIRM = "setup_replace_confirm"

    fun teamField(side: TeamSide): String = when (side) {
        TeamSide.TEAM_ONE -> "setup_team_one_field"
        TeamSide.TEAM_TWO -> "setup_team_two_field"
    }

    fun clearButton(side: TeamSide): String = "${teamField(side)}_clear"

    fun teamBadge(side: TeamSide): String = "${teamField(side)}_badge"

    fun teamError(side: TeamSide): String = "${teamField(side)}_error"

    fun teamCounter(side: TeamSide): String = "${teamField(side)}_counter"

    fun teamRole(side: TeamSide): String = "${teamField(side)}_role"

    fun battingFirst(side: TeamSide): String = when (side) {
        TeamSide.TEAM_ONE -> "setup_batting_first_team_one"
        TeamSide.TEAM_TWO -> "setup_batting_first_team_two"
    }

    fun oversQuickPick(overs: Int): String = "setup_overs_quick_pick_$overs"

    fun squadCard(side: TeamSide): String = "setup_squad_${side.name.lowercase()}"

    fun squadToggle(side: TeamSide): String = "${squadCard(side)}_toggle"

    fun playerField(side: TeamSide, index: Int): String = "${squadCard(side)}_player_$index"

    fun playerError(side: TeamSide, index: Int): String = "${playerField(side, index)}_error"
}
