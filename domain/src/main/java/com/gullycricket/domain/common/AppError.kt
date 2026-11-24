package com.gullycricket.domain.common

/** Failures the app can explain to the user. */
sealed interface AppError {
    /** The input broke a rule, for example a blank team name. */
    data object InvalidInput : AppError

    /** Reading or writing storage on the phone failed. */
    data object Storage : AppError
}
