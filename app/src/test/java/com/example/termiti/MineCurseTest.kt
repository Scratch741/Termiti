package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kletby na doly (dřív BlockMine): Dělostřelectvo, Tunely, Sabotáž, Ničení kamenolomu, Zákeřnost, Velká sabotáž. */
class MineCurseTest {
    private fun curse(kind: String, turns: Int) = CardEffect.AddAura(kind, turns, 0, onOpponent = true)

    @Test fun curseOneSkipsExactlyOneProduction() {
        val me = PlayerState(); val opp = PlayerState()
        applyEffects(listOf(curse(AURA_SHELLING, 1)), me, opp, emptyList())
        assertEquals(1, opp.mineBlockedTurns[ResourceType.STONES])
        val s0 = opp.resources[ResourceType.STONES] ?: 0; val m0 = opp.resources[ResourceType.MAGIC] ?: 0
        opp.generateResources()
        assertEquals(s0, opp.resources[ResourceType.STONES])                      // tah 1: důl kamene nevyrábí
        assertEquals(m0 + 1, opp.resources[ResourceType.MAGIC])                   // ostatní doly ano
        assertTrue(opp.auras.isEmpty())
        opp.generateResources()
        assertEquals(s0 + 1, opp.resources[ResourceType.STONES])                  // tah 2: zase vyrábí
    }

    @Test fun greatSabotageIsOneCurseBlockingTwoMines() {
        val me = PlayerState(); val opp = PlayerState()
        applyEffects(listOf(curse(AURA_GREAT_SABOTAGE, 3)), me, opp, emptyList())
        assertEquals(1, opp.auras.size)
        assertEquals(3, opp.mineBlockedTurns[ResourceType.MAGIC]); assertEquals(3, opp.mineBlockedTurns[ResourceType.STONES])
        val atk0 = opp.resources[ResourceType.ATTACK] ?: 0
        val m0 = opp.resources[ResourceType.MAGIC] ?: 0; val s0 = opp.resources[ResourceType.STONES] ?: 0
        repeat(3) { opp.generateResources() }
        assertEquals(m0, opp.resources[ResourceType.MAGIC]); assertEquals(s0, opp.resources[ResourceType.STONES])
        assertEquals(atk0 + 3, opp.resources[ResourceType.ATTACK])
        opp.generateResources()
        assertEquals(m0 + 1, opp.resources[ResourceType.MAGIC]); assertEquals(s0 + 1, opp.resources[ResourceType.STONES])
    }

    @Test fun chaosCrisisFreezesAllMinesForTwoTurns() {
        val me = PlayerState(); val opp = PlayerState()
        opp.mines[ResourceType.CHAOS] = 1
        val f = listOf("src/main/assets/cards.json", "app/src/main/assets/cards.json").map { java.io.File(it) }.first { it.exists() }
        val crisis = CardRepository.parseCardsJson(f.readText()).first { it.id == "C09" }
        applyEffects(crisis.effects, me, opp, emptyList())
        assertEquals(listOf(AURA_FREEZE), opp.auras.map { it.kind })
        val r0 = ResourceType.values().associateWith { opp.resources[it] ?: 0 }
        repeat(2) { opp.generateResources() }
        for (t in ResourceType.values()) assertEquals(t.name, r0[t], opp.resources[t] ?: 0)   // 2 tahy nic
        opp.generateResources()
        for (t in ResourceType.values()) assertEquals(t.name, r0[t]!! + (opp.mines[t] ?: 0), opp.resources[t] ?: 0)
    }

    @Test fun differentCursesOnSameMineRunSideBySideAndSameKindRefreshes() {
        val me = PlayerState(); val opp = PlayerState()
        applyEffects(listOf(curse(AURA_SHELLING, 1), curse(AURA_QUARRY_WRECK, 2)), me, opp, emptyList())
        assertEquals(2, opp.auras.size); assertEquals(2, opp.mineBlockedTurns[ResourceType.STONES])
        applyEffects(listOf(curse(AURA_QUARRY_WRECK, 2)), me, opp, emptyList())   // stejná kletba jen obnoví
        assertEquals(2, opp.auras.size)
    }

    @Test fun curseFizzlesWhenSlotsAreFullAndCleanseRemovesIt() {
        val me = PlayerState(); val opp = PlayerState()
        // 3 aury + 3 kletby zvlášť: plné aury kletbu nezablokují, plné kletby ano
        opp.addAura(AURA_BONFIRE, 2, 3); opp.addAura(AURA_FORGE, 3, 3); opp.addAura(AURA_SHRINE, 3, 3)
        org.junit.Assert.assertFalse(opp.addAura(AURA_QUARRY, 3, 3))
        opp.addAura(AURA_PLAGUE, 3, 3); opp.addAura(AURA_BLEED, 2, 2); opp.addAura(AURA_LEECH, 3, 2)
        assertEquals(6, opp.auras.size)
        applyEffects(listOf(curse(AURA_SABOTAGE, 2)), me, opp, emptyList())
        assertEquals(listOf(AURA_BONFIRE, AURA_FORGE, AURA_SHRINE, AURA_PLAGUE, AURA_BLEED, AURA_LEECH), opp.auras.map { it.kind })
        assertTrue(opp.mineBlockedTurns.isEmpty())
        val opp2 = PlayerState()
        applyEffects(listOf(curse(AURA_TREACHERY, 2)), me, opp2, emptyList())
        assertTrue(AURA_TREACHERY in CURSE_AURAS)
        applyEffects(listOf(CardEffect.CleanseCurses), opp2, me, emptyList())
        assertTrue(opp2.auras.isEmpty())
    }
}
