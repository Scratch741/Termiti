package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CardChangesTest {
    private fun card(id: String = "1", cost: Int = 3, type: String = "MAGIC", rarity: String = "RARE", combo: Boolean = false,
                     x: Boolean = false, fx: String = """{"type":"AttackPlayer","amount":6}""", token: Boolean = false) =
        """{"id":"$id","cost":$cost,"costType":"$type","rarity":"$rarity","isCombo":$combo,"isXCost":$x,"isPlaceholder":$token,"effects":[$fx],"discardEffects":[]}"""
    private fun diff(a: String, b: String) = CardChanges.diff("[$a]", "[$b]")

    @Test fun stejnaKartaNicNehlasi() {
        assertTrue(diff(card(), card()).isEmpty())
        // jiné pořadí klíčů není změna
        assertTrue(diff(card(), card(fx = """{"amount":6,"type":"AttackPlayer"}""")).isEmpty())
    }

    @Test fun cenaRaritaSurovinaCombo() = assertEquals(
        listOf(CardDiff("1", Rarity.RARE to Rarity.EPIC, 3 to 4, ResourceType.MAGIC to ResourceType.CHAOS, combo = true)),
        diff(card(), card(cost = 4, type = "CHAOS", rarity = "EPIC", combo = true)))

    @Test fun silaJakoCislo() =
        assertEquals(listOf(CardDiff("1", values = listOf(6 to 8))), diff(card(), card(fx = """{"type":"AttackPlayer","amount":8}""")))

    @Test fun jinyUcinekJePrepracovani() {
        val rework = listOf(CardDiff("1", reworked = true))
        assertEquals(rework, diff(card(), card(fx = """{"type":"AttackCastle","amount":6}""")))
        val aura = """{"type":"AddAura","kind":"X","amount":1,"turns":%d}"""
        assertEquals(rework, diff(card(fx = aura.format(2)), card(fx = aura.format(3))))
        assertEquals(rework, diff(card(cost = 3), card(cost = 0, x = true)))
    }

    @Test fun noveKartyAZetonySeNehlasi() {
        assertTrue(CardChanges.diff("[${card()}]", "[${card()},${card(id = "2")}]").isEmpty())
        assertTrue(diff(card(token = true), card(cost = 9, token = true)).isEmpty())
    }

    /** Výchozí stav pro hráče z verze bez uloženého katalogu jde načíst a pozná změny z 0.11.1. */
    @Test fun vychoziKatalog() {
        val dir = listOf(File("src/main/assets"), File("app/src/main/assets")).first { it.exists() }
        val changes = CardChanges.diff(File(dir, "cards_0_11_0.json").readText(), File(dir, "cards.json").readText())
        assertTrue(changes.any { it.cardId == "C45" && it.rarity?.first == Rarity.COMMON })
    }
}
