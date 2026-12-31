package com.example.termiti

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// ─── Oživení bojišť kampaně podle dat ─────────────────────────────────────────
// Co se kde hýbe, je v assets/bojiste_fx.json (klíč = jméno pozadí bez castle_background_,
// souřadnice v pixelech obrázku 1200×400). Náhled bez telefonu: tools/bojiste_fx.py, který
// počítá stejné vzorce – při změně tady je uprav i tam.

/** Jeden efekt: [n] = čísla v pořadí ze souboru, [pts] = body mnohoúhelníku nebo místa (x, y, r). */
internal class BgFx(val kind: String, val n: FloatArray, val color: Color, val pts: List<FloatArray>, seed: Int) {
    private val rnd = Random(seed)
    val phase = rnd.nextFloat() * 6.283f
    val tint = androidx.compose.ui.graphics.ColorFilter.tint(color)
    val poly = listOf(pts.map { it[0] to it[1] })
    /** Předem vylosované částice: šest čísel 0–1 na každou. */
    val parts: List<FloatArray> = List(when (kind) {
        "snow", "rain" -> n[0].toInt()
        "embers" -> n[4].toInt()
        "motes" -> n[2].toInt()
        "falls" -> 14
        else -> 0
    }) { FloatArray(6) { rnd.nextFloat() } }
    /** Odlesky na hladině: místa uvnitř mnohoúhelníku. */
    val glints: List<FloatArray> = if (kind != "water") emptyList() else {
        val x0 = pts.minOf { it[0] }; val x1 = pts.maxOf { it[0] }; val y0 = pts.minOf { it[1] }; val y1 = pts.maxOf { it[1] }
        generateSequence { floatArrayOf(x0 + rnd.nextFloat() * (x1 - x0), y0 + rnd.nextFloat() * (y1 - y0), rnd.nextFloat(), rnd.nextFloat()) }
            .take(400).filter { inside(it[0], it[1]) }.take(((x1 - x0) * (y1 - y0) / 900f).toInt().coerceIn(8, 26)).toList()
    }
    /** Odkud kam efekt na mapě sahá (x); mapa nekreslí, co není vidět. Mraky plují přes celou. */
    val reach: ClosedFloatingPointRange<Float> = when {
        kind == "sky" -> 0f..Float.MAX_VALUE
        pts.isNotEmpty() -> pts.minOf { it[0] } - 90f..pts.maxOf { it[0] } + 90f
        kind == "flock" -> n[0] - n[2] - 40f..n[0] + n[2] + 40f
        kind == "embers" -> n[0] - 60f..n[1] + 60f
        else -> n[0] - 150f..n[0] + 150f
    }

    private fun inside(x: Float, y: Float): Boolean {
        var c = false; var j = pts.lastIndex
        for (i in pts.indices) {
            val a = pts[i]; val b = pts[j]
            if ((a[1] > y) != (b[1] > y) && x < (b[0] - a[0]) * (y - a[1]) / (b[1] - a[1]) + a[0]) c = !c
            j = i
        }
        return c
    }
}

/** Efekty mapy světa. */
internal fun loadMapFx(context: Context): List<BgFx> =
    JSONArray(context.assets.open("mapa_fx.json").bufferedReader().use { it.readText() }).let { a -> List(a.length()) { parseBgFx(a.getJSONArray(it), 500 + it) } }

private var bgFxCache: Map<String, List<BgFx>>? = null

private fun loadBgFx(context: Context): Map<String, List<BgFx>> = bgFxCache ?: run {
    val root = JSONObject(context.assets.open("bojiste_fx.json").bufferedReader().use { it.readText() })
    root.keys().asSequence().associateWith { id ->
        val a = root.getJSONArray(id)
        List(a.length()) { i -> parseBgFx(a.getJSONArray(i), id.length * 1000 + i) }
    }.also { bgFxCache = it }
}

private fun parseBgFx(e: JSONArray, seed: Int): BgFx {
    val nums = ArrayList<Float>(); var color = Color.White; var pts = emptyList<FloatArray>()
    for (i in 1 until e.length()) when (val v = e.get(i)) {
        is Number -> nums += v.toFloat()
        is String -> color = Color(0xFF000000 or v.toLong(16))
        is JSONArray -> pts = List(v.length()) { p -> v.getJSONArray(p).let { q -> FloatArray(q.length()) { q.getDouble(it).toFloat() } } }
    }
    return BgFx(e.getString(0), nums.toFloatArray(), color, pts, seed)
}

/** Efekty pro pozadí [bgRes], prázdné = pozadí stojí. */
@Composable
internal fun rememberBattlefieldFx(@DrawableRes bgRes: Int): List<BgFx> {
    val context = LocalContext.current.applicationContext
    return remember(bgRes) { loadBgFx(context)[context.resources.getResourceEntryName(bgRes).removePrefix("castle_background_")].orEmpty() }
}

private const val TAU = (2 * PI).toFloat()
private val Hot = Color(0xFFFFE2A0)
private val Flame = Color(0xFFFF7A2B)

/** Vzestup a zmizení částice: rychlý náběh, pozvolný konec. */
private fun rise(p: Float) = (p / 0.15f).coerceAtMost(1f) * (1f - p)
private fun edge(p: Float) = (p / 0.12f).coerceAtMost(1f) * ((1f - p) / 0.12f).coerceAtMost(1f)

internal fun AmbienceScope.battlefieldFx(all: List<BgFx>) { for (e in all) draw(e) }
internal fun AmbienceScope.battlefieldFx(one: BgFx) = draw(one)

private fun AmbienceScope.draw(e: BgFx) {
    val n = e.n; val t = time; val ph = e.phase
    when (e.kind) {
        "fire" -> {
            val (x, y, r) = n
            val f = 0.5f + 0.22f * sin(t * 7.1f + ph) + 0.16f * sin(t * 12.7f + ph * 2f) + 0.10f * sin(t * 19.3f + ph * 3f)
            light(x, y, r * (2.4f + 0.6f * f), Flame, 0.14f + 0.22f * f)
            for (i in 0 until 4) {                                    // jazyky plamene
                val p = (t * (1.1f + 0.13f * i) + i * 0.25f + ph) % 1f
                light(x + sin(ph + i * 2.4f + t * 3f) * r * 0.35f * (1f - p), y + r * (0.5f - 1.7f * p), r * (0.75f - 0.45f * p), if (i % 2 == 0) Flame else Hot, 0.45f * rise(p))
            }
            if (r >= 6f) for (i in 0 until 4) {                       // jiskry
                val p = (t / 2.1f + i * 0.27f + ph) % 1f
                dot(x + sin(i * 2.4f + ph + p * 6f) * r * (0.4f + 0.8f * p), y - r * (0.6f + 3.4f * p), 0.9f, Hot, 0.85f * rise(p))
            }
        }
        "light" -> {
            val f = 0.5f + 0.25f * sin(t * 2.3f + ph) + 0.15f * sin(t * 5.9f + ph * 2f) + 0.10f * sin(t * 11.3f + ph * 3f)
            light(n[0], n[1], n[2] * (1.7f + 0.5f * f), e.color, 0.08f + 0.40f * f)
        }
        "pulse" -> {
            val f = 0.5f + 0.35f * sin(t * 1.1f + ph) + 0.15f * sin(t * 2.7f + ph * 2f)
            light(n[0], n[1], n[2] * (1.5f + 0.4f * f), e.color, 0.05f + 0.24f * f)
        }
        "smoke" -> for (i in 0 until 5) {
            val p = (t / 7.5f + ph + i / 5f) % 1f
            glow(n[0] + (n[3] * 1.1f * p + sin(p * 5.2f + ph + i) * n[3] * 0.35f) * p, n[1] - n[2] * p, n[3] * (0.5f + 1.2f * p), e.color, 0.42f * n[4] * rise(p))
        }
        "mist" -> for (i in 0 until 5) {
            val p = (t * (0.011f + 0.004f * (i % 3)) + i * 0.2f + ph) % 1f
            val h = (n[1] - n[0]) / 2f
            haze(-200f + 1600f * p, n[0] + h * (0.7f + 0.6f * ((i * 0.37f) % 1f)) + sin(t * 0.3f + i) * 2f, 170f + 40f * (i % 2), h, e.color, 0.36f * n[2] * edge(p))
        }
        "snow" -> for (q in e.parts) {
            val d = q[0] * q[0]
            val y = (q[1] * 440f + t * (22f + 50f * d + q[2] * 14f)) % 440f - 20f
            val x = (q[3] * 1300f + t * (14f + 40f * d + q[2] * 18f) + sin(t * (0.6f + q[4] * 1.6f) + q[5] * TAU) * (3f + q[4] * 9f)) % 1300f - 50f
            dot(x, y, 0.7f + 1.7f * d, Color.White, 0.28f + 0.5f * d)
        }
        "rain" -> for (q in e.parts) {
            val v = 420f + 260f * q[0]; val len = 10f + 14f * q[0]
            val y = (q[1] * 440f + t * v) % 440f - 20f
            val x = (q[2] * 1300f - t * v * 0.16f) % 1300f; val xx = if (x < 0f) x + 1300f else x
            streak(xx - 50f, y, xx - 50f - len * 0.16f, y + len, 0.5f + 0.4f * q[0], Color(0xFFCFDCE8), (0.22f + 0.32f * q[0]) * n[1])
        }
        "embers" -> for (q in e.parts) {
            val p = (t / (2.6f + q[2] * 4.5f) + q[3]) % 1f
            val x = n[0] + q[0] * (n[1] - n[0]) + (-10f + 34f * q[4]) * p + sin(t * (1f + q[5] * 2.2f) + q[4] * TAU) * 7f * p
            val y = n[2] + q[1] * (n[3] - n[2]) - (45f + 90f * q[5]) * p
            val a = rise(p) * (1f - p)
            light(x, y, 2.6f + 3f * q[4], e.color, 0.5f * a)
            dot(x, y, 0.7f + 0.8f * q[4], Hot, 0.95f * a)
        }
        "motes" -> for (q in e.parts) {
            val p = (t * (0.015f + 0.02f * q[0]) + q[1]) % 1f
            glow(-20f + 1240f * p, n[0] + q[2] * (n[1] - n[0]) + sin(t * (0.5f + q[3] * 1.2f) + q[4] * TAU) * (3f + 8f * q[5]), 1.4f + 1.8f * q[5], e.color, (0.25f + 0.3f * q[0]) * edge(p))
        }
        "bolt" -> {
            val period = 11f + 1.4f * ph                               // každý blesk jindy, 11–20 s
            val s = t + period * 0.55f; val k = (s / period).toInt(); val q = s - k * period
            if (q < 0.55f) {
                val a = when { q < 0.07f -> 1f; q < 0.13f -> 0.25f; q < 0.20f -> 0.9f; else -> 0.9f * (0.55f - q) / 0.35f }
                val r = Random(k * 31 + ph.toBits())
                haze(n[0], n[1] + (n[2] - n[1]) * 0.3f, 300f, 110f, e.color, 0.38f * a)
                var x = n[0] - 45f + 90f * r.nextFloat(); var y = n[1]
                val steps = 9; val dy = (n[2] - n[1]) / steps; val w = ((n[2] - n[1]) / 120f).coerceIn(0.55f, 1f)
                repeat(steps) { i ->
                    val x2 = x + (r.nextFloat() - 0.45f) * dy * 1.7f; val y2 = y + dy
                    bolt(x, y, x2, y2, w * (1f - 0.05f * i), e.color, a)
                    if (r.nextFloat() < 0.35f) { val s2 = if (r.nextBoolean()) 1f else -1f; bolt(x2, y2, x2 + s2 * dy * (0.6f + 0.9f * r.nextFloat()), y2 + dy * 1.3f, 0.45f * w, e.color, a * 0.7f) }
                    x = x2; y = y2
                }
            }
        }
        "water" -> {
            sway(e.poly, 1.1f)
            for (g in e.glints) {
                val a = sin(t * (0.7f + g[2]) + g[3] * TAU).coerceAtLeast(0f).let { it * it }
                val w = 2.5f + 5f * g[2]; val x = g[0] + sin(t * 0.5f + g[3] * TAU) * 4f
                streak(x - w, g[1], x + w, g[1], 0.7f, e.color, 0.55f * a)
            }
        }
        "falls" -> {
            val h = n[2] - n[1]
            for (q in e.parts) {
                val p = (t * (0.55f + 0.35f * q[0]) * (90f / h).coerceIn(0.5f, 1.6f) + q[1]) % 1f
                val x = n[0] + (q[2] - 0.5f) * n[3]; val y = n[1] + h * p * p
                streak(x, y, x, (y + h * (0.08f + 0.12f * p)).coerceAtMost(n[2]), 0.5f + 0.6f * q[3], e.color, 0.38f * edge(p))
            }
            for (i in 0 until 3) {                                     // tříšť dole
                val p = (t / 3.2f + i / 3f) % 1f
                haze(n[0] + (i - 1) * n[3] * 0.6f, n[2] - 5f * p, n[3] * (0.8f + 1.4f * p) + 4f, 4f + 6f * p, e.color, 0.26f * rise(p))
            }
        }
        "grass" -> sway(e.poly, 0.7f)
        "birds" -> repeat(n[4].toInt()) { i ->
            val a = t * (0.32f + 0.05f * (i % 5)) + i * 1.05f; val z = 0.55f + 0.45f * ((i * 0.37f) % 1f)
            val x = n[0] + cos(a) * n[2] * z; val y = n[1] + sin(a) * n[3] * z + sin(a * 2.3f) * 2f
            val w = sin(t * 9f + i) * 0.9f; val c = Color(0xFF0B0A10)
            streak(x - 2.4f, y - 0.5f + w, x, y, 0.7f, c, 0.8f); streak(x, y, x + 2.4f, y - 0.5f + w, 0.7f, c, 0.8f)
        }
        "lava" -> e.pts.forEachIndexed { i, p ->
            val f = 0.5f + 0.35f * sin(t * (0.8f + 0.07f * i) + i * 2.1f + ph) + 0.15f * sin(t * 2.9f + i)
            light(p[0], p[1], p[2] * (1f + 0.25f * f), e.color, 0.06f + 0.22f * f)
        }
        // ── Jen mapa světa ──
        "beam" -> {                                                    // otáčivé světlo majáku: [x, y, dosah]
            val c = cos(t * 0.8f)
            haze(n[0] + c * n[2] * 0.5f, n[1], kotlin.math.abs(c) * n[2] * 0.55f, 9f, e.color, 0.20f)
            light(n[0], n[1], 26f + 16f * (1f - kotlin.math.abs(c)), e.color, 0.35f + 0.4f * (1f - kotlin.math.abs(c)))
        }
        "swirl" -> for (i in 0 until 9) {                              // jiskry krouží kolem portálu: [x, y, rx, ry]
            val a = t * (0.9f + 0.12f * (i % 3)) + i * TAU / 9f; val z = 0.75f + 0.3f * sin(t * 0.8f + i * 1.7f)
            val x = n[0] + cos(a) * n[2] * z; val y = n[1] + sin(a) * n[3] * z
            light(x, y, 9f, e.color, 0.5f); dot(x, y, 1.3f, Color.White, 0.6f)
        }
    }
}

private fun AmbienceScope.bolt(x0: Float, y0: Float, x1: Float, y1: Float, w: Float, c: Color, a: Float) {
    streak(x0, y0, x1, y1, 6f * w, c, 0.18f * a)
    streak(x0, y0, x1, y1, 2.6f * w, c, 0.5f * a)
    streak(x0, y0, x1, y1, 1.0f * w, Color.White, a)
}
