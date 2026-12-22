package com.example.termiti

/**
 * Karty zahrané ve chvíli, kdy hráč po combo kartě ještě dolízává. Pravidla je zahrají až po dolíznutí
 * (GameViewModel.runQueue), ale cena už se počítá: [left] je to, co na další kartu opravdu zbývá.
 */
internal object PlayQueue {
    /** Suroviny po odečtení čekajících karet; X karta si vezme všechno. */
    fun left(resources: Map<ResourceType, Int>, queued: List<Card>): Map<ResourceType, Int> {
        if (queued.isEmpty()) return resources
        val r = resources.toMutableMap()
        for (c in queued) r[c.costType] = if (c.isXCost) 0 else ((r[c.costType] ?: 0) - c.effectiveCost).coerceAtLeast(0)
        return r
    }

    /** Za kartu, která není combo, už nic nepatří – končí tah. */
    fun open(queued: List<Card>): Boolean = queued.all { it.isCombo }

    fun accepts(card: Card, resources: Map<ResourceType, Int>, queued: List<Card>): Boolean =
        open(queued) && queued.none { it.id == card.id } &&
            (card.isXCost || (left(resources, queued)[card.costType] ?: 0) >= card.effectiveCost)
}
