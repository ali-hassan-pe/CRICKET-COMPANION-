package com.gullycricket.domain.setup

/** The outcome of checking the setup form. A null error means that name is fine. */
data class MatchSetupValidation(
    val teamOneNameError: TeamNameError?,
    val teamTwoNameError: TeamNameError?,
    val oversInRange: Boolean,
    val playersInRange: Boolean,
    /** One entry per squad place in use; names are optional, so a blank one is fine. */
    val teamOnePlayerErrors: List<PlayerNameError?> = emptyList(),
    val teamTwoPlayerErrors: List<PlayerNameError?> = emptyList()
) {
    val playerNamesValid: Boolean
        get() = teamOnePlayerErrors.all { it == null } && teamTwoPlayerErrors.all { it == null }

    val isValid: Boolean
        get() = teamOneNameError == null &&
            teamTwoNameError == null &&
            oversInRange &&
            playersInRange &&
            playerNamesValid
}
