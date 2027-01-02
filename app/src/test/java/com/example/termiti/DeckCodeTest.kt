package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Kód balíčku (kopírování a vkládání) – viz [DeckCode]. */
class DeckCodeTest {

    private val allCards: List<Card> by lazy {
        val f = listOf("src/main/assets/cards.json", "app/src/main/assets/cards.json")
            .map(::File).first { it.exists() }
        CardRepository.parseCardsJson(f.readText())
    }

    @Test
    fun everyCardFitsTheFormat() {
        allCards.forEach { assertTrue("id ${it.id}", Regex("[0-9A-Z]{3}").matches(it.id)) }
    }

    @Test
    fun presetsSurviveRoundTrip() {
        for ((name, counts) in PRESET_DECKS) {
            val code = DeckCode.encode(counts)
            assertEquals(name, counts, DeckCode.decode(code))
            // Uvnitř zprávy, malými písmeny, s koncem řádku
            assertEquals(name, counts, DeckCode.decode("$name:\n${code.lowercase()}\nzkus to"))
            val imp = DeckCode.import(counts, allCards) { it.rarity.maxCopies }
            assertEquals(name, counts, imp.counts)
            assertEquals(0, imp.missing.size + imp.unknown)
        }
    }

    /** Stejný kód skládá i web správce (server/game/ReplayViewer.js, deckCode), viz server.test.js. */
    @Test
    fun codeMatchesTheServer() {
        assertEquals("DM1-00132001C492OI", DeckCode.encode(mapOf("C49" to 2, "001" to 3, "200" to 1)))
    }

    @Test
    fun nameIsReadFromTheLineAboveTheCode() {
        val code = DeckCode.encode(PRESET_DECKS.first().second)
        assertEquals("Pekelný nájezd", DeckCode.nameIn("Pekelný nájezd\n$code"))
        assertEquals("Moje karty", DeckCode.nameIn("Čau, tady je můj balíček, zkus ho!\r\n\r\nMoje karty\r\n$code\r\nahoj"))
        assertNull(DeckCode.nameIn(code))
        assertNull(DeckCode.nameIn("Zkus tohle: $code"))
        assertNull(DeckCode.nameIn("Zkus tohle:\n$code"))
        assertNull(DeckCode.nameIn("Tohle je opravdu dlouhá zpráva nad kódem\n$code"))
        assertNull(DeckCode.nameIn("Balíček 3\n$code"))
        assertNull(DeckCode.nameIn("Název\nDM1-0011ZZ"))
    }

    @Test
    fun damagedCodeIsRejected() {
        val code = DeckCode.encode(PRESET_DECKS.first().second)
        assertNull(DeckCode.decode(""))
        assertNull(DeckCode.decode("ahoj"))
        assertNull(DeckCode.decode("DM1-"))
        assertNull(DeckCode.decode(code.dropLast(1)))
        assertNull(DeckCode.decode(code.replaceFirst(code[6], if (code[6] == '9') '8' else '9')))
        assertNull(DeckCode.decode(DeckCode.encode(emptyMap())))
    }

    @Test
    fun importRespectsOwnershipLimitsAndTraps() {
        val owned = allCards.first { it.id == "007" }
        val imp = DeckCode.import(mapOf("007" to 9, "001" to 2, "C37" to 1, "ZZZ" to 2), allCards) {
            if (it.id == "001") 0 else 9
        }
        assertEquals(mapOf("007" to owned.rarity.maxCopies), imp.counts)
        assertEquals(listOf("007" to 9 - owned.rarity.maxCopies, "001" to 2), imp.missing.map { it.first.id to it.second })
        assertEquals(3, imp.unknown)   // past a neznámá karta
        assertEquals(14, imp.total)
    }
}
