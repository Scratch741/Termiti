package com.example.termiti

// ── Handicap aplikovaný na HRÁČE při daném soupeři ───────────────────────────
data class PlayerHandicap(
    val extraCastle : Int = 0,                              // záporné = méně HP hradu
    val extraWall   : Int = 0,                              // záporné = méně hradeb
    val extraMagic  : Int = 0,                              // záporné = méně startovní magie
    val extraAttack : Int = 0,                              // záporné = méně startovního útoku
    val extraStones : Int = 0,                              // záporné = méně startovních kamenů
    val extraMines  : Map<ResourceType, Int> = emptyMap()  // záporné = zničený důl
)

// ── Jeden soupeř v kampani ────────────────────────────────────────────────────
/** Druhá fáze bosse: když mu má padnout hrad, vstane s [castle] hradu, aspoň [wall] hradbami a doly navíc; kletby z něj spadnou. */
data class BossPhase(val castle: Int, val wall: Int, val mines: Map<ResourceType, Int> = emptyMap())

data class CampaignOpponent(
    val id         : String,
    val name       : String,
    val title      : String,
    val avatar     : String,
    /** Plná ilustrace pro roster kartu (CampaignLocationScreen) – pokud null, spadne na [avatar]. */
    val cardArt    : String? = null,
    val description: String,
    val isBoss     : Boolean = false,

    // AI startovní stav
    val aiCastle      : Int = 30,
    val aiWall        : Int = 10,
    /** Strop hradeb AI (MAX_WALL = 40 pokud nenastaveno). Nízký strop u slabých soupeřů,
     *  aby jejich hradba na bojišti nevypadala vizuálně "prázdná" vůči globálním 50. */
    val aiMaxWall     : Int = MAX_WALL,
    val aiStartMagic  : Int = 0,
    val aiStartAttack : Int = 0,
    val aiStartStones : Int = 0,
    val aiExtraMines  : Map<ResourceType, Int> = emptyMap(),
    /** Kosmetický vzhled AI hradu/hradby na bojišti – jednotné pro celou lokaci
     *  (viz [castleSkinDrawable]/[wallSkinDrawable]), ne výchozí "castle_player"/"wall_player". */
    val aiCastleSkin  : String = "castle_player",
    val aiWallSkin    : String = "wall_player",
    /** Rub karet soupeře – lokace kampaně mají vlastní (card_back_goblin, …). */
    val aiCardBackSkin: String = "card_back_frame",
    /** Prapor soupeře za portrétem v Aréně – lokace mají vlastní (banner_goblins, …). */
    val aiBannerSkin  : String = "banner_red",

    val deckCardCounts: Map<String, Int>,
    /** Druhá fáze (Kasadya); obraz, text a nový portrét jsou v [BOSS_RISES]. */
    val phase2: BossPhase? = null,

    // Herní konfigurace souboje
    val winTarget          : Int = 60,  // výška hradu pro výhru hráče výstavbou (999 = nutno zabít)
    val aiWinTarget        : Int = 60,  // výška hradu pro výhru AI výstavbou
    val aiStartHandSize    : Int = 4,   // počet karet AI na začátku
    val playerStartHandSize: Int = 4,   // počet karet hráče na začátku

    val playerHandicap: PlayerHandicap = PlayerHandicap(),

    val rewardGold: Int = 50,
    val rewardGems: Int = 0,
    val rewardXp  : Int = 75
) {
    /** Localized display name — active language pack (by [id]) → built-in Czech [name] fallback. */
    val displayName: String get() = LanguageManager.campaignOpponentName(id, name)
    /** Jméno do cedulky na bojišti (vejde se asi 13 znaků); celé je v okně soupeře po klepnutí na portrét. */
    val shortName: String get() {
        LanguageManager.campaignStory(id)?.short?.ifBlank { null }?.let { return it }
        val base = displayName.removeSuffix(" ★")
        val short = LanguageManager.currentStrings.rogueShortNames.split("|").firstOrNull { it.substringBefore("=") == base }?.substringAfter("=") ?: return displayName
        return short + displayName.removePrefix(base)
    }
    /** Localized display title — active language pack (by [id]) → built-in Czech [title] fallback. */
    val displayTitle: String get() = LanguageManager.campaignOpponentTitle(id, title)
    /** Localized display description — active language pack (by [id]) → built-in Czech [description] fallback. */
    val displayDescription: String get() = LanguageManager.campaignOpponentDesc(id, description)
    /** Nástup před bojem ([BossIntro]): bossové lokací a všichni v Gehenně. */
    val hasIntro: Boolean get() = isBoss || id.startsWith("geh_") || id.startsWith("sin_")
    /** Příběh před bojem a po výhře; null = soupeř příběh nemá (soupeř roguelike). */
    val storyBefore: String? get() = LanguageManager.campaignStory(id)?.before?.ifBlank { null }
    val storyAfter: String? get() = LanguageManager.campaignStory(id)?.after?.ifBlank { null }
    /**
     * Portrét soupeře do hry (horní lišta, log, záznam hry). [avatar] bývá jen emoji nebo
     * sdílená ikona (player_icon_10), skutečný obrázek soupeře je [cardArt]. Výjimka: samostatný
     * portrét pro avatar (*_profil – Goblin král má v cardArt celou scénu na trůnu).
     */
    val portrait: String get() = if (avatar.endsWith("_profil")) avatar else cardArt ?: avatar
}

// ── Lokace = skupina soupeřů zakončená bossem ─────────────────────────────────
data class CampaignLocation(
    val id         : String,
    val name       : String,
    val emoji      : String,
    val description: String,
    val opponents  : List<CampaignOpponent>
) {
    val boss: CampaignOpponent get() = opponents.last()

    /** Localized display name — active language pack (by [id]) → built-in Czech [name] fallback. */
    val displayName: String get() = LanguageManager.campaignLocationName(id, name)
    /** Localized display description — active language pack (by [id]) → built-in Czech [description] fallback. */
    val displayDescription: String get() = LanguageManager.campaignLocationDesc(id, description)
}

// ── Celá kampaň ───────────────────────────────────────────────────────────────
//
//  Filozofie winTarget:
//  · winTarget nízký (45–55) → výstavba hradu je reálná alternativa k zabití,
//    zvlášť u malých balíčků, co rychle dojdou.
//  · winTarget vysoký (70–80) → u obranářů, kde výstavba trvá příliš dlouho.
//  · winTarget = 999 → u citadelních válečníků pozdní hry; výstavba = prohra.
//
//  Filozofie velikosti balíčku:
//  · Malý (18–24) → AI opakuje stejné karty; dojde rychle → výstavba viabilní.
//  · Velký (38–48) → AI vydrží věčně; musíš soupeře aktivně zničit.
//
object CampaignData {

    /** Poslední boss kampaně – po výhře nad ním následuje epilog. */
    const val FINAL_BOSS = "sin_rahovarth"

    /** Zdánlivý konec: lokace za ním se na mapě ukážou až po výhře nad ním. */
    const val HIDDEN_AFTER = "geh_sinister"

    /** Lokace, o kterých hráč ví: po Sinisterovi se ukáže zbytek příběhu, po Rahovarthovi portál s výzvou navíc. */
    val visibleLocations: List<CampaignLocation> get() = when {
        CampaignManager.allUnlocked || CampaignManager.isDefeated(FINAL_BOSS) -> locations
        else -> upTo(if (CampaignManager.isDefeated(HIDDEN_AFTER)) FINAL_BOSS else HIDDEN_AFTER)
    }
    private fun upTo(id: String) = locations.take(locations.indexOfFirst { l -> l.opponents.any { it.id == id } } + 1)

    val locations: List<CampaignLocation> = listOf(

        CampaignLocation(
            id = "loc_goblins", name = "Ostrov Thodos", emoji = "",
            description = "Vesničané jsou milí a lístek na loď je zadarmo. Skoro.",
            opponents = listOf(

                CampaignOpponent(
                    id = "gob_scout", name = "Goblin Průzkumník", title = "Drzý rváč",
                    avatar = "player_icon_10", cardArt = "goblin_pruzkumnik", description = "Nejslabší z tlupy. Postav hrad na 45 nebo ho sejmi.",
                    aiCastle = 25, aiWall = 5, aiMaxWall = 5,
                    deckCardCounts = mapOf(
                        "132" to 4, "046" to 2, "012" to 4, "D04" to 4,
                        "047" to 2
                    ),
                    winTarget = 45, aiWinTarget = 27,
                    rewardGold = 30
                ),

                CampaignOpponent(
                    id = "gob_looter", name = "Goblin Drancovač", title = "Mistr nepořádku",
                    avatar = "player_icon_10", cardArt = "goblin_drancovac", description = "Drancuje vesnice a pak se diví, proč ho nikdo nemá rád.",
                    aiCastle = 32, aiWall = 8, aiMaxWall = 8,
                    deckCardCounts = mapOf(
                        "046" to 3, "012" to 2, "056" to 3, "017" to 3,
                        "015" to 2, "050" to 3, "C12" to 1, "037" to 2,
                        "C31" to 2, "047" to 3
                    ),
                    winTarget = 57, aiWinTarget = 34,
                    rewardGold = 50
                ),

                CampaignOpponent(
                    id = "gob_bash", name = "Bash", title = "Netvor z jeskyně",
                    avatar = "player_icon_10", cardArt = "thodos_bash", description = "Ohnivý kruh, štít a špatná pověst.",
                    isBoss = true,
                    aiCastle = 32, aiWall = 8, aiMaxWall = 10,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf("003" to 2, "B01" to 2, 
                        "104" to 2, "109" to 3, "119" to 2, "001" to 3,
                        "004" to 4, "046" to 3, "056" to 2, "022" to 4,
                        "017" to 3, "015" to 1, "050" to 1, "038" to 3,
                        "054" to 2
                    ),
                    winTarget = 58, aiWinTarget = 38,
                    rewardGold = 150, rewardXp = 200
                ),

                CampaignOpponent(
                    id = "gob_guard", name = "Domobrana", title = "Bez rozkazu ani krok",
                    avatar = "player_icon_10", cardArt = "thodos_domobrana", description = "Schovává se za palisádou a čeká na rozkaz.",
                    aiCastle = 36, aiWall = 16, aiMaxWall = 18,
                    deckCardCounts = mapOf("010" to 4, "028" to 3, "029" to 2, "109" to 3, "104" to 2, "046" to 2, "022" to 3, "017" to 3, "015" to 2, "025" to 2, "098" to 2, "001" to 2),
                    winTarget = 60, aiWinTarget = 48,
                    rewardGold = 70
                ),

                CampaignOpponent(
                    id = "gob_king", name = "Goblin Král", title = "Pán tábora",
                    avatar = "goblin_kral_profil", cardArt = "goblin_kral", description = "Vládne ostrovu. Aspoň té části, kam vesničané nechodí.",
                    aiCastle = 40, aiWall = 14, aiMaxWall = 16,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "104" to 2, "001" to 3, "008" to 3, "004" to 2,
                        "046" to 2, "022" to 4, "017" to 5, "015" to 2,
                        "037" to 3, "026" to 2, "038" to 3
                    ),
                    winTarget = 60, aiWinTarget = 54,
                    rewardGold = 80
                ),

                CampaignOpponent(
                    id = "gob_fisher", name = "Rybář", title = "Nic tu není zadarmo",
                    avatar = "player_icon_10", cardArt = "thodos_rybar", description = "Vytahuje z tvé ruky a zásob, co se mu líbí.",
                    aiCastle = 36, aiWall = 10, aiMaxWall = 18, aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf("065" to 3, "197" to 3, "199" to 2, "196" to 3, "023" to 2, "017" to 3, "022" to 3, "012" to 2, "054" to 2, "015" to 1, "029" to 2, "046" to 2, "144" to 1),
                    winTarget = 62, aiWinTarget = 54,
                    rewardGold = 90
                ),

                CampaignOpponent(
                    id = "gob_priest", name = "Kněz", title = "Sbormistr u studny",
                    avatar = "player_icon_10", cardArt = "thodos_knez", description = "Kletby zabalené do zpěvu. Celá vesnice zná text.",
                    aiCastle = 42, aiWall = 14, aiMaxWall = 20, aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf("001" to 2, "003" to 4, "107" to 2, "163" to 2, "192" to 1, "037" to 3, "011" to 2, "013" to 2, "126" to 2, "113" to 2, "127" to 1, "029" to 2, "059" to 2, "196" to 2),
                    winTarget = 64, aiWinTarget = 60,
                    isBoss = true, rewardXp = 200,
                    rewardGold = 160,
                    aiStartHandSize = 5
                )
            ).map { it.copy(aiCastleSkin = "castle_player_4", aiWallSkin = "wall_goblin", aiCardBackSkin = "card_back_goblin", aiBannerSkin = "banner_goblins") }
        ),

        CampaignLocation(
            id = "loc_swamp", name = "Temný les", emoji = "",
            description = "Vysadili ho druidi, aby léčil. Teď se v něm umírá.",
            opponents = listOf(

                CampaignOpponent(
                    id = "swp_imp", name = "Imp", title = "Placený od stromu",
                    avatar = "player_icon_10", cardArt = "les_imp", description = "Krade, škrtá a utíká.",
                    aiCastle = 30, aiWall = 8, aiMaxWall = 8, aiStartMagic = 1,
                    deckCardCounts = mapOf(
                        "127" to 2, "137" to 2, "004" to 2, "065" to 2,
                        "003" to 4, "010" to 3, "028" to 2, "049" to 3,
                        "013" to 2, "084" to 3, "022" to 2
                    ),
                    winTarget = 60, aiWinTarget = 45,
                    rewardGold = 70
                ),

                CampaignOpponent(
                    id = "swp_necromancer", name = "Nekromancer", title = "Budí, koho nemá",
                    avatar = "player_icon_10", cardArt = "les_nekromancer",
                    description = "Kletby, oheň a nebožtíci, kterým se nechce vstávat.",
                    aiCastle = 37, aiWall = 10, aiMaxWall = 12,
                    aiStartMagic = 1,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf("166" to 3, 
                        "107" to 3, "124" to 2, "127" to 3, "037" to 2,
                        "013" to 1, "003" to 3, "049" to 3, "091" to 3, "059" to 3, "087" to 2, "089" to 2
                    ),
                    winTarget = 62, aiWinTarget = 52,
                    rewardGold = 80
                ),

                CampaignOpponent(
                    id = "swp_damien", name = "Damien", title = "Zahradník pekla",
                    avatar = "player_icon_10", cardArt = "les_damien",
                    description = "Zapaluje les i tvoje zásoby.",
                    aiCastle = 34, aiWall = 11, aiMaxWall = 14,
                    aiStartMagic = 2,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf(
                        "104" to 1, "124" to 3, "129" to 2, "138" to 3,
                        "037" to 2, "040" to 3, "077" to 2, "013" to 2,
                        "003" to 3, "049" to 2, "029" to 3, "023" to 3,
                        "021" to 3, "051" to 1
                    ),
                    winTarget = 64, aiWinTarget = 46,
                    playerHandicap = PlayerHandicap(extraMagic = -2),
                    rewardGold = 90
                ),

                CampaignOpponent(
                    id = "swp_nightmare", name = "Nightmare", title = "Pije z cizí studny",
                    avatar = "player_icon_10", cardArt = "handoo_nightmare", description = "Vysává ti zásoby i hrad. A srká u toho.",
                    aiCastle = 37, aiWall = 12,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf(
                        "066" to 2, "065" to 2, "071" to 3, "069" to 2,
                        "037" to 3, "013" to 2, "176" to 2, "003" to 3,
                        "107" to 2, "049" to 2, "029" to 3, "059" to 3,
                        "007" to 2, "012" to 2
                    ),
                    winTarget = 66, aiWinTarget = 58,
                    rewardGold = 105
                ),

                CampaignOpponent(
                    id = "swp_kukudrap", name = "Kukudrap", title = "Kuchařka z jeskyně",
                    avatar = "player_icon_10", cardArt = "bazina_jezibaba",
                    description = "Jed, kletby a domácí strava.",
                    aiCastle = 35, aiWall = 12, aiMaxWall = 15,
                    aiStartMagic = 2,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1
                    ),
                    deckCardCounts = mapOf(
                        "107" to 3, "109" to 7, "037" to 2, "068" to 3,
                        "003" to 3, "049" to 3, "065" to 2, "C28" to 2,
                        "029" to 3, "081" to 2, "013" to 1, "069" to 3
                    ),
                    winTarget = 65, aiWinTarget = 49,
                    rewardGold = 95
                ),

                CampaignOpponent(
                    id = "swp_hrdlorez", name = "Hrdlořez", title = "Pán volného háku",
                    avatar = "player_icon_10", cardArt = "gehenna_hrdlorez", description = "Bodne, otráví a počká, až vykrvácíš. Důl kamene −1.",
                    aiCastle = 38, aiWall = 12, aiMaxWall = 16,
                    aiStartMagic = 1,
                    deckCardCounts = mapOf("196" to 3, 
                        "100" to 3, "109" to 2, "122" to 3, "049" to 4,
                        "057" to 3, "089" to 2, "068" to 3,
                        "041" to 3, "074" to 3, "023" to 3, "006" to 2,
                        "D04" to 2
                    ),
                    winTarget = 66, aiWinTarget = 54,
                    rewardGold = 100
                ),

                CampaignOpponent(
                    id = "swp_shade", name = "Prokletá bludička", title = "Čaruje magii, která tě spálí",
                    avatar = "🔥", cardArt = "bazina_bludicka", description = "Pálí ti karty z ruky a krade je. Libuje si v chaosu. Hrad −5.",
                    aiCastle = 37, aiWall = 13, aiMaxWall = 16, aiStartMagic = 1,
                    aiExtraMines = mapOf(
                        ResourceType.MAGIC to 1, ResourceType.CHAOS to 1
                    ),
                    deckCardCounts = mapOf(
                        "108" to 2, "135" to 2, "137" to 2, "C19" to 2,
                        "C17" to 2, "037" to 2, "071" to 2, "069" to 2,
                        "C20" to 1, "059" to 2, "D05" to 2, "031" to 2,
                        "C31" to 3, "C22" to 5, "C11" to 3, "C28" to 2
                    ),
                    winTarget = 66, aiWinTarget = 67,
                    playerHandicap = PlayerHandicap(extraCastle = -5),
                    rewardGold = 110
                ),

                CampaignOpponent(
                    id = "swp_zombieking", name = "Král zombií", title = "Pán katakomb",
                    avatar = "player_icon_10", cardArt = "les_zombie_kral", description = "Kostlivci chodí v zástupu. Čím déle, tím hůř.",
                    aiCastle = 42, aiWall = 14,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf("B02" to 2, 
                        "166" to 4, "167" to 3, "168" to 2, "152" to 1,
                        "099" to 1, "037" to 2,
                        "013" to 3, "050" to 1, "007" to 2, "104" to 2,
                        "059" to 3, "029" to 3, "084" to 2
                    ),
                    winTarget = 75, aiWinTarget = 68,
                    rewardGold = 190,
                    isBoss = true,
                    rewardGems = 2,
                    rewardXp = 200
                )
            ).map { it.copy(aiCastleSkin = "castle_baziny", aiWallSkin = "wall_baziny", aiCardBackSkin = "card_back_baziny", aiBannerSkin = "banner_swamp") }
        ),

        CampaignLocation(
            id = "loc_pustina", name = "Mrazivá pustina", emoji = "",
            description = "Bývala to poušť. Pak někdo našel Ledový orb.",
            opponents = listOf(

                CampaignOpponent(
                    id = "mra_guardian", name = "Strážce Ledového orbu", title = "Neprojdeš",
                    avatar = "player_icon_10", cardArt = "mraz_strazce", description = "Ochromí tě mrazem a svůj poklad nepustí z rukou.",
                    aiCastle = 38, aiWall = 14,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf(
                        "163" to 3, "156" to 1, "003" to 4, "037" to 3, "049" to 3,
                        "013" to 2, "127" to 2, "107" to 2, "091" to 2, "029" to 3,
                        "059" to 3
                    ),
                    winTarget = 70, aiWinTarget = 60,
                    rewardGold = 120
                ),

                CampaignOpponent(
                    id = "mra_duo", name = "Drtikloub a Kosťolam", title = "Dva na jednoho",
                    avatar = "player_icon_10", cardArt = "mraz_dvojice", description = "Jeden drtí, druhý láme. O pořadí se hádají.",
                    aiCastle = 37, aiWall = 10,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf("163" to 1, "084" to 1, 
                        "136" to 2, "166" to 3, "181" to 1, "007" to 3, "022" to 3,
                        "050" to 1, "017" to 3, "104" to 2, "012" to 1, "179" to 2,
                        "059" to 3, "029" to 4
                    ),
                    winTarget = 75, aiWinTarget = 60,
                    rewardGold = 130
                ),

                CampaignOpponent(
                    id = "mra_lich", name = "Lich", title = "Bratr Mrazivého démona",
                    avatar = "player_icon_10", cardArt = "mraz_lich", description = "Kostlivci přicházejí po jednom, a pak všichni najednou.",
                    aiCastle = 39, aiWall = 13,
                    deckCardCounts = mapOf("163" to 1, 
                        "175" to 2, "166" to 4, "167" to 3, "168" to 1, "152" to 1,
                        "037" to 3, "013" to 2, "003" to 3, "099" to 1, "059" to 3,
                        "029" to 3, "084" to 2
                    ),
                    winTarget = 80, aiWinTarget = 68,
                    rewardGold = 140,
                    aiStartMagic = 1
                ),

                CampaignOpponent(
                    id = "mra_occultist", name = "Ledová okultistka", title = "Pravá ruka mrazu",
                    avatar = "player_icon_10", cardArt = "mraz_okultistka", description = "Ochromí tě, okrade a pak dorazí ledem.",
                    aiCastle = 42, aiWall = 14,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf(
                        "163" to 3, "176" to 2, "107" to 2, "192" to 1, "127" to 2, "003" to 3,
                        "022" to 2, "007" to 2, "037" to 3, "013" to 2,
                        "059" to 3, "029" to 3, "084" to 2
                    ),
                    winTarget = 85, aiWinTarget = 70,
                    rewardGold = 160,
                ),

                CampaignOpponent(
                    id = "mra_demon", name = "Mrazivý démon", title = "Ten, kdo zmrazil poušť",
                    avatar = "player_icon_10", cardArt = "mraz_demon", description = "Led, kletby a rány, po kterých zůstanou praskliny.",
                    aiCastle = 46, aiWall = 17,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1, ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "003" to 3, "127" to 2, "163" to 4, "143" to 1, "183" to 2,
                        "099" to 1, "054" to 1, "022" to 3, "007" to 2, "037" to 3,
                        "013" to 2, "059" to 3, "029" to 3, "084" to 2
                    ),
                    winTarget = 90, aiWinTarget = 75,
                    isBoss = true, rewardGems = 3, rewardXp = 200,
                    rewardGold = 220
                )
            ).map { it.copy(aiCastleSkin = "castle_hory", aiWallSkin = "wall_hory", aiCardBackSkin = "card_back_trpaslik", aiBannerSkin = "banner_dwarves") }
        ),

        CampaignLocation(
            id = "loc_dwarves", name = "Dominor", emoji = "",
            description = "Město ve skále, prázdná cela a král, který nemluví o synovi.",
            opponents = listOf(

                CampaignOpponent(
                    id = "dwf_obsidian", name = "Obsidián", title = "Strážce prastarých ruin",
                    avatar = "player_icon_10", cardArt = "dominor_obsidian", description = "Zeď, která chodí. A když dojde, spadne na tebe.",
                    aiCastle = 36, aiWall = 24, aiMaxWall = 45,
                    aiExtraMines = mapOf(ResourceType.STONES to 1),
                    deckCardCounts = mapOf(
                        "183" to 3, "018" to 3, "148" to 2, "002" to 4, "151" to 2,
                        "087" to 2, "030" to 3, "091" to 3, "007" to 2, "022" to 2,
                        "104" to 1, "014" to 1, "059" to 2
                    ),
                    winTarget = 88, aiWinTarget = 75,
                    rewardGold = 140
                ),

                CampaignOpponent(
                    id = "dwf_orcs", name = "Vůdce orků", title = "Majitel cizího dolu",
                    avatar = "player_icon_10", cardArt = "dominor_vudce_orku", description = "Sekery napřed, otázky potom.",
                    aiCastle = 30, aiWall = 12, aiMaxWall = 35,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "100" to 2, "104" to 2, "138" to 4, "022" to 2,
                        "012" to 2, "017" to 5, "053" to 2, "D06" to 2,
                        "091" to 2, "074" to 2, "015" to 2, "057" to 3
                    ),
                    winTarget = 65,
                    rewardGold = 85
                ),

                CampaignOpponent(
                    id = "dwf_lycosa", name = "Lycosa", title = "Královna pavouků",
                    avatar = "player_icon_10", cardArt = "dominor_lycosa", description = "Zamotá tě do sítě. Prokletou kořist kouše víc.",
                    aiCastle = 40, aiWall = 14,
                    aiStartAttack = 1,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "198" to 3, "199" to 3, "176" to 2, "163" to 1,
                        "196" to 3, "007" to 4, "054" to 2, "100" to 2,
                        "022" to 2, "104" to 2, "012" to 2, "059" to 3,
                        "029" to 3, "084" to 2
                    ),
                    winTarget = 80, aiWinTarget = 70, aiStartHandSize = 4,
                    rewardGold = 110,
                ),

                CampaignOpponent(
                    id = "dwf_ironclad", name = "Ocelák", title = "Železný nájemník",
                    avatar = "player_icon_10", cardArt = "dominor_ocelak", description = "Samé hradby. Prolomit, nebo zemřít.",
                    aiCastle = 33, aiWall = 22, aiMaxWall = 40,
                    aiExtraMines = mapOf(ResourceType.STONES to 1),
                    deckCardCounts = mapOf(
                        "139" to 1, "018" to 5, "002" to 5, "030" to 5,
                        "034" to 5, "036" to 5, "009" to 5, "063" to 4
                    ),
                    winTarget = 90, aiWinTarget = 62,
                    rewardGold = 120
                ),

                CampaignOpponent(
                    id = "dwf_hooded", name = "Postava v kápi", title = "Někdo, koho znáš",
                    avatar = "player_icon_10", cardArt = "pribeh_postava_kapi",
                    description = "Hraje jako ty. Občas i tvými kartami.",
                    isBoss = true,
                    aiCastle = 36, aiWall = 12, aiMaxWall = 20, aiStartMagic = 1,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf(
                        "099" to 2, "C41" to 3, "C42" to 2, "071" to 2,
                        "069" to 2, "107" to 3, "003" to 4, "127" to 2,
                        "021" to 2, "016" to 2, "037" to 3, "004" to 2,
                        "059" to 2, "029" to 4
                    ),
                    winTarget = 70, aiStartHandSize = 4, aiWinTarget = 75,
                    rewardGold = 230, rewardGems = 3, rewardXp = 200,
                )
            ).map { it.copy(aiCastleSkin = "castle_hory", aiWallSkin = "wall_hory", aiCardBackSkin = "card_back_trpaslik", aiBannerSkin = "banner_dwarves") }
        ),

        CampaignLocation(
            id = "loc_draunn", name = "Draunn", emoji = "",
            description = "Lodě, jablka a puklina, ve které někdo křičí.",
            opponents = listOf(

                CampaignOpponent(
                    id = "dra_werewolf", name = "Vlkodlak", title = "Postrach jabloní",
                    avatar = "player_icon_10", cardArt = "draunn_vlkodlak", description = "Trhá, kouše a krev zastavit nenechá.",
                    aiCastle = 39, aiWall = 12,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "179" to 3, "001" to 4, "007" to 4, "056" to 2,
                        "017" to 3, "144" to 2, "104" to 2, "012" to 2,
                        "C49" to 2, "047" to 2, "029" to 3, "081" to 2,
                        "057" to 2
                    ),
                    winTarget = 72, aiWinTarget = 68,
                    rewardGold = 115
                ),

                CampaignOpponent(
                    id = "dra_tainted", name = "Zkažený", title = "Hlídač staré pečeti",
                    avatar = "player_icon_10", cardArt = "draunn_zkazeny", description = "Hlídá, proklíná a hnije. V tomhle pořadí.",
                    aiCastle = 41, aiWall = 18,
                    aiExtraMines = mapOf(ResourceType.STONES to 1),
                    deckCardCounts = mapOf(
                        "197" to 3, "183" to 2, "191" to 2, "035" to 3,
                        "086" to 2, "163" to 2, "C50" to 2, "177" to 2,
                        "037" to 2, "050" to 2, "007" to 3, "148" to 1,
                        "084" to 2, "002" to 3
                    ),
                    winTarget = 78, aiWinTarget = 72,
                    rewardGold = 120
                ),

                CampaignOpponent(
                    id = "dra_hellscream", name = "Hellscream", title = "Už mu dlouho nikdo neodpověděl",
                    avatar = "player_icon_10", cardArt = "draunn_hellscream", description = "Křičí tak, že padá omítka. I ta tvoje.",
                    aiCastle = 42, aiWall = 13,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf(
                        "003" to 4, "147" to 2, "127" to 2, "C06" to 2,
                        "C24" to 2, "C26" to 2, "020" to 2, "053" to 2,
                        "013" to 2, "037" to 3, "012" to 2, "059" to 3,
                        "029" to 3, "023" to 2
                    ),
                    winTarget = 76, aiWinTarget = 70,
                    rewardGold = 125
                ),

                CampaignOpponent(
                    id = "dra_demor", name = "Demor", title = "Spáč na zlatě",
                    avatar = "player_icon_10", cardArt = "draunn_demor", description = "Pomalu vstává. Pak už nepřestane.",
                    aiCastle = 46, aiWall = 16,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "054" to 3, "079" to 2, "021" to 2, "007" to 4,
                        "104" to 2, "187" to 1, "158" to 2, "091" to 3,
                        "009" to 2, "084" to 3, "018" to 2, "163" to 2,
                        "012" to 2, "037" to 1
                    ),
                    winTarget = 85, aiWinTarget = 78,
                    isBoss = true, rewardGems = 3, rewardXp = 200,
                    rewardGold = 240
                )
            ).map { it.copy(aiCastleSkin = "castle_citadela", aiWallSkin = "wall_citadela", aiCardBackSkin = "card_back_citadela", aiBannerSkin = "banner_citadel") }
        ),

        CampaignLocation(
            id = "loc_citadel", name = "Drakhar", emoji = "",
            description = "Škola magie. Jeden učeň otevřel špatné dveře.",
            opponents = listOf(

                CampaignOpponent(
                    id = "cit_apprentice", name = "Učeň Drakharu", title = "Propadl z otvírání dveří",
                    avatar = "player_icon_10", cardArt = "drakhar_ucen", description = "Rituály, chaos a nedodělaný úkol.",
                    aiCastle = 42, aiWall = 14,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf(
                        "107" to 3, "120" to 2, "003" to 3, "C02" to 2,
                        "C24" to 3, "C26" to 3, "C03" to 1, "C29" to 2,
                        "C30" to 1, "C22" to 3, "C44" to 3, "C08" to 3,
                        "C11" to 3
                    ),
                    winTarget = 85,
                    playerHandicap = PlayerHandicap(extraAttack = -1),
                    rewardGold = 120,
                    aiWinTarget = 80
                ),

                CampaignOpponent(
                    id = "cit_spectral", name = "Spektrál", title = "Učí i po smrti",
                    avatar = "player_icon_10", cardArt = "drakhar_spektral", description = "Otráví ti zásoby a známkuje přísně.",
                    aiCastle = 46, aiWall = 20,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf(
                        "100" to 3, "121" to 2, "049" to 3, "003" to 5,
                        "013" to 3, "037" to 3, "069" to 3, "040" to 3,
                        "078" to 2, "D08" to 3, "061" to 3
                    ),
                    winTarget = 85, aiWinTarget = 68,
                    playerHandicap = PlayerHandicap(extraCastle = -3),
                    rewardGold = 130
                ),

                CampaignOpponent(
                    id = "cit_deathbringer", name = "Smrtonoš", title = "Úřední hodiny: pořád",
                    avatar = "player_icon_10", cardArt = "drakhar_smrtonos", description = "Seká, bubnuje a nechá tě krvácet.",
                    aiCastle = 43, aiWall = 15,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "104" to 2, "027" to 3, "012" to 3, "047" to 3,
                        "017" to 4, "007" to 4, "136" to 3, "179" to 3,
                        "054" to 3, "187" to 2, "138" to 3, "091" to 3
                    ),
                    winTarget = 999, aiWinTarget = 65,
                    rewardGold = 140
                ),

                CampaignOpponent(
                    id = "cit_guardian", name = "Temný Strážce", title = "Strážce dolních dveří",
                    avatar = "🛡️", cardArt = "citadela_strazce", description = "Sedí za hradbami a staví. Má spoustu času. Ty ne.",
                    aiCastle = 50, aiWall = 25,
                    aiStartAttack = 1,
                    aiExtraMines = mapOf(ResourceType.STONES to 1),
                    deckCardCounts = mapOf(
                        "183" to 3, "087" to 3, "084" to 3, "059" to 3,
                        "163" to 2, "061" to 3, "014" to 1, "104" to 2,
                        "007" to 4, "022" to 4, "023" to 3, "148" to 3,
                        "062" to 2
                    ),
                    winTarget = 90, aiWinTarget = 80,
                    rewardGold = 150
                ),

                CampaignOpponent(
                    id = "cit_shadow", name = "Stín zla", title = "Nejhorší věšák ve škole",
                    avatar = "player_icon_10", cardArt = "drakhar_stin_zla", description = "Krade karty, pálí je a boří ti doly.",
                    aiCastle = 45, aiWall = 18,
                    aiStartMagic = 1,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1, ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf(
                        "067" to 3, "070" to 2, "068" to 3, "046" to 3,
                        "071" to 3, "069" to 3, "C13" to 1, "C14" to 1,
                        "C15" to 1, "C19" to 2, "C46" to 2, "037" to 3,
                        "003" to 4, "127" to 3, "059" to 3
                    ),
                    winTarget = 999, aiWinTarget = 65,
                    playerStartHandSize = 3,
                    playerHandicap = PlayerHandicap(extraMines = mapOf(ResourceType.ATTACK to -1)),
                    rewardGold = 160
                ),

                CampaignOpponent(
                    id = "cit_efreet", name = "Efrít", title = "Nový knihovník",
                    avatar = "player_icon_10", cardArt = "drakhar_efrit", description = "Oheň na hrad i na hradby. Půjčuje jen jednou.",
                    aiCastle = 48, aiWall = 18,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "003" to 4, "127" to 2, "147" to 1, "019" to 3,
                        "053" to 3, "022" to 3, "051" to 2, "013" to 2,
                        "037" to 2, "015" to 2, "160" to 2, "031" to 2,
                        "084" to 3, "029" to 3
                    ),
                    winTarget = 999, aiWinTarget = 80,
                    rewardGold = 170
                ),

                CampaignOpponent(
                    id = "cit_phantom", name = "Přízrak", title = "Velitel školního dvora",
                    avatar = "player_icon_10", cardArt = "drakhar_prizrak", description = "Svolá mrtvé a nechá bubny mluvit.",
                    aiCastle = 48, aiWall = 18,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1, ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf("B03" to 2, 
                        "164" to 3, "109" to 2, "119" to 3, "158" to 3,
                        "027" to 2, "187" to 2, "023" to 3, "054" to 3,
                        "021" to 2, "104" to 2, "086" to 3,
                        "062" to 2, "059" to 3
                    ),
                    winTarget = 999, aiWinTarget = 72, aiStartHandSize = 5,
                    playerHandicap = PlayerHandicap(extraCastle = -3, extraWall = -3),
                    rewardGold = 200
                ),

                CampaignOpponent(
                    id = "cit_lord", name = "Stínový Lord", title = "Ředitel v zastoupení",
                    avatar = "☠️", cardArt = "citadela_pan", description = "Proklíná, krade a nakonec zavolá démona.",
                    isBoss = true,
                    aiCastle = 48, aiWall = 20,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1, ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf("B04" to 2, 
                        "052" to 1, "078" to 1, "184" to 1, "185" to 1,
                        "177" to 2, "C50" to 1, "179" to 3, "099" to 1,
                        "100" to 2, "003" to 2, "071" to 2,
                        "069" to 2, "037" to 2, "104" to 1, "062" to 3,
                        "087" to 3, "029" to 3, "084" to 2, "013" to 2
                    ),
                    winTarget = 999, aiWinTarget = 90,
                    playerHandicap = PlayerHandicap(extraCastle = -3),
                    rewardGold = 400, rewardGems = 6, rewardXp = 200
                )
            ).map { it.copy(aiCastleSkin = "castle_citadela", aiWallSkin = "wall_citadela", aiCardBackSkin = "card_back_citadela", aiBannerSkin = "banner_citadel") }
        ),

        CampaignLocation(
            id = "loc_komnaty", name = "Komnaty zla", emoji = "",
            description = "Sinister si tu vyráběl kamarády. A pak je zamkl.",
            opponents = listOf(

                CampaignOpponent(
                    id = "kom_silvos", name = "Silvos", title = "První povedený",
                    avatar = "player_icon_10", cardArt = "komnaty_silvos", description = "Pochoduje, bubnuje a neví kdy přestat.",
                    aiCastle = 47, aiWall = 18,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "027" to 3, "054" to 3, "189" to 2, "187" to 2, "007" to 3,
                        "104" to 2, "012" to 3, "017" to 2, "023" to 2, "059" to 3,
                        "029" to 3, "087" to 2
                    ),
                    winTarget = 999, aiWinTarget = 78,
                    rewardGold = 180
                ),

                CampaignOpponent(
                    id = "kom_yavimaya", name = "Yavimaya", title = "Učí se mluvit",
                    avatar = "player_icon_10", cardArt = "komnaty_yavimaya", description = "Dlouhý meč, tlustá zbroj a krátké věty.",
                    aiCastle = 50, aiWall = 20,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf("054" to 1, 
                        "164" to 3, "161" to 2, "158" to 2, "144" to 2, "183" to 2,
                        "022" to 3, "007" to 3, "104" to 2, "119" to 2, "084" to 3,
                        "059" to 3, "029" to 2
                    ),
                    winTarget = 999, aiWinTarget = 80,
                    rewardGold = 190,
                    aiStartAttack = 1
                ),

                CampaignOpponent(
                    id = "kom_viper", name = "Viper", title = "Je to had",
                    avatar = "player_icon_10", cardArt = "komnaty_viper", description = "Syčí, plete sítě a nohy raději schovává.",
                    aiCastle = 49, aiWall = 18,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "199" to 3, "196" to 3, "198" to 3, "176" to 1, "163" to 1, "003" to 2,
                        "022" to 2, "007" to 3, "012" to 2, "104" to 2, "037" to 1,
                        "059" to 3, "029" to 3, "087" to 2
                    ),
                    winTarget = 999, aiWinTarget = 80,
                    rewardGold = 195,
                    aiStartAttack = 1
                ),

                CampaignOpponent(
                    id = "kom_orochi", name = "Orochi", title = "Tři hlavy, žádná shoda",
                    avatar = "player_icon_10", cardArt = "komnaty_orochi", description = "Usekneš jednu hlavu a přijdou tři.",
                    aiCastle = 49, aiWall = 18,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf("007" to 1, 
                        "154" to 3, "155" to 2, "181" to 2, "166" to 3, "167" to 2,
                        "179" to 2, "109" to 2, "037" to 2, "012" to 2, "104" to 2,
                        "059" to 3, "029" to 3, "087" to 2
                    ),
                    winTarget = 999, aiWinTarget = 80,
                    rewardGold = 200,
                ),

                CampaignOpponent(
                    id = "kom_seth", name = "Seth", title = "Hlídá prázdné křeslo",
                    avatar = "player_icon_10", cardArt = "komnaty_seth", description = "Dlouhý meč, kletby a trpělivost.",
                    aiCastle = 51, aiWall = 22,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1, ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf(
                        "188" to 2, "184" to 1, "179" to 3, "100" to 2, "163" to 2,
                        "156" to 1, "023" to 3, "054" to 2, "007" to 2, "104" to 2,
                        "189" to 1, "059" to 3, "029" to 3, "087" to 3, "062" to 2
                    ),
                    winTarget = 999, aiWinTarget = 90, aiStartHandSize = 5,
                    isBoss = true, rewardGems = 6, rewardXp = 200,
                    rewardGold = 420
                )
            ).map { it.copy(aiCastleSkin = "castle_citadela", aiWallSkin = "wall_citadela", aiCardBackSkin = "card_back_citadela", aiBannerSkin = "banner_citadel") }
        ),

        CampaignLocation(
            id = "loc_dragon", name = "Gehenna", emoji = "",
            description = "Peklo, které vzniklo z lidské zloby. A někdo ti v něm chce pomoct.",
            opponents = listOf(

                CampaignOpponent(
                    id = "drg_infernal", name = "Infernal", title = "Hlídač kamenného mostu",
                    avatar = "player_icon_10", cardArt = "sopka_infernal", description = "Silná zeď a za ní těžké údery.",
                    aiCastle = 48, aiWall = 25,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "183" to 2, "087" to 2, "084" to 3, "029" to 3,
                        "C02" to 2, "C26" to 2, "C06" to 1, "007" to 4,
                        "022" to 2, "054" to 3, "079" to 2, "104" to 2,
                        "148" to 1, "051" to 1
                    ),
                    winTarget = 999, aiWinTarget = 80,
                    rewardGold = 180
                ),

                CampaignOpponent(
                    id = "drg_soulreaper", name = "Soulreaper", title = "Labužník",
                    avatar = "player_icon_10", cardArt = "sopka_soulreaper", description = "Karty ti ukradne nebo zdraží. Duši si nechá k dezertu.",
                    aiCastle = 44, aiWall = 18,
                    aiExtraMines = mapOf(ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf(
                        "C31" to 3, "C46" to 3, "C09" to 1, "C12" to 1,
                        "C13" to 1, "C14" to 1, "C15" to 1, "121" to 3,
                        "C40" to 2, "C02" to 3, "C24" to 2, "013" to 2,
                        "067" to 3, "003" to 2, "C05" to 1, "C11" to 3,
                        "059" to 2, "068" to 2
                    ),
                    winTarget = 999, aiWinTarget = 95,
                    playerHandicap = PlayerHandicap(extraMines = mapOf(ResourceType.STONES to -1)),
                    rewardGold = 240
                ),

                CampaignOpponent(
                    id = "drg_lucifer", name = "Lucifer", title = "Zlatý a dobře ví, že jo",
                    avatar = "player_icon_10", cardArt = "sopka_lucifer", description = "Posílá draky. Když nestačí, vytáhne sekery.",
                    aiCastle = 46, aiWall = 20,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "051" to 2, "078" to 2, "143" to 1, "146" to 2,
                        "021" to 2, "022" to 1, "007" to 2, "100" to 2,
                        "056" to 2, "017" to 3, "104" to 2, "076" to 1,
                        "012" to 2, "091" to 3, "087" to 3, "059" to 3,
                        "084" to 2, "029" to 2
                    ),
                    winTarget = 999, aiWinTarget = 95,
                    rewardGold = 350
                ),

                CampaignOpponent(
                    id = "drg_abaddon", name = "Abaddon", title = "Architekt spáleniště",
                    avatar = "player_icon_10", cardArt = "sopka_abaddon", description = "Spálí hradby i doly a teprve pak pošle vojsko.",
                    aiCastle = 46, aiWall = 22,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "021" to 2, "131" to 1, "147" to 1, "053" to 2,
                        "146" to 2, "C49" to 1, "158" to 2, "054" to 3,
                        "022" to 2, "007" to 2, "051" to 1, "104" to 2,
                        "012" to 2, "C26" to 2, "086" to 3, "029" to 3,
                        "057" to 3, "084" to 2
                    ),
                    winTarget = 999, aiWinTarget = 85,
                    playerHandicap = PlayerHandicap(extraCastle = -3),
                    rewardGold = 280
                ),

                CampaignOpponent(
                    id = "drg_laciel", name = "Laciel", title = "Otec démonů",
                    avatar = "player_icon_10", cardArt = "sopka_laciel", description = "Čtyři druhy draků a démon navrch.",
                    isBoss = false,
                    aiCastle = 44, aiWall = 15,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1, ResourceType.ATTACK to 1, ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf("052" to 1, 
                        "051" to 2, "078" to 2, "169" to 1, "C10" to 2,
                        "173" to 2, "161" to 2, "171" to 2, "160" to 3,
                        "174" to 2, "158" to 2, "023" to 1, "022" to 1,
                        "003" to 2, "007" to 2, "012" to 2, "037" to 2,
                        "C24" to 2, "087" to 3, "062" to 2, "029" to 3
                    ),
                    winTarget = 999, aiWinTarget = 100,
                    rewardGold = 400, rewardGems = 0, rewardXp = 75,
                ),

                CampaignOpponent(
                    id = "drg_baal", name = "Baal", title = "Obchodník s krví",
                    avatar = "player_icon_10", cardArt = "sopka_baal", description = "Zkopíruje tvé karty a schová se za neprůraznou magii.",
                    aiCastle = 58, aiWall = 22,
                    aiStartMagic = 2,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf("B06" to 2, 
                        "128" to 1, "156" to 2, "120" to 1, "037" to 2,
                        "016" to 2, "003" to 4, "127" to 3, "C41" to 2, "C42" to 1, "C49" to 2, "C47" to 1,
                        "C24" to 2, "107" to 3, "163" to 2, "C11" to 3,
                        "175" to 1, "084" to 3, "029" to 3
                    ),
                    winTarget = 999, aiWinTarget = 95, aiStartHandSize = 5,
                    playerHandicap = PlayerHandicap(extraCastle = -5, extraWall = -5),
                    rewardGold = 420
                ),

                CampaignOpponent(
                    id = "drg_flamewaker", name = "Flamewaker", title = "Pec se srdcem",
                    avatar = "player_icon_10", cardArt = "gehenna_flamewaker", description = "Oheň na hrad, oheň na hradby, oheň na zbytek.",
                    aiCastle = 52, aiWall = 20,
                    aiStartMagic = 1,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf("B07" to 2, 
                        "003" to 6, "127" to 3, "147" to 1, "053" to 1,
                        "021" to 1, "173" to 1, "160" to 1, "126" to 2,
                        "037" to 3, "013" to 2, "C05" to 1, "051" to 1,
                        "054" to 2, "023" to 2, "059" to 3, "029" to 3
                        ),
                    winTarget = 999, aiWinTarget = 95, aiStartHandSize = 5,
                    rewardGold = 600,
                    isBoss = true,
                    rewardGems = 8,
                    rewardXp = 200
                )
            ).map { it.copy(aiCastleSkin = "castle_drak", aiWallSkin = "wall_drak", aiCardBackSkin = "card_back_drak", aiBannerSkin = "banner_dragon") }
        ),

        CampaignLocation(
            id = "loc_gehenna", name = "Za pekelnou bránou", emoji = "",
            description = "Dovnitř se dostane jen pekelník. Nebo ty.",
            opponents = listOf(

                CampaignOpponent(
                    id = "geh_plaguemaster", name = "Plaguemaster", title = "Vrátný morové brány",
                    avatar = "player_icon_10", cardArt = "gehenna_plaguemaster", description = "Jed, krysy a kletby. Přibal si Očistu.",
                    aiCastle = 46, aiWall = 20,
                    aiExtraMines = mapOf(ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf("B08" to 2, 
                        "049" to 2, "107" to 2, "C50" to 1, "177" to 3,
                        "180" to 3, "133" to 1, "176" to 2, "163" to 2,
                        "185" to 1, "003" to 1, "037" to 2, "C24" to 2,
                        "013" to 2, "C11" to 3, "059" to 3, "029" to 3,
                        "031" to 2, "137" to 2
                    ),
                    winTarget = 999, aiWinTarget = 100,
                    playerHandicap = PlayerHandicap(extraMines = mapOf(ResourceType.ATTACK to -1)),
                    rewardGold = 300
                ),

                CampaignOpponent(
                    id = "geh_hollow", name = "Hollow", title = "Zlatá zbroj bez obsahu",
                    avatar = "player_icon_10", cardArt = "gehenna_hollow", description = "Démoni, draci a uvnitř nic.",
                    aiCastle = 40, aiWall = 12,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1, ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf("013" to 1, 
                        "052" to 2, "051" to 1, "078" to 1, "154" to 1,
                        "C06" to 1, "C47" to 1, "C49" to 1, "007" to 2,
                        "100" to 2, "C26" to 2, "C24" to 2, "104" to 2,
                        "012" to 2, "026" to 1, "C11" to 3, "087" to 3,
                        "062" to 2, "029" to 3, "084" to 2
                    ),
                    winTarget = 999, aiWinTarget = 100,
                    rewardGold = 320,
                ),

                CampaignOpponent(
                    id = "geh_corpsemaker", name = "Corpsemaker", title = "Krejčí z mrtvých",
                    avatar = "player_icon_10", cardArt = "gehenna_corpsemaker", description = "Kostlivci chodí v zástupu. Čím déle, tím hůř.",
                    aiCastle = 42, aiWall = 14,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1, ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf("B09" to 2, 
                        "166" to 4, "167" to 2, "168" to 2, "152" to 2,
                        "181" to 2, "175" to 1, "099" to 2, "037" to 2,
                        "013" to 3, "050" to 1, "007" to 1, "104" to 2,
                        "059" to 3, "029" to 3, "084" to 2
                    ),
                    winTarget = 999, aiWinTarget = 90,
                    rewardGold = 340
                ),

                CampaignOpponent(
                    id = "geh_eternal", name = "Eternal", title = "Věčná stráž",
                    avatar = "player_icon_10", cardArt = "gehenna_eternal", description = "Tluče těžce a nechá tě krvácet.",
                    aiCastle = 50, aiWall = 20,
                    aiStartAttack = 1,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf("027" to 1, "021" to 2, "017" to 3, 
                        "179" to 3, "001" to 3, "100" to 2,
                        "007" to 3, "022" to 2, "054" to 2, "104" to 2, "012" to 2, "026" to 2, "059" to 2,
                        "084" to 2, "029" to 3
                    ),
                    winTarget = 999, aiWinTarget = 85,
                    rewardGold = 360,
                ),

                CampaignOpponent(
                    id = "geh_deathhand", name = "Deathhand", title = "Rytíř s cizí rukou",
                    avatar = "🔥", cardArt = "gehenna_deathhand", description = "Sahá ti rovnou na hrad a bere si, co se mu líbí.",
                    aiCastle = 56, aiWall = 22,
                    aiExtraMines = mapOf(ResourceType.CHAOS to 1, ResourceType.STONES to 1),
                    deckCardCounts = mapOf("B10" to 2, 
                        "C45" to 4, "C44" to 3, "C47" to 2, "C05" to 2,
                        "048" to 2, "052" to 1, "026" to 2,
                        "C24" to 2, "C25" to 2, "C04" to 2, "013" to 2,
                        "C11" to 3, "029" to 3, "087" to 2
                    ),
                    winTarget = 999, aiWinTarget = 90,
                    playerHandicap = PlayerHandicap(extraCastle = -5),
                    rewardGold = 360
                ),

                CampaignOpponent(
                    id = "geh_blackhand", name = "Blackhand", title = "Poslední strážce",
                    avatar = "player_icon_10", cardArt = "gehenna_blackhand", description = "Sahá na hrad. Pozdravy od bratra.",
                    aiCastle = 40, aiWall = 14,
                    aiExtraMines = mapOf(ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf("059" to 1, "037" to 2, "003" to 2, "100" to 1, "B11" to 2, 
                        "C45" to 2, "C44" to 3, "C47" to 1, "C05" to 1,
                        "052" to 1, "026" to 1,
                        "C24" to 2, "C25" to 2, "C04" to 2, "013" to 2,
                        "C11" to 3, "029" to 3, "087" to 3
                    ),
                    winTarget = 999, aiWinTarget = 90,
                    rewardGold = 380,
                ),

                CampaignOpponent(
                    id = "geh_sinister", name = "Sinister", title = "Princ, který se omluvil",
                    avatar = "🔥", cardArt = "gehenna_sinister", description = "Kletby bez konce a zelené oči pod kápí.",
                    isBoss = true,
                    aiCastle = 54, aiWall = 22,
                    aiStartMagic = 1,
                    aiStartAttack = 1,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1, ResourceType.ATTACK to 1, ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf("050" to 1, "B12" to 2, 
                        "184" to 2, "185" to 1, "186" to 1,
                        "177" to 3, "107" to 2, "C50" to 2, "191" to 1,
                        "192" to 1, "188" to 1, "163" to 2, "C44" to 3,
                        "C47" to 2, "C05" to 2, "003" to 2, "C24" to 2,
                        "037" to 2, "013" to 2, "C11" to 3, "087" to 3,
                        "062" to 2, "029" to 2
                    ),
                    winTarget = 999, aiWinTarget = 110, aiStartHandSize = 5,
                    playerHandicap = PlayerHandicap(extraCastle = -3),
                    rewardGold = 800, rewardGems = 12, rewardXp = 300
                )
            ).map { it.copy(aiCastleSkin = "castle_gehenna", aiWallSkin = "wall_gehenna", aiCardBackSkin = "card_back_gehenna", aiBannerSkin = "banner_gehenna") }
        ),

        // Skryté do výhry nad Sinisterem (HIDDEN_AFTER)
        CampaignLocation(
            id = "loc_kerning", name = "Kerning", emoji = "",
            description = "Pod městem někdo spláchl kus Sinisterovy moci. A něco ho vypilo.",
            opponents = listOf(

                CampaignOpponent(
                    id = "kan_shooter", name = "Jeskynní střelec", title = "Zasypaný zaživa",
                    avatar = "player_icon_10", cardArt = "dul_strelec", description = "Šíp za šípem. Míří líp než dřív.",
                    aiCastle = 50, aiWall = 24, aiStartAttack = 1, aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf("007" to 2, "026" to 3, "008" to 1, "019" to 3, "196" to 3, "001" to 3, "022" to 2, "023" to 2, "012" to 3, "054" to 2, "100" to 3, "146" to 2, "144" to 1, "020" to 1, "059" to 3, "029" to 3, "087" to 2),
                    winTarget = 999, aiWinTarget = 90,
                    rewardGold = 330,
                    aiStartHandSize = 5
                ),

                CampaignOpponent(
                    id = "kan_monster", name = "Jeskynní netvor", title = "Ten, kdo měl klid",
                    avatar = "player_icon_10", cardArt = "dul_netvor", description = "Hora kamení, která nerada vstává.",
                    aiCastle = 40, aiWall = 16, aiExtraMines = mapOf(ResourceType.STONES to 1, ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf("151" to 2, "030" to 3, "062" to 2, "050" to 3, "143" to 1, "021" to 2, "007" to 3, "098" to 3, "100" to 2, "164" to 1, "104" to 2, "059" to 3, "029" to 3, "087" to 2),
                    winTarget = 999, aiWinTarget = 100,
                    rewardGold = 350
                ),

                CampaignOpponent(
                    id = "kan_occultist", name = "Okultistka", title = "Kletby podle knihy",
                    avatar = "player_icon_10", cardArt = "sopka_okultistka", description = "Magii mění v chaos a chaos v plameny.",
                    aiCastle = 50, aiWall = 20,
                    aiStartMagic = 1,
                    aiExtraMines = mapOf(ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf(
                        "126" to 2, "C24" to 2, "C27" to 2, "C25" to 2,
                        "037" to 2, "C29" to 1, "013" to 2, "003" to 3,
                        "C05" to 3, "C44" to 2, "C46" to 2, "C06" to 1,
                        "C51" to 2, "C11" to 3, "C07" to 2, "107" to 3,
                        "163" to 2
                    ),
                    winTarget = 999, aiWinTarget = 80,
                    playerHandicap = PlayerHandicap(extraCastle = -3),
                    rewardGold = 200
                ),

                CampaignOpponent(
                    id = "kan_servant", name = "Služebník temného hlasu", title = "Ten, kdo poslouchá tmu",
                    avatar = "player_icon_10", cardArt = "dul_sluzebnik", description = "Jednou útočí, jednou brání. Radí mu někdo jiný.",
                    aiCastle = 46, aiWall = 18, aiExtraMines = mapOf(ResourceType.CHAOS to 1, ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf("104" to 1, "054" to 2, "C05" to 3, "C44" to 2, "C11" to 3, "C47" to 1, "C22" to 2, "007" to 4, "100" to 2, "026" to 2, "188" to 1, "163" to 1, "108" to 1, "062" to 1, "013" to 1, "059" to 3, "029" to 3, "087" to 2),
                    winTarget = 999, aiWinTarget = 98,
                    rewardGold = 370,
                    aiStartHandSize = 5,
                    aiStartAttack = 0
                ),

                CampaignOpponent(
                    id = "kan_pirana", name = "Krvelačná piraňa", title = "Hejno pod mřížemi",
                    avatar = "player_icon_10", cardArt = "kanaly_pirana", description = "Spousta malých zubů. Kouše často a nechá tě krvácet.",
                    aiCastle = 52, aiWall = 18, aiStartAttack = 1, aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf("007" to 2, "100" to 2, "196" to 3, "179" to 3, "001" to 3, "046" to 2, "056" to 3, "123" to 2, "054" to 2, "012" to 3, "027" to 2, "023" to 2, "146" to 2, "029" to 3, "059" to 3),
                    winTarget = 999, aiWinTarget = 90,
                    rewardGold = 320,
                    aiStartHandSize = 5
                ),

                CampaignOpponent(
                    id = "kan_drowned", name = "Topivec", title = "Vděčný zákazník",
                    avatar = "player_icon_10", cardArt = "kanaly_topivec", description = "Podemílá hradby a stahuje tě ke dnu.",
                    aiCastle = 56, aiWall = 25, aiExtraMines = mapOf(ResourceType.ATTACK to 1, ResourceType.STONES to 1),
                    deckCardCounts = mapOf("104" to 1, "023" to 2, "054" to 2, "051" to 1, "197" to 1, "050" to 3, "194" to 2, "144" to 1, "007" to 4, "100" to 3, "049" to 2, "138" to 1, "029" to 3, "059" to 3, "062" to 2, "088" to 1, "021" to 2, "163" to 2, "013" to 2),
                    winTarget = 999, aiWinTarget = 92,
                    rewardGold = 340,
                    aiStartHandSize = 5,
                    playerHandicap = PlayerHandicap(extraCastle = -3)
                ),

                CampaignOpponent(
                    id = "kan_leviathan", name = "Leviatan", title = "Nevešel se zpátky",
                    avatar = "player_icon_10", cardArt = "kanaly_leviatan", description = "Tlustá kůže, dlouhé hradby. Útočí pomalu a jednou.",
                    aiCastle = 52, aiWall = 30, aiStartHandSize = 5, aiExtraMines = mapOf(ResourceType.STONES to 1, ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf("151" to 2, "087" to 3, "062" to 3, "057" to 3, "029" to 3, "148" to 1, "143" to 2, "131" to 1, "021" to 2, "079" to 2, "099" to 1, "059" to 3, "084" to 2, "104" to 2, "139" to 1),
                    winTarget = 999, aiWinTarget = 115,
                    rewardGold = 360
                ),

                CampaignOpponent(
                    id = "kan_rotter", name = "Hnilák z kanalizace", title = "Zedník proti své vůli",
                    avatar = "player_icon_10", cardArt = "kanaly_hnilak", description = "Krysy, jed a pěst velká jako vrata.",
                    aiCastle = 42, aiWall = 15, aiExtraMines = mapOf(ResourceType.ATTACK to 1, ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf("133" to 3, "180" to 2, "C50" to 1, "049" to 3, "007" to 2, "100" to 3, "143" to 1, "104" to 2, "017" to 2, "098" to 2, "C22" to 1, "C11" to 2, "029" to 3, "087" to 2, "059" to 2),
                    winTarget = 999, aiWinTarget = 92,
                    rewardGold = 360
                ),

                CampaignOpponent(
                    id = "kan_sabatha", name = "Sabatha", title = "Prodavačka temné vody",
                    avatar = "player_icon_10", cardArt = "kanaly_sabatha", description = "Kletby v lahvičkách. Vrátit je nejde.",
                    aiCastle = 52, aiWall = 22, aiStartMagic = 1, aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf("147" to 1, "107" to 3, "163" to 2, "192" to 1, "121" to 1, "003" to 5, "127" to 2, "D08" to 2, "126" to 2, "037" to 3, "013" to 3, "C24" to 2, "C44" to 2, "C05" to 2, "099" to 1, "059" to 3, "029" to 3),
                    winTarget = 999, aiWinTarget = 95,
                    rewardGold = 380,
                    playerHandicap = PlayerHandicap(extraCastle = -4),
                    aiStartHandSize = 4
                ),

                CampaignOpponent(
                    id = "kan_astaroth", name = "Astaroth", title = "Pán kanálů",
                    avatar = "player_icon_10", cardArt = "kanaly_astaroth", description = "Když ho skoro porazíš, teprve se naštve.",
                    aiCastle = 46, aiWall = 14, aiStartHandSize = 4, aiStartAttack = 0, aiExtraMines = mapOf(ResourceType.ATTACK to 1, ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf("054" to 2, "013" to 1, "050" to 1, "B19" to 2, "007" to 3, "100" to 3, "021" to 2, "133" to 2, "049" to 2, "C05" to 1, "C44" to 1, "026" to 2, "022" to 1, "104" to 1, "188" to 1, "C11" to 3, "087" to 2, "059" to 3, "029" to 3, "062" to 1),
                    winTarget = 999, aiWinTarget = 115,
                    isBoss = true,
                    rewardGems = 10,
                    rewardXp = 300,
                    rewardGold = 800,
                ),

                CampaignOpponent(
                    id = "kan_shadowsoul", name = "Shadowsoul", title = "Sběratel tváří",
                    avatar = "🔥", cardArt = "gehenna_shadowsoul", description = "Krade karty a hraje je proti tobě.",
                    aiCastle = 44, aiWall = 16,
                    aiStartMagic = 0,
                    aiExtraMines = mapOf(ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf("B14" to 2, 
                        "C17" to 2, "C18" to 1, "C40" to 2, "C41" to 2,
                        "C42" to 1, "C31" to 2, "C05" to 2,
                        "003" to 3, "099" to 2, "C24" to 2, "037" to 2,
                        "013" to 2, "C11" to 2, "029" to 3, "059" to 2,
                        "163" to 2
                    ),
                    winTarget = 999, aiWinTarget = 105,
                    rewardGold = 700,
                    isBoss = true, rewardGems = 8, rewardXp = 250
                ),

                CampaignOpponent(
                    id = "kan_kasadya", name = "Kasadya", title = "Jezdkyně z pekel",
                    avatar = "🔥", cardArt = "gehenna_kasadya", description = "Bubny, pochod, dva meče. Nezastaví, dokud něco stojí.",
                    aiCastle = 44, aiWall = 15,
                    aiStartAttack = 1,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1, ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf("B13" to 2, 
                        "027" to 3, "054" to 3, "012" to 3, "104" to 2,
                        "123" to 2, "144" to 2, "023" to 1, "007" to 2,
                        "017" to 2, "056" to 2, "146" to 2, "C49" to 1,
                        "189" to 2, "059" to 3, "029" to 3, "087" to 2
                    ),
                    phase2 = BossPhase(castle = 28, wall = 12, mines = mapOf(ResourceType.ATTACK to 1)),
                    winTarget = 999, aiWinTarget = 85, aiStartHandSize = 4,
                    rewardGold = 700,
                    isBoss = true, rewardGems = 8, rewardXp = 250
                )
            ).map { it.copy(aiCastleSkin = "castle_baziny", aiWallSkin = "wall_baziny", aiCardBackSkin = "card_back_baziny", aiBannerSkin = "banner_swamp") }
        ),

        CampaignLocation(
            id = "loc_exatram", name = "Exatram", emoji = "",
            description = "Svět za Tarkanovým portálem. Bydleli tu lidé.",
            opponents = listOf(

                CampaignOpponent(
                    id = "exa_banshee", name = "Banshee", title = "Poslední hlas města",
                    avatar = "player_icon_10", cardArt = "exatram_banshee", description = "Kletby, krvácení a kostlivci z čerstvých hrobů.",
                    aiCastle = 46, aiWall = 16, aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf("163" to 2, "107" to 2, "176" to 2, "179" to 3, "C50" to 2, "121" to 1, "166" to 4, "167" to 2, "013" to 2, "C24" to 2, "C26" to 2, "100" to 2, "023" to 1, "012" to 2, "104" to 2, "059" to 3, "029" to 3, "087" to 2),
                    winTarget = 999, aiWinTarget = 95,
                    rewardGold = 360
                ),

                CampaignOpponent(
                    id = "exa_doomguard", name = "Doomguard", title = "Smích v prázdném městě",
                    avatar = "player_icon_10", cardArt = "sopka_doomguard", description = "Udeří jednou. Rána pak krvácí ještě dlouho.",
                    aiCastle = 48, aiWall = 20,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf("B05" to 2, 
                        "179" to 4, "176" to 2, "C50" to 2, "163" to 2,
                        "100" to 2, "023" to 1, "007" to 1, "017" to 1,
                        "104" to 2, "013" to 2, "C26" to 2, "085" to 1,
                        "160" to 3, "084" to 3, "029" to 3
                    ),
                    winTarget = 999, aiWinTarget = 100,
                    playerStartHandSize = 3,
                    rewardGold = 370
                ),

                CampaignOpponent(
                    id = "exa_azazel", name = "Azazel", title = "Lučištník pekelné armády",
                    avatar = "player_icon_10", cardArt = "sopka_azazel", description = "Jeden šíp nestačí. Proto jich posílá celou řadu.",
                    aiCastle = 54, aiWall = 18,
                    aiStartAttack = 2,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "125" to 2, "001" to 3, "008" to 3, "019" to 3,
                        "020" to 2, "C43" to 1, "123" to 3, "144" to 3,
                        "012" to 3, "104" to 2, "054" to 3, "C06" to 2,
                        "051" to 1, "022" to 4, "059" to 2, "029" to 2,
                        "026" to 3
                    ),
                    winTarget = 999, aiWinTarget = 80, aiStartHandSize = 5,
                    playerHandicap = PlayerHandicap(extraCastle = -3, extraWall = -3),
                    rewardGold = 380
                ),

                CampaignOpponent(
                    id = "exa_summoner", name = "Summoner", title = "Zahradník mrtvých",
                    avatar = "player_icon_10", cardArt = "exatram_summoner", description = "Co padne, to mu znovu vyroste.",
                    aiCastle = 48, aiWall = 18, aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf("084" to 1, "168" to 2, "167" to 3, "181" to 2, "169" to 1, "152" to 1, "175" to 1, "013" to 3, "037" to 2, "016" to 1, "166" to 2, "104" to 2, "007" to 2, "100" to 2, "163" to 3, "176" to 2, "099" to 1, "059" to 3, "029" to 3, "087" to 2),
                    winTarget = 999, aiWinTarget = 100,
                    rewardGold = 700,
                    isBoss = true, rewardGems = 9, rewardXp = 270
                )
            ).map { it.copy(aiCastleSkin = "castle_citadela", aiWallSkin = "wall_citadela", aiCardBackSkin = "card_back_citadela", aiBannerSkin = "banner_citadel") }
        ),

        CampaignLocation(
            id = "loc_sin", name = "Síň smrti", emoji = "",
            description = "Kdo vyhraje, získá pozornost. Zatím o ni nikdo dvakrát nestál.",
            opponents = listOf(

                CampaignOpponent(
                    id = "sin_damned", name = "Zatracený", title = "Vítěz, který zůstal",
                    avatar = "player_icon_10", cardArt = "sin_zatraceny", description = "Jed, sítě a pavouci. Čeká, až zeslábneš.",
                    aiCastle = 50, aiWall = 22, aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf("179" to 2, "104" to 2, "049" to 3, "198" to 3, "199" to 2, "196" to 3, "054" to 2, "007" to 4, "100" to 3, "144" to 2, "163" to 1, "023" to 2, "012" to 2, "059" to 3, "029" to 3, "087" to 2),
                    winTarget = 999, aiWinTarget = 95,
                    rewardGold = 390,
                    aiStartHandSize = 5
                ),

                CampaignOpponent(
                    id = "sin_nybras", name = "Nybras", title = "Grrrrrrrrrrrrrrr",
                    avatar = "player_icon_10", cardArt = "sin_nybras", description = "Přivede si krysy. Spoustu krys.",
                    aiCastle = 40, aiWall = 16, aiExtraMines = mapOf(ResourceType.ATTACK to 1, ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf("133" to 2, "180" to 2, "C50" to 1, "007" to 3, "100" to 2, "017" to 2, "056" to 3, "179" to 2, "C05" to 2, "C11" to 2, "049" to 2, "023" to 1, "C22" to 1, "059" to 3, "029" to 3, "087" to 2),
                    winTarget = 999, aiWinTarget = 92,
                    rewardGold = 390
                ),

                CampaignOpponent(
                    id = "sin_agares", name = "Agares", title = "První zápasník",
                    avatar = "player_icon_10", cardArt = "sin_agares", description = "Dvě šavle a žádný plán. Většinou to stačí.",
                    aiCastle = 54, aiWall = 24, aiStartAttack = 1, aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf("020" to 2, "023" to 3, "007" to 3, "100" to 3, "123" to 2, "054" to 2, "012" to 3, "027" to 2, "144" to 2, "104" to 2, "146" to 2, "019" to 2, "059" to 3, "029" to 3, "087" to 2),
                    winTarget = 999, aiWinTarget = 92,
                    rewardGold = 400,
                    aiStartHandSize = 5
                ),

                CampaignOpponent(
                    id = "sin_zagan", name = "Zagan", title = "Uchazeč do Legie smrti",
                    avatar = "player_icon_10", cardArt = "sin_zagan", description = "Boří hradby hlavou. Přilbu nosí jen pro parádu.",
                    aiCastle = 52, aiWall = 26, aiExtraMines = mapOf(ResourceType.ATTACK to 1, ResourceType.STONES to 1),
                    deckCardCounts = mapOf("100" to 2, "020" to 2, "050" to 3, "146" to 3, "144" to 2, "143" to 2, "021" to 2, "007" to 3, "104" to 2, "148" to 1, "030" to 2, "062" to 1, "012" to 2, "059" to 3, "029" to 3, "087" to 2),
                    winTarget = 999, aiWinTarget = 95,
                    rewardGold = 410,
                    aiStartHandSize = 5
                ),

                CampaignOpponent(
                    id = "sin_barbas", name = "Barbas", title = "Osm nohou, jeden pán",
                    avatar = "player_icon_10", cardArt = "sin_barbas", description = "Lepí ti karty na ruku a pálí hrad.",
                    aiCastle = 54, aiWall = 28, aiStartHandSize = 5, aiExtraMines = mapOf(ResourceType.ATTACK to 1, ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf("198" to 3, "199" to 2, "003" to 5, "127" to 2, "163" to 2, "176" to 1, "107" to 2, "013" to 3, "126" to 2, "023" to 2, "196" to 2, "099" to 1, "059" to 3, "029" to 3, "087" to 2),
                    winTarget = 999, aiWinTarget = 95,
                    rewardGold = 420,
                    aiStartMagic = 1
                ),

                CampaignOpponent(
                    id = "sin_dagon", name = "Dagon", title = "Ten, který nikdy nezklamal",
                    avatar = "player_icon_10", cardArt = "sin_dagon", description = "Mlčí, staví zeď a pak jednou udeří.",
                    aiCastle = 50, aiWall = 22, aiStartHandSize = 5, aiExtraMines = mapOf(ResourceType.ATTACK to 1, ResourceType.STONES to 1),
                    deckCardCounts = mapOf("151" to 2, "030" to 2, "062" to 2, "131" to 1, "143" to 1, "021" to 2, "079" to 2, "007" to 3, "100" to 2, "181" to 1, "188" to 1, "104" to 2, "169" to 1, "059" to 3, "029" to 3, "087" to 2),
                    winTarget = 999, aiWinTarget = 115,
                    rewardGold = 430
                ),

                CampaignOpponent(
                    id = "sin_sitri", name = "Sitri", title = "Host z jiné dimenze",
                    avatar = "player_icon_10", cardArt = "sin_sitri", description = "Bere si karty, které ještě ani nevíš, že máš.",
                    aiCastle = 58, aiWall = 30, aiStartHandSize = 5, aiExtraMines = mapOf(ResourceType.CHAOS to 1, ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf("021" to 1, "104" to 2, "B20" to 2, "C17" to 2, "C40" to 2, "C05" to 4, "C47" to 1, "C11" to 3, "C22" to 2, "C44" to 1, "007" to 4, "100" to 3, "054" to 3, "C09" to 1, "059" to 3, "029" to 3, "087" to 2),
                    winTarget = 999, aiWinTarget = 105,
                    isBoss = true, rewardGems = 12, rewardXp = 300,
                    rewardGold = 900,
                    aiStartAttack = 1,
                    playerHandicap = PlayerHandicap(extraCastle = -4)
                ),

                CampaignOpponent(
                    id = "sin_rahovarth", name = "Rahovarth", title = "Temný pán",
                    avatar = "🔥", cardArt = "rahovarth_kral", description = "Vezme ti karty, doly i trpělivost. Vždy s úsměvem.",
                    aiCastle = 60, aiWall = 30,
                    aiStartMagic = 1,
                    aiExtraMines = mapOf(ResourceType.CHAOS to 1, ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf("013" to 1, "062" to 1, "059" to 2, "C22" to 2, "B16" to 1, "B15" to 3, 
                        "C09" to 1, "121" to 1,
                        "C40" to 2, "C44" to 2,
                        "C47" to 1, "188" to 1,
                        "003" to 3, "127" to 2, "C24" to 3, "C11" to 3,
                        "087" to 2, "029" to 4
                    ),
                    winTarget = 999, aiWinTarget = 100, aiStartHandSize = 5,
                    rewardGold = 1000,
                    isBoss = true,
                    rewardGems = 15,
                    rewardXp = 400,
                    playerHandicap = PlayerHandicap(extraCastle = -3)
                )
            ).map { it.copy(aiCastleSkin = "castle_gehenna", aiWallSkin = "wall_gehenna", aiCardBackSkin = "card_back_gehenna", aiBannerSkin = "banner_gehenna") }
        ),

        // Výzva po dohrání kampaně: na mapě až po výhře nad Rahovarthem (FINAL_BOSS), příběh končí i bez ní
        CampaignLocation(
            id = "loc_portal", name = "Jiná dimenze", emoji = "",
            description = "Portál, který tu včera nebyl. Něco z druhé strany klepe.",
            opponents = listOf(

                CampaignOpponent(
                    id = "vyz_shadowbeast", name = "Shadowbeast", title = "Temná bytost z jiné dimenze",
                    avatar = "🔥", cardArt = "vyzva_shadowbeast", description = "Zabít ho jednou nestačí. Potom se teprve naštve.",
                    aiCastle = 44, aiWall = 20,
                    aiStartAttack = 1,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 2, ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf("B20" to 3, "007" to 3, "023" to 2, "123" to 2, "056" to 2, "144" to 2,
                        "054" to 2, "012" to 3, "104" to 2, "C49" to 1, "188" to 1,
                        "C05" to 2, "C47" to 1, "C22" to 1, "C11" to 3, "163" to 2,
                        "029" to 3, "059" to 3, "087" to 2
                    ),
                    phase2 = BossPhase(castle = 28, wall = 15, mines = mapOf(ResourceType.ATTACK to 1, ResourceType.CHAOS to 1)),
                    winTarget = 999, aiWinTarget = 120, aiStartHandSize = 5,
                    isBoss = true,
                    rewardGold = 1500,
                    rewardGems = 25,
                    rewardXp = 600
                )
            ).map { it.copy(aiCastleSkin = "castle_gehenna", aiWallSkin = "wall_gehenna", aiCardBackSkin = "card_back_gehenna", aiBannerSkin = "banner_gehenna") }
        )
    )
}
