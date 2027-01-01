package com.example.termiti

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Test

/** Zóny tažení karty: kraj obrazovky nesmí kartu nikdy zahrát, ani když už se v tomhle kole zahazovalo. */
class DragZoneTest {
    private val hand = Rect(600f, 800f, 1700f, 1040f)   // displej 2300 × 1080, střed ruky 1150
    private val side = 2300f * (0.5f - DISCARD_SIDE)
    private fun at(x: Float, y: Float, arena: Boolean = true) = dragZone(Offset(x, y), hand, side, arena)

    @Test fun sidesDiscardAtEveryHeight() {
        for (x in listOf(100f, 2200f)) for (y in listOf(50f, 400f, 799f, 801f, 1000f)) assertEquals("$x $y", DragZone.DISCARD, at(x, y))
    }
    @Test fun middlePlaysAndHandReturns() {
        assertEquals(DragZone.PLAY, at(1150f, 300f))
        assertEquals(DragZone.PLAY, at(500f, 300f))
        assertEquals(DragZone.NONE, at(1150f, 900f))
    }
    /** Vedle vějíře se karta ještě nezahodí – hranice je v úrovni ruky stejná jako nad ní. */
    @Test fun besideFanIsNotDiscard() {
        for (x in listOf(300f, 590f, 1710f, 2000f)) {
            assertEquals("$x", DragZone.NONE, at(x, 900f))
            assertEquals("$x", DragZone.PLAY, at(x, 300f))
        }
    }
    @Test fun scrollingHandHasNoSides() { assertEquals(DragZone.PLAY, at(100f, 300f, arena = false)) }
}
