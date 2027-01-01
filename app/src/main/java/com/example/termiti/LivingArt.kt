package com.example.termiti

import android.graphics.Bitmap
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// ============================================================
// LivingArt.kt – oživené obrázky soupeřů a lokací kampaně
//
// Z obrázku se při načtení vyberou svítící místa (jasná a sytá: oči, plameny, runy, magie). Ta se
// pak přičítají zpátky s pomalu proměnlivou silou –
// a stoupají z nich jiskry ve stejné barvě. Samotný obrázek stojí: pomalé přibližování po celých pixelech vypadalo jako třesení.
// ============================================================

/** [image] = svítící místa i s měkkou září, [color] = jejich převažující barva, [spots] = odkud stoupají jiskry (0–1). */
private class GlowMap(val image: ImageBitmap, val color: Color, val warm: Boolean, val spots: List<Offset>)

private const val N = 96
private val glowCache = LruCache<Int, GlowMap>(80)

private fun ramp(v: Float, a: Float, b: Float) = ((v - a) / (b - a)).coerceIn(0f, 1f)

/** Rozmazání jednoho kanálu v obou směrech (dvakrát klouzavý průměr = měkký okraj). */
private fun blur(src: FloatArray, r: Int): FloatArray {
    var a = src
    repeat(2) {
        for (dir in 0..1) {
            val o = FloatArray(N * N)
            for (i in 0 until N) {
                var sum = 0f
                fun at(k: Int) = if (k < 0 || k >= N) 0f else if (dir == 0) a[i * N + k] else a[k * N + i]
                for (k in -r..r) sum += at(k)
                for (k in 0 until N) { if (dir == 0) o[i * N + k] = sum / (2 * r + 1) else o[k * N + i] = sum / (2 * r + 1); sum += at(k + r + 1) - at(k - r) }
            }
            a = o
        }
    }
    return a
}

private fun glowMap(art: Bitmap): GlowMap {
    var s = art
    while (s.width / 2 >= N) s = Bitmap.createScaledBitmap(s, s.width / 2, s.height / 2, true)
    val px = IntArray(N * N).also { Bitmap.createScaledBitmap(s, N, N, true).getPixels(it, 0, N, 0, 0, N, N) }
    val c = Array(3) { FloatArray(N * N) }
    val w = FloatArray(N * N)
    for (i in px.indices) {
        val r = (px[i] shr 16 and 255).toFloat(); val g = (px[i] shr 8 and 255).toFloat(); val b = (px[i] and 255).toFloat()
        val hi = max(r, max(g, b)); val lo = min(r, min(g, b))
        w[i] = ramp(hi, 140f, 235f) * ramp(hi - lo, 70f, 150f)
        c[0][i] = r * w[i]; c[1][i] = g * w[i]; c[2][i] = b * w[i]
    }
    val sum = w.sum().coerceAtLeast(1f)
    // Obrázek plný ohně by se jinak celý přepálil: čím víc svítí, tím slaběji se přidává
    val k = (N * N * .06f / sum).coerceIn(.35f, 1f)
    val near = c.map { blur(it, 2) }; val far = c.map { blur(it, 6) }
    val out = IntArray(N * N) { i ->
        fun ch(n: Int) = ((c[n][i] * .45f + near[n][i] * .7f + far[n][i] * .9f) * k).coerceIn(0f, 255f)
        val r = ch(0); val g = ch(1); val b = ch(2); val a = max(r, max(g, b)).coerceAtLeast(1f)
        (a.roundToInt() shl 24) or ((r / a * 255f).toInt() shl 16) or ((g / a * 255f).toInt() shl 8) or (b / a * 255f).toInt()
    }
    val top = max(c[0].sum(), max(c[1].sum(), c[2].sum())).coerceAtLeast(1f)
    // Jiskry jen z prostředního čtverce: širokou krajinu dlaždice po stranách ořízne
    val half = if (art.width > art.height) N * art.height / (2f * art.width) else N / 2f
    val lit = w.indices.filter { w[it] > .55f && abs(it % N - N / 2f) <= half }
    return GlowMap(
        Bitmap.createBitmap(out, N, N, Bitmap.Config.ARGB_8888).asImageBitmap(),
        if (sum < 6f) Color(0xFFFFA050) else Color(c[0].sum() / top, c[1].sum() / top, c[2].sum() / top),
        c[0].sum() > c[2].sum() * 1.25f,
        List(12) { n -> if (lit.isEmpty()) Offset((n * .618f) % 1f, 1f) else lit[(n * 7919) % lit.size].let { Offset(it % N / N.toFloat(), it / N / N.toFloat()) } })
}

private fun hash(n: Float): Float { val v = sin(n * 127.1f + 3.7f) * 43758.547f; return v - floor(v) }

/**
 * Obrázek přes celou plochu (ořez na střed), který žije. [shift] = posun dolů v podílu výšky s přiblížením,
 * aby na druhé straně nevznikl prázdný pruh; [top] = zarovnat k hornímu okraji; [live] = false → nehybný obrázek;
 * [decode] = na jakou stranu stačí obrázek načíst; [sparks] = stoupají z něj jiskry.
 */
@Composable
internal fun LivingArt(@DrawableRes res: Int, modifier: Modifier = Modifier, shift: Float = 0f, top: Boolean = false, live: Boolean = true, decode: Dp = 160.dp, sparks: Boolean = true) {
    // Zmenšené a na pozadí: imageResource obrázek zvětšil podle hustoty displeje a otevření kampaně se seklo
    val art = rememberCardBitmap(res, decode, decode)
    val move = live && !GameSettings.reduceMotion
    val map by produceState(glowCache.get(res), res, move, art) {
        if (move && value == null && art != null) value = withContext(Dispatchers.Default) { glowMap(art.asAndroidBitmap()).also { glowCache.put(res, it) } }
    }
    val time = remember { mutableFloatStateOf(0f) }
    if (move) LaunchedEffect(Unit) {
        var last = 0L
        while (true) withFrameNanos { val k = it / 33_000_000L; if (k != last) { last = k; time.floatValue = (k % 109_000L) * .033f } }   // 30× za sekundu
    }
    val phase = remember(res) { res.mod(97) * .37f }
    Spacer(modifier.clipToBounds().drawBehind {
        if (art == null) return@drawBehind
        val t = if (move) time.floatValue + phase else 0f
        val h = size.height * (1f + 2f * abs(shift))
        val k = max(size.width / art.width, h / art.height)
        val w = art.width * k; val hh = art.height * k
        val x = (size.width - w) / 2f; val y = (if (top) 0f else (size.height - hh) / 2f) + shift * size.height
        val at = IntOffset(x.roundToInt(), y.roundToInt()); val dst = IntSize(w.roundToInt(), hh.roundToInt())
        drawImage(art, dstOffset = at, dstSize = dst, filterQuality = FilterQuality.Medium)
        val m = map
        if (!move || m == null) return@drawBehind
        val a = if (m.warm) .36f + .10f * sin(t * 1.7f) + .05f * sin(t * 2.9f + 1f) else .34f + .20f * sin(t * 1.2f)
        drawImage(m.image, dstOffset = at, dstSize = dst, alpha = a.coerceIn(0f, 1f), blendMode = BlendMode.Plus, filterQuality = FilterQuality.Low)
        val u = size.height / 140f
        if (sparks) m.spots.forEachIndexed { i, s ->
            val z = t / (2.6f + 1.8f * hash(i + .3f)) + hash(i * 5f); val q = z - floor(z)
            val o = Offset(x + s.x * w + sin(q * 5f + i) * 5f * u, y + s.y * hh - q * 46f * u)
            val e = sin(q * 3.1416f)
            drawCircle(m.color, 2f * u, o, alpha = .18f * e, blendMode = BlendMode.Plus)
            drawCircle(m.color, .5f * u, o, alpha = .85f * e, blendMode = BlendMode.Plus)
        }
    })
}
