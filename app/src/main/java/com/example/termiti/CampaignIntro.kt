package com.example.termiti

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private val CiText = Color(0xFFEDE0C4)
private val CiGold = Color(0xFFD4A843)
private val CiRed  = Color(0xFFE59A86)

/**
 * Pravidla souboje pro hráče, složená z dat soupeře (nikdy ne ručně psaná, aby se nerozešla s laděním):
 * cíl stavby, menší startovní ruka a nevýhody hráče.
 */
internal fun campaignRules(o: CampaignOpponent, s: AppStrings): List<String> = buildList {
    add(if (o.winTarget >= 999) s.storyNoBuildWin.format(o.aiWinTarget) else s.storyBuildWin.format(o.winTarget, o.aiWinTarget))
    if (o.playerStartHandSize != 4) add(s.storyStartHand.format(o.playerStartHandSize))
    val h = o.playerHandicap
    fun res(r: ResourceType) = when (r) {
        ResourceType.MAGIC -> s.resMagic; ResourceType.ATTACK -> s.resAttack
        ResourceType.STONES -> s.resStone; ResourceType.CHAOS -> s.resChaos
    }.lowercase()
    val parts = buildList {
        fun put(name: String, v: Int) { if (v != 0) add("$name ${if (v < 0) "−" else "+"}${kotlin.math.abs(v)}") }
        put(s.castle.lowercase(), h.extraCastle); put(s.wall.lowercase(), h.extraWall)
        put(res(ResourceType.MAGIC), h.extraMagic); put(res(ResourceType.ATTACK), h.extraAttack); put(res(ResourceType.STONES), h.extraStones)
        h.extraMines.forEach { (r, v) -> put(s.storyMine.format(res(r)), v) }
    }
    if (parts.isNotEmpty()) add(s.storyHandicap.format(parts.joinToString(", ")))
}

/** Text příběhu v dialogu před bojem a po něm: neposouvá se, písmo se zmenší, dokud se nevejde celý. Rodič musí omezit výšku. */
@Composable
internal fun StoryText(text: String, modifier: Modifier = Modifier) = BasicText(
    text, modifier,
    autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 14.sp, stepSize = 0.25.sp),
    style = LocalTextStyle.current.merge(TextStyle(color = CiText, lineHeight = 1.32.em))
)

/** Úvod před bojem s příběhem ([CampaignOpponent.storyBefore]); klepnutí vedle nebo Zpět zavře. [preview] = jen text pro [CutsceneDebugScreen], bez scénky a zápisu postupu. */
@Composable
internal fun CampaignIntro(opponent: CampaignOpponent, onFight: () -> Unit, onDismiss: () -> Unit, onDebugWin: (() -> Unit)? = null, preview: Boolean = false) {
    val s = LocalStrings.current
    // Scénka před bojem se sama ukáže jednou, pak na tlačítko. Obrazy po výhře ukazuje jen CampaignResultScreen, před bojem by prozradily konec
    val scene = CAMPAIGN_SCENES[opponent.id].takeIf { !preview }
    var play by remember(opponent.id) { mutableStateOf(scene != null && !CampaignManager.isSeen(opponent.id)) }
    if (scene != null && play) {
        CampaignSceneScreen(opponent, scene) { CampaignManager.markSeen(opponent.id); play = false }
        return
    }
    val inT = remember { Animatable(0f) }
    LaunchedEffect(opponent.id) { inT.snapTo(0f); inT.animateTo(1f, tween(260)) }
    BackHandler(onBack = onDismiss)
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = inT.value }
            .background(Color(0xD9060409))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        val artH = (maxHeight - 190.dp).coerceIn(120.dp, 230.dp)
        DialogPanel(
            modifier = Modifier
                .widthIn(max = 700.dp).fillMaxWidth(0.88f)
                .graphicsLayer { val k = 0.96f + 0.04f * inT.value; scaleX = k; scaleY = k }
                .clickable(remember { MutableInteractionSource() }, null) {},
            horizontalPadding = 30.dp, bottomPadding = 20.dp
        ) {
            DialogTitle(opponent.displayName, fontSize = 22.sp, gradient = if (opponent.isBoss) TitleBlood else TitleGold)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                val shape = RoundedCornerShape(2.dp)
                Image(
                    painter = rememberNativePainter(avatarResId(opponent.portrait) ?: R.drawable.enemy_icon_1),
                    contentDescription = null, contentScale = ContentScale.Crop,
                    // kov rámu leží 3–7 dp od okraje (vně jsou jen drápy) – obrázek musí končit pod ním, ne za ním
                    modifier = Modifier.size(artH * 0.86f, artH)
                        .forgedClaws(if (opponent.isBoss) Color(0xFF5A1610) else null)
                        .padding(5.dp).clip(shape)
                        .drawWithContent {
                            drawContent()
                            drawRect(Brush.verticalGradient(0.6f to Color.Transparent, 1f to Color(0xB0000000)))
                        }
                )
                Column(Modifier.weight(1f).heightIn(max = artH + 6.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(opponent.displayTitle, color = CiGold, fontSize = 13.sp, fontStyle = FontStyle.Italic)
                    StoryText(opponent.storyBefore.orEmpty(), Modifier.weight(1f, fill = false))
                    campaignRules(opponent, s).forEachIndexed { i, r ->
                        Text(r, color = if (i == 0) DialogTextMuted else CiRed, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            // Nevejdou-li se, zmenší se celá řada stejně – jinak by přišlo zkrátka jen poslední Bojuj
            Row(Modifier.shrinkToWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                ObsButton(s.back.trim('←', ' '), Modifier.height(40.dp), fontSize = 13.sp, paddingH = 18.dp, onClick = onDismiss)
                if (scene != null) ObsButton(s.campaignScene, Modifier.height(40.dp), fontSize = 13.sp, paddingH = 18.dp) { play = true }
                if (onDebugWin != null && CampaignManager.debugWin) ObsButton(s.campaignDebugWin, Modifier.height(40.dp), textColor = CiRed, fontSize = 11.sp, paddingH = 12.dp, onClick = onDebugWin)
                ObsButton(s.campaignFight, Modifier.height(44.dp), primary = true, fontSize = 17.sp, paddingH = 32.dp, onClick = onFight)
            }
        }
    }
}
