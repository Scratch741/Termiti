package com.example.termiti

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Archmág: nejdřív doletí líznuté karty, až pak se zlevní ruka – i když před ním ještě běží jiná karta. */
class HandDrawOrderTest {
    @After fun cleanUp() { BattleFxClock.pending = 0; BattleFxClock.clear(); BattleFxClock.handDraw = null; HandPrices.release() }

    /** Líznutí čeká na předchozí kartu, ale ne na konec Archmágovy animace (ta čeká na karty). */
    @Test fun drawStartsOnceTheEffectWantsCards() = runBlocking {
        BattleFxClock.clear(); BattleFxClock.acting = false
        BattleFxClock.pending = 2          // Magie dobíhá, Archmág čeká ve frontě
        val draw = HandDraw(); var started = false
        val job = launch { BattleFxClock.awaitIdle(draw = draw); started = true }
        delay(300)
        assertFalse("líznutí předběhlo předchozí kartu", started)
        BattleFxClock.pending = 1          // Archmág hraje a čeká na karty
        draw.wanted = true
        assertNotNull("líznutí čeká na animaci, která čeká na něj", withTimeoutOrNull(2000) { job.join() })
        assertEquals(1, BattleFxClock.pending)
    }

    /** Ostatní lízací karty dál čekají na konec všech animací. */
    @Test fun otherDrawsStillWaitForAllAnimations() = runBlocking {
        BattleFxClock.clear(); BattleFxClock.acting = false
        BattleFxClock.pending = 1
        val job = launch { BattleFxClock.awaitIdle() }
        assertNull(withTimeoutOrNull(400) { job.join() })
        BattleFxClock.pending = 0
        assertNotNull(withTimeoutOrNull(2000) { job.join() })
    }

    /** Zlevnění nezačne před koncem líznutí, ať trvá jakkoli (past, Únava) a ať přibude kolik chce karet. */
    @Test fun discountWaitsForTheEndOfTheDraw() {
        val fx = BattleFxTest().engine(); val draw = HandDraw()
        var hand = 2; var sounds = 0
        fx.hexSource = { List(hand) { android.graphics.RectF() } }
        fx.onSnd = { _, _ -> sounds++ }
        fx.start(FxRun(fx.ec, 1)) { magicDiscount(1.25, 5, draw) }
        assertTrue(draw.wanted)
        fun run(s: Double) { var t = 0.0; while (t < s) { fx.step(1 / 60.0); t += 1 / 60.0 } }
        run(3.0); assertEquals("zlevnilo před líznutím", 0, sounds)
        hand = 3; run(2.5); assertEquals("zlevnilo během výbuchu pasti", 0, sounds)
        hand = 5; run(.5); assertEquals("zlevnilo před poslední kartou", 0, sounds)
        draw.done = true; run(.2); assertEquals(0, sounds)
        hand = 6; run(.2); assertEquals("poslední karta ještě letí", 0, sounds)
        run(.3); assertTrue("zlevnění se nespustilo", sounds > 0)
    }

    /** Plná ruka nebo prázdný balíček: karet nepřibude, zlevnění se přesto spustí hned po líznutí. */
    @Test fun discountRunsEvenWhenNoCardArrives() {
        val fx = BattleFxTest().engine(); val draw = HandDraw(); var sounds = 0
        fx.hexSource = { List(3) { android.graphics.RectF() } }
        fx.onSnd = { _, _ -> sounds++ }
        fx.start(FxRun(fx.ec, 1)) { magicDiscount(1.25, 6, draw) }
        draw.done = true
        var t = 0.0; while (t < 1.4) { fx.step(1 / 60.0); t += 1 / 60.0 }
        assertTrue(sounds > 0)
    }

    /** Karta ukazuje starou cenu, dokud do ní neuhodí blesk; pak novou a po poslední je zadržování pryč. */
    @Test fun priceChangesWithTheStrike() {
        val fx = BattleFxTest().engine(); val draw = HandDraw().apply { done = true }
        val hand = cards(3, -2)
        fx.hexSource = { List(3) { android.graphics.RectF() } }
        HandPrices.hold(-2)
        assertEquals(listOf(0, 0, 0), hand.mapIndexed { i, c -> HandPrices.shown(c, i).costModifier })
        fx.start(FxRun(fx.ec, 1)) { magicDiscount(0.0, 3, draw, mine = true) }
        val seen = LinkedHashSet<List<Int>>(); var t = 0.0
        while (t < 3.0) { fx.step(1 / 60.0); t += 1 / 60.0; seen += hand.mapIndexed { i, c -> HandPrices.shown(c, i).costModifier } }
        assertEquals(listOf(listOf(0, 0, 0), listOf(-2, 0, 0), listOf(-2, -2, 0), listOf(-2, -2, -2)), seen.toList())
        assertEquals(0, HandPrices.off)
    }

    /** Soupeřův Archmág moje ceny neřeší; dřívější sleva zůstane vidět a karta bez slevy se nezdraží. */
    @Test fun heldPricesKeepOlderDiscounts() {
        val (older, plain) = cards(1, -5)[0] to cards(1, 0)[0]
        HandPrices.hold(-2)
        assertEquals(-3, HandPrices.shown(older, 0).costModifier)
        assertEquals(0, HandPrices.shown(plain, 0).costModifier)
        HandPrices.release()
        assertEquals(-5, HandPrices.shown(older, 0).costModifier)
    }

    private fun cards(n: Int, mod: Int) =
        List(n) { Card(id = "t$it", name = "T", description = "", cost = 6, costType = ResourceType.MAGIC, effects = emptyList(), costModifier = mod) }
}
