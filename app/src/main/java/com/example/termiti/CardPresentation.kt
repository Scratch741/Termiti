package com.example.termiti

/**
 * Prezentační data karty – vše, co je specifické pro Android klienta.
 * Herní data (cost, effects, rarity…) jsou v cards.js / cards.json.
 *
 * Při přidání nové karty do cards.js stačí volitelně přidat záznam sem
 * pro art, zvuk a popis. Karta bez záznamu funguje, ale zobrazí se
 * bez ilustrace a s prázdným popisem.
 */
data class CardPres(
    val description:   String    = "",
    val artResId:      Int?      = null,
    val type:          String    = "",
    val artBiasX:      Float     = 0f,
    val artBiasY:      Float     = 0f,
    val artScale:      Float     = 1f,
    /**
     * Doladění MINIATURY v seznamu balíčku (deck builder / roguelike).
     *
     * Výřez je tam úplně jiný než v kartě — pruh 72×28 dp na šířku místo
     * okna 100×90 dp na výšku — takže bias vyladěný pro kartu v něm často
     * sedne špatně (typicky je potřeba posunout obraz níž/výš).
     *
     * null = použij hodnotu karty ([artBiasX] / [artBiasY] / [artScale]).
     * Ladí se v deckbuilder.html → DESIGNER MODE → „Miniatura v seznamu".
     */
    val listBiasX:     Float?    = null,
    val listBiasY:     Float?    = null,
    val listScale:     Float?    = null,
    val isBasic:       Boolean   = false,
    val sound:         CardSound? = null,
    val soundResId:    Int?      = null,
    /**
     * LEGACY — no longer read. All localized card text (names + descriptions for every
     * language, including English) now lives in assets/lang/<code>.json under "cards".
     * Kept only so existing call sites compile; safe to drop in a future cleanup.
     */
    val descriptionEn: String    = "",
    /**
     * Skloňovaný název karty ve 4. pádu (akuzativ) pro použití v log zprávách,
     * např. "lízl Bombu". Pokud null, použije se [Card.name] bez skloňování.
     */
    val nameAccusative: String?  = null,
    /** „Zlatá" animovaná verze karty (zkušebně, úroveň 1 – viz GoldenCard.kt). */
    val golden:        Boolean   = false,
    /** Rozvrstvený art pro zlatou kartu úrovně 2 (pozadí + postavy), viz GoldenCard.kt. */
    val artLayers:     ArtLayers? = null
)

object CardPresentation {
    val presentations: Map<String, CardPres> = mapOf(

        // ── Útok (platí ATTACK) ───────────────────────────────────────────────
        "001" to CardPres("Zaútočí za 6.\n[Combo]",
            R.drawable.art_zakladni_utok, "Útok",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.rychly_utok),   // čtvercový art 512×512 (2026-11-18)
        "008" to CardPres("Poškodí hrad −3.\n[Combo]",
            R.drawable.art_sipy, "Útok",
            artScale = 0.80f, soundResId = R.raw.arrow_hit),   // čtvercový art 512×512 (2026-11-18)
        "003" to CardPres("Poškodí hrad −8.",
            R.drawable.art_ohniva_koule, "Magie",
            artScale = 0.80f,
            soundResId = R.raw.fireball, isBasic = true),
        "007" to CardPres("Zaútočí za 12.",
            R.drawable.art_silny_uder, "Útok",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.silny_uder),   // čtvercový art 512×512 (2026-11-17)
        "006" to CardPres("Pokud máš více útoku než soupeř, poškodí hrad −10.",
            R.drawable.art_prevaha_sily, "Útok",
            artScale = 0.80f, soundResId = R.raw.prevaha_sily),   // čtvercový art 512×512 (2026-11-18)
        "017" to CardPres("Zaútočí za 8, ukradni 2 útoku.",
            R.drawable.art_valecny_sekyrnik, "Útok",
            artScale = 0.80f, soundResId = R.raw.valecny_sekyrnik),   // čtvercový art 512×512 (2026-11-17)

        // ── Stavba (platí STONES) ─────────────────────────────────────────────
        "002" to CardPres("Hradby +9, kámen +1.",
            R.drawable.art_kamenna_zed, "Stavba", artScale = 0.80f, isBasic = true, soundResId = R.raw.kamenna_zed),
        "010" to CardPres("Hradby +6, kámen +1.",
            R.drawable.art_palisada, "Stavba",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.palisada),
        "005" to CardPres("Hrad +5.",
            R.drawable.art_posila_hradu, "Stavba",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.posila_hradu),
        "009" to CardPres("Hrad +8, kámen +1.",
            R.drawable.art_pevne_zaklady, "Stavba",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.pevne_zaklady),
        "018" to CardPres("Hradby +15.",
            R.drawable.art_mohutna_vez, "Stavba",
            artScale = 0.80f, soundResId = R.raw.mohutna_vez),

        // ── Zdroje okamžité (platí MAGIC) ────────────────────────────────────
        "004" to CardPres("Magie +2.\n[Combo]",
            R.drawable.art_magie, "Magie",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.magie),
        "011" to CardPres("Kámen +3.\n[Combo]",
            R.drawable.art_zasoby_kamene, "Magie",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.zasoby_kamene),
        "012" to CardPres("Útok +3.\n[Combo]",
            R.drawable.art_mobilizace, "Magie",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.mobilizace),

        // ── Doly (platí MAGIC) ────────────────────────────────────────────────
        "013" to CardPres("Důl magie +1.",
            R.drawable.art_magicky_pramen, "Důl",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.magicky_pramen),
        "014" to CardPres("Důl kamene +1.",
            R.drawable.art_kamenolom, "Důl",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.kamenolom),
        "015" to CardPres("Důl útoku +1.",
            R.drawable.art_vycvikovy_tabor, "Důl",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.vycvikovy_tabor),
        "016" to CardPres("Doly magie +2.",
            R.drawable.art_velky_pramen, "Důl",
            artScale = 0.80f, soundResId = R.raw.velky_pramen),

        // ── Útok – rozšíření ──────────────────────────────────────────────────
        "019" to CardPres("Poškodí hradby −5.\n[Combo]",
            R.drawable.art_zapalne_sipy, "Útok",
            artScale = 0.80f, soundResId = R.raw.arrow_hit),   // čtvercový art 512×512 (2026-11-18)
        "020" to CardPres("Poškodí hradby −12.\n[Combo]",
            R.drawable.art_beranidlo, "Útok",
            artScale = 0.80f, soundResId = R.raw.beranidlo),   // čtvercový art 512×512 (2026-11-18)
        "021" to CardPres("Zaútočí za 15. Zablokuj soupeřův důl kamene na 1 kolo.",
            R.drawable.art_delostrelectvo, "Útok",
            artScale = 0.80f, soundResId = R.raw.delostrelectvo),   // čtvercový art 512×512 (2026-11-19)
        "022" to CardPres("Poškodí hrad −8.",
            R.drawable.art_primy_zasah, "Útok",
            artScale = 0.80f, soundResId = R.raw.primy_zasah),   // čtvercový art 512×512 (2026-11-19)
        "023" to CardPres("Poškodí hrad −7, zaútočí za 7.",
            R.drawable.art_dvojity_utok, "Útok",
            artScale = 0.80f, soundResId = R.raw.dvojity_uder),   // čtvercový art 512×512 (2026-11-19)
        "024" to CardPres("Pokud máš <5 hradeb, poškodí hrad −12.",
            R.drawable.art_berserk, "Útok",
            artScale = 0.80f, soundResId = R.raw.berserk),   // čtvercový art 512×512 (2026-11-18)
        "025" to CardPres("Pokud máš <10 hradeb, poškodí hrad −10.",
            R.drawable.art_protiutok, "Útok",
            artScale = 0.80f, soundResId = R.raw.protiutok),   // čtvercový art 512×512 (2026-11-19)
        "026" to CardPres("Poškodí hrad −5. Pokud máš >5 útoku, další −5.",
            R.drawable.art_ostrelovac, "Útok",
            artScale = 0.80f, soundResId = R.raw.ostrelovac),   // čtvercový art 512×512 (2026-11-19)
        "027" to CardPres("Zaútočí za 4. **Toto kolo:** za každou zahranou kartu **ÚTOK** útok +2. [Combo]",
            R.drawable.art_valecne_bubny, "Útok",
            artScale = 0.80f, soundResId = R.raw.drums_of_war),   // čtvercový art 512×512 (2026-11-18)

        // ── Stavba – rozšíření ────────────────────────────────────────────────
        "028" to CardPres("Hrad +3.\n[Combo]",
            R.drawable.art_zaplata, "Stavba", artScale = 0.80f, soundResId = R.raw.zaplata),
        "029" to CardPres("Hradby +6, hrad +3.",
            R.drawable.art_opevneni, "Stavba",
            artScale = 0.80f, soundResId = R.raw.opevneni),   // čtvercový art 512×512 (2026-11-18)
        "030" to CardPres("Hradby +13.",
            R.drawable.art_kamenny_val, "Stavba",
            artScale = 0.80f, soundResId = R.raw.kamenny_val),
        "031" to CardPres("Hrad +7.",
            R.drawable.art_renovace, "Stavba",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.renovace),
        "032" to CardPres("Hrad +13.",
            R.drawable.art_citadela, "Stavba",
            artScale = 0.80f, soundResId = R.raw.citadela),
        "033" to CardPres("Pokud máš <8 hradeb, hradby +11.",
            R.drawable.art_zemni_val, "Stavba",
            artScale = 0.80f, soundResId = R.raw.zemni_val),
        "034" to CardPres("Pokud máš >15 hradeb, hrad +9.",
            R.drawable.art_opravar, "Stavba",
            artScale = 0.80f, soundResId = R.raw.opravar),
        "035" to CardPres("Hradby +6, hrad +4. | **Zahození:** kámen +1.",
            R.drawable.art_zakladni_kamen, "Stavba",
            artScale = 0.80f, soundResId = R.raw.zakladni_kamen),
        "036" to CardPres("Hradby +7. Pokud máš <35 hradu, hradby +5.",
            R.drawable.art_hradni_prikop, "Stavba",
            artScale = 0.80f, soundResId = R.raw.hradni_prikop),

        // ── Zdroje – rozšíření ────────────────────────────────────────────────
        "037" to CardPres("Magie +4.\n[Combo]",
            R.drawable.art_rychla_magie, "Magie",
            artScale = 0.80f, soundResId = R.raw.rychla_magie),
        "038" to CardPres("Útok +6.\n[Combo]",
            R.drawable.art_vojensky_rozkaz, "Magie",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.vojensky_rozkaz),
        "039" to CardPres("Kámen +6.\n[Combo]",
            R.drawable.art_stavebni_boom, "Magie",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.stavebni_boom),
        "040" to CardPres("Pokud máš >4 magie, útok +8.",
            R.drawable.art_alchymie, "Magie",
            artScale = 0.80f, soundResId = R.raw.alchymie),
        "041" to CardPres("Magie +2, útok +2, kámen +2.\n[Combo]",
            R.drawable.art_magicke_trio, "Magie",
            artScale = 0.80f, soundResId = R.raw.magicke_trio),

        // ── Doly – rozšíření ──────────────────────────────────────────────────
        "042" to CardPres("Doly kamene +2.",
            R.drawable.art_velky_kamenolom, "Důl",
            artScale = 0.80f, soundResId = R.raw.velky_kamenolom),
        "043" to CardPres("Doly útoku +2.",
            R.drawable.art_vycvikove_centrum, "Důl",
            artScale = 0.80f, soundResId = R.raw.vycvikove_centrum),
        "044" to CardPres("Důl magie, útoku i kamene +1.",
            R.drawable.art_trifekta_dolu, "Důl",
            artScale = 0.80f, soundResId = R.raw.trifekta_dolu),
        "045" to CardPres("Doly magie +3.",
            R.drawable.art_ocarovane_doly, "Důl",
            artScale = 0.80f, soundResId = R.raw.ocarovane_doly),

        // ── Útok – Arcomage/Mravenci inspirace ────────────────────────────────
        "046" to CardPres("Zaútočí za 2, ukradni 1 magii, chaos +1.",
            R.drawable.art_goblin, "Útok", artScale = 0.80f, soundResId = R.raw.goblin),
        "047" to CardPres("Zaútočí za 9, útok +1.",
            R.drawable.art_ogr, "Útok",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.ogr),   // čtvercový art 512×512 (2026-11-19)
        "048" to CardPres("Zaútočí za 6, magie +3.\n[Combo]",
            R.drawable.art_upir, "Útok",
            artScale = 0.80f, soundResId = R.raw.upir),   // čtvercový art 512×512 (2026-11-17)
        // Testovací zlatý Upír (stejná karta jako "048", jen zlatý vzhled)
        "T48" to CardPres("Zaútočí za 6, magie +3.\n[Combo]",
            R.drawable.art_upir, "Útok",
            artScale = 0.80f, isBasic = true, golden = true,
            artLayers = ArtLayers(R.drawable.art_upir_bg, R.drawable.art_upir_fg,
                glowX = 0.54f, glowY = 0.41f), soundResId = R.raw.upir),
        "049" to CardPres("Zaútočí za 3, soupeř ztratí 3 magie, chaos +2.",
            R.drawable.art_jed, "Útok",
            artScale = 0.80f, soundResId = R.raw.jed),   // čtvercový art 512×512 (2026-11-18)
        "050" to CardPres("Zaútočí za 8, soupeř ztratí 4 kameny.",
            R.drawable.art_podkopani_hradeb, "Útok",
            artScale = 0.80f, soundResId = R.raw.podkopani_hradeb),   // čtvercový art 512×512 (2026-11-19)
        "051" to CardPres("Zaútočí za 14, poškodí hrad −8, chaos +3.",
            R.drawable.art_drak, "Útok",
            artScale = 0.80f, soundResId = R.raw.dragon_breath),   // čtvercový art 512×512 (2026-11-19)
        "052" to CardPres("Poškodí hrad −16. Chaos +4.",
            R.drawable.art_demon, "Útok",
            artScale = 0.80f, soundResId = R.raw.demon_laugh),   // čtvercový art 512×512 (2026-11-19)
        "053" to CardPres("Poškodí hradby −10, útok +2.",
            R.drawable.art_plamenomet, "Útok",
            artScale = 0.80f, soundResId = R.raw.plamenomet),   // čtvercový art 512×512 (2026-11-18)
        "054" to CardPres("Zaútočí za 13, útok +2.",
            R.drawable.art_valecny_pochod, "Útok",
            artScale = 0.80f, soundResId = R.raw.valecny_pochod),   // čtvercový art 512×512 (2026-11-19)
        "055" to CardPres("Zaútočí za 3, útok +1. Pokud máš <5 hradeb, poškodí hrad −8.",
            R.drawable.art_posledni_vzdor, "Útok",
            artScale = 0.80f, soundResId = R.raw.posledni_vzdor),   // čtvercový art 512×512 (2026-11-18)
        "056" to CardPres("Ukradni 3 útoku, zaútočí za 4.",
            R.drawable.art_najezdnik, "Útok",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.najezdnik),   // čtvercový art 512×512 (2026-11-19)

        // ── Stavba – Arcomage/Mravenci inspirace ──────────────────────────────
        "057" to CardPres("Hradby +3, hrad +5.",
            R.drawable.art_basta, "Stavba",
            artScale = 0.80f, soundResId = R.raw.basta),
        "058" to CardPres("Hradby +4.\n[Combo]",
            R.drawable.art_obranny_val, "Stavba",
            artScale = 0.80f, soundResId = R.raw.obranny_val),
        "059" to CardPres("Hradby +4, hrad +6, soupeř ztratí 1 útok.",
            R.drawable.art_pevnostni_hrad, "Stavba",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.pevnostni_hrad),
        "060" to CardPres("Hrad +18.",
            R.drawable.art_chram, "Stavba",
            artScale = 0.80f, soundResId = R.raw.chram),
        "061" to CardPres("Hrad +4. Zablokuj soupeřův důl útoku na 1 kolo.",
            R.drawable.art_tunely, "Stavba",
            artScale = 0.80f, soundResId = R.raw.tunely),
        "062" to CardPres("Hradby +7, hrad +5, kámen +2.",
            R.drawable.art_obranna_aliance, "Stavba",
            artScale = 0.80f, soundResId = R.raw.obranna_aliance),
        "063" to CardPres("Hradby +11, důl kamene +1.",
            R.drawable.art_vez_strazni, "Důl",
            artScale = 0.80f, soundResId = R.raw.vez_strazni),
        "064" to CardPres("Pokud máš <40 hradu, hrad +10.",
            R.drawable.art_zasobnik, "Stavba",
            artScale = 0.80f, soundResId = R.raw.zasobnik),

        // ── Sabotáž a krádež (platí MAGIC) ────────────────────────────────────
        "065" to CardPres("Ukradni 4 útoku.",
            R.drawable.art_lupic, "Magie",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.lupic),
        "066" to CardPres("Ukradni 4 kameny.",
            R.drawable.art_kamenna_dan, "Magie",
            artScale = 0.80f, soundResId = R.raw.kamenna_dan),
        "067" to CardPres("**Rozhodnutí:** Soupeř ztratí 4 magie, útoku, kamene nebo chaosu.",
            R.drawable.art_saboter, "Magie", artScale = 0.80f, soundResId = R.raw.saboter),
        "068" to CardPres("Soupeř ztratí 4 útoku, lízni 1 kartu.",
            R.drawable.art_demoralizace, "Magie",
            artScale = 0.80f, soundResId = R.raw.demoralizace),
        "069" to CardPres("Ukradni 3 magie a 3 útoku, chaos +2.",
            R.drawable.art_dvojity_agent, "Magie",
            artScale = 0.80f, soundResId = R.raw.dvojity_agent),
        "070" to CardPres("Soupeř ztratí 5 kamenů a 5 útoku.",
            R.drawable.art_krize_zasobovani, "Magie",
            artScale = 0.80f, soundResId = R.raw.krize_zasobovani),
        "071" to CardPres("Ukradni 1 od každého zdroje. Chaos +2.",
            R.drawable.art_spion, "Magie",
            artScale = 0.80f, soundResId = R.raw.spion),

        // ── Zdroje + doly – Arcomage/Mravenci inspirace ───────────────────────
        "072" to CardPres("Útok +2, důl útoku +1.",
            R.drawable.art_zbrojnice, "Důl",
            artScale = 0.80f, soundResId = R.raw.zbrojnice),
        "073" to CardPres("Magie +2, důl magie +1.",
            R.drawable.art_skola_magie, "Důl",
            artScale = 0.80f, soundResId = R.raw.skola_magie),
        "074" to CardPres("Magie +3, útok +3, kámen +3.\n[Combo]",
            R.drawable.art_trziste, "Magie",
            artScale = 0.80f, soundResId = R.raw.trziste),
        "075" to CardPres("Doly magie +2, důl kamene +1.",
            R.drawable.art_rozmach_tezby, "Důl",
            artScale = 0.80f, soundResId = R.raw.rozmach_tezby),
        "076" to CardPres("Doly útoku +2, důl kamene +1.",
            R.drawable.art_vojenska_zakladna, "Důl",
            artScale = 0.80f, soundResId = R.raw.vojenska_zakladna),
        "077" to CardPres("Pokud máš >8 magie, útok +10.",
            R.drawable.art_premena_magie, "Magie",
            artScale = 0.80f, soundResId = R.raw.premena_magie),
        "078" to CardPres("Poškodí hrad −10, ukradni 4 magie a 4 útoku, chaos +3.",
            R.drawable.art_draci_upir, "Útok",
            artScale = 0.80f, soundResId = R.raw.dragon_breath),   // čtvercový art 512×512 (2026-11-19)
        "079" to CardPres("Zaútočí za 14, soupeř ztratí 3 magie, chaos +2.",
            R.drawable.art_oblehani, "Útok",
            artScale = 0.80f, soundResId = R.raw.oblehani),   // čtvercový art 512×512 (2026-11-19)
        "080" to CardPres("Důl magie, útoku i kamene +2.",
            R.drawable.art_velkovyroba, "Důl",
            artScale = 0.80f, soundResId = R.raw.velkovyroba),

        // ── Stavba – nové posily (STONES buff) ───────────────────────────────
        "131" to CardPres("Zaútočí za 9. Znič 1 důl kamene (min. 1).",
            R.drawable.art_invaze, "Útok",
            artScale = 0.80f,   // čtvercový art 512×512 (2026-11-19)
            descriptionEn = "Attack for 8. Destroy 1 of the opponent's Stone mines (min. 1).",
            nameAccusative = "Invazi", soundResId = R.raw.invaze),
        "130" to CardPres("Útok +2, kámen −2.\n[Combo]",
            R.drawable.art_rabovani, "Útok",
            artScale = 0.80f, soundResId = R.raw.rabovani),   // čtvercový art 512×512 (2026-11-19)
        "129" to CardPres("Hradby +2, hrad +2. Zlevní náhodnou kartu **STAVBA** v ruce o 2.",
            R.drawable.art_priprava, "Stavba",
            artScale = 0.80f, soundResId = R.raw.priprava),
        "081" to CardPres("Hradby +7.\n[Combo]",
            R.drawable.art_rychla_hradba, "Stavba",
            artScale = 0.80f, soundResId = R.raw.rychla_hradba),
        "082" to CardPres("Hradby +18.",
            R.drawable.art_masivni_zed, "Stavba",
            artScale = 0.80f, soundResId = R.raw.masivni_zed),
        "083" to CardPres("Pokud máš <10 hradeb, hradby +14.",
            R.drawable.art_nouzove_opevneni, "Stavba",
            artScale = 0.80f, soundResId = R.raw.nouzove_opevneni),
        "084" to CardPres("Hradby +5, hrad +7.",
            R.drawable.art_velka_oprava, "Stavba",
            artScale = 0.80f, soundResId = R.raw.velka_oprava),
        "085" to CardPres("Hrad +15.",
            R.drawable.art_kralovska_obnova, "Stavba",
            artScale = 0.80f, soundResId = R.raw.kralovska_obnova),
        "086" to CardPres("Hradby +8, hrad +6.",
            R.drawable.art_zednicka_rota, "Stavba",
            artScale = 0.80f, soundResId = R.raw.zednicka_rota),
        "087" to CardPres("Hradby +10, hrad +8.",
            R.drawable.art_pevnost, "Stavba",
            artScale = 0.80f, soundResId = R.raw.pevnost),
        "088" to CardPres("Hradby +10. Pokud máš >30 hradu, hradby +6 navíc.",
            R.drawable.art_zesilene_hradby, "Stavba",
            artScale = 0.80f, soundResId = R.raw.zesilene_hradby),
        "089" to CardPres("Hradby +5, důl kamene +1.",
            R.drawable.art_architekt, "Důl",
            artScale = 0.80f, soundResId = R.raw.architekt),
        "090" to CardPres("Doly kamene +2.",
            R.drawable.art_rozsireni_tezby, "Důl",
            artScale = 0.80f, soundResId = R.raw.rozsireni_tezby),
        "091" to CardPres("Hradby +9. Soupeř ztratí 2 útoku.",
            R.drawable.art_barikady, "Stavba",
            artScale = 0.80f, soundResId = R.raw.barikady),
        "092" to CardPres("Hradby +5. Vyber si 1 kartu z horních 4 karet svého balíčku.",
            R.drawable.art_strategicka_vystavba, "Stavba",
            artScale = 0.80f, soundResId = R.raw.strategicka_vystavba),
        "093" to CardPres("Hrad +5. **Toto kolo:** za každou zahranou kartu **STAVBA** hrad +3. [Combo]",
            R.drawable.art_cihla_na_cihlu, "Stavba",
            artScale = 0.80f, soundResId = R.raw.cihla_na_cihlu),
        "094" to CardPres("Hradby +6, kámen +2.\n[Combo]",
            R.drawable.art_sklad_materialu, "Stavba",
            artScale = 0.80f, soundResId = R.raw.sklad_materialu),
        "095" to CardPres("Kámen +5.",
            R.drawable.art_obchod_s_kamenem, "Stavba",
            artScale = 0.80f, soundResId = R.raw.obchod_s_kamenem),
        "096" to CardPres("Hradby +18, hrad +8.",
            R.drawable.art_nedobytna_pevnost, "Stavba",
            artScale = 0.80f, soundResId = R.raw.nedobytna_pevnost),
        "097" to CardPres("Hrad +25.",
            R.drawable.art_obnova_kralovstvi, "Stavba",
            artScale = 0.80f, soundResId = R.raw.obnova_kralovstvi),
        "098" to CardPres("Vlastní hradby −4, zaútočí za 11.",
            R.drawable.art_hod_cihlou, "Útok",
            artScale = 0.80f, soundResId = R.raw.hod_cihlou),   // čtvercový art 512×512 (2026-11-18)
        "099" to CardPres("Ukradni 10 hradu.",
            R.drawable.art_temny_prenos, "Magie",
            artScale = 0.80f, soundResId = R.raw.temny_prenos),
        "100" to CardPres("Zaútočí za 7, ukradni 4 hradu.",
            R.drawable.art_krvavy_uder, "Útok",
            artScale = 0.80f, soundResId = R.raw.krvavy_uder),   // čtvercový art 512×512 (2026-11-19)

        // ── X-kost karty ──────────────────────────────────────────────────────
        "101" to CardPres("Spotřebuje veškerý útok. Poškodí hrad −X/2.",
            R.drawable.art_nahla_smrt, "Útok",
            artScale = 0.80f, soundResId = R.raw.nahla_smrt),   // čtvercový art 512×512 (2026-11-18)
        "102" to CardPres("Spotřebuje veškerý kámen. Hrad +X/2.",
            R.drawable.art_kamenny_prival, "Stavba",
            artScale = 0.80f, soundResId = R.raw.kamenny_prival),
        "103" to CardPres("Spotřebuje veškerou magii. Útok +X/2, kámen +X/2.",
            R.drawable.art_magicke_rozdeleni, "Magie",
            artScale = 0.80f, soundResId = R.raw.magicke_rozdeleni),

        // ── Mechanika "Zahození" (testovací karty) ─────────────────────────────
        // isBasic = true JEN pro testování – karta je hned dostupná bez balíčků/kolekce.
        // Až se mechanika ověří, zvaž přesun do standardní pack-ekonomiky (isBasic = false).
        "132" to CardPres("Zaútočí za 6. | **Zahození:** útok +3.",
            R.drawable.art_zoufaly_zold, "Útok",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.zoufaly_zold),

        // ── Mechanika "Zahození" (ostrá karta) ──────────────────────────────────
        "133" to CardPres("Zamíchá **3× Zamořená Krysa** do soupeřova balíčku.",
            R.drawable.art_zamorene_krysy, "Chaos",
            artScale = 0.80f, soundResId = R.raw.zamorene_krysy),
        "134" to CardPres("Bez efektu. | **Zahození:** hrad i hradby −4.",
            R.drawable.art_zamorena_krysa, "Chaos",
            artScale = 0.80f, soundResId = R.raw.zamorena_krysa),
        "135" to CardPres("Ukradni 3 chaosu. | **Zahození:** chaos +2.",
            R.drawable.art_osudova_mince, "Chaos",
            artScale = 0.80f, soundResId = R.raw.osudova_mince),
        "136" to CardPres("Zaútočí za 10. | **Zahození:** hradby −4.",
            R.drawable.art_posledni_vypad, "Útok",
            artScale = 0.80f, soundResId = R.raw.posledni_vypad),
        "137" to CardPres("Magie +2. | **Zahození:** lízni 1 kartu.",
            R.drawable.art_zapomenuta_poznamka, "Magie",
            artScale = 0.80f, soundResId = R.raw.zapomenuta_poznamka),
        "138" to CardPres("Hradby +7, soupeř ztratí 3 kameny. | **Zahození:** hradby −5.",
            R.drawable.art_podkopane_valy, "Stavba",
            artScale = 0.80f, soundResId = R.raw.podkopane_valy),
        "139" to CardPres("Převede všechny hradby na hrad. | **Zahození:** hrad −8.",
            R.drawable.art_pohlceni_hradeb, "Stavba",
            artScale = 0.80f, soundResId = R.raw.pohlceni_hradeb),

        // Rituál kolosu
        "140" to CardPres("Hradby +15, hrad +10. Zamíchá **Probuzení kolosu** do tvého balíčku.",
            R.drawable.art_prastary_kolos, "Stavba",
            artScale = 0.80f, soundResId = R.raw.prastary_kolos),
        "141" to CardPres("Důl magie, útoku i kamene +1. Zamíchá **Úder kolosu** do tvého balíčku.",
            R.drawable.art_probuzeni_kolosu, "Magie",
            artScale = 0.80f, soundResId = R.raw.probuzeni_kolosu),
        "142" to CardPres("Zaútočí za 70.",
            R.drawable.art_uder_kolosu, "Útok",
            artScale = 0.80f, soundResId = R.raw.uder_kolosu),
        "143" to CardPres("Zničí všechny hradby – soupeřovy i tvoje. Pak zaútočí za 10.",
            R.drawable.art_velke_zemetreseni, "Útok",
            artScale = 0.80f, soundResId = R.raw.velke_zemetreseni),   // čtvercový art 512×512 (2026-11-19)
        "144" to CardPres("Zaútočí za 7. Pokud zasáhne hrad, lízni 1 kartu a [Combo].",
            R.drawable.art_prulom, "Útok",
            artScale = 0.80f, soundResId = R.raw.prulom),
        "145" to CardPres("Zaútočí za 17. | **Zahození:** útok +3.",
            R.drawable.art_zoldnerska_kumpanie, "Útok",
            artScale = 0.80f, soundResId = R.raw.zoldnerska_kumpanie),
        "146" to CardPres("Poškodí hradby −18, pak zaútočí za 6.",
            R.drawable.art_lamac_bran, "Útok",
            artScale = 0.80f, soundResId = R.raw.lamac_bran),
        "147" to CardPres("Poškodí hradby −14, poškodí hrad −8.",
            R.drawable.art_meteor, "Magie",
            artScale = 0.80f, soundResId = R.raw.meteor),
        "148" to CardPres("Hradby +12, zaútočí za 10.",
            R.drawable.art_oblehaci_vez, "Stavba",
            artScale = 0.80f, soundResId = R.raw.oblehaci_vez),
        "149" to CardPres("Hrad +15. Lízni 2 karty.",
            R.drawable.art_katedrala, "Stavba",
            artScale = 0.80f, soundResId = R.raw.katedrala),
        "150" to CardPres("Hradby +6. | **Zahození:** lízni 1 kartu.",
            R.drawable.art_tajna_zasoba, "Stavba",
            artScale = 0.80f, soundResId = R.raw.tajna_zasoba),
        "C46" to CardPres("Poškodí hrad −7, soupeř ztratí 3 od každého zdroje.",
            R.drawable.art_entropicka_vlna, "Chaos",
            artScale = 0.80f, soundResId = R.raw.entropicka_vlna),
        "C47" to CardPres("Zaútočí za 16, ukradni 6 hradu.",
            R.drawable.art_temna_trhlina, "Chaos",
            artScale = 0.80f, soundResId = R.raw.temna_trhlina),

        "108" to CardPres("**Rozhodnutí:** Nahlédni do soupeřova balíku a zahoď 1 kartu.",
            R.drawable.art_likvidace, "Chaos",
            artScale = 0.80f, soundResId = R.raw.likvidace),
        "109" to CardPres("**Rozhodnutí:** Vyber si 1 kartu **ÚTOK** ze hry. Zlevni ji o 2. [Combo]",
            R.drawable.art_rekrut, "Útok",
            artScale = 0.80f, soundResId = R.raw.rekrut),   // čtvercový art 512×512 (2026-11-19)
        "112" to CardPres("**Rozhodnutí:** Vyber si 1 kartu **STAVBA** ze hry. Zlevni ji o 2. [Combo]",
            R.drawable.art_stavitel, "Stavba",
            artScale = 0.80f, soundResId = R.raw.stavitel),
        "110" to CardPres("**Rozhodnutí:** Vyber si 1 kartu z odhazovacího balíčku.",
            R.drawable.art_vzpominka, "Magie",
            artScale = 0.80f, soundResId = R.raw.vzpominka),
        "111" to CardPres("**Rozhodnutí:** Prohledej vlastní balíček a vyber si 1 kopii karty.",
            R.drawable.art_intuice, "Magie",
            artScale = 0.80f, soundResId = R.raw.intuice),
        "104" to CardPres("Zaútočí za 5, důl útoku +1.",
            R.drawable.art_valecny_trenink, "Důl",
            artScale = 0.80f, soundResId = R.raw.valecny_trenink),   // čtvercový art 512×512 (2026-11-19)
        "107" to CardPres("Zaútočí za 3, soupeř ztratí 3 útoku a 3 kameny. Chaos +2.",
            R.drawable.art_prokleti, "Magie",
            artScale = 0.80f, soundResId = R.raw.prokleti),

        // ── Chaos – generátory chaosu ────────────────────────────────────────
        "C01" to CardPres("Chaos +2.\n[Combo]",
            R.drawable.art_chaoticka_jiskra, "Chaos",
            artScale = 0.80f, soundResId = R.raw.chaoticka_jiskra),
        "C02" to CardPres("Chaos +5. Soupeř ztratí 2 magie.",
            R.drawable.art_entropie, "Magie",
            artScale = 0.80f, soundResId = R.raw.entropie),
        "C03" to CardPres("Důl chaosu +1.",
            R.drawable.art_chaoticky_dul, "Důl",
            artScale = 0.80f, soundResId = R.raw.chaoticky_dul),
        "C04" to CardPres("Ukradni 3 chaosu.\n[Combo]",
            R.drawable.art_kradez_chaosu, "Magie",
            artScale = 0.80f, soundResId = R.raw.kradez_chaosu),

        // ── Chaos – karty platící chaosem ────────────────────────────────────
        "C05" to CardPres("Poškodí hrad −14.",
            R.drawable.art_chaoticky_vybuch, "Chaos",
            artScale = 0.80f, soundResId = R.raw.chaoticky_vybuch),
        "C06" to CardPres("Zaútočí za 20.",
            R.drawable.art_boure_chaosu, "Chaos",
            artScale = 0.80f, soundResId = R.raw.boure_chaosu),
        "C07" to CardPres("Hradby +17.",
            R.drawable.art_chaoticky_stit, "Stavba",
            artScale = 0.80f, soundResId = R.raw.chaoticky_stit),
        "C08" to CardPres("Hrad +15.",
            R.drawable.art_zazrak_chaosu, "Stavba",
            artScale = 0.80f, soundResId = R.raw.zazrak_chaosu),
        "C09" to CardPres("Soupeř ztratí 6 od každého zdroje.",
            R.drawable.art_chaoticka_krize, "Chaos",
            artScale = 0.80f, soundResId = R.raw.chaoticka_krize),
        "C10" to CardPres("Zaútočí za 15, poškodí hrad −12.",
            R.drawable.art_chaoticky_drak, "Chaos",
            artScale = 0.80f, soundResId = R.raw.dragon_breath),
        "C11" to CardPres("Hrad +8, hradby +8.",
            R.drawable.art_chaos_a_rad, "Stavba",
            artScale = 0.80f, soundResId = R.raw.chaos_a_rad),
        "C12" to CardPres("Ukradni 5 od každého zdroje.",
            R.drawable.art_anarchie, "Chaos",
            artScale = 0.80f, soundResId = R.raw.anarchie),

        // ── Chaos – ničení dolů ───────────────────────────────────────────────
        "C13" to CardPres("Znič 1 důl magie (min. 1). Zablokuj ho na 2 kola.",
            R.drawable.art_sabotaz, "Chaos",
            artScale = 0.80f, soundResId = R.raw.sabotaz),
        "C14" to CardPres("Znič 1 důl kamene (min. 1). Zablokuj ho na 2 kola.",
            R.drawable.art_niceni_kamenolomu, "Chaos",
            artScale = 0.80f, soundResId = R.raw.niceni_kamenolomu),
        "C15" to CardPres("Znič 1 důl útoku (min. 1). Zablokuj ho na 2 kola.",
            R.drawable.art_zakernost, "Chaos",
            artScale = 0.80f, soundResId = R.raw.zakernost),
        "C16" to CardPres("Znič 1 důl magie a 1 důl kamene (min. 1). Zablokuj je na 3 kola.",
            R.drawable.art_velka_sabotaz, "Chaos",
            artScale = 0.80f, soundResId = R.raw.velka_sabotaz),

        // ── Chaos – krádež a ničení karet ─────────────────────────────────────
        "C17" to CardPres("Ukradni 1 náhodnou kartu ze soupeřovy ruky.",
            R.drawable.art_telekineze, "Chaos",
            artScale = 0.80f, soundResId = R.raw.telekineze),
        "C18" to CardPres("Ukradni 2 náhodné karty ze soupeřovy ruky.",
            R.drawable.art_kradez_osudu, "Chaos",
            artScale = 0.80f, soundResId = R.raw.kradez_osudu),
        "C19" to CardPres("Znič 2 náhodné karty ze soupeřovy ruky.",
            R.drawable.art_spalena_knihovna, "Chaos",
            artScale = 0.80f, soundResId = R.raw.spalena_knihovna),
        "C20" to CardPres("Znič 3 náhodné karty ze soupeřovy ruky.",
            R.drawable.art_prazdna_mysl, "Chaos",
            artScale = 0.80f, soundResId = R.raw.prazdna_mysl),

        // ── Chaos – přidání karet do balíčku ──────────────────────────────────
        "C21" to CardPres("Přidej 3 kopie 'Déšť šípů' do svého balíčku.",
            R.drawable.art_replikace, "Chaos",
            artScale = 0.80f, soundResId = R.raw.bezedny_toulec),
        "C22" to CardPres("Přidej 2 kopie 'Chaotický výbuch' do svého balíčku.",
            R.drawable.art_chaos_manufaktura, "Chaos",
            artScale = 0.80f, soundResId = R.raw.chaos_manufaktura),
        "C23" to CardPres("Zamíchá **3× Shapeshifter** do tvého balíčku.",
            R.drawable.art_klonovani, "Chaos",
            artScale = 0.80f, soundResId = R.raw.nepodareny_experiment),

        // ── Chaos – nové generátory ───────────────────────────────────────────
        "C24" to CardPres("Chaos +5.\n[Combo]",
            R.drawable.art_temny_ritual, "Magie",
            artScale = 0.80f, soundResId = R.raw.temny_ritual),
        "C25" to CardPres("Chaos +2, magie +2.\n[Combo]",
            R.drawable.art_nestabilni_vir, "Magie",
            artScale = 0.80f, soundResId = R.raw.nestabilni_vir),
        "C26" to CardPres("Chaos +3.\n[Combo]",
            R.drawable.art_krvava_obet, "Magie",
            artScale = 0.80f, soundResId = R.raw.krvava_obet),
        "C27" to CardPres("Pokud máš >5 magie, chaos +7.",
            R.drawable.art_odraz_magie, "Magie",
            artScale = 0.80f, soundResId = R.raw.odraz_magie),
        "C28" to CardPres("Ukradni 2 útoku, chaos +2.\n[Combo]",
            R.drawable.art_chaoticka_trofej, "Chaos",
            artScale = 0.80f, soundResId = R.raw.chaoticka_trofej),
        "C44" to CardPres("Poškodí hrad −7.\nPokud máš více chaosu než soupeř, ukradni 4 hradu.",
            R.drawable.art_dan_z_chaosu, "Chaos",
            artScale = 0.80f,
            descriptionEn = "Castle damage −7.\nIf you have more Chaos than your opponent, steal 4 castle HP.", soundResId = R.raw.dan_z_chaosu),
        "C45" to CardPres("Ukradni 3 hradu.\n[Combo]",
            R.drawable.art_chaoticka_sipka, "Chaos",
            artScale = 0.80f,
            descriptionEn = "Steal 3 castle HP.\n[Combo]", soundResId = R.raw.chaoticka_sipka),
        "C29" to CardPres("Chaos +3, důl chaosu +1.",
            R.drawable.art_bourliva_mysl, "Důl",
            artScale = 0.80f, soundResId = R.raw.bourliva_mysl),
        "C30" to CardPres("Doly chaosu +2.",
            R.drawable.art_chram_chaosu, "Důl",
            artScale = 0.80f, soundResId = R.raw.chram_chaosu),
        "C31" to CardPres("Chaos +4, soupeř ztratí 2 od každého zdroje.",
            R.drawable.art_chaoticky_vymenik, "Chaos",
            artScale = 0.80f, soundResId = R.raw.chaoticky_vymenik),
        "C32" to CardPres("Poškodí hrad −10, vlastní hrad −10.",
            R.drawable.art_vzajemna_zkaza, "Chaos",
            artScale = 0.80f, soundResId = R.raw.vzajemna_zkaza),
        "C33" to CardPres("Prohoď s oponentem celé ruce karet.",
            R.drawable.art_kradez_identity, "Chaos",
            artScale = 0.80f, soundResId = R.raw.kradez_identity),
        "C34" to CardPres("Na začátku každého tahu se promění v náhodnou kartu ze hry.",
            R.drawable.art_shapeshifter, "Chaos",
            artScale = 0.80f, soundResId = R.raw.shapeshifter),
        "C35" to CardPres("Přemění 1 tvůj **DŮL MAGIE** na **DŮL CHAOSU** (min. 1).",
            R.drawable.art_chaoticka_premena, "Důl",
            artScale = 0.80f, soundResId = R.raw.chaoticka_premena),
        "C36" to CardPres("Zamíchá **3 BOMBY** do soupeřova balíčku. Po líznutí bomby **HRAD −5**.",
            R.drawable.art_skryta_bomba, "Chaos",
            artScale = 0.80f,
            descriptionEn = "Shuffles **3 BOMBS** into the opponent's deck. Drawing a bomb deals **CASTLE −5**.", soundResId = R.raw.skryta_bomba),
        "C37" to CardPres("**VÝBUCH! Hrad −5. (past – spustí se při líznutí)**",
            R.drawable.art_skryta_bomba, "Chaos",
            artScale = 0.80f,
            descriptionEn = "**EXPLOSION! Castle −5. (trap — triggers on draw)**",
            nameAccusative = "Bombu", soundResId = R.raw.bomba),
        "C38" to CardPres("Okamžitě zahraj. Lízni kartu a −5 hradu.",
            R.drawable.art_explodovana_bomba, "Chaos",
            artScale = 0.80f,
            descriptionEn = "Play immediately. Draw a card and −5 castle.", soundResId = R.raw.explodovana_bomba),
        "C39" to CardPres("Oba hráči zahodí celou ruku a líznou stejný počet nových karet.",
            R.drawable.art_velky_zmatek, "Chaos",
            artScale = 0.80f,
            descriptionEn = "Both players discard their entire hand and draw the same number of new cards.", soundResId = R.raw.velky_zmatek),

        // ── Lízni karet ───────────────────────────────────────────────────────
        "D01" to CardPres("Lízni 1 kartu.\n[Combo]",
            R.drawable.art_pruzkumnik, "Magie",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.pruzkumnik),
        "D02" to CardPres("Lízni 2 karty.",
            R.drawable.art_vestba, "Magie",
            artScale = 0.80f, soundResId = R.raw.vestba),
        "D03" to CardPres("Lízni 3 karty.",
            R.drawable.art_kronika, "Magie",
            artScale = 0.80f, soundResId = R.raw.kronika),
        "D04" to CardPres("Zaútočí za 4. Lízni 1 kartu.",
            R.drawable.art_bojova_taktika, "Útok",
            artScale = 0.80f, isBasic = true, soundResId = R.raw.bojova_taktika),   // čtvercový art 512×512 (2026-11-18)
        "D05" to CardPres("Hradby +4. Lízni 1 kartu.\n[Combo]",
            R.drawable.art_stavebni_plany, "Stavba",
            artScale = 0.80f, soundResId = R.raw.stavebni_plany),
        "D06" to CardPres("Zaútočí za 8. Lízni 1 kartu.",
            R.drawable.art_elitni_zved, "Útok",
            artScale = 0.80f, soundResId = R.raw.elitni_zved),   // čtvercový art 512×512 (2026-11-17), stejně jako ostatní čtvercové
        "D07" to CardPres("Lízni 2 karty. Důl magie +1.",
            R.drawable.art_tajna_knihovna, "Důl",
            artScale = 0.80f, soundResId = R.raw.tajna_knihovna),
        "D08" to CardPres("**Rozhodnutí:** Vyber si\n1 kartu z horních 4 karet svého balíčku.\nZlevni ji o 2.",
            R.drawable.art_vize, "Magie",
            artScale = 0.80f, soundResId = R.raw.vize),
        "D09" to CardPres("**Toto kolo:** za každou další zahranou kartu **MAGIE** lízni 1. [Combo]",
            R.drawable.art_inspirace, "Magie",
            artScale = 0.80f, soundResId = R.raw.inspirace),

        "113" to CardPres("**Rozhodnutí:** Vyber si 1 kartu **MAGIE** ze hry. Zlevni ji o 2. [Combo]",
            R.drawable.art_goblin_saman, "Magie",
            artScale = 0.80f, soundResId = R.raw.goblin_saman),
        "114" to CardPres("**Rozhodnutí:** Vyber si 1 kartu **CHAOS** ze hry. Zlevni ji o 2. [Combo]",
            R.drawable.art_chaoticky_mudrc, "Chaos",
            artScale = 0.80f, soundResId = R.raw.chaoticky_mudrc),
        "115" to CardPres("Oba hráči líznou 2 karty.\n[Combo]",
            R.drawable.art_studna_vedomosti, "Magie",
            artScale = 0.80f, soundResId = R.raw.studna_vedomosti),
        "116" to CardPres("**Toto kolo:** příští karta, co zahraješ, se 2× zkopíruje do balíčku. [Combo]",
            R.drawable.art_chaoticka_replikace, "Chaos",
            artScale = 0.80f, soundResId = R.raw.chaoticka_replikace),
        "117" to CardPres("**Rozhodnutí:** Vyber si 1 ze 4 různých dolů. [Combo]",
            R.drawable.art_pruzkum_dolu, "Magie",
            artScale = 0.80f, soundResId = R.raw.pruzkum_dolu),
        "118" to CardPres(
            "**Rozhodnutí:** Vyber si kartu, která se hodí do situace. [Combo]",
            R.drawable.art_magicky_zolik, "Magie",
            artScale = 0.80f,
            descriptionEn = "**Decision:** choose a card that fits the situation — 1 best from each type (Magic, Attack, Build, Chaos). [Combo]",
            nameAccusative = "Magického žolíka"
        , soundResId = R.raw.magicky_zolik),
        "120" to CardPres(
            "Všechny karty v tvé ruce zlevní o 1.",
            R.drawable.art_hromadna_sleva, "Magie",
            artScale = 0.80f,
            descriptionEn = "All cards in your hand cost 1 less."
        , soundResId = R.raw.hromadna_sleva),
        "121" to CardPres(
            "Všechny karty v soupeřově ruce zdraží o 1.",
            R.drawable.art_kletba_cen, "Chaos",
            artScale = 0.80f,
            descriptionEn = "All cards in the opponent's hand cost 1 more."
        , soundResId = R.raw.kletba_cen),
        "123" to CardPres(
            "Zaútočí za 2 + 4 za každou kartu **ÚTOK** zahranou v tomto tahu.",
            R.drawable.art_momentum, "Útok",
            artScale = 0.80f,   // čtvercový art 512×512 (2026-11-19)
            descriptionEn = "Attack for 2 + 4 per Attack card played this turn.",
            nameAccusative = "Momentum"
        , soundResId = R.raw.momentum),
        "124" to CardPres(
            "**Rozhodnutí:** magie, útok, kámen nebo chaos +4. [Combo]",
            R.drawable.art_alchymistova_volba, "Magie",
            artScale = 0.80f,
            descriptionEn = "**Decision:** gain 4 Magic, 4 Attack, or 4 Stones. [Combo]",
            nameAccusative = "Alchymistovu volbu"
        , soundResId = R.raw.alchymistova_volba),
        "125" to CardPres(
            "Zaútočí za 4. **Toto kolo:** každá zahraná karta **ÚTOK** přidá 2 chaosu. [Combo]",
            R.drawable.art_valecny_zapal, "Útok",
            artScale = 0.80f,   // čtvercový art 512×512 (2026-11-18)
            descriptionEn = "Attack for 4. **This turn:** each **ATTACK**\ncard played adds 2 Chaos. [Combo]",
            nameAccusative = "Válečný zápal"
        , soundResId = R.raw.valecny_zapal),
        "126" to CardPres(
            "Chaos +2. **Toto kolo:** každá zahraná karta **MAGIE** přidá 2 chaosu. [Combo]",
            R.drawable.art_magicky_proud, "Magie",
            artScale = 0.80f,
            descriptionEn = "Chaos +2. **This turn:** each Magic card adds 2 chaos. [Combo]",
            nameAccusative = "Magický proud"
        , soundResId = R.raw.magicky_proud),
        "127" to CardPres(
            "Poškodí hrad −10, soupeř ztratí 2 magie.",
            R.drawable.art_pyroblast, "Magie",
            artScale = 0.80f,
            descriptionEn = "Direct castle hit for 10, destroy 2 of the opponent's Magic.",
            nameAccusative = "Pyroblast"
        , soundResId = R.raw.pyroblast),
        "128" to CardPres(
            "Lízni 3 karty. Všechny karty v tvé ruce zlevní o 2. [Combo]",
            R.drawable.art_archmag, "Magie",
            artScale = 0.80f,
            descriptionEn = "Draw 3 cards. All cards in your hand cost 2 less. [Combo]",
            nameAccusative = "Archmága", soundResId = R.raw.archmag),
        "C43" to CardPres(
            "Zaútočí za 2. Příští karta, kterou zahraješ, se chová jako [Combo]. [Combo]",
            R.drawable.art_najezd, "Útok",
            artScale = 0.80f,   // čtvercový art 512×512 (2026-11-18)
            descriptionEn = "Deal 2 damage. The next card you play acts as [Combo]. [Combo]",
            nameAccusative = "Nájezd"
        , listBiasY = 0.35f, soundResId = R.raw.najezd),
        "C42" to CardPres(
            "Zkopíruje efekt poslední karty, co jsi zahrál. Cena +1. [Combo]",
            R.drawable.art_klon, "Chaos",
            artScale = 0.80f,
            descriptionEn = "Copies the effect of the last card you played. Cost = original +1. [Combo]",
            nameAccusative = "Klon"
        , soundResId = R.raw.klon),
        "C41" to CardPres(
            "Zkopíruje efekt poslední soupeřovy karty. [Combo]",
            R.drawable.art_zrcadlo, "Chaos",
            artScale = 0.80f,
            descriptionEn = "Copies the effect of the opponent's last played card. [Combo]",
            nameAccusative = "Zrcadlo"
        , soundResId = R.raw.zrcadlo),
        "C40" to CardPres(
            "Vidíš celou soupeřovu ruku. Vyber jednu kartu a ukradni ji.",
            R.drawable.art_zakerny_speh, "Chaos",
            artScale = 0.80f,
            descriptionEn = "See the opponent's entire hand. Choose one card and steal it.",
            nameAccusative = "Zákeřného špeha"
        , soundResId = R.raw.zakerny_speh),
        "119" to CardPres(
            "Zaútočí za 7. Dostaneš náhodnou kartu **ÚTOK** do ruky. [Combo]",
            R.drawable.art_valecny_pokrik, "Útok",
            artScale = 0.80f,   // čtvercový art 512×512 (2026-11-18)
            descriptionEn = "Attack for 7. Get a random Attack card into your hand. [Combo]",
            nameAccusative = "Válečný pokřik"
        , soundResId = R.raw.valecny_pokrik),
        "122" to CardPres(
            "Hrad +7. Dostaneš náhodnou kartu **STAVBA** do ruky. [Combo]",
            R.drawable.art_stavebni_posila, "Stavba",
            artScale = 0.80f,
            descriptionEn = "Build castle for 7. Get a random Build card into your hand. [Combo]",
            nameAccusative = "Stavební posilu"
        , soundResId = R.raw.stavebni_posila),
        "L01" to CardPres(
            "Ukradni 3 magie, útoku a kamene. Poškodí hrad −18. Ukradni 5 hradu.",
            R.drawable.art_darkmage, "Chaos",
            artScale = 0.80f,
            descriptionEn = "Steal 3 Magic, 3 Attack and 3 Stone. Castle damage −18. Steal 5 castle HP.",
            nameAccusative = "Temného mága", soundResId = R.raw.temny_mag),
    )
}
