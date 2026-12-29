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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
    onDebugWinNext  : (() -> Unit)? = null
) {
    val s = LocalStrings.current
    var showIntro by remember { mutableStateOf(false) }
    // Poražen poslední boss → místo dalšího soupeře závěr příběhu
    var finale by remember { mutableStateOf(false) }
    if (finale) {
        CampaignStoryScreen(s.campaignEpilogueTitle, epiloguePages(s), onDone = onBackToMap)
        return
    }
    // První výhra: obrazy po výhře hned, mezihra až při odchodu z výsledku
    val scene = CAMPAIGN_SCENES[opponent.id]?.takeIf { playerWon && it.end.isNotEmpty() }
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
        val i = if (playerWon) CampaignManager.pendingInterlude(opponent.id) else null
        if (i == null) go() else { leaving = go; interlude = i }
    }
    androidx.activity.compose.BackHandler { leave(onBackToLocation) }   // systémové Zpět nesmí mezihru přeskočit

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        LocationBackdrop(CampaignData.locations.first { l -> l.opponents.any { it.id == opponent.id } }.id)

        val screenHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxSize()   // deska stojí; posouvá se jen dlouhý text uvnitř
                // odsazení od kamenného rámu jako na ostatních obrazovkách kampaně + rezerva,
                // aby nadpis ani tlačítka nelícovaly s rámem
                .padding(
                    start  = campaignInsetX(maxWidth),
                    end    = campaignInsetX(maxWidth),
                    top    = campaignInsetTop(maxHeight) + 8.dp,
                    bottom = campaignInsetBottom(maxHeight) + 8.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
          // Stejná deska jako úvod před bojem (CampaignIntro), jen zrcadlově: text vlevo, portrét
          // vpravo. Poražený soupeř zešedne a přes portrét se vypálí ohnivý šrám.
          // Portrét se vejde do místa mezi rámem obrazovky, nadpisem a tlačítky
          val artH = (screenHeight - campaignInsetTop(screenHeight) - campaignInsetBottom(screenHeight) - 16.dp - DialogTitleTop - 134.dp - 6.dp).coerceIn(96.dp, 230.dp)
          DialogPanel(modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(0.92f), horizontalPadding = 30.dp, bottomPadding = 20.dp) {
            DialogTitle(
                if (playerWon) s.campaignVictory else s.campaignDefeat,
                fontSize = 26.sp,
                gradient = if (playerWon) TitleGold else TitleBlood,
                modifier = Modifier.widthIn(min = 260.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.weight(1f).heightIn(max = artH + 6.dp).run { val st = rememberScrollState(); scrollRail(st).verticalScroll(st) },
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column {
                        CampaignTitle(opponent.displayName, fontSize = 19.sp)
                        Text(opponent.displayTitle, color = CrGold.copy(alpha = 0.85f), fontSize = 13.sp, fontStyle = FontStyle.Italic)
                    }
                    opponent.storyAfter.takeIf { playerWon }?.let { Text(it, color = CrText, fontSize = 14.sp, lineHeight = 19.sp) }
                    if (playerWon) {
                        BronzeDivider(Modifier.fillMaxWidth(), alpha = 0.6f)
                        if (rewardClaimed) {
                            Text(s.campaignRewardFirstKill, style = obsLabelStyle(11.sp, CrGold, letterSpacing = 1.sp))
                            Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                                RewardBadge(R.drawable.star_icon,     "+${opponent.rewardXp} XP", Color(0xFF7EE8A2))
                                RewardBadge(R.drawable.goldcoin_icon, "${opponent.rewardGold}",   CrGold)
                                if (opponent.rewardGems > 0) RewardBadge(R.drawable.diamond_icon, "${opponent.rewardGems}", CrTeal)
                            }
                        } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Image(painterResource(R.drawable.check_icon), contentDescription = null, modifier = Modifier.size(14.dp))
                            Text(s.campaignRewardAlreadyClaimed, color = CrText.copy(alpha = 0.9f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                OpponentPortrait(opponent, defeated = playerWon, height = artH)
            }
            Spacer(modifier = Modifier.height(12.dp))

            // ── Tlačítka ──────────────────────────────────────────────────────
            Row(Modifier.shrinkToWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!playerWon) {
                    ObsButton(
                        text     = s.campaignRetry,
                        modifier = Modifier.height(40.dp),
                        primary  = true,
                        fontSize = 12.sp,
                        paddingH = 20.dp,
                        onClick  = onRetry
                    )
                }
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
                if (playerWon && opponent.id == CampaignData.FINAL_BOSS) {
                    ObsButton(
                        text     = s.campaignFinale,
                        modifier = Modifier.height(40.dp),
                        primary  = true,
                        fontSize = 12.sp,
                        paddingH = 20.dp,
                        onClick  = { finale = true }
                    )
                }
                if (playerWon && onNextOpponent != null) {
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
        Image(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(24.dp))
        Text(value, color = color, fontFamily = ObsNum, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * Velký portrét soupeře ve stejném rámu jako v úvodu před bojem. [defeated] = po chvilce zešedne
 * a přes tvář se vypálí ohnivý šrám; po prohře zůstane barevný v krvavém rámu.
 */
@Composable
private fun OpponentPortrait(opponent: CampaignOpponent, defeated: Boolean, height: Dp) {
    val grey = remember(defeated) { Animatable(0f) }
    var slashed by remember(defeated) { mutableStateOf(false) }
    if (defeated) LaunchedEffect(Unit) { delay(350); slashed = true; grey.animateTo(1f, tween(450)) }
    Box(Modifier.size(height * 0.86f, height).forgedClaws(if (defeated) null else Color(0xFF5A1610)).padding(5.dp).clip(RoundedCornerShape(2.dp))) {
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
