package com.example.termiti

import org.json.JSONArray
import org.json.JSONObject

/** Co se na kartě změnilo mezi dvěma verzemi cards.json; null / prázdné = beze změny. */
data class CardDiff(
    val cardId  : String,
    val rarity  : Pair<Rarity, Rarity>? = null,
    val cost    : Pair<Int, Int>? = null,
    val costType: Pair<ResourceType, ResourceType>? = null,
    /** true = karta nově má Combo, false = přišla o něj. */
    val combo   : Boolean? = null,
    /** Změněná čísla účinku, když je účinek jinak stejný (útok 6 → 8). */
    val values  : List<Pair<Int, Int>> = emptyList(),
    /** Účinek se změnil jinak než jen číslem „amount" – nejde shrnout do čísel. */
    val reworked: Boolean = false
)

/**
 * Porovnání dvou verzí katalogu karet pro okno „Změny karet" v tvorbě balíčku.
 * Pracuje přímo s cards.json, takže žádnou změnu karty není potřeba nikam zapisovat ručně.
 */
object CardChanges {
    /** Víc změněných čísel už hráč v jednom řádku nepřečte → jen „Upravený účinek". */
    private const val MAX_VALUES = 2

    /** Nové a zmizelé karty se nehlásí, jen změny karet, které jsou v obou verzích. */
    fun diff(oldJson: String, newJson: String): List<CardDiff> {
        val old = byId(oldJson)
        return byId(newJson).values.mapNotNull { new ->
            val prev = old[new.getString("id")] ?: return@mapNotNull null
            if (new.optBoolean("isPlaceholder")) null else diffCard(prev, new)
        }
    }

    private fun byId(json: String): Map<String, JSONObject> {
        val arr = JSONArray(json)
        return (0 until arr.length()).map { arr.getJSONObject(it) }.associateBy { it.getString("id") }
    }

    private fun diffCard(a: JSONObject, b: JSONObject): CardDiff? {
        fun <T : Any> pair(read: (JSONObject) -> T?): Pair<T, T>? {
            val x = read(a); val y = read(b)
            return if (x == null || y == null || x == y) null else x to y
        }
        val oldNums = mutableListOf<Pair<String, Int>>(); val newNums = mutableListOf<Pair<String, Int>>()
        val sameShape = shape(a, oldNums) == shape(b, newNums)
        val nums   = if (sameShape) oldNums.zip(newNums).filter { (x, y) -> x != y } else emptyList()
        val simple = nums.size <= MAX_VALUES && nums.all { it.first.first == "amount" }
        val diff = CardDiff(
            cardId   = b.getString("id"),
            rarity   = pair { o -> Rarity.entries.find { it.name == o.optString("rarity") } },
            // X-kost má v datech cenu 0; změna na X nebo z X je přepracovaná karta (viz shape)
            cost     = if (a.optBoolean("isXCost") || b.optBoolean("isXCost")) null else pair { it.optInt("cost") },
            costType = pair { o -> ResourceType.entries.find { it.name == o.optString("costType") } },
            combo    = pair { it.optBoolean("isCombo") }?.second,
            values   = if (simple) nums.map { it.first.second to it.second.second } else emptyList(),
            reworked = !sameShape || !simple
        )
        return diff.takeIf { it != CardDiff(it.cardId) }
    }

    /** Účinky karty jako text bez čísel (nezávisle na pořadí klíčů); čísla se sbírají do [nums]. */
    private fun shape(card: JSONObject, nums: MutableList<Pair<String, Int>>): String =
        "${card.optBoolean("isXCost")}|${walk("", card.optJSONArray("effects"), nums)}|${walk("", card.optJSONArray("discardEffects"), nums)}"

    private fun walk(key: String, v: Any?, nums: MutableList<Pair<String, Int>>): String = when (v) {
        is JSONObject -> v.keys().asSequence().sorted().joinToString(",", "{", "}") { "$it:${walk(it, v.get(it), nums)}" }
        is JSONArray  -> (0 until v.length()).joinToString(",", "[", "]") { walk(key, v.get(it), nums) }
        is Int        -> { nums.add(key to v); "#" }
        null          -> "[]"
        else          -> v.toString()
    }
}
