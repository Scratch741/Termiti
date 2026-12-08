package com.example.termiti

import kotlin.random.Random

// ─── Sdílené pomocné funkce ───────────────────────────────────────────────────

private fun mineResType(card: Card): ResourceType? =
    (card.effects.firstOrNull { it is CardEffect.AddMine } as? CardEffect.AddMine)?.type

private fun isChaosGen(card: Card) = card.effects.any {
    (it is CardEffect.AddResource && it.type == ResourceType.CHAOS) ||
    (it is CardEffect.AddMine     && it.type == ResourceType.CHAOS)
}

/**
 * Vážené promíchání: preferuje cost 2–4, lehce penalizuje 5+.
 * Karty za 0 záměrně NEPENALIZUJEME – jsou bezplatné a herně zajímavé.
 */
private fun cardWeight(card: Card) = when (card.cost) {
    in 2..4 -> 1.00
    0       -> 0.80   // dříve 0.45 – teď férová šance
    1       -> 0.85
    else    -> 0.55   // 5+
}

private fun weightedShuffle(pool: List<Card>, extraWeight: (Card) -> Double = { 1.0 }): List<Card> =
    pool.map { it to Random.nextDouble() * cardWeight(it) * extraWeight(it) }
        .sortedByDescending { it.second }
        .map { it.first }

// ─── Obecný builder ──────────────────────────────────────────────────────────

/**
 * Karty zakázané v supernáhodném módu – ve sdíleném 50kartovém balíčku jsou moc silné
 * (Nekromant: odhazovací balíček tam roste rychle a útok nemá strop). Server: SUPER_RANDOM_BANNED v cards.js.
 */
val SUPER_RANDOM_BANNED = setOf("152")

private fun buildDeck(
    allCards   : List<Card>,
    quota      : Map<ResourceType, Int>,   // costType → target počet karet
    totalTarget: Int,
    rarityCaps : Map<Rarity, Int>,         // celkový strop dle vzácnosti v celém balíčku
    banned     : Set<String> = emptySet(),
    extraWeight: (Card) -> Double = { 1.0 },  // násobí váhu výběru (simulace složení balíčku)
    copies     : Int = 1                      // kolik kopií přidat najednou při výběru karty (KROK 3–4)
): Map<String, Int> {

    val cards = allCards.filterNot { it.id.startsWith("T") || it.isPlaceholder || it.id in banned }

    val counts = mutableMapOf<String, Int>()

    fun total()              = counts.values.sum()
    fun countByCT(ct: ResourceType) = cards.filter { it.costType == ct }.sumOf { counts[it.id] ?: 0 }
    fun rarityTotal(r: Rarity)      = cards.filter { it.rarity == r }.sumOf { counts[it.id] ?: 0 }
    fun chaosGenCount()      = cards.filter { isChaosGen(it) }.sumOf { counts[it.id] ?: 0 }

    fun tryAdd(card: Card): Boolean {
        if (total() >= totalTarget) return false
        val cur = counts[card.id] ?: 0
        if (cur >= card.rarity.maxCopies) return false
        // Stropní limit vzácnosti pro celý balíček
        val cap = rarityCaps[card.rarity]
        if (cap != null && rarityTotal(card.rarity) >= cap) return false
        counts[card.id] = cur + 1
        return true
    }

    // ── KROK 1: Povinné doly (1× pro každý zdroj krom chaosu) ────────────────

    for (res in listOf(ResourceType.MAGIC, ResourceType.ATTACK, ResourceType.STONES)) {
        val cands = cards.filter { mineResType(it) == res }.shuffled()
        for (c in cands) {
            if (countByCT(c.costType) >= (quota[c.costType] ?: 0)) continue
            if (tryAdd(c)) break
        }
    }

    // ── KROK 2: Alespoň 3 chaos generátory ───────────────────────────────────

    for (c in cards.filter { isChaosGen(it) }.shuffled()) {
        if (chaosGenCount() >= 3) break
        if (countByCT(c.costType) >= (quota[c.costType] ?: 0)) continue
        tryAdd(c)
    }

    // ── KROK 3: Doplnit každý costType bucket na kvótu ───────────────────────
    // Projdeme celý pool opakovaně (dle max kopií rarity COMMON = 3 průchodů).
    // tryAdd() zastaví přidávání jakmile karta dosáhne svého maxCopies NEBO
    // rarity-strop celého balíčku je naplněn.

    for ((ct, target) in quota) {
        val pool = weightedShuffle(cards.filter { it.costType == ct }, extraWeight)
        if (pool.isEmpty()) continue

        for (pass in 0 until Rarity.COMMON.maxCopies) {
            if (countByCT(ct) >= target || total() >= totalTarget) break
            for (c in pool) {
                if (countByCT(ct) >= target || total() >= totalTarget) break
                repeat(copies) { if (countByCT(ct) < target) tryAdd(c) }
            }
        }
    }

    // ── KROK 4: Filler do cíle (kdyby některý bucket nestačil) ───────────────

    if (total() < totalTarget) {
        val filler = weightedShuffle(cards, extraWeight)
        for (pass in 0 until Rarity.COMMON.maxCopies) {
            if (total() >= totalTarget) break
            for (c in filler) {
                if (total() >= totalTarget) break
                repeat(copies) { tryAdd(c) }
            }
        }
    }

    return counts
}

// ─── Veřejné API ─────────────────────────────────────────────────────────────

/**
 * Vyvážený náhodný balíček – 30 karet (9 MAGIC / 9 ATTACK / 9 STONES / 3 CHAOS).
 *
 * Rarity stropy v celém balíčku:
 *   LEGENDARY ≤ 2 · EPIC ≤ 6 · RARE ≤ 12 · COMMON: zbytek
 */
fun buildBalancedDeck(allCards: List<Card>): Map<String, Int> = buildDeck(
    allCards    = allCards,
    quota       = mapOf(
        ResourceType.MAGIC  to 9,
        ResourceType.ATTACK to 9,
        ResourceType.STONES to 9,
        ResourceType.CHAOS  to 3
    ),
    totalTarget = 30,
    rarityCaps  = mapOf(
        Rarity.LEGENDARY to 2,
        Rarity.EPIC      to 6,
        Rarity.RARE      to 12
        // COMMON: bez stropu
    )
)

/**
 * Super náhodný balíček – 50 karet (15 MAGIC / 15 ATTACK / 15 STONES / 5 CHAOS).
 *
 * Rarity stropy v celém balíčku:
 *   LEGENDARY ≤ 4 · EPIC ≤ 10 · RARE ≤ 20 · COMMON: zbytek
 */
fun buildSuperRandomDeck(
    allCards   : List<Card>,
    quota      : Map<ResourceType, Int>? = null,       // jen simulace: jiné rozložení surovin
    extraWeight: (Card) -> Double = { 1.0 },           // jen simulace: váha výběru karty
    total      : Int = 50,                             // jen simulace: velikost balíčku
    copies     : Int = 1                               // jen simulace: kopií na výběr
): Map<String, Int> = buildDeck(
    allCards    = allCards,
    copies      = copies,
    extraWeight = extraWeight,
    // CHAOS jde první – jeho karty jsou výhradně RARE/EPIC/LEGENDARY,
    // takže musí dostat prioritu než ostatní buckety spotřebují rarity stropy.
    quota       = quota ?: mapOf(
        ResourceType.CHAOS  to 5,
        ResourceType.MAGIC  to 15,
        ResourceType.ATTACK to 15,
        ResourceType.STONES to 15
    ),
    totalTarget = total,
    rarityCaps  = mapOf(
        Rarity.LEGENDARY to 8 * total / 50,
        Rarity.EPIC      to 16 * total / 50,
        Rarity.RARE      to 24 * total / 50
        // COMMON: bez stropu
    ),
    banned      = SUPER_RANDOM_BANNED
)

// ─── Doplnění rozdělaného balíčku ─────────────────────────────────────────────

/**
 * Doplní rozdělaný balíček na [target] karet a stávající karty nechá být.
 *
 * Drží poměr surovin, který v balíčku už je (prázdný balíček → magie / útok / kámen
 * rovným dílem): přidává vždy kartu té suroviny, které proti tomu poměru nejvíc chybí.
 * Karty za chaos tedy přidá jen tam, kde už nějaké jsou. Vybírá váženě jako generátor
 * balíčků (přednost ceně 2–4), bez X-karet, pastí a nesbíratelných karet.
 *
 * @param usable kolik kopií karty smí hráč v balíčku mít (vlastněné, nejvýš limit vzácnosti)
 * @return nové počty; méně než [target] karet jen tehdy, když už není z čeho brát
 */
fun completeDeck(
    counts  : Map<String, Int>,
    allCards: List<Card>,
    target  : Int = 30,
    usable  : (Card) -> Int
): Map<String, Int> {
    val result = counts.toMutableMap()
    val byId   = allCards.associateBy { it.id }
    val pool   = allCards.filterNot { c ->
        c.id.startsWith("T") || c.isPlaceholder || c.isXCost || c.effects.any { it is CardEffect.TrapOnDraw }
    }
    fun countOf(type: ResourceType, of: Map<String, Int>) =
        of.entries.sumOf { (id, k) -> if (byId[id]?.costType == type) k else 0 }

    val start = ResourceType.entries.associateWith { countOf(it, counts) }
    val base  = if (start.values.sum() > 0) start
                else ResourceType.entries.associateWith { if (it == ResourceType.CHAOS) 0 else 1 }
    val baseSum = base.values.sum().toDouble()

    while (result.values.sum() < target) {
        fun free(type: ResourceType?) =
            pool.filter { (type == null || it.costType == type) && (result[it.id] ?: 0) < usable(it) }
        val type = ResourceType.entries
            .filter { base.getValue(it) > 0 && free(it).isNotEmpty() }
            .maxByOrNull { base.getValue(it) / baseSum * target - countOf(it, result) }
        val candidates = free(type).ifEmpty { free(null) }
        if (candidates.isEmpty()) break
        val pick = weightedShuffle(candidates).first()
        result[pick.id] = (result[pick.id] ?: 0) + 1
    }
    return result
}
