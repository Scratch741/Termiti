package com.example.termiti

/**
 * Předdefinované balíčky: nabídka v DeckBuilderu (GameViewModel.presetTemplates)
 * a soupeř v režimu vlastního balíčku (GameViewModel.presetDeck = náhodný z nich).
 *
 * Samostatně mimo GameViewModel, aby je mohla číst i simulace s herním enginem
 * v src/test (EngineSimulation) – GameViewModel potřebuje Application.
 */
val PRESET_DECKS: List<Pair<String, Map<String, Int>>> = listOf(

    "⚔️ Útočník" to mapOf(
        "104" to 2,
        "109" to 2,
        "098" to 2,
        "046" to 2,
        "056" to 2,
        "026" to 2,
        "024" to 2,
        "022" to 2,
        "023" to 2,
        "054" to 2,
        "015" to 2,
        "038" to 2,
        "078" to 1,
        "052" to 1,
        "051" to 1,
        "053" to 2,
        "020" to 1,
    ),

    "⚔️ Útočník2" to mapOf(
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

    "🔮 Mágik" to mapOf(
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

    "🏰 Obránce" to mapOf(
        "122" to 2,
        "129" to 2,
        "139" to 1,
        "D05" to 2,
        "092" to 2,
        "096" to 1,
        "095" to 3,
        "061" to 2,
        "089" to 2,
        "059" to 2,
        "084" to 2,
        "086" to 2,
        "087" to 2,
        "090" to 2,
        "097" to 1,
        "042" to 2,
    ),

    "🕵️ Sabotér" to mapOf(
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

    "🌀 Chaos" to mapOf(
        "100" to 2,
        "114" to 2,
        "116" to 1,
        "092" to 2,
        "C24" to 2,
        "C25" to 2,
        "037" to 2,
        "C03" to 1,
        "C02" to 2,
        "C29" to 2,
        "046" to 1,
        "064" to 2,
        "C22" to 2,
        "C05" to 2,
        "C10" to 1,
        "C35" to 2,
        "C44" to 2,
    ),

    // Testovací: nalezen hledáním v simulátoru (deckbuilder.html) z šablony Chaos,
    // ~95 % proti ostatním šablonám – viz wiki/log.md 2026-09-28.
    "🌀 AI Chaos" to mapOf(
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
    "⚔️ AI Útočník" to mapOf(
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
    "🪞 Iluzionista" to mapOf(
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
    "🏰 AI Obránce" to mapOf(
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
    "🗿 Kolos" to mapOf(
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
    "💀 Nekromant" to mapOf(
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
    "✨ Aury" to mapOf(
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
    "🕯️ Kletby" to mapOf(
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
)
