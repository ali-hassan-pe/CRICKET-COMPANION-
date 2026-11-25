package com.gullycricket.domain.setup

enum class PlayerNameError {
    TOO_LONG,

    /** Two players in one squad have the same name, so they couldn't be told apart. */
    DUPLICATE
}
