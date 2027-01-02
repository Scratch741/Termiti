package com.example.termiti

/**
 * Předdefinované balíčky: nabídka v DeckBuilderu (GameViewModel.presetTemplates)
 * a soupeř v režimu vlastního balíčku (GameViewModel.presetDeck = náhodný z nich).
 *
 * Samostatně mimo GameViewModel, aby je mohla číst i simulace s herním enginem
 * v src/test (EngineSimulation) – GameViewModel potřebuje Application.
 */
val PRESET_DECKS: List<Pair<String, Map<String, Int>>> = listOf(

    "Útočník" to mapOf(
        "166" to 1,   // Kostlivec
        "020" to 1,   // Beranidlo
        "022" to 2,   // Přímý zásah
        "053" to 1,   // Plamenomet
        "056" to 1,   // Nájezdník
        "098" to 2,   // Hod cihlou
        "109" to 2,   // Rekrut
        "024" to 2,   // Berserk
        "104" to 2,   // Válečný trénink
        "023" to 2,   // Dvojitý úder
        "054" to 2,   // Válečný pochod
        "079" to 1,   // Obléhání
        "188" to 1,   // Lovec duší
        "078" to 1,   // Upíří drak
        "051" to 1,   // Drak
        "052" to 1,   // Démon
        "C28" to 1,   // Chaotická trofej
        "015" to 2,   // Výcvikový tábor
        "038" to 2,   // Vojenský rozkaz
        "069" to 1,   // Dvojitý agent
        "099" to 1,   // Temný přenos
    ),

    "Útočník2" to mapOf(
        "100" to 2,
        "104" to 2,
        "143" to 1,
        "136" to 2,
        "037" to 2,
        "078" to 1,
        "051" to 1,
        "022" to 2,
        "076" to 2,
        "046" to 2,
        "098" to 2,
        "056" to 2,
        "026" to 2,
        "024" to 2,
        "052" to 1,
        "059" to 2,
        "087" to 2,
    ),

    "Mágik" to mapOf(
        "037" to 2,
        "003" to 2,
        "076" to 2,
        "132" to 2,
        "026" to 2,
        "025" to 2,
        "022" to 2,
        "024" to 2,
        "104" to 2,
        "100" to 2,
        "143" to 1,
        "078" to 1,
        "051" to 1,
        "052" to 1,
        "084" to 3,
        "087" to 2,
        "139" to 1,
    ),

    "Obránce" to mapOf(
        "037" to 1,   // Rychlá magie
        "039" to 1,   // Stavební boom
        "042" to 2,   // Velký kamenolom
        "129" to 1,   // Příprava
        "061" to 2,   // Tunely
        "092" to 2,   // Strategická výstavba
        "095" to 3,   // Obchod s kamenem
        "D05" to 2,   // Stavební plány
        "172" to 1,   // Kamenická huť
        "084" to 2,   // Velká oprava
        "089" to 2,   // Architekt
        "122" to 2,   // Stavební posila
        "086" to 2,   // Zednická rota
        "087" to 2,   // Pevnost
        "139" to 1,   // Pohlcení hradeb
        "149" to 1,   // Katedrála
        "060" to 1,   // Chrám
        "096" to 1,   // Nedobytná pevnost
        "097" to 1,   // Obnova království
    ),

    "Sabotér" to mapOf(
        "116" to 1,
        "139" to 1,
        "037" to 2,
        "074" to 2,
        "026" to 2,
        "087" to 2,
        "084" to 2,
        "022" to 2,
        "071" to 1,
        "C31" to 2,
        "069" to 1,
        "016" to 1,
        "C29" to 2,
        "086" to 2,
        "C19" to 2,
        "C44" to 2,
        "C35" to 1,
        "046" to 2,
    ),

    "Chaos" to mapOf(
        "046" to 1,   // Goblin
        "100" to 2,   // Krvavý úder
        "C22" to 2,   // Chaos manufaktura
        "C35" to 1,   // Chaotická přeměna
        "114" to 2,   // Chaotický mudrc
        "C44" to 2,   // Daň z chaosu
        "C51" to 1,   // Propadlina
        "C05" to 2,   // Chaotický výbuch
        "C10" to 1,   // Chaotický drak
        "L01" to 1,   // Temný mág
        "037" to 2,   // Rychlá magie
        "C25" to 2,   // Nestabilní vír
        "C26" to 1,   // Krvavá oběť
        "C24" to 1,   // Temný rituál
        "C02" to 1,   // Entropie
        "C03" to 1,   // Chaotický důl
        "C29" to 2,   // Bouřlivá mysl
        "099" to 1,   // Temný přenos
        "092" to 2,   // Strategická výstavba
        "064" to 2,   // Zásobník
    ),

    // Testovací: nalezen hledáním v simulátoru (deckbuilder.html) z šablony Chaos,
    // ~95 % proti ostatním šablonám – viz wiki/log.md 2026-09-28.
    "AI Chaos" to mapOf(
        "C25" to 2,
        "011" to 1,
        "117" to 2,
        "C24" to 1,
        "C42" to 1,
        "C02" to 1,
        "C29" to 1,
        "C30" to 1,
        "100" to 2,
        "092" to 1,
        "064" to 2,
        "083" to 1,
        "063" to 2,
        "085" to 1,
        "139" to 1,
        "C22" to 1,
        "C35" to 2,
        "C44" to 2,
        "C11" to 1,
        "C08" to 1,
        "C05" to 2,
        "L01" to 1,
    ),

    // Testovací: nalezen hledáním v simulátoru (deckbuilder.html) jen z karet útoku
    // a magie (min. 18 útočných), ~70 % proti ostatním šablonám, 99 % výher zničením
    // hradu – viz wiki/log.md 2026-09-28.
    "AI Útočník" to mapOf(
        "004" to 2,
        "037" to 2,
        "C42" to 1,
        "038" to 1,
        "069" to 1,
        "043" to 2,
        "099" to 2,
        "132" to 2,
        "022" to 2,
        "098" to 2,
        "006" to 2,
        "053" to 1,
        "104" to 1,
        "136" to 1,
        "054" to 2,
        "023" to 1,
        "100" to 2,
        "021" to 1,
        "078" to 1,
        "051" to 1,
    ),
    "Iluzionista" to mapOf(
        "037" to 2,
        "111" to 1,
        "C42" to 1,
        "013" to 2,
        "003" to 2,
        "C41" to 2,
        "C31" to 2,
        "118" to 1,
        "127" to 2,
        "075" to 2,
        "099" to 2,
        "100" to 2,
        "089" to 2,
        "122" to 2,
        "087" to 2,
        "097" to 1,
        "116" to 2,
    ),

    // Nalezen hledáním nad herním enginem (EngineSimulation.deckSearch, start = Obránce):
    // bez útočných karet, výhra stavbou. Viz wiki/log.md 2026-10-06.
    "AI Obránce" to mapOf(
        "004" to 1,
        "011" to 1,
        "037" to 2,
        "014" to 1,
        "074" to 1,
        "042" to 2,
        "044" to 1,
        "075" to 1,
        "099" to 1,
        "129" to 1,
        "095" to 3,
        "005" to 1,
        "093" to 1,
        "122" to 2,
        "089" to 1,
        "086" to 2,
        "087" to 2,
        "032" to 1,
        "085" to 2,
        "139" to 1,
        "097" to 1,
        "140" to 1,
    ),

    // Balíček kolem rituálu Prastarého kolosu (140 → Probuzení → Úder)
    "Kolos" to mapOf(
        "100" to 2,
        "127" to 2,
        "139" to 1,
        "140" to 1,
        "003" to 2,
        "D05" to 2,
        "092" to 2,
        "044" to 2,
        "037" to 2,
        "095" to 2,
        "089" to 2,
        "059" to 2,
        "087" to 2,
        "022" to 2,
        "026" to 2,
        "011" to 2,
    ),

    // Nekromant (návrh hráče, 2026-12-05, úprava 2026-12-06): rozjezd magie (Magie, Rychlá magie, Velký pramen,
    // Vojenská základna, Archmág, Hvězdná observatoř), obrana (Velká oprava, Pevnost, Oltář světla, Stavební plány)
    // a dorážka Nekromantem, Kostěným drakem a Kostlivci (Vyvolání nemrtvých, Kostlivý vojevůdce, Lich).
    // Simulace (round robin, 400 her/dvojici, 2026-12-06): 56,5 % (předchozí verze 48,9 %, vzájemně 53,9 %);
    // výhry z 49 % Nekromant, 28 % Kostěný drak, 12 % Kostlivec.
    "Nekromant" to mapOf(
        "004" to 2,   // Magie
        "037" to 2,   // Rychlá magie
        "162" to 2,   // Hvězdná observatoř
        "167" to 1,   // Vyvolání nemrtvých
        "016" to 2,   // Velký pramen
        "076" to 2,   // Vojenská základna
        "175" to 1,   // Lich
        "128" to 1,   // Archmág
        "152" to 2,   // Nekromant
        "D04" to 2,   // Bojová taktika
        "048" to 2,   // Upír
        "181" to 2,   // Kostlivý vojevůdce
        "169" to 2,   // Kostěný drak
        "D05" to 2,   // Stavební plány
        "084" to 2,   // Velká oprava
        "174" to 1,   // Oltář světla
        "087" to 2,   // Pevnost
    ),

    // Aury: stavitelské aury (Strážní oheň, Cech stavitelů, Oltář světla) a Kamenická huť na kámen,
    // Věčný plamen je prodlužuje, Hvězdná observatoř dobírá; jádro stavby z AI Obránce
    // (Obchod s kamenem, Velký kamenolom, Pevnost, Královská obnova, Pohlcení hradeb).
    // Simulace (round robin, 200 her/dvojici, 2026-12-04): 70,6 % (dřívější verze 17,3 %), 96 % výher stavbou.
    "Aury" to mapOf(
        "160" to 3,   // Strážní oheň
        "157" to 2,   // Cech stavitelů
        "174" to 2,   // Oltář světla
        "172" to 2,   // Kamenická huť
        "173" to 2,   // Věčný plamen
        "162" to 1,   // Hvězdná observatoř
        "037" to 2,   // Rychlá magie
        "095" to 3,   // Obchod s kamenem
        "042" to 2,   // Velký kamenolom
        "089" to 1,   // Architekt
        "122" to 2,   // Stavební posila
        "086" to 2,   // Zednická rota
        "087" to 2,   // Pevnost
        "085" to 2,   // Královská obnova
        "139" to 1,   // Pohlcení hradeb
        "097" to 1,   // Obnova království
    ),

    // Kletby: stavební jádro z Aur (Obchod s kamenem, Velký kamenolom, Zednická rota, Pevnost, Královská obnova,
    // Pohlcení hradeb) a kletby za magii a kámen (Pijavice, Prokletí, Strážní věže, Tunely); Temný rituál dá chaos
    // na Mor, Temný kodex a Prokletou korunu. Kletby soupeře oslabí, vyhrává se stavbou.
    // Simulace (round robin 14 balíčků, 500 her/dvojici, 2026-12-06): 60,9 % (3. po AI Obránci 79,7 % a Aurách 66,7 %),
    // 81 % výher stavbou. Zkoušené varianty: na kostře AI Chaos 40 %, s Ochromením 58–59 %, se Sinisterem 55 %.
    "Kletby" to mapOf(
        "037" to 2,   // Rychlá magie
        "C24" to 2,   // Temný rituál
        "095" to 3,   // Obchod s kamenem
        "176" to 2,   // Pijavice
        "061" to 1,   // Tunely
        "107" to 2,   // Prokletí
        "089" to 1,   // Architekt
        "122" to 2,   // Stavební posila
        "C50" to 1,   // Mor
        "042" to 2,   // Velký kamenolom
        "185" to 1,   // Temný kodex
        "183" to 2,   // Strážní věže
        "086" to 2,   // Zednická rota
        "087" to 2,   // Pevnost
        "186" to 1,   // Prokletá koruna
        "085" to 2,   // Královská obnova
        "139" to 1,   // Pohlcení hradeb
        "097" to 1,   // Obnova království
    ),

    // ── Archetypy z 23. 12. 2026 (wiki/navrhy-2026-12-23.md) ──
    // Krádež hradu. Bez 2× Temný přenos −26 bodů, bez Oltářů −18; silný schválně, slouží k hledání příliš silných karet.
    "Upíři" to mapOf(
        "048" to 2,   // Upír
        "104" to 1,   // Válečný trénink
        "179" to 1,   // Krvácení
        "023" to 1,   // Dvojitý úder
        "100" to 2,   // Krvavý úder
        "C45" to 2,   // Chaotická šipka
        "C47" to 1,   // Temná trhlina
        "004" to 1,   // Magie
        "037" to 2,   // Rychlá magie
        "C24" to 2,   // Temný rituál
        "071" to 1,   // Špión
        "C41" to 1,   // Zrcadlo
        "016" to 2,   // Velký pramen
        "176" to 2,   // Pijavice
        "099" to 2,   // Temný přenos
        "128" to 1,   // Archmág
        "152" to 1,   // Nekromant
        "084" to 1,   // Velká oprava
        "087" to 1,   // Pevnost
        "174" to 2,   // Oltář světla
        "085" to 1,   // Královská obnova
    ),

    // Obrana, která trestá útoky (Prokletá brána, Neprůrazná magie), aury drží Věčný plamen.
    "Prokletá pevnost" to mapOf(
        "037" to 2,   // Rychlá magie
        "137" to 1,   // Zapomenutá poznámka
        "173" to 2,   // Věčný plamen
        "014" to 1,   // Kamenolom
        "039" to 1,   // Stavební boom
        "171" to 1,   // Svatyně
        "118" to 1,   // Magický žolík
        "016" to 2,   // Velký pramen
        "042" to 2,   // Velký kamenolom
        "156" to 1,   // Neprůrazná magie
        "099" to 1,   // Temný přenos
        "172" to 1,   // Kamenická huť
        "157" to 2,   // Cech stavitelů
        "190" to 2,   // Runový kameník
        "191" to 2,   // Prokletá brána
        "062" to 1,   // Obranná aliance
        "087" to 1,   // Pevnost
        "174" to 2,   // Oltář světla
        "085" to 1,   // Královská obnova
        "139" to 1,   // Pohlcení hradeb
        "097" to 1,   // Obnova království
        "140" to 1,   // Prastarý kolos
    ),

    // Útok + chaos: Krvavý pakt, Krvavý měsíc, Bouře chaosu.
    "Pekelný nájezd" to mapOf(
        "046" to 1,   // Goblin
        "047" to 3,   // Ogr
        "049" to 2,   // Jed
        "007" to 1,   // Silný úder
        "104" to 1,   // Válečný trénink
        "023" to 1,   // Dvojitý úder
        "079" to 2,   // Obléhání
        "021" to 1,   // Dělostřelectvo
        "051" to 1,   // Drak
        "052" to 1,   // Démon
        "C01" to 2,   // Chaotická jiskra
        "C48" to 2,   // Krvavý pakt
        "C49" to 2,   // Krvavý měsíc
        "C05" to 1,   // Chaotický výbuch
        "C06" to 2,   // Bouře chaosu
        "C25" to 1,   // Nestabilní vír
        "C28" to 1,   // Chaotická trofej
        "015" to 1,   // Výcvikový tábor
        "069" to 1,   // Dvojitý agent
        "072" to 1,   // Zbrojnice
        "C31" to 1,   // Chaotický výměník
        "076" to 1,   // Vojenská základna
    ),

    // Zahazování: Hydra, Poslední výpad a Žoldnéři se vyplatí zahodit, dorazí Kostěný drak.
    "Hydra" to mapOf(
        "001" to 1,   // Rychlý útok
        "132" to 2,   // Zoufalý žold
        "136" to 2,   // Poslední výpad
        "189" to 2,   // Praporečník
        "104" to 2,   // Válečný trénink
        "021" to 1,   // Dělostřelectvo
        "154" to 2,   // Hydra
        "145" to 2,   // Žoldnéřská skupina
        "169" to 2,   // Kostěný drak
        "012" to 1,   // Mobilizace
        "137" to 2,   // Zapomenutá poznámka
        "015" to 2,   // Výcvikový tábor
        "167" to 2,   // Vyvolání nemrtvých
        "168" to 1,   // Nemrtvá legie
        "152" to 1,   // Nekromant
        "175" to 1,   // Lich
        "150" to 2,   // Tajná zásoba
        "122" to 1,   // Stavební posila
        "190" to 1,   // Runový kameník
    ),

    // Útok + kletby.
    "Lovci duší" to mapOf(
        "196" to 3,   // Otrávený šíp
        "104" to 2,   // Válečný trénink
        "179" to 2,   // Krvácení
        "188" to 2,   // Lovec duší
        "021" to 2,   // Dělostřelectvo
        "C35" to 1,   // Chaotická přeměna
        "C50" to 2,   // Mor
        "C51" to 1,   // Propadlina
        "185" to 1,   // Temný kodex
        "184" to 1,   // Sinister
        "186" to 1,   // Prokletá koruna
        "004" to 1,   // Magie
        "C04" to 1,   // Krádež chaosu
        "C26" to 1,   // Krvavá oběť
        "C28" to 1,   // Chaotická trofej
        "C24" to 2,   // Temný rituál
        "041" to 1,   // Magické trio
        "192" to 2,   // Kniha kleteb
        "C02" to 1,   // Entropie
        "107" to 2,   // Prokletí
    ),

    // Krysy, bomby a mor v soupeřově balíčku.
    "Krysy a mor" to mapOf(
        "180" to 2,   // Krysí doupě
        "133" to 2,   // Zamořené krysy
        "201" to 1,   // Krysař
        "C36" to 2,   // Skrytá bomba
        "C44" to 2,   // Daň z chaosu
        "C50" to 2,   // Mor
        "C05" to 2,   // Chaotický výbuch
        "037" to 2,   // Rychlá magie
        "C24" to 2,   // Temný rituál
        "C03" to 1,   // Chaotický důl
        "176" to 2,   // Pijavice
        "C29" to 2,   // Bouřlivá mysl
        "095" to 2,   // Obchod s kamenem
        "084" to 2,   // Velká oprava
        "086" to 1,   // Zednická rota
        "087" to 2,   // Pevnost
        "085" to 1,   // Královská obnova
    ),

    // Útok + aury.
    "Válečné prapory" to mapOf(
        "166" to 1,   // Kostlivec
        "027" to 2,   // Válečné bubny
        "132" to 1,   // Zoufalý žold
        "144" to 1,   // Průlom
        "161" to 2,   // Kovárna
        "189" to 2,   // Praporečník
        "104" to 2,   // Válečný trénink
        "158" to 2,   // Polní tábor
        "054" to 2,   // Válečný pochod
        "187" to 2,   // Válečný kněz
        "169" to 2,   // Kostěný drak
        "051" to 1,   // Drak
        "037" to 2,   // Rychlá magie
        "153" to 1,   // Kámen mudrců
        "173" to 1,   // Věčný plamen
        "043" to 1,   // Výcvikové centrum
        "168" to 2,   // Nemrtvá legie
        "076" to 1,   // Vojenská základna
        "175" to 1,   // Lich
        "099" to 1,   // Temný přenos
    ),

    // Každá karta jen jednou: Živá hradba a Velké zemětřesení obětují vlastní hradby, Poslední svého rodu je i s hradem vrátí.
    "Poslední z rodu" to mapOf(
        "104" to 1,   // Válečný trénink
        "188" to 1,   // Lovec duší
        "079" to 1,   // Obléhání
        "023" to 1,   // Dvojitý úder
        "021" to 1,   // Dělostřelectvo
        "143" to 1,   // Velké zemětřesení
        "169" to 1,   // Kostěný drak
        "078" to 1,   // Upíří drak
        "051" to 1,   // Drak
        "052" to 1,   // Démon
        "037" to 1,   // Rychlá magie
        "111" to 1,   // Intuice
        "C41" to 1,   // Zrcadlo
        "118" to 1,   // Magický žolík
        "176" to 1,   // Pijavice
        "016" to 1,   // Velký pramen
        "076" to 1,   // Vojenská základna
        "044" to 1,   // Trifekta dolů
        "075" to 1,   // Rozmach těžby
        "099" to 1,   // Temný přenos
        "112" to 1,   // Stavitel
        "089" to 1,   // Architekt
        "063" to 1,   // Věž strážní
        "174" to 1,   // Oltář světla
        "032" to 1,   // Citadela
        "087" to 1,   // Pevnost
        "151" to 1,   // Živá hradba
        "085" to 1,   // Královská obnova
        "200" to 1,   // Poslední svého rodu
        "060" to 1,   // Chrám
    ),
)

/** Dřív uložené názvy ze šablon měly na začátku emoji („⚔️ Útočník"); vlastní názvy nechá být. */
internal fun withoutPresetEmoji(name: String): String =
    name.dropWhile { !it.isLetterOrDigit() }.takeIf { t -> PRESET_DECKS.any { it.first == t } } ?: name
