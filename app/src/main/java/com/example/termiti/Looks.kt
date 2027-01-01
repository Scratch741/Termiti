package com.example.termiti

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Zámek vzhledu (ikona, hrad, rub karet, prapor): buď cena ve zlatě / krystalech / obojím,
 * nebo odměna za výhru nad soupeřem kampaně [boss] či za výzvu [challenge] – ta se koupit nedá.
 */
internal class LookLock(val gold: Int = 0, val gems: Int = 0, val boss: String? = null, val challenge: Challenge? = null)

private fun buy(gold: Int = 0, gems: Int = 0) = LookLock(gold, gems)
private fun win(boss: String) = LookLock(boss = boss)
private fun icon(n: Int) = "player_icon_$n"
private fun castle(n: Int) = "castle_player_$n"

/** Co tu není, má hráč od začátku. */
internal val LOOK_LOCKS: Map<String, LookLock> = mapOf(
    // ── Ikony: od začátku 19 (výchozí), 1 a 7 ──
    icon(20) to win("gob_scout"),        icon(10) to win("gob_king"),
    icon(28) to win("swp_damien"),       icon(25) to win("swp_kukudrap"),
    icon(35) to win("swp_hrdlorez"),     icon(2)  to win("swp_zombieking"),
    icon(48) to win("mra_demon"),        icon(32) to win("dwf_obsidian"),
    icon(49) to win("dwf_lycosa"),       icon(21) to win("dra_werewolf"),
    icon(4)  to win("exa_doomguard"),    icon(17) to win("cit_shadow"),
    icon(5)  to win("cit_lord"),         icon(16) to win("drg_abaddon"),
    icon(42) to win("drg_laciel"),       icon(24) to win("geh_plaguemaster"),
    icon(57) to win("geh_deathhand"),    icon(53) to win("geh_sinister"),
    icon(56) to win("kan_shadowsoul"),   icon(59) to win("kan_kasadya"),
    icon(18) to win("sin_zagan"),        icon(61) to win("vyz_shadowbeast"),
    icon(60) to win("cit_efreet"),       icon(55) to win("drg_baal"),
    icon(58) to win("drg_flamewaker"),   icon(54) to win("sin_sitri"),
    icon(30) to buy(300), icon(37) to buy(300), icon(40) to buy(300),
    icon(12) to buy(400), icon(15) to buy(400), icon(26) to buy(400), icon(36) to buy(400), icon(50) to buy(400),
    icon(3) to buy(500), icon(13) to buy(500), icon(27) to buy(500), icon(39) to buy(500), icon(45) to buy(500), icon(51) to buy(500), icon(52) to buy(500),
    icon(23) to buy(600), icon(29) to buy(600), icon(41) to buy(600), icon(44) to buy(600),
    icon(8) to buy(400, 3), icon(11) to buy(400, 3), icon(14) to buy(400, 3),
    icon(46) to buy(500, 3), icon(6) to buy(500, 4), icon(38) to buy(500, 4), icon(43) to buy(500, 4),
    icon(9) to buy(gems = 6), icon(31) to buy(gems = 8), icon(33) to buy(gems = 8), icon(47) to buy(gems = 8),
    icon(22) to buy(gems = 10), icon(34) to buy(gems = 12),

    // ── Ruby karet: od začátku card_back_frame ──
    "card_back_goblin"   to win("gob_king"),
    "card_back_baziny"   to win("swp_zombieking"), "card_back_frame_6"   to win("mra_demon"),
    "card_back_sever"    to win("dwf_orcs"),       "card_back_trpaslik"  to win("dwf_hooded"),
    "card_back_mesic"    to win("dra_werewolf"),   "card_back_mag"       to win("cit_apprentice"),
    "card_back_citadela" to win("cit_lord"),       "card_back_had"       to win("kom_viper"),
    "card_back_draci_oko" to win("drg_laciel"),    "card_back_drak"      to win("drg_flamewaker"),
    "card_back_gehenna"  to win("geh_sinister"),   "card_back_maska"     to win("kan_shadowsoul"),
    "card_back_krystal"  to win("sin_sitri"),      "card_back_duch"      to win("drg_soulreaper"),
    "card_back_brana"    to win("exa_summoner"),
    "card_back_frame_2" to buy(400), "card_back_frame_3" to buy(400), "card_back_frame_7" to buy(400),
    "card_back_frame_4" to buy(500), "card_back_frame_8" to buy(600), "card_back_strom" to buy(600), "card_back_havran" to buy(600),
    "card_back_hodiny" to buy(500, 3), "card_back_ruze" to buy(500, 3), "card_back_frame_5" to buy(500, 3),
    "card_back_lucerna" to buy(500), "card_back_mura" to buy(600, 3), "card_back_drak_vejce" to buy(600, 5), "card_back_kraken" to buy(600, 5),
    "card_back_slunce" to buy(gems = 10), "card_back_fenix" to buy(gems = 12),

    // ── Prapory: od začátku modrý (výchozí), rudý a zelený ──
    "banner_goblins"     to win("gob_king"),        "banner_chalice"   to win("gob_priest"),
    "banner_skull"       to win("swp_necromancer"), "banner_swamp"     to win("swp_damien"),
    "banner_executioner" to win("swp_hrdlorez"),    "banner_frost"     to win("mra_guardian"),
    "banner_axes"        to win("dwf_orcs"),        "banner_spider"    to win("dwf_lycosa"),
    "banner_dwarves"     to win("dwf_ironclad"),    "banner_wolf"      to win("dra_werewolf"),
    "banner_citadel"     to win("cit_lord"),        "banner_sword"     to win("kom_seth"),
    "banner_bloodhand"   to win("drg_baal"),        "banner_dragon"    to win("drg_flamewaker"),
    "banner_deathhead"   to win("geh_blackhand"),   "banner_swords"    to win("sin_agares"),
    "banner_gehenna"     to win("sin_rahovarth"),
    "banner_purple" to buy(300), "banner_orange" to buy(300), "banner_black" to buy(300), "banner_white" to buy(300),
    "banner_gold" to buy(400), "banner_tower" to buy(400), "banner_bear" to buy(400), "banner_stag" to buy(400), "banner_boar" to buy(400),
    "banner_raven" to buy(500), "banner_scorpion" to buy(500), "banner_sun" to buy(500), "banner_serpent" to buy(500),
    "banner_rose" to buy(400, 3), "banner_moon" to buy(400, 3), "banner_hourglass" to buy(400, 3), "banner_storm" to buy(400, 3),
    "banner_eye" to buy(500, 4), "banner_kraken" to buy(500, 4), "banner_redsword" to buy(500, 4),
    "banner_lion" to buy(gems = 8), "banner_griffin" to buy(gems = 10), "banner_phoenix" to buy(gems = 12),

    // ── Hrady: od začátku castle_player (výchozí), 10 a 12 ──
    castle(28) to win("gob_bash"),       castle(33) to win("gob_guard"),
    castle(31) to win("gob_priest"),
    castle(20) to win("mra_lich"),       castle(14) to win("dwf_obsidian"),
    castle(16) to win("dwf_ironclad"),   castle(29) to win("exa_banshee"),
    castle(34) to win("kom_orochi"),     castle(24) to win("kan_sabatha"),
    castle(22) to win("sin_dagon"),      castle(18) to win("vyz_shadowbeast"),
    castle(3) to buy(300), castle(13) to buy(300), castle(35) to buy(400), castle(17) to buy(600), castle(30) to buy(600),
    castle(19) to buy(500, 3), castle(21) to buy(600, 3), castle(23) to buy(600, 3), castle(25) to buy(600, 4), castle(26) to buy(600, 5),
    castle(32) to buy(gems = 12), castle(27) to buy(gems = 15)
) + CHALLENGES.mapNotNull { c -> c.look?.let { it to LookLock(challenge = c) } }   // ── Za výzvy (Challenges.kt) ──

/** Smí hráč vzhled použít: základní, koupený, nebo soupeř s odměnou už padl. */
internal fun lookOwned(id: String, profile: PlayerProfile, defeated: (String) -> Boolean = CampaignManager::isDefeated): Boolean {
    val lock = LOOK_LOCKS[id] ?: return true
    if (profile.allLooksUnlocked) return true
    return if (lock.challenge != null) lock.challenge.done(profile) else if (lock.boss != null) defeated(lock.boss) else id in profile.ownedLooks
}

/** Profil po nákupu, null = nejde koupit (odměna, už koupeno, málo peněz). */
internal fun boughtLook(id: String, p: PlayerProfile): PlayerProfile? {
    val lock = LOOK_LOCKS[id]?.takeIf { it.boss == null && it.challenge == null } ?: return null
    if (id in p.ownedLooks || p.gold < lock.gold || p.gems < lock.gems) return null
    return p.copy(gold = p.gold - lock.gold, gems = p.gems - lock.gems, ownedLooks = p.ownedLooks + id)
}

/** Nasazené zamčené vzhledy (profil ze starší verze) se vrátí na výchozí. */
internal fun withoutLockedLooks(p: PlayerProfile, defeated: (String) -> Boolean = CampaignManager::isDefeated): PlayerProfile {
    val base = PlayerProfile(p.name)
    fun keep(id: String, default: String, exists: Boolean = true) = if (exists && lookOwned(id, p, defeated)) id else default
    val set = castleSetOf(keep(castleSetOf(p.castleSkin).castle, base.castleSkin))
    return p.copy(castleSkin = set.castle, wallSkin = set.wall, avatar = keep(p.avatar, base.avatar), cardBackSkin = keep(p.cardBackSkin, base.cardBackSkin, p.cardBackSkin in CARD_BACK_SKINS), bannerSkin = keep(p.bannerSkin, base.bannerSkin))
}

/** Název vzhledu z textu „id=název|id=název…“. */
internal fun lookName(names: String, id: String): String =
    names.split("|").firstOrNull { it.substringBefore("=") == id }?.substringAfter("=").orEmpty()

/** Vzhledy za výhru nad soupeřem. */
internal fun looksFor(opponentId: String): List<String> = LOOK_LOCKS.filterValues { it.boss == opponentId }.keys.toList()

internal val LookGold = Color(0xFFE8C35A)
internal val LookGems = Color(0xFF7EC8E3)

/** Okno zamčeného vzhledu: cena s nákupem, nebo kde se dá získat. */
@Composable
internal fun LookLockDialog(tab: LookTab, id: String, title: String, profile: PlayerProfile, onDismiss: () -> Unit, onBuy: () -> Unit) {
    val s = LocalStrings.current
    val lock = LOOK_LOCKS[id] ?: return
    // Jména a místa, kam hráč v kampani ještě nedošel, by prozradila děj
    val place = lock.boss?.let { b -> CampaignData.visibleLocations.firstOrNull { l -> l.opponents.any { it.id == b } } }?.takeIf { CampaignManager.isLocationUnlocked(it) }
    val foe = place?.opponents?.first { it.id == lock.boss }
    val spoiler = lock.boss != null && place == null && CampaignData.locations.any { l -> l.opponents.any { it.displayName == title } }
    GameDialog(onDismissRequest = onDismiss) {
        DialogPanel(Modifier.width(400.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                if (tab == LookTab.CASTLE) Box(Modifier.size(136.dp)) { CastleSetImage(castleSetOf(id)) }
                else Box(Modifier.size(104.dp, 136.dp), contentAlignment = Alignment.Center) { LookArt(tab, id, Modifier.height(if (tab == LookTab.AVATAR) 104.dp else 136.dp)) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (spoiler) s.lookReward else title, style = obsLabelStyle(19.sp, ObsText), textAlign = TextAlign.Center)
                    BronzeDivider()
                    if (lock.challenge != null) {
                        Text(s.chalReward, style = obsLabelStyle(14.sp, LookGold), textAlign = TextAlign.Center)
                        Text(lock.challenge.label(s), color = ObsText, fontSize = 13.sp, textAlign = TextAlign.Center)
                        Text("${lock.challenge.progress(profile)} / ${lock.challenge.target}", style = obsLabelStyle(14.sp, DialogTextMuted))
                    } else if (lock.boss == null) Price(lock.gold, lock.gems)
                    else {
                        if (!spoiler) Text(s.lookReward, style = obsLabelStyle(14.sp, LookGold), textAlign = TextAlign.Center)
                        if (place == null || foe == null) Text(s.lookRewardLater, color = ObsText, fontSize = 13.sp, textAlign = TextAlign.Center)
                        else {
                            val name = if (foe.id == CampaignData.FINAL_BOSS && !CampaignManager.isUnlocked(place, foe)) s.campaignVoiceName else foe.displayName
                            Text(s.lookRewardFoe.format(name), color = ObsText, fontSize = 13.sp, textAlign = TextAlign.Center)
                            Text(s.lookRewardPlace.format(place.displayName), color = DialogTextMuted, fontSize = 13.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
            Row(Modifier.padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ObsButton(s.close, Modifier.width(130.dp).height(36.dp), fontSize = 13.sp, onClick = onDismiss)
                if (lock.boss == null && lock.challenge == null) ObsButton(s.lookBuy, Modifier.width(130.dp).height(36.dp), primary = true,
                    enabled = profile.gold >= lock.gold && profile.gems >= lock.gems, fontSize = 13.sp, onClick = onBuy)
            }
        }
    }
}

@Composable
private fun Price(gold: Int, gems: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        @Composable fun part(icon: Int, n: Int, color: Color) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(21.dp))
            Text("$n", style = obsLabelStyle(18.sp, color), maxLines = 1)
        }
        if (gold > 0) part(R.drawable.goldcoin_icon, gold, LookGold)
        if (gems > 0) part(R.drawable.diamond_icon, gems, LookGems)
    }
}
