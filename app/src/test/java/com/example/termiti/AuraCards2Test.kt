package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Druhá vlna aur (Strážní oheň, Kovárna, Observatoř, Propadlina, Ochromení) a rozhodnutí Válečná rada / Kronikář věků. */
class AuraCards2Test {
    private fun startTurn(p: PlayerState, opp: PlayerState): List<Aura> = p.generateResources().also { applyAuraTicks(it, p, opp) }
    private fun card(id: String, cost: Int = 3) = Card(id = id, name = id, description = "", cost = cost, costType = ResourceType.MAGIC, effects = listOf(CardEffect.AttackPlayer(1)))

    @Test fun bonfireAndForgeTickOnOwner() {
        val me = PlayerState(castleHP = 20); val opp = PlayerState()
        applyEffects(listOf(CardEffect.BuildCastle(3), CardEffect.AddAura(AURA_BONFIRE, 2, 3), CardEffect.AddAura(AURA_FORGE, 3, 3)), me, opp, emptyList())
        assertEquals(23, me.castleHP)
        val atk0 = me.resources[ResourceType.ATTACK] ?: 0
        repeat(3) { startTurn(me, opp) }
        assertEquals(29, me.castleHP)                                    // oheň jen 2 kola
        val mines = me.mines[ResourceType.ATTACK] ?: 0
        assertEquals(atk0 + 3 * 3 + 3 * mines, me.resources[ResourceType.ATTACK])
        assertTrue(me.auras.isEmpty())
    }

    @Test fun observatoryReportsExtraDrawForThreeTurns() {
        val me = PlayerState(); val opp = PlayerState()
        applyEffects(listOf(CardEffect.AddAura(AURA_OBSERVATORY, 3, 1)), me, opp, emptyList())
        assertEquals(listOf(1, 1, 1, 0), List(4) { auraExtraDraw(startTurn(me, opp)) })
    }

    @Test fun sinkholeErodesOpponentWallsAndRespectsWard() {
        val me = PlayerState(); val opp = PlayerState(castleHP = 40, wallHP = 15)
        applyEffects(listOf(CardEffect.AttackCastle(6), CardEffect.AddAura(AURA_SINKHOLE, 3, 6, onOpponent = true)), me, opp, emptyList())
        assertEquals(34, opp.castleHP); assertEquals(AURA_SINKHOLE, opp.auras.single().kind)
        startTurn(opp, me); assertEquals(9, opp.wallHP)
        // Neprůrazná magie platí jen do začátku vlastního tahu → při tiku kletby už vypršela (jako u Moru)
        opp.addAura(AURA_WARD, 1)
        startTurn(opp, me); assertEquals(3, opp.wallHP)
        startTurn(opp, me); assertEquals(0, opp.wallHP)                 // hradby nejdou pod 0
    }

    @Test fun crippleWeakensAttacksButNeverHeals() {
        val me = PlayerState(); val opp = PlayerState(castleHP = 40, wallHP = 10)
        applyEffects(listOf(CardEffect.AddAura(AURA_CRIPPLE, 2, 3, onOpponent = true)), me, opp, emptyList())
        startTurn(opp, me)
        val wall = me.wallHP
        applyEffects(listOf(CardEffect.AttackPlayer(8)), opp, me, emptyList())
        assertEquals(wall - 5, me.wallHP)                                // 8 − 3
        applyEffects(listOf(CardEffect.AttackPlayer(2)), opp, me, emptyList())
        assertEquals(wall - 5, me.wallHP)                                // 2 − 3 → 0, hradby nepřibudou
        startTurn(opp, me); startTurn(opp, me)
        applyEffects(listOf(CardEffect.AttackPlayer(4)), opp, me, emptyList())
        assertEquals(wall - 9, me.wallHP)                                // po 2 kolech bez postihu
    }

    /** Rozbahněná cesta: vlastní druh, sčítá se s Ochromením, drží do konce tahu a Očista vrátí jen její postih. */
    @Test fun mudRunsBesideCripple() {
        val me = PlayerState(); val opp = PlayerState(castleHP = 40, wallHP = 10)
        applyEffects(listOf(CardEffect.AddAura(AURA_CRIPPLE, 2, 3, onOpponent = true), CardEffect.AddAura(AURA_MUD, 2, 2, onOpponent = true)), me, opp, emptyList())
        assertEquals(listOf(AURA_CRIPPLE to 3, AURA_MUD to 2), opp.auras.map { it.kind to it.amount })
        startTurn(opp, me); startTurn(opp, me)
        assertEquals(5, opp.damageMalus)
        val mud = opp.auras.first { it.kind == AURA_MUD }
        assertEquals(0, mud.turnsLeft)
        undoTurnBonus(opp, mud)
        assertEquals(3, opp.damageMalus)
    }

    @Test fun crippleAppliesToCampTickToo() {
        val me = PlayerState(); val opp = PlayerState(castleHP = 40, wallHP = 0)
        opp.addAura(AURA_CAMP, 2, 5); opp.addAura(AURA_CRIPPLE, 2, 3)
        val before = me.castleHP; val wall = me.wallHP
        startTurn(opp, me)
        assertEquals(2, (before - me.castleHP) + (wall - me.wallHP))   // tábor 5 − 3
    }

    @Test fun warCouncilPicksLethalAttackElseWalls() {
        val fx = CardEffect.DecisionChooseEffect(listOf(listOf(CardEffect.AttackPlayer(6)), listOf(CardEffect.BuildWall(8)), listOf(CardEffect.AddResource(ResourceType.ATTACK, 5))))
        assertEquals(0, bestEffectOption(fx, PlayerState(wallHP = 30), PlayerState(castleHP = 5, wallHP = 0)))
        assertEquals(1, bestEffectOption(fx, PlayerState(wallHP = 0), PlayerState(castleHP = 50, wallHP = 20)))
    }

    @Test fun chroniclerShufflesCopiesIntoDeck() {
        val me = PlayerState(); me.deck.clear(); repeat(5) { me.deck.add(card("001_$it", 1)) }
        val big = card("154", 6); me.discardPile.add(card("002", 1)); me.discardPile.add(big)
        val pick = bestChronicle(me, null)!!
        assertEquals("154", pick.id)
        shuffleCopiesIntoDeck(me, pick, 2)
        assertEquals(7, me.deck.size); assertEquals(2, me.deck.count { it.baseId == "154" && it.isGenerated })
        assertEquals(2, me.discardPile.size)                             // originál zůstává v odhazovacím balíčku
    }

    @Test fun bloodMoonStaysAtZeroUntilEndOfTurn() {
        val me = PlayerState(); val opp = PlayerState()
        me.addAura(AURA_BLOOD_MOON, 2, 3); me.addAura(AURA_CAMP, 1, 5)
        startTurn(me, opp); startTurn(me, opp)
        assertEquals(listOf(Aura(AURA_BLOOD_MOON, 0, 3)), me.auras)   // tábor zmizel, měsíc platí do konce tahu
        assertEquals(3, me.attackBonus)
        me.expireAuras()
        assertTrue(me.auras.isEmpty())
    }

    @Test fun dispellingTickedMoonRemovesThisTurnBonus() {
        val me = PlayerState(); val opp = PlayerState()
        me.addAura(AURA_BLOOD_MOON, 1, 3); startTurn(me, opp)
        assertEquals(3, me.attackBonus)
        dispelChosenAura("__aura_me_BLOOD_MOON", me, opp)
        assertEquals(0, me.attackBonus); assertTrue(me.auras.isEmpty())
        // čerstvě zahraný měsíc (ještě netikl) bonus nemá – zrušení nic neodečte
        me.addAura(AURA_BLOOD_MOON, 2, 3); dispelChosenAura("__aura_me_BLOOD_MOON", me, opp)
        assertEquals(0, me.attackBonus)
    }
}

