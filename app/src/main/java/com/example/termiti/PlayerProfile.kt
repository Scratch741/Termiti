package com.example.termiti

import kotlinx.serialization.Serializable

/**
 * Hráčský profil – veškerý progress, měna a kosmetika.
 * Serializuje se do JSON a ukládá v SharedPreferences.
 */
@Serializable
data class PlayerProfile(
    val name: String,
    /** Pevný kód hráče od serveru (#4821), 0 = ještě nehrál online. Jméno se smí měnit, kód ne. */
    val code: Int = 0,

    // ── Avatar ────────────────────────────────────────────────────────────────
    val avatar: String = "player_icon_19",

    // ── Skin hradu ────────────────────────────────────────────────────────────
    val castleSkin: String = "castle_player",      // ID drawablu hradu hráče

    // ── Skin hradby ───────────────────────────────────────────────────────────
    val wallSkin: String = "wall_player",          // ID drawablu hradby hráče

    // ── Skin rubu karty ───────────────────────────────────────────────────────
    val cardBackSkin: String = "card_back_frame",  // ID drawablu rubu karty

    // ── Prapor (Aréna: visí za portrétem) ─────────────────────────────────────
    val bannerSkin: String = "banner_blue",        // ID z BANNER_SKINS

    /** Koupené vzhledy (ikony, ruby, prapory); ceny a odměny jsou v LOOK_LOCKS. */
    val ownedLooks: Set<String> = emptySet(),

    // ── Progress ─────────────────────────────────────────────────────────────
    val level: Int = 1,
    val xp: Int = 0,           // aktuální XP v rámci levelu

    // ── Měna ─────────────────────────────────────────────────────────────────
    val gold: Int = 0,         // otevírání balíčků / schopností
    val gems: Int = 0,         // kosmetika (cardback, hrad, zeď …)

    // ── Statistiky ───────────────────────────────────────────────────────────
    val winsOffline: Int = 0,
    val winsOnline: Int = 0,
    val totalGames: Int = 0,
    /** Výhry podle módu (MODE_* v Challenges.kt), offline i online – pro výzvy. */
    val modeWins: Map<String, Int> = emptyMap(),
    /** Posledních 5 online zápasů, nejnovější vpravo: W výhra, L prohra, D remíza (síň soubojů). */
    val recentOnline: String = "",
    /** Poslední online hry (gameId), za které už hráč odměnu dostal – výsledek může po výpadku přijít znovu. */
    val rewardedGames: List<String> = emptyList(),

    // ── Pasivní schopnosti ────────────────────────────────────────────────────
    val unlockedAbilities: Set<String> = emptySet(),   // koupené ability IDs
    val activeAbilities:   List<String> = emptyList(), // max 2 aktivní (může být méně)

    // ── Kolekce karet ─────────────────────────────────────────────────────────
    /** Počet vlastněných kopií každé karty: cardId → počet. */
    val cardCollection: Map<String, Int> = emptyMap(),
    /** Magický prach — měna na výrobu (crafting) karet. */
    val dust: Int = 0,
    /** Koupené (nebo získané) balíčky, které hráč ještě neotevřel. */
    val unopenedPacks: Int = 0,
    /** Kolik balíčků v řadě hráč otevřel bez legendární karty – pro záruku legendární. */
    val packsSinceLegendary: Int = 0,
    /** Obtížnosti roguelike, na kterých hráč dokončil run (RogueDifficulty.name) – odemykají další. */
    val rogueCleared: Set<String> = emptySet(),
    /**
     * Karty, které hráč již viděl v deck builderu — použito pro zvýraznění nově
     * získaných karet značkou "NOVÉ". Karta je přidána při prvním kliknutí na náhled.
     */
    val seenCards: Set<String> = emptySet(),
    /**
     * Přepínač pro testování / debug: true = hráč může použít všechny karty
     * bez ohledu na skutečnou kolekci.
     * Výchozí false — aktivovat ručně přes ProfileScreen nebo CardCollectionManager.setAllCardsUnlocked(true).
     */
    val allCardsUnlocked: Boolean = false,
    /** Totéž pro vzhledy (Profil → Debug); vypnutí zámky vrátí. */
    val allLooksUnlocked: Boolean = false
) {
    /** Kolik XP je potřeba pro přechod z [level] na [level]+1. */
    fun xpNeeded(): Int = xpForLevel(level)

    /** Celkový XP potřebný k dosažení daného levelu od nuly. */
    companion object {
        fun xpForLevel(level: Int): Int = when {
            level <= 5  -> 150
            level <= 15 -> 350
            level <= 30 -> 550
            else        -> 750
        }

        /**
         * Odměny za výsledek hry.
         * Vrátí trojici (xp, gold, gems).
         */
        fun rewardForResult(win: Boolean, online: Boolean): Triple<Int, Int, Int> = when {
            win && online  -> Triple(50, 25, 0)
            win && !online -> Triple(25, 10, 0)
            !win && online -> Triple(10,  5, 0)
            else           -> Triple( 5,  2, 0)   // prohra offline
        }
    }
}
