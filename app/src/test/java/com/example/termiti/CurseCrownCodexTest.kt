package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Temný kodex "185", Prokletá koruna "186", Válečný kněz "187" (náhodná aura). */
class CurseCrownCodexTest {
    private fun curse(kind: String, turns: Int, amount: Int) = CardEffect.AddAura(kind, turns, amount, onOpponent = true)

    @Test fun codexAddsTurnAndCrownDoublesTick() {
        val me = PlayerState(); val opp = PlayerState(castleHP = 30)
        me.addAura(AURA_CODEX, 1, 1); me.addAura(AURA_CROWN, 1, 2)
        applyEffects(listOf(curse(AURA_PLAGUE, 3, 3)), me, opp, emptyList())
        val p = opp.auras.single()
        assertEquals(4, p.turnsLeft); assertEquals(3, p.amount)            // uložená síla je základní…
        applyAuraTicks(opp.generateResources(), opp, me, emptyList())
        assertEquals(24, opp.castleHP)                                      // …koruna ji zdvojí až při tiku
        // kletba na důl sílu nemá, jen se prodlouží
        applyEffects(listOf(curse(AURA_SHELLING, 1, 0)), me, opp, emptyList())
        assertEquals(2, opp.auras.first { it.kind == AURA_SHELLING }.turnsLeft)
    }

    @Test fun crownAlsoStrengthensCursesCastBeforeIt() {
        val me = PlayerState(); val opp = PlayerState(castleHP = 30)
        applyEffects(listOf(curse(AURA_PLAGUE, 3, 3)), me, opp, emptyList())
        me.addAura(AURA_CROWN, 1, 2)                                        // koruna až po seslání Moru
        applyAuraTicks(opp.generateResources(), opp, me, emptyList())
        assertEquals(24, opp.castleHP)
        me.auras.removeAll { it.kind == AURA_CROWN }                        // Očista zruší korunu → zpět na základní sílu
        applyAuraTicks(opp.generateResources(), opp, me, emptyList())
        assertEquals(21, opp.castleHP)
    }

    @Test fun permanentAurasDoNotExpire() {
        val me = PlayerState(); me.addAura(AURA_CODEX, 1, 1); me.addAura(AURA_CROWN, 1, 2)
        repeat(5) { me.generateResources(); me.expireAuras() }
        assertEquals(setOf(AURA_CODEX, AURA_CROWN), me.auras.map { it.kind }.toSet())
    }

    @Test fun randomCurseCardsGoToHandOrDeck() {
        val cards = listOf(
            Card("C50", "Mor", "", 4, ResourceType.CHAOS, effects = listOf(CardEffect.AttackCastle(5), curse(AURA_PLAGUE, 3, 3))),
            Card("001", "Útok", "", 2, ResourceType.ATTACK, effects = listOf(CardEffect.AttackPlayer(6))),
        )
        val me = PlayerState(); val opp = PlayerState()
        applyEffects(listOf(CardEffect.RandomCurseCards(2, toHand = true)), me, opp, cards)
        assertEquals(2, me.hand.size); assertTrue(me.hand.all { it.baseId == "C50" && it.isGenerated })
        val deck0 = me.deck.size
        applyEffects(listOf(CardEffect.RandomCurseCards(3)), me, opp, cards)
        assertEquals(deck0 + 3, me.deck.size)
    }

    @Test fun randomAuraPrefersNewKind() {
        repeat(30) {
            val me = PlayerState(); val opp = PlayerState()
            applyEffects(List(3) { CardEffect.RandomAura }, me, opp, emptyList())
            assertEquals(3, me.auras.map { it.kind }.toSet().size)
        }
    }
}
