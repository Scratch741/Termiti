// ============================================================
// PlayerState.kt
// ============================================================
package com.example.termiti

import java.util.UUID

const val MAX_RESOURCE = 999
const val MAX_MINES    = 99
const val MAX_WALL     = 40

/**
 * Strop hradu. Musí být nad každým cílem výhry – constructed 100 + 5 z pasivních
 * schopností (Pevný hrad / Nedobytná pevnost) –, jinak by se stavbou nedalo vyhrát.
 * V ostatních módech hra skončí dřív, než by na strop došlo.
 */
const val MAX_CASTLE   = 150

/**
 * Constructed (hra s vlastním balíčkem offline, online mód „normal"): start hradu a cíl
 * výhry. Vyšší čísla než v náhodných módech (30 / 70) prodlužují hru a dávají šanci na
 * obrat po slabším dobírání – viz wiki/log.md 2026-10-02 (pacing).
 */
const val CONSTRUCTED_START_CASTLE = 50
const val CONSTRUCTED_WIN_TARGET   = 100
/** Strop hradeb v constructed – od 0.6.4 stejný jako [MAX_WALL] ve všech módech. Server: GameSession.startGame. */
const val CONSTRUCTED_MAX_WALL     = 40

/** Odložená surovina – aplikuje se na začátku tahu po [turnsLeft] kolech. */
data class PendingResource(
    val type     : ResourceType,
    val amount   : Int,
    var turnsLeft: Int
)


/**
 * Mutable třída (záměrně NE data class) — obsahuje mutable kolekce (MutableList, MutableMap).
 * Kotlin `data class copy()` vytvoří pouze plytkou kopii (stejné reference na kolekce),
 * což by způsobilo sdílení stavu mezi hráčem a AI. Proto existuje [deepCopy].
 *
 * Při přidání nového pole: aktualizuj konstruktor + [deepCopy].
 */
class PlayerState(
    var castleHP: Int = 30,
    var wallHP: Int = 15,
    /**
     * Strop hradeb tohoto hráče (BuildWall efekty se coerceIn(0, maxWall)). Výchozí = globální
     * MAX_WALL – nastaveno jinak jen u AI v kampani ([CampaignOpponent.aiMaxWall]), aby slabý
     * soupeř s nízkým aiWall neměl vizuálně "prázdnou" hradbu škálovanou vůči 50.
     */
    var maxWall: Int = MAX_WALL,
    var resources: MutableMap<ResourceType, Int> = mutableMapOf(
        ResourceType.MAGIC  to 0,
        ResourceType.ATTACK to 0,
        ResourceType.STONES to 0,
        ResourceType.CHAOS  to 0
    ),
    var mines: MutableMap<ResourceType, Int> = mutableMapOf(
        ResourceType.MAGIC  to 1,
        ResourceType.ATTACK to 1,
        ResourceType.STONES to 1
        // CHAOS záměrně chybí – žádný výchozí důl
    ),
    /** Zbývající kola zablokování produkce pro každý typ dolu. */
    var mineBlockedTurns: MutableMap<ResourceType, Int> = mutableMapOf(),
    /** Suroviny, které dojdou příští kola (hrané karty s AddResourceDelayed). */
    var pendingResources: MutableList<PendingResource> = mutableListOf(),
    val deck: MutableList<Card> = mutableListOf(),
    val hand: MutableList<Card> = mutableListOf(),
    val discardPile: MutableList<Card> = mutableListOf(),
    /** Typ naposledy zahrané karty (např. "Útok", "Stavba"). Nastavuje se těsně před applyEffects. */
    var lastPlayedType: String? = null,
    /**
     * Snapshot zdrojů PŘED zaplacením ceny aktuálně hrané karty. Používá se jen
     * během applyEffects, aby ConditionalEffect (ResourceAbove) viděl stav před
     * odečtem ceny. Mimo playCard/aiPlay je vždy null.
     */
    var preCostResources: Map<ResourceType, Int>? = null,
    /**
     * Aktivní efekty DrawPerCardPlayed v tomto kole (Inspirace, Archmág): za každou DALŠÍ
     * zahranou kartu se líže 1 karta za KAŽDÝ odpovídající filtr – efekty se sčítají
     * (Inspirace + Archmág = 2 líznutí za kartu MAGIE). Resetuje se při přechodu na nový tah.
     */
    /** Filtry typu: "" = libovolný typ, "Magie" = jen Magie atd. Prázdný seznam = neaktivní. */
    var drawCardOnPlay: MutableList<String> = mutableListOf(),
    /**
     * Seznam aktivních GainResourcePerCardPlayed efektů v tomto kole.
     * Každý efekt se triggeruje na každou DALŠÍ zahranou kartu (s volitelným filtrem cardType).
     * Resetuje se při přechodu na nový tah.
     */
    var gainResourcePerCardPlayed: MutableList<CardEffect.GainResourcePerCardPlayed> = mutableListOf(),
    /**
     * Seznam aktivních GainCastlePerCardPlayed efektů v tomto kole.
     * Každý efekt se triggeruje na každou DALŠÍ zahranou kartu (s volitelným filtrem cardType).
     * Resetuje se při přechodu na nový tah.
     */
    var gainCastlePerCardPlayed: MutableList<CardEffect.GainCastlePerCardPlayed> = mutableListOf(),
    /**
     * Počet kopií příští zahrané karty, které se zamíchají do balíčku.
     * null = neaktivní. Resetuje se po aktivaci nebo při přechodu na nový tah.
     */
    var cloneNextPlayed: Int? = null,
    /**
     * Počet útočných karet zahraných v tomto tahu (celkem).
     * Čte se při aplikaci [CardEffect.MomentumAttack]. Resetuje se při přechodu na nový tah.
     */
    var attackCardsThisTurn: Int = 0,
    /**
     * Poslední karta zahraná tímto hráčem — čte ji soupeřova karta [CardEffect.Mirror].
     * Aktualizuje se v GameViewModel těsně před [applyEffects].
     */
    var lastPlayedCard: Card? = null,
    /**
     * true = příští karta sehraná v tomto kole se chová jako Combo (neukončí tah).
     * Nastaví ho efekt [CardEffect.NextCardIsCombo]. Spotřebuje se při sehrání příští karty.
     * Resetuje se také při přechodu na nový tah.
     */
    var nextCardIsCombo: Boolean = false,
    /** Právě hraná karta zasáhla hrad ([CardEffect.Breakthrough]) → neukončí tah. Platí jen během jejího zahrání. */
    var brokeThrough: Boolean = false
) {
    fun deepCopy(): PlayerState = PlayerState(
        castleHP                 = castleHP,
        wallHP                   = wallHP,
        maxWall                  = maxWall,
        resources                = resources.toMutableMap(),
        mines                    = mines.toMutableMap(),
        mineBlockedTurns         = mineBlockedTurns.toMutableMap(),
        pendingResources         = pendingResources.map { it.copy() }.toMutableList(),
        deck                     = deck.toMutableList(),
        hand                     = hand.toMutableList(),
        discardPile              = discardPile.toMutableList(),
        lastPlayedType           = lastPlayedType,
        preCostResources         = preCostResources?.toMap(),
        drawCardOnPlay           = drawCardOnPlay.toMutableList(),
        gainResourcePerCardPlayed = gainResourcePerCardPlayed.toMutableList(),
        gainCastlePerCardPlayed         = gainCastlePerCardPlayed.toMutableList(),
        cloneNextPlayed                 = cloneNextPlayed,
        attackCardsThisTurn             = attackCardsThisTurn,
        lastPlayedCard                  = lastPlayedCard,
        nextCardIsCombo                 = nextCardIsCombo,
        brokeThrough                    = brokeThrough
    )

    /**
     * Volá se na začátku každého tahu hráče:
     * 1. Aplikuje odložené suroviny, které dozrály (turnsLeft → 0).
     * 2. Generuje produkci dolů (přeskočí zablokované a sníží čítač).
     */
    fun generateResources() {
        // 1. Odložené suroviny
        val iter = pendingResources.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.turnsLeft--
            if (p.turnsLeft <= 0) {
                resources[p.type] = ((resources[p.type] ?: 0) + p.amount).coerceAtMost(MAX_RESOURCE)
                iter.remove()
            }
        }

        // 2. Produkce dolů (s kontrolou blokády)
        for ((type, amount) in mines) {
            val blocked = mineBlockedTurns[type] ?: 0
            if (blocked > 0) {
                mineBlockedTurns[type] = blocked - 1
            } else {
                resources[type] = ((resources[type] ?: 0) + amount).coerceAtMost(MAX_RESOURCE)
            }
        }
    }

    /**
     * Líže [count] karet. Pokud narazí na pascu (TrapOnDraw), spustí efekt okamžitě,
     * karta jde do odhodiště a hráč lízne náhradní kartu (nezapočítává se do limitu).
     *
     * @return [DrawResult] se seznamem spálených karet (ruka plná) a výbuchů (pasti).
     */
    fun drawCards(count: Int, maxHandSize: Int = 7): DrawResult {
        val burned = mutableListOf<Card>()
        val traps  = mutableListOf<Card>()
        var remaining = count
        while (remaining > 0 && deck.isNotEmpty()) {
            val card = deck.removeAt(0)
            val trap = card.effects.filterIsInstance<CardEffect.TrapOnDraw>().firstOrNull()
            if (trap != null) {
                // Pasca: spustí efekt ihned na hráče, který lízl, karta jde do odhodiště.
                // remaining se NEsnižuje → hráč lízne náhradní kartu.
                when (val e = trap.effect) {
                    is CardEffect.AttackCastle -> castleHP -= e.amount
                    is CardEffect.AttackWall   -> wallHP = (wallHP - e.amount).coerceAtLeast(0)
                    is CardEffect.AttackPlayer -> {
                        val dmg = e.amount.coerceAtMost(wallHP)
                        wallHP -= dmg
                        castleHP -= (e.amount - dmg)
                    }
                    is CardEffect.BuildCastle  -> castleHP = (castleHP + e.amount).coerceAtMost(MAX_CASTLE)
                    else -> {}
                }
                discardPile.add(card)
                traps.add(card)
            } else {
                remaining--
                if (hand.size < maxHandSize) hand.add(card)
                else { discardPile.add(card); burned.add(card) }
            }
        }
        return DrawResult(burned = burned, traps = traps)
    }

    /** Zaplatí správný zdroj podle effectiveCost karty. */
    fun playCard(card: Card): Boolean {
        val available = resources[card.costType] ?: 0
        if (available < card.effectiveCost) return false
        resources[card.costType] = available - card.effectiveCost
        hand.remove(card)
        discardPile.add(card)
        return true
    }
}

/** Výsledek lízu karet – obsahuje spálené karty (ruka plná) a explodované pasti. */
data class DrawResult(
    val burned: List<Card> = emptyList(),
    val traps : List<Card> = emptyList()
)

/** Vrátí balíček s unikátními instanceID, aby LazyRow neměl duplicitní klíče. */
fun List<Card>.withUniqueIds(): List<Card> =
    map { it.copy(id = "${it.id}_${UUID.randomUUID()}") }
