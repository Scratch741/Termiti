package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Vějíř a listování balíčky na stránce Constructed. */
class ModeDeckTest {
    private val allCards: List<Card> by lazy {
        val f = listOf("src/main/assets/cards.json", "app/src/main/assets/cards.json").map(::File).first { it.exists() }
        CardRepository.parseCardsJson(f.readText())
    }

    @Test
    fun heroCardsAreTheRarestThenTheMostExpensive() {
        PRESET_DECKS.forEach { (name, counts) ->
            val hero = heroCards(Deck(0, name, counts), allCards)
            assertEquals(name, 3, hero.map { it.id }.distinct().size)
            assertTrue(name, hero.all { it.id in counts })
            val rest = allCards.filter { it.id in counts && it !in hero }
            assertTrue(name, rest.none { it.rarity.ordinal > hero.last().rarity.ordinal })
            assertTrue(name, rest.none { it.rarity == hero.last().rarity && it.cost > hero.last().cost })
        }
        assertEquals(emptyList<Card>(), heroCards(Deck(0, "prázdný"), allCards))
    }

    @Test
    fun steppingSkipsEmptyDecksAndWraps() {
        val decks = List(6) { Deck(it, "$it", if (it in listOf(0, 2, 5)) mapOf("001" to 1) else emptyMap()) }
        assertEquals(2, stepDeck(decks, 0, 1)); assertEquals(5, stepDeck(decks, 2, 1)); assertEquals(0, stepDeck(decks, 5, 1))
        assertEquals(5, stepDeck(decks, 0, -1)); assertEquals(2, stepDeck(decks, 3, -1))
        assertEquals("jediný balíček", 0, stepDeck(decks.map { if (it.id == 0) it else it.copy(cardCounts = emptyMap()) }, 0, 1))
    }
}
