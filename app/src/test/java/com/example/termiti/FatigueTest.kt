package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Únava: líznutí z prázdného balíčku ubírá hradu 2, 4, 6… (zatím jen offline Constructed). */
class FatigueTest {
    private fun card(id: String, vararg fx: CardEffect) = Card(id = id, name = id, description = "", cost = 0, effects = fx.toList())
    private fun tired(vararg deck: Card) = PlayerState(castleHP = 50, wallHP = 15, fatigueOn = true).also { it.deck.addAll(deck) }

    @Test fun bezPravidlaPrazdnyBalicekNicNedela() {
        val p = PlayerState(castleHP = 50, wallHP = 15)
        val r = p.drawCards(3)
        assertEquals(50, p.castleHP); assertTrue(r.traps.isEmpty()); assertEquals(0, p.fatigueNext)
    }

    @Test fun rosteODveAObchaziHradby() {
        val p = tired()
        assertEquals(2, p.fatigueNext)
        repeat(3) { p.drawCards(1) }
        assertEquals(50 - 2 - 4 - 6, p.castleHP)
        assertEquals(15, p.wallHP)
        assertEquals(8, p.fatigueNext)
        assertTrue("nejde do odhozených ani do ruky", p.discardPile.isEmpty() && p.hand.isEmpty())
    }

    @Test fun nejdrivKartyPakUnava() {
        val p = tired(card("a"))
        assertEquals("v balíčku ještě karta je", 0, p.fatigueNext)
        assertEquals(2 + 4, p.fatigueCost(3))
        val r = p.drawCards(3)
        assertEquals(1, p.hand.size)
        assertEquals(listOf("FATIGUE_2", "FATIGUE_4"), r.traps.map { it.id })
        assertTrue(r.traps.all { it.isFatigue })
        assertEquals(44, p.castleHP)
    }

    @Test fun neprurznaMagieJiNezastavi() {
        val p = tired(); p.addAura(AURA_WARD, 2)
        p.drawCards(1)
        assertEquals(48, p.castleHP)
    }

    @Test fun kopieDrziPocitadlo() {
        val p = tired(); p.drawCards(2)
        val c = p.deepCopy(); c.drawCards(1)
        assertEquals(4, p.fatigue); assertEquals(6, c.fatigue); assertTrue(c.fatigueOn)
    }

    @Test fun aiSiNelizneSmrt() {
        val ai = tired().also { it.castleHP = 3; it.fatigue = 4; it.wallHP = 40 }
        val me = tired(card("x"), card("y"))
        ai.hand.add(card("liz", CardEffect.DrawCard(2)))
        assertFalse(aiChooseAction(ai, me, 100, 100) is AiAction.Play)
    }
}
