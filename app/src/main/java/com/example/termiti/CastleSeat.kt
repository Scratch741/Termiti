package com.example.termiti

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import androidx.annotation.DrawableRes
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

// ============================================================
// CastleSeat.kt – usazení hradu a hradby do pozadí bojiště
//
// Stavba je vystřižený obrázek, takže bez úprav „visí“ nad zemí. Při načtení (jednou, mimo hlavní
// vlákno) se proto podle SKUTEČNÉHO spodního obrysu stavby připraví:
//  - barvy stavby sladěné se scénou, pata zašpiněná zemí a nepravidelně zapuštěná,
//  - stín: tmavý dotyk podél celého obrysu + vržený stín siluety (pro každý stav poškození),
//  - porost před patou: tráva, závěje nebo kameny scény (seat_*.webp, tools/hrady_usazeni.py export).
// Platí pro všechny skiny a scény; za běhu se jen kreslí hotové obrázky.
// ============================================================

/** Scéna, do které se stavby usazují (drawable pozadí bojiště). */
internal val LocalBattleScene = compositionLocalOf { R.drawable.castle_background }

/**
 * Vzhled scény. [ground] = barva země u hradů, [tint] a [sat] = nádech a sytost stavby, [shade] = síla
 * vrženého stínu, [size] = šířka trsu v podílu stavby, [dens] = hustota, [flat] = zploštění (závěje),
 * [top] = nejvyšší trs v podílu stavby.
 */
private class SceneLook(@DrawableRes val clumps: Int, val ground: Int, val tint: FloatArray, val sat: Float, val shade: Float,
                        val size: Float, val dens: Float, val flat: Float = 1f,
                        /** Barva stínu; na sněhu modrá, jinak skoro černá země. */
                        val dark: Int = shade(ground, 0.10f), val top: Float = 1f)

private fun sceneLook(@DrawableRes bg: Int): SceneLook = when (bg) {
    R.drawable.castle_background_goblin -> SceneLook(R.drawable.seat_savana, 0x3C2C18, floatArrayOf(1.12f, 1.0f, 0.74f), 0.85f, 0.55f, 0.095f, 1.35f)
    R.drawable.castle_background_swamp -> SceneLook(R.drawable.seat_bazina, 0x0E190F, floatArrayOf(0.74f, 1.0f, 0.94f), 0.75f, 0.62f, 0.1f, 1.0f)
    R.drawable.castle_background_thodos -> SceneLook(R.drawable.seat_sopka, 0x3E3733, floatArrayOf(0.95f, 0.92f, 0.86f), 0.7f, 0.68f, 0.08f, 0.85f)
    R.drawable.castle_background_thodos_tabor -> SceneLook(R.drawable.seat_sopka, 0x3C3422, floatArrayOf(0.96f, 0.94f, 0.86f), 0.7f, 0.68f, 0.08f, 0.85f)
    R.drawable.castle_background_thodos_jeskyne -> SceneLook(R.drawable.seat_sopka, 0x35302A, floatArrayOf(0.86f, 0.88f, 0.92f), 0.7f, 0.68f, 0.08f, 0.85f)
    R.drawable.castle_background_thodos_noc -> SceneLook(R.drawable.seat_sopka, 0x342E1E, floatArrayOf(0.86f, 0.88f, 0.92f), 0.7f, 0.68f, 0.08f, 0.85f)
    R.drawable.castle_background_sin -> SceneLook(R.drawable.seat_sopka, 0x302B1D, floatArrayOf(1.0f, 0.95f, 0.88f), 0.7f, 0.68f, 0.075f, 0.8f)
    R.drawable.castle_background_dul -> SceneLook(R.drawable.seat_sopka, 0x453628, floatArrayOf(0.95f, 0.88f, 0.78f), 0.75f, 0.68f, 0.085f, 0.9f)
    R.drawable.castle_background_kanaly -> SceneLook(R.drawable.seat_sopka, 0x1B1C13, floatArrayOf(0.8f, 0.98f, 0.82f), 0.75f, 0.68f, 0.085f, 0.9f)
    R.drawable.castle_background_winter -> SceneLook(R.drawable.seat_zima, 0xC6CED9, floatArrayOf(0.86f, 0.97f, 1.16f), 0.8f, 0.5f, 0.26f, 1.9f, 0.42f, dark = 0x213566, top = 0.06f)
    R.drawable.castle_background_vulcan -> SceneLook(R.drawable.seat_sopka, 0x1D1B1C, floatArrayOf(1.14f, 0.84f, 0.76f), 0.85f, 0.7f, 0.085f, 0.9f)
    R.drawable.castle_background_gehenna -> SceneLook(R.drawable.seat_sopka, 0x210C0A, floatArrayOf(1.1f, 0.86f, 0.8f), 0.72f, 0.72f, 0.085f, 0.9f)
    R.drawable.castle_background_temny_les -> SceneLook(R.drawable.seat_bazina, 0x1E2014, floatArrayOf(0.8f, 1.0f, 0.9f), 0.8f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_katakomby -> SceneLook(R.drawable.seat_sopka, 0x5B5038, floatArrayOf(0.88f, 0.96f, 0.86f), 0.75f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_ritual -> SceneLook(R.drawable.seat_sopka, 0x342D21, floatArrayOf(0.92f, 0.98f, 0.88f), 0.8f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_permafrost -> SceneLook(R.drawable.seat_pustina, 0x9A9C9E, floatArrayOf(0.94f, 1.0f, 1.06f), 0.75f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_ledovy_dul -> SceneLook(R.drawable.seat_sopka, 0x1A1C1C, floatArrayOf(0.88f, 0.96f, 1.08f), 0.75f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_podledem -> SceneLook(R.drawable.seat_pustina, 0x677D96, floatArrayOf(0.82f, 0.98f, 1.16f), 0.75f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_dominor -> SceneLook(R.drawable.seat_citadela, 0x4B4944, floatArrayOf(1.02f, 0.95f, 0.86f), 0.8f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_draunn -> SceneLook(R.drawable.seat_citadela, 0x51402A, floatArrayOf(1.02f, 0.95f, 0.86f), 0.8f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_draunn_puklina -> SceneLook(R.drawable.seat_bazina, 0x27261C, floatArrayOf(0.94f, 1.0f, 0.88f), 0.8f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_studna -> SceneLook(R.drawable.seat_bazina, 0x26271A, floatArrayOf(0.88f, 1.0f, 0.98f), 0.8f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_shadowbeast -> SceneLook(R.drawable.seat_pustina, 0x372920, floatArrayOf(1.0f, 0.90f, 0.98f), 0.8f, 0.7f, 0.075f, 0.8f)
    R.drawable.castle_background_ruiny -> SceneLook(R.drawable.seat_sopka, 0x423D32, floatArrayOf(0.92f, 0.92f, 1.04f), 0.75f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_orci_tabor -> SceneLook(R.drawable.seat_sopka, 0x3B2819, floatArrayOf(1.08f, 0.94f, 0.78f), 0.8f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_drakhar -> SceneLook(R.drawable.seat_citadela, 0x4F5258, floatArrayOf(0.94f, 0.92f, 1.02f), 0.8f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_drakhar_portal -> SceneLook(R.drawable.seat_citadela, 0x5D574D, floatArrayOf(0.94f, 0.92f, 0.98f), 0.8f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_komnaty -> SceneLook(R.drawable.seat_sopka, 0x7D6F59, floatArrayOf(0.9f, 0.98f, 0.94f), 0.8f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_peklo -> SceneLook(R.drawable.seat_sopka, 0x2F1211, floatArrayOf(1.12f, 0.84f, 0.76f), 0.85f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_trun -> SceneLook(R.drawable.seat_sopka, 0x16201F, floatArrayOf(0.84f, 0.98f, 0.88f), 0.8f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_jeskyne -> SceneLook(R.drawable.seat_sopka, 0x3C352E, floatArrayOf(0.95f, 0.92f, 0.98f), 0.75f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_kasadya -> SceneLook(R.drawable.seat_bazina, 0x272B1C, floatArrayOf(0.9f, 1.0f, 0.86f), 0.8f, 0.68f, 0.08f, 0.95f)
    R.drawable.castle_background_exatram -> SceneLook(R.drawable.seat_citadela, 0x4B5056, floatArrayOf(0.96f, 0.96f, 1.0f), 0.8f, 0.66f, 0.075f, 1.3f)
    R.drawable.castle_background_citadela -> SceneLook(R.drawable.seat_citadela, 0x1D261F, floatArrayOf(0.92f, 1.0f, 1.06f), 0.8f, 0.68f, 0.075f, 1.3f)
    else -> SceneLook(R.drawable.seat_pustina, 0x3A2511, floatArrayOf(1.1f, 0.96f, 0.74f), 0.78f, 0.62f, 0.075f, 0.95f)
}

/** Obrázky usazení pro každý stav: [fronts] = porost (levý horní roh [frontY] v podílu strany), [shadows] = stín. */
internal class Seat(val fronts: List<ImageBitmap>, val frontY: List<Float>, val shadows: List<ImageBitmap>)

/** Přesah plátna porostu a stínu do stran a dolů, v podílu strany stavby. */
private const val PAD = 1f / 3f
private const val SM = 160                       // rozlišení stínu
private const val EM = 320                       // rozlišení obrysu a masek paty
private const val CELL_W = 220; private const val CELL_COLS = 4; private const val CELL_ROOT = 40   // seat_*.webp

/** Spodní obrys stavby po sloupcích ([y] v px masky); [ok] = sloupec stojí na zemi (není to převis), [near] = roh nejblíž divákovi. */
private class Contour(val y: FloatArray, val ok: BooleanArray, val first: Int, val last: Int, val near: Float)

private fun alphaOf(b: Bitmap, n: Int): FloatArray {
    var s = b
    while (s.width / 2 >= n) s = Bitmap.createScaledBitmap(s, s.width / 2, s.height / 2, true)
    s = Bitmap.createScaledBitmap(s, n, n, true)
    val p = IntArray(n * n); s.getPixels(p, 0, n, 0, 0, n, n)
    return FloatArray(n * n) { (p[it] ushr 24) / 255f }
}

private fun contour(al: FloatArray, n: Int, wall: Boolean): Contour? {
    val low = IntArray(n) { x -> (n - 1 downTo 0).firstOrNull { al[it * n + x] > 0.5f } ?: -1 }
    val front = low.max(); if (front < 0) return null
    val xs = (0 until n).filter { low[it] > front - n * 0.012f }
    val xf = xs.average().toFloat()
    // Boky stavby jsou na obraze výš (jsou dál), ale jen pozvolna; co je ještě výš, je převis
    val ok = BooleanArray(n) { low[it] >= 0 && low[it] >= front - 0.62f * abs(it - xf) - n * 0.035f }
    // Skok ve spodním obrysu hradu = okap nebo trubka ve vzduchu, ne pata. Hradba má schody u věží správně.
    if (!wall) for (d in intArrayOf(1, -1)) {
        val from = low.indexOf(front); var on = from; var x = from
        while (x in 0 until n) {
            if (ok[x]) { if (low[x] >= low[on] - n * 0.05f - 0.3f * (abs(x - on) - 1)) on = x else ok[x] = false }
            x += d
        }
    }
    val first = ok.indexOfFirst { it }; val last = ok.indexOfLast { it }
    val y = FloatArray(n); var from = first
    for (x in 0 until n) {
        if (ok[x]) { y[x] = low[x].toFloat(); from = x; continue }
        val to = (x..last).firstOrNull { ok[it] } ?: from
        y[x] = if (to == from || x < first) low[to].toFloat() else low[from] + (low[to] - low[from]) * (x - from) / (to - from).toFloat()
    }
    val k = (n * 0.012f).toInt().coerceAtLeast(1)
    val smooth = FloatArray(n) { x -> var s = 0f; for (d in -k..k) s += y[(x + d).coerceIn(0, n - 1)]; s / (2 * k + 1) }
    return Contour(smooth, ok, first, last, xf)
}

/** Trojí průměrování oknem ≈ Gaussovo rozmazání se směrodatnou odchylkou [sigma]. */
private fun blur(src: FloatArray, n: Int, sigma: Float): FloatArray {
    val r = (sigma * 0.95f).roundToInt().coerceAtLeast(1); var a = src; var b = FloatArray(n * n)
    repeat(3) {
        for (dir in 0..1) {
            val step = if (dir == 0) 1 else n; val line = if (dir == 0) n else 1
            for (l in 0 until n) {
                var s = 0f; val o = l * line
                for (i in 0 until r) s += a[o + i * step]
                for (i in 0 until n) {
                    if (i + r < n) s += a[o + (i + r) * step]
                    if (i - r - 1 >= 0) s -= a[o + (i - r - 1) * step]
                    b[o + i * step] = s / (2 * r + 1)
                }
            }
            val t = if (a === src) FloatArray(n * n) else a; a = b; b = t
        }
    }
    return a
}

private fun shade(ground: Int, k: Float): Int =
    ((ground shr 16 and 255) * k).toInt().coerceAtMost(255) shl 16 or (((ground shr 8 and 255) * k).toInt().coerceAtMost(255) shl 8) or ((ground and 255) * k).toInt().coerceAtMost(255)

private fun mask(n: Int, rgb: Int, h: Int = n, alpha: (Int) -> Float): Bitmap =
    Bitmap.createBitmap(IntArray(n * h) { ((alpha(it).coerceIn(0f, 1f) * 255).toInt() shl 24) or rgb }, n, h, Bitmap.Config.ARGB_8888)

private fun shadowOf(b: Bitmap, look: SceneLook, wall: Boolean): ImageBitmap {
    val n = SM; val p = (n * PAD).roundToInt(); val m = n + 2 * p
    val al = alphaOf(b, n); val c = contour(al, n, wall)
    val out = FloatArray(m * m)
    if (c != null) {
        val band = FloatArray(m * m); val low = FloatArray(m * m); val cast = FloatArray(m * m)
        val dn = (n * 0.012f).roundToInt()
        for (x in 0 until n) if (c.ok[x]) for (y in (c.y[x] - n * 0.05f).toInt()..(c.y[x] + n * 0.006f).toInt()) {
            if (y + p + dn >= m || y + p < 0) continue
            band[(y + p) * m + x + p] = 1f; low[(y + p + dn) * m + x + p] = 1f
        }
        // Světlo jde od středu bojiště zezadu: řez siluety ve výšce h padá ven a k divákovi
        for (h in 0 until (n * 0.62f).toInt()) {
            val k = (1f - h / (n * 0.62f)).pow(0.6f)
            for (x in 0 until n) if (c.ok[x]) {
                val v = al[(c.y[x] - h).toInt().coerceIn(0, n - 1) * n + x] * k
                val tx = (x - h * 0.42f).toInt() + p; val ty = (c.y[x] + h * 0.20f).toInt() + p
                if (tx in 0 until m && ty < m) { val i = ty * m + tx; if (v > cast[i]) cast[i] = v }
            }
        }
        val s1 = blur(band, m, n * 0.010f); val s2 = blur(low, m, n * 0.030f); val s3 = blur(cast, m, n * 0.014f)
        for (i in out.indices) out[i] = (1f - (1f - maxOf(s1[i] * 0.95f, s2[i] * 0.85f) * 0.86f) * (1f - s3[i] * look.shade)).coerceAtMost(0.93f)
    }
    return mask(m, look.dark) { out[it] }.asImageBitmap()
}

/** Stavba v barvách scény se zapuštěnou patou. */
private fun ground(b: Bitmap, c: Contour?, look: SceneLook, seed: Int): Bitmap {
    val out = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888); val cv = Canvas(out)
    val cm = ColorMatrix().apply { setSaturation(look.sat); postConcat(ColorMatrix().apply { setScale(look.tint[0], look.tint[1], look.tint[2], 1f) }) }
    cv.drawBitmap(b, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(cm) })
    val n = EM; if (c == null) return out
    val all = RectF(0f, 0f, b.width.toFloat(), b.height.toFloat())
    fun up(i: Int) = (c.y[i % n] - i / n) / n
    val dirt = mask(n, shade(look.ground, 0.75f)) { val u = up(it); if (u < 0.02f) 0.52f else 0.40f * (1f - (u - 0.02f) / 0.14f) }
    cv.drawBitmap(dirt, null, all, Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP) })
    // Pata mizí v zemi nepravidelně, ne podle ostrého výřezu
    val rnd = Random(seed); val nw = n / 5; val nh = n / 9
    val noise = Bitmap.createScaledBitmap(mask(nw, 0, nh) { rnd.nextFloat() }, n, n, true)
    val np = IntArray(n * n); noise.getPixels(np, 0, n, 0, 0, n, n)
    val sink = mask(n, 0) { 1f - (up(it) - ((np[it] ushr 24) / 255f - 0.35f) * 0.022f) / 0.008f }
    cv.drawBitmap(sink, null, all, Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) })
    return out
}

private class Clump(val x: Float, val y: Float, val w: Float, val k: Float, val cell: Int, val flip: Boolean)

/** Porost každého stavu. Trsy jsou pořád tytéž, jen sedí na patě daného stavu; kde stavba už nestojí, chybí. */
private fun growth(res: Resources, s: Float, cs: List<Contour?>, look: SceneLook, seed: Int): List<Pair<ImageBitmap, Float>> {
    val atlas = BitmapFactory.decodeResource(res, look.clumps, BitmapFactory.Options().apply { inScaled = false })
    val all = ArrayList<Clump>(); val rnd = Random(seed); val known = cs.filterNotNull()
    if (known.isNotEmpty()) {
        var x = known.minOf { it.first } / EM.toFloat() - 0.01f; val end = known.maxOf { it.last } / EM.toFloat() + 0.01f
        while (x < end) {
            val w = look.size * (0.45f + rnd.nextFloat().pow(1.6f))
            all += Clump(x, 0.006f + 0.012f * rnd.nextFloat(), w, look.flat * (0.75f + 0.5f * rnd.nextFloat()), rnd.nextInt(CELL_COLS * 3), rnd.nextBoolean())
            x += w * (0.42f + 0.75f * rnd.nextFloat()) / look.dens
        }
        all += Clump(known[0].near / EM, 0.012f, look.size * 0.8f, look.flat, rnd.nextInt(CELL_COLS * 3), false)   // nejbližší roh má trs vždy
    }
    return cs.map { c -> growthOf(atlas, s, c, look.top, if (c == null) emptyList() else all.mapNotNull { q ->
        val i = (q.x * EM).toInt()
        if (i < c.first - EM * 0.015f || i > c.last + EM * 0.015f) return@mapNotNull null
        val j = i.coerceIn(c.first, c.last)
        if (!c.ok[j]) null else Clump(q.x, q.y + c.y[j] / EM, q.w, q.k, q.cell, q.flip)
    }) }
}

private fun growthOf(atlas: Bitmap, s: Float, c: Contour?, max: Float, list: List<Clump>): Pair<ImageBitmap, Float> {
    val cellH = atlas.height / 3
    val hOf = { q: Clump -> min(q.w * cellH / CELL_W * q.k, max) }
    val top = (list.minOfOrNull { it.y - hOf(it) } ?: 0.9f).coerceIn(0f, 0.95f)
    val out = Bitmap.createBitmap((s * (1 + 2 * PAD)).roundToInt(), (s * (1f + 0.06f - top)).roundToInt(), Bitmap.Config.ARGB_8888)
    val cv = Canvas(out); val pt = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    val cut = Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }
    for (q in list.sortedBy { it.y }) {
        val h = hOf(q) * s; val w = q.w * s; val x = (q.x + PAD) * s - w / 2; val y = (q.y - top) * s - h * (1f - CELL_ROOT / cellH.toFloat())
        val cx = q.cell % CELL_COLS * CELL_W; val cy = q.cell / CELL_COLS * cellH
        // Trs patří k zemi pod svým středem: kde stavba sahá blíž k divákovi (přední věž), je za ní schovaný
        val m = (q.w * EM).roundToInt().coerceAtLeast(2); var hidden = false
        val near = IntArray(m) { i ->
            val col = ((q.x - q.w / 2) * EM + i).toInt()
            val a = if (c == null) 0f else ((c.y[col.coerceIn(c.first, c.last)] / EM - q.y - 0.012f) / 0.028f).coerceIn(0f, 1f)
            if (a > 0f) hidden = true
            (a * 255).toInt() shl 24
        }
        val area = RectF(x, y, x + w, y + h)
        if (hidden) cv.saveLayer(area, null) else cv.save()
        cv.save()
        if (q.flip) cv.scale(-1f, 1f, x + w / 2, 0f)
        cv.drawBitmap(atlas, android.graphics.Rect(cx, cy, cx + CELL_W, cy + cellH), area, pt)
        cv.restore()
        if (hidden) cv.drawBitmap(Bitmap.createBitmap(near, m, 1, Bitmap.Config.ARGB_8888), null, area, cut)
        cv.restore()
    }
    return out.asImageBitmap() to top
}

/** Usadí stavy stavby do scény [bg]: vrátí upravené obrázky stavů a stín s porostem. */
internal fun seatStages(res: Resources, bmps: List<Bitmap>, @DrawableRes bg: Int, name: String): Pair<List<Bitmap>, Seat> {
    val look = sceneLook(bg); val seed = name.hashCode(); val wall = name.startsWith("wall")
    val cs = bmps.map { contour(alphaOf(it, EM), EM, wall) }
    val fronts = growth(res, bmps[0].width.toFloat(), cs, look, seed)
    return bmps.mapIndexed { i, b -> ground(b, cs[i], look, seed) } to
        Seat(fronts.map { it.first }, fronts.map { it.second }, bmps.map { shadowOf(it, look, wall) })
}

/** Most ke stínu stavby: kreslí se pod OBĚMA stavbami, jinak by stín hradby padal přes hrad. */
internal class SeatShadow {
    var fx by mutableStateOf<CastleFx?>(null)
    var tick by mutableLongStateOf(0L)
}

/** Stín stavby na ploše [w] × [h] px s levým horním rohem v [at]. */
internal fun DrawScope.drawSeatShadow(s: SeatShadow, at: Offset, w: Float, h: Float, isPlayer: Boolean) {
    s.tick
    val fx = s.fx ?: return
    fx.w = w; fx.h = h; fx.side = w * fx.spec.side
    val k = fx.side * fx.vis
    val o = IntOffset(fx.px(-PAD).roundToInt(), fx.py(-PAD).roundToInt()); val d = (k * (1 + 2 * PAD)).roundToInt()
    fun put(stage: Int, a: Float) { if (a > 0.01f) drawImage(fx.art.seat.shadows[stage], dstOffset = o, dstSize = IntSize(d, d), alpha = min(a, 1f), filterQuality = FilterQuality.Low) }
    withTransform({ translate(at.x, at.y); if (!isPlayer) scale(-1f, 1f, Offset(w / 2f, 0f)) }) {
        if (fx.tr < 1f && fx.prev != fx.stage) { put(fx.prev, 1f - fx.tr); put(fx.stage, fx.tr) } else put(fx.stage, 1f)
    }
}

/** Porost scény před patou stavby; při změně stavu se plynule vymění. */
internal fun DrawScope.drawSeatFront(fx: CastleFx) {
    val seat = fx.art.seat; val w = fx.side * fx.vis * (1 + 2 * PAD)
    fun put(stage: Int, a: Float) {
        val f = seat.fronts[stage]
        if (a > 0.01f) drawImage(f, dstOffset = IntOffset(fx.px(-PAD).roundToInt(), fx.py(seat.frontY[stage]).roundToInt()),
            dstSize = IntSize(w.roundToInt(), (w * f.height / f.width).roundToInt()), alpha = min(a, 1f), filterQuality = FilterQuality.Low)
    }
    if (fx.tr < 1f && fx.prev != fx.stage) { put(fx.prev, 2f - 2f * fx.tr); put(fx.stage, 2f * fx.tr) } else put(fx.stage, 1f)
}
