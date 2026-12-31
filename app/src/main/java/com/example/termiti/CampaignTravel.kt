package com.example.termiti

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Tlačítko do další lokace: žhavé jako každá hlavní akce, navíc kolem něj dýchá záře. */
@Composable
internal fun NextLocationButton(next: CampaignLocation, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val s = LocalStrings.current
    val pulse = if (GameSettings.reduceMotion) remember { mutableFloatStateOf(0.8f) }
        else rememberInfiniteTransition(label = "dalsi").animateFloat(0.35f, 1f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "dalsi")
    ObsButton(
        s.campaignNextLocation, modifier.forgedGlow(Color(0xFFFFA23C), 18.dp) { pulse.value }, primary = true,
        fontSize = 12.sp, paddingH = 24.dp, subText = next.displayName, onClick = onClick
    )
}

/**
 * Přechod mezi lokacemi: obraz staré lokace se od středu propálí a pod ním je nová, pak vystoupí její název.
 * Klepnutí nejdřív dokončí animaci, podruhé vstoupí. Úvodní scénu nové lokace pustí až [CampaignLocationScreen].
 */
@Composable
internal fun LocationTravelScreen(from: CampaignLocation, to: CampaignLocation, onDone: () -> Unit) {
    val s = LocalStrings.current
    val burn  = remember { Animatable(0f) }
    val title = remember { Animatable(0f) }
    var skip by remember { mutableStateOf(GameSettings.reduceMotion) }
    LaunchedEffect(skip) {
        if (skip) { burn.snapTo(1f); title.animateTo(1f, tween(250)) }
        else {
            burn.animateTo(1f, tween(2100, delayMillis = 450, easing = CubicBezierEasing(.5f, 0f, .7f, 1f)))
            title.animateTo(1f, tween(700))
        }
    }
    val next = { if (title.value < 1f && !skip) skip = true else onDone() }
    BackHandler { next() }
    Box(Modifier.fillMaxSize().background(Color.Black).clickable(remember { MutableInteractionSource() }, null) { next() }) {
        Image(
            rememberNativePainter(locationSceneRes(from.id)), null, contentScale = ContentScale.Crop,
            colorFilter = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.45f) }) },
            modifier = Modifier.fillMaxSize().drawWithContent { drawContent(); drawRect(Color.Black, alpha = 0.25f + 0.35f * burn.value) }
        )
        val hole = remember { Path() }
        Image(
            rememberNativePainter(locationSceneRes(to.id)), null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
                .drawWithContent {
                    val p = burn.value
                    if (p >= 1f) { drawContent(); return@drawWithContent }
                    if (p <= 0f) return@drawWithContent
                    burnHole(hole, size, p)
                    clipPath(hole) { this@drawWithContent.drawContent() }
                    // Žhnoucí okraj: široký oranžový svit → tenká bílá hrana
                    val u = size.height / 400f
                    for ((w, c) in EMBER_EDGE) drawPath(hole, c, style = Stroke(w * u, join = StrokeJoin.Round), blendMode = BlendMode.Plus)
                }
                .graphicsLayer { val z = 1.12f - 0.12f * burn.value; scaleX = z; scaleY = z }
        )
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .graphicsLayer { alpha = title.value; translationY = (1f - title.value) * 18.dp.toPx() }
                .drawBehind { drawRect(Brush.verticalGradient(0f to Color.Transparent, .45f to Color(0xB0050308), 1f to Color(0xF0050308))) }
                .padding(start = 60.dp, end = 60.dp, top = 54.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(s.campaignChapterN.format(CampaignData.locations.indexOf(to) + 1), style = campaignNote(14.sp, BronzeLight).copy(letterSpacing = 3.sp))
            DialogTitle(to.displayName, Modifier.widthIn(min = 300.dp), fontSize = 28.sp)
            Text(to.displayDescription, style = campaignNote(14.sp, ObsText).copy(textAlign = TextAlign.Center))
            ObsButton(s.campaignEnter, Modifier.padding(top = 4.dp).height(42.dp), primary = true, fontSize = 13.sp, paddingH = 44.dp) { next() }
        }
    }
}

private val EMBER_EDGE = listOf(34f to Color(0x2EFF5A14), 16f to Color(0x55FF6A1C), 6f to Color(0xAAFF9A3C), 1.8f to Color(0xFFFFE9B8))

/** Propálená díra ve stupni [p] 0–1: kruh ze středu s roztřepeným okrajem, na konci větší než obrazovka. */
private fun burnHole(path: Path, size: Size, p: Float) {
    val r = hypot(size.width, size.height) / 2 * 1.32f * p
    path.reset()
    val n = 220
    for (i in 0 until n) {
        val a = (2 * PI * i / n).toFloat()
        val k = 1f + .10f * sin(3 * a + 1f + p) + .06f * sin(7 * a + 2.3f - 2 * p) + .035f * sin(17 * a + 5 * p) + .02f * sin(31 * a + 1.7f)
        val x = size.width / 2 + cos(a) * r * k; val y = size.height / 2 + sin(a) * r * k
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
}
