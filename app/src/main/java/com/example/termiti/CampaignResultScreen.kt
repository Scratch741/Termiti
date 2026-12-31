package com.example.termiti

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import kotlinx.coroutines.delay
import androidx.compose.foundation.Image
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.BoxWithConstraints

private val CrGold  = Color(0xFFD4A843)
private val CrText  = Color(0xFFEDE0C4)
private val CrTeal  = Color(0xFF3DBFAD)

/** Jak dohraná bitva skončila: výsledek a stav hry na jejím konci. */
class BattleEnd(val result: GameResult, val state: GameState)

@Composable
fun CampaignResultScreen(
    opponent        : CampaignOpponent,
    playerWon       : Boolean,
    onRetry         : () -> Unit,
    onBackToLocation: () -> Unit,
    onBackToMap     : () -> Unit,
    onNextOpponent  : (() -> Unit)? = null,
    /** Další soupeř – má-li příběh, tlačítko nejdřív otevře jeho úvod. */
    nextOpponent    : CampaignOpponent? = null,
    /** True = odměna za první poražení byla právě teď vyplacena (řeší volající). */
    rewardClaimed   : Boolean = false,
    /** Náhled právě dohrané bitvy; null = tlačítko se nezobrazí. */
    onReviewGame    : (() -> Unit)? = null,
    onDebugWinNext  : (() -> Unit)? = null,
    /** Konec bitvy pro obrazovku prohry ([CampaignDefeatScreen]); null = bez hradu soupeře a souhrnu. */
    battleEnd       : BattleEnd? = null,
    /** Vstup do lokace, která se právě otevřela (po posledním soupeři té dosavadní). */
    onNextLocation  : ((CampaignLocation) -> Unit)? = null,
    /** Jen text pro [CutsceneDebugScreen]: bez scénky, mezihry a zápisu postupu. */
    preview         : Boolean = false
) {
    if (!playerWon) {
        androidx.activity.compose.BackHandler(onBack = onBackToLocation)
        CampaignDefeatScreen(opponent, battleEnd, onRetry, onBackToLocation, onReviewGame)
        return
    }
    val s = LocalStrings.current
    var showIntro by remember { mutableStateOf(false) }
    // Poražen poslední boss → místo dalšího soupeře závěr příběhu
    var finale by remember { mutableStateOf(false) }
    if (finale) {
        CampaignStoryScreen(s.campaignEpilogueTitle, epiloguePages(s), onDone = onBackToMap)
        return
    }
    // První výhra: obrazy po výhře hned, mezihra až při odchodu z výsledku
    val scene = CAMPAIGN_SCENES[opponent.id]?.takeIf { !preview && it.end.isNotEmpty() }
    val sceneKey = "${opponent.id}_konec"
    var play by remember { mutableStateOf(scene != null && !CampaignManager.isSeen(sceneKey)) }
    if (play && scene != null) {
        CampaignSceneScreen(opponent, scene, end = true) { CampaignManager.markSeen(sceneKey); play = false }
        return
    }
    var leaving by remember { mutableStateOf<(() -> Unit)?>(null) }
    var interlude by remember { mutableStateOf<Interlude?>(null) }
    interlude?.let { i ->
        key(i.id) { CampaignStoryScreen(i.title(), i.pages()) {
            CampaignManager.markSeen("mz_${i.id}"); interlude = CampaignManager.pendingInterlude(opponent.id)   // po Sinisterovi jdou dvě za sebou
            if (interlude == null) leaving?.invoke()
        } }
        return
    }
    fun leave(go: () -> Unit) {
        val i = if (!preview) CampaignManager.pendingInterlude(opponent.id) else null
        if (i == null) go() else { leaving = go; interlude = i }
    }
    val here = CampaignData.locations.first { l -> l.opponents.any { it.id == opponent.id } }
    val nextLocation = if (onNextLocation != null && opponent.id == here.boss.id) CampaignManager.nextLocation(here) else null
    var traveling by remember { mutableStateOf(false) }
    if (traveling && nextLocation != null && onNextLocation != null) {
        LocationTravelScreen(here, nextLocation) { onNextLocation(nextLocation) }
        return
    }
    androidx.activity.compose.BackHandler { leave(onBackToLocation) }   // systémové Zpět nesmí mezihru přeskočit

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        LocationBackdrop(here.id)

        val screenHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxSize()   // nic se neposouvá: dlouhému textu se zmenší písmo (StoryText)
                // odsazení od kamenného rámu jako na ostatních obrazovkách kampaně + rezerva,
                // aby nadpis ani tlačítka nelícovaly s rámem
                .padding(
                    start  = campaignInsetX(maxWidth),
                    end    = campaignInsetX(maxWidth),
                    top    = campaignInsetTop(maxHeight) + 4.dp,
                    bottom = campaignInsetBottom(maxHeight) + 4.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
          // Stejná deska jako úvod před bojem (CampaignIntro), jen zrcadlově: text vlevo, portrét
          // vpravo. Poražený soupeř zešedne a přes portrét se vypálí ohnivý šrám.
          // Portrét se vejde do místa mezi rámem obrazovky, nadpisem a tlačítky
          val artH = (screenHeight - campaignInsetTop(screenHeight) - campaignInsetBottom(screenHeight) - 8.dp - DialogTitleTop - 126.dp - 4.dp).coerceIn(96.dp, 230.dp)
          DialogPanel(modifier = Modifier.widthIn(max = 700.dp).fillMaxWidth(), horizontalPadding = 30.dp, bottomPadding = 20.dp) {
            DialogTitle(
                s.campaignVictory,
                fontSize = 26.sp,
                gradient = TitleGold,
                modifier = Modifier.widthIn(min = 260.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.weight(1f).heightIn(max = artH + 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Jméno i odměna jsou na jednom řádku, ať zbude co nejvíc výšky na text
                    Row(Modifier.shrinkToWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        CampaignTitle(opponent.displayName, fontSize = 17.sp)
                        Text(opponent.displayTitle, color = CrGold.copy(alpha = 0.85f), fontSize = 13.sp, fontStyle = FontStyle.Italic, maxLines = 1)
                    }
                    opponent.storyAfter?.let { StoryText(it, Modifier.weight(1f, fill = false)) }
                    BronzeDivider(Modifier.fillMaxWidth(), alpha = 0.6f)
                    if (rewardClaimed) Row(Modifier.shrinkToWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(s.campaignRewardFirstKill, style = obsLabelStyle(11.sp, CrGold, letterSpacing = 1.sp), maxLines = 1)
                        RewardBadge(R.drawable.star_icon,     "+${opponent.rewardXp} XP", Color(0xFF7EE8A2))
                        RewardBadge(R.drawable.goldcoin_icon, "${opponent.rewardGold}",   CrGold)
                        if (opponent.rewardGems > 0) RewardBadge(R.drawable.diamond_icon, "${opponent.rewardGems}", CrTeal)
                    } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Image(painterResource(R.drawable.check_icon), contentDescription = null, modifier = Modifier.size(14.dp))
                        Text(s.campaignRewardAlreadyClaimed, color = CrText.copy(alpha = 0.9f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                OpponentPortrait(opponent, height = artH)
            }
            Spacer(modifier = Modifier.height(8.dp))

            // ── Tlačítka ──────────────────────────────────────────────────────
            Row(Modifier.shrinkToWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ObsButton(
                    text     = s.campaignBackToLocation,
                    modifier = Modifier.height(40.dp),
                    fontSize = 12.sp,
                    paddingH = 20.dp,
                    onClick  = { leave(onBackToLocation) }
                )
                if (onReviewGame != null) {
                    ObsButton(
                        text     = s.inspectGame,
                        modifier = Modifier.height(40.dp),
                        fontSize = 12.sp,
                        paddingH = 20.dp,
                        onClick  = onReviewGame
                    )
                }
                if (opponent.id == CampaignData.FINAL_BOSS) {
                    ObsButton(
                        text     = s.campaignFinale,
                        modifier = Modifier.height(40.dp),
                        primary  = true,
                        fontSize = 12.sp,
                        paddingH = 20.dp,
                        onClick  = { if (preview) onBackToMap() else finale = true }
                    )
                }
                if (nextLocation != null) NextLocationButton(nextLocation, Modifier.height(40.dp)) { leave { traveling = true } }
                if (onNextOpponent != null) {
                    ObsButton(
                        text     = s.campaignNextOpponent,
                        modifier = Modifier.height(40.dp),
                        primary  = true,
                        fontSize = 12.sp,
                        paddingH = 20.dp,
                        onClick  = { leave { if (nextOpponent?.storyBefore != null) showIntro = true else onNextOpponent() } }
                    )
                }
            }
          }
        }

        if (showIntro && nextOpponent != null && onNextOpponent != null)
            CampaignIntro(nextOpponent, onFight = onNextOpponent, onDismiss = { showIntro = false }, onDebugWin = onDebugWinNext)
    }
}

@Composable
private fun RewardBadge(@DrawableRes iconRes: Int, value: String, color: Color) {
    Row(
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Image(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(20.dp))
        Text(value, color = color, fontFamily = ObsNum, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/**
 * Velký portrét poraženého soupeře ve stejném rámu jako v úvodu před bojem: po chvilce zešedne
 * a přes tvář se vypálí ohnivý šrám.
 */
@Composable
private fun OpponentPortrait(opponent: CampaignOpponent, height: Dp) {
    val grey = remember { Animatable(0f) }
    var slashed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(350); slashed = true; grey.animateTo(1f, tween(450)) }
    Box(Modifier.size(height * 0.86f, height).forgedClaws(null).padding(5.dp).clip(RoundedCornerShape(2.dp))) {
        Image(
            painter            = rememberNativePainter(avatarResId(opponent.portrait) ?: R.drawable.enemy_icon_1),   // zná ikony i portréty kampaně
            contentDescription = null,
            contentScale       = ContentScale.Crop,
            colorFilter        = if (grey.value > 0f) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1f - 0.85f * grey.value) }) else null,
            modifier           = Modifier.fillMaxSize().drawWithContent {
                drawContent()
                drawRect(Color.Black, alpha = 0.12f * grey.value)
                drawRect(Brush.verticalGradient(0.6f to Color.Transparent, 1f to Color(0xB0000000)))
            }
        )
        if (slashed) MulliganCross(Modifier.fillMaxSize().graphicsLayer { alpha = 0.85f }, centerY = 0.5f)
    }
}
