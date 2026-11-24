package com.gullycricket.domain.setup

/** Tosses a coin. An interface so tests can decide the result (guidelines §7.2). */
interface CoinTosser {
    fun toss(): CoinFace
}
