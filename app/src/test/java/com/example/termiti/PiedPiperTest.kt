package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Krysař "201": výbuch krys v soupeřově ruce a balíčku, nebo zamíchání dalších. */
class PiedPiperTest {
    private val boom = CardEffect.ExplodeCards("134", 4, 4)
    private val fx = CardEffect.DecisionChooseEffect(listOf(listOf(boom), listOf(CardEffect.AddToOpponentDeck("134", 5))))
    private fun card(base: String, n: Int) = Card("${base}_$n", base, "", 3, ResourceType.CHAOS, effects = emptyList())
    private fun foe(castle: Int, rats: Int) = PlayerState(castleHP = castle, wallHP = 10).also { p ->
        repeat(rats) { (if (it == 0) p.hand else p.deck).add(card("134", it)) }
        p.hand.add(card("001", 90)); p.deck.add(card("002", 91))
    }

    @Test fun explosionRemovesRatsAndHurts() {
        val o = foe(50, 3)
        applyEffects(listOf(boom), PlayerState(), o, emptyList())
        assertEquals(listOf(38, 0, 1, 1), listOf(o.castleHP, o.wallHP, o.hand.size, o.deck.size))
    }

    @Test fun wardBlocksLossButRatsAreGone() {
        val o = foe(50, 3).also { it.addAura(AURA_WARD, 2) }
        applyEffects(listOf(boom), PlayerState(), o, emptyList())
        assertEquals(listOf(50, 10, 0), listOf(o.castleHP, o.wallHP, boom.count(o)))
    }

    @Test fun aiExplodesWhenItPaysOff() {
        assertEquals(1, bestEffectOption(fx, PlayerState(), foe(50, 1)))
        assertEquals(0, bestEffectOption(fx, PlayerState(), foe(50, 5)))
        assertEquals("smrtící výbuch", 0, bestEffectOption(fx, PlayerState(), foe(8, 2)))
        assertTrue(boom.hurtsOpponent())
    }
}
