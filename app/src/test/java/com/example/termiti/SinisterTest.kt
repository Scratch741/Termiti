package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Test

/** Sinister "184": náhodná kletba volí přednostně druh, který soupeř ještě nemá → 3 různé kletby. */
class SinisterTest {
    @Test fun threeRandomCursesAreDistinct() {
        repeat(50) {
            val me = PlayerState(); val opp = PlayerState()
            applyEffects(List(3) { CardEffect.RandomCurse }, me, opp, emptyList())
            assertEquals(3, opp.auras.size)
            assertEquals(3, opp.auras.map { it.kind }.toSet().size)
        }
    }
}
