package com.example.termiti

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * AI a aury: pod Ochromením (útoky −3) nehraje útok, který nic neudělá, a Hvězdnou observatoř
 * nehraje s plnou rukou (líz navíc by karty spálil).
 */
class AiAuraAwarenessTest {
    private fun raid(id: String = "C43_a") = Card(
        id = id, name = "Nájezd", description = "", cost = 1, costType = ResourceType.ATTACK, isCombo = true,
        effects = listOf(CardEffect.AttackPlayer(2), CardEffect.NextCardIsCombo)
    )
    private fun quick(id: String = "001_a") = Card(
        id = id, name = "Rychlý útok", description = "", cost = 2, costType = ResourceType.ATTACK, isCombo = true,
        effects = listOf(CardEffect.AttackPlayer(6))
    )
    private fun observatory(id: String = "162_a") = Card(
        id = id, name = "Hvězdná observatoř", description = "", cost = 3, costType = ResourceType.MAGIC,
        effects = listOf(CardEffect.AddAura(AURA_OBSERVATORY, 3, 1))
    )
    private fun filler(i: Int) = Card(
        id = "f_$i", name = "Výplň", description = "", cost = 30, costType = ResourceType.STONES,
        effects = listOf(CardEffect.BuildCastle(20))
    )
    private fun ai(vararg hand: Card, crippled: Int = 0) = PlayerState(castleHP = 30, wallHP = 10).also {
        it.resources[ResourceType.ATTACK] = 3; it.resources[ResourceType.MAGIC] = 5
        it.hand.addAll(hand); it.damageMalusTurn = crippled
        repeat(10) { i -> it.deck.add(filler(100 + i)) }
    }
    private fun opponent() = PlayerState(castleHP = 30, wallHP = 0).also { repeat(10) { i -> it.deck.add(filler(200 + i)) } }

    @Test fun crippledAiDoesNotWasteTwoDamageAttack() {
        val r = raid()
        val action = aiChooseAction(ai(r, crippled = 3), opponent())
        assertFalse("pod Ochromením útok 2 → 0, AI ho nemá hrát: $action", action == AiAction.Play(r))
    }

    @Test fun aiPlaysRaidWithoutCurse() {
        val r = raid()
        assertTrue(aiChooseAction(ai(r), opponent()) == AiAction.Play(r))
    }

    @Test fun crippledAiStillPlaysStrongAttack() {
        val q = quick()
        assertTrue(aiChooseAction(ai(q, crippled = 3), opponent()) == AiAction.Play(q))
    }

    @Test fun observatoryNotPlayedWithFullHand() {
        val o = observatory()
        val hand = arrayOf(o) + Array(6) { filler(it) }
        val action = aiChooseAction(ai(*hand), opponent())
        assertFalse("s plnou rukou by observatoř spálila karty: $action", action == AiAction.Play(o))
    }

    @Test fun observatoryPlayedWithSmallHand() {
        val o = observatory()
        assertTrue(aiChooseAction(ai(o, filler(1)), opponent()) == AiAction.Play(o))
    }
}
