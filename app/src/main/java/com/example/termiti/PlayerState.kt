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
/** Trvající efekt na hráči (aura). [turnsLeft] = kolik začátků jeho tahu ještě vydrží. */
data class Aura(val kind: String, var turnsLeft: Int, val amount: Int = 0)

/** Druhy aur. */
const val AURA_WARD = "WARD"
/** Cech stavitelů: na začátku tahu vlastníka hradby +amount. */
const val AURA_MASONS = "MASONS"
/** Polní tábor: na začátku tahu vlastníka zaútočí za amount. */
const val AURA_CAMP = "CAMP"
/** Krvavý měsíc: na začátku tahu vlastníka – útoky na hráče (Zaútočí za…) v tomto tahu +amount. */
const val AURA_BLOOD_MOON = "BLOOD_MOON"
/** Mor (kletba na soupeři): na začátku tahu vlastníka hrad −amount. */
const val AURA_PLAGUE = "PLAGUE"
/** Strážní oheň: na začátku tahu vlastníka hrad +amount. */
const val AURA_BONFIRE = "BONFIRE"
/** Kovárna: na začátku tahu vlastníka útok (surovina) +amount. */
const val AURA_FORGE = "FORGE"
/** Hvězdná observatoř: na začátku tahu vlastníka lízne amount karet navíc (líz provede volající). */
const val AURA_OBSERVATORY = "OBSERVATORY"
/** Propadlina (kletba na soupeři): na začátku tahu vlastníka hradby −amount. */
const val AURA_SINKHOLE = "SINKHOLE"
/** Ochromení (kletba na soupeři): na začátku tahu vlastníka – jeho útoky na hráče v tomto tahu −amount. */
const val AURA_CRIPPLE = "CRIPPLE"
/** Rozbahněná cesta (kletba na soupeři): jako Ochromení, ale samostatný druh – běží souběžně a postihy se sčítají. */
const val AURA_MUD = "MUD"
/** Pavoučí síť (kletba na soupeři): tah vlastníka skončí první zahranou kartou, i když má [Combo] ([PlayerState.webbedTurn]). */
const val AURA_WEB = "WEB"
/** Nemrtvá legie: na začátku tahu vlastníka zaútočí za amount a zamíchá do jeho balíčku [LEGION_SKELETONS] Kostlivce ([SKELETON_ID]). */
const val AURA_LEGION = "LEGION"
/** Kolik Kostlivců zamíchá Nemrtvá legie každý tik (server engine.js LEGION_SKELETONS). */
const val LEGION_SKELETONS = 1
/** Svatyně: na začátku tahu vlastníka magie +amount. */
const val AURA_SHRINE = "SHRINE"
/** Kamenická huť: na začátku tahu vlastníka kámen +amount. */
const val AURA_QUARRY = "QUARRY"
/** Oltář světla: na začátku tahu vlastníka hrad +amount a hradby +(amount + 1). */
const val AURA_ALTAR = "ALTAR"
/** Pijavice (kletba na soupeři): na začátku tahu vlastníka mu ubere amount hradu a soupeř (kdo ji seslal) ho získá. */
const val AURA_LEECH = "LEECH"
/** Kletba cen (kletba na soupeři): na začátku tahu vlastníka mu zdraží karty v ruce o amount. */
const val AURA_PRICE = "PRICE"
/** Prokletí (kletba na soupeři): na začátku tahu vlastníka ztratí amount útoku a amount kamene. */
const val AURA_HEX = "HEX"
/** Stavbyvedoucí: na začátku tahu vlastníka zlevní amount náhodnou kartu STAVBA v ruce o 1. */
const val AURA_FOREMAN = "FOREMAN"
/** Krvácení (kletba na soupeři): na začátku tahu vlastníka hrad −amount (samostatný druh, běží souběžně s Morem). */
const val AURA_BLEED = "BLEED"
/** Otrávený šíp (kletba na soupeři): na začátku tahu vlastníka hrad −amount (samostatný druh, běží souběžně s Morem i Krvácením). */
const val AURA_POISON = "POISON"
/** Strážní věže (kletba na soupeři): na začátku tahu vlastníka ztratí amount útoku. */
const val AURA_WATCH = "WATCH"
/** Prokletá brána: když soupeř ubere vlastníkovi hrad nebo hradby, dostane amount náhodných kleteb (1× za jeho tah, [PlayerState.gateFired]). */
const val AURA_CURSED_GATE = "CURSED_GATE"
/** Kletby blokující doly (dřív „zablokuj důl na X kol“): každá karta má svou, Velká sabotáž blokuje 2 doly jednou kletbou. */
const val AURA_SHELLING = "SHELLING"            // Dělostřelectvo – důl kamene
const val AURA_TUNNELS = "TUNNELS"              // Tunely – důl útoku
const val AURA_SABOTAGE = "SABOTAGE"            // Sabotáž – důl magie
const val AURA_QUARRY_WRECK = "QUARRY_WRECK"    // Ničení kamenolomu – důl kamene
const val AURA_TREACHERY = "TREACHERY"          // Zákeřnost – důl útoku
const val AURA_GREAT_SABOTAGE = "GREAT_SABOTAGE" // Velká sabotáž – doly magie a kamene
const val AURA_FREEZE = "FREEZE"                // Chaotická krize – všechny doly
/** Které doly kletba blokuje (dokud trvá, důl na začátku tahu nevyrábí). */
val MINE_BLOCK_AURAS: Map<String, List<ResourceType>> = mapOf(
    AURA_SHELLING to listOf(ResourceType.STONES), AURA_TUNNELS to listOf(ResourceType.ATTACK),
    AURA_SABOTAGE to listOf(ResourceType.MAGIC), AURA_QUARRY_WRECK to listOf(ResourceType.STONES),
    AURA_TREACHERY to listOf(ResourceType.ATTACK), AURA_GREAT_SABOTAGE to listOf(ResourceType.MAGIC, ResourceType.STONES),
    AURA_FREEZE to listOf(ResourceType.MAGIC, ResourceType.ATTACK, ResourceType.STONES, ResourceType.CHAOS))
/** Lich: trvalá aura (neubývá, Věčný plamen ji neprodlužuje) – tvoji Kostlivci útočí o amount víc, dokud trvá. */
const val AURA_LICH = "LICH"
/** Aury bez odpočtu kol: platí, dokud je nezruší Očista / Průzkumník nebo nevypadnou jako nejstarší. */
/** Temný kodex: trvalá aura – kletby, které hráč sešle, vydrží o amount kol déle. */
const val AURA_CODEX = "CODEX"
/** Prokletá koruna: trvalá aura – kletby, které hráč sešle, jsou 2× silnější (amount kletby ×2). */
const val AURA_CROWN = "CROWN"
val PERMANENT_AURAS = setOf(AURA_LICH, AURA_CODEX, AURA_CROWN)
/** Válečné bubny: dokud trvá, za každou zahranou kartu ÚTOK útok +amount. */
const val AURA_DRUMS = "DRUMS"
/** Válečný zápal: dokud trvá, za každou zahranou kartu ÚTOK chaos +amount. */
const val AURA_ZEAL = "ZEAL"
/** Magický proud: dokud trvá, za každou zahranou kartu MAGIE chaos +amount. */
const val AURA_FLOW = "FLOW"
/** Aury „za každou zahranou kartu typu X dostaneš surovinu“: druh → (surovina, typ karty). Server PER_CARD_AURAS. */
val PER_CARD_AURAS: Map<String, Pair<ResourceType, String>> = mapOf(
    AURA_DRUMS to (ResourceType.ATTACK to "Útok"), AURA_ZEAL to (ResourceType.CHAOS to "Útok"), AURA_FLOW to (ResourceType.CHAOS to "Magie"))
/** Zisky za zahranou kartu: „toto kolo“ ([PlayerState.gainResourcePerCardPlayed]) + z aktivních aur [PER_CARD_AURAS]. Server perCardGains. */
fun PlayerState.perCardGains(): List<CardEffect.GainResourcePerCardPlayed> = gainResourcePerCardPlayed + auraCardGains()
/** Jen zisky z aur [PER_CARD_AURAS] (trvají přes víc tahů). */
fun PlayerState.auraCardGains(): List<CardEffect.GainResourcePerCardPlayed> =
    // i s „0“ koly: platí do konce tahu (LINGER_AURAS), pak ji smaže expireAuras
    auras.mapNotNull { a -> PER_CARD_AURAS[a.kind]?.let { (r, t) -> CardEffect.GainResourcePerCardPlayed(r, a.amount, t) } }
/** Kostlivec – vkládaná karta (Vyvolání nemrtvých, Nemrtvá legie, Kostěný drak). */
const val SKELETON_ID = "166"
/** Náhodná aura (Věčný plamen, Válečný kněz): všech 11 běžných aur s hodnotami jejich karet. Server RANDOM_AURAS. */
val RANDOM_AURAS = listOf(Triple(AURA_BONFIRE, 2, 3), Triple(AURA_FORGE, 3, 3), Triple(AURA_OBSERVATORY, 3, 1),
    Triple(AURA_SHRINE, 3, 3), Triple(AURA_QUARRY, 3, 3), Triple(AURA_MASONS, 3, 7), Triple(AURA_CAMP, 2, 5),
    Triple(AURA_BLOOD_MOON, 2, 3), Triple(AURA_LEGION, 3, 5), Triple(AURA_ALTAR, 3, 3), Triple(AURA_FOREMAN, 3, 1),
    Triple(AURA_DRUMS, 2, 2), Triple(AURA_ZEAL, 2, 2), Triple(AURA_FLOW, 2, 2),
    Triple(AURA_CURSED_GATE, 2, 1))
/** Kletby – aury, které na hráče seslal soupeř (Průzkumník je neruší). */
val CURSE_AURAS = setOf(AURA_PLAGUE, AURA_SINKHOLE, AURA_CRIPPLE, AURA_LEECH, AURA_PRICE, AURA_HEX, AURA_BLEED, AURA_POISON, AURA_MUD, AURA_WATCH, AURA_WEB) + MINE_BLOCK_AURAS.keys
/** Prokletý idol: náhodná kletba na soupeře (druh, kola, hodnota) – stejné jako na kartách, ze kterých pochází. */
/** Náhodná kletba (Prokletý idol, Sinister): 15 kleteb s hodnotami karet, které je sesílají. Server RANDOM_CURSES v engine.js. */
val RANDOM_CURSES = listOf(
    Triple(AURA_PLAGUE, 3, 3), Triple(AURA_SINKHOLE, 3, 6), Triple(AURA_CRIPPLE, 2, 3), Triple(AURA_LEECH, 3, 3),
    Triple(AURA_PRICE, 1, 1), Triple(AURA_HEX, 2, 2), Triple(AURA_BLEED, 3, 3), Triple(AURA_WATCH, 2, 3),
    Triple(AURA_SHELLING, 1, 0), Triple(AURA_TUNNELS, 1, 0), Triple(AURA_SABOTAGE, 2, 0), Triple(AURA_QUARRY_WRECK, 2, 0),
    Triple(AURA_TREACHERY, 2, 0), Triple(AURA_GREAT_SABOTAGE, 2, 0), Triple(AURA_WEB, 2, 1),
)
/** Karta, ze které aura pochází (art, název a popis v nabídce Očisty a v odznaku). */
val AURA_SOURCE = mapOf(AURA_WARD to "156", AURA_MASONS to "157", AURA_CAMP to "158", AURA_BLOOD_MOON to "C49", AURA_PLAGUE to "C50",
    AURA_BONFIRE to "160", AURA_FORGE to "161", AURA_OBSERVATORY to "162", AURA_SINKHOLE to "C51", AURA_CRIPPLE to "163",
    AURA_LEGION to "168", AURA_SHRINE to "171", AURA_QUARRY to "172", AURA_ALTAR to "174", AURA_LICH to "175", AURA_CODEX to "185", AURA_CROWN to "186", AURA_LEECH to "176", AURA_PRICE to "121", AURA_HEX to "107",
    AURA_FOREMAN to "178", AURA_BLEED to "179", AURA_POISON to "196", AURA_MUD to "197", AURA_WEB to "199", AURA_WATCH to "183", AURA_DRUMS to "027", AURA_ZEAL to "125", AURA_FLOW to "126", AURA_CURSED_GATE to "191",
    AURA_SHELLING to "021", AURA_TUNNELS to "061", AURA_SABOTAGE to "C13", AURA_QUARRY_WRECK to "C14", AURA_TREACHERY to "C15", AURA_GREAT_SABOTAGE to "C16", AURA_FREEZE to "C09")

/** Aury, které se spouštějí na začátku tahu vlastníka (viz [applyAuraTicks]). */
val TICK_AURAS = setOf(AURA_HEX, AURA_PRICE, AURA_LEECH, AURA_MASONS, AURA_CAMP, AURA_PLAGUE, AURA_BLOOD_MOON, AURA_BONFIRE, AURA_FORGE, AURA_OBSERVATORY, AURA_SINKHOLE, AURA_CRIPPLE,
    AURA_LEGION, AURA_SHRINE, AURA_QUARRY, AURA_ALTAR, AURA_FOREMAN, AURA_BLEED, AURA_POISON, AURA_MUD, AURA_WATCH, AURA_WEB)
/**
 * Aury, jejichž účinek trvá celý tah (bonus k útokům, surovina za zahranou kartu). Po posledním tiku zůstanou s počtem kol 0
 * (odznak „0“ = platí do konce tahu) a smažou se až na konci tahu vlastníka ([PlayerState.expireAuras]).
 */
val LINGER_AURAS = setOf(AURA_BLOOD_MOON, AURA_CRIPPLE, AURA_MUD, AURA_WEB) + PER_CARD_AURAS.keys
/** Kolik karet navíc líznout kvůli Hvězdné observatoři (z aur vrácených [PlayerState.generateResources]). */
fun auraExtraDraw(fired: List<Aura>): Int = fired.filter { it.kind == AURA_OBSERVATORY }.sumOf { it.amount }
/** Kolik aur může mít hráč najednou (při další vypadne nejstarší). */
/** Nejvíc aur a zvlášť nejvíc kleteb na hráči. */
const val MAX_AURAS = 3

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
    castleHP: Int = 30,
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
    var brokeThrough: Boolean = false,
    /** Trvající efekty (Neprůrazná magie…), max [MAX_AURAS]. */
    val auras: MutableList<Aura> = mutableListOf(),
    /** Krvavý měsíc: bonus k útokům na hráče v TOMTO tahu (nastaví tik aury, vynuluje začátek tahu). */
    var attackBonusTurn: Int = 0,
    /** Ochromení: o kolik je v tomto tahu menší každé poškození (útok na hráče, hrad i hradby). */
    var damageMalusTurn: Int = 0,
    /** Pavoučí síť: v tomto tahu jde zahrát jen 1 karta, tah skončí i po [Combo]. */
    var webbedTurn: Boolean = false,
    /** Prokletá brána už v tomto soupeřově tahu zafungovala (vynuluje začátek vlastního tahu). */
    var gateFired: Boolean = false,
    /** Počítadlo spuštěných aur (pro animaci tiku) a druhy spuštěné naposledy. */
    var auraTickSeq: Int = 0,
    var lastAuraTick: List<String> = emptyList(),
    /** Trvalé posílení útoku karet podle baseId (Lich: Kostlivci +4) – viz [CardEffect.BoostCardAttack]. */
    val cardAttackBoost: MutableMap<String, Int> = mutableMapOf(),
    /** Platí pravidlo Únavy? Zatím jen offline Constructed (zkouška 2026-12-26). */
    var fatigueOn: Boolean = false,
    /** Kolik hradu ubrala poslední Únava (0 = ještě žádná). */
    var fatigue: Int = 0,
    /** Hrad a hradby na začátku hry (Poslední svého rodu). */
    val startCastle: Int = castleHP,
    val startWall: Int = wallHP,
    /** Online posílá server (klient svůj balíček nezná); null = spočítej z [deck]. */
    val uniqueDeckHint: Boolean? = null,
    /** Druhá fáze bosse kampaně: místo pádu hradu se jednou zvedne ([castleHP]). null = nemá, nebo už vstal. */
    var nextPhase: BossPhase? = null,
    /** Boss už bojuje ve druhé fázi. */
    var risen: Boolean = false
) {
    /** Hrad. Kdyby měl klesnout na nulu a boss má [nextPhase], vstane – ať ho srazila karta, kletba, nebo bomba. */
    var castleHP: Int = castleHP
        set(value) {
            val phase = nextPhase
            field = if (value > 0 || phase == null) value else phase.castle
            if (value <= 0 && phase != null) rise(phase)
        }

    private fun rise(phase: BossPhase) {
        nextPhase = null; risen = true
        wallHP = maxOf(wallHP, phase.wall).coerceAtMost(maxWall)
        for ((type, n) in phase.mines) mines[type] = (mines[type] ?: 0) + n
        auras.removeAll { it.kind in CURSE_AURAS }
    }

    /** V lízacím balíčku nejsou dvě stejné karty. */
    val uniqueDeck: Boolean get() = uniqueDeckHint ?: (deck.distinctBy { it.baseId }.size == deck.size)

    /** Kolik ubere příští líznutí z prázdného balíčku; 0 = balíček ještě není prázdný nebo pravidlo neplatí. */
    val fatigueNext: Int get() = if (fatigueOn && deck.isEmpty()) fatigue + FATIGUE_STEP else 0

    /** Kolik hradu by teď stálo líznutí [draws] karet (Únava za ty, které už v balíčku nejsou). */
    fun fatigueCost(draws: Int): Int =
        if (!fatigueOn) 0 else (1..(draws - deck.size).coerceAtLeast(0)).sumOf { fatigue + it * FATIGUE_STEP }


    /** Krvavý měsíc: bonus ke každému útoku na hráče. */
    val attackBonus: Int get() = attackBonusTurn
    /** Ochromení: o kolik je menší každé poškození v tomto tahu. */
    val damageMalus: Int get() = damageMalusTurn

    /** Je na hráči aspoň jedna kletba? */
    val cursed: Boolean get() = auras.any { it.kind in CURSE_AURAS && it.turnsLeft > 0 }

    /** Neprůrazná magie: hrad ani hradby teď nemohou klesnout. */
    val warded: Boolean get() = auras.any { it.kind == AURA_WARD && it.turnsLeft > 0 }

    /** Kolik kol ještě je který důl zablokovaný kletbou ([MINE_BLOCK_AURAS]); jen pro zobrazení. */
    val mineBlockedTurns: Map<ResourceType, Int> get() = buildMap {
        for (a in auras) if (a.turnsLeft > 0) MINE_BLOCK_AURAS[a.kind]?.forEach { t -> put(t, maxOf(get(t) ?: 0, a.turnsLeft)) }
    }

    /** Posílení útoku karty [baseId]: trvalé ([cardAttackBoost]) + aura Licha pro Kostlivce. */
    fun attackBoostFor(baseId: String): Int =
        (cardAttackBoost[baseId] ?: 0) + (if (baseId == SKELETON_ID) auras.filter { it.kind == AURA_LICH && it.turnsLeft > 0 }.sumOf { it.amount } else 0)
    /** Všechna posílení útoku karet (baseId → +N) pro náhled na kartách v ruce. */
    fun attackBoosts(): Map<String, Int> = buildMap {
        putAll(cardAttackBoost)
        attackBoostFor(SKELETON_ID).takeIf { it > 0 }?.let { put(SKELETON_ID, it) }
    }
    /**
     * Přidá auru/kletbu. Aury a kletby na hráči mají každé svých [MAX_AURAS] míst: stejný druh jen obnoví
     * počet kol (a hodnotu), nový druh se při plných místech nevejde a propadne (vrací false).
     */
    fun addAura(kind: String, turns: Int, amount: Int = 0): Boolean {
        auras.indexOfFirst { it.kind == kind }.takeIf { it >= 0 }?.let { i ->
            val a = auras[i]; auras[i] = Aura(kind, maxOf(a.turnsLeft, turns), maxOf(a.amount, amount)); return true }
        if (!hasAuraSlot(kind)) return false
        auras.add(Aura(kind, turns, amount))
        return true
    }

    /** Vejde se nová aura/kletba druhu [kind]? Aury a kletby ([CURSE_AURAS]) mají každé [MAX_AURAS] míst. */
    fun hasAuraSlot(kind: String): Boolean = auras.count { (it.kind in CURSE_AURAS) == (kind in CURSE_AURAS) } < MAX_AURAS

    /** Konec tahu vlastníka: aury s počtem kol 0 (Krvavý měsíc, Ochromení) dosloužily. */
    fun expireAuras() { auras.removeAll { it.turnsLeft <= 0 } }

    fun deepCopy(): PlayerState = PlayerState(
        castleHP                 = castleHP,
        wallHP                   = wallHP,
        maxWall                  = maxWall,
        resources                = resources.toMutableMap(),
        mines                    = mines.toMutableMap(),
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
        brokeThrough                    = brokeThrough,
        auras                           = auras.map { it.copy() }.toMutableList(),
        attackBonusTurn                 = attackBonusTurn,
        damageMalusTurn                 = damageMalusTurn,
        webbedTurn                      = webbedTurn,
        gateFired                       = gateFired,
        auraTickSeq                     = auraTickSeq,
        lastAuraTick                    = lastAuraTick,
        cardAttackBoost                 = cardAttackBoost.toMutableMap(),
        fatigueOn                       = fatigueOn,
        fatigue                         = fatigue,
        startCastle                     = startCastle,
        startWall                       = startWall,
        uniqueDeckHint                  = uniqueDeckHint,
        nextPhase                       = nextPhase,
        risen                           = risen
    )

    /**
     * Volá se na začátku každého tahu hráče:
     * 1. Aplikuje odložené suroviny, které dozrály (turnsLeft → 0).
     * 2. Generuje produkci dolů (přeskočí doly zablokované kletbou).
     * Vrací aury, které se na začátku tahu spouštějí ([TICK_AURAS]) – volající je
     * provede přes [applyAuraTicks] (Polní tábor potřebuje soupeře).
     */
    fun generateResources(): List<Aura> {
        // 0. Aury (trvající efekty) – odpočet na začátku vlastního tahu
        attackBonusTurn = 0; damageMalusTurn = 0; webbedTurn = false; gateFired = false
        auras.removeAll { it.turnsLeft <= 0 }   // pojistka: aura „0“ z minula (expireAuras se nezavolalo)
        // Kletby na doly platí v tomto tahu, pokud trvaly na jeho začátku (Kletba (1) = 1 tah bez produkce)
        val blockedNow = auras.flatMap { MINE_BLOCK_AURAS[it.kind].orEmpty() }.toSet()
        val fired = auras.filter { it.kind in TICK_AURAS && it.turnsLeft > 0 }.map { it.copy() }
        auras.forEach { if (it.kind !in PERMANENT_AURAS) it.turnsLeft-- }
        // Krvavý měsíc / Ochromení po posledním tiku platí ještě celý tah → zůstanou s 0 do konce tahu
        auras.removeAll { it.turnsLeft <= 0 && it.kind !in LINGER_AURAS }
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

        // 2. Produkce dolů (zablokované kletbou nevyrábí)
        for ((type, amount) in mines) {
            if (type !in blockedNow) resources[type] = ((resources[type] ?: 0) + amount).coerceAtMost(MAX_RESOURCE)
        }
        return fired
    }

    /** Vybraná nebo ukradená karta jde do ruky; když je plná, skončí v odkládacím balíčku (stejně jako na serveru). */
    fun takeCard(card: Card, maxHand: Int) { (if (hand.size < maxHand) hand else discardPile).add(card) }

    /**
     * Líže [count] karet. Pokud narazí na pascu (TrapOnDraw), spustí efekt okamžitě,
     * karta jde do odhodiště a hráč lízne náhradní kartu (nezapočítává se do limitu).
     *
     * Z prázdného balíčku se líže Únava ([fatigueOn]); bez ní lízání prostě skončí.
     *
     * @return [DrawResult] se seznamem spálených karet (ruka plná) a výbuchů (pasti).
     */
    fun drawCards(count: Int, maxHandSize: Int = 7): DrawResult {
        val burned = mutableListOf<Card>()
        val traps  = mutableListOf<Card>()
        var remaining = count
        while (remaining > 0) {
            if (deck.isEmpty()) {
                if (!fatigueOn) break
                // Únava: každé další líznutí z prázdného balíčku ubere hradu o [FATIGUE_STEP] víc. Hradby ani
                // Neprůrazná magie ji nezastaví, jinak by hra nemusela skončit. Do odhozených nejde.
                remaining--
                fatigue += FATIGUE_STEP
                castleHP -= fatigue
                traps.add(fatigueCard(fatigue))
                continue
            }
            val card = deck.removeAt(0)
            val trap = card.effects.filterIsInstance<CardEffect.TrapOnDraw>().firstOrNull()
            if (trap != null) {
                // Pasca: spustí efekt ihned na hráče, který lízl, karta jde do odhodiště.
                // remaining se NEsnižuje → hráč lízne náhradní kartu.
                val c0 = castleHP; val w0 = wallHP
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
                // Neprůrazná magie: past nesmí ubrat hrad ani hradby
                if (warded) { castleHP = maxOf(castleHP, c0); wallHP = maxOf(wallHP, w0) }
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

/**
 * Sešle kletbu [kind] na [opponent] za hráče [self]: Temný kodex ([AURA_CODEX], ∞) přidá kola.
 * Sílu Prokleté koruny řeší až tik ([cursePower]) – platí pak i pro kletby seslané dřív. Server castCurse v engine.js.
 */
fun castCurse(self: PlayerState, opponent: PlayerState, kind: String, turns: Int, amount: Int): Boolean {
    val extra = self.auras.filter { it.turnsLeft > 0 && it.kind == AURA_CODEX }.sumOf { it.amount }
    return opponent.addAura(kind, turns + extra, amount)
}

/** Prokletá koruna ([AURA_CROWN], ∞) u toho, kdo kletbu seslal ([caster]): kletba tikne 2× silněji (kletby na doly sílu nemají). Server cursePower v engine.js. */
fun cursePower(a: Aura, caster: PlayerState): Aura =
    if (a.kind in CURSE_AURAS && a.amount > 0 && caster.auras.any { it.kind == AURA_CROWN && it.turnsLeft > 0 }) a.copy(amount = a.amount * 2) else a

/** Karty, které sesílají kletbu – pro Temný kodex / Prokletou korunu (bez nich samých). Server curseCardPool. */
private val CURSE_CARD_EXCLUDE = setOf("185", "186")
fun curseCardPool(allCards: List<Card>): List<Card> = allCards.filter { !it.isPlaceholder && it.isCurseCard }
val Card.isCurseCard: Boolean get() = id !in CURSE_CARD_EXCLUDE && effects.any { it is CardEffect.AddAura && it.onOpponent && it.kind in CURSE_AURAS }
