package com.example.termiti

import org.junit.Assert.*
import org.junit.Test

/** Druhá fáze bosse: jednou vstane, podruhé padne. */
class BossPhaseTest {
    private fun boss() = PlayerState(castleHP = 5, wallHP = 0).also {
        it.nextPhase = BossPhase(24, 10, mapOf(ResourceType.ATTACK to 1)); it.addAura(AURA_PLAGUE, 3, 3); it.addAura(AURA_FORGE, 3, 3)
    }

    @Test fun `smrtici utok bosse jen srazi do druhe faze`() {
        val b = boss(); val me = PlayerState(); val old = GameState(playerState = me, aiState = b)
        applyEffects(listOf(CardEffect.AttackPlayer(30)), me, b, emptyList())
        assertEquals(24, b.castleHP); assertEquals(10, b.wallHP); assertTrue(b.risen); assertNull(b.nextPhase)
        assertEquals(2, b.mines[ResourceType.ATTACK])
        assertEquals(listOf(AURA_FORGE), b.auras.map { it.kind })
        assertNull(old.checkWinCondition())
        applyEffects(listOf(CardEffect.AttackPlayer(60)), me, b, emptyList())
        assertEquals(GameResult.AI_CASTLE_DESTROYED, old.checkWinCondition())
    }

    @Test fun `kletba ho take srazi a kopie nevstane za original`() {
        val b = boss(); b.castleHP = 2
        val copy = b.deepCopy(); applyAuraTicks(listOf(Aura(AURA_PLAGUE, 2, 3)), copy, PlayerState())
        assertTrue(copy.risen); assertFalse(b.risen); assertNotNull(b.nextPhase); assertEquals(2, b.castleHP)
    }

    @Test fun `bez druhe faze hrad normalne padne`() { val p = PlayerState(castleHP = 3); p.castleHP -= 5; assertEquals(-2, p.castleHP) }

    @Test fun `kazda druha faze ma obraz a text`() {
        val two = CampaignData.locations.flatMap { it.opponents }.filter { it.phase2 != null }.map { it.id }.toSet()
        assertEquals(BOSS_RISES.keys, two)
        for (f in listOf("cs", "en")) for (id in two) {
            val o = org.json.JSONObject(java.io.File("src/main/assets/lang/$f.json").readText()).getJSONObject("campaignOpponents").getJSONObject(id)
            assertTrue("$f $id", o.getJSONArray("scene").optString(riseTextIndex(id)).isNotBlank())
        }
    }
}
