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
    val hasIntro: Boolean get() = isBoss || id.startsWith("geh_")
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
    const val FINAL_BOSS = "geh_sinister"

    val locations: List<CampaignLocation> = listOf(

        // ════════════════════════════════════════════════════════════════════
        // LOKACE 1 – Goblinský tábor
        // winTarget: 45 → 48 → 52 → 55 → 57 → 58 → 59 → 60 → 60 → 62
        // Balíčky:   18 → 20 → 22 → 24 → 25 → 26 → 27 → 28 → 30 → 32
        // ════════════════════════════════════════════════════════════════════
        CampaignLocation(
            id = "loc_goblins", name = "Goblinský tábor", emoji = "🌲",
            description = "Zanedbaný tábor goblinů. Slabí, ale přemnožení.",
            opponents = listOf(

                // 1 ── 16 karet, winTarget 45 ───────────────────────────────
                // Malý balíček + nízký winTarget = výstavba je nejjednodušší cesta.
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

                // 2 ── 22 karet, winTarget 48 ───────────────────────────────
                CampaignOpponent(
                    id = "gob_archer", name = "Goblin Lučištník", title = "Ostrostřelec z kopce",
                    avatar = "player_icon_10", cardArt = "goblin_lucistnik", description = "Střílí šípy na hradby. Aspoň míří správným směrem.",
                    aiCastle = 27, aiWall = 6, aiMaxWall = 6,
                    deckCardCounts = mapOf("008" to 2, "196" to 2, "046" to 4, "012" to 3, "D04" to 3, "022" to 2,
                        "019" to 4, "C21" to 2),
                    winTarget = 48, aiWinTarget = 29,
                    rewardGold = 35
                ),

                // 3 ── 26 karet, winTarget 52 ───────────────────────────────
                CampaignOpponent(
                    id = "gob_shaman", name = "Goblin Šaman", title = "Čaroděj bez školy",
                    avatar = "player_icon_10", cardArt = "goblin_saman", description = "Neumí kouzlit, ale dělá, že ano.",
                    aiCastle = 28, aiWall = 7, aiStartMagic = 1, aiMaxWall = 7,
                    deckCardCounts = mapOf(
                        "113" to 4, "132" to 3, "046" to 3, "D04" to 3,
                        "047" to 2, "003" to 3, "013" to 2, "037" to 2
                    ),
                    winTarget = 52, aiWinTarget = 29,
                    rewardGold = 40
                ),

                // 4 ── 23 karet, winTarget 55 ───────────────────────────────
                CampaignOpponent(
                    id = "gob_warrior", name = "Goblin Válečník", title = "Rváč s klackem",
                    avatar = "player_icon_10", cardArt = "goblin_valecnik", description = "Přišel o zbraň. Teď bojuje klackem.",
                    aiCastle = 30, aiWall = 8, aiMaxWall = 8,
                    deckCardCounts = mapOf(
                        "104" to 2, "132" to 3, "046" to 3, "012" to 3,
                        "047" to 4, "020" to 2, "017" to 3, "054" to 3
                    ),
                    winTarget = 55, aiWinTarget = 32,
                    rewardGold = 45
                ),

                // 5 ── 25 karet, winTarget 57 ───────────────────────────────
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

                // 6 ── 26 karet, winTarget 58, hráč lízne jen 3 karty ───────
                // Berserk překvapí menší rukou na startu.
                CampaignOpponent(
                    id = "gob_berserker", name = "Goblin Berserk", title = "Zuřivý houf jednoho",
                    avatar = "player_icon_10", cardArt = "goblin_berserk", description = " Startovní ruka: 3 karty. Pozor na jeho hradby!",
                    aiCastle = 34, aiWall = 7, aiMaxWall = 7,
                    deckCardCounts = mapOf(
                        "104" to 1, "132" to 4, "046" to 3, "012" to 3,
                        "017" to 2, "015" to 2, "050" to 3, "037" to 2,
                        "024" to 3, "006" to 2, "023" to 2, "056" to 2
                    ),
                    winTarget = 58, aiWinTarget = 36,
                    playerStartHandSize = 3,
                    rewardGold = 55
                ),

                // 7 ── 27 karet, winTarget 59 ───────────────────────────────
                CampaignOpponent(
                    id = "gob_troll", name = "Goblin Troll", title = "Rád boří hradby.",
                    avatar = "player_icon_10", cardArt = "goblin_troll", description = "Velký pro goblina. Specialita: boření hradeb.",
                    aiCastle = 35, aiWall = 10, aiMaxWall = 10,
                    deckCardCounts = mapOf(
                        "104" to 2, "119" to 2, "046" to 2, "012" to 3,
                        "047" to 3, "017" to 2, "027" to 2, "015" to 2,
                        "050" to 3, "053" to 3, "098" to 3
                    ),
                    winTarget = 59, aiWinTarget = 37,
                    rewardGold = 60
                ),

                // 8 ── 29 karet, winTarget 60 ───────────────────────────────
                CampaignOpponent(
                    id = "gob_commander", name = "Goblin Velitel", title = "Vůdce tlupy",
                    avatar = "player_icon_10", cardArt = "goblin_velitel", description = "Velí ostatním. Alespoň trochu ví, co dělá.",
                    aiCastle = 37, aiWall = 10, aiMaxWall = 10,
                    deckCardCounts = mapOf(
                        "104" to 2, "109" to 4, "001" to 3, "046" to 2,
                        "012" to 3, "056" to 2, "020" to 2, "017" to 2,
                        "015" to 2, "050" to 3, "037" to 2, "055" to 2
                    ),
                    winTarget = 60, aiWinTarget = 39,
                    rewardGold = 65
                ),

                // 9 ── 31 karet, winTarget 60, AI má extra mine útoku ────────
                CampaignOpponent(
                    id = "gob_warchief", name = "Goblin Válečný náčelník", title = "Téměř nebezpečný",
                    avatar = "player_icon_10", cardArt = "goblin_valecny_nacelnik", description = "Jeden krok od trůnu. Sekyrníci a přímé zásahy.",
                    aiCastle = 38, aiWall = 11, aiMaxWall = 11,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "104" to 2, "001" to 3, "008" to 3, "004" to 2,
                        "046" to 2, "022" to 4, "017" to 5, "015" to 2,
                        "037" to 3, "026" to 2, "038" to 3
                    ),
                    winTarget = 60, aiWinTarget = 40,
                    rewardGold = 80
                ),

                // 10 BOSS ── 37 karet, winTarget 62, AI lízne 5 karet ────────
                CampaignOpponent(
                    id = "gob_king", name = "Goblin Král", title = "Pán tábora",
                    avatar = "goblin_kral_profil", cardArt = "goblin_kral", description = "Král goblinů. 5 karet v ruce a doly útoku navíc.",
                    isBoss = true,
                    aiCastle = 40, aiWall = 12, aiMaxWall = 12,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "104" to 2, "109" to 3, "119" to 2, "001" to 3,
                        "004" to 4, "046" to 3, "056" to 2, "022" to 4,
                        "017" to 5, "015" to 1, "050" to 3, "038" to 3,
                        "054" to 2
                    ),
                    winTarget = 62, aiStartHandSize = 5, aiWinTarget = 42,
                    rewardGold = 150, rewardXp = 200
                )
            ).map { it.copy(aiCastleSkin = "castle_player_4", aiWallSkin = "wall_goblin", aiCardBackSkin = "card_back_goblin", aiBannerSkin = "banner_goblins") }
        ),

        // ════════════════════════════════════════════════════════════════════
        // LOKACE 2 – Magické bažiny
        // winTarget: 60 → 60 → 62 → 62 → 64 → 65 → 66 → 66 → 68 → 70
        // Téma: magie, jed a krádeže zdrojů. Bažiňáci nestaví – rozkládají.
        // Hradby drží nízko (aiMaxWall 8–20); nebezpečí je v odsávání zdrojů,
        // pálení karet a bombách v balíčku, ne v tvrdém úderu.
        // Balíčky: 24 → 25 → 26 → 27 → 28 → 29 → 30 → 31 → 33 → 36
        // ════════════════════════════════════════════════════════════════════
        CampaignLocation(
            id = "loc_swamp", name = "Magické bažiny", emoji = "🐸",
            description = "Mlžné tůně plné divoké magie. Neubijí tě – vysají tě.",
            opponents = listOf(

                // 1 ── 27 karet, winTarget 60 ───────────────────────────────
                // Měkký vstup do lokace: jen mírné odsávání magie.
                CampaignOpponent(
                    id = "swp_frog", name = "Magická Žába", title = "Skokan z tůní",
                    avatar = "🐸", cardArt = "bazina_zaba", description = "Kváká a čaruje magii.",
                    aiCastle = 30, aiWall = 8, aiMaxWall = 8, aiStartMagic = 1,
                    deckCardCounts = mapOf(
                        "127" to 2, "137" to 2, "004" to 2, "065" to 2,
                        "003" to 4, "010" to 3, "028" to 2, "049" to 3,
                        "013" to 2, "084" to 3, "022" to 2
                    ),
                    winTarget = 60, aiWinTarget = 45,
                    rewardGold = 70
                ),

                // 2 ── 29 karet, winTarget 60 ───────────────────────────────
                CampaignOpponent(
                    id = "swp_leech", name = "Bahenní Pijavice", title = "Saje, co najde",
                    avatar = "🩸", cardArt = "bazina_pijavice",
                    description = "Pije nejen krev.",
                    aiCastle = 35, aiWall = 9, aiMaxWall = 9,
                    aiStartAttack = 1,
                    aiExtraMines = mapOf(ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf(
                        "100" to 3, "065" to 2, "029" to 2, "010" to 2,
                        "C26" to 2, "C18" to 1, "071" to 2, "044" to 1,
                        "C17" to 2, "099" to 3, "048" to 4, "059" to 3,
                        "013" to 2
                    ),
                    winTarget = 60, aiWinTarget = 54,
                    rewardGold = 75
                ),

                // 3 ── 30 karet, winTarget 62, AI má důl magie i kamene navíc ─
                CampaignOpponent(
                    id = "swp_witch", name = "Močálová Čarodějka", title = "Vaří v kotli",
                    avatar = "🧪", cardArt = "bazina_carodejka",
                    description = "Míchá lektvary a proklíná narušitele.",
                    aiCastle = 37, aiWall = 10, aiMaxWall = 12,
                    aiStartMagic = 1,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf(
                        "107" to 3, "124" to 2, "127" to 3, "037" to 2,
                        "013" to 1, "003" to 3, "049" to 3, "061" to 3,
                        "091" to 3, "059" to 3, "087" to 2, "089" to 2
                    ),
                    winTarget = 62, aiWinTarget = 52,
                    rewardGold = 80
                ),

                // 4 ── 32 karet, winTarget 62 ───────────────────────────────
                CampaignOpponent(
                    id = "swp_ratcatcher", name = "Krysí Zaklínač", title = "Pán zamořených tůní",
                    avatar = "🐀", cardArt = "bazina_zaklinac",
                    description = "Sype ti krysy a bomby do balíčku.",
                    aiCastle = 33, aiWall = 10, aiMaxWall = 12,
                    aiStartMagic = 3,
                    aiExtraMines = mapOf(
                        ResourceType.CHAOS to 1
                    ),
                    deckCardCounts = mapOf(
                        "124" to 4, "129" to 2, "133" to 5, "C36" to 5,
                        "049" to 2, "029" to 2, "091" to 3, "089" to 2,
                        "087" to 2, "084" to 2, "C31" to 3
                    ),
                    winTarget = 62, aiWinTarget = 45,
                    rewardGold = 85
                ),

                // 5 ── 33 karet, winTarget 64, hráč startuje s méně magií ────
                CampaignOpponent(
                    id = "swp_alchemist", name = "Bažinný Alchymista", title = "Míchá, co nemá",
                    avatar = "⚗️", cardArt = "bazina_alchymista",
                    description = "Po jeho lektvarech bývá agresivní.",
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

                // 6 ── 34 karet, winTarget 65 ───────────────────────────────
                CampaignOpponent(
                    id = "swp_hag", name = "Bahenní Ježibaba", title = "Prokletí na míru",
                    avatar = "🧙", cardArt = "bazina_jezibaba",
                    description = "Prokletí a demoralizace. Zdroje ti mizí pod rukama.",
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

                // 7 ── 36 karet, winTarget 66, hráči zničen důl kamene ───────
                CampaignOpponent(
                    id = "swp_serpent", name = "Močálový Had", title = "Jed v každém zubu",
                    avatar = "🐍", cardArt = "bazina_had", description = "Otrávil tvůj zdroj kamenů. Důl kamene −1.",
                    aiCastle = 36, aiWall = 12, aiMaxWall = 16,
                    aiStartMagic = 1,
                    aiExtraMines = mapOf(
                        ResourceType.ATTACK to 1
                    ),
                    deckCardCounts = mapOf(
                        "100" to 3, "109" to 2, "122" to 3, "049" to 4,
                        "057" to 3, "089" to 2, "062" to 3, "068" to 3,
                        "041" to 3, "074" to 3, "023" to 3, "006" to 2,
                        "D04" to 2
                    ),
                    winTarget = 66, aiWinTarget = 54,
                    playerHandicap = PlayerHandicap(extraMines = mapOf(ResourceType.STONES to -1)),
                    rewardGold = 100
                ),

                // 8 ── 36 karet, winTarget 66, AI ti pálí a krade karty ──────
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

                // 9 ── 35 karet, winTarget 72, AI lízne 5 karet ──────────────
                // Stavitel: žádný příjem útoku (důl −1), zato kámen a magie. Kouzly drží
                // hráče dole a mezitím staví hrad k vlastnímu cíli (aiWinTarget 64).
                CampaignOpponent(
                    id = "swp_druid", name = "Mokřadní Druid", title = "Mluví s rákosím",
                    avatar = "🌿", cardArt = "bazina_druid",
                    description = "Nechá bažinu růst – doly, karty, kouzla. Hrad −3, hradby −3.",
                    aiCastle = 42, aiWall = 14, aiMaxWall = 18,
                    aiStartMagic = 1,
                    aiStartStones = 1,
                    aiExtraMines = mapOf(
                        ResourceType.MAGIC to 1, ResourceType.ATTACK to -1
                    ),
                    deckCardCounts = mapOf(
                        "107" to 4, "115" to 2, "120" to 2, "122" to 3,
                        "127" to 3, "016" to 2, "075" to 2, "D09" to 2,
                        "003" to 4, "063" to 2, "089" to 2, "094" to 2,
                        "086" to 3, "060" to 2
                    ),
                    winTarget = 72, aiWinTarget = 64,
                    aiStartHandSize = 5,
                    playerHandicap = PlayerHandicap(extraCastle = -3, extraWall = -3),
                    rewardGold = 130
                ),

                // 10 BOSS ── 36 karet, winTarget 70, AI lízne 5 karet ────────
                CampaignOpponent(
                    id = "swp_lord", name = "Pán Mlhy", title = "Vládce magických bažin",
                    avatar = "🌫️", cardArt = "bazina_pan_mlhy",
                    description = "Mlha bere tvou podobu i tvůj hrad. Jednorázová odměna: 200 XP.",
                    isBoss = true,
                    aiCastle = 42, aiWall = 16, aiMaxWall = 20, aiStartMagic = 1,
                    aiStartAttack = 1,
                    aiStartStones = 1,
                    aiExtraMines = mapOf(
                        ResourceType.MAGIC to 1, ResourceType.STONES to 1
                    ),
                    // Boss shrnuje lokaci: krade (Špión, Dvojitý agent, Temný přenos),
                    // zrcadlí tvé tahy (Zrcadlo, Klon) a pálí kouzly. Dělostřelectvo je
                    // jediná útočná karta – proto ten důl útoku navíc.
                    deckCardCounts = mapOf(
                        "099" to 3, "C41" to 3, "C42" to 2, "071" to 2,
                        "069" to 2, "107" to 3, "003" to 4, "127" to 3,
                        "021" to 2, "016" to 2, "037" to 3, "004" to 2,
                        "059" to 2, "029" to 3
                    ),
                    winTarget = 70, aiStartHandSize = 5, aiWinTarget = 62,
                    playerHandicap = PlayerHandicap(extraCastle = -4, extraWall = -4),
                    rewardGold = 190, rewardGems = 2, rewardXp = 200
                )
            ).map { it.copy(aiCastleSkin = "castle_baziny", aiWallSkin = "wall_baziny", aiCardBackSkin = "card_back_baziny", aiBannerSkin = "banner_swamp") }
        ),

        // ════════════════════════════════════════════════════════════════════
        // LOKACE 3 – Trpasličí hory
        // winTarget: 58 → 60 → 70 → 62 → 63 → 65 → 65 → 68 → 80 → 75
        // U obranářů vyšší winTarget – přelstít zeď výstavbou je těžší.
        // Balíčky: 28 → 28 → 28 → 28 → 30 → 30 → 32 → 33 → 35 → 38
        // ════════════════════════════════════════════════════════════════════
        CampaignLocation(
            id = "loc_dwarves", name = "Trpasličí hory", emoji = "⛰️",
            description = "Opevněné horské průsmyky. Trpaslíci staví lépe než bojují.",
            opponents = listOf(

                // 1 ── 25 karet, winTarget 60 ───────────────────────────────
                CampaignOpponent(
                    id = "dwf_miner", name = "Horník", title = "Stavitel hradeb",
                    avatar = "player_icon_10", cardArt = "hory_hornik", description = "Celý den kope a staví. Útok? To nezná.",
                    aiCastle = 27, aiWall = 15, aiMaxWall = 35,
                    aiExtraMines = mapOf(ResourceType.STONES to 1),
                    deckCardCounts = mapOf(
                        "002" to 3, "010" to 2, "005" to 5, "011" to 2,
                        "091" to 2, "014" to 2, "095" to 2, "042" to 1,
                        "059" to 3, "009" to 3
                    ),
                    winTarget = 60,
                    rewardGold = 60
                ),

                // 2 ── 27 karet, winTarget 60 ───────────────────────────────
                CampaignOpponent(
                    id = "dwf_carpenter", name = "Trpasličí Tesař", title = "Palisádový mistr",
                    avatar = "player_icon_10", cardArt = "hory_tesar", description = "Staví palisády tak rychle, že mu nestíháš číst jméno.",
                    aiCastle = 28, aiWall = 18, aiMaxWall = 35,
                    aiExtraMines = mapOf(ResourceType.STONES to 1),
                    deckCardCounts = mapOf(
                        "112" to 2, "122" to 2, "129" to 3, "010" to 5,
                        "029" to 2, "005" to 4, "014" to 2, "042" to 1,
                        "086" to 3, "049" to 2, "032" to 1
                    ),
                    winTarget = 60,
                    rewardGold = 65
                ),

                // 3 ── 30 karet, winTarget 70 ───────────────────────────────
                // Kamenný Strážce má vysoký winTarget – jeho hradby jsou tak silné,
                // že sám může vyhrát výstavbou rychleji než ty.
                CampaignOpponent(
                    id = "dwf_guardian", name = "Kamenný Strážce", title = "Neprůstřelný",
                    avatar = "player_icon_10", cardArt = "hory_strazce", description = "Chodící zeď. Výstavba nestačí – musíš ho prorazit silou.",
                    aiCastle = 30, aiWall = 20, aiMaxWall = 40,
                    aiExtraMines = mapOf(ResourceType.STONES to 2),
                    deckCardCounts = mapOf(
                        "138" to 2, "139" to 1, "002" to 4, "018" to 4,
                        "011" to 2, "014" to 3, "D05" to 2, "091" to 3,
                        "030" to 3, "010" to 2, "082" to 2, "087" to 2
                    ),
                    winTarget = 95, aiWinTarget = 55,
                    rewardGold = 70
                ),

                // 4 ── 30 karet, winTarget 62 ───────────────────────────────
                CampaignOpponent(
                    id = "dwf_smith", name = "Trpasličí Kovář", title = "Mistr kovadliny",
                    avatar = "player_icon_10", cardArt = "hory_kovar", description = "Vyrábí zbraně i hradby. Útok a obrana najednou.",
                    aiCastle = 30, aiWall = 18, aiMaxWall = 35,
                    aiExtraMines = mapOf(ResourceType.STONES to 1),
                    deckCardCounts = mapOf(
                        "138" to 4, "022" to 4, "002" to 4, "012" to 2,
                        "091" to 4, "050" to 4, "098" to 4, "017" to 4
                    ),
                    winTarget = 62,
                    rewardGold = 75
                ),

                // 5 ── 30 karet, winTarget 63 ───────────────────────────────
                CampaignOpponent(
                    id = "dwf_ranger", name = "Horský Ranger", title = "Průsmykový hlídač",
                    avatar = "player_icon_10", cardArt = "hory_ranger", description = "Hlídá průsmyky a bourá hradby. Rád používá beranidla.",
                    aiCastle = 30, aiWall = 15, aiMaxWall = 35,
                    aiExtraMines = mapOf(ResourceType.STONES to 1),
                    deckCardCounts = mapOf(
                        "020" to 4, "002" to 3, "008" to 3, "010" to 2,
                        "038" to 2, "026" to 4, "022" to 3, "061" to 2,
                        "057" to 3, "059" to 4
                    ),
                    winTarget = 63,
                    rewardGold = 80
                ),

                // 6 ── 30 karet, winTarget 65 ───────────────────────────────
                CampaignOpponent(
                    id = "dwf_warrior", name = "Horský Bojovník", title = "Sekyrový veterán",
                    avatar = "player_icon_10", cardArt = "hory_bojovnik", description = "Na rozdíl od ostatních trpaslíků opravdu bojuje.",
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

                // 7 ── 32 karet, winTarget 65 ───────────────────────────────
                // Mág sabotuje jeden hráčův důl kamenů jako součást kouzla.
                CampaignOpponent(
                    id = "dwf_mage", name = "Trpasličí Mág", title = "Horský čaroděj",
                    avatar = "player_icon_10", cardArt = "hory_mag", description = "Sabotoval tvůj kamenolom. Startovní důl kamene −1.",
                    aiCastle = 31, aiWall = 14, aiMaxWall = 35,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf(
                        "115" to 2, "127" to 3, "137" to 2, "003" to 3,
                        "C25" to 2, "073" to 2, "C41" to 1, "099" to 2,
                        "057" to 4, "059" to 4, "C19" to 2, "C02" to 3,
                        "C32" to 2
                    ),
                    winTarget = 65,
                    playerHandicap = PlayerHandicap(
                        extraMines = mapOf(ResourceType.STONES to -1)
                    ),
                    rewardGold = 90
                ),

                // 8 ── 33 karet, winTarget 68, AI lízne 5 karet ─────────────
                CampaignOpponent(
                    id = "dwf_general", name = "Trpasličí Generál", title = "Velitel horské armády",
                    avatar = "player_icon_10", cardArt = "hory_general", description = "Zkušený velitel. Startuje s 5 kartami a s dolem útoku navíc.",
                    aiCastle = 32, aiWall = 18, aiMaxWall = 40,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "131" to 1, "007" to 4, "022" to 4, "017" to 4,
                        "002" to 4, "018" to 4, "014" to 2, "D04" to 3,
                        "021" to 3, "054" to 3
                    ),
                    winTarget = 68, aiStartHandSize = 5,
                    rewardGold = 100
                ),

                // 9 ── 35 karet, winTarget 80 ───────────────────────────────
                // Kolos – výstavba na 80 je extrémně náročná. Musíš ho prolomit.
                CampaignOpponent(
                    id = "dwf_colossus", name = "Kamenný Kolos", title = "Neprolomitelná pevnost",
                    avatar = "player_icon_10", cardArt = "hory_kolos", description = "35 karet a winTarget 80. Prolomit nebo zemřít.",
                    aiCastle = 33, aiWall = 22, aiMaxWall = 40,
                    aiExtraMines = mapOf(ResourceType.STONES to 2),
                    deckCardCounts = mapOf(
                        "139" to 1, "018" to 5, "002" to 5, "030" to 5,
                        "034" to 5, "036" to 5, "009" to 5, "063" to 4
                    ),
                    winTarget = 100, aiWinTarget = 50,
                    rewardGold = 120
                ),

                // 10 BOSS ── 38 karet, winTarget 75, AI lízne 5 karet ────────
                CampaignOpponent(
                    id = "dwf_thane", name = "Trpasličí Thane", title = "Pán hor",
                    avatar = "player_icon_10", cardArt = "hory_thane", description = "Vládce hor. 38 karet, 5 startovních karet. Útok nebo útok. Jednorázová odměna: 200 XP.",
                    isBoss = true,
                    aiCastle = 35, aiWall = 20, aiMaxWall = 40,
                    aiExtraMines = mapOf(ResourceType.STONES to 1, ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "136" to 4, "022" to 4, "017" to 4, "002" to 3,
                        "018" to 4, "015" to 3, "079" to 3, "054" to 3,
                        "059" to 4, "029" to 2, "051" to 1, "021" to 2
                    ),
                    winTarget = 75, aiStartHandSize = 5,
                    rewardGold = 220, rewardGems = 3, rewardXp = 200
                )
            ).map { it.copy(aiCastleSkin = "castle_hory", aiWallSkin = "wall_hory", aiCardBackSkin = "card_back_trpaslik", aiBannerSkin = "banner_dwarves") }
        ),

        // ════════════════════════════════════════════════════════════════════
        // LOKACE 4 – Temná citadela
        // winTarget: 90 → 83 → 85 → 85 → 999 → 90 → 999 → 999 → 999 → 999
        // Od Temného Válečníka výš: výstavba = okamžitá prohra.
        // Balíčky: 32 → 44 → 32 → 33 → 36 → 36 → 37 → 34 → 35 → 37
        // Obtížnost 5–10 laděná simulací (EngineSimulation.campaignCurve), viz wiki/systems/campaign.md
        // ════════════════════════════════════════════════════════════════════
        CampaignLocation(
            id = "loc_citadel", name = "Temná citadela", emoji = "🏰",
            description = "Pod trůnem Temného Pána hoří plamen, který mu nepatří.",
            opponents = listOf(

                // 1 ── 32 karet, winTarget 90 ───────────────────────────────
                CampaignOpponent(
                    id = "cit_knight", name = "Stínový Rytíř", title = "Výběrčí daní",
                    avatar = "🗡️", cardArt = "citadela_rytir", description = "Vybírá daně. Tobě vezme zdroje, sobě nechá úsměv.",
                    aiCastle = 43, aiWall = 15,
                    aiStartMagic = 2,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf(
                        "104" to 2, "115" to 3, "119" to 4, "136" to 2,
                        "071" to 3, "046" to 2, "C19" to 1, "C28" to 2,
                        "C03" to 1, "084" to 3, "087" to 3, "076" to 2,
                        "D06" to 2, "048" to 2
                    ),
                    winTarget = 90, aiWinTarget = 70,
                    playerHandicap = PlayerHandicap(extraMagic = -1),
                    rewardGold = 100
                ),

                // 2 ── 44 karet, winTarget 83, AI lízne 6 karet ─────────────
                CampaignOpponent(
                    id = "cit_archer", name = "Temný Lučištník", title = "Oko na cimbuří",
                    avatar = "🏹", cardArt = "citadela_lucistnik", description = "Zapálí ti hradby a pak míří rovnou na okna hradu.",
                    aiCastle = 55, aiWall = 15,
                    aiStartMagic = 1,
                    aiStartAttack = 2,
                    aiExtraMines = mapOf(
                        ResourceType.ATTACK to 2, ResourceType.CHAOS to 1
                    ),
                    deckCardCounts = mapOf(
                        "115" to 4, "123" to 3, "132" to 2, "008" to 3, "196" to 3,
                        "019" to 3, "198" to 1, "022" to 5, "027" to 5, "012" to 4,
                        "C21" to 3, "C45" to 6, "D06" to 2
                    ),
                    winTarget = 83, aiWinTarget = 65,
                    aiStartHandSize = 6,
                    rewardGold = 110
                ),

                // 3 ── 34 karet, winTarget 85 ───────────────────────────────
                CampaignOpponent(
                    id = "cit_mage", name = "Temný Čaroděj", title = "Topič pod trůnem",
                    avatar = "🧙", cardArt = "citadela_carodej", description = "Krmí plamen pod trůnem. Dnes potřebuje jako palivo tebe.",
                    aiCastle = 45, aiWall = 20,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 2),
                    deckCardCounts = mapOf(
                        "107" to 3, "120" to 2, "003" to 3, "C02" to 2,
                        "C24" to 3, "C26" to 3, "C03" to 1, "C29" to 2,
                        "C30" to 1, "C22" to 3, "C44" to 3, "C08" to 3,
                        "C11" to 3
                    ),
                    winTarget = 85,
                    playerHandicap = PlayerHandicap(extraAttack = -1),
                    rewardGold = 120
                ),

                // 4 ── 33 karet, winTarget 85, AI staví do 55 ───────────────
                // Černokněžník sabotuje hráčův důl magie. (Dřív „Nekromant" – s nekromancií nic
                // nedělá. ID cit_necromancer a obrázek citadela_nekromant zůstávají kvůli uloženým
                // postupům v kampani.)
                CampaignOpponent(
                    id = "cit_necromancer", name = "Černokněžník", title = "Lékárník bez pacientů",
                    avatar = "🦇", cardArt = "citadela_nekromant", description = "Otráví ti zásoby a zasype důl magie. Recept nedá.",
                    aiCastle = 45, aiWall = 20,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf(
                        "100" to 3, "121" to 2, "049" to 3, "003" to 5,
                        "013" to 3, "037" to 3, "069" to 3, "040" to 3,
                        "078" to 2, "D08" to 3, "061" to 3
                    ),
                    winTarget = 85, aiWinTarget = 55,
                    playerHandicap = PlayerHandicap(extraCastle = -3, extraMines = mapOf(ResourceType.MAGIC to -1)),
                    rewardGold = 130
                ),

                // 5 ── 36 karet, winTarget 999, AI staví do 65 ───────────────
                // Válečník: Válečné bubny a těžké údery, Krvácení dotlačí hrad. Stavět se tu nevyplatí.
                CampaignOpponent(
                    id = "cit_warrior", name = "Temný Válečník", title = "Muž, který necouvá",
                    avatar = "💀", cardArt = "citadela_valecnik", description = "Bubnuje, seká a nechá tě krvácet. Couvat neumí.",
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

                // 6 ── 36 karet, winTarget 90, AI staví do 80 ───────────────
                // Obránce: Strážní věže, Ochromení a Tunely brzdí hráče, mezitím dostaví hrad na 80.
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

                // 7 ── 37 karet, winTarget 999, AI staví do 65 ───────────────
                // Vyhladoví hráče (krádeže, ničení dolů, pálení ruky) a dorazí ho koulemi a Pyroblasty.
                CampaignOpponent(
                    id = "cit_saboteur", name = "Sabotér", title = "Mistr zadních vchodů",
                    avatar = "🕵️", cardArt = "citadela_saboter", description = "Okrade tě, zboří ti doly a spálí karty v ruce.",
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

                // 8 ── 34 karet, winTarget 999, AI staví do 80 ───────────────
                // Oheň: přímé poškození hradu z magie, hradby řeší Plamenomet a Zápalné šípy.
                CampaignOpponent(
                    id = "cit_dragon", name = "Ohnivý Drak", title = "Vězeň dolních pater",
                    avatar = "🐉", cardArt = "citadela_drak", description = "Chrlí oheň na hrad i na hradby. Řetěz je jen na ozdobu.",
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

                // 9 ── 35 karet, winTarget 999, AI staví do 72 ───────────────
                // Armáda: aury útoku (Polní tábor, Bubny, Válečný kněz) a verbování karet ÚTOK.
                CampaignOpponent(
                    id = "cit_general", name = "Temný Generál", title = "Hlas Temného Pána",
                    avatar = "👿", cardArt = "citadela_general", description = "Rozbije tábor, svolá rekruty a nechá bubny mluvit.",
                    aiCastle = 52, aiWall = 22,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "164" to 3, "109" to 2, "119" to 3, "158" to 3,
                        "027" to 2, "187" to 2, "023" to 3, "054" to 3,
                        "021" to 2, "104" to 2, "163" to 2, "086" to 3,
                        "062" to 2, "059" to 3
                    ),
                    winTarget = 999, aiWinTarget = 72, aiStartHandSize = 5,
                    playerHandicap = PlayerHandicap(extraCastle = -3, extraWall = -3),
                    rewardGold = 200
                ),

                // 10 BOSS ── 37 karet, winTarget 999, AI staví do 90 ───────────────
                // Boss shrnuje citadelu: kletby (Sinister, Idol, Mor, Krvácení), krádeže a legendy na dorážku.
                CampaignOpponent(
                    id = "cit_lord", name = "Temný Pán", title = "Dlužník věčného plamene",
                    avatar = "☠️", cardArt = "citadela_pan", description = "Proklíná, krade a nakonec zavolá démona.",
                    isBoss = true,
                    aiCastle = 48, aiWall = 20,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1, ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "052" to 1, "078" to 1, "184" to 1, "185" to 1,
                        "177" to 2, "C50" to 1, "179" to 3, "099" to 1,
                        "100" to 2, "023" to 2, "003" to 2, "071" to 2,
                        "069" to 2, "037" to 2, "104" to 1, "062" to 3,
                        "087" to 3, "029" to 3, "084" to 2, "013" to 2
                    ),
                    winTarget = 999, aiWinTarget = 90,
                    playerHandicap = PlayerHandicap(extraCastle = -3),
                    rewardGold = 400, rewardGems = 6, rewardXp = 200
                )
            ).map { it.copy(aiCastleSkin = "castle_citadela", aiWallSkin = "wall_citadela", aiCardBackSkin = "card_back_citadela", aiBannerSkin = "banner_citadel") }
        ),

        // ════════════════════════════════════════════════════════════════════
        // LOKACE 5 – Dračí impérium
        // Všichni soupeři mají winTarget = 999 – výstavba je okamžitá sebevražda.
        // Každý soupeř má jedno téma (zeď, chaos, comba, sabotáž, krvácení, spálená země,
        // kletby, hrubá síla, kouzla, aury); tvrdost dělá balíček, ne handicap hráče.
        // Obtížnost laděná simulací (EngineSimulation.campaignCurve), viz wiki/systems/campaign.md
        // Balíčky: 30 → 36 → 42 → 36 → 34 → 36 → 39 → 37 → 40 → 41
        // ════════════════════════════════════════════════════════════════════
        CampaignLocation(
            id = "loc_dragon", name = "Dračí impérium", emoji = "🐉",
            description = "Císař půjčuje světu oheň. Teď chce zpátky ten tvůj.",
            opponents = listOf(

                // 1 ── 30 karet, winTarget 999, AI staví do 80 ───────────────
                // Vstup do lokace: bez handicapu, poctivý útok a obrana, jeden Drak na ukázku.
                CampaignOpponent(
                    id = "drg_warden", name = "Dračí Strážce", title = "Vrátný říše",
                    avatar = "🐲", cardArt = "draci_strazce", description = "Zavřená brána, silná zeď a za ní těžké sekery.",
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

                // 2 ── 36 karet, winTarget 999, AI staví do 80 ───────────────
                // Magický proud a rituály plní chaos, z něj létají Výbuchy a Bouře.
                CampaignOpponent(
                    id = "drg_shaman", name = "Dračí Šaman", title = "Ten, kdo naslouchá ohni",
                    avatar = "🔮", cardArt = "draci_saman", description = "Magii mění v chaos a chaos v plameny.",
                    aiCastle = 48, aiWall = 18,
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

                // 3 ── 42 karet, winTarget 999, AI staví do 80 ───────────────
                // Comba: levné útoky, Momentum a Průlom; šípy a beranidla na zeď, ať se za ni nejde schovat.
                CampaignOpponent(
                    id = "drg_rider", name = "Dračí Jezdec", title = "Posel z oblohy",
                    avatar = "🏇", cardArt = "draci_jezdec", description = "Jeden úder nestačí. Proto jich dává celou řadu.",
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
                    rewardGold = 220
                ),

                // 4 ── 36 karet, winTarget 999, AI staví do 95 ───────────────
                // Chaosová verze sabotéra: Entropické vlny, Kletba cen, Zákeřný špeh, jedna Krize a Anarchie.
                CampaignOpponent(
                    id = "drg_saboteur", name = "Entropický Sabotér", title = "Účetní zkázy",
                    avatar = "🕵️", cardArt = "draci_saboter", description = "Karty ti ukradne nebo zdraží. Účtenku nedává.",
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

                // 5 ── 34 karet, winTarget 999, AI staví do 100 ───────────────
                // Pomalá smrt: Krvácení, Pijavice a Mor; mezi údery se Wyrm léčí.
                CampaignOpponent(
                    id = "drg_wyrm", name = "Starý Wyrm", title = "Paměť říše",
                    avatar = "🦎", cardArt = "draci_wyrm", description = "Kousne jednou. Rána pak krvácí ještě dlouho.",
                    aiCastle = 50, aiWall = 20,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "179" to 4, "176" to 2, "C50" to 2, "163" to 2,
                        "100" to 2, "023" to 2, "007" to 3, "017" to 2,
                        "104" to 2, "013" to 2, "C26" to 2, "085" to 1,
                        "160" to 2, "084" to 3, "029" to 3
                    ),
                    winTarget = 999, aiWinTarget = 100,
                    playerStartHandSize = 3,
                    rewardGold = 260
                ),

                // 6 ── 36 karet, winTarget 999, AI staví do 85 ───────────────
                // Spálená země: Dělostřelectvo a Invaze na doly, Plamenomet a Lámač bran na hradby.
                CampaignOpponent(
                    id = "drg_general", name = "Dračí Generál", title = "Architekt spáleniště",
                    avatar = "👿", cardArt = "draci_general", description = "Spálí hradby i doly a teprve pak pošle vojsko.",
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

                // 7 ── 39 karet, winTarget 999, AI staví do 100 ───────────────
                // Skoro žádné přímé poškození – zabíjejí kletby prodloužené Temným kodexem a krysy v balíčku.
                CampaignOpponent(
                    id = "drg_venom", name = "Jedovatý Drak", title = "Zahradník paláce",
                    avatar = "☠️", cardArt = "draci_jedovaty", description = "Jed, krysy a kletby. Přibal si Očistu.",
                    aiCastle = 46, aiWall = 20,
                    aiExtraMines = mapOf(ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf(
                        "049" to 2, "107" to 2, "C50" to 3, "177" to 3,
                        "180" to 3, "133" to 1, "176" to 2, "163" to 2,
                        "185" to 1, "003" to 1, "037" to 2, "C24" to 2,
                        "013" to 2, "C11" to 3, "059" to 3, "029" to 3,
                        "031" to 2, "137" to 2
                    ),
                    winTarget = 999, aiWinTarget = 100,
                    playerHandicap = PlayerHandicap(extraMines = mapOf(ResourceType.ATTACK to -1)),
                    rewardGold = 300
                ),

                // 8 ── 37 karet, winTarget 999, AI staví do 95 ───────────────
                // Hrubá síla: 2 Draci a 2 Upíří draci, mezitím sekerníci a Krvavé údery.
                CampaignOpponent(
                    id = "drg_tyrant", name = "Dračí Tyran", title = "Věčný druhý",
                    avatar = "🔱", cardArt = "draci_tyran", description = "Posílá draky. Když nestačí, vytáhne sekery.",
                    aiCastle = 50, aiWall = 25,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "051" to 2, "078" to 2, "143" to 1, "146" to 2,
                        "021" to 2, "022" to 1, "007" to 2, "100" to 2,
                        "056" to 2, "017" to 3, "104" to 2, "076" to 1,
                        "012" to 2, "091" to 3, "087" to 3, "059" to 3,
                        "084" to 2, "029" to 2
                    ),
                    winTarget = 999, aiWinTarget = 95,
                    playerHandicap = PlayerHandicap(extraCastle = -3, extraWall = -3),
                    rewardGold = 350
                ),

                // 9 ── 40 karet, winTarget 999, AI staví do 95 ───────────────
                // Arcimág říše: kouzla na hrad, kopíruje hráče (Zrcadlo, Klon) a schová se za Neprůraznou magii.
                CampaignOpponent(
                    id = "drg_archon", name = "Dračí Archon", title = "Císařovo zrcadlo",
                    avatar = "🌑", cardArt = "draci_archon", description = "Zkopíruje tvé karty a schová se za neprůraznou magii.",
                    aiCastle = 58, aiWall = 22,
                    aiStartMagic = 2,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf(
                        "128" to 1, "156" to 2, "120" to 1, "037" to 2,
                        "016" to 2, "003" to 4, "127" to 3, "099" to 2,
                        "C41" to 2, "C42" to 1, "C49" to 2, "C47" to 1,
                        "C24" to 2, "107" to 3, "163" to 2, "C11" to 3,
                        "175" to 1, "084" to 3, "029" to 3
                    ),
                    winTarget = 999, aiWinTarget = 95, aiStartHandSize = 5,
                    playerHandicap = PlayerHandicap(extraCastle = -5, extraWall = -5),
                    rewardGold = 420
                ),

                // 10 BOSS ── 41 karet, winTarget 999, AI staví do 110 ───────────────
                // Finální boss: Drak, Upíří, Kostěný a Chaotický drak; ekonomiku drží aury s Věčným plamenem.
                CampaignOpponent(
                    id = "drg_emperor", name = "Dračí Císař", title = "Věznitel věčného plamene",
                    avatar = "🐉", cardArt = "draci_cisar", description = "Čtyři druhy draků a aury, které nikdy nevyhasnou.",
                    isBoss = true,
                    aiCastle = 60, aiWall = 25,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1, ResourceType.ATTACK to 1, ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf(
                        "051" to 2, "078" to 2, "169" to 2, "C10" to 2,
                        "173" to 2, "161" to 2, "171" to 2, "160" to 3,
                        "174" to 2, "158" to 2, "023" to 2, "022" to 1,
                        "003" to 2, "007" to 2, "012" to 1, "037" to 2,
                        "C24" to 2, "087" to 3, "062" to 2, "029" to 3
                    ),
                    winTarget = 999, aiWinTarget = 110,
                    playerHandicap = PlayerHandicap(extraCastle = -3),
                    rewardGold = 600, rewardGems = 8, rewardXp = 200
                )
            ).map { it.copy(aiCastleSkin = "castle_drak", aiWallSkin = "wall_drak", aiCardBackSkin = "card_back_drak", aiBannerSkin = "banner_dragon") }
        ),

        // ════════════════════════════════════════════════════════════════════
        // LOKACE 6 – Gehenna (závěr příběhu: Sinister a proměna v Temného mága)
        // Stejná pravidla jako Dračí impérium: winTarget 999, jedno téma na soupeře.
        // Generováno a laděno simulací (EngineSimulation.campaignCurve), viz wiki/systems/campaign.md
        // ════════════════════════════════════════════════════════════════════
        CampaignLocation(
            id = "loc_gehenna", name = "Gehenna", emoji = "🔥",
            description = "Peklo, které stvořili lidé. Dole čeká princ s cizí mocí.",
            opponents = listOf(
                // 1 ── 34 karet, winTarget 999, AI staví do 85 ───────────────
                // Vykrvácení: Otrávené šípy, Krvácení a levné údery.
                CampaignOpponent(
                    id = "geh_hrdlorez", name = "Hrdlořez", title = "Vrátný stoky",
                    avatar = "🔥", cardArt = "gehenna_hrdlorez", description = "Bodne, otráví a počká, až vykrvácíš.",
                    aiCastle = 50, aiWall = 20,
                    aiStartAttack = 1,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "196" to 4, "179" to 3, "001" to 3, "100" to 2,
                        "007" to 3, "022" to 2, "054" to 2, "049" to 2,
                        "104" to 2, "012" to 2, "026" to 2, "059" to 2,
                        "084" to 2, "029" to 3
                    ),
                    winTarget = 999, aiWinTarget = 85,
                    rewardGold = 300
                ),

                // 2 ── 34 karet, winTarget 999, AI staví do 85 ───────────────
                // Pavouci: Pavoučí síť a kletby otvírají cestu Obřím pavoukům.
                CampaignOpponent(
                    id = "geh_lycosa", name = "Lycosa", title = "Královna pavouků",
                    avatar = "🔥", cardArt = "gehenna_lycosa", description = "Zamotá tě do sítě. Prokletou kořist kouše víc.",
                    aiCastle = 50, aiWall = 18,
                    aiStartAttack = 1,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "198" to 3, "199" to 3, "176" to 2, "163" to 1,
                        "196" to 3, "007" to 4, "054" to 2, "100" to 2,
                        "022" to 2, "104" to 2, "012" to 2, "059" to 3,
                        "029" to 3, "084" to 2
                    ),
                    winTarget = 999, aiWinTarget = 85, aiStartHandSize = 5,
                    rewardGold = 320
                ),

                // 3 ── 34 karet, winTarget 999, AI staví do 90 ───────────────
                // Nemrtví: Kostlivci, Nekromant a Nemrtvá legie.
                CampaignOpponent(
                    id = "geh_zombieking", name = "Král zombií", title = "Pán zasypaného dolu",
                    avatar = "🔥", cardArt = "gehenna_zombie_kral", description = "Kostlivci chodí v zástupu. Čím déle, tím hůř.",
                    aiCastle = 50, aiWall = 20,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf(
                        "166" to 4, "167" to 3, "168" to 2, "152" to 2,
                        "181" to 2, "175" to 1, "099" to 2, "037" to 2,
                        "013" to 3, "050" to 1, "007" to 2, "104" to 2,
                        "059" to 3, "029" to 3, "084" to 2
                    ),
                    winTarget = 999, aiWinTarget = 90,
                    rewardGold = 340
                ),

                // 4 ── 34 karet, winTarget 999, AI staví do 90 ───────────────
                // Krádeže a rány do hradu, které jdou mimo hradby.
                CampaignOpponent(
                    id = "geh_deathhand", name = "Deathhand", title = "Rytíř s cizí rukou",
                    avatar = "🔥", cardArt = "gehenna_deathhand", description = "Sahá ti rovnou na hrad a bere si, co se mu líbí.",
                    aiCastle = 50, aiWall = 22,
                    aiExtraMines = mapOf(ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf(
                        "C45" to 4, "C44" to 3, "C47" to 2, "C05" to 2,
                        "048" to 2, "052" to 1, "022" to 2, "026" to 2,
                        "C24" to 2, "C25" to 2, "C04" to 2, "013" to 2,
                        "C11" to 3, "029" to 3, "087" to 2
                    ),
                    winTarget = 999, aiWinTarget = 90,
                    playerHandicap = PlayerHandicap(extraCastle = -3),
                    rewardGold = 360
                ),

                // 5 ── 37 karet, winTarget 999, AI staví do 85 ───────────────
                // Jízda: bubny a pochod živí útoky, Momentum a Průlom je zdvojí.
                CampaignOpponent(
                    id = "geh_kasadya", name = "Kasadya", title = "Jezdkyně z pekel",
                    avatar = "🔥", cardArt = "gehenna_kasadya", description = "Bubny, pochod, dva meče. Nezastaví, dokud něco stojí.",
                    aiCastle = 50, aiWall = 18,
                    aiStartAttack = 2,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "027" to 3, "054" to 3, "012" to 3, "104" to 2,
                        "123" to 2, "144" to 2, "023" to 2, "007" to 3,
                        "017" to 2, "056" to 2, "146" to 2, "C49" to 1,
                        "189" to 2, "059" to 3, "029" to 3, "087" to 2
                    ),
                    winTarget = 999, aiWinTarget = 85, aiStartHandSize = 5,
                    playerHandicap = PlayerHandicap(extraCastle = -3),
                    rewardGold = 380
                ),

                // 6 ── 34 karet, winTarget 999, AI staví do 105 ───────────────
                // Zloděj karet: Telekineze, Krádež osudu, Zákeřný špeh, Zrcadlo a Klon.
                CampaignOpponent(
                    id = "geh_shadowsoul", name = "Shadowsoul", title = "Sběratel tváří",
                    avatar = "🔥", cardArt = "gehenna_shadowsoul", description = "Krade karty a hraje je proti tobě.",
                    aiCastle = 46, aiWall = 20,
                    aiStartMagic = 1,
                    aiExtraMines = mapOf(ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf(
                        "C17" to 2, "C18" to 1, "C40" to 2, "C41" to 2,
                        "C42" to 1, "C31" to 2, "C46" to 2, "C05" to 2,
                        "003" to 3, "099" to 2, "C24" to 2, "037" to 2,
                        "013" to 2, "C11" to 2, "029" to 3, "059" to 2,
                        "163" to 2
                    ),
                    winTarget = 999, aiWinTarget = 105,
                    playerHandicap = PlayerHandicap(extraCastle = -3),
                    rewardGold = 400
                ),

                // 7 ── 35 karet, winTarget 999, AI staví do 95 ───────────────
                // Oheň: Ohnivé koule, Pyroblast, Meteor a Plamenomet, zásobené Věčným plamenem.
                CampaignOpponent(
                    id = "geh_flamewaker", name = "Flamewaker", title = "Pec se srdcem",
                    avatar = "🔥", cardArt = "gehenna_flamewaker", description = "Oheň na hrad, oheň na hradby, oheň na zbytek.",
                    aiCastle = 50, aiWall = 20,
                    aiStartMagic = 1,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1),
                    deckCardCounts = mapOf(
                        "003" to 6, "127" to 3, "147" to 1, "053" to 1,
                        "021" to 1, "173" to 1, "160" to 1, "126" to 2,
                        "037" to 3, "013" to 2, "C05" to 1, "051" to 1,
                        "054" to 2, "023" to 2, "059" to 3, "029" to 3,
                        "084" to 2
                    ),
                    winTarget = 999, aiWinTarget = 95, aiStartHandSize = 5,
                    playerHandicap = PlayerHandicap(extraCastle = -3),
                    rewardGold = 420
                ),

                // 8 ── 40 karet, winTarget 999, AI staví do 95 ───────────────
                // Manipulátor: krade doly i karty, zdražuje a sesílá kletby.
                CampaignOpponent(
                    id = "geh_rahovarth", name = "Rahovarth", title = "Hlas ze studny",
                    avatar = "🔥", cardArt = "gehenna_rahovarth", description = "Vezme ti karty, doly i trpělivost. Vždy s úsměvem.",
                    aiCastle = 60, aiWall = 30,
                    aiStartMagic = 2,
                    aiExtraMines = mapOf(ResourceType.CHAOS to 1, ResourceType.MAGIC to 1, ResourceType.ATTACK to 1),
                    deckCardCounts = mapOf(
                        "C13" to 1, "C15" to 1, "C09" to 1, "121" to 1,
                        "C40" to 2, "C17" to 2, "C46" to 2, "C44" to 4,
                        "C05" to 4, "C47" to 3, "C06" to 2, "188" to 1,
                        "003" to 4, "127" to 2, "C24" to 2, "C11" to 3,
                        "087" to 2, "029" to 3
                    ),
                    winTarget = 999, aiWinTarget = 95, aiStartHandSize = 5,
                    playerHandicap = PlayerHandicap(extraCastle = -5, extraWall = -3),
                    rewardGold = 460
                ),

                // 9 ── 35 karet, winTarget 999, AI staví do 110 ───────────────
                // Legie: Démoni a draci, ekonomiku táhnou rituály.
                CampaignOpponent(
                    id = "geh_sitri", name = "Sitri", title = "Kníže tří set legií",
                    avatar = "🔥", cardArt = "gehenna_sitri", description = "Démoni a draci. Slabší už poslal domů.",
                    aiCastle = 46, aiWall = 18,
                    aiExtraMines = mapOf(ResourceType.ATTACK to 1, ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf(
                        "052" to 2, "051" to 1, "078" to 1, "154" to 1,
                        "C06" to 1, "C47" to 1, "C49" to 1, "007" to 3,
                        "100" to 2, "C26" to 2, "C24" to 2, "104" to 2,
                        "012" to 2, "026" to 1, "C11" to 3, "087" to 3,
                        "062" to 2, "029" to 3, "084" to 2
                    ),
                    winTarget = 999, aiWinTarget = 110,
                    playerHandicap = PlayerHandicap(extraCastle = -3),
                    rewardGold = 500
                ),

                // 10 BOSS ── 44 karet, winTarget 999, AI staví do 110 ───────────────
                // Finále kampaně: kletby zesílené Kodexem a Korunou, Sinister a Temný mág.
                CampaignOpponent(
                    id = "geh_sinister", name = "Sinister", title = "Princ, který se omluvil",
                    avatar = "🔥", cardArt = "gehenna_sinister", description = "Kletby bez konce a Temný mág, kterým se málem stal.",
                    isBoss = true,
                    aiCastle = 60, aiWall = 30,
                    aiStartMagic = 1,
                    aiStartAttack = 1,
                    aiExtraMines = mapOf(ResourceType.MAGIC to 1, ResourceType.ATTACK to 1, ResourceType.CHAOS to 1),
                    deckCardCounts = mapOf(
                        "184" to 2, "L01" to 1, "185" to 1, "186" to 1,
                        "177" to 3, "107" to 2, "C50" to 2, "191" to 1,
                        "192" to 1, "188" to 2, "163" to 2, "C44" to 3,
                        "C47" to 2, "C05" to 3, "003" to 2, "C24" to 2,
                        "037" to 2, "013" to 2, "C11" to 3, "087" to 3,
                        "062" to 2, "029" to 2
                    ),
                    winTarget = 999, aiWinTarget = 110, aiStartHandSize = 5,
                    playerHandicap = PlayerHandicap(extraCastle = -5, extraWall = -5),
                    rewardGold = 800, rewardGems = 12, rewardXp = 300
                )
            ).map { it.copy(aiCastleSkin = "castle_gehenna", aiWallSkin = "wall_gehenna", aiCardBackSkin = "card_back_gehenna", aiBannerSkin = "banner_gehenna") }
        )
    )
}
