package com.example.termiti

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable

// ============================================================
// CampaignScenes.kt
// Komiksové scénky soupeřů kampaně (1–3 obrazy před bojem nebo po výhře) a mezihry příběhu.
// Texty: assets/lang – campaignOpponents.<id>.scene a campaignInterludes.<klíč>.{title, scene}.
// Obrazy vyrábí tools/kampan_obrazky.py ze zadání v tools/art_batches/scenky.json a kampan_sceny.json.
// ============================================================

/** Scénka soupeře; [after] = hraje se až po výhře. [end] = obrazy po výhře navíc ke scénce před bojem (texty až za povstáním). */
internal class CampaignScene(val after: Boolean, val art: List<Int>, val end: List<Int> = emptyList())

internal val CAMPAIGN_SCENES: Map<String, CampaignScene> = mapOf(
    "gob_looter" to CampaignScene(true, listOf(R.drawable.sc_drancovac_1)),
    "gob_guard" to CampaignScene(false, listOf(R.drawable.sc_domobrana_1)),
    "gob_fisher" to CampaignScene(false, listOf(R.drawable.sc_rybar_1)),
    "gob_priest" to CampaignScene(false, listOf(R.drawable.sc_knez_1)),
    "gob_king" to CampaignScene(false, listOf(R.drawable.sc_kral_1, R.drawable.sc_kral_2)),
    "gob_bash" to CampaignScene(false, listOf(R.drawable.sc_bash_1, R.drawable.sc_bash_2)),
    "swp_imp" to CampaignScene(false, listOf(R.drawable.sc_imp_1)),
    "swp_necromancer" to CampaignScene(false, listOf(R.drawable.sc_nekromancer_1, R.drawable.sc_nekromancer_2, R.drawable.sc_nekromancer_3)),
    "swp_damien" to CampaignScene(false, listOf(R.drawable.sc_damien_1, R.drawable.sc_damien_2)),
    "swp_nightmare" to CampaignScene(false, listOf(R.drawable.sc_nightmare_1)),
    "swp_kukudrap" to CampaignScene(false, listOf(R.drawable.sc_kukudrap_1)),
    "swp_hrdlorez" to CampaignScene(false, listOf(R.drawable.sc_hrdlorez_1, R.drawable.sc_hrdlorez_2)),
    "swp_zombieking" to CampaignScene(false, listOf(R.drawable.sc_zombie_kral_1, R.drawable.sc_zombie_kral_2)),
    "dwf_orcs" to CampaignScene(false, listOf(R.drawable.sc_vudce_orku_1, R.drawable.sc_vudce_orku_2)),
    "dwf_lycosa" to CampaignScene(false, listOf(R.drawable.sc_lycosa_1, R.drawable.sc_lycosa_2)),
    "dwf_hooded" to CampaignScene(false, listOf(R.drawable.sc_v_kapi_1)),
    "dra_werewolf" to CampaignScene(false, listOf(R.drawable.sc_draunn_koleje_1)),
    "dra_hellscream" to CampaignScene(false, listOf(R.drawable.sc_hellscream_1)),
    "dra_demor" to CampaignScene(false, listOf(R.drawable.sc_demor_1)),
    "mra_occultist" to CampaignScene(false, listOf(R.drawable.sc_mra_okultistka_1)),
    "kom_silvos" to CampaignScene(false, listOf(R.drawable.sc_kocour_1)),
    "kom_viper" to CampaignScene(false, listOf(R.drawable.sc_viper_1)),
    "cit_apprentice" to CampaignScene(false, listOf(R.drawable.sc_ucen_1, R.drawable.sc_ucen_2, R.drawable.sc_ucen_3)),
    "cit_spectral" to CampaignScene(false, listOf(R.drawable.sc_spektral_1, R.drawable.sc_spektral_2, R.drawable.sc_spektral_3)),
    "cit_deathbringer" to CampaignScene(false, listOf(R.drawable.sc_smrtonos_1)),
    "cit_guardian" to CampaignScene(false, listOf(R.drawable.sc_strazce_1, R.drawable.sc_strazce_2)),
    "cit_shadow" to CampaignScene(false, listOf(R.drawable.sc_stin_zla_1, R.drawable.sc_stin_zla_2, R.drawable.sc_stin_zla_3)),
    "cit_efreet" to CampaignScene(true, listOf(R.drawable.sc_efrit_1)),
    "cit_phantom" to CampaignScene(false, listOf(R.drawable.sc_prizrak_1)),
    "kan_occultist" to CampaignScene(false, listOf(R.drawable.sc_okultistka_1, R.drawable.sc_okultistka_2)),
    "drg_soulreaper" to CampaignScene(false, listOf(R.drawable.sc_soulreaper_1)),
    "drg_lucifer" to CampaignScene(false, listOf(R.drawable.sc_lucifer_1, R.drawable.sc_lucifer_2)),
    "drg_abaddon" to CampaignScene(true, listOf(R.drawable.sc_abaddon_1, R.drawable.sc_abaddon_2)),
    "drg_laciel" to CampaignScene(true, listOf(R.drawable.sc_laciel_1, R.drawable.sc_laciel_2)),
    "drg_baal" to CampaignScene(false, listOf(R.drawable.sc_baal_1, R.drawable.sc_baal_2)),
    "kan_monster" to CampaignScene(false, listOf(R.drawable.sc_kan_netvor_1)),
    "kan_pirana" to CampaignScene(false, listOf(R.drawable.sc_kan_pirana_1)),
    "kan_leviathan" to CampaignScene(false, listOf(R.drawable.sc_kan_leviatan_1)),
    "kan_sabatha" to CampaignScene(false, listOf(R.drawable.sc_kan_sabatha_1)),
    "kan_astaroth" to CampaignScene(false, listOf(R.drawable.sc_kan_astaroth_1, R.drawable.sc_kan_astaroth_2)),
    "geh_plaguemaster" to CampaignScene(true, listOf(R.drawable.sc_plaguemaster_1)),
    "geh_hollow" to CampaignScene(false, listOf(R.drawable.sc_hollow_1, R.drawable.sc_hollow_2)),
    "geh_corpsemaker" to CampaignScene(false, listOf(R.drawable.sc_corpsemaker_1)),
    "geh_deathhand" to CampaignScene(true, listOf(R.drawable.sc_deathhand_1)),
    "geh_blackhand" to CampaignScene(true, listOf(R.drawable.sc_blackhand_1)),
    "kan_kasadya" to CampaignScene(false, listOf(R.drawable.sc_kasadya_1)),
    "sin_agares" to CampaignScene(false, listOf(R.drawable.sc_sin_agares_1)),
    "sin_zagan" to CampaignScene(false, listOf(R.drawable.sc_sin_zagan_1)),
    "sin_sitri" to CampaignScene(false, listOf(R.drawable.sc_sin_sitri_1)),
    "kan_shadowsoul" to CampaignScene(false, listOf(R.drawable.sc_shadowsoul_1, R.drawable.sc_shadowsoul_2)),
    "sin_rahovarth" to CampaignScene(true, listOf(R.drawable.sc_rahovarth_1, R.drawable.sc_rahovarth_2, R.drawable.sc_rahovarth_3)),
    "vyz_shadowbeast" to CampaignScene(false, listOf(R.drawable.mezihra_portal, R.drawable.sc_shadowbeast_0, R.drawable.sc_shadowbeast_1), end = listOf(R.drawable.sc_shadowbeast_3))
)

/** Povstání bosse uprostřed boje ([CampaignOpponent.phase2]): obraz a portrét druhé fáze. Text = řádek scénky soupeře hned za obrazy před bojem. */
internal class BossRise(@param:DrawableRes val art: Int, val portrait: String)

internal val BOSS_RISES: Map<String, BossRise> = mapOf(
    "kan_kasadya" to BossRise(R.drawable.sc_kasadya_2, "kasadya_promenena"),
    "vyz_shadowbeast" to BossRise(R.drawable.sc_shadowbeast_2, "shadowbeast_zurivy")
)

/** Který řádek scénky patří k povstání: hned za obrazy před bojem. */
internal fun riseTextIndex(id: String): Int = CAMPAIGN_SCENES[id]?.takeIf { !it.after }?.art?.size ?: 0

/** Obraz povstání přes bojiště; bitva zatím čeká ([GameViewModel.bossRise]). */
@Composable
internal fun BossRiseScreen(opponent: CampaignOpponent, onDone: () -> Unit) {
    val rise = BOSS_RISES[opponent.id]
    if (rise == null) { androidx.compose.runtime.LaunchedEffect(Unit) { onDone() }; return }
    CampaignStoryScreen(null, listOf(StoryPage(rise.art, LanguageManager.campaignStory(opponent.id)?.scene?.getOrNull(riseTextIndex(opponent.id)).orEmpty())), comic = true, onDone = onDone)
}

/** Mezihra: přehraje se po první výhře nad soupeřem [after], pak je v „Příběhu“. */
internal class Interlude(val id: String, val after: String, val art: List<Int>)

internal val CAMPAIGN_INTERLUDES: List<Interlude> = listOf(
    Interlude("hospoda", "gob_looter",    listOf(R.drawable.mezihra_hospoda_1)),
    Interlude("denik",  "gob_bash",       listOf(R.drawable.mezihra_denik, R.drawable.mezihra_hospoda_2)),
    Interlude("studna", "gob_priest",     listOf(R.drawable.mezihra_studna)),
    Interlude("draga",  "swp_zombieking", listOf(R.drawable.mezihra_draga)),
    Interlude("hrob",   "mra_duo",        listOf(R.drawable.mezihra_hrob)),
    Interlude("ymir",   "mra_demon",      listOf(R.drawable.mezihra_ymir, R.drawable.sc_hornik_1, R.drawable.sc_hornik_2)),
    Interlude("kovar",  "dwf_obsidian",   listOf(R.drawable.sc_kovar_1)),
    Interlude("stiny",  "dwf_lycosa",     listOf(R.drawable.mezihra_stiny)),
    Interlude("cela",   "dwf_ironclad",   listOf(R.drawable.mezihra_cela)),
    Interlude("prorok", "dwf_ironclad",   listOf(R.drawable.mezihra_prorok)),
    Interlude("portal", "dwf_hooded",     listOf(R.drawable.mezihra_portal)),
    Interlude("erwin",  "dwf_hooded",     listOf(R.drawable.mezihra_erwin)),
    Interlude("draunn", "dwf_hooded",     listOf(R.drawable.mezihra_draunn)),
    Interlude("otisk",  "dra_tainted",    listOf(R.drawable.sc_pecet_1)),
    Interlude("ohen",   "cit_lord",       listOf(R.drawable.mezihra_ohen)),
    Interlude("chlapci", "kom_seth",      listOf(R.drawable.mezihra_komnaty)),
    Interlude("brana",  "drg_flamewaker", listOf(R.drawable.mezihra_brana)),
    Interlude("hlas",   "geh_sinister",   listOf(R.drawable.mezihra_pecet, R.drawable.mezihra_hlas, R.drawable.mezihra_pecet, R.drawable.mezihra_hlas)),
    Interlude("kanaly", "geh_sinister",   listOf(R.drawable.mezihra_kanaly)),
    Interlude("darox",  "kan_shadowsoul", listOf(R.drawable.mezihra_darox)),
    Interlude("windfall", "kan_kasadya",  listOf(R.drawable.mezihra_windfall)),
    Interlude("tarkan", "kan_kasadya",    listOf(R.drawable.mezihra_tarkan_1, R.drawable.mezihra_tarkan_2)),
    Interlude("oko",    "exa_summoner",   listOf(R.drawable.mezihra_oko, R.drawable.mezihra_vrata)),
    Interlude("zrada",  "sin_sitri",      listOf(R.drawable.mezihra_zrada, R.drawable.mezihra_zrada_2))
)

internal fun Interlude.title(): String = LanguageManager.campaignInterlude(id)?.title.orEmpty()
internal fun Interlude.pages(): List<StoryPage> {
    val t = LanguageManager.campaignInterlude(id)?.scene.orEmpty()
    return art.mapIndexed { i, a -> StoryPage(a, t.getOrElse(i) { "" }, top = true) }
}

/** Scénka přes celou obrazovku: obrazy se rychle prolnou ve stejném záběru, takže změna působí jako pohyb. */
@Composable
internal fun CampaignSceneScreen(opponent: CampaignOpponent, scene: CampaignScene, end: Boolean = false, onDone: () -> Unit) {
    val t = LanguageManager.campaignStory(opponent.id)?.scene.orEmpty()
    val skip = if (end) scene.art.size + (if (opponent.id in BOSS_RISES) 1 else 0) else 0
    CampaignStoryScreen(null, (if (end) scene.end else scene.art).mapIndexed { i, a -> StoryPage(a, t.getOrElse(skip + i) { "" }) }, comic = true, onDone = onDone)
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
        "sopka_infernal" to R.drawable.sopka_infernal,
        "sopka_okultistka" to R.drawable.sopka_okultistka,
        "sopka_azazel" to R.drawable.sopka_azazel,
        "sopka_soulreaper" to R.drawable.sopka_soulreaper,
        "sopka_doomguard" to R.drawable.sopka_doomguard,
        "sopka_lucifer" to R.drawable.sopka_lucifer,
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
        "kanaly_pirana" to R.drawable.kanaly_pirana,
        "kanaly_topivec" to R.drawable.kanaly_topivec,
        "kanaly_leviatan" to R.drawable.kanaly_leviatan,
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
    "mra_guardian"    -> R.drawable.castle_background_winter
    "mra_demon"       -> R.drawable.castle_background_podledem
    "dwf_obsidian"    -> R.drawable.castle_background_ruiny
    "dwf_orcs"        -> R.drawable.castle_background_orci_tabor
    "dra_werewolf"    -> R.drawable.castle_background_draunn
    "cit_phantom", "cit_lord" -> R.drawable.castle_background_drakhar_portal
    "geh_sinister"    -> R.drawable.castle_background_trun
    "kan_shooter", "kan_monster", "kan_occultist", "kan_servant" -> R.drawable.castle_background_dul
    "kan_shadowsoul"  -> R.drawable.castle_background_jeskyne
    "kan_kasadya"     -> R.drawable.castle_background_kasadya
    else -> when (id.substringBefore("_")) {
        "gob" -> R.drawable.castle_background_goblin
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
