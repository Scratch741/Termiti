package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Test

/** Poslední svého rodu "200": bez dvojic v lízacím balíčku nastaví hrad i hradby na začátek hry. */
class LastOfKindTest {
    private val last = Card("200", "Poslední svého rodu", "", 8, ResourceType.STONES,
        effects = listOf(CardEffect.ConditionalEffect(Condition.UniqueDeck, CardEffect.ResetCastleWall)))
    private fun other(base: String, n: Int) = last.copy(id = "${base}_$n")

    private fun play(castle: Int, wall: Int, vararg deck: Card): Pair<Int, Int> {
        val me = PlayerState(castleHP = 50, wallHP = 15); me.deck.addAll(deck); me.castleHP = castle; me.wallHP = wall
        applyEffects(last.effects, me.deepCopy().also { assertEquals(50, it.startCastle) }, PlayerState(), emptyList())
        applyEffects(last.effects, me, PlayerState(), emptyList())
        return me.castleHP to me.wallHP
    }

    @Test fun setsStartValuesOnlyWithoutDuplicates() {
        assertEquals(50 to 15, play(12, 0, other("001", 1), other("002", 1)))
        assertEquals(12 to 0, play(12, 0, other("001", 1), other("001", 2)))
        assertEquals(50 to 15, play(80, 40))   // prázdný balíček vyhoví, hodnoty jdou i dolů
    }

    @Test fun handGlowFollowsDeck() {
        for (u in listOf(true, false)) assertEquals(u, cardConditionMet(last, emptyMap(), 0, 30, uniqueDeck = u))
        assertEquals(false, PlayerState(uniqueDeckHint = false).uniqueDeck)
    }
}
