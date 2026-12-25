package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Test

/** Náhled karty ukazuje, co karta vytváří – i u karty ve hře, která má id s příponou. */
class SpawnedCardsTest {
    private fun card(id: String, vararg fx: CardEffect) =
        Card(id = id, name = id, description = "", cost = 1, costType = ResourceType.ATTACK, effects = fx.toList())

    private val strike = card("142", CardEffect.AttackPlayer(30))
    private val wake   = card("141", CardEffect.AddCardsToDeck("142"))
    private val colossus = card("140", CardEffect.BuildWall(5), CardEffect.AddCardsToDeck("141"))
    private val plain  = card("001", CardEffect.AttackPlayer(6))
    private val self   = card("900", CardEffect.AddCardsToDeck("900"))
    private val all    = listOf(strike, wake, colossus, plain, self)

    @Test fun chainFromInstanceId() =
        assertEquals(listOf("141", "142"), spawnedCards(colossus.copy(id = "140_abc"), all).map { it.id })

    @Test fun nothingToShow() = assertEquals(emptyList<Card>(), spawnedCards(plain, all))

    @Test fun ownCopyIsNotRepeated() = assertEquals(emptyList<Card>(), spawnedCards(self.copy(id = "900_x"), all))
}
