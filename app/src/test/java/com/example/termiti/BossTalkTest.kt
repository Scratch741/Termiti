package com.example.termiti

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BossTalkTest {
    private val all = CampaignData.locations.flatMap { it.opponents }
    private val hp = BattleHp(30, 10, 30, 10)

    @Test fun `kazdy souper ma repliky v obou jazycich`() {
        for (code in listOf("cs", "en")) {
            val t = JSONObject(File("src/main/assets/lang/$code.json").readText()).getJSONObject("campaignOpponents")
            for (o in all) {
                val a = t.getJSONObject(o.id).getJSONArray("lines")
                assertEquals("$code ${o.id}", if (o.phase2 != null) BossCue.entries.size else BossCue.RISE.ordinal, a.length())
                for (i in 0 until a.length()) assertTrue("$code ${o.id}: ${a.getString(i)}", a.getString(i).length in 1..64)
            }
        }
    }

    @Test fun `karta s hlaskou je v balicku soupere`() {
        assertEquals(all.map { it.id }.toSet(), BOSS_CARDS.keys)
        for (o in all) {
            assertTrue("${o.id}: ${BOSS_CARDS[o.id]}", BOSS_CARDS[o.id] in o.deckCardCounts)
            // Kdo má vlastní bossovskou kartu, mluví k ní
            if (o.deckCardCounts.keys.any { it.startsWith("B") }) assertTrue(o.id, BOSS_CARDS.getValue(o.id).startsWith("B"))
        }
    }

    @Test fun `velka rana patri tomu, kdo ji dostal`() {
        val r = BossTalkRules("gob_bash")
        assertEquals(BossCue.HIT, r.onHp(hp, hp.copy(myCastle = 24)))
        assertEquals(BossCue.HURT, r.onHp(hp, hp.copy(bossWall = 0, bossCastle = 29)))
        assertNull(r.onHp(hp, hp.copy(myCastle = 27, bossCastle = 40)))
    }

    @Test fun `hlaska ke karte jen kdyz ji zahraje boss`() {
        val r = BossTalkRules("gob_bash")
        assertEquals(BossCue.CARD, r.onCard("B01", played = true, mine = false))
        assertNull(r.onCard("B01", played = false, mine = false))
        assertNull(r.onCard("B01", played = true, mine = true))
        assertNull(r.onCard("003", played = true, mine = false))
    }

    @Test fun `replika zazni jednou a bezne maji rozestup`() {
        val r = BossTalkRules("gob_bash")
        assertTrue(r.say(BossCue.START, 0))
        assertFalse(r.say(BossCue.HIT, 1_000))
        assertTrue(r.say(BossCue.CARD, 1_000))      // karta a smrt nečekají
        assertTrue(r.say(BossCue.HIT, 1_000 + BossTalkRules.GAP_MS))
        assertFalse(r.say(BossCue.HIT, 100_000))
        assertTrue(r.say(BossCue.DEATH, 1_001 + BossTalkRules.GAP_MS))
    }
}
