package com.example.termiti

/**
 * Kód balíčku: krátký text, kterým si hráči balíček pošlou (chat, Discord).
 *
 * Tvar `DM1-` + za každou kartu id (3 znaky) a počet kopií (1 znak) + 2 znaky kontrolního součtu.
 * Číslo za DM je verze zápisu – až se tvar změní, staré kódy půjde dál poznat.
 */
object DeckCode {
    private const val PREFIX = "DM1-"
    private const val ID_LEN = 3
    /** Nejdelší název balíčku (stejně ho zkracuje přejmenování). */
    const val NAME_MAX = 20
    private val PATTERN = Regex("DM1-([0-9A-Z]+)")

    fun encode(cardCounts: Map<String, Int>): String {
        val body = cardCounts.entries.filter { it.value in 1..9 && it.key.length == ID_LEN }
            .sortedBy { it.key }.joinToString("") { "${it.key}${it.value}" }
        return PREFIX + body + checksum(body)
    }

    /** Najde kód kdekoli v [text] (kolem může být zpráva) a vrátí počty karet; null = kód chybí nebo je poškozený. */
    fun decode(text: String): Map<String, Int>? {
        for (m in PATTERN.findAll(text.uppercase())) {
            val raw = m.groupValues[1]
            if (raw.length < ID_LEN + 1 + 2) continue
            val body = raw.dropLast(2)
            if (body.length % (ID_LEN + 1) != 0 || checksum(body) != raw.takeLast(2)) continue
            val counts = LinkedHashMap<String, Int>()
            val ok = body.chunked(ID_LEN + 1).all { part ->
                val n = part.last().digitToIntOrNull() ?: 0
                n > 0 && counts.put(part.take(ID_LEN), n) == null
            }
            if (ok) return counts
        }
        return null
    }

    private val DEFAULT_NAME = Regex("""(Balíček|Deck) \d+""", RegexOption.IGNORE_CASE)

    /**
     * Název balíčku z textu, jaký hra kopíruje: samostatný řádek těsně nad kódem. Běžná zpráva nad kódem se pozná
     * podle délky nebo dvojtečky; výchozí „Balíček 3“ odesílatele nic neříká a nepřebírá se.
     */
    fun nameIn(text: String): String? {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val at = lines.indexOfFirst { PATTERN.matches(it.uppercase()) && decode(it) != null }
        return lines.getOrNull(at - 1)?.takeIf { it.length <= NAME_MAX && !it.endsWith(":") && !DEFAULT_NAME.matches(it) && !PATTERN.containsMatchIn(it.uppercase()) }
    }

    private fun checksum(body: String): String =
        body.fold(7) { h, c -> (h * 31 + c.code) % 1296 }.toString(36).uppercase().padStart(2, '0')

    /**
     * Balíček z kódu srovnaný na to, co smí mít hráč.
     * [counts] = karty, které se nahrají; [missing] = kopie, které hráči chybí (nevlastní je nebo jsou nad limit);
     * [unknown] = kolik kopií patří kartám, které tahle verze hry nezná.
     */
    class Import(val counts: Map<String, Int>, val missing: List<Pair<Card, Int>>, val unknown: Int) {
        val total: Int get() = counts.values.sum() + missing.sumOf { it.second } + unknown
    }

    fun import(wanted: Map<String, Int>, allCards: List<Card>, usable: (Card) -> Int): Import {
        // Pasti a zástupné karty se do balíčku dát nedají (album je nenabízí), kód je tedy nesmí propašovat
        val byId = allCards.filter { !it.isPlaceholder && it.effects.none { e -> e is CardEffect.TrapOnDraw } }.associateBy { it.id }
        val counts = LinkedHashMap<String, Int>()
        val missing = mutableListOf<Pair<Card, Int>>()
        var unknown = 0
        for ((id, n) in wanted) {
            val card = byId[id]
            if (card == null) { unknown += n; continue }
            val take = minOf(n, usable(card), card.rarity.maxCopies).coerceAtLeast(0)
            if (take > 0) counts[id] = take
            if (take < n) missing += card to (n - take)
        }
        return Import(counts, missing, unknown)
    }
}
