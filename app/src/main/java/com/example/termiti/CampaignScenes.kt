package com.example.termiti

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

// ============================================================
// CampaignScenes.kt
// Komiksové scénky soupeřů kampaně (1–3 obrazy před bojem nebo po výhře) a mezihry příběhu.
// Texty: assets/lang – campaignOpponents.<id>.scene a campaignInterludes.<klíč>.{title, scene}.
// Obrazy vyrábí tools/kampan_obrazky.py ze zadání v tools/art_batches/scenky.json a kampan_sceny.json.
// ============================================================

/** Scénka soupeře: [art] = 2–3 obrazy před bojem, [end] = obrazy po výhře (texty až za povstáním). */
internal class CampaignScene(val art: List<Int>, val end: List<Int> = emptyList())

internal val CAMPAIGN_SCENES: Map<String, CampaignScene> = mapOf(
    "gob_scout" to CampaignScene(listOf(R.drawable.sc_u_gob_scout_1, R.drawable.sc_u_gob_scout_2)),
    "gob_looter" to CampaignScene(listOf(R.drawable.sc_u_gob_looter_1, R.drawable.sc_u_gob_looter_2)),
    "gob_bash" to CampaignScene(listOf(R.drawable.sc_bash_1, R.drawable.sc_bash_2)),
    "gob_guard" to CampaignScene(listOf(R.drawable.sc_domobrana_1, R.drawable.sc_domobrana_nedam)),
    "gob_king" to CampaignScene(listOf(R.drawable.sc_kral_1, R.drawable.sc_kral_misa_zlato), end = listOf(R.drawable.sc_kral_misa_konec)),
    "gob_priest" to CampaignScene(listOf(R.drawable.sc_knez_misa_1, R.drawable.sc_knez_misa_2)),
    "swp_imp" to CampaignScene(listOf(R.drawable.sc_imp_1, R.drawable.sc_u_swp_imp_2)),
    "swp_necromancer" to CampaignScene(listOf(R.drawable.sc_nekromancer_1, R.drawable.sc_nekromancer_2, R.drawable.sc_nekromancer_facepalm)),
    "swp_damien" to CampaignScene(listOf(R.drawable.sc_damien_1, R.drawable.sc_damien_premena)),
    "swp_nightmare" to CampaignScene(listOf(R.drawable.sc_nightmare_1, R.drawable.sc_u_swp_nightmare_2)),
    "swp_kukudrap" to CampaignScene(listOf(R.drawable.sc_kukudrap_1, R.drawable.sc_u_swp_kukudrap_2)),
    "swp_hrdlorez" to CampaignScene(listOf(R.drawable.sc_hrdlorez_1, R.drawable.sc_hrdlorez_2)),
    "swp_zombieking" to CampaignScene(listOf(R.drawable.sc_zombie_kral_1, R.drawable.sc_zombie_kral_2)),
    "mra_guardian" to CampaignScene(listOf(R.drawable.sc_u_mra_guardian_1, R.drawable.sc_u_mra_guardian_2), end = listOf(R.drawable.sc_mra_orb)),
    "mra_duo" to CampaignScene(listOf(R.drawable.sc_u_mra_duo_1, R.drawable.sc_u_mra_duo_2)),
    "mra_lich" to CampaignScene(listOf(R.drawable.sc_u_mra_lich_1, R.drawable.sc_u_mra_lich_2)),
    "mra_occultist" to CampaignScene(listOf(R.drawable.sc_mra_okultistka_1, R.drawable.sc_okultistka_cedulky)),
    "mra_demon" to CampaignScene(listOf(R.drawable.sc_u_mra_demon_1, R.drawable.sc_u_mra_demon_2, R.drawable.sc_u_mra_demon_3)),
    "dwf_obsidian" to CampaignScene(listOf(R.drawable.sc_u_dwf_obsidian_1, R.drawable.sc_u_dwf_obsidian_2)),
    "dwf_orcs" to CampaignScene(listOf(R.drawable.sc_vudce_orku_1, R.drawable.sc_vudce_orku_2)),
    "dwf_lycosa" to CampaignScene(listOf(R.drawable.sc_lycosa_1, R.drawable.sc_lycosa_2)),
    "dwf_ironclad" to CampaignScene(listOf(R.drawable.sc_u_dwf_ironclad_1, R.drawable.sc_u_dwf_ironclad_2)),
    "dwf_hooded" to CampaignScene(listOf(R.drawable.sc_v_kapi_1, R.drawable.sc_u_dwf_hooded_2, R.drawable.sc_u_dwf_hooded_3)),
    "dra_werewolf" to CampaignScene(listOf(R.drawable.sc_draunn_stopy, R.drawable.sc_u_dra_werewolf_2)),
    "dra_tainted" to CampaignScene(listOf(R.drawable.sc_u_dra_tainted_1, R.drawable.sc_u_dra_tainted_2)),
    "dra_hellscream" to CampaignScene(listOf(R.drawable.sc_hellscream_1, R.drawable.sc_u_dra_hellscream_2)),
    "dra_demor" to CampaignScene(listOf(R.drawable.sc_demor_1, R.drawable.sc_u_dra_demor_2, R.drawable.sc_u_dra_demor_3)),
    "exa_banshee" to CampaignScene(listOf(R.drawable.sc_u_exa_banshee_1, R.drawable.sc_u_exa_banshee_2)),
    "exa_doomguard" to CampaignScene(listOf(R.drawable.sc_u_exa_doomguard_1, R.drawable.sc_u_exa_doomguard_2)),
    "exa_azazel" to CampaignScene(listOf(R.drawable.sc_u_exa_azazel_1, R.drawable.sc_u_exa_azazel_2)),
    "exa_summoner" to CampaignScene(listOf(R.drawable.sc_u_exa_summoner_1, R.drawable.sc_u_exa_summoner_2, R.drawable.sc_u_exa_summoner_3)),
    "cit_apprentice" to CampaignScene(listOf(R.drawable.sc_ucen_1, R.drawable.sc_ucen_2, R.drawable.sc_ucen_3), end = listOf(R.drawable.sc_ucen_4)),
    "cit_spectral" to CampaignScene(listOf(R.drawable.sc_spektral_1, R.drawable.sc_spektral_2, R.drawable.sc_spektral_3), end = listOf(R.drawable.sc_spektral_4)),
    "cit_deathbringer" to CampaignScene(listOf(R.drawable.sc_smrtonos_1, R.drawable.sc_u_cit_deathbringer_2)),
    "cit_guardian" to CampaignScene(listOf(R.drawable.sc_strazce_1, R.drawable.sc_strazce_2), end = listOf(R.drawable.sc_strazce_3)),
    "cit_shadow" to CampaignScene(listOf(R.drawable.sc_stin_zla_1, R.drawable.sc_stin_zla_2, R.drawable.sc_stin_zla_3)),
    "cit_efreet" to CampaignScene(listOf(R.drawable.sc_u_cit_efreet_1, R.drawable.sc_u_cit_efreet_2), end = listOf(R.drawable.sc_efrit_1)),
    "cit_phantom" to CampaignScene(listOf(R.drawable.sc_prizrak_1, R.drawable.sc_u_cit_phantom_2)),
    "cit_lord" to CampaignScene(listOf(R.drawable.sc_u_cit_lord_1, R.drawable.sc_u_cit_lord_2, R.drawable.sc_u_cit_lord_3)),
    "kom_silvos" to CampaignScene(listOf(R.drawable.sc_kocour_1, R.drawable.sc_u_kom_silvos_2)),
    "kom_yavimaya" to CampaignScene(listOf(R.drawable.sc_u_kom_yavimaya_1, R.drawable.sc_u_kom_yavimaya_2)),
    "kom_viper" to CampaignScene(listOf(R.drawable.sc_viper_1, R.drawable.sc_u_kom_viper_2)),
    "kom_orochi" to CampaignScene(listOf(R.drawable.sc_u_kom_orochi_1, R.drawable.sc_u_kom_orochi_2)),
    "kom_seth" to CampaignScene(listOf(R.drawable.sc_u_kom_seth_1, R.drawable.sc_u_kom_seth_2, R.drawable.sc_u_kom_seth_3)),
    "drg_infernal" to CampaignScene(listOf(R.drawable.sc_u_drg_infernal_1, R.drawable.sc_u_drg_infernal_2)),
    "drg_soulreaper" to CampaignScene(listOf(R.drawable.sc_soulreaper_1, R.drawable.sc_soulreaper_2)),
    "drg_abaddon" to CampaignScene(listOf(R.drawable.sc_u_drg_abaddon_1, R.drawable.sc_abaddon_lebka), end = listOf(R.drawable.sc_abaddon_1, R.drawable.sc_abaddon_2)),
    "drg_laciel" to CampaignScene(listOf(R.drawable.sc_u_drg_laciel_1, R.drawable.sc_u_drg_laciel_2), end = listOf(R.drawable.sc_laciel_konec)),
    "drg_baal" to CampaignScene(listOf(R.drawable.sc_baal_1, R.drawable.sc_baal_2)),
    "drg_flamewaker" to CampaignScene(listOf(R.drawable.sc_u_drg_flamewaker_1, R.drawable.sc_u_drg_flamewaker_2, R.drawable.sc_u_drg_flamewaker_3)),
    "geh_plaguemaster" to CampaignScene(listOf(R.drawable.sc_u_geh_plaguemaster_1, R.drawable.sc_u_geh_plaguemaster_2), end = listOf(R.drawable.sc_plaguemaster_1)),
    "geh_hollow" to CampaignScene(listOf(R.drawable.sc_hollow_1, R.drawable.sc_hollow_2)),
    "geh_corpsemaker" to CampaignScene(listOf(R.drawable.sc_corpsemaker_1, R.drawable.sc_u_geh_corpsemaker_2)),
    "geh_eternal" to CampaignScene(listOf(R.drawable.sc_u_geh_eternal_1, R.drawable.sc_u_geh_eternal_2)),
    "geh_deathhand" to CampaignScene(listOf(R.drawable.sc_u_geh_deathhand_1, R.drawable.sc_u_geh_deathhand_2), end = listOf(R.drawable.sc_deathhand_1)),
    "geh_blackhand" to CampaignScene(listOf(R.drawable.sc_u_geh_blackhand_1, R.drawable.sc_u_geh_blackhand_2), end = listOf(R.drawable.sc_blackhand_1)),
    "geh_sinister" to CampaignScene(listOf(R.drawable.sc_u_geh_sinister_1, R.drawable.sc_sinister_orb, R.drawable.sc_u_geh_sinister_3)),
    "kan_shooter" to CampaignScene(listOf(R.drawable.sc_u_kan_shooter_1, R.drawable.sc_u_kan_shooter_2)),
    "kan_monster" to CampaignScene(listOf(R.drawable.sc_kan_netvor_spi, R.drawable.sc_u_kan_monster_2)),
    "kan_occultist" to CampaignScene(listOf(R.drawable.sc_okultistka_1, R.drawable.sc_okultistka_2)),
    "kan_servant" to CampaignScene(listOf(R.drawable.sc_u_kan_servant_1, R.drawable.sc_u_kan_servant_2)),
    "kan_rotter" to CampaignScene(listOf(R.drawable.sc_kan_cistic, R.drawable.sc_u_kan_rotter_1, R.drawable.sc_u_kan_rotter_2)),
    "kan_sabatha" to CampaignScene(listOf(R.drawable.sc_kan_sabatha_1, R.drawable.sc_u_kan_sabatha_2)),
    "kan_astaroth" to CampaignScene(listOf(R.drawable.sc_kan_astaroth_1, R.drawable.sc_kan_astaroth_2)),
    "kan_shadowsoul" to CampaignScene(listOf(R.drawable.sc_shadowsoul_1, R.drawable.sc_shadowsoul_2)),
    "kan_kasadya" to CampaignScene(listOf(R.drawable.sc_kasadya_1, R.drawable.sc_u_kan_kasadya_2)),
    "sin_damned" to CampaignScene(listOf(R.drawable.sc_u_sin_damned_1, R.drawable.sc_u_sin_damned_2)),
    "sin_nybras" to CampaignScene(listOf(R.drawable.sc_u_sin_nybras_1, R.drawable.sc_u_sin_nybras_2)),
    "sin_agares" to CampaignScene(listOf(R.drawable.sc_sin_agares_1, R.drawable.sc_agares_clovek)),
    "sin_zagan" to CampaignScene(listOf(R.drawable.sc_u_sin_zagan_1, R.drawable.sc_u_sin_zagan_2)),
    "sin_barbas" to CampaignScene(listOf(R.drawable.sc_u_sin_barbas_1, R.drawable.sc_u_sin_barbas_2)),
    "sin_dagon" to CampaignScene(listOf(R.drawable.sc_u_sin_dagon_1, R.drawable.sc_u_sin_dagon_2)),
    "sin_sitri" to CampaignScene(listOf(R.drawable.sc_sin_sitri_1, R.drawable.sc_u_sin_sitri_2)),
    "sin_rahovarth" to CampaignScene(listOf(R.drawable.sc_u_sin_rahovarth_1, R.drawable.sc_u_sin_rahovarth_2, R.drawable.sc_u_sin_rahovarth_3), end = listOf(R.drawable.sc_rahovarth_praskliny, R.drawable.sc_rahovarth_2, R.drawable.sc_rahovarth_3)),
    "vyz_shadowbeast" to CampaignScene(listOf(R.drawable.mezihra_portal, R.drawable.sc_shadowbeast_0, R.drawable.sc_shadowbeast_1), end = listOf(R.drawable.sc_shadowbeast_3))
)

/** Povstání bosse uprostřed boje ([CampaignOpponent.phase2]): obraz a portrét druhé fáze. Text = řádek scénky soupeře hned za obrazy před bojem. */
internal class BossRise(@param:DrawableRes val art: Int, val portrait: String)

internal val BOSS_RISES: Map<String, BossRise> = mapOf(
    "kan_kasadya" to BossRise(R.drawable.sc_kasadya_zvednuti, "kasadya_promenena"),
    "vyz_shadowbeast" to BossRise(R.drawable.sc_shadowbeast_2, "shadowbeast_zurivy")
)

/** Který řádek scénky patří k povstání: hned za obrazy před bojem. */
internal fun riseTextIndex(id: String): Int = CAMPAIGN_SCENES[id]?.art?.size ?: 0

/** Obraz povstání přes bojiště; bitva zatím čeká ([GameViewModel.bossRise]). */
@Composable
internal fun BossRiseScreen(opponent: CampaignOpponent, onDone: () -> Unit) {
    val rise = BOSS_RISES[opponent.id]
    if (rise == null) { androidx.compose.runtime.LaunchedEffect(Unit) { onDone() }; return }
    CampaignStoryScreen(null, listOf(scenePage(rise.art, LanguageManager.campaignStory(opponent.id)?.scene?.getOrNull(riseTextIndex(opponent.id)).orEmpty())), comic = true, onDone = onDone)
}

/** Mezihra: přehraje se po první výhře nad soupeřem [after], pak je v „Příběhu“. */
internal class Interlude(val id: String, val after: String, val art: List<Int>)

internal val CAMPAIGN_INTERLUDES: List<Interlude> = listOf(
    Interlude("misa",   "gob_king",       listOf(R.drawable.mezihra_misa, R.drawable.uvod_thodos_bash)),
    Interlude("denik",  "gob_bash",       listOf(R.drawable.mezihra_denik, R.drawable.mezihra_emerald_dlan)),
    Interlude("studna", "gob_priest",     listOf(R.drawable.mezihra_kapitan_kamen, R.drawable.mezihra_odplouva)),
    Interlude("draga",  "swp_zombieking", listOf(R.drawable.mezihra_draga, R.drawable.mezihra_draga_2, R.drawable.mezihra_druidi_dlan)),
    Interlude("dopis",  "mra_occultist",  listOf(R.drawable.mezihra_dopis)),
    Interlude("ymir",   "mra_demon",      listOf(R.drawable.mezihra_ymir)),
    Interlude("stiny",  "dwf_lycosa",     listOf(R.drawable.mezihra_stiny)),
    Interlude("prorok", "dwf_ironclad",   listOf(R.drawable.mezihra_prorok, R.drawable.mezihra_cela_krik, R.drawable.mezihra_zona)),
    Interlude("portal", "dwf_hooded",     listOf(R.drawable.mezihra_vzpominka)),
    Interlude("erwin",  "dwf_hooded",     listOf(R.drawable.mezihra_erwin, R.drawable.mezihra_erwin_dopis)),
    Interlude("otisk",  "dra_tainted",    listOf(R.drawable.sc_pecet_otisk)),
    Interlude("bratr",  "exa_summoner",   listOf(R.drawable.mezihra_bratr, R.drawable.mezihra_cela_krik)),
    Interlude("sesit",  "cit_shadow",     listOf(R.drawable.mezihra_sesit_lavice, R.drawable.mezihra_sesit_pismo)),
    Interlude("chlapci", "kom_seth",      listOf(R.drawable.mezihra_klece)),
    Interlude("prosba", "drg_flamewaker", listOf(R.drawable.mezihra_prosba, R.drawable.mezihra_prosba_orb)),
    Interlude("hlas",   "geh_sinister",   listOf(R.drawable.mezihra_pecet, R.drawable.mezihra_hlas, R.drawable.mezihra_pecet, R.drawable.mezihra_hlas)),
    Interlude("tarkan", "kan_rotter",     listOf(R.drawable.sc_kan_cistic_otisk, R.drawable.mezihra_navrat, R.drawable.mezihra_tarkan_talir, R.drawable.mezihra_tarkan_1)),
    Interlude("darox",  "kan_shadowsoul", listOf(R.drawable.mezihra_darox)),
    Interlude("peklo",  "kan_kasadya",    listOf(R.drawable.mezihra_prorok_cesta, R.drawable.mezihra_mitgard_laciel, R.drawable.mezihra_peklo)),
    Interlude("windfall", "kan_kasadya",  listOf(R.drawable.mezihra_windfall)),
    Interlude("zrada",  "sin_sitri",      listOf(R.drawable.mezihra_zrada, R.drawable.mezihra_zrada_2, R.drawable.mezihra_zrada_3))
)

/** Úvod lokace: přehraje se při prvním vstupu, pak je pod tlačítkem Příběh v lokaci i na mapě. Klíč = id lokace, texty jako u meziher. */
internal val LOCATION_INTROS: Map<String, Interlude> = mapOf(
    "loc_goblins" to Interlude("uvod_thodos", "", listOf(R.drawable.uvod_thodos_1, R.drawable.uvod_thodos_goblini, R.drawable.uvod_thodos_sit, R.drawable.mezihra_hospoda_1, R.drawable.pribeh_znameni, R.drawable.uvod_thodos_4, R.drawable.uvod_thodos_prace)),
    "loc_swamp" to Interlude("uvod_les", "", listOf(R.drawable.uvod_les_1, R.drawable.uvod_les_2)),
    "loc_pustina" to Interlude("uvod_pustina", "", listOf(R.drawable.uvod_pustina_1, R.drawable.uvod_pustina_2)),
    "loc_dwarves" to Interlude("uvod_dominor", "", listOf(R.drawable.sc_hornik_1, R.drawable.sc_hornik_2)),
    "loc_draunn" to Interlude("draunn", "", listOf(R.drawable.mezihra_draunn_sadar, R.drawable.uvod_draunn_2)),
    "loc_exatram" to Interlude("elmor", "", listOf(R.drawable.mezihra_elmor, R.drawable.mezihra_tarkan_2, R.drawable.mezihra_tarkan_dlan, R.drawable.mezihra_tarkan_hodiny)),
    "loc_citadel" to Interlude("uvod_drakhar", "", listOf(R.drawable.uvod_drakhar_1, R.drawable.uvod_drakhar_2)),
    "loc_komnaty" to Interlude("uvod_komnaty", "", listOf(R.drawable.uvod_komnaty_1, R.drawable.uvod_komnaty_2)),
    "loc_dragon" to Interlude("uvod_gehenna", "", listOf(R.drawable.uvod_gehenna_1, R.drawable.mezihra_ohen, R.drawable.uvod_gehenna_2)),
    "loc_gehenna" to Interlude("brana", "", listOf(R.drawable.mezihra_brana_stavba, R.drawable.mezihra_brana_lava)),
    "loc_kerning" to Interlude("kanaly", "", listOf(R.drawable.mezihra_tabor_oslava, R.drawable.mezihra_kanaly)),
    "loc_sin" to Interlude("oko", "", listOf(R.drawable.mezihra_oko, R.drawable.mezihra_vrata))
)

/** Kapitoly příběhu, které už hráč v lokaci zažil: její úvod a mezihry po poražených soupeřích. */
internal fun storyChapters(location: CampaignLocation): List<Interlude> = listOfNotNull(LOCATION_INTROS[location.id]) +
    CAMPAIGN_INTERLUDES.filter { i -> location.opponents.any { it.id == i.after } && (CampaignManager.isDefeated(i.after) || CampaignManager.allUnlocked) }

/** Přehraje [chapters] jednu po druhé; Zpět přehrávání ukončí. */
@Composable
internal fun StoryReplay(chapters: List<Pair<String, List<StoryPage>>>, onDone: () -> Unit) {
    var i by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.key(i) {
        CampaignStoryScreen(chapters[i].first, chapters[i].second, onClose = onDone) { if (i < chapters.lastIndex) i++ else onDone() }
    }
}

internal fun Interlude.title(): String = LanguageManager.campaignInterlude(id)?.title.orEmpty()
/** Text obrazu rozdělený „||“ pokračuje na další stránce se stejným obrazem. */
internal fun Interlude.pages(): List<StoryPage> {
    val t = LanguageManager.campaignInterlude(id)?.scene.orEmpty()
    return art.flatMapIndexed { i, a -> StoryPage(a, t.getOrElse(i) { "" }, top = a !in ART_LOW, textTop = a in TEXT_TOP).split() }
}

/** Mezihry s hlavní věcí dole a prázdným nebem nebo stropem nahoře: text patří nahoru. U ostatních jsou nahoře obličeje. */
private val TEXT_TOP = setOf(
    R.drawable.uvod_thodos_1, R.drawable.uvod_thodos_goblini, R.drawable.uvod_thodos_sit, R.drawable.uvod_thodos_prace, R.drawable.mezihra_emerald_dlan, R.drawable.mezihra_odplouva,
    R.drawable.uvod_les_1, R.drawable.mezihra_dopis, R.drawable.uvod_draunn_2, R.drawable.mezihra_elmor, R.drawable.mezihra_bratr, R.drawable.uvod_drakhar_1, R.drawable.uvod_drakhar_2,
    R.drawable.uvod_komnaty_1, R.drawable.mezihra_tabor_oslava, R.drawable.mezihra_kanaly, R.drawable.mezihra_mitgard_laciel, R.drawable.mezihra_windfall, R.drawable.mezihra_navrat,
    R.drawable.mezihra_sesit_lavice, R.drawable.mezihra_sesit_pismo, R.drawable.mezihra_draga, R.drawable.mezihra_draga_2
)
/** Obrazy s důležitou věcí u spodního okraje: neořezávat jen zdola. */
private val ART_LOW = setOf(R.drawable.pribeh_znameni, R.drawable.uvod_thodos_4, R.drawable.mezihra_navrat, R.drawable.uvod_thodos_goblini, R.drawable.uvod_thodos_sit, R.drawable.sc_rahovarth_3, R.drawable.sc_abaddon_2, R.drawable.sc_shadowbeast_2)
/** Scénky s důležitou věcí nahoře (nápis DIE KID, deník nad hlavou): text zůstává dole. */
private val SCENE_TEXT_LOW = setOf(R.drawable.sc_u_dra_werewolf_2, R.drawable.sc_zombie_kral_1, R.drawable.sc_zombie_kral_2, R.drawable.sc_domobrana_1, R.drawable.sc_domobrana_nedam)

/** Stránka scénky: jedna věta nahoře, obraz oříznutý hlavně zdola, ať věta nesedí postavám na hlavách. */
internal fun scenePage(@DrawableRes art: Int, text: String) = StoryPage(art, text, top = art !in ART_LOW, textTop = art !in SCENE_TEXT_LOW)

/** Scénka přes celou obrazovku: obrazy se rychle prolnou ve stejném záběru, takže změna působí jako pohyb. */
@Composable
internal fun CampaignSceneScreen(opponent: CampaignOpponent, scene: CampaignScene, end: Boolean = false, onDone: () -> Unit) {
    val t = LanguageManager.campaignStory(opponent.id)?.scene.orEmpty()
    val skip = if (end) scene.art.size + (if (opponent.id in BOSS_RISES) 1 else 0) else 0
    CampaignStoryScreen(null, (if (end) scene.end else scene.art).mapIndexed { i, a -> scenePage(a, t.getOrElse(skip + i) { "" }) }, comic = true, onDone = onDone)
}

/** Portréty nepřátel nové kampaně: jméno obrázku → drawable. */
internal object CampaignArt {
    val MAP: Map<String, Int> = mapOf(
        "kasadya_promenena" to R.drawable.kasadya_promenena,
        "vyzva_shadowbeast" to R.drawable.vyzva_shadowbeast,
        "shadowbeast_zurivy" to R.drawable.shadowbeast_zurivy,
        "les_zombie_kral" to R.drawable.les_zombie_kral,
        "mraz_strazce" to R.drawable.mraz_strazce,
        "mraz_dvojice" to R.drawable.mraz_dvojice,
        "mraz_lich" to R.drawable.mraz_lich,
        "mraz_okultistka" to R.drawable.mraz_okultistka,
        "mraz_demon" to R.drawable.mraz_demon,
        "dominor_obsidian" to R.drawable.dominor_obsidian,
        "dominor_lycosa" to R.drawable.dominor_lycosa,
        "komnaty_silvos" to R.drawable.komnaty_silvos,
        "komnaty_yavimaya" to R.drawable.komnaty_yavimaya,
        "komnaty_viper" to R.drawable.komnaty_viper,
        "komnaty_orochi" to R.drawable.komnaty_orochi,
        "komnaty_seth" to R.drawable.komnaty_seth,
        "rahovarth_kral" to R.drawable.rahovarth_kral,
        "temny_hlas" to R.drawable.temny_hlas,
        "thodos_bash" to R.drawable.thodos_bash,
        "les_imp" to R.drawable.les_imp,
        "les_damien" to R.drawable.les_damien,
        "dominor_vudce_orku" to R.drawable.dominor_vudce_orku,
        "handoo_nightmare" to R.drawable.handoo_nightmare,
        "draunn_vlkodlak" to R.drawable.draunn_vlkodlak,
        "draunn_zkazeny" to R.drawable.draunn_zkazeny,
        "draunn_hellscream" to R.drawable.draunn_hellscream,
        "draunn_demor" to R.drawable.draunn_demor,
        "dominor_ocelak" to R.drawable.dominor_ocelak,
        "pribeh_postava_kapi" to R.drawable.pribeh_postava_kapi,
        "drakhar_ucen" to R.drawable.drakhar_ucen,
        "drakhar_spektral" to R.drawable.drakhar_spektral,
        "drakhar_smrtonos" to R.drawable.drakhar_smrtonos,
        "drakhar_stin_zla" to R.drawable.drakhar_stin_zla,
        "drakhar_efrit" to R.drawable.drakhar_efrit,
        "drakhar_prizrak" to R.drawable.drakhar_prizrak,
        "drakhar_stinovy_lord" to R.drawable.drakhar_stinovy_lord,
        "sopka_infernal" to R.drawable.sopka_infernal,
        "sopka_okultistka" to R.drawable.sopka_okultistka,
        "sopka_azazel" to R.drawable.sopka_azazel,
        "sopka_soulreaper" to R.drawable.sopka_soulreaper,
        "sopka_doomguard" to R.drawable.sopka_doomguard,
        "sopka_abaddon" to R.drawable.sopka_abaddon,
        "sopka_laciel" to R.drawable.sopka_laciel,
        "sopka_baal" to R.drawable.sopka_baal,
        "gehenna_plaguemaster" to R.drawable.gehenna_plaguemaster,
        "les_nekromancer" to R.drawable.les_nekromancer,
        "exatram_banshee" to R.drawable.exatram_banshee,
        "exatram_summoner" to R.drawable.exatram_summoner,
        "sin_zatraceny" to R.drawable.sin_zatraceny,
        "sin_nybras" to R.drawable.sin_nybras,
        "sin_agares" to R.drawable.sin_agares,
        "sin_zagan" to R.drawable.sin_zagan,
        "sin_barbas" to R.drawable.sin_barbas,
        "sin_dagon" to R.drawable.sin_dagon,
        "sin_sitri" to R.drawable.sin_sitri,
        "dul_strelec" to R.drawable.dul_strelec,
        "dul_netvor" to R.drawable.dul_netvor,
        "dul_sluzebnik" to R.drawable.dul_sluzebnik,
        "thodos_domobrana" to R.drawable.thodos_domobrana,
        "thodos_rybar" to R.drawable.thodos_rybar,
        "thodos_knez" to R.drawable.thodos_knez,
        "kanaly_hnilak" to R.drawable.kanaly_hnilak,
        "kanaly_sabatha" to R.drawable.kanaly_sabatha,
        "kanaly_astaroth" to R.drawable.kanaly_astaroth,
        "gehenna_hollow" to R.drawable.gehenna_hollow,
        "gehenna_corpsemaker" to R.drawable.gehenna_corpsemaker,
        "gehenna_eternal" to R.drawable.gehenna_eternal,
        "gehenna_blackhand" to R.drawable.gehenna_blackhand
    )
}

/** Bojiště soupeře kampaně: vlastní místo má přednost, jinak platí bojiště celé lokace. */
@DrawableRes
internal fun campaignBattlefield(id: String): Int = when (id) {
    "swp_necromancer" -> R.drawable.castle_background_ritual
    "swp_nightmare"   -> R.drawable.castle_background_studna
    "swp_zombieking"  -> R.drawable.castle_background_katakomby
    "mra_guardian"    -> R.drawable.castle_background_ledovy_dul
    "mra_demon"       -> R.drawable.castle_background_podledem
    "dwf_obsidian"    -> R.drawable.castle_background_ruiny
    "gob_guard"       -> R.drawable.castle_background_thodos
    "gob_priest"      -> R.drawable.castle_background_thodos_noc
    "gob_bash"        -> R.drawable.castle_background_thodos_jeskyne
    "swp_kukudrap", "swp_hrdlorez" -> R.drawable.castle_background_swamp
    "dwf_hooded"      -> R.drawable.castle_background_vulcan
    "dwf_orcs"        -> R.drawable.castle_background_orci_tabor
    "cit_phantom", "cit_lord" -> R.drawable.castle_background_drakhar_portal
    "geh_sinister"    -> R.drawable.castle_background_trun
    "kan_shooter", "kan_monster", "kan_occultist", "kan_servant" -> R.drawable.castle_background_dul
    "kan_shadowsoul"  -> R.drawable.castle_background_jeskyne
    "kan_kasadya"     -> R.drawable.castle_background_kasadya
    else -> when (id.substringBefore("_")) {
        "gob" -> R.drawable.castle_background_thodos_tabor
        "swp" -> R.drawable.castle_background_temny_les
        "mra" -> R.drawable.castle_background_permafrost
        "dwf" -> R.drawable.castle_background_dominor
        "dra" -> R.drawable.castle_background_draunn_puklina
        "cit" -> R.drawable.castle_background_drakhar
        "kom" -> R.drawable.castle_background_komnaty
        "drg" -> R.drawable.castle_background_peklo
        "geh" -> R.drawable.castle_background_gehenna
        "kan" -> R.drawable.castle_background_kanaly
        "exa" -> R.drawable.castle_background_exatram
        "sin" -> R.drawable.castle_background_sin
        "vyz" -> R.drawable.castle_background_shadowbeast
        else  -> R.drawable.castle_background
    }
}
