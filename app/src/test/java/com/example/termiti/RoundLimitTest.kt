package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

/** Limit kol: poslední kolo se dohraje, pak rozhodne vyšší hrad. */
class RoundLimitTest {
    private fun at(turn: Int) = GameState(
        playerState = PlayerState(castleHP = 40), aiState = PlayerState(castleHP = 30), currentTurn = turn
    ).checkWinCondition()

    @Test fun lastRoundIsPlayedOut() = assertNull(at(60))
    @Test fun higherCastleWinsAfterLimit() = assertEquals(GameResult.PLAYER_HP_WINS, at(61))

    /** Texty pravidel uvádějí stejné číslo jako kód. */
    @Test fun textsMatch() = listOf("cs", "en").forEach { lang ->
        val text = File("src/main/assets/lang/$lang.json").readText()
        val found = Regex("""(?:konec |Po |Limit |round |limit \()(\d+)(?:\. kol| kol|\)| is decided| the higher)""").findAll(text).map { it.groupValues[1].toInt() }.toList()
        assertEquals("$lang: $found", List(8) { ROUND_LIMIT }, found)
    }
}
