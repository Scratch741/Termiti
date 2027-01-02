package com.example.termiti

import android.content.Context
import org.json.JSONObject

/**
 * Výměna karet soupeře na začátku hry. Pravidlo není podle ceny, ale naučené: z her, kde oba hráči vraceli karty
 * náhodně, je změřeno, o kolik která karta v počáteční ruce zvedá šanci na výhru (assets/ai/vymena.json).
 * Soupeř vrátí kartu, která je horší než průměrná karta z jeho balíčku. Totéž pravidlo pro zkoušky: tools/ai/vymena.js.
 */
object AiMulligan {
    /** Hodnoty karet v jednom módu; [kon] = opravy podle zbytku ruky (viz [value]). */
    class Table(val cards: Map<String, Double>, val kon: List<Double>)

    private var tables: Map<Boolean, Table>? = null

    fun choose(context: Context, ai: PlayerState, superRandom: Boolean, first: Boolean): List<Card> {
        val t = tables ?: runCatching { parse(context.assets.open("ai/vymena.json").bufferedReader().use { it.readText() }) }
            .getOrNull()?.also { tables = it } ?: return emptyList()
        return choose(t.getValue(superRandom), ai.hand, ai.deck, first)
    }

    internal fun parse(json: String): Map<Boolean, Table> = JSONObject(json).let { o ->
        listOf(false to "normal", true to "super_random").associate { (key, name) ->
            val t = o.getJSONObject(name); val k = t.getJSONObject("karty"); val c = t.getJSONArray("kon")
            key to Table(k.keys().asSequence().associateWith { k.getDouble(it) }, List(c.length()) { c.getDouble(it) })
        }
    }

    internal fun choose(t: Table, hand: List<Card>, deck: List<Card>, first: Boolean): List<Card> {
        if (deck.size < hand.size) return emptyList()
        val mean = deck.sumOf { t.cards[it.baseId] ?: 0.0 } / deck.size
        return hand.filter { value(t, it, hand, first) < mean }
    }

    private fun mines(c: Card) = c.effects.filterIsInstance<CardEffect.AddMine>().map { it.type }.toSet()

    /** Cena karty v téhle ruce: samotná karta + dvojice, stejný důl, další doly, kdo začíná, drahé karty pohromadě. */
    private fun value(t: Table, c: Card, hand: List<Card>, first: Boolean): Double {
        val rest = hand.filter { it.id != c.id }
        val m    = mines(c)
        val cost = c.cost - 3.0
        val x = doubleArrayOf(
            if (rest.any { it.baseId == c.baseId }) 1.0 else 0.0,
            if (rest.any { o -> mines(o).any { it in m } }) 1.0 else 0.0,
            if (m.isEmpty()) 0.0 else rest.count { mines(it).isNotEmpty() }.toDouble(),
            if (first) cost / 3 else 0.0,
            if (rest.isEmpty()) 0.0 else (rest.sumOf { it.cost }.toDouble() / rest.size - 3) * cost / 9
        )
        return (t.cards[c.baseId] ?: 0.0) + x.indices.sumOf { x[it] * (t.kon.getOrNull(it) ?: 0.0) }
    }

    /** Provede výměnu: nejdřív líznout náhrady, teprve pak vrácené zamíchat (nevrátí se hned tytéž) – stejně jako u hráče. */
    fun exchange(ai: PlayerState, returned: List<Card>, maxHand: Int) {
        val ids = returned.mapTo(HashSet()) { it.id }
        ai.hand.removeAll { it.id in ids }
        ai.drawCards(returned.size, maxHand)
        ai.deck.addAll(returned)
        ai.deck.shuffle()
    }
}
