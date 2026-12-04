package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Karty s trvajícím efektem: Cech stavitelů, Polní tábor, Krvavý měsíc, Mor. */
class AuraCardsTest {
    /** Začátek tahu [p] (jako ve hře: generateResources + applyAuraTicks). */
    private fun startTurn(p: PlayerState, opp: PlayerState) = applyAuraTicks(p.generateResources(), p, opp)

    @Test fun masonsBuildWallAtStartOfNextThreeTurns() {
        val me = PlayerState(wallHP = 0); val opp = PlayerState()
        applyEffects(listOf(CardEffect.AddAura(AURA_MASONS, 3, 6)), me, opp, emptyList())
        assertEquals(0, me.wallHP)
        repeat(3) { startTurn(me, opp) }
        assertEquals(18, me.wallHP); assertTrue(me.auras.isEmpty())
        startTurn(me, opp); assertEquals(18, me.wallHP)
    }

    @Test fun campAttacksTwiceAndRespectsWard() {
        val me = PlayerState(); val opp = PlayerState(castleHP = 30, wallHP = 3)
        applyEffects(listOf(CardEffect.AttackPlayer(5), CardEffect.AddAura(AURA_CAMP, 2, 5)), me, opp, emptyList())
        assertEquals(0, opp.wallHP); assertEquals(28, opp.castleHP)
        startTurn(me, opp); assertEquals(23, opp.castleHP)
        opp.addAura(AURA_WARD, 1)
        startTurn(me, opp); assertEquals(23, opp.castleHP)   // Neprůrazná magie útok zastaví
        assertTrue(me.auras.isEmpty())
    }

    @Test fun bloodMoonAddsToAttacksInNextTwoTurns() {
        val me = PlayerState(); val opp = PlayerState(castleHP = 60, wallHP = 0)
        applyEffects(listOf(CardEffect.AttackPlayer(8), CardEffect.AddAura(AURA_BLOOD_MOON, 2, 3)), me, opp, emptyList())
        assertEquals(52, opp.castleHP)                       // vlastní útok karty bez bonusu
        applyEffects(listOf(CardEffect.AttackPlayer(4)), me, opp, emptyList()); assertEquals(48, opp.castleHP)   // aura se spouští až na začátku tahu
        startTurn(me, opp); applyEffects(listOf(CardEffect.AttackPlayer(4), CardEffect.AttackPlayer(4)), me, opp, emptyList()); assertEquals(34, opp.castleHP)
        startTurn(me, opp); applyEffects(listOf(CardEffect.AttackPlayer(4)), me, opp, emptyList()); assertEquals(27, opp.castleHP)
        // Poškození +3 platí i pro přímé poškození hradu (od 2026-12-04)
        applyEffects(listOf(CardEffect.AttackCastle(5)), me, opp, emptyList()); assertEquals(19, opp.castleHP)
        startTurn(me, opp); applyEffects(listOf(CardEffect.AttackPlayer(4)), me, opp, emptyList()); assertEquals(15, opp.castleHP)
        assertEquals(2, me.auraTickSeq)
    }

    @Test fun plagueHitsOpponentCastleAtStartOfTheirTurns() {
        val me = PlayerState(); val opp = PlayerState(castleHP = 30, wallHP = 20)
        applyEffects(listOf(CardEffect.AttackCastle(5), CardEffect.AddAura(AURA_PLAGUE, 3, 3, onOpponent = true)), me, opp, emptyList())
        assertEquals(25, opp.castleHP); assertTrue(me.auras.isEmpty()); assertEquals(AURA_PLAGUE, opp.auras.single().kind)
        startTurn(me, opp); assertEquals(25, opp.castleHP)   // můj tah – mor nic
        repeat(3) { startTurn(opp, me) }
        assertEquals(16, opp.castleHP); assertEquals(20, opp.wallHP); assertTrue(opp.auras.isEmpty())
    }

    @Test fun refreshKeepsHigherAmountAndTurns() {
        val p = PlayerState()
        p.addAura(AURA_CAMP, 1, 5); p.addAura(AURA_CAMP, 2, 3)
        assertEquals(Aura(AURA_CAMP, 2, 5), p.auras.single())
    }

    @Test fun scoutRemovesRandomEnemyBuffButNotMyCurse() {
        val me = PlayerState(); val opp = PlayerState()
        opp.addAura(AURA_PLAGUE, 3, 3)
        applyEffects(listOf(CardEffect.DispelRandomAura), me, opp, emptyList())
        assertEquals(1, opp.auras.size)                      // kletba zůstala
        opp.addAura(AURA_CAMP, 2, 5)
        applyEffects(listOf(CardEffect.DispelRandomAura), me, opp, emptyList())
        assertEquals(listOf(AURA_PLAGUE), opp.auras.map { it.kind })
    }

    @Test fun cleansingRemovesChosenAuraOnEitherSide() {
        val me = PlayerState(); val opp = PlayerState()
        me.addAura(AURA_PLAGUE, 3, 3); opp.addAura(AURA_CAMP, 2, 5)
        dispelChosenAura("__aura_me_PLAGUE", me, opp); assertTrue(me.auras.isEmpty())
        dispelChosenAura("__aura_opp_CAMP", me, opp); assertTrue(opp.auras.isEmpty())
        // AI: zruší silnější z (soupeřova posila, moje kletba)
        me.addAura(AURA_PLAGUE, 3, 3); opp.addAura(AURA_BLOOD_MOON, 2, 3)
        assertEquals("__aura_opp_BLOOD_MOON", bestDispel(me, opp))
    }
}
