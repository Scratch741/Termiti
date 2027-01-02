package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Výměna karet soupeře: vrací se karta horší než průměr balíčku, ne karta podle ceny. */
class AiMulliganTest {
    private fun card(id: String, n: Int, cost: Int, vararg fx: CardEffect) = Card(
        id = "${id}_$n", name = id, description = "", cost = cost, costType = ResourceType.STONES, effects = fx.toList())

    private val table = AiMulligan.Table(mapOf("dul" to 3.0, "levna" to -2.0, "bezna" to 0.5), listOf(0.0, -4.0, 0.0, 0.0, 0.0))
    private val deck = List(20) { card("bezna", it, 3) }
    private fun mine(n: Int) = card("dul", n, 6, CardEffect.AddMine(ResourceType.STONES, 1))

    @Test fun keepsExpensiveMineReturnsWeakCheapCard() {
        val out = AiMulligan.choose(table, listOf(mine(1), card("levna", 1, 1), card("bezna", 90, 3)), deck, first = true)
        assertEquals(listOf("levna_1"), out.map { it.id })
    }

    @Test fun contextCanTurnTheDecision() {
        val out = AiMulligan.choose(table, listOf(mine(1), mine(2)), deck, first = false)   // stejný důl dvakrát: 3 − 4 < 0,5
        assertEquals(2, out.size)
    }

    @Test fun exchangeKeepsSizesAndNeverDrawsReturnedCardBack() {
        val ai = PlayerState(castleHP = 50, wallHP = 15)
        val hand = listOf(mine(1), card("levna", 1, 1), card("levna", 2, 1), card("bezna", 90, 3))
        ai.hand.addAll(hand); ai.deck.addAll(deck)
        AiMulligan.exchange(ai, hand.subList(1, 3), 7)
        assertEquals(4, ai.hand.size); assertEquals(20, ai.deck.size)
        assertTrue(ai.hand.none { it.baseId == "levna" })
        assertEquals(2, ai.deck.count { it.baseId == "levna" })
    }
}
