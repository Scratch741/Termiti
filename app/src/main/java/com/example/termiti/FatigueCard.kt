package com.example.termiti

import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.foundation.Canvas
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

// ─── Únava: karta, která se líže z prázdného balíčku ─────────────────────────
// Není v cards.json ani v katalogu: nejde získat, zahrát ani odhodit. Vzniká v PlayerState.drawCards.

private const val FATIGUE_PREFIX = "FATIGUE"

/**
 * O kolik je každá další Únava silnější (−2, −4, −6…). S krokem 1 držela hra po vyprázdnění balíčků
 * 11–12 kol, s krokem 2 padne i hrad 60 nejpozději osmým líznutím.
 */
internal const val FATIGUE_STEP = 2

/** Únava za [amount] hradu – chová se jako past ([CardEffect.TrapOnDraw]), jen nejde do odhozených. */
/** Kolik hradu vzaly Únavy mezi poslední ukázanou ránou [shown] a tou ve stavu [now] (2, 4, 6…). */
internal fun fatigueOwed(shown: Int, now: Int): Int = (shown + FATIGUE_STEP..now step FATIGUE_STEP).sum()

internal fun fatigueCard(amount: Int) = Card(
    id = "${FATIGUE_PREFIX}_$amount", name = "Únava", description = "", cost = 0,
    effects = listOf(CardEffect.TrapOnDraw(CardEffect.AttackCastle(amount))),
    isPlaceholder = true, nameAccusative = "Únavu"
)

internal val Card.isFatigue: Boolean get() = id.startsWith(FATIGUE_PREFIX)

/** Líznutá Únava k ukázání; [fast] = jedna z více najednou (kratší výdrž). */
data class FatigueDraw(val amount: Int, val isMine: Boolean, val id: Long, val fast: Boolean = false)

/** Od líznutí do rozpadu karty na kouř, do zásahu hradu a pauza po něm. Bez animací karet zásah hned s rozpadem. */
private fun fatigueBurnMs(fast: Boolean) = if (fast) 750L else 1300L
internal fun fatigueHitMs(fast: Boolean) =
    fatigueBurnMs(fast) + if (GameSettings.cardEffects) (fatigueSwordHit(fast) * 1000).toLong() else 0L
internal fun fatigueAfterMs(fast: Boolean) = if (fast) 450L else 900L
private const val FATIGUE_FLY_MS = 560
private const val FATIGUE_BURN_MS = 700

private val AshBone = Color(0xFFE2D3AE)
private val DeadRed = Color(0xFF8E0F0A)

/** Líc karty 100×140 dp: kostěný rám a poškození napsané na prázdné kartě, kterou drží kostlivá ruka. */
@Composable
internal fun FatigueFace(amount: Int, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    val plain = PlatformTextStyle(includeFontPadding = false)
    Box(modifier.size(100.dp, 140.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF0B0A0C))) {
        // Výřez obrázku přiblížený na ruku s kartou; číslo leží ve stejné vrstvě, takže drží na místě
        Box(Modifier.offset(x = (-19).dp, y = (-1).dp).requiredSize(100.dp).graphicsLayer {
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f); scaleX = 1.28f; scaleY = 1.28f
        }) {
            Image(painterResource(R.drawable.art_unava), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.offset(x = 38.dp, y = 11.dp).size(40.dp, 36.dp).graphicsLayer { rotationZ = 20f }, contentAlignment = Alignment.Center) {
                val st = TextStyle(fontFamily = ObsNum, fontSize = if (amount > 9) 14.sp else 18.sp, fontWeight = FontWeight.ExtraBold, platformStyle = plain)
                Text("−$amount", color = Color(0x66000000), style = st, maxLines = 1, softWrap = false, modifier = Modifier.offset(0.7.dp, 0.9.dp))
                Text("−$amount", color = DeadRed, style = st, maxLines = 1, softWrap = false)
            }
        }
        rememberCardLayer(R.drawable.card_frame_fatigue)?.let {
            Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.Medium)
        }
        ArcCardName(s.fatigueName, Modifier.offset(y = 71.dp).fillMaxWidth().height(22.dp), fontSizeSp = 9f)
        Box(Modifier.offset(y = 93.dp).fillMaxWidth().height(34.dp).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            Text(
                parseCardDesc(s.fatigueDesc.format(amount)), color = AshBone, fontSize = 7.5.sp, textAlign = TextAlign.Center,
                style = LocalTextStyle.current.merge(TextStyle(lineHeight = 1.35.em, platformStyle = plain))
            )
        }
        Box(Modifier.offset(y = 129.5.dp).fillMaxWidth().height(9.dp), contentAlignment = Alignment.Center) {
            Text(s.fatigueNextLabel.format(amount + FATIGUE_STEP).uppercase(), color = Color(0xFFD0523F), maxLines = 1, softWrap = false,
                style = TextStyle(fontFamily = ObsNum, fontSize = 4.8.sp, fontWeight = FontWeight.Bold, platformStyle = plain))
        }
    }
}

/**
 * Líznutí Únavy: rub vyletí z prázdného balíčku doprostřed, otočí se, chvíli visí a pak se rozpadne
 * na černý kouř. Ten přeletí nad hrad, slije se v černý meč a probodne ho ([BattleFx.fatigueSword]);
 * zásah = [fatigueHitMs], stejně čeká GameViewModel.revealTraps.
 */
@Composable
internal fun FatigueOverlay(draw: FatigueDraw?, flight: FlightOverlayState, @DrawableRes oppBack: Int) {
    val first = remember { draw?.id }      // po otočení obrazovky se poslední karta nepřehrává znovu
    if (draw == null || draw.id == first) return
    key(draw.id) { FatigueFlight(draw, flight, if (draw.isMine) playerCardBackResId() else oppBack) }
}

@Composable
private fun FatigueFlight(draw: FatigueDraw, flight: FlightOverlayState, @DrawableRes back: Int) {
    var gone by remember { mutableStateOf(false) }
    if (gone) return
    val fx = LocalBattleFx.current
    val density = LocalDensity.current
    val natW = with(density) { 100.dp.toPx() }
    val natH = with(density) { 140.dp.toPx() }
    val from = remember { if (draw.isMine) ArenaDecks.mine else ArenaDecks.opponent }
    val to = remember { flight.target }
    if (from == null || to == null) return
    val fly = remember { Animatable(0f) }
    val hit = remember { Animatable(0f) }
    val burn = remember { Animatable(0f) }
    val mask = remember { BurnMask().also { it.set(0f) } }
    val endScale = to.width / natW * 1.3f
    LaunchedEffect(Unit) {
        launch { fly.animateTo(1f, tween(FATIGUE_FLY_MS, easing = FastOutSlowInEasing)) }
        delay(fatigueBurnMs(draw.fast))
        val w = natW * endScale; val h = natH * endScale
        val card = Rect(Offset(to.center.x - w / 2, to.center.y - h / 2), androidx.compose.ui.geometry.Size(w, h))
        if (fx?.fatigue(draw.isMine, draw.amount, draw.fast, card, FATIGUE_BURN_MS / 1000.0) != true) SoundManager.playFx(FxSnd.TEZKY, 0.8f)
        launch { hit.animateTo(1f, tween(260, easing = LinearEasing)) }
        burn.animateTo(1f, tween(FATIGUE_BURN_MS, easing = LinearEasing))
        gone = true
    }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .offset {
                    val p = fly.value
                    val shake = sin(hit.value * PI * 5).toFloat() * (1f - hit.value) * 5.dp.toPx()
                    val lift = sin(p * PI).toFloat() * 26.dp.toPx()
                    IntOffset(
                        (from.center.x + (to.center.x - from.center.x) * p - natW / 2 - flight.origin.x + shake).roundToInt(),
                        (from.center.y + (to.center.y - from.center.y) * p - natH / 2 - flight.origin.y - lift).roundToInt()
                    )
                }
                .requiredSize(100.dp, 140.dp)
                .graphicsLayer {
                    val p = fly.value
                    val s0 = from.width / natW
                    val k = (s0 + (endScale - s0) * p) * (1f + 0.07f * sin(hit.value * PI).toFloat())
                    scaleX = k; scaleY = k
                    rotationY = 180f * (1f - ((p - 0.3f) / 0.7f).coerceIn(0f, 1f))
                    cameraDistance = 14f * this.density
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    val v = burn.value
                    if (v > 0f) {
                        mask.set(v)
                        val dst = IntSize(size.width.roundToInt(), size.height.roundToInt())
                        drawImage(mask.cutI, dstSize = dst, blendMode = BlendMode.DstIn)
                        // místo žhavé hrany černá: karta uhnívá, nehoří
                        drawImage(mask.hotI, dstSize = dst, blendMode = BlendMode.SrcAtop, colorFilter = ColorFilter.tint(Color(0xFF07050A)))
                    }
                }
        ) {
            FatigueFace(draw.amount)
            // Rub leží navrchu, dokud je karta otočená zády
            CardBackArt(back, Modifier.fillMaxSize().graphicsLayer { alpha = if (fly.value < 0.65f) 1f else 0f })
        }
    }
}

/**
 * Kostěný obrys miniatury Únavy na prázdném balíčku: horní a dolní kosti z rámu karty v původním
 * poměru, boční se natáhnou; pruh se jménem a popisem (v této velikosti jen šmouha) se vynechá.
 */
@Composable
internal fun FatigueMiniFrame(modifier: Modifier = Modifier) {
    val frame = rememberCardLayer(R.drawable.card_frame_fatigue) ?: return
    Canvas(modifier) {
        val k = size.width / frame.width
        fun part(v0: Float, v1: Float, y0: Float, y1: Float) {
            val a = (v0 * frame.height).roundToInt(); val b = (v1 * frame.height).roundToInt()
            drawImage(frame, IntOffset(0, a), IntSize(frame.width, b - a), IntOffset(0, y0.roundToInt()),
                IntSize(size.width.roundToInt(), y1.roundToInt() - y0.roundToInt()), filterQuality = FilterQuality.Medium)
        }
        val top = MINI_TOP * frame.height * k; val bottom = size.height - (1 - MINI_BOTTOM) * frame.height * k
        part(0f, MINI_TOP, 0f, top)
        part(MINI_TOP, MINI_MID, top, bottom)
        part(MINI_BOTTOM, 1f, bottom, size.height)
    }
}
private const val MINI_TOP = 0.168f
private const val MINI_MID = 0.48f
private const val MINI_BOTTOM = 0.90f
