package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Karty zařazené během dolízávání musí počítat s cenou těch, které už čekají. */
class PlayQueueTest {
    private fun card(id: String, cost: Int, type: ResourceType = ResourceType.ATTACK, combo: Boolean = true) =
        Card(id = id, name = id, description = "", cost = cost, costType = type, effects = emptyList(), isCombo = combo)
    private val res = mapOf(ResourceType.ATTACK to 5, ResourceType.MAGIC to 2)

    @Test fun waitingCardsAreAlreadyPaidFor() {
        val first = card("a", 3)
        assertTrue(PlayQueue.accepts(first, res, emptyList()))
        assertEquals(2, PlayQueue.left(res, listOf(first))[ResourceType.ATTACK])
        assertTrue(PlayQueue.accepts(card("b", 2), res, listOf(first)))
        assertFalse(PlayQueue.accepts(card("c", 3), res, listOf(first)))
        assertTrue(PlayQueue.accepts(card("d", 2, ResourceType.MAGIC), res, listOf(first)))
    }

    @Test fun nothingFollowsCardThatEndsTurn() {
        val end = card("a", 1, combo = false)
        assertTrue(PlayQueue.accepts(end, res, emptyList()))
        assertFalse(PlayQueue.accepts(card("b", 1), res, listOf(end)))
    }

    @Test fun sameCardIsNotQueuedTwice() {
        val a = card("a", 1)
        assertFalse(PlayQueue.accepts(a, res, listOf(a)))
    }
}
