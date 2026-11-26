package com.gullycricket.core.designsystem.theme

/** Timings and amounts for every animation, in one place (guidelines §4: no magic numbers). */
object Motion {
    /** How far a control shrinks while pressed (the design's `active:scale`). */
    const val PRESSED_SCALE = 0.96f

    const val PRESS_MILLIS = 120

    /** The coin spins twice when tossed. */
    const val COIN_FLIP_DEGREES = 720f
    const val COIN_FLIP_MILLIS = 650

    /** Keeps the coin's 3D spin from looking stretched (multiplied by the screen density). */
    const val COIN_CAMERA_DISTANCE = 12f

    /** The "match in progress" dot fades in and out. */
    const val LIVE_PULSE_MILLIS = 900
    const val LIVE_PULSE_MIN_ALPHA = 0.3f

    const val COLOR_CHANGE_MILLIS = 150

    /** The score pops briefly when it changes, then settles. */
    const val SCORE_POP_SCALE = 1.12f
    const val SCORE_ROLL_MILLIS = 220

    /** The keypad swaps to a picker (bowler, new batter...) and back. */
    const val DECK_SWAP_MILLIS = 180

    /** The Summary fades in when the result is ready. */
    const val CONTENT_FADE_MILLIS = 220
}
