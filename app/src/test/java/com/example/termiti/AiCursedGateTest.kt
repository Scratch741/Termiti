package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** AI a soupeřova Prokletá brána: slabý útok za kletbu nestojí, silný ano. */
class AiCursedGateTest {
    private fun attack(id: String, dmg: Int, cost: Int = 2, combo: Boolean = false) = Card(
        id = id, name = "Útok $dmg", description = "", cost = cost, costType = ResourceType.ATTACK, isCombo = combo,
        effects = listOf(CardEffect.AttackPlayer(dmg))
    )
    private fun filler(i: Int) = Card(
        id = "f_$i", name = "Výplň", description = "", cost = 30, costType = ResourceType.STONES,
        effects = listOf(CardEffect.BuildCastle(20))
    )
    private fun ai(vararg hand: Card) = PlayerState(castleHP = 40, wallHP = 10).also {
        it.resources[ResourceType.ATTACK] = 6
        it.hand.addAll(hand); repeat(10) { i -> it.deck.add(filler(100 + i)) }
    }
    private fun opponent(castle: Int = 40, gate: Boolean = true, fired: Boolean = false) = PlayerState(castleHP = castle, wallHP = 10).also {
        repeat(10) { i -> it.deck.add(filler(200 + i)) }
        if (gate) it.addAura(AURA_CURSED_GATE, 2, 1)
        it.gateFired = fired
    }

    private val weak = attack("a_slaby", 6)

    @Test fun weakAttackWaitsBehindGate() = repeat(20) {
        assertNotEquals(AiAction.Play(weak), aiChooseAction(ai(weak), opponent()))
    }

    @Test fun weakAttackIsPlayedWithoutGateOrAfterItFired() = repeat(20) {
        assertEquals(AiAction.Play(weak), aiChooseAction(ai(weak), opponent(gate = false)))
        assertEquals(AiAction.Play(weak), aiChooseAction(ai(weak), opponent(fired = true)))
    }

    @Test fun strongAttackIsWorthTheCurse() = repeat(20) {
        val strong = attack("a_silny", 16, cost = 5)
        assertEquals(AiAction.Play(strong), aiChooseAction(ai(strong), opponent()))
    }

    @Test fun severalComboAttacksTogetherAreWorthIt() = repeat(20) {
        val hand = Array(3) { attack("a_combo$it", 6, combo = true) }
        assertNotEquals(AiAction.Wait, aiChooseAction(ai(*hand), opponent()))
    }

    @Test fun lethalAttackIgnoresGate() = repeat(20) {
        assertEquals(AiAction.Play(weak), aiChooseAction(ai(weak), opponent(castle = 5).also { it.wallHP = 0 }))
    }
}
