package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Efekty karet z 0.10.5: Živá hradba, Nekromant, Neprůrazná magie (aura), Kámen mudrců, Hydra. */
class NewEffects0105Test {
    private fun card(id: String) = Card(id = id, name = id, description = "", cost = 0, costType = ResourceType.MAGIC, effects = emptyList())

    @Test fun wallStrikeHitsWallThenCastleAndDropsOwnWall() {
        val me = PlayerState(castleHP = 30, wallHP = 25); val opp = PlayerState(castleHP = 30, wallHP = 10)
        applyEffects(listOf(CardEffect.WallStrike), me, opp, emptyList())
        assertEquals(0, me.wallHP); assertEquals(0, opp.wallHP); assertEquals(15, opp.castleHP)
    }

    @Test fun resourcePerWallGivesOnePerFive() {
        val me = PlayerState(wallHP = 23); me.resources[ResourceType.STONES] = 1
        applyEffects(listOf(CardEffect.ResourcePerWall(ResourceType.STONES, 5)), me, PlayerState(), emptyList())
        assertEquals(5, me.resources[ResourceType.STONES])
    }

    @Test fun necromancerCountsDiscardPile() {
        val me = PlayerState(); repeat(12) { me.discardPile.add(card("x$it")) }
        val opp = PlayerState(castleHP = 30, wallHP = 5)
        applyEffects(listOf(CardEffect.AttackPerDiscard()), me, opp, emptyList())
        assertEquals(0, opp.wallHP); assertEquals(23, opp.castleHP)
    }

    @Test fun wardBlocksAllLossesUntilOwnersNextTurn() {
        val me = PlayerState(castleHP = 30, wallHP = 10); val opp = PlayerState(castleHP = 30, wallHP = 10)
        applyEffects(listOf(CardEffect.Ward(1)), me, opp, emptyList())
        assertTrue(me.warded)
        // Soupeř útočí, krade hrad, boří hradbu, Průlom nelíže
        applyEffects(listOf(CardEffect.AttackPlayer(20), CardEffect.AttackCastle(5), CardEffect.StealCastle(4),
            CardEffect.AttackWall(8), CardEffect.Breakthrough(1)), opp, me, emptyList())
        assertEquals(30, me.castleHP); assertEquals(10, me.wallHP); assertEquals(30, opp.castleHP); assertFalse(opp.brokeThrough)
        // Stavět se dál smí
        applyEffects(listOf(CardEffect.BuildCastle(3)), me, opp, emptyList()); assertEquals(33, me.castleHP)
        // Začátek mého tahu → aura zmizí
        me.generateResources(); assertFalse(me.warded)
        applyEffects(listOf(CardEffect.AttackCastle(5)), opp, me, emptyList()); assertEquals(28, me.castleHP)
    }

    @Test fun aurasCapAtThreeAndRefresh() {
        val p = PlayerState()
        p.addAura("A", 1); p.addAura("B", 2); p.addAura("C", 1); p.addAura("A", 3)
        assertEquals(3, p.auras.size); assertEquals(3, p.auras.first { it.kind == "A" }.turnsLeft)
        // plná místa: nový druh propadne, stávající zůstanou
        assertFalse(p.addAura("D", 1))
        assertEquals(listOf("A", "B", "C"), p.auras.map { it.kind })
    }

    @Test fun convertMovesWholeStock() {
        val p = PlayerState(); p.resources[ResourceType.MAGIC] = 9; p.resources[ResourceType.CHAOS] = 2
        convertResource(p, ResourceType.MAGIC, ResourceType.CHAOS)
        assertEquals(0, p.resources[ResourceType.MAGIC]); assertEquals(11, p.resources[ResourceType.CHAOS])
    }

    @Test fun bestConvertMakesExpensiveCardPlayable() {
        val p = PlayerState(); p.resources[ResourceType.MAGIC] = 8; p.resources[ResourceType.ATTACK] = 1
        p.hand.add(Card(id = "a", name = "a", description = "", cost = 7, costType = ResourceType.ATTACK, effects = emptyList()))
        assertEquals(ResourceType.MAGIC to ResourceType.ATTACK, bestConvert(p))
    }

    @Test fun hydraDiscardShufflesThreeHeads() {
        val head = Card(id = "155", name = "Hlava hydry", description = "", cost = 2, costType = ResourceType.ATTACK,
            effects = listOf(CardEffect.AttackPlayer(8)), isCombo = true, isPlaceholder = true)
        val me = PlayerState()
        applyEffects(listOf(CardEffect.AddCardsToDeck("155", 3)), me, PlayerState(), listOf(head))
        assertEquals(3, me.deck.count { it.baseId == "155" })
    }
}
