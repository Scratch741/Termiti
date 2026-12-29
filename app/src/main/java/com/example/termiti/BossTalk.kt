package com.example.termiti

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

// ============================================================
// BossTalk.kt
// Repliky soupeřů kampaně během boje. Bublina pod portrétem, hru nezdrží a klepnutí propouští.
// Texty: tools/art_batches/repliky_boje.txt → tools/repliky.py → "lines" v cs.json/en.json.
// ============================================================

/** Kdy boss promluví; pořadí = pořadí v "lines" jazykového balíčku. RISE má jen boss s druhou fází. */
enum class BossCue { START, HIT, HURT, DEATH, CARD, RISE }

/** Karta, ke které má boss vlastní hlášku: jeho speciální (B..), jinak ta, která ho vystihuje. Plní tools/repliky.py. */
internal val BOSS_CARDS: Map<String, String> = mapOf(
    "gob_scout" to "046", "gob_looter" to "C12", "gob_bash" to "B01", "gob_guard" to "010", "gob_king" to "026",
    "gob_fisher" to "199", "gob_priest" to "107", "swp_imp" to "127", "swp_necromancer" to "107", "swp_damien" to "051",
    "swp_nightmare" to "176", "swp_kukudrap" to "049", "swp_hrdlorez" to "100", "swp_zombieking" to "B02", "mra_guardian" to "163",
    "mra_duo" to "181", "mra_lich" to "175", "mra_occultist" to "163", "mra_demon" to "163", "dwf_obsidian" to "151",
    "dwf_orcs" to "017", "dwf_lycosa" to "198", "dwf_ironclad" to "139", "dwf_hooded" to "C41", "dra_werewolf" to "C49",
    "dra_tainted" to "191", "dra_hellscream" to "147", "dra_demor" to "079", "exa_banshee" to "167", "exa_doomguard" to "B05",
    "exa_azazel" to "026", "exa_summoner" to "167", "cit_apprentice" to "C08", "cit_spectral" to "078", "cit_deathbringer" to "136",
    "cit_guardian" to "148", "cit_shadow" to "071", "cit_efreet" to "003", "cit_phantom" to "B03", "cit_lord" to "B04",
    "kom_silvos" to "189", "kom_yavimaya" to "119", "kom_viper" to "199", "kom_orochi" to "154", "kom_seth" to "188",
    "drg_infernal" to "079", "drg_soulreaper" to "121", "drg_lucifer" to "051", "drg_abaddon" to "131", "drg_laciel" to "C10",
    "drg_baal" to "B06", "drg_flamewaker" to "B07", "geh_plaguemaster" to "B08", "geh_hollow" to "052", "geh_corpsemaker" to "B09",
    "geh_eternal" to "100", "geh_deathhand" to "B10", "geh_blackhand" to "B11", "geh_sinister" to "B12", "kan_shooter" to "026",
    "kan_monster" to "143", "kan_occultist" to "C05", "kan_servant" to "C47", "kan_rotter" to "133", "kan_sabatha" to "107",
    "kan_astaroth" to "B19", "kan_shadowsoul" to "B14", "kan_kasadya" to "B13", "sin_damned" to "198", "sin_nybras" to "133",
    "sin_agares" to "023", "sin_zagan" to "146", "sin_barbas" to "199", "sin_dagon" to "143", "sin_sitri" to "B20",
    "sin_rahovarth" to "B15", "vyz_shadowbeast" to "B20"
)

/** Jak dlouho po poslední animaci počká výsledek, ať jdou poslední slova bosse přečíst. */
internal const val BOSS_LAST_WORDS_MS = 2600L

/** Každá replika zazní za bitvu jednou a běžné si nechají rozestup. Čas dodává volající (testy). */
internal class BossTalkRules(private val bossId: String) {
    private val said = mutableSetOf<BossCue>()
    private var quietUntil = 0L

    /** Smí teď zaznít? Když ano, počítá se jako řečená. */
    fun say(cue: BossCue, now: Long): Boolean {
        if (cue in said || (cue.casual && now < quietUntil)) return false
        said += cue
        quietUntil = now + GAP_MS
        return true
    }

    /** Ztráta hradu a hradeb najednou: komu rána patřila. */
    fun onHp(before: BattleHp, after: BattleHp): BossCue? = when {
        big(before.bossCastle - after.bossCastle, before.bossWall - after.bossWall) -> BossCue.HURT
        big(before.myCastle - after.myCastle, before.myWall - after.myWall)         -> BossCue.HIT
        else -> null
    }

    fun onCard(baseId: String, played: Boolean, mine: Boolean): BossCue? =
        BossCue.CARD.takeIf { played && !mine && BOSS_CARDS[bossId] == baseId }

    private fun big(castle: Int, wall: Int) = castle >= BIG_CASTLE || castle + wall >= BIG_TOTAL

    private val BossCue.casual get() = this == BossCue.HIT || this == BossCue.HURT

    companion object {
        const val GAP_MS = 9_000L
        const val BIG_CASTLE = 6
        const val BIG_TOTAL = 11
    }
}

internal data class BattleHp(val myCastle: Int, val myWall: Int, val bossCastle: Int, val bossWall: Int)

private fun GameState.hp() = BattleHp(playerState.castleHP, playerState.wallHP, aiState.castleHP, aiState.wallHP)

/** Boss prohrál: padl mu hrad, nebo hráč dostavěl. */
internal val GameState.bossBeaten get() = aiState.castleHP <= 0 || (playerState.castleHP > 0 && playerState.castleHP >= playerWinTarget)

@Composable
internal fun BossTalkBubble(bossId: String, viewModel: GameViewModel, talking: Boolean, modifier: Modifier = Modifier) {
    var line by remember(bossId) { mutableStateOf<String?>(null) }
    var shown by remember(bossId) { mutableStateOf(false) }

    LaunchedEffect(bossId, talking) {
        shown = false
        val lines = LanguageManager.campaignStory(bossId)?.lines.orEmpty()
        if (!talking || lines.isEmpty()) return@LaunchedEffect
        val rules = BossTalkRules(bossId)
        var running: Job? = null
        fun say(cue: BossCue) {
            val text = lines.getOrNull(cue.ordinal) ?: return
            if (!rules.say(cue, System.currentTimeMillis())) return
            running?.cancel()
            running = launch {
                // Replika přijde, až rána opravdu dopadne; karta má hlášku hned, jak ji vyloží
                when (cue) {
                    BossCue.START -> delay(1100L)
                    BossCue.CARD  -> delay(250L)
                    BossCue.DEATH -> BattleFxClock.awaitEnd()
                    else          -> BattleFxClock.awaitIdle(3500L)
                }
                if (shown) { shown = false; delay(160L) }
                line = text; shown = true
                if (cue == BossCue.DEATH) return@launch   // poslední slova zůstanou do výsledku
                delay(2000L + 45L * text.length)
                shown = false
            }
        }
        if (viewModel.gameState.value.currentTurn <= 1) say(BossCue.START)   // obnovená hra nezačíná znovu
        launch {
            var before = viewModel.gameState.value.hp()
            snapshotFlow { viewModel.gameState.value }.collect { st ->
                val after = st.hp()
                if (st.bossBeaten) say(BossCue.DEATH) else rules.onHp(before, after)?.let(::say)
                before = after
            }
        }
        launch {
            snapshotFlow { Triple(viewModel.lastCard.value, viewModel.lastCardAction.value, viewModel.lastCardIsPlayer.value) }
                .drop(1).collect { (card, action, mine) ->
                    if (card != null) rules.onCard(card.baseId, action == CardAction.PLAYED, mine)?.let(::say)
                }
        }
        launch {
            var rising = false
            snapshotFlow { viewModel.bossRise.value }.collect {
                if (it != GameViewModel.BossRiseStep.NONE) rising = true
                else if (rising) { rising = false; delay(400L); say(BossCue.RISE) }
            }
        }
    }

    val calm = GameSettings.reduceMotion
    AnimatedVisibility(
        visible = shown, modifier = modifier,
        enter = if (calm) fadeIn(tween(150)) else fadeIn(tween(120)) + scaleIn(tween(200), 0.7f, TransformOrigin(0.86f, 0f)),
        exit  = fadeOut(tween(160))
    ) {
        Column(horizontalAlignment = Alignment.End) {
            // Cíp míří k portrétu nad bublinou
            Canvas(Modifier.padding(end = 24.dp).size(20.dp, 11.dp)) {
                val p = Path().apply { moveTo(0f, size.height); lineTo(size.width * .72f, 0f); lineTo(size.width, size.height); close() }
                drawPath(p, Color(0xFF1A1512))
                drawLine(BUBBLE_EDGE, Offset(0f, size.height), Offset(size.width * .72f, 0f), 1.6.dp.toPx())
                drawLine(BUBBLE_EDGE, Offset(size.width * .72f, 0f), Offset(size.width, size.height), 1.6.dp.toPx())
            }
            Box(
                Modifier.widthIn(min = 90.dp, max = 216.dp).forgedPanel().padding(horizontal = 15.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                // Písmo příběhu, ne Cinzel: ten nemá malá písmena a celá věta by křičela verzálkami
                Text(
                    line.orEmpty(), textAlign = TextAlign.Center,
                    style = TextStyle(color = Color(0xFFFFE2A6), fontSize = 14.sp, lineHeight = 18.sp, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium, shadow = DialogTextShadow)
                )
            }
        }
    }
}

private val BUBBLE_EDGE = Color(0xFFA9793F)
