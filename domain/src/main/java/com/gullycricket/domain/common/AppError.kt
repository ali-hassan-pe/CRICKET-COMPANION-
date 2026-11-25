package com.gullycricket.domain.common

/** Failures the app can explain to the user. */
sealed interface AppError {
    /** The input broke a rule, for example a blank team name or a ball during the break. */
    data object InvalidInput : AppError

    /** Reading or writing storage on the phone failed. */
    data object Storage : AppError

    /** The match asked for is not saved on this phone. */
    data object NotFound : AppError
}
