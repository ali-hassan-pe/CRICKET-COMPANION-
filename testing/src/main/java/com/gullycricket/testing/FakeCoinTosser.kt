package com.gullycricket.testing

import com.gullycricket.domain.setup.CoinFace
import com.gullycricket.domain.setup.CoinTosser

/** Always lands on [nextFace], so tests control the toss. */
class FakeCoinTosser(var nextFace: CoinFace = CoinFace.HEADS) : CoinTosser {
    override fun toss(): CoinFace = nextFace
}
