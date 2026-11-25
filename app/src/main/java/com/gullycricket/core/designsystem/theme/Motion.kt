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
}
