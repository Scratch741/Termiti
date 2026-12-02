package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Test

/** ✓/✗ u Průlomu: útok 7 zasáhne hrad, jen když má soupeř hradby nižší než 7. */
class BreakthroughConditionTest {
    private val prulom = Card(
        id = "144_a", name = "Průlom", description = "",
        cost = 3, costType = ResourceType.ATTACK,
        effects = listOf(CardEffect.AttackPlayer(7), CardEffect.Breakthrough(1))
    )
    private fun met(oppWall: Int?) = cardConditionMet(prulom, emptyMap(), 10, 20, emptyMap(), null, oppWall)

    @Test fun lowWallMeansHit() = assertEquals(true, met(6))
    @Test fun equalWallAbsorbsAttack() = assertEquals(false, met(7))
    @Test fun highWallAbsorbsAttack() = assertEquals(false, met(20))
    @Test fun unknownWallShowsNothing() = assertEquals(null, met(null))
}
