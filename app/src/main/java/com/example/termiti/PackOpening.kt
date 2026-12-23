package com.example.termiti

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// ============================================================
// PackOpening.kt
// Otevírání balíčku karet jako malý obřad ve třech dějstvích:
//
//   1. ZAPEČETĚNÝ BALÍČEK – hráč ho podržením „nabije": ze středu se šíří žhavé pukliny,
//      spára se rozevře, poloviny se rozestoupí a rozdrolí na oltář. Obsah se losuje až v tu chvíli; do té doby jde odejít a balíček zůstane.
//   2. ODHALOVÁNÍ – pět karet vyletí rubem nahoru. Podržením karta prozradí vzácnost
//      barvou záře, klepnutím se otočí. Čím vzácnější, tím delší a hlasitější otočka;
//      legendární zastaví ostatní karty, zatřese obrazovkou a rozsvítí ji.
//      Duplikát se promění v prach, který odletí do počítadla.
//   3. SOUHRN – co je nové, kolik prachu, postup sbírky, záruka legendární
//      a hlavně tlačítko „Otevřít další".
//
// Datová část (zásoba, losování, záruka) je v CardCollectionManager.
// ============================================================

private val PkGold  = Color(0xFFD4A843)
private val PkText  = Color(0xFFEDE0C4)
private val PkMuted = Color(0xFF9A8C78)
private val PkDust  = Color(0xFFB39DDB)
private val PkGreen = Color(0xFF6FCF73)

/** Barva vzácnosti pro záře, jiskry a paprsky. */
internal fun packRarityColor(r: Rarity) = when (r) {
    Rarity.COMMON    -> Color(0xFFBDBDBD)
    Rarity.RARE      -> Color(0xFF4A90D9)
    Rarity.EPIC      -> Color(0xFFB064E0)
    Rarity.LEGENDARY -> Color(0xFFF2C14E)
}

/** Barva světla: přičítá se ke studené kryptě, proto je zlatá teplejší (jinak táhne do žlutozelena). */
private fun packLight(r: Rarity) = if (r == Rarity.LEGENDARY) Color(0xFFF09A2E) else packRarityColor(r)

/** Jak dlouho se balíček drží, než se roztrhne. */
private const val HOLD_TO_OPEN_MS = 950

private fun android.view.View.tick()   = performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
private fun android.view.View.thump()  = performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
private fun android.view.View.strong() = performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)

// ─── Vzhled balíčku ───────────────────────────────────────────────────────────

/**
 * Balíček karet (pack_art.png) – výřez s průhledným pozadím, na výšku. Do čtvercového
 * místa se vejde na výšku (Fit), takže je užší než původní čtvercový obrázek.
 */
@Composable
internal fun PackVisual(modifier: Modifier = Modifier) {
    Image(
        painter            = painterResource(R.drawable.pack_art),
        contentDescription = null,
        contentScale       = ContentScale.Fit,
        modifier           = modifier
    )
}

// ─── Částicové efekty ─────────────────────────────────────────────────────────

private class Spark(val angle: Float, val speed: Float, val size: Float, val delay: Float)

private fun makeSparks(seed: Int, count: Int): List<Spark> {
    val r = Random(seed)
    return List(count) {
        Spark(
            angle = r.nextFloat() * 2f * PI.toFloat(),
            speed = 0.35f + r.nextFloat() * 0.65f,
            size  = 0.6f + r.nextFloat() * 0.9f,
            delay = r.nextFloat() * 0.18f
        )
    }
}

/** Měkká tečka světla – jiskry, žhavé jádro, prach. */
private val softDot by lazy {
    val n = 64
    android.graphics.Bitmap.createBitmap(IntArray(n * n) { i ->
        val d = minOf(1f, kotlin.math.hypot(i % n - n / 2f + .5f, i / n - n / 2f + .5f) / (n / 2f))
        ((1 - d) * (1 - d) * (1 + 2 * d) * 255).toInt().coerceIn(0, 255) shl 24 or 0xFFFFFF
    }, n, n, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
}
private val Ember = Color(0xFFFF8A3C)
private val Hot   = Color(0xFFFFE2B0)

/** Textura světla [img] se středem v [c], přičtená k tomu, co je pod ní. */
private fun DrawScope.light(img: ImageBitmap, c: Offset, w: Float, h: Float, color: Color, alpha: Float, rot: Float = 0f) {
    if (alpha <= 0.01f || w < 1f || h < 1f) return
    rotate(rot, c) {
        drawImage(img, dstOffset = IntOffset((c.x - w / 2).roundToInt(), (c.y - h / 2).roundToInt()), dstSize = IntSize(w.roundToInt(), h.roundToInt()),
            alpha = alpha.coerceIn(0f, 1f), colorFilter = ColorFilter.tint(color), blendMode = BlendMode.Plus)
    }
}

/** Paprsky z textury ve dvou vrstvách proti sobě – světlo se prolíná a nevypadá jako větrník. */
private fun DrawScope.rays(img: ImageBitmap, c: Offset, d: Float, color: Color, alpha: Float, spin: Float) {
    light(img, c, d, d, color, alpha, spin)
    light(img, c, d * 0.82f, d * 0.82f, color, alpha * 0.6f, 140f - spin * 1.6f)
}

/** Jiskry letící ze středu: žhavé čárky podél dráhy, padají a hasnou. [p] 0..1 = průběh. */
private fun DrawScope.drawSparks(sparks: List<Spark>, p: Float, maxRadius: Float, color: Color, c: Offset = center) {
    if (p <= 0f || p >= 1f) return
    val unit = 2.4.dp.toPx()
    fun at(s: Spark, t: Float): Offset {
        val dist = maxRadius * s.speed * (1f - (1f - t) * (1f - t) * (1f - t))
        return Offset(c.x + cos(s.angle) * dist, c.y + sin(s.angle) * dist + t * t * maxRadius * 0.34f)
    }
    for (s in sparks) {
        val t = ((p - s.delay) / (1f - s.delay)).coerceIn(0f, 1f)
        if (t <= 0f) continue
        val a = at(s, t); val b = at(s, (t - 0.035f).coerceAtLeast(0f)); val d = a - b
        val fade = (1f - t) * (1f - t); val r = unit * s.size
        val rot = Math.toDegrees(kotlin.math.atan2(d.y, d.x).toDouble()).toFloat()
        val len = d.getDistance() + r * 3f
        light(softDot, a, len * 1.5f, r * 4.5f, color, fade * 0.8f, rot)
        light(softDot, a, len, r * 1.5f, Hot, fade, rot)
    }
}

/** Uhlíky stoupající vzhůru z plochy [w]×[h] kolem [c]; [time] 0..1 dokola. */
private fun DrawScope.embers(seeds: List<Spark>, time: Float, c: Offset, w: Float, h: Float, color: Color, alpha: Float) {
    if (alpha <= 0.01f) return
    val unit = 2.dp.toPx()
    seeds.forEachIndexed { i, s ->
        val t = (time * (1 + i % 2) + s.angle / 6.2832f) % 1f
        val x = c.x + (s.speed - 0.675f) * 1.5f * w + sin(t * 7f + s.angle * 3f) * w * 0.04f
        val y = c.y + h * (0.45f - t * 1.05f)
        val a = alpha * sin(t * PI.toFloat()) * (0.7f + 0.3f * sin(t * 40f + s.angle * 9f))
        light(softDot, Offset(x, y), unit * s.size * 5f, unit * s.size * 5f, color, a * 0.7f)
        light(softDot, Offset(x, y), unit * s.size * 1.7f, unit * s.size * 1.7f, Hot, a)
    }
}

// ─── Roztržení balíčku ────────────────────────────────────────────────────────

/** Rozměr obrázku balíčku a spára, podél které puká (podíly šířky a výšky). */
private const val PACK_W = 446f
private const val PACK_H = 662f
private val SeamA = Offset(0.13f * PACK_W, 0.432f * PACK_H)
private val SeamB = Offset(0.89f * PACK_W, 0.518f * PACK_H)

/** Jeden úlomek: obrys v souřadnicích obrázku, těžiště, směr letu a otáčení. */
private class Shard(val path: Path, val c: Offset, val top: Boolean, val vel: Offset, val spin: Float, val tumble: Float)

/**
 * Rozdělí balíček na úlomky (Voroného buňky). Semínka jsou nad spárou a zrcadlově pod ní, takže
 * hranice obou polovin běží přesně žhavou spárou.
 */
private fun makeShards(seed: Int): List<Shard> {
    val r = Random(seed)
    val dir = (SeamB - SeamA) / (SeamB - SeamA).getDistance(); val nrm = Offset(dir.y, -dir.x)   // nahoru
    val mid = (SeamA + SeamB) / 2f
    val half = listOf(-150f to 45f, -20f to 60f, 125f to 50f, -120f to 165f, 15f to 185f, 150f to 175f, -50f to 285f, 95f to 290f)
        .map { (u, v) -> (u + r.nextFloat() * 40f - 20f) to (v + r.nextFloat() * 30f - 15f) }
    val pts = half.map { (u, v) -> mid + dir * u + nrm * v } + half.map { (u, v) -> mid + dir * u - nrm * v }
    return pts.mapIndexed { i, p ->
        var poly = listOf(Offset(0f, 0f), Offset(PACK_W, 0f), Offset(PACK_W, PACK_H), Offset(0f, PACK_H))
        for ((j, q) in pts.withIndex()) if (j != i) {
            val m = (p + q) / 2f; val n = q - p
            fun side(o: Offset) = (o.x - m.x) * n.x + (o.y - m.y) * n.y
            poly = poly.indices.flatMap { k ->
                val a = poly[k]; val b = poly[(k + 1) % poly.size]; val sa = side(a); val sb = side(b)
                val cut = if ((sa > 0f) != (sb > 0f)) a + (b - a) * (sa / (sa - sb)) else null
                listOfNotNull(a.takeIf { sa <= 0f }, cut)
            }
            if (poly.isEmpty()) break
        }
        val c = if (poly.isEmpty()) p else poly.fold(Offset.Zero) { a, b -> a + b } / poly.size.toFloat()
        val out = c - mid
        Shard(Path().apply { poly.forEachIndexed { k2, o -> if (k2 == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() }, c, i < half.size,
            Offset(out.x * 0.75f + (r.nextFloat() - .5f) * 90f, 0f), (r.nextFloat() - .5f) * 170f, r.nextFloat() * 9f)
    }
}

/** Poloviny se rozestoupí (0–[SPLIT_S]), pak se drolí a kusy padají na oltář. Celé trvá [SHATTER_S] sekund. */
private const val SPLIT_S = 0.38f
private const val SHATTER_S = 2.1f
/** Deska oltáře pod středem balíčku (podíl výšky obrazovky). */
private const val ALTAR_DY = 0.35f

/** Kusy balíčku. [t] sekundy od roztržení, [c] střed, [h] výška balíčku, [floor] výška desky oltáře. */
private fun DrawScope.drawShards(img: ImageBitmap, shards: List<Shard>, t: Float, c: Offset, h: Float, floor: Float) {
    val k = h / PACK_H
    val open = (t / SPLIT_S).coerceIn(0f, 1f).let { 1f - (1f - it) * (1f - it) }
    val mid = (SeamA + SeamB) / 2f
    val floorU = (floor - c.y) / k + PACK_H / 2
    val g = 1700f
    for (s in shards) {
        val dir = if (s.top) -1f else 1f
        val lift = (if (s.top) 95f else 42f) * open
        // Drolí se od spáry ke krajům; každý kus se uvolní zvlášť
        val f = (t - SPLIT_S * 0.8f - (s.c - mid).getDistance() / 1100f).coerceAtLeast(0f)
        val from = s.c + Offset(dir * -0.16f * lift, dir * lift)
        val land = floorU + s.tumble * 5f - 28f                       // kusy neleží v jedné řadě
        val fall = kotlin.math.sqrt((2f * (land - from.y).coerceAtLeast(0f)) / g)
        val air = minOf(f, fall); val rest = f - air
        val bounce = if (rest in 0.0001f..0.2f) sin(rest / 0.2f * PI.toFloat()) * 16f else 0f
        val pos = Offset(from.x + s.vel.x * (air + minOf(rest, 0.2f) * 0.5f), from.y + 0.5f * g * air * air - bounce)
        // Vychladnou a rozpadnou se na prach
        val a = 1f - ((rest - 0.22f) / 0.45f).coerceIn(0f, 1f)
        if (a <= 0.01f) continue
        val lie = (rest / 0.1f).coerceIn(0f, 1f)
        withTransform({
            translate(c.x + (pos.x - PACK_W / 2) * k, c.y + (pos.y - PACK_H / 2) * k)
            rotate(s.spin * air + dir * open * 4f, Offset.Zero)
            scale(k * (1f - 0.12f * lie), k * (1f - 0.35f * lie), Offset.Zero)
            translate(-s.c.x, -s.c.y)
            clipPath(s.path)
        }) { drawImage(img, dstSize = IntSize(PACK_W.toInt(), PACK_H.toInt()), alpha = a) }
    }
}

// ─── Hlavní překryv ───────────────────────────────────────────────────────────

/** Let prachu z duplikátní karty do počítadla. */
private class DustFlight(val slot: Int, val amount: Int, val progress: Animatable<Float, *>)

/**
 * Celoobrazovkové otevírání balíčků ze zásoby. Zůstává otevřené, dokud hráč otevírá
 * další balíčky; [onProfileChanged] se volá po každé změně profilu (otevření, koupě).
 */
@Composable
fun PackOpeningOverlay(allCards: List<Card>, onProfileChanged: () -> Unit, onClose: () -> Unit) {
    val s       = LocalStrings.current
    val view    = LocalView.current
    val density = LocalDensity.current
    val scope   = rememberCoroutineScope()

    var packKey   by remember { mutableIntStateOf(0) }                 // nový balíček = nové animace
    var result    by remember { mutableStateOf<PackResult?>(null) }    // null = balíček je zapečetěný
    val requested = remember { mutableStateListOf<Int>() }             // karty, které se mají otočit
    val settled   = remember { mutableStateListOf<Int>() }             // karty s dokončenou otočkou
    var focus     by remember { mutableStateOf<Int?>(null) }           // epická/legendární právě v obřadu
    var packsLeft by remember { mutableIntStateOf(CardCollectionManager.unopenedPacks()) }
    var dustTotal by remember { mutableIntStateOf(0) }                 // prach získaný za celé otevírání
    var revealingAll by remember { mutableStateOf(false) }
    val flights   = remember { mutableStateListOf<DustFlight>() }

    val backdrop  = remember { Animatable(0f) }
    val flash     = remember { Animatable(0f) }    // roztržení balíčku
    val shatter   = remember { Animatable(SHATTER_S) }   // sekundy od roztržení (konec = nic se nekreslí)
    val shards    = remember(packKey) { makeShards(packKey * 17 + 5) }
    val burstSparks = remember(packKey) { makeSparks(packKey * 7 + 3, 26) }
    val raysTex   = rememberSharedTexture(R.drawable.pack_paprsky)
    val crackTex  = rememberSharedTexture(R.drawable.pack_puklina)
    val smokeTex  = listOf(rememberSharedTexture(R.drawable.fx_kour1), rememberSharedTexture(R.drawable.fx_kour3))
    val goldFlash = remember { Animatable(0f) }    // legendární karta
    var goldSlot by remember { mutableIntStateOf(0) }   // odkud zlaté světlo vychází
    val shake     = remember { Animatable(0f) }
    val exit      = remember { Animatable(0f) }    // odlet karet před dalším balíčkem

    LaunchedEffect(Unit) { backdrop.animateTo(1f, tween(260)) }

    val cards      = result?.cards.orEmpty()
    val allSettled = result != null && settled.size == cards.size

    fun close() { SoundManager.playMenuTap(); onClose() }

    fun openPack() {
        val r = CardCollectionManager.openStoredPack(allCards)
        if (r == null) { onClose(); return }
        packsLeft = CardCollectionManager.unopenedPacks()
        onProfileChanged()
        SoundManager.playPackCrack(3)
        view.thump()
        result = r
        scope.launch { shatter.snapTo(0f); shatter.animateTo(SHATTER_S, tween((SHATTER_S * 1000).toInt(), easing = LinearEasing)) }
        scope.launch {
            // Puknutí: krátké světlo ze spáry a lehké trhnutí, žádný výbuch
            SoundManager.playPackOpen()
            view.strong()
            launch { flash.snapTo(1f); flash.animateTo(0f, tween(420, easing = LinearOutSlowInEasing)) }
            shake.snapTo(0.22f); shake.animateTo(0f, tween(260))
        }
    }

    fun nextPack(buyFirst: Boolean) {
        if (buyFirst) {
            if (!CardCollectionManager.buyPacks(1)) return
            SoundManager.playPackBuy()
            packsLeft = CardCollectionManager.unopenedPacks()
            onProfileChanged()
        }
        scope.launch {
            exit.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
            result = null
            requested.clear(); settled.clear(); flights.clear()
            focus = null; revealingAll = false
            packKey++
            exit.snapTo(0f)
        }
    }

    fun requestReveal(i: Int) {
        if (focus == null && i !in requested) requested.add(i)
    }

    fun revealAll() {
        val r = result ?: return
        if (revealingAll) return
        revealingAll = true
        val key = packKey
        scope.launch {
            // Od nejběžnější po nejvzácnější – to nejlepší nakonec
            val order = r.cards.indices.filter { it !in requested }.sortedBy { r.cards[it].card.rarity.ordinal }
            for (i in order) {
                snapshotFlow { focus }.first { it == null }
                if (packKey != key) return@launch
                if (i in requested) continue
                requested.add(i)
                when (r.cards[i].card.rarity) {
                    Rarity.COMMON -> delay(190)
                    Rarity.RARE   -> delay(340)
                    else          -> snapshotFlow { i in settled }.first { it }
                }
            }
        }
    }

    // Zpět: zapečetěný balíček jde opustit (zůstane v zásobě), rozdané karty se nejdřív dootáčí
    BackHandler {
        when {
            result == null -> close()
            allSettled     -> close()
            else           -> revealAll()
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Color.Black.copy(alpha = backdrop.value)) }
            // pohltí klepnutí, ať nepropadnou do obchodu pod překryvem
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
    ) {
        val W = maxWidth
        val H = maxHeight
        var rootTopLeft  by remember { mutableStateOf(Offset.Zero) }
        var dustChipPos  by remember { mutableStateOf(Offset.Unspecified) }

        // Krypta s oltářem; při odhalování ustoupí do tmy, aby vynikly karty
        val sceneDim by animateFloatAsState(if (result == null) 0f else 0.45f, tween(700), label = "scene")
        Image(
            painterResource(R.drawable.pack_pozadi), null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = backdrop.value }
                .drawWithContent { drawContent(); drawRect(Color.Black.copy(alpha = sceneDim)) }
        )
        val packSize = minOf(H * 0.70f, 270.dp)

        // Rozměry vějíře karet
        val n       = cards.size.coerceAtLeast(1)
        val gap     = 16.dp
        val cardSc  = minOf(1.3f, (W - 72.dp) / (100.dp * n + gap * (n - 1)), (H * 0.46f) / 140.dp)
        val slotW   = 100.dp * cardSc + gap
        val rowDy   = -H * 0.06f

        Box(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { rootTopLeft = it.boundsInRoot().topLeft }
                .graphicsLayer {
                    // otřes obrazovky (roztržení, legendární karta)
                    val a = if (GameSettings.reduceMotion) 0f else shake.value
                    translationX = sin(a * 46f) * a * 14.dp.toPx()
                    translationY = cos(a * 39f) * a * 9.dp.toPx()
                }
        ) {
            // ── 1. Zapečetěný balíček ─────────────────────────────────────────
            if (result == null) {
                key(packKey) {
                    SealedPack(
                        size     = packSize,
                        modifier = Modifier.align(Alignment.Center).offset(y = -H * 0.03f),
                        onOpen   = { openPack() }
                    )
                }
                Text(
                    s.packHoldHint.uppercase(),
                    style = obsLabelStyle(11.sp, ObsText, letterSpacing = 1.5.sp).copy(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, Offset(0f, 2f), 6f)),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp)
                )
                ObsButton(
                    text     = s.back2.uppercase(),
                    modifier = Modifier.align(Alignment.TopStart).padding(start = 18.dp, top = 12.dp).width(96.dp).height(30.dp),
                    fontSize = 11.sp,
                    onClick  = { onClose() }
                )
            }

            // Světlo a kouř z roztrženého balíčku (za kartami)
            Canvas(Modifier.fillMaxSize()) {
                val t = shatter.value
                if (t >= SHATTER_S) return@Canvas
                val c = Offset(size.width / 2, size.height / 2 - (H * 0.03f).toPx()); val h = packSize.toPx()
                val open = (t / SPLIT_S).coerceIn(0f, 1f)
                val fade = (1f - (t - SPLIT_S * 0.6f) / 1.0f).coerceIn(0f, 1f).let { it * it }
                rays(raysTex, c, h * (1.6f + 0.35f * open), Ember, 0.95f * fade, t * 14f)
                light(softDot, c, h * 2.2f, h * 2.0f, Ember, 0.7f * fade)
                // Jádro mezi polovinami, odkud vyjíždějí karty
                light(softDot, c, h * 1.25f, h * (0.25f + 0.45f * open), Hot, 0.75f * fade * open)
                // Prach u oltáře, jak na něj dopadají kusy
                val q = ((t - 0.75f) / 1.3f).coerceIn(0f, 1f)
                if (q > 0f && q < 1f) for (i in 0 until 4) {
                    val w = (h * (0.4f + 0.35f * q)).roundToInt(); val hh = (w * 0.42f).roundToInt()
                    val x = c.x + (i - 1.5f) * h * (0.24f + 0.12f * q); val y = c.y + (H * ALTAR_DY).toPx() - q * h * 0.05f
                    drawImage(smokeTex[i % 2], dstOffset = IntOffset((x - w / 2).roundToInt(), (y - hh / 2).roundToInt()), dstSize = IntSize(w, hh),
                        alpha = 0.34f * sin(q * PI.toFloat()), colorFilter = ColorFilter.tint(Color(0xFF7A6458), BlendMode.Modulate))
                }
            }

            // ── 2. Odhalování karet ───────────────────────────────────────────
            result?.let { r ->
                val legendaryFocus = focus?.let { r.cards.getOrNull(it)?.card?.rarity == Rarity.LEGENDARY } == true
                r.cards.forEachIndexed { i, gain ->
                    key(packKey, i) {
                        PackCard(
                            gain      = gain,
                            index     = i,
                            count     = r.cards.size,
                            scale     = cardSc,
                            slotDx    = slotW * (i - (r.cards.size - 1) / 2f),
                            modifier  = Modifier.align(Alignment.Center).offset(y = rowDy),
                            requested = i in requested,
                            locked    = focus != null,
                            dimmed    = legendaryFocus && focus != i,
                            exit      = { exit.value },
                            exitDrop  = H * 0.7f,
                            onTap     = { requestReveal(i) },
                            onFocus   = { on -> focus = if (on) i else null },
                            onLegendaryFlash = {
                                view.strong(); goldSlot = i
                                scope.launch { goldFlash.snapTo(0.8f); goldFlash.animateTo(0f, tween(900)) }
                                scope.launch { shake.snapTo(1f); shake.animateTo(0f, tween(620)) }
                            },
                            onSettled = {
                                if (i !in settled) settled.add(i)
                                if (gain.isDuplicate && gain.dustGained > 0) {
                                    val key = packKey
                                    scope.launch {
                                        delay(420)   // nejdřív ať je vidět, co to bylo
                                        if (packKey != key) return@launch
                                        val f = DustFlight(i, gain.dustGained, Animatable(0f))
                                        flights.add(f)
                                        SoundManager.playPackDust()
                                        f.progress.animateTo(1f, tween(760, easing = FastOutSlowInEasing))
                                        flights.remove(f)
                                        dustTotal += f.amount
                                    }
                                }
                            }
                        )
                    }
                }

                // Let prachu z duplikátů do počítadla
                if (flights.isNotEmpty() && dustChipPos != Offset.Unspecified) {
                    Canvas(Modifier.fillMaxSize().zIndex(30f)) {
                        val target = dustChipPos - rootTopLeft
                        for (f in flights) {
                            val start = Offset(
                                size.width / 2f + (slotW * (f.slot - (r.cards.size - 1) / 2f)).toPx(),
                                size.height / 2f + rowDy.toPx() + 30.dp.toPx()
                            )
                            val ctrl = Offset((start.x + target.x) / 2f, minOf(start.y, target.y) - 70.dp.toPx())
                            val p = f.progress.value
                            for (k in 0 until 12) {
                                val t = (p * 1.45f - k * 0.04f).coerceIn(0f, 1f)
                                if (t <= 0f || t >= 1f) continue
                                val u = 1f - t
                                val pos = Offset(
                                    u * u * start.x + 2 * u * t * ctrl.x + t * t * target.x + sin(k * 2.1f + t * 9f) * 6.dp.toPx() * u,
                                    u * u * start.y + 2 * u * t * ctrl.y + t * t * target.y + cos(k * 1.7f + t * 7f) * 6.dp.toPx() * u
                                )
                                val a = minOf(1f, t * 5f) * (1f - t * 0.35f)
                                light(softDot, pos, 13.dp.toPx() * (1f - 0.4f * t), 13.dp.toPx() * (1f - 0.4f * t), PkDust, 0.75f * a)
                                light(softDot, pos, 4.dp.toPx(), 4.dp.toPx(), Color.White, a)
                            }
                        }
                    }
                }
            }

            // Poloviny balíčku, padající kusy a uhlíky (před kartami)
            Canvas(Modifier.fillMaxSize().zIndex(25f)) {
                val t = shatter.value
                if (t >= SHATTER_S) return@Canvas
                val c = Offset(size.width / 2, size.height / 2 - (H * 0.03f).toPx()); val h = packSize.toPx() * 1.1f
                val open = (t / SPLIT_S).coerceIn(0f, 1f)
                // Žhavé světlo prosvítá spárou, než se poloviny rozestoupí
                val seam = sin(open * PI.toFloat())
                val slope = Math.toDegrees(kotlin.math.atan2(SeamB.y - SeamA.y, SeamB.x - SeamA.x).toDouble()).toFloat()
                light(softDot, c, h * 1.2f, h * 0.16f * (1f + open), Hot, seam, slope)
                light(softDot, c, h * 1.5f, h * 0.45f * (1f + open), Ember, 0.7f * seam, slope)
                drawShards(crackTex, shards, t, c, h, c.y + (H * ALTAR_DY).toPx())
                // Pár jisker ze spáry a uhlíky, které po balíčku stoupají vzhůru
                drawSparks(burstSparks.subList(0, 12), t / 1.1f, h * 0.55f, Ember, c)
                val p = (t / SHATTER_S).coerceIn(0f, 1f)
                embers(burstSparks, p * 0.8f, c, h * 0.8f, h * 0.9f, Ember, sin(p * PI.toFloat()))
            }

            // ── Horní lišta: zbývající balíčky + prach ─────────────────────────
            Row(
                Modifier.align(Alignment.TopEnd).padding(end = 18.dp, top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment     = Alignment.CenterVertically
            ) {
                if (result != null || dustTotal > 0) {
                    val shownDust by animateIntAsState(dustTotal, tween(500), label = "dust")
                    val pulse = remember { Animatable(1f) }
                    LaunchedEffect(dustTotal) {
                        if (dustTotal > 0) { pulse.snapTo(1.28f); pulse.animateTo(1f, spring(dampingRatio = 0.45f)) }
                    }
                    Row(
                        Modifier
                            .onGloballyPositioned { dustChipPos = it.boundsInRoot().center }
                            .graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }
                            .height(30.dp)
                            .forgedPlate()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                        verticalAlignment     = Alignment.CenterVertically
                    ) {
                        Image(painterResource(R.drawable.dust_icon), null, Modifier.size(14.dp))
                        Text("+$shownDust", style = obsLabelStyle(13.sp, PkDust))
                    }
                }
                Row(
                    Modifier.height(30.dp).forgedPlate().padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Image(painterResource(R.drawable.card_icon), null, Modifier.size(14.dp))
                    Text("× $packsLeft", style = obsLabelStyle(13.sp, ObsText))
                }
            }

            // ── 3. Spodní část: nápověda / souhrn ─────────────────────────────
            result?.let { r ->
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 12.dp)
                        .graphicsLayer { alpha = 1f - exit.value },
                    contentAlignment = Alignment.Center
                ) {
                    if (!allSettled) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment     = Alignment.CenterVertically
                        ) {
                            Text(s.packTapHint, style = obsLabelStyle(10.sp, ObsTextMuted, letterSpacing = 0.8.sp).copy(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, Offset(0f, 2f), 6f)))
                            if (!revealingAll && requested.size < r.cards.size) {
                                ObsButton(
                                    text     = s.packRevealAll,
                                    modifier = Modifier.width(130.dp).height(32.dp),
                                    fontSize = 11.sp,
                                    onClick  = { revealAll() }
                                )
                            }
                        }
                    } else {
                        PackSummary(
                            result    = r,
                            allCards  = allCards,
                            packsLeft = packsLeft,
                            onNext    = { nextPack(buyFirst = false) },
                            onBuyNext = { nextPack(buyFirst = true) },
                            onDone    = { close() }
                        )
                    }
                }
            }
        }

        // Prosvitnutí při puknutí: krátké a teplý, hasne od krajů
        Canvas(Modifier.fillMaxSize()) {
            val a = flash.value
            if (a > 0.01f) drawRect(
                Brush.radialGradient(
                    0f to Color(0xFFFFD49A).copy(alpha = a * 0.38f), 0.35f to Color(0xFFFF9A48).copy(alpha = a * 0.16f), 1f to Color(0x00FF8A3C),
                    center = Offset(size.width / 2f, size.height / 2f - with(density) { (H * 0.03f).toPx() }), radius = size.maxDimension * 0.45f
                ), blendMode = BlendMode.Plus
            )
        }
        // Legendární karta: zlaté světlo zalije kryptu
        Canvas(Modifier.fillMaxSize()) {
            val a = goldFlash.value
            if (a > 0.01f) {
                val c = Offset(size.width / 2 + (slotW * (goldSlot - (n - 1) / 2f)).toPx(), size.height / 2 + rowDy.toPx())
                drawRect(Brush.radialGradient(listOf(Color(0xFFFFC46A).copy(alpha = a * 0.5f), Color(0xFFC87820).copy(alpha = a * 0.3f), Color(0x00C87820)), c, size.maxDimension * 0.75f), blendMode = BlendMode.Plus)
                rays(raysTex, c, size.maxDimension * 1.7f, Color(0xFFF0A040), a * 0.75f, a * 30f)
            }
        }
    }
}

// ─── Zapečetěný balíček ───────────────────────────────────────────────────────

/**
 * Balíček uprostřed obrazovky. Podržením se nabíjí (třes, záře, prstenec postupu);
 * při puštění se nabití vrací. Po naplnění zavolá [onOpen] – jednou.
 */
@Composable
private fun SealedPack(size: Dp, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    val view = LocalView.current
    var holding by remember { mutableStateOf(false) }
    var opened  by remember { mutableStateOf(false) }
    val charge  = remember { Animatable(0f) }
    val enter   = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        enter.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow))
    }
    LaunchedEffect(holding) {
        if (opened) return@LaunchedEffect
        if (holding) {
            val left = ((1f - charge.value) * HOLD_TO_OPEN_MS).toInt().coerceAtLeast(1)
            charge.animateTo(1f, tween(left, easing = LinearEasing))
            if (charge.value >= 1f && !opened) { opened = true; onOpen() }
        } else {
            charge.animateTo(0f, tween(280))
        }
    }
    // Kov pod tlakem zní po celou dobu držení, ve čtvrtinách pukne kus obalu
    LaunchedEffect(holding) { if (holding && !opened) SoundManager.startPackCharge(charge.value) else SoundManager.stopPackCharge() }
    DisposableEffect(Unit) { onDispose { SoundManager.stopPackCharge() } }
    val jolt = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        snapshotFlow { (charge.value * 4f).toInt().coerceAtMost(3) }
            .distinctUntilChanged()
            .collect { step ->
                if (step in 1..3 && holding) { SoundManager.playPackCrack(step); view.tick(); launch { jolt.snapTo(1f); jolt.animateTo(0f, tween(220)) } }
            }
    }

    val raysTex  = rememberSharedTexture(R.drawable.pack_paprsky)
    val crackTex = rememberSharedTexture(R.drawable.pack_puklina)
    val emberSeeds = remember { makeSparks(11, 26) }
    val inf = rememberInfiniteTransition(label = "pack")
    val breathe by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breathe")
    val wobble  by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(55, easing = LinearEasing), RepeatMode.Reverse), label = "wobble")
    val spin    by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(40000, easing = LinearEasing)), label = "spin")
    val rise    by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "rise")

    Box(
        modifier
            .size(size)
            .pointerInput(Unit) {
                detectTapGestures(onPress = { holding = true; tryAwaitRelease(); holding = false })
            },
        contentAlignment = Alignment.Center
    ) {
        val c = charge.value
        // Žár za balíčkem; paprsky prorážejí, až když obal puká
        Canvas(Modifier.requiredSize(size * 2.2f)) {
            val h = size.toPx()
            light(softDot, center, h * 1.9f, h * 1.9f, Ember, 0.22f + 0.08f * breathe + 0.45f * c)
            rays(raysTex, center, h * (1.5f + 0.7f * c), Ember, ((c - 0.12f) * 1.1f).coerceIn(0f, 0.95f), spin)
        }
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val e  = enter.value
                val sc = (0.55f + 0.45f * e) * (1f + 0.012f * breathe + 0.09f * c + 0.03f * jolt.value)
                scaleX = sc; scaleY = sc
                alpha  = e.coerceIn(0f, 1f)
                translationY = (1f - e) * -60.dp.toPx() - 4.dp.toPx() * breathe * (1f - c)
                translationX = wobble * (c * c * 4.dp.toPx() + jolt.value * 3.dp.toPx())
                rotationZ    = wobble * (c * c * 1.6f + jolt.value * 1.2f)
            }
        ) {
            PackVisual(Modifier.fillMaxSize())
            // Pukliny se šíří ze středu ven s tím, jak hráč drží
            Image(
                bitmap = crackTex, contentDescription = null, contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen; alpha = (c * 5f).coerceIn(0f, 1f) }
                    .drawWithContent {
                        if (c <= 0.005f) return@drawWithContent
                        drawContent()
                        val r = this.size.height * (0.10f + 0.62f * c)
                        drawRect(Brush.radialGradient(0f to Color.Black, 0.62f to Color.Black, 1f to Color.Transparent, center = center, radius = r), blendMode = BlendMode.DstIn)
                    }
            )
        }
        // Uhlíky z puklin
        Canvas(Modifier.requiredSize(size * 1.3f)) { embers(emberSeeds, rise, center, size.toPx() * 0.6f, size.toPx(), Ember, 0.25f + 0.75f * c) }
    }
}

// ─── Jedna karta ve vějíři ────────────────────────────────────────────────────

/**
 * Karta z balíčku: přiletí rubem nahoru, podržením napoví vzácnost září, po vyžádání
 * ([requested]) se otočí obřadem podle vzácnosti a zavolá [onSettled].
 *
 * @param locked právě probíhá obřad jiné (epické/legendární) karty – klepnutí se ignoruje
 * @param dimmed probíhá obřad legendární karty a tahle ustupuje do pozadí
 */
@Composable
private fun PackCard(
    gain: CardGain,
    index: Int,
    count: Int,
    scale: Float,
    slotDx: Dp,
    modifier: Modifier,
    requested: Boolean,
    locked: Boolean,
    dimmed: Boolean,
    /** Průběh odletu před dalším balíčkem (0..1) – čte se až ve vrstvě, ne při skládání. */
    exit: () -> Float,
    exitDrop: Dp,
    onTap: () -> Unit,
    onFocus: (Boolean) -> Unit,
    onLegendaryFlash: () -> Unit,
    onSettled: () -> Unit
) {
    val s      = LocalStrings.current
    val view   = LocalView.current
    val rarity = gain.card.rarity
    val color  = packLight(rarity)

    val enter = remember { Animatable(0f) }
    val flip  = remember { Animatable(0f) }      // 0 = rub, 180 = líc
    val lift  = remember { Animatable(1f) }      // zvětšení při obřadu
    val glow  = remember { Animatable(0f) }
    val burst = remember { Animatable(0f) }      // jiskry a prstenec
    val rays  = remember { Animatable(0f) }      // paprsky za legendární kartou
    val badge = remember { Animatable(0f) }      // štítek NOVÁ / prach
    var holding    by remember { mutableStateOf(false) }
    var inCeremony by remember { mutableStateOf(false) }
    var settled    by remember { mutableStateOf(false) }

    val sparks = remember {
        makeSparks(seed = index * 31 + gain.card.id.hashCode(), count = when (rarity) {
            Rarity.COMMON -> 0; Rarity.RARE -> 14; Rarity.EPIC -> 34; Rarity.LEGENDARY -> 64
        })
    }

    // Přílet ze středu (z roztrženého balíčku), karty postupně
    LaunchedEffect(Unit) {
        delay(300L + 95L * index)      // vyjíždějí mezi polovinami balíčku
        SoundManager.playCardDraw()
        enter.animateTo(1f, tween(430, easing = FastOutSlowInEasing))
    }

    // Obřad otočení
    LaunchedEffect(requested) {
        if (!requested || settled) return@LaunchedEffect
        when (rarity) {
            Rarity.COMMON -> {
                SoundManager.playPackFlip()
                flip.animateTo(180f, tween(300, easing = FastOutSlowInEasing))
                SoundManager.playPackReveal(0)
                glow.animateTo(0.20f, tween(220))
            }
            Rarity.RARE -> {
                SoundManager.playPackFlip()
                coroutineScope {
                    launch { glow.animateTo(1f, tween(380)) }
                    launch { flip.animateTo(180f, tween(380, easing = FastOutSlowInEasing)) }
                }
                SoundManager.playPackReveal(1)
                view.tick()
                launch { burst.snapTo(0f); burst.animateTo(1f, tween(700, easing = LinearOutSlowInEasing)) }
                glow.animateTo(0.42f, tween(500))
            }
            Rarity.EPIC -> {
                inCeremony = true; onFocus(true)
                SoundManager.playPackAnticipation(legendary = false)
                coroutineScope {
                    launch { lift.animateTo(1.15f, tween(320, easing = FastOutSlowInEasing)) }
                    launch { glow.animateTo(1f, tween(320)) }
                }
                SoundManager.playPackFlip()
                flip.animateTo(180f, tween(460, easing = FastOutSlowInEasing))
                SoundManager.playPackReveal(2)
                view.thump()
                launch { burst.snapTo(0f); burst.animateTo(1f, tween(950, easing = LinearOutSlowInEasing)) }
                delay(260)
                inCeremony = false; onFocus(false)
                launch { glow.animateTo(0.80f, tween(600)) }
                lift.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
            }
            Rarity.LEGENDARY -> {
                inCeremony = true; onFocus(true)
                // Napětí: karta stoupá, třese se, rozhoří se paprsky
                SoundManager.playPackAnticipation(legendary = true)
                coroutineScope {
                    launch { lift.animateTo(1.26f, tween(660, easing = FastOutSlowInEasing)) }
                    launch { glow.animateTo(1.15f, tween(660)) }
                    launch { rays.animateTo(1f, tween(660)) }
                }
                delay(120)
                SoundManager.playPackFlip()
                val flipJob = launch { flip.animateTo(180f, tween(580, easing = FastOutSlowInEasing)) }
                delay(290)              // v půlce otočky, když se karta ukáže lícem
                onLegendaryFlash()
                SoundManager.playPackReveal(3)
                // jiskry běží dál samy (1,5 s) – obřad na ně nečeká
                launch { burst.snapTo(0f); burst.animateTo(1f, tween(1500, easing = LinearOutSlowInEasing)) }
                flipJob.join()
                delay(780)              // nechat ji chvíli zářit
                inCeremony = false; onFocus(false)
                launch { rays.animateTo(0.42f, tween(700)) }
                launch { glow.animateTo(0.95f, tween(700)) }
                lift.animateTo(1.05f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow))
            }
        }
        settled = true
        onSettled()
        if (gain.isNew || gain.isDuplicate) {
            badge.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
        }
    }

    val inf = rememberInfiniteTransition(label = "card")
    val phase  by inf.animateFloat(0f, 2f * PI.toFloat(), infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "phase")
    val wobble by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(50, easing = LinearEasing), RepeatMode.Reverse), label = "wobble")
    val spin   by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(45000, easing = LinearEasing)), label = "spin")
    val rise   by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(4600, easing = LinearEasing)), label = "rise")
    val raysTex = rememberSharedTexture(R.drawable.pack_paprsky)
    val boomTex = rememberSharedTexture(R.drawable.fx_vybuch3)
    val dim    by animateFloatAsState(if (dimmed) 0.32f else 1f, tween(260), label = "dim")

    val cardW = 100.dp
    val cardH = 140.dp
    val showFace = flip.value > 90f
    val tappable = !requested && !locked && enter.value > 0.9f

    Box(
        modifier
            .offset(x = slotDx)
            .zIndex(if (inCeremony) 20f else if (settled && rarity == Rarity.LEGENDARY) 5f else 0f)
            .size(cardW * scale, cardH * scale)
            .graphicsLayer {
                val e = enter.value
                translationX = -slotDx.toPx() * (1f - e)
                val out = exit()
                translationY = (1f - e) * 24.dp.toPx() + out * exitDrop.toPx() +
                    (if (!requested) sin(phase + index * 1.3f) * 2.5.dp.toPx() else 0f)
                val sc = 0.25f + 0.75f * e
                scaleX = sc; scaleY = sc
                rotationZ = (1f - e) * (index - (count - 1) / 2f) * 16f
                alpha = minOf(1f, e * 3f) * (1f - out) * dim
            }
            .pointerInput(tappable) {
                if (tappable) {
                    detectTapGestures(
                        onPress     = { holding = true; tryAwaitRelease(); holding = false },
                        // prázdný onLongPress: dlouhé podržení je jen nahlédnutí na vzácnost,
                        // po puštění se karta neotočí (bez něj by se každé puštění bralo jako klepnutí)
                        onLongPress = { },
                        onTap       = { onTap() }
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Záře + paprsky (za kartou). Nápověda: při podržení neotočená karta prozradí barvu vzácnosti.
        val pulse = if (settled && rarity.ordinal >= Rarity.EPIC.ordinal) 0.82f + 0.18f * sin(phase * 2f) else 1f
        val peek  = if (holding && !requested) 0.55f else 0f
        val strong = rarity.ordinal >= Rarity.EPIC.ordinal
        Canvas(Modifier.requiredSize(cardW * scale * 4f)) {
            val h = cardH.toPx() * scale * lift.value; val w = cardW.toPx() * scale * lift.value
            val g = maxOf(glow.value * pulse, peek)
            rays(raysTex, center, h * 2.3f, color, rays.value * 0.9f, spin)
            if (strong) light(softDot, center, w * 2.3f, h * 1.9f, color, g * 0.42f)
            else light(softDot, center, w * 1.7f, h * 1.5f, color, g * 0.28f)
            if (rarity == Rarity.LEGENDARY) embers(sparks.subList(0, 18), rise, center, w * 1.1f, h * 1.2f, color, rays.value)
        }
        // Světlo zpod okraje karty (stejná textura jako u karet v ruce), otáčí se s ní
        Box(
            Modifier
                .requiredSize(if (showFace) cardW else 86.dp, cardH)
                .graphicsLayer {
                    val sc = scale * lift.value
                    scaleX = sc; scaleY = sc; rotationY = flip.value; cameraDistance = 14f * density
                }
                .cardGlow(color) { maxOf(glow.value * pulse, peek) }
        )

        // Samotná karta – rub / líc, otáčí se kolem svislé osy
        Box(
            Modifier
                .requiredSize(cardW, cardH)
                .graphicsLayer {
                    val sc = scale * lift.value
                    scaleX = sc; scaleY = sc
                    rotationY = flip.value
                    cameraDistance = 14f * density
                    // třes při napětí před otočením (jen dokud je karta rubem nahoru)
                    if (inCeremony && flip.value < 20f) rotationZ = wobble * (lift.value - 1f) * 14f
                },
            contentAlignment = Alignment.Center
        ) {
            // Líc je složený od začátku (neviditelný), aby byl obrázek při otočení už načtený
            Box(Modifier.graphicsLayer { rotationY = 180f; alpha = if (flip.value > 90f) 1f else 0f }) {
                    CardPreview(card = gain.card)
                    // Duplikát: karta ztmavne, hodnotu převezme štítek s prachem
                    if (gain.isDuplicate) {
                        Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.30f * badge.value), androidx.compose.foundation.shape.RoundedCornerShape(5.dp)))   // tvar karty, jinak čouhají rohy
                    }
                }
            if (!showFace) {
                // Rub má poměr stran 0,615 – do 100×140 by se roztáhl. Kreslí se užší (86×140);
                // při otočce je karta v 90° stejně vidět z hrany, takže přechod na širší líc není znát.
                Image(
                    painter            = painterResource(playerCardBackResId()),
                    contentDescription = null,
                    modifier           = Modifier.size(width = 86.dp, height = 140.dp),
                    contentScale       = ContentScale.FillBounds
                )
            }
        }

        // Světlo z otočené karty: žár přes líc, záblesk a jiskry
        if (burst.value > 0f && burst.value < 1f) {
            Canvas(Modifier.requiredSize(cardW * scale * 5f)) {
                val b = burst.value; val h = cardH.toPx() * scale * lift.value; val w = cardW.toPx() * scale * lift.value
                val big = if (rarity == Rarity.LEGENDARY) 1.5f else if (rarity == Rarity.EPIC) 1.15f else 0.8f
                val q = (b / 0.3f).coerceIn(0f, 1f); val e = 1f - (1f - q) * (1f - q)
                light(softDot, center, w * 1.5f, h * 1.3f, Hot, (1f - q) * 0.9f)
                if (strong) light(boomTex, center, h * (0.6f + 1.2f * e) * big, h * (0.6f + 1.2f * e) * big, color, (1f - q) * 0.8f, index * 70f)
                rays(raysTex, center, h * (1.2f + 1.6f * e) * big, color, (1f - (b / 0.55f)).coerceAtLeast(0f) * 0.9f, index * 40f + b * 20f)
                drawSparks(sparks, b, h * 0.95f * big, color)
            }
        }

        // Štítky: NOVÁ nahoře, prach za duplikát dole
        if (badge.value > 0.01f) {
            if (gain.isNew) {
                // Text se kreslí ručně, vycentrovaný podle velkých písmen: Text v Boxu
                // centruje celý řádek písma (rezerva na diakritiku nahoře, na dotažnice
                // dole, mezera z letterSpacing za posledním písmenem) a „NOVÁ“ pak ve
                // štítku nesedělo na střed.
                val badgeMeasurer = rememberTextMeasurer()
                val badgeStyle = TextStyle(color = Color(0xFFFFE2A6), shadow = androidx.compose.ui.graphics.Shadow(Color.Black, Offset(0f, 1.5f), 4f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-11).dp)
                        .graphicsLayer { scaleX = badge.value; scaleY = badge.value; alpha = badge.value.coerceIn(0f, 1f) }
                        .size(width = 58.dp, height = 20.dp)
                        .bronzeStrip()
                        .drawBehind {
                            val layout  = badgeMeasurer.measure(s.packNew, badgeStyle)
                            val capH    = 10.sp.toPx() * 0.711f          // výška verzálek (Roboto)
                            val spacing = 1.sp.toPx()                     // letterSpacing za posledním písmenem
                            drawText(
                                layout,
                                topLeft = Offset(
                                    (size.width - (layout.size.width - spacing)) / 2f,
                                    size.height / 2f + capH / 2f - layout.firstBaseline
                                )
                            )
                        }
                )
            }
            if (gain.isDuplicate) {
                Row(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 11.dp)
                        .graphicsLayer { scaleX = badge.value; scaleY = badge.value; alpha = badge.value.coerceIn(0f, 1f) }
                        .height(22.dp)
                        .forgedPlate()
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Text("+${gain.dustGained}", style = obsLabelStyle(12.sp, PkDust))
                    Image(painterResource(R.drawable.dust_icon), null, Modifier.size(13.dp))
                }
            }
        }
    }
}

// ─── Souhrn balíčku ───────────────────────────────────────────────────────────

/** Co balíček přinesl + jak pokračovat. Hlavní tlačítko vede rovnou k dalšímu balíčku. */
@Composable
private fun PackSummary(
    result: PackResult,
    allCards: List<Card>,
    packsLeft: Int,
    onNext: () -> Unit,
    onBuyNext: () -> Unit,
    onDone: () -> Unit
) {
    val s = LocalStrings.current
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { delay(250); appear.animateTo(1f, tween(320, easing = FastOutSlowInEasing)) }

    val newCards   = result.cards.count { it.isNew }
    val progress   = remember(result) { CardCollectionManager.collectionProgress(allCards) }
    val untilPity  = CardCollectionManager.packsUntilGuaranteedLegendary()
    val canBuy     = CardCollectionManager.canBuyPacks(1)

    Column(
        Modifier.graphicsLayer { alpha = appear.value; translationY = (1f - appear.value) * 18.dp.toPx() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            Modifier.height(32.dp).forgedPlate().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment     = Alignment.CenterVertically
        ) {
            @Composable
            fun Stat(iconRes: Int, text: String, color: Color) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(iconRes), null, Modifier.size(13.dp))
                    Text(text, style = obsLabelStyle(12.sp, color))
                }
            }
            Stat(R.drawable.star_icon, s.packSummaryNew.format(newCards), if (newCards > 0) PkGold else PkMuted)
            if (result.totalDustGained > 0) Stat(R.drawable.dust_icon, "+${result.totalDustGained}", PkDust)
            Stat(R.drawable.card_icon, s.packSummaryCollection.format(progress.first, progress.second), PkText)
        }
        Text(
            when {
                result.pityUsed -> s.packPityHit
                untilPity <= 1  -> s.shopPityNext
                else            -> s.shopPity.format(untilPity)
            },
            style = obsLabelStyle(9.sp, if (result.pityUsed || untilPity <= 1) BronzeLight else BronzeText, letterSpacing = 0.8.sp).copy(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, Offset(0f, 2f), 6f))
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            ObsButton(
                text     = s.shopFinish,
                modifier = Modifier.width(120.dp).height(36.dp),
                fontSize = 12.sp,
                onClick  = onDone
            )
            when {
                packsLeft > 0 -> ObsButton(
                    text     = s.packOpenNext.format(packsLeft),
                    modifier = Modifier.width(220.dp).height(36.dp),
                    primary  = true,
                    fontSize = 13.sp,
                    onClick  = onNext
                )
                canBuy -> ObsButton(
                    text     = s.packBuyNext.format(CardCollectionManager.PACK_COST_GOLD),
                    modifier = Modifier.width(220.dp).height(36.dp),
                    primary  = true,
                    iconRes  = R.drawable.goldcoin_icon,
                    fontSize = 12.sp,
                    onClick  = onBuyNext
                )
            }
        }
    }
}
