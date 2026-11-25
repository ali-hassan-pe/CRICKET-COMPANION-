package com.gullycricket.feature.scorepad

import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.scoring.BallInOver
import com.gullycricket.domain.scoring.ScoredMatch

/** The ViewModel's own state. The match itself is saved after every tap (SCO-09). */
internal sealed interface ScorepadSession {
    data object Loading : ScorepadSession

    data class Failed(val error: AppError) : ScorepadSession

    data class Active(
        val scored: ScoredMatch,
        /** A picker the umpire opened from the keypad. */
        val input: KeypadInput = KeypadInput.None,
        /** The opener picked to face first, while the other opener is being picked. */
        val pickedStriker: Int? = null,
        /** The ball Undo just took back, for the status strip. */
        val undoneBall: BallInOver? = null,
        val menuOpen: Boolean = false,
        val dialog: ScorepadDialog? = null
    ) : ScorepadSession
}

internal enum class KeypadInput {
    None,
    Byes,
    Dismissal,
    RunOutBatter
}

internal enum class ScorepadDialog {
    ConfirmEndInnings,
    ConfirmQuit
}
