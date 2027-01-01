package com.example.termiti

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Co výzva počítá. Výhry v přátelských zápasech a v kampani se nepočítají (recordGameResult). */
internal enum class ChallengeGoal { WINS, CONSTRUCTED, SUPER_RANDOM, ONLINE, ROGUE, FOE, ACCOUNT }

/**
 * Dlouhodobá výzva. [look] = vzhled, který se splněním odemkne (nejde koupit ani potkat u náhodného soupeře);
 * bez něj jde jen o achievement ve službě Google Play Hry (GoogleAchievements.kt, tools/google_achievementy.py).
 */
internal class Challenge(val id: String, val goal: ChallengeGoal, val target: Int = 1, val look: String? = null, val of: String = "") {
    /** Kolik už hráč má, nejvýš [target]. */
    fun progress(p: PlayerProfile, account: Boolean = CloudSave.enabled && CloudSave.registered, defeated: (String) -> Boolean = CampaignManager::isDefeated): Int = when (goal) {
        ChallengeGoal.WINS         -> p.winsOffline + p.winsOnline
        ChallengeGoal.CONSTRUCTED  -> p.modeWins[MODE_CONSTRUCTED] ?: 0
        ChallengeGoal.SUPER_RANDOM -> p.modeWins[MODE_SUPER_RANDOM] ?: 0
        ChallengeGoal.ONLINE       -> p.winsOnline
        ChallengeGoal.ROGUE        -> if (of in p.rogueCleared) 1 else 0
        ChallengeGoal.FOE          -> if (defeated(of)) 1 else 0
        ChallengeGoal.ACCOUNT      -> if (account) 1 else 0
    }.coerceAtMost(target)

    fun done(p: PlayerProfile) = progress(p) >= target
}

internal const val MODE_CONSTRUCTED  = "constructed"
internal const val MODE_SUPER_RANDOM = "super_random"

internal val CHALLENGES: List<Challenge> = listOf(
    Challenge("account",  ChallengeGoal.ACCOUNT, look = "banner_mag"),
    Challenge("win100",   ChallengeGoal.WINS, 100,  "banner_kosti"),
    Challenge("win500",   ChallengeGoal.WINS, 500,  "card_back_kosti"),
    Challenge("win1000",  ChallengeGoal.WINS, 1000, "castle_player_15"),
    Challenge("win2000",  ChallengeGoal.WINS, 2000, "card_back_srdce"),
    Challenge("win5000",  ChallengeGoal.WINS, 5000, "castle_player_36"),
    Challenge("con100",   ChallengeGoal.CONSTRUCTED, 100,  "banner_retezy"),
    Challenge("con1000",  ChallengeGoal.CONSTRUCTED, 1000, "card_back_pecet"),
    Challenge("sup100",   ChallengeGoal.SUPER_RANDOM, 100,  "banner_ruka"),
    Challenge("sup1000",  ChallengeGoal.SUPER_RANDOM, 1000, "card_back_koruna"),
    Challenge("onl50",    ChallengeGoal.ONLINE, 50,   "banner_kosa"),
    Challenge("onl250",   ChallengeGoal.ONLINE, 250,  "card_back_kosa"),
    Challenge("onl1000",  ChallengeGoal.ONLINE, 1000, "castle_player_37"),
    Challenge("rogue",    ChallengeGoal.ROGUE, look = "card_back_kostky", of = "NIGHTMARE"),
    // Jen pro Google Play Hry: snadné začátky, které stihne každý
    Challenge("win1",     ChallengeGoal.WINS),
    Challenge("onl1",     ChallengeGoal.ONLINE),
    Challenge("king",     ChallengeGoal.FOE, of = "gob_king"),
    Challenge("rogue1",   ChallengeGoal.ROGUE, of = "APPRENTICE")
)

/** Vzhledy za výzvy; náhodní soupeři je nenosí, jinak by nic neznamenaly. */
internal val STATUS_LOOKS: Set<String> = CHALLENGES.mapNotNull { it.look }.toSet()

internal fun challengeFor(look: String): Challenge? = CHALLENGES.firstOrNull { it.look == look }

/** Ohlásí výzvy, které změna profilu z [before] na [after] právě splnila. */
internal fun announceChallenges(before: PlayerProfile, after: PlayerProfile) {
    runCatching { GoogleAchievements.report() }
    CHALLENGES.filter { it.look != null && !it.done(before) && it.done(after) }.forEach { c ->
        val s = LanguageManager.currentStrings
        RewardNotifier.emit(RewardNotifier.RewardEvent(source = s.chalDone, note = c.label(s), iconRes = R.drawable.trophy_icon))
    }
}

/** Podmínka výzvy slovy. */
internal fun Challenge.label(s: AppStrings): String = when (goal) {
    ChallengeGoal.WINS         -> pluralText(s.chalWins, target)
    ChallengeGoal.CONSTRUCTED  -> pluralText(s.chalConstructed, target)
    ChallengeGoal.SUPER_RANDOM -> pluralText(s.chalSuperRandom, target)
    ChallengeGoal.ONLINE       -> pluralText(s.chalOnline, target)
    ChallengeGoal.ROGUE        -> s.chalRogue.format(s.rogueDifficultyNames.split("|").getOrElse(RogueDifficulty.entries.indexOfFirst { it.name == of }) { "" })
    ChallengeGoal.ACCOUNT      -> s.chalAccount
    ChallengeGoal.FOE          -> ""
}

internal fun lookTabOf(id: String): LookTab = when {
    id.startsWith("castle") -> LookTab.CASTLE
    id.startsWith("banner") -> LookTab.BANNER
    id.startsWith("card_back") -> LookTab.CARD_BACK
    else -> LookTab.AVATAR
}

// ── Záložka VÝZVY v profilu ───────────────────────────────────────────────────

private const val CHAL_COLUMNS = 4

/** Výzvy jako karty s odměnou, podmínkou a postupem. Klepnutí ukáže odměnu zvětšenou. */
@Composable
internal fun ChallengeTab(profile: PlayerProfile, onZoom: (LookTab, String) -> Unit) {
    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize().scrollRail(scroll).verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CHALLENGES.filter { it.look != null }.chunked(CHAL_COLUMNS).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                row.forEach { ChallengeCard(it, profile, Modifier.weight(1f)) { onZoom(lookTabOf(it.look!!), it.look) } }
                repeat(CHAL_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ChallengeCard(c: Challenge, profile: PlayerProfile, modifier: Modifier, onClick: () -> Unit) {
    val s    = LocalStrings.current
    val look = c.look!!
    val tab  = lookTabOf(look)
    val n    = c.progress(profile)
    val done = n >= c.target
    val shadow = Shadow(Color.Black, Offset(0f, 2f), 5f)
    Column(
        modifier.forgedField().then(if (done) Modifier.forgedEdge(ForgedWarm) else Modifier)
            .clickable { SoundManager.playMenuTap(); onClick() }.padding(horizontal = 7.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(104.dp).clipToBounds(), contentAlignment = Alignment.Center) {
            if (tab == LookTab.CASTLE) Image(painterResource(castleSetOf(look).castleRes), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit) else LookArt(tab, look, Modifier.fillMaxHeight())
            if (done) Image(painterResource(R.drawable.check_icon), contentDescription = null, modifier = Modifier.align(Alignment.TopEnd).size(16.dp))
        }
        Text(lookLabel(tab, look), style = obsLabelStyle(12.sp, if (done) BronzeLight else BronzeText, 0.3.sp).copy(shadow = shadow), maxLines = 1, softWrap = false, modifier = Modifier.shrinkToWidth())
        Box(Modifier.height(40.dp), contentAlignment = Alignment.Center) {   // tři řádky: „1000 výher v Super náhodném“
            Text(c.label(s), color = ObsText, fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 3,
                style = LocalTextStyle.current.copy(lineBreak = LineBreak.Heading, shadow = shadow))
        }
        Box(Modifier.fillMaxWidth().height(16.dp), contentAlignment = Alignment.Center) {
            if (done) Text(s.questDone.uppercase(), style = obsLabelStyle(11.sp, BronzeText, 1.sp).copy(shadow = shadow))
            else Box(Modifier.fillMaxSize().forgedGauge(Bronze) { n.toFloat() / c.target }, contentAlignment = Alignment.Center) {
                Text("$n / ${c.target}", style = obsLabelStyle(10.sp, Color.White).copy(shadow = shadow), maxLines = 1)
            }
        }
    }
}
