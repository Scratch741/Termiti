package com.example.termiti

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Spálená karta se ukáže až po kartě soupeře, která ji spálila. Příznaky posílá server (GameSession.js). */
class CardLossOrderTest {
    @Test fun lossesFromOpponentCardWait() {
        // Soupeřova Studna: přelízl jsem se já / on sám
        assertTrue(lossFromOppCard(ownCard = false, causedByMe = false, causedBySelf = false, fromHand = false, fromOverdraw = true))
        assertTrue(lossFromOppCard(ownCard = true, causedByMe = true, causedBySelf = true, fromHand = false, fromOverdraw = true))
        // Spálil mi kartu z ruky
        assertTrue(lossFromOppCard(ownCard = false, causedByMe = false, causedBySelf = false, fromHand = true, fromOverdraw = false))
    }

    @Test fun myOwnLossesDoNotWait() {
        // Moje přelíznutí na začátku tahu nebo mojí kartou
        assertFalse(lossFromOppCard(ownCard = true, causedByMe = false, causedBySelf = false, fromHand = false, fromOverdraw = true))
        // Spálil nebo přelízl jsem soupeře svou kartou
        assertFalse(lossFromOppCard(ownCard = false, causedByMe = true, causedBySelf = false, fromHand = true, fromOverdraw = false))
        assertFalse(lossFromOppCard(ownCard = false, causedByMe = true, causedBySelf = false, fromHand = false, fromOverdraw = true))
    }
}
