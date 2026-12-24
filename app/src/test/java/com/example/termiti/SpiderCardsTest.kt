package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Obří pavouk "198", Pavoučí síť "199" a hodnoty / poznámky zahraných karet v logu. */
class SpiderCardsTest {
    private val spider = Card("198", "Obří pavouk", "", 4, ResourceType.ATTACK, effects = listOf(CardEffect.AttackPlayer(9),
        CardEffect.ConditionalEffect(Condition.OpponentCursed, CardEffect.AttackPlayer(7))))

    @Test fun spiderBitesTwiceOnlyCursedOpponent() {
        for ((cursed, dmg) in listOf(false to 9, true to 16)) {
            val me = PlayerState(); val opp = PlayerState(castleHP = 40, wallHP = 0)
            if (cursed) opp.addAura(AURA_MUD, 1, 2) else opp.addAura(AURA_FORGE, 1, 2)
            applyEffects(spider.effects, me, opp, emptyList())
            assertEquals(40 - dmg, opp.castleHP)
            assertEquals(cursed, cardConditionMet(spider, emptyMap(), 0, 30, oppCursed = opp.cursed))
        }
    }

    @Test fun webLastsOneTurnAfterTick() {
        val p = PlayerState(); p.addAura(AURA_WEB, 2, 1)
        assertFalse(p.webbedTurn); applyAuraBonuses(p.generateResources(), p); assertTrue(p.webbedTurn)
        assertTrue(p.deepCopy().webbedTurn)
    }

    @Test fun necromancerKeepsItsValue() {
        val necro = Card("X1", "N", "", 5, ResourceType.MAGIC, effects = listOf(CardEffect.AttackPerDiscard()))
        val p = PlayerState(); repeat(7) { p.discardPile.add(spider.copy(id = "198_$it")) }
        assertEquals(" **(7)**", necro.withPlayedValue(p, 0).playedValue)
        p.damageMalusTurn = 3
        assertEquals(" **(4)**", necro.withPlayedValue(p, 0).playedValue)
        assertNull(spider.withPlayedValue(p, 0).playedValue)
    }

    @Test fun snapshotNamesOnlyNewCurses() {
        val card = Card("184", "Sinister", "", 9, ResourceType.CHAOS, effects = List(2) { CardEffect.RandomCurse })
        val me = PlayerState(); val opp = PlayerState(); opp.addAura(AURA_HEX, 2, 1)
        val s = PlaySnapshot(me, opp); applyEffects(card.effects, me, opp, emptyList())
        val c = s.casts(card, opp)
        assertEquals(2, c.size)   // + HEX = 3 místa pro aury a kletby
        assertFalse(AURA_HEX in c); assertTrue(s.gate(me).isEmpty())
    }
}
