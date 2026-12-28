package com.example.termiti

import org.junit.Assert.*
import org.junit.Test

/** Výsledek online hry může po výpadku přijít víckrát, odměna jen jednou. */
class RewardOnceTest {
    @Test fun `stejna hra se odmeni jen jednou`() {
        val before = PlayerProfileManager.profile
        try {
            PlayerProfileManager.save(PlayerProfile("Test"))
            PlayerProfileManager.recordGameResult(win = true, online = true, gameId = "hra-1")
            val once = PlayerProfileManager.profile!!
            assertTrue(PlayerProfileManager.alreadyRewarded("hra-1"))
            repeat(3) { PlayerProfileManager.recordGameResult(win = true, online = true, gameId = "hra-1") }
            assertEquals(once, PlayerProfileManager.profile)
            PlayerProfileManager.recordGameResult(win = false, online = true, gameId = "hra-2")
            assertEquals(once.totalGames + 1, PlayerProfileManager.profile!!.totalGames)
        } finally { before?.let(PlayerProfileManager::save) }
    }

    @Test fun `pamet her je omezena a bez cisla hry se nic nepamatuje`() {
        var g = emptyList<String>()
        repeat(50) { g = PlayerProfileManager.rememberGame(g, "h$it") }
        assertEquals(20, g.size); assertEquals("h49", g.last())
        assertEquals(g, PlayerProfileManager.rememberGame(g, null))
        assertFalse(PlayerProfileManager.alreadyRewarded(null)); assertFalse(PlayerProfileManager.alreadyRewarded(""))
    }
}
