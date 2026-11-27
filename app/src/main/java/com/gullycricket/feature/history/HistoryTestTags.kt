package com.gullycricket.feature.history

/** Tags UI tests use to find Match History's nodes (guidelines §3). */
object HistoryTestTags {
    const val SCREEN = "history_screen"
    const val CONTENT = "history_content"
    const val PROFILE_BUTTON = "history_profile_button"
    const val LOADING = "history_loading"
    const val ERROR = "history_error"
    const val ERROR_RETRY = "history_error_retry"
    const val EMPTY = "history_empty"
    const val EMPTY_START = "history_empty_start"
    const val LIST = "history_list"
    const val SIDE_PANE = "history_side_pane"
    const val SEARCH = "history_search"
    const val SEARCH_CLEAR = "history_search_clear"
    const val FILTERS = "history_filters"
    const val NO_RESULTS = "history_no_results"
    const val SHOW_ALL = "history_show_all"
    const val MENU_BUTTON = "history_menu_button"
    const val MENU_CLEAR = "history_menu_clear"
    const val CLEAR_DIALOG = "history_clear_dialog"
    const val CLEAR_CONFIRM = "history_clear_confirm"
    const val CLEAR_CANCEL = "history_clear_cancel"
    const val NEW_MATCH = "history_new_match"

    fun filter(key: String): String = "history_filter_$key"

    fun card(matchId: String): String = "history_card_$matchId"

    fun date(matchId: String): String = "history_card_date_$matchId"

    fun latest(matchId: String): String = "history_card_latest_$matchId"

    fun format(matchId: String): String = "history_card_format_$matchId"

    fun result(matchId: String): String = "history_card_result_$matchId"

    fun story(matchId: String): String = "history_card_story_$matchId"

    fun innings(matchId: String, number: Int): String = "history_card_${matchId}_innings_$number"

    fun score(matchId: String, number: Int): String = "history_card_${matchId}_score_$number"
}
