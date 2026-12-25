package com.example.termiti

import org.junit.Assert.*
import org.junit.Test

/** Čas tahu a rezerva online: co ukazuje cedulka po jednotlivých zprávách serveru. */
class OnlineClockTest {
    /** Nový tah, odpočet stojí (server čeká na TURN_READY). */
    private fun newTurn(turn: Int, side: String, mine: Boolean, at: Long) = OnlineGameState(
        activeSide = side, isMyTurn = mine, turnNumber = turn, receivedAt = at, turnPaused = true, readySupported = true
    )
    private fun timer(turn: Int, side: String?, at: Long) = TurnTimer(turn, side, 45_000, 60_000, 60_000, at)

    @Test fun `druhy hrac v kole nedostane stary odpocet prvniho`() {
        val old = timer(3, "A", at = 1_000)
        val mine = newTurn(3, "B", mine = true, at = 7_000).withTurnTimer(old)
        assertTrue("odpočet má stát a klient poslat TURN_READY", mine.turnPaused)
        for (later in listOf(0L, 10_000L, 50_000L)) {
            val (me, opp) = mine.clocks(7_000 + later)
            assertEquals(45L, me.turnSec); assertFalse(me.onReserve); assertEquals(60L, me.bankSec)
            assertFalse(opp.active)
        }
    }

    @Test fun `nez se odpocet rozbehne cislo tahu se neukazuje`() {
        val paused = newTurn(3, "B", mine = false, at = 7_000)
        assertTrue(paused.clocks(12_000).second.waiting)
        assertFalse("hráč mimo tah nečeká", paused.clocks(12_000).first.waiting)
        assertFalse(paused.withTurnTimer(timer(3, "B", at = 13_000)).clocks(13_000).second.waiting)
    }

    @Test fun `odpocet tehoz tahu se prevezme i kdyz prisel driv nez stav`() {
        val s = newTurn(3, "B", mine = false, at = 7_000).withTurnTimer(timer(3, "B", at = 9_000))
        assertFalse(s.turnPaused)
        assertEquals(45L, s.clocks(9_000).second.turnSec)
        assertEquals(35L, s.clocks(19_000).second.turnSec)
    }

    @Test fun `cas behem tahu jen klesa a pak ubyva rezerva`() {
        val s = newTurn(1, "A", mine = true, at = 0).withTurnTimer(timer(1, "A", at = 0))
        var prev = Long.MAX_VALUE
        for (t in 0L..110_000L step 500L) {
            val me = s.clocks(t).first
            val total = me.turnMs + me.bankMs
            assertTrue("čas skočil nahoru v $t ms", total <= prev); prev = total
            assertEquals(t >= 45_000, me.onReserve)
            assertEquals("soupeři rezerva neubývá", 60L, s.clocks(t).second.bankSec)
        }
        assertEquals(0L, s.clocks(110_000).first.bankSec)
    }

    @Test fun `skonceny tah cekajici na animace dal neubira rezervu`() {
        val s = newTurn(1, "A", mine = true, at = 0).withTurnTimer(timer(1, "A", at = 0)).copy(clockStopAt = 85_000)
        assertEquals(20L, s.clocks(85_000).first.bankSec)
        assertEquals(20L, s.clocks(95_000).first.bankSec)
        assertEquals(25L, s.clocks(80_000).first.bankSec)
    }

    @Test fun `po karte ktera ukoncila tah cas stoji`() {
        val s = newTurn(1, "A", mine = true, at = 0).copy(turnPaused = false, turnEnding = true, turnRemainingMs = 30_000)
        assertEquals(30L, s.clocks(8_000).first.turnSec)
    }

    @Test fun `vypadek soupere zastavi cas a po navratu bezi dal`() {
        val run = newTurn(1, "A", mine = true, at = 0).withTurnTimer(timer(1, "A", at = 0))
        val stop = run.withPause(TurnTimer(1, "A", 30_000, 60_000, 60_000, 15_000))
        assertEquals(30L, stop.clocks(60_000).first.turnSec)
        val again = stop.withTurnTimer(TurnTimer(1, "A", 30_000, 60_000, 60_000, 60_000))
        assertEquals(20L, again.clocks(70_000).first.turnSec)
        assertEquals(run, run.withPause(TurnTimer(2, "A", 1, 1, 1, 1)))
    }

    @Test fun `hrad ma pod vymenou karet startovni vysku`() {
        assertEquals(50, startState(null, "normal").myState.castleHP)
        assertEquals(30, startState(null, "super_random").oppState.castleHP)
    }
}
