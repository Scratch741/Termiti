package com.example.termiti

import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// ============================================================
// ModeArts.kt – živé obrazy módů: kovárna karet (Constructed) a smrtka (Roguelike)
// Trůn kampaně je v ThroneArt.kt, vír Super náhodného ve VortexArt.kt. Body jsou v pixelech obrazu.
// ============================================================

/** Obraz [w]×[h] přes celou plochu s ořezem na střed: přepočet bodů obrazu na obrazovku. */
internal class Crop(scope: DrawScope, val w: Float, val h: Float) {
    val k = max(scope.size.width / w, scope.size.height / h)
    val x = (scope.size.width - w * k) / 2f; val y = (scope.size.height - h * k) / 2f
    fun at(px: Float, py: Float) = Offset(x + px * k, y + py * k)
}

/** Čas ve vteřinách, 30× za sekundu; při omezených animacích stojí. */
@Composable
internal fun rememberArtTime(): State<Float> {
    val time = remember { mutableFloatStateOf(0f) }
    if (!GameSettings.reduceMotion) LaunchedEffect(Unit) {
        val start = withFrameNanos { it }; var last = 0L
        while (true) withFrameNanos { val k = (it - start) / 33_000_000L; if (k != last) { last = k; time.floatValue = k.toFloat() * .033f } }
    }
    return time
}

private const val FW = 84
private const val FH = 112

/** Simulace ohně z menu v poloviční velikosti (8×8 snímků). */
@Composable
internal fun rememberFireSheet(): ImageBitmap? {
    val res = LocalContext.current.resources
    val sheet by produceState<ImageBitmap?>(null) {
        value = withContext(Dispatchers.Default) {
            BitmapFactory.decodeResource(res, R.drawable.menu_ohen, BitmapFactory.Options().apply { inScaled = false; inSampleSize = 2 }).asImageBitmap()
        }
    }
    return sheet
}

internal fun DrawScope.artGlow(c: Offset, r: Float, a: Float, f: ColorFilter) = drawImage(
    castleDot, dstOffset = IntOffset((c.x - r).roundToInt(), (c.y - r).roundToInt()), dstSize = IntSize((2 * r).roundToInt(), (2 * r).roundToInt()),
    alpha = a.coerceIn(0f, 1f), colorFilter = f, blendMode = BlendMode.Plus
)

/** Oheň s patou v [foot] široký [w] px. */
internal fun DrawScope.artFire(sheet: ImageBitmap, foot: Offset, w: Float, t: Float, shift: Int, tint: ColorFilter?, alpha: Float = .92f) {
    val h = w * FH / FW; val n = ((t * 24f).toInt() + shift).mod(64)
    drawImage(sheet, IntOffset(n % 8 * FW, n / 8 * FH), IntSize(FW, FH), IntOffset((foot.x - w / 2f).roundToInt(), (foot.y - h * .96f).roundToInt()),
        IntSize(w.roundToInt(), h.roundToInt()), alpha = alpha, colorFilter = tint, filterQuality = FilterQuality.Medium)
}

// ── Constructed: kovárna ─────────────────────────────────────────────────────

/** [hit] = rozžhavený okraj karty, ze kterého létají jiskry; [fires] = pata a šířka plamenů ve výhni; [s] = měřítko jisker. */
private class Forge(val res: Int, val w: Float, val h: Float, val hit: Offset, val s: Float, val fires: List<Triple<Float, Float, Float>>)
private val FORGE_TILE = Forge(R.drawable.mod_kovarna, 832f, 1280f, Offset(300f, 332f), 1f,
    listOf(Triple(688f, 552f, 84f), Triple(752f, 575f, 110f), Triple(812f, 610f, 90f)))
private val FORGE_WIDE = Forge(R.drawable.mod_kovarna_s, 1344f, 768f, Offset(966f, 360f), .62f,
    listOf(Triple(1150f, 215f, 120f), Triple(1230f, 205f, 160f), Triple(1310f, 215f, 120f)))
private const val STRIKE = 2.8f

@Composable
internal fun ForgeArt(modifier: Modifier, decode: Dp, wide: Boolean = false) {
    val f = if (wide) FORGE_WIDE else FORGE_TILE
    val sheet = rememberFireSheet(); val time = rememberArtTime(); val move = !GameSettings.reduceMotion
    val hot = remember { ColorFilter.tint(Color(0xFFFF6A1E)) }
    Box(modifier) {
        LivingArt(f.res, Modifier.fillMaxSize(), decode = decode, sparks = false)
        Spacer(Modifier.fillMaxSize().clipToBounds().drawBehind {
            val t = time.value; val c = Crop(this, f.w, f.h); val u = c.k * f.s
            sheet?.let { s -> f.fires.forEachIndexed { i, (x, y, w) ->
                artFire(s, c.at(x, y), w * c.k, t, i * 23, null, .75f)
                artGlow(c.at(x, y - w * .4f), w * 1.3f * c.k, .16f + .14f * fireNoise(t * 5f + i * 13f), hot)
            } }
            // Kov stále prská a co chvíli vyletí celý snop jisker; karta se při tom rozžhaví a zase chladne
            val n = (t / STRIKE).toInt(); val since = t - n * STRIKE; val heat = exp(-since * 2.2f)
            val hit = c.at(f.hit.x, f.hit.y)
            artGlow(hit, (80f + 110f * heat) * u, .30f + .12f * fireNoise(t * 6f) + .45f * heat, hot)
            if (!move) return@drawBehind
            fun spark(born: Float, seed: Float, power: Float) {
                val life = .45f + .75f * fireNoise(seed * 3f + .5f); val a = born / life
                if (born < 0f || a >= 1f) return
                val dir = -PI.toFloat() * (.28f + .62f * fireNoise(seed * 7f + .5f)); val v = (230f + 420f * fireNoise(seed * 11f + .5f)) * power * u
                // Odpor vzduchu a tíha: jiskra vyletí, zpomalí a padá
                fun pos(s: Float): Offset { val d = (1f - exp(-2.4f * s)) / 2.4f; return hit + Offset(cos(dir) * v * d, sin(dir) * v * d + 230f * u * s * s) }
                val p = pos(born); val q = pos(max(0f, born - .035f)); val e = 1f - a
                drawLine(Color(0xFFFF7A22), q, p, 5f * u, StrokeCap.Round, alpha = .30f * e, blendMode = BlendMode.Plus)
                drawLine(if (a < .35f) Color(0xFFFFE9B0) else Color(0xFFFFA042), q, p, 2f * u, StrokeCap.Round, alpha = min(1f, 1.4f * e))
            }
            for (i in 0 until 30) spark(since - .05f * fireNoise(i * 5f), n * 31f + i, 1f)
            for (i in 0 until 8) { val z = t / 1.3f + i * .125f; spark((z - z.toInt()) * 1.3f, z.toInt() * 17f + i * 101f, .6f) }
        })
    }
}

// ── Roguelike: smrtka ────────────────────────────────────────────────────────

private const val MESH = 32
private val BLADE = listOf(Offset(268f, 172f), Offset(205f, 232f), Offset(150f, 305f), Offset(112f, 390f), Offset(96f, 490f))

@Composable
internal fun ReaperArt(modifier: Modifier, decode: Dp) {
    val art = rememberCardBitmap(R.drawable.art_nahla_smrt, decode, decode)
    val fog = rememberCardBitmap(R.drawable.menu_mlha, decode, decode)
    val sheet = rememberFireSheet(); val time = rememberArtTime(); val move = !GameSettings.reduceMotion
    val red = remember { ColorFilter.tint(Color(0xFFFF2A14)) }; val warm = remember { ColorFilter.tint(Color(0xFFFF8A34)) }; val white = remember { ColorFilter.tint(Color(0xFFDDEBFF)) }
    val blaze = remember { flameTint(1.45f, .62f, .30f) }
    val verts = remember { FloatArray((MESH + 1) * (MESH + 1) * 2) }
    val paint = remember { android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG) }
    // Kde vlají cáry pláště: síla podle vzdálenosti od roztřepených konců (kosa a tělo stojí)
    val sway = remember { FloatArray((MESH + 1) * (MESH + 1)) { i ->
        val x = (i % (MESH + 1)) * 1024f / MESH; val y = (i / (MESH + 1)) * 1024f / MESH
        fun g(cx: Float, cy: Float, r: Float) = exp(-((x - cx) * (x - cx) + (y - cy) * (y - cy)) / (r * r))
        min(1f, g(265f, 590f, 85f) + g(215f, 790f, 140f) + .5f * g(330f, 900f, 90f) + .5f * g(605f, 545f, 50f))
    } }
    Spacer(modifier.clipToBounds().drawBehind {
        if (art == null) return@drawBehind
        val t = time.value; val c = Crop(this, 1024f, 1024f); val k = c.k
        var o = 0
        for (i in sway.indices) {
            val x = (i % (MESH + 1)) * 1024f / MESH; val y = (i / (MESH + 1)) * 1024f / MESH; val w = sway[i]
            val a = t * 1.5f + y * .014f - x * .006f
            verts[o++] = c.x + (x + w * (9f * sin(a) + 4f * sin(t * 2.7f + y * .03f))) * k
            verts[o++] = c.y + (y + w * 5f * sin(a * 1.3f + 1f)) * k
        }
        drawContext.canvas.nativeCanvas.drawBitmapMesh(art.asAndroidBitmap(), MESH, MESH, verts, 0, null, 0, paint)

        // Hořící průlom ve věži a strážní oheň na hradbě
        val p = .6f + .4f * fireNoise(t * 4f)
        artGlow(c.at(705f, 215f), 190f * k, .34f * p, red)
        sheet?.let {
            artFire(it, c.at(688f, 262f), 92f * k, t, 9, blaze, .8f); artFire(it, c.at(728f, 236f), 74f * k, t, 40, blaze, .7f)
            artFire(it, c.at(756f, 442f), 24f * k, t, 21, null)
        }
        artGlow(c.at(756f, 430f), 55f * k, .30f + .22f * fireNoise(t * 5f + 30f), warm)

        // Mlha: dva pásy, každý jiným směrem
        if (fog != null) {
            fogBand(fog, t * 11f, c.x, c.at(0f, 800f).y, 1300f, 300f, k, .42f)
            fogBand(fog, -t * 17f - 500f, c.x, c.at(0f, 1010f).y, 1500f, 330f, k, .60f)
        }
        // Oči dýchají a občas se rozzáří
        val flare = sin(t * .9f).coerceAtLeast(0f).let { it * it * it * it }
        for (x in floatArrayOf(547f, 570f)) {
            artGlow(c.at(x, 323f), (26f + 26f * flare) * k, .45f + .15f * sin(t * 2.1f) + .35f * flare, red)
            artGlow(c.at(x, 323f), 7f * k, .5f + .5f * flare, white)
        }
        if (!move) return@drawBehind
        // Žhavý popel, který vítr odnáší od věže
        for (i in 0 until 20) {
            val z = t / (3.2f + i * 7 % 11 * .28f) + i * .618f; val n = z.toInt(); val q = z - n; val s = i * 13f + n * 5.3f
            val pos = c.at(700f + (fireNoise(s) - .5f) * 70f + (90f + 220f * fireNoise(s + 50f)) * q + 14f * sin(q * 9f + i), 225f - (60f + 190f * fireNoise(s + 90f)) * q + 90f * q * q)
            val e = sin(q * PI.toFloat())
            artGlow(pos, 7f * k, .35f * e, red); drawCircle(Color(0xFFFFA060), 1.7f * k * (1f - .4f * q), pos, alpha = .9f * e, blendMode = BlendMode.Plus)
        }
        // Lesk sjede po čepeli kosy
        val g = (t % 6.5f) / .9f
        if (g < 1f) {
            val v = g * (BLADE.size - 1); val i = min(v.toInt(), BLADE.size - 2); val b = BLADE[i] + (BLADE[i + 1] - BLADE[i]) * (v - i)
            val e = sin(g * PI.toFloat()); artGlow(c.at(b.x, b.y), 42f * k, .55f * e, white); artGlow(c.at(b.x, b.y), 12f * k, .8f * e, white)
        }
    })
}
