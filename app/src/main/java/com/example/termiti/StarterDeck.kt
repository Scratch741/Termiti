package com.example.termiti

/** Balíček „Začátečník“, který dostane nový hráč. Kampaň je do konce Dominoru laděná proti němu (wiki/systems/campaign.md). */
internal val STARTER_DECK = mapOf(
    "132" to 2,  // Zoufalý žold
    "065" to 1,  // Zloděj
    "003" to 2,  // Ohnivá koule
    "013" to 1,  // Magický pramen
    "038" to 2,  // Vojenský rozkaz
    "015" to 2,  // Výcvikový tábor
    "D04" to 2,  // Bojová taktika
    "001" to 2,  // Rychlý útok
    "196" to 2,  // Otrávený šíp
    "056" to 2,  // Nájezdník
    "047" to 2,  // Ogr
    "109" to 2,  // Rekrut
    "007" to 3,  // Silný úder
    "010" to 1,  // Palisáda
    "002" to 1,  // Kamenná zeď
    "059" to 1,  // Pevnostní hrad
    "160" to 2   // Strážní oheň
)

private val THREE_PALISADES = STARTER_DECK - "002" - "059" + ("010" to 3)
private val WITHOUT_RECRUIT = THREE_PALISADES - "109" + mapOf("047" to 3, "013" to 2)
/** Starší složení – kdo si ho neupravil, dostane [STARTER_DECK]. */
internal val OLD_STARTER_DECKS = setOf(THREE_PALISADES, WITHOUT_RECRUIT, WITHOUT_RECRUIT - "132" + ("012" to 2), mapOf(
    "012" to 2, "065" to 1, "003" to 2, "D01" to 2, "013" to 2, "038" to 2, "015" to 2,
    "D04" to 3, "001" to 3, "056" to 2, "047" to 3, "007" to 3, "010" to 3
))
