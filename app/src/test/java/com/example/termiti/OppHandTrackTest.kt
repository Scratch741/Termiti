package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Test

class OppHandTrackTest {
    private fun online(size: Int, deck: Int) = OppHandTrack(size, deck, null, emptySet(), 0)
    private fun OppHandTrack.on(size: Int, deck: Int, key: String?, lost: Int = 0) = update(size, deck, null, emptySet(), key, lost)

    @Test fun inspiraceOnline() {
        val t = online(5, 20)
        val c = t.on(5, 19, "a")           // zahrál 1, lízl 1
        assertEquals(1, c.added); assertEquals(0, c.conjured); assertEquals(true, c.played)
        assertEquals(2, t.on(6, 17, "b").added)  // zahrál 1, lízl 2
        assertEquals(0, t.on(5, 17, "c").added)  // jen zahrál
        assertEquals(1, t.on(6, 16, null).added) // líz na začátku tahu
        assertEquals(0, t.on(6, 16, "c").added)  // táž karta hlášená znovu
    }

    @Test fun vytvorenaOnline() {
        val c = online(5, 20).on(5, 20, "a")
        assertEquals(1, c.added); assertEquals(1, c.conjured)
    }

    @Test fun ztrataADolizOnline() {
        assertEquals(1, online(5, 20).on(5, 19, null, lost = 1).added)
        assertEquals(0, online(5, 20).on(4, 20, null, lost = 1).added)
        assertEquals(0, online(5, 20).on(4, 19, "a").added)   // zahrál a lízl bombu, ta do ruky nepřišla
    }

    @Test fun offline() {
        val t = OppHandTrack(3, 2, listOf("a", "b", "c"), setOf("d", "e"), 0)
        // Odhalení přijde dřív než stav
        assertEquals(0, t.update(3, 2, listOf("a", "b", "c"), setOf("d", "e"), "a", 0).added)
        val c = t.update(3, 1, listOf("b", "c", "d"), setOf("e"), "a", 0)
        assertEquals(1, c.added); assertEquals(0, c.conjured); assertEquals(true, c.played)
        val g = t.update(3, 1, listOf("c", "d", "x"), setOf("e"), "b", 0)
        assertEquals(1, g.added); assertEquals(1, g.conjured)
        // Výměna rukou
        assertEquals(0, t.update(3, 1, listOf("p", "q", "r"), setOf("e"), "c", 0).added)
    }
}
