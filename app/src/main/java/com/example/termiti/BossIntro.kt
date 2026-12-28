package com.example.termiti

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

// ============================================================
// BossIntro.kt
// Nástup bosse kampaně před mulliganem (~3,4 s, klepnutím přeskočit).
//
// Ztmavené bojiště lokace → z rohů přilétnou dvě zbraně a zkříží se → v tu chvíli se za nimi vynoří
// boss (jeho ilustrace s rozplynutými okraji), záblesk a otřes → jméno na kované desce. Každá lokace
// má vlastní zbraně, barvu a živel (prach, mlha, jiskry, blesky, plameny, krystaly).
// ============================================================

private enum class IntroElement { DUST, MIST, SPARKS, STORM, FIRE, CRYSTAL }

/** [turn] = o kolik stupňů otočit obrázek zbraně, aby mířila špičkou vzhůru. */
private class IntroTheme(
    val glow: Color, val hot: Color, @param:DrawableRes val weapon: Int, val turn: Float, val length: Float,
    val element: IntroElement, val slam: FxSnd, val after: FxSnd
)

private fun introTheme(id: String): IntroTheme = when (id.substringBefore('_')) {
    "gob" -> IntroTheme(Color(0xFFB87A2E), Color(0xFFFFD58A), R.drawable.fx_kyj, -90f, .98f, IntroElement.DUST, FxSnd.TEZKY, FxSnd.ROH)
    "swp" -> IntroTheme(Color(0xFF3FA67A), Color(0xFFC8FFE2), R.drawable.fx_kosa, 0f, 1.02f, IntroElement.MIST, FxSnd.SEK, FxSnd.TEMNY)
    "kan" -> IntroTheme(Color(0xFF4FA83A), Color(0xFFD8FFB0), R.drawable.fx_sekera, -90f, .98f, IntroElement.MIST, FxSnd.TEZKY, FxSnd.TEMNY)
    "mra" -> IntroTheme(Color(0xFF4FA8E8), Color(0xFFE2F6FF), R.drawable.fx_mec, -90f, 1.08f, IntroElement.CRYSTAL, FxSnd.KRYSTAL, FxSnd.TEZKY)
    "dwf" -> IntroTheme(Color(0xFFE08A34), Color(0xFFFFE9B8), R.drawable.fx_sekera, -90f, .98f, IntroElement.SPARKS, FxSnd.KOV, FxSnd.ROH)
    "dra" -> IntroTheme(Color(0xFFE0702A), Color(0xFFFFE0B0), R.drawable.fx_sekera, -90f, .98f, IntroElement.FIRE, FxSnd.TEZKY, FxSnd.OHEN)
    "cit", "kom" -> IntroTheme(Color(0xFF7A5CFF), Color(0xFFE6DEFF), R.drawable.fx_mec, -90f, 1.08f, IntroElement.STORM, FxSnd.KOV, FxSnd.HROM)
    "drg" -> IntroTheme(Color(0xFFFF6A1E), Color(0xFFFFE3A0), R.drawable.fx_mec_krev, -90f, 1.08f, IntroElement.FIRE, FxSnd.KOV, FxSnd.OHEN)
    else  -> IntroTheme(Color(0xFFA64BFF), Color(0xFFFFD0F4), R.drawable.fx_kosa, 0f, 1.06f, IntroElement.CRYSTAL, FxSnd.KRYSTAL, FxSnd.HROM)
}

private const val T_SLAM = .62f      // zkřížení zbraní
private const val T_NAME = .95f      // dopad jména
private const val T_LEAVE = 3.4f
private const val T_FADE = .38f

private fun h(n: Float): Float { val s = sin(n * 127.1f + 11.7f) * 43758.547f; return s - floor(s) }
private fun ease(x: Float): Float { val c = x.coerceIn(0f, 1f); return 1f - (1f - c) * (1f - c) * (1f - c) }

@Composable
internal fun BossIntro(opponent: CampaignOpponent, @DrawableRes background: Int, onDone: () -> Unit) {
    val th = remember(opponent.id) { introTheme(opponent.id) }
    val t = remember { mutableFloatStateOf(0f) }
    val leaveAt = remember { mutableFloatStateOf(T_LEAVE) }
    val calm = GameSettings.reduceMotion
    val done by rememberUpdatedState(onDone)

    LaunchedEffect(Unit) {
        SoundManager.loadFx()
        var last = withFrameNanos { it }
        var slam = false; var name = false
        while (true) {
            // Po sekání při načítání se čas nesmí utrhnout: jeden snímek posune scénu nejvýš o 50 ms
            val now = withFrameNanos { it }
            t.floatValue += ((now - last) / 1e9f).coerceIn(0f, .05f); last = now
            if (!slam && t.floatValue >= T_SLAM - .04f) { slam = true; SoundManager.playFx(th.slam, 1f); SoundManager.playPackBurst() }
            if (!name && t.floatValue >= T_NAME - .04f) { name = true; SoundManager.playFx(th.after, .9f) }
            if (t.floatValue >= leaveAt.floatValue + T_FADE) break
        }
        done()
    }

    val weapon = ImageBitmap.imageResource(th.weapon)
    val fire = if (th.element == IntroElement.FIRE) ImageBitmap.imageResource(R.drawable.menu_ohen) else null
    val smoke = ImageBitmap.imageResource(R.drawable.fx_kour2)
    val crystal = if (th.element == IntroElement.CRYSTAL) ImageBitmap.imageResource(R.drawable.fx_obsidian) else null

    BoxWithConstraints(
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = 1f - ((t.floatValue - leaveAt.floatValue) / T_FADE).coerceIn(0f, 1f) }
            .pointerInput(Unit) { detectTapGestures { if (t.floatValue < leaveAt.floatValue) leaveAt.floatValue = t.floatValue } }
    ) {
        val mh = maxHeight
        val artS = mh * .80f
        Image(painterResource(background), null, Modifier.fillMaxSize().graphicsLayer {
            val z = 1.12f - .06f * ease(t.floatValue / 2.4f); scaleX = z; scaleY = z
        }, contentScale = ContentScale.Crop)
        Canvas(Modifier.fillMaxSize()) { drawRect(Color(0xE0060409)) }

        Box(Modifier.fillMaxSize().graphicsLayer {
            val a = if (calm) 0f else (1f - (t.floatValue - T_SLAM) / .45f).takeIf { t.floatValue >= T_SLAM }?.coerceIn(0f, 1f) ?: 0f
            translationX = sin(a * 44f) * a * 11.dp.toPx(); translationY = cos(a * 37f) * a * 7.dp.toPx()
        }) {
            // ── Za bossem: záře, krystaly / plameny, zkřížené zbraně ─────────────
            Canvas(Modifier.fillMaxSize()) {
                val now = t.floatValue; val c = Offset(size.width / 2, size.height * .43f); val a = (now - T_SLAM)
                val up = ease(a / .5f)
                if (a > 0f) {
                    glow(c, size.height * (.75f + .05f * sin(now * 3f)), th.glow, .55f * up)
                    if (crystal != null) crystals(crystal, c, now)
                    if (fire != null) for (k in 0..3) flame(fire, now, k, up)
                }
                for (side in intArrayOf(-1, 1)) weapon(weapon, th, c, now, side)
            }
            // ── Boss ────────────────────────────────────────────────────────────
            Image(
                painterResource(avatarResId(opponent.portrait) ?: R.drawable.enemy_icon_1), null,
                Modifier.align(Alignment.TopCenter).offset(y = mh * .03f).size(artS)
                    .graphicsLayer {
                        val a = t.floatValue - T_SLAM; val q = ease(a / .42f)
                        alpha = (a / .16f).coerceIn(0f, 1f)
                        val z = 1.22f - .22f * q + .035f * (a / 2.8f).coerceIn(0f, 1f); scaleX = z; scaleY = z
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        // Okraje ilustrace se rozplynou, ať nestojí ve čtverci
                        drawRect(Brush.radialGradient(0f to Color.Black, .62f to Color.Black, 1f to Color.Transparent,
                            center = Offset(size.width / 2, size.height * .47f), radius = size.width * .54f), blendMode = BlendMode.DstIn)
                    },
                contentScale = ContentScale.Crop
            )
            // ── Před bossem: živel lokace, záblesk ───────────────────────────────
            Canvas(Modifier.fillMaxSize()) {
                val now = t.floatValue; val a = now - T_SLAM
                if (a > 0f) {
                    when (th.element) {
                        IntroElement.DUST, IntroElement.MIST -> for (k in 0..8) puff(smoke, th, now, a, k)
                        IntroElement.STORM, IntroElement.CRYSTAL -> for (k in 0..3) bolt(th, now, a, k)
                        else -> {}
                    }
                    sparks(th, a)
                    val f = (1f - a / .32f).coerceIn(0f, 1f)
                    if (f > 0f) drawRect(th.hot, alpha = f * f * if (calm) .25f else .75f)
                }
                embers(th, now)
                drawRect(Brush.radialGradient(.45f to Color.Transparent, 1f to Color(0xF2000000), center = center, radius = size.maxDimension * .6f))
            }
        }

        // ── Jméno na desce ────────────────────────────────────────────────────
        Column(
            Modifier.align(Alignment.BottomCenter).padding(bottom = mh * .055f).graphicsLayer {
                val a = t.floatValue - T_NAME; val q = ease(a / .26f)
                alpha = (a / .12f).coerceIn(0f, 1f); val z = 1.5f - .5f * q; scaleX = z; scaleY = z
            },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DialogTitle(opponent.displayName, Modifier.widthIn(min = 300.dp), fontSize = 28.sp, gradient = TitleBlood)
            Text(opponent.displayTitle, color = Color(0xFFEFD9A8), fontSize = 15.sp, fontStyle = FontStyle.Italic)
        }
    }
}

private fun DrawScope.glow(c: Offset, r: Float, color: Color, alpha: Float) = drawCircle(
    Brush.radialGradient(0f to color, .4f to color.copy(alpha = .4f), 1f to Color.Transparent, center = c, radius = r), r, c,
    alpha = alpha.coerceIn(0f, 1f), blendMode = BlendMode.Plus)

/** Zbraň přilétne po své ose z dolního rohu, při zkřížení malinko překmitne a zůstane za bossem. */
private fun DrawScope.weapon(img: ImageBitmap, th: IntroTheme, c: Offset, t: Float, side: Int) {
    val q = (t / T_SLAM).coerceIn(0f, 1f); val go = q * q * q
    val after = (t - T_SLAM).coerceAtLeast(0f); val kick = sin(after * 26f) * .05f * (1f - after / .4f).coerceAtLeast(0f)
    val lean = side * 38f; val rad = lean * PI.toFloat() / 180f; val dir = Offset(sin(rad), -cos(rad))
    val far = (1f - go + kick) * size.height * 1.35f; val at = c + Offset(0f, size.height * .03f) - dir * far
    val len = size.height * th.length; val long = maxOf(img.width, img.height); val w = len * img.width / long; val hh = len * img.height / long
    withTransform({ translate(at.x, at.y); rotate(lean, Offset.Zero); scale(side.toFloat(), 1f, Offset.Zero); rotate(th.turn, Offset.Zero) }) {
        drawImage(img, dstOffset = IntOffset((-w / 2).roundToInt(), (-hh / 2).roundToInt()), dstSize = IntSize(w.roundToInt(), hh.roundToInt()), filterQuality = FilterQuality.High)
    }
}

/** Vějíř černých krystalů za bossem – trůn, na který jednou usedne Temný mág. */
private fun DrawScope.crystals(img: ImageBitmap, c: Offset, t: Float) {
    for (k in 0 until 9) {
        val i = k - 4; val a = t - T_SLAM - .05f * kotlin.math.abs(i); if (a <= 0f) continue
        val len = size.height * (.74f - .055f * kotlin.math.abs(i)); val w = len * img.width / img.height * 1.15f
        val base = Offset(c.x + i * size.height * .035f, c.y + size.height * .30f)
        withTransform({ translate(base.x, base.y); rotate(i * 17f + 180f, Offset.Zero) }) {
            drawImage(img, dstOffset = IntOffset((-w / 2).roundToInt(), (len * (1f - ease(a / .3f)) * -1f).roundToInt()), dstSize = IntSize(w.roundToInt(), len.roundToInt()),
                alpha = (a / .1f).coerceIn(0f, 1f), filterQuality = FilterQuality.High)
        }
    }
}

/** Sloup ohně ze stejné simulace jako pochodně v menu. */
private fun DrawScope.flame(img: ImageBitmap, t: Float, k: Int, up: Float) {
    val i = (t * 30f + k * 17).toInt().mod(64); val hh = size.height * (if (k in 1..2) .95f else .7f) * up; val w = size.height * .58f
    val x = size.width * floatArrayOf(.17f, .33f, .67f, .83f)[k]
    drawImage(img, IntOffset(i % 8 * 168, i / 8 * 224), IntSize(168, 224), IntOffset((x - w / 2).roundToInt(), (size.height * 1.02f - hh).roundToInt()), IntSize(w.roundToInt(), hh.roundToInt().coerceAtLeast(1)),
        alpha = .9f, filterQuality = FilterQuality.Medium)
}

private fun DrawScope.puff(img: ImageBitmap, th: IntroTheme, t: Float, a: Float, k: Int) {
    val mist = th.element == IntroElement.MIST; val dir = if (k % 2 == 0) -1f else 1f
    val run = if (mist) a * .07f else .5f * ease(a / 1.6f)
    val x = size.width * (.5f + dir * ((if (mist) .06f + .1f * (k / 2) else .05f + .03f * k) + run * (.5f + .5f * h(k * 3f)))); val y = size.height * (.74f + .2f * h(k + 5f))
    val r = size.height * (.26f + .2f * h(k + 9f)) * (if (mist) 1.2f else .7f + .6f * ease(a / 1.4f)); val al = (if (mist) .34f * (a / .6f).coerceAtMost(1f) else .5f * (1f - a / 1.9f).coerceAtLeast(0f))
    withTransform({ rotate(t * 9f * dir + k * 40f, Offset(x, y)) }) {
        drawImage(img, dstOffset = IntOffset((x - r).roundToInt(), (y - r).roundToInt()), dstSize = IntSize((2 * r).roundToInt(), (2 * r).roundToInt()), alpha = al,
            colorFilter = ColorFilter.tint(androidx.compose.ui.graphics.lerp(th.glow, Color(0xFF8A8578), .45f), BlendMode.Modulate))
    }
}

/** Lomená dráha blesku: půlení úsečky s náhodným vychýlením, takže má velké zlomy i drobné zuby. */
private fun boltPath(from: Offset, to: Offset, sway: Float, seed: Float): List<Offset> {
    var pts = listOf(from, to); var d = sway
    repeat(5) { round ->
        pts = pts.zipWithNext().flatMapIndexed { i, (p, q) -> listOf(p, Offset((p.x + q.x) / 2 + (h(seed + i * 3.1f + round * 47f) - .5f) * d, (p.y + q.y) / 2 + (h(seed + i * 5.3f + round * 29f) - .5f) * d * .35f)) } + pts.last()
        d *= .54f
    }
    return pts
}

/** Blesk s větvemi, směrem dolů se ztenčuje; tvar se mění 14× za sekundu a svítí jen v krátkých záblescích. */
private fun DrawScope.bolt(th: IntroTheme, t: Float, a: Float, k: Int) {
    val beat = a * 1.9f + k * .37f; val q = beat - floor(beat); if (q > .3f) return
    val u = size.height / 400f; val hh = size.height; val seed = floor(beat) * 13f + k * 31f + floor(t * 14f)
    val x0 = size.width * (.12f + .76f * h(floor(beat) + k * 7f)); val al = 1f - q / .3f
    fun strand(pts: List<Offset>, w: Float) {
        val n = pts.size - 1
        for (i in 0 until n) {
            val thin = w * (1f - .75f * i / n)
            drawLine(th.glow, pts[i], pts[i + 1], 13f * u * thin, StrokeCap.Round, alpha = .07f * al, blendMode = BlendMode.Plus)
            drawLine(th.glow, pts[i], pts[i + 1], 6f * u * thin, StrokeCap.Round, alpha = .16f * al, blendMode = BlendMode.Plus)
            drawLine(th.hot, pts[i], pts[i + 1], 1.7f * u * thin, StrokeCap.Round, alpha = al, blendMode = BlendMode.Plus)
        }
    }
    val main = boltPath(Offset(x0, -10f), Offset(x0 + (h(seed) - .5f) * hh * .4f, hh * (.62f + .3f * h(k + 2f))), hh * .26f, seed)
    strand(main, 1f)
    for (b in 0..2) {
        val at = main[7 + b * 7]; val side = if (h(seed + b * 9f) > .5f) 1f else -1f
        strand(boltPath(at, at + Offset(side * hh * (.10f + .12f * h(seed + b)), hh * (.10f + .12f * h(seed + b + 4f))), hh * .08f, seed + 80f + b), .5f)
    }
}

/** Jiskry ze zkřížených zbraní: rozletí se od středu a padají. */
private fun DrawScope.sparks(th: IntroTheme, a: Float) {
    if (a > 1.1f) return
    val c = Offset(size.width / 2, size.height * .46f); val u = size.height / 400f
    for (k in 0 until 46) {
        val life = .5f + .6f * h(k + .5f); val q = a / life; if (q >= 1f) continue
        val ang = h(k * 1.7f) * 2f * PI.toFloat(); val v = (120f + 330f * h(k * 2.3f)) * u
        fun at(s: Float) = Offset(c.x + cos(ang) * v * ease(s / life) * 1.1f, c.y + sin(ang) * v * .7f * ease(s / life) + 210f * u * s * s)
        // ocas se ztenčuje a chladne, hlava žhne; každá jiskra jinak velká a dlouhá
        val z = .35f + .9f * h(k * 3.1f) * h(k * 7.7f); val tail = .03f + .05f * h(k * 4.9f); val hot = (1f - q) * (.7f + .3f * sin(a * 40f + k))
        for (j in 0..3) drawLine(if (j < 2) th.glow else th.hot, at((a - tail * (4 - j) / 4f).coerceAtLeast(0f)), at((a - tail * (3 - j) / 4f).coerceAtLeast(0f)), 2.6f * u * z * (j + 1) / 4f, StrokeCap.Round, alpha = hot * (j + 1) / 4f, blendMode = BlendMode.Plus)
        glow(at(a), 7f * u * z, th.glow, hot * .6f)
    }
}

private fun DrawScope.embers(th: IntroTheme, t: Float) {
    val u = size.height / 400f
    for (k in 0 until 34) {
        val life = 2.6f + 2.4f * h(k + .3f); val z = t / life + h(k * 5f); val q = z - floor(z); val r = floor(z) * 17f + k
        val x = size.width * h(r) + sin(q * 7f + k) * 16f * u; val y = size.height * (1.04f - 1.1f * q); val al = sin(q * PI.toFloat()) * (.35f + .5f * h(k + 7f))
        glow(Offset(x, y), (5f + 4f * h(k + 3f)) * u, th.glow, al * .8f); drawCircle(th.hot, (.6f + .5f * h(k + 3f)) * u, Offset(x, y), alpha = al, blendMode = BlendMode.Plus)
    }
}
