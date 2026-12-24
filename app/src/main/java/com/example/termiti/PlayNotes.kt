package com.example.termiti

// ============================================================
// PlayNotes.kt – co zahraná karta způsobila (poznámka v logu) a hodnota, se kterou se zahrála.
// Kletby a aury na hráčích jsou veřejné. Karty zamíchané do balíčku se NEVYPISUJÍ nikomu
// a karty získané do ruky vidí v logu jen jejich majitel.
// ============================================================

private fun auraName(kind: String): String = AURA_SOURCE[kind]?.let { LanguageManager.cardName(it, it) } ?: kind

/** Text poznámky; [casts]/[gate]/[auras] = druhy aur, [got] = základní id karet do ruky (jen pro majitele). */
fun playNotes(ls: AppStrings, casts: List<String>, gate: List<String>, auras: List<String>, got: List<String> = emptyList()): String? =
    listOfNotNull(
        casts.takeIf { it.isNotEmpty() }?.let { ls.logNoteCurses.format(it.joinToString(", ", transform = ::auraName)) },
        auras.takeIf { it.isNotEmpty() }?.let { ls.logNoteAuras.format(it.joinToString(", ", transform = ::auraName)) },
        got.takeIf { it.isNotEmpty() }?.let { l -> ls.logNoteGot.format(l.joinToString(", ") { LanguageManager.cardName(it, it) }) },
        gate.takeIf { it.isNotEmpty() }?.let { ls.logNoteGate.format(it.joinToString(", ", transform = ::auraName)) }
    ).joinToString("\n").ifEmpty { null }

/** Stav aur a ruky před vyhodnocením karty; po něm [casts], [gate], [auras] a [got] řeknou, co přibylo. */
class PlaySnapshot(self: PlayerState, opp: PlayerState) {
    private fun power(p: PlayerState) = p.auras.associate { it.kind to it.turnsLeft * 1000 + it.amount }
    private val mine = power(self); private val his = power(opp); private val hand = self.hand.mapTo(HashSet()) { it.id }
    private fun gained(p: PlayerState, was: Map<String, Int>) = p.auras.filter { it.turnsLeft * 1000 + it.amount > (was[it.kind] ?: 0) }.map { it.kind }
    /** Seslané kletby; ta, kterou má karta sama v textu (Mor → Mor), se neopakuje. */
    fun casts(card: Card, opp: PlayerState) = gained(opp, his).filter { it in CURSE_AURAS && AURA_SOURCE[it] != card.baseId }
    /** Kletby, které hrajícímu vrátila soupeřova Prokletá brána. */
    fun gate(self: PlayerState) = gained(self, mine).filter { it in CURSE_AURAS }
    /** Náhodně získané aury (Válečný kněz). */
    fun auras(card: Card, self: PlayerState) = if (card.fxSource().effects.none { it is CardEffect.RandomAura }) emptyList()
        else gained(self, mine).filter { it !in CURSE_AURAS && AURA_SOURCE[it] != card.baseId }
    /** Náhodné karty kleteb do ruky (Temný kodex) – tajné, jen pro majitele. */
    fun got(card: Card, self: PlayerState) = if (card.fxSource().effects.none { it is CardEffect.RandomCurseCards && it.toHand }) emptyList()
        else self.hand.filter { it.id !in hand && it.isGenerated }.map { it.baseId }
}

/** Karta s hodnotou, se kterou se hraje – volat po zaplacení a přesunu do odhazovacího, ale před efekty. */
fun Card.withPlayedValue(p: PlayerState, xValue: Int): Card {
    val fx = fxSource().effects
    val n = when {
        isXCost -> xValue
        fx.any { it is CardEffect.AttackPerDiscard } -> p.discardPile.size
        fx.any { it is CardEffect.WallStrike } -> p.wallHP
        fx.any { it is CardEffect.MomentumAttack } -> p.attackCardsThisTurn
        else -> return this
    }
    return copy(playedValue = xPreviewSuffix(this, n, p.attackBonus - p.damageMalus).ifEmpty { null })
}
