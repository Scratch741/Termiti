package com.example.termiti

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// ============================================================
// CastleDamage.kt – hrad a hradba, které se při zásazích opravdu rozpadají a opravují
//
// Každá stavba má pět obrázků na stejném čtvercovém plátně (celá → popraskaná → pobořená →
// zřícenina → sutiny, drawable-nodpi/<id>_dmg0–4.webp) a popis v CastleDamageData.kt (generuje
// tools/castle_damage.py). Stavba stojí na zemi celá a s výstavbou jen roste.
//  - Pád do horšího stavu: chybějící části se utrhnou jako kusy staré kresby a spadnou.
//  - Oprava: jeden ze tří efektů podle [RepairKind] (náhodně, s váhami).
//  - Světla v oknech blikají jako svíčky, zříceniny hoří.
// Až přibudou efekty karet (ohnivá koule, meč, střela), zavolají [CastleFx.change] v okamžiku
// dopadu; místo zásahu je [CastleFx.flashX] / [CastleFx.flashY].
// ============================================================

/** Popis stavby se stavy poškození (rozměry v podílech strany plátna). */
internal class DamageSpec(
    val stages: List<Int>,
    /** Strana plátna v násobku šířky plochy na bojišti. */
    val side: Float,
    /** Výška paty a výška celé stavby na plátně. */
    val groundV: Float,
    val heightV: Float,
    /** Podíl životů k maximu, od kterého platí stav 0, 1, 2 a 3 (níž a při 0 životech jsou sutiny). 0,428 = „43 %“ tak, aby start 30 / 70 byl ještě celý; hradba má 0,37 kvůli startu 15 / 40. */
    private val limits: List<Float>,
    /** Velikost při málo životech a podíl životů, od kterého stavba roste na 100 %. */
    private val minSize: Float,
    private val growFrom: Float,
    /** Výška stavů vůči celé stavbě (odkud vyletují čísla životů). */
    private val stageHeight: List<Float>,
    /** Ohniště podle stavu: x, y v obrázku (0–1) a síla. */
    val fires: List<List<Triple<Float, Float, Float>>>,
    /** Světla v oknech podle stavu: x, y a poloměr (v podílu plátna). */
    val lights: List<List<Triple<Float, Float, Float>>>
) {
    fun stageOf(frac: Float, hp: Int) = if (hp <= 0) 4 else limits.indexOfFirst { frac >= it }.let { if (it < 0) 4 else it }
    fun sizeOf(frac: Float) = minSize + (1f - minSize) * ((frac - growFrom) / (1f - growFrom)).coerceIn(0f, 1f)
    /** Výška stavby v podílu šířky plochy. */
    fun heightPerWidth(hp: Int, maxHp: Float): Float {
        val f = hp / maxHp
        return heightV * side * sizeOf(f) * stageHeight[stageOf(f, hp)]
    }
}

internal val NO_POINTS: List<List<Triple<Float, Float, Float>>> = List(5) { emptyList() }

/** Stavy poškození skinu hradu nebo hradby; null = skin je nemá, stavba zajíždí do země. */
internal fun damageSpec(@DrawableRes resId: Int): DamageSpec? = DAMAGE_SPECS[resId]

/** Efekt opravy. Pořadí oblíbenosti podle uživatele: runy > magie > stavění. */
internal enum class RepairKind { RUNES, MAGIC, SCAFFOLD }
private fun randomRepair(): RepairKind {
    val r = Random.nextFloat()
    return if (r < 0.45f) RepairKind.RUNES else if (r < 0.80f) RepairKind.MAGIC else RepairKind.SCAFFOLD
}

/** Rozlišení masek a síť kusů, na které se stavba láme. */
private const val Q = 100
private const val GRID = 20
private const val CELL = Q / GRID

/** Měkký šum 0–1 pro nepravidelný okraj přechodu. */
private val NOISE: FloatArray by lazy {
    val octaves = listOf(6 to 0.5f, 15 to 0.32f, 34 to 0.18f).map { (n, w) -> Triple(n, w, FloatArray((n + 1) * (n + 1)) { Random.nextFloat() }) }
    FloatArray(Q * Q) { i ->
        var v = 0f
        octaves.forEach { (n, w, t) ->
            val x = (i % Q) / Q.toFloat() * n; val y = (i / Q) / Q.toFloat() * n
            val a = x.toInt(); val b = y.toInt(); val u = smooth(x - a); val q = smooth(y - b)
            fun k(p: Int, r: Int) = t[r * (n + 1) + p]
            v += w * ((k(a, b) * (1 - u) + k(a + 1, b) * u) * (1 - q) + (k(a, b + 1) * (1 - u) + k(a + 1, b + 1) * u) * q)
        }
        v
    }
}
private fun smooth(x: Float): Float { val c = x.coerceIn(0f, 1f); return c * c * (3f - 2f * c) }
private fun ease(x: Float): Float = if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f).let { it * it * it } / 2f

/** Načtené obrázky stavů jedné stavby; [px] = zmenšeniny [Q]×[Q] pro porovnávání stavů. */
internal class StageArt(val images: List<ImageBitmap>, val px: List<IntArray>, val brushes: List<ShaderBrush>, val bmps: List<Bitmap>, val seat: Seat)

internal fun loadStages(res: Resources, spec: DamageSpec, @DrawableRes scene: Int): StageArt {
    val raw = spec.stages.map { BitmapFactory.decodeResource(res, it, BitmapFactory.Options().apply { inScaled = false }) }
    val px = raw.map { b ->
        var s = b
        while (s.width / 2 >= Q) s = Bitmap.createScaledBitmap(s, s.width / 2, s.height / 2, true)
        s = Bitmap.createScaledBitmap(s, Q, Q, true)
        IntArray(Q * Q).also { s.getPixels(it, 0, Q, 0, 0, Q, Q) }
    }
    val (bmps, seat) = seatStages(res, raw, scene, res.getResourceEntryName(spec.stages[0]))   // barvy, stín a porost scény
    val imgs = bmps.map { it.asImageBitmap() }
    return StageArt(imgs, px, imgs.map { ShaderBrush(ImageShader(it)) }, bmps, seat)
}

internal enum class DustKind { STONE, GOLD, SMOKE }
internal class DustPuff(var x: Float, var y: Float, var vx: Float, var vy: Float, val r: Float, val life: Float, val kind: DustKind, var t: Float = 0f)
internal enum class RubbleKind { STONE, EMBER, GLINT }
internal class RubbleSpark(var x: Float, var y: Float, var vx: Float, var vy: Float, val s: Float, val spin: Float, val life: Float, val kind: RubbleKind, var a: Float = 0f, var t: Float = 0f)
/** Svítící smítko magie / run. */
internal class Mote(var x: Float, var y: Float, var vx: Float, var vy: Float, val s: Float, val life: Float, val color: Color, var t: Float = 0f)
/** Padající kus kresby. */
internal class CastleChunk(val stage: Int, val cell: Int, val path: Path, var x: Float, var y: Float, var vx: Float, var vy: Float, val spin: Float, val delay: Float, val k: Float, var a: Float = 0f, var t: Float = 0f, var hitAt: Float = -1f)
/** Kámen vracející se na své místo. */
internal class RepairStone(val cell: Int, val path: Path, val at: Float, val flight: Float, val sx: Float, val sw: Float, val spin: Float)

/** Jemný kruh pro prach, kouř a světla (přebarvuje se filtrem) – přechody pro každý obláček by byly drahé. */
internal val castleDot: ImageBitmap by lazy {
    val n = 64
    val px = IntArray(n * n) { i ->
        val dx = (i % n - n / 2f + 0.5f) / (n / 2f); val dy = (i / n - n / 2f + 0.5f) / (n / 2f)
        val d = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtMost(1f)
        val a = ((1f - d) * (1f - d) * (1f + 2f * d) * 255).roundToInt()
        (a shl 24) or 0xFFFFFF
    }
    Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888).asImageBitmap()
}
private val TINT_STONE = ColorFilter.tint(Color(0xFF786C5C))
private val TINT_GOLD  = ColorFilter.tint(Color(0xFFAA9669))
private val TINT_SMOKE = ColorFilter.tint(Color(0xFF262222))
private val TINT_LIGHT = ColorFilter.tint(Color(0xFFFFA646))
private val RUNE_COLOR = Color(0xFFFF822D)

/** Přebarvení podle jasu: rozžhavený kámen / záře magie v barvě strany. */
private fun glowFilter(rk: Float, rb: Float, gk: Float, gb: Float, bk: Float, bb: Float) = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
    0.30f * rk, 0.59f * rk, 0.11f * rk, 0f, rb,
    0.30f * gk, 0.59f * gk, 0.11f * gk, 0f, gb,
    0.30f * bk, 0.59f * bk, 0.11f * bk, 0f, bb,
    0f, 0f, 0f, 1f, 0f
)))
private val HOT_FILTER     = glowFilter(1.1f, 125f, 0.85f, 52f, 0.4f, 10f)
private val TEAL_FILTER    = glowFilter(0.5f, 30f, 0.9f, 105f, 0.85f, 95f)
private val CRIMSON_FILTER = glowFilter(1.0f, 115f, 0.4f, 25f, 0.4f, 25f)

/** Nepravidelný obrys kusu kresby v souřadnicích obrázku (střed kusu = počátek). */
private fun stonePath(cellPx: Float): Path = Path().apply {
    val n = 7
    for (k in 0 until n) {
        val an = k / n.toFloat() * 2f * PI.toFloat() + (Random.nextFloat() - 0.5f) * 0.4f
        val r = cellPx * (0.5f + 0.26f * Random.nextFloat())
        if (k == 0) moveTo(cos(an) * r, sin(an) * r) else lineTo(cos(an) * r, sin(an) * r)
    }
    close()
}

/** Stav animace jedné stavby. Souřadnice v px plochy; mění se jen v kreslicí smyčce. */
internal class CastleFx(val spec: DamageSpec, val art: StageArt, val side0: Color) {
    var w = 0f; var h = 0f; var side = 0f
    var stage = -1; var prev = 0; var tr = 1f; var up = false
    var kind = RepairKind.MAGIC
    /** Vzhled příští opravy podle zahrané karty (BattleFxEffects4); null = náhodný. */
    var forced: RepairKind? = null
    var vis = 0.8f; var visTo = 0.8f
    var flash = 0f; var flashX = 0f; var flashY = 0f
    /** Doznívající záře po opravě (i malé, beze změny stavu). */
    var pulse = 0f
    var time = 0f; private var smokeT = 0f
    val puffs = ArrayList<DustPuff>(); val sparks = ArrayList<RubbleSpark>(); val motes = ArrayList<Mote>()
    val chunks = ArrayList<CastleChunk>(); val stones = ArrayList<RepairStone>()
    val stoneImg get() = art.images[0].width / GRID.toFloat()

    // Masky: [front] = kde už platí nový stav, [glow] = záře čela opravy
    private val thr = FloatArray(Q * Q); private val diff = FloatArray(Q * Q); private val gone = BooleanArray(Q * Q)
    private var emit = IntArray(0)
    private val buf = IntArray(Q * Q)
    private val frontBmp = Bitmap.createBitmap(Q, Q, Bitmap.Config.ARGB_8888)
    private val glowBmp  = Bitmap.createBitmap(Q, Q, Bitmap.Config.ARGB_8888)
    val front = frontBmp.asImageBitmap(); val glow = glowBmp.asImageBitmap()

    private val q get() = side / 470f              // rychlosti jsou laděné na stranu 470 px
    val unit get() = q
    val groundY get() = h - 2f * q
    fun px(u: Float) = w / 2f + (u - 0.5f) * side * vis
    fun py(v: Float) = groundY + (v - spec.groundV) * side * vis
    val halfWidth get() = min(w * 0.62f, side * 0.4f) * (0.6f + 0.4f * vis)

    val busy get() = tr < 1f || pulse > 0.01f || flash > 0.02f || abs(vis - visTo) > 0.001f ||
        puffs.isNotEmpty() || sparks.isNotEmpty() || motes.isNotEmpty() || chunks.isNotEmpty()
    val glowColor get() = if (kind == RepairKind.RUNES) RUNE_COLOR else side0

    private fun rnd(a: Float, b: Float) = a + (b - a) * Random.nextFloat()

    private fun puff(x: Float, y: Float, n: Int, spread: Float, size: Float, k: DustKind) = repeat(n) {
        puffs.add(DustPuff(x + rnd(-spread, spread) * q, y + rnd(-6f, 6f) * q, rnd(-spread, spread) * 0.9f * q, rnd(-38f, -6f) * q, rnd(0.6f, 1.2f) * size * q, rnd(0.9f, 1.9f), k))
    }
    private fun glint(x: Float, y: Float, n: Int) = repeat(n) {
        sparks.add(RubbleSpark(x, y, rnd(-110f, 110f) * q, rnd(-150f, -20f) * q, rnd(1.4f, 2.6f) * q, 0f, rnd(0.25f, 0.55f), RubbleKind.GLINT))
    }

    fun init(frac: Float, hp: Int) {
        stage = spec.stageOf(frac, hp); visTo = spec.sizeOf(frac); vis = visTo; tr = 1f
    }

    /** Změna životů: zásah nebo oprava. */
    fun change(frac: Float, hp: Int, delta: Int) {
        val ns = spec.stageOf(frac, hp)
        visTo = spec.sizeOf(frac)
        if (side <= 0f) { stage = ns; return }
        if (delta < 0) {
            flash = 1f
            flashX = px(rnd(0.36f, 0.64f)); flashY = py(if (stage == 4) spec.groundV - 0.08f else spec.groundV - spec.heightV * rnd(0.3f, 0.7f))
            repeat(8 + min(26, -delta)) {
                sparks.add(RubbleSpark(flashX, flashY, rnd(-150f, 150f) * q, rnd(-230f, -40f) * q, rnd(2f, 6f) * q, rnd(-500f, 500f), rnd(0.8f, 1.5f), if (Random.nextFloat() < 0.2f) RubbleKind.EMBER else RubbleKind.STONE))
            }
            puff(flashX, flashY, 5, 16f, 15f, DustKind.STONE)
            if (ns > stage) {
                collapse(stage, ns)
                prev = stage; stage = ns; tr = 0f; up = false; pulse = 0f
                repeat(7) { puff(w / 2f + rnd(-1f, 1f) * halfWidth * 0.9f, groundY - 8f * q, 3, 34f, 30f, DustKind.STONE) }
            }
        } else if (delta > 0) {
            kind = forced ?: randomRepair()
            forced = null
            if (ns < stage) startRepair(stage, ns) else { pulse = 1f; smallRepair() }
        }
    }

    private fun smallRepair() = repeat(16) {
        val x = px(rnd(0.3f, 0.7f)); val y = py(spec.groundV - spec.heightV * rnd(0.1f, 0.8f))
        when (kind) {
            RepairKind.MAGIC    -> motes.add(Mote(x, groundY, (x - w / 2f) * 0.1f, rnd(-230f, -110f) * q, rnd(1.6f, 3.2f) * q, rnd(0.8f, 1.4f), side0))
            RepairKind.RUNES    -> motes.add(Mote(x, y, rnd(-15f, 15f) * q, rnd(-80f, -30f) * q, rnd(1.6f, 3.2f) * q, rnd(0.7f, 1.3f), RUNE_COLOR))
            RepairKind.SCAFFOLD -> { if (it < 9) glint(x, y, 3); if (it < 3) puff(w / 2f + rnd(-1f, 1f) * halfWidth, groundY - 5f * q, 2, 30f, 14f, DustKind.GOLD) }
        }
    }

    private fun alphaOf(p: IntArray, i: Int) = p[i] ushr 24

    /** Kusy staré kresby, které v novém stavu chybí, se utrhnou a spadnou. */
    private fun collapse(a: Int, b: Int) {
        val pa = art.px[a]; val pb = art.px[b]
        for (i in 0 until Q * Q) gone[i] = alphaOf(pa, i) > 90 && alphaOf(pb, i) < alphaOf(pa, i) - 70
        val k = side * vis / art.images[0].width
        for (c in 0 until GRID * GRID) {
            val gx = c % GRID; val gy = c / GRID
            var n = 0
            for (y in 0 until CELL) for (x in 0 until CELL) if (gone[(gy * CELL + y) * Q + gx * CELL + x]) n++
            if (n < CELL * CELL * 0.4f) continue
            val u = (gx + 0.5f) / GRID; val v = (gy + 0.5f) / GRID
            chunks.add(CastleChunk(a, c, stonePath(stoneImg), px(u), py(v), (rnd(-55f, 55f) + (u - 0.5f) * 70f) * q, rnd(-70f, 20f) * q, rnd(-230f, 230f), rnd(0f, 0.28f) + v * 0.12f, k))
        }
    }

    private fun startRepair(a: Int, b: Int) {
        prev = a; stage = b; tr = 0f; up = true; pulse = 0f
        val pa = art.px[a]; val pb = art.px[b]
        val top = spec.groundV - spec.heightV
        for (i in 0 until Q * Q) {
            val aa = alphaOf(pa, i); val ab = alphaOf(pb, i)
            var d = abs(aa - ab) * 1.2f
            if (aa > 60 && ab > 60) for (s in intArrayOf(16, 8, 0)) d += 0.9f * abs(((pa[i] ushr s) and 255) - ((pb[i] ushr s) and 255))
            diff[i] = smooth((d - 40f) / 110f)
            val hgt = ((spec.groundV - (i / Q) / Q.toFloat()) / (spec.groundV - top)).coerceIn(0f, 1.05f)
            thr[i] = hgt * 0.72f + NOISE[i] * 0.3f - 0.06f
        }
        emit = (0 until Q * Q step 3).filter { diff[it] > 0.5f }.toIntArray()
        stones.clear()
        if (kind != RepairKind.RUNES) for (c in 0 until GRID * GRID) {
            val gx = c % GRID; val gy = c / GRID
            var n = 0
            for (y in 0 until CELL) for (x in 0 until CELL) { val i = (gy * CELL + y) * Q + gx * CELL + x; if (alphaOf(pb, i) > 120 && alphaOf(pa, i) < 70) n++ }
            if (n < CELL * CELL * 0.35f) continue
            val i = (gy * CELL + CELL / 2) * Q + gx * CELL + CELL / 2
            stones.add(RepairStone(c, stonePath(stoneImg), thr[i], rnd(0.2f, 0.32f), rnd(-1f, 1f), rnd(-1f, 1f), rnd(-280f, 280f)))
        }
        if (kind == RepairKind.SCAFFOLD) repeat(5) { puff(w / 2f + rnd(-1f, 1f) * halfWidth, groundY - 5f * q, 2, 30f, 18f, DustKind.GOLD) }
    }

    val progress get() = tr * 1.12f

    /** Přepočítá masky pro aktuální snímek. */
    fun updateMasks() {
        if (tr >= 1f) return
        if (up) {
            val e = progress; val edge = if (kind == RepairKind.SCAFFOLD) 0.02f else 0.035f
            for (i in buf.indices) buf[i] = (smooth((e - thr[i]) / edge + 0.5f) * 255f).toInt() shl 24
            frontBmp.setPixels(buf, 0, Q, 0, 0, Q, Q)
            if (kind != RepairKind.SCAFFOLD) {
                val len = if (kind == RepairKind.MAGIC) 0.1f else 0.26f
                for (i in buf.indices) {
                    val d = e - thr[i]
                    val g = if (diff[i] < 0.02f) 0f else diff[i] * (if (d < 0f) smooth((d + 0.07f) / 0.07f) * 0.5f else exp(-d / len * 2.6f))
                    buf[i] = (g.coerceIn(0f, 1f) * 255f).toInt() shl 24
                }
                glowBmp.setPixels(buf, 0, Q, 0, 0, Q, Q)
            }
        } else {
            for (i in buf.indices) buf[i] = if (gone[i]) 255 shl 24 else (smooth((tr * 1.3f - NOISE[i] - 0.05f) / 0.16f) * 255f).toInt() shl 24
            frontBmp.setPixels(buf, 0, Q, 0, 0, Q, Q)
        }
    }

    fun step(dt: Float) {
        time += dt
        vis += (visTo - vis) * min(1f, dt * 5f)
        if (tr < 1f) {
            tr = min(1f, tr + dt / (if (!up) 0.75f else if (kind == RepairKind.SCAFFOLD) 3f else 2.4f))
            if (up) {
                repeat(if (kind == RepairKind.RUNES) 4 else 3) {
                    if (emit.isEmpty()) return@repeat
                    val i = emit[Random.nextInt(emit.size)]
                    if (abs(thr[i] - progress) > 0.04f) return@repeat
                    val x = px((i % Q) / Q.toFloat()); val y = py((i / Q) / Q.toFloat())
                    when (kind) {
                        RepairKind.MAGIC    -> motes.add(Mote(x, y, rnd(-14f, 14f) * q, rnd(-45f, -10f) * q, rnd(1.1f, 2.4f) * q, rnd(0.5f, 1f), side0))
                        RepairKind.RUNES    -> motes.add(Mote(x, y, rnd(-14f, 14f) * q, rnd(-75f, -25f) * q, rnd(1.1f, 2.6f) * q, rnd(0.6f, 1.4f), RUNE_COLOR))
                        RepairKind.SCAFFOLD -> if (Random.nextFloat() < 0.5f) glint(x, y, 2) else puff(x, y + 5f * q, 1, 6f, 9f, DustKind.GOLD)
                    }
                }
                if (kind == RepairKind.MAGIC && Random.nextFloat() < dt * 40f) {
                    val an = rnd(0f, 6.28f)
                    motes.add(Mote(w / 2f + cos(an) * halfWidth, groundY + sin(an) * halfWidth * 0.12f, 0f, rnd(-150f, -60f) * q, rnd(1.3f, 2.8f) * q, rnd(0.7f, 1.5f), side0))
                }
                if (tr >= 1f && kind != RepairKind.SCAFFOLD) pulse = 0.5f
            }
            updateMasks()
        }
        pulse = max(0f, pulse - dt / 1.3f)
        flash *= exp(-dt * 9f)
        chunks.forEach { c ->
            c.t += dt
            if (c.t < c.delay) return@forEach
            c.vy += 900f * q * dt; c.x += c.vx * dt; c.y += c.vy * dt
            if (c.hitAt < 0f) c.a += c.spin * dt
            if (c.y > groundY) {
                c.y = groundY
                if (c.hitAt < 0f) {
                    c.hitAt = c.t; c.vy *= -0.22f; c.vx *= 0.5f
                    if (Random.nextFloat() < 0.4f) puff(c.x, groundY - 4f * q, 1, 12f, 18f, DustKind.STONE)
                } else { c.vy = 0f; c.vx *= 0.8f }
            }
        }
        chunks.removeAll { it.hitAt >= 0f && it.t - it.hitAt > 0.8f }
        puffs.forEach { p -> p.t += dt; p.x += p.vx * dt; p.y += p.vy * dt; p.vx *= 0.985f }
        puffs.removeAll { it.t >= it.life }
        motes.forEach { m -> m.t += dt; m.x += m.vx * dt; m.y += m.vy * dt; m.vx += sin(m.t * 6f + m.s * 9f) * 40f * q * dt }
        motes.removeAll { it.t >= it.life }
        sparks.forEach { s ->
            s.t += dt
            if (s.kind != RubbleKind.EMBER) s.vy += 620f * q * dt
            s.x += s.vx * dt; s.y += s.vy * dt; s.a += s.spin * dt
            if (s.kind == RubbleKind.STONE && s.y > groundY) { s.y = groundY; s.vy *= -0.3f; s.vx *= 0.6f }
        }
        sparks.removeAll { it.t >= it.life }
        // oheň: jiskry a kouř
        smokeT += dt
        val smoke = smokeT > 0.16f
        if (smoke) smokeT = 0f
        if (tr >= 1f || !up) spec.fires[stage].forEach { (u, v, p) ->
            if (Random.nextFloat() < dt * 5f * p) sparks.add(RubbleSpark(px(u) + rnd(-12f, 12f) * q, py(v), rnd(-14f, 20f) * q, rnd(-85f, -35f) * q, rnd(1f, 2.2f) * q, 0f, rnd(0.9f, 1.8f), RubbleKind.EMBER))
            if (smoke && Random.nextFloat() < 0.55f * p) puffs.add(DustPuff(px(u) + rnd(-8f, 8f) * q, py(v) - 10f * q, rnd(4f, 20f) * q, rnd(-52f, -28f) * q, rnd(12f, 20f) * p * q, rnd(2f, 3.2f), DustKind.SMOKE))
        }
    }
}

@Composable
internal fun CrumblingBuilding(spec: DamageSpec, hp: Int, maxHp: Float, isPlayer: Boolean, modifier: Modifier = Modifier, wall: Boolean = false,
                               /** Prapor hráče na hradu i hradbě (body [CASTLE_BANNERS] podle [buildingRes]); null = bez praporů. */
                               bannerRes: Int? = null, buildingRes: Int = 0,
                               /** Kam předat stav pro stín kreslený pod oběma stavbami ([drawSeatShadow]). */
                               shadow: SeatShadow? = null) {
    val context = LocalContext.current
    val still   = remember { isLowEndDevice(context) }     // slabé zařízení: jen obrázky stavů bez částic
    val scene = LocalBattleScene.current
    val art by produceState<StageArt?>(null, spec, scene) { value = withContext(Dispatchers.Default) { loadStages(context.resources, spec, scene) } }
    val scaffold by produceState<ImageBitmap?>(null) {
        value = withContext(Dispatchers.Default) {
            BitmapFactory.decodeResource(context.resources, R.drawable.castle_scaffold, BitmapFactory.Options().apply { inScaled = false })?.asImageBitmap()
        }
    }
    val a = art ?: return
    val frac = hp / maxHp
    val fx = remember(a) { CastleFx(spec, a, if (isPlayer) TealLight else Color(0xFFFF5A5A)).also { it.init(frac, hp) } }
    val lastHp = remember(a) { intArrayOf(hp) }
    var tick by remember { mutableLongStateOf(0L) }
    val battleFx = LocalBattleFx.current
    androidx.compose.runtime.DisposableEffect(battleFx, fx) {
        battleFx?.setBuilding(isPlayer, wall, fx)
        shadow?.fx = fx
        onDispose { battleFx?.setBuilding(isPlayer, wall, null, fx); if (shadow?.fx === fx) shadow.fx = null }
    }

    LaunchedEffect(a, hp, maxHp) {
        val delta = hp - lastHp[0]
        // Hrad soupeře právě padl → rozpad lehce zavibruje
        if (!isPlayer && !wall && hp <= 0 && lastHp[0] > 0) Haptics.crumble()
        lastHp[0] = hp
        if (still || delta == 0) { if (!fx.busy || still) fx.init(frac, hp) }
        else { fx.change(frac, hp, delta); fx.updateMasks() }
        tick++
        if (still) return@LaunchedEffect
        // Smyčka běží jen při ději nebo dokud hoří; celá stavba v klidu nic nepřekresluje
        var last = withFrameNanos { it }
        while (fx.busy || spec.fires[fx.stage].isNotEmpty()) {
            val now = withFrameNanos { it }
            fx.step(((now - last) / 1e9f).coerceIn(0.001f, 0.04f))
            last = now
            tick++
        }
    }

    Box(modifier.battleFxBuilding(isPlayer, wall)) {
        Canvas(Modifier.fillMaxSize().graphicsLayer {}) {
            tick                                                // překreslit při každém kroku
            shadow?.tick = tick
            fx.w = size.width; fx.h = size.height
            fx.side = size.width * spec.side
            withTransform({ if (!isPlayer) scale(-1f, 1f, center) }) { drawBuilding(fx, scaffold) }
        }
        if (!still && spec.lights.any { it.isNotEmpty() }) CandleLights(fx, isPlayer) { tick }
        if (!still && !wall) CastleTorches(fx, isPlayer, buildingRes) { tick }
        val anchors = if (bannerRes == null) null else CASTLE_BANNERS[buildingRes]
        if (anchors != null) CastleBanners(fx, isPlayer, anchors, bannerRes!!) { tick }
    }
}

/** Světla v oknech: mihotají se jako svíčky. Vlastní vrstva, stavba se kvůli nim nepřekresluje. */
@Composable
private fun CandleLights(fx: CastleFx, isPlayer: Boolean, tick: () -> Long) {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(fx) {
        val start = withFrameNanos { it }
        var shown = 0L
        while (true) withFrameNanos { now -> if (now - shown > 40_000_000L) { shown = now; t = (now - start) / 1e9f } }   // 25× za sekundu stačí
    }
    Canvas(Modifier.fillMaxSize().graphicsLayer {}) {
        tick()
        val lights = fx.spec.lights.getOrNull(fx.stage) ?: return@Canvas
        if (fx.side <= 0f || lights.isEmpty()) return@Canvas
        val fade = if (fx.tr >= 1f) 1f else (fx.tr * 3f - 2f).coerceIn(0f, 1f)
        withTransform({ if (!isPlayer) scale(-1f, 1f, center) }) {
            lights.forEachIndexed { i, (u, v, r0) ->
                val f = 0.5f + 0.24f * sin(t * 6.1f + i * 2.3f) + 0.16f * sin(t * 14.7f + i * 5.1f) + 0.10f * sin(t * 27f + i * 1.7f)
                val r = r0 * fx.side * fx.vis * (2.1f + 0.5f * f)
                val x = fx.px(u); val y = fx.py(v)
                drawImage(
                    castleDot, dstOffset = IntOffset((x - r).roundToInt(), (y - r).roundToInt()), dstSize = IntSize((2 * r).roundToInt(), (2 * r).roundToInt()),
                    alpha = (0.12f + 0.42f * f).coerceIn(0f, 0.6f) * fade, colorFilter = TINT_LIGHT, blendMode = BlendMode.Plus
                )
            }
        }
    }
}

private fun DrawScope.drawBuilding(fx: CastleFx, scaffold: ImageBitmap?) {
    val images = fx.art.images
    val s = fx.side * fx.vis
    val off = IntOffset(fx.px(0f).roundToInt(), fx.py(0f).roundToInt())
    val dst = IntSize(s.roundToInt(), s.roundToInt())
    val area = Rect(off.x.toFloat(), off.y.toFloat(), off.x + dst.width.toFloat(), off.y + dst.height.toFloat())
    val canvas = drawContext.canvas
    fun whole(k: Int, alpha: Float = 1f, filter: ColorFilter? = null, blend: BlendMode = BlendMode.SrcOver) =
        drawImage(images[k], dstOffset = off, dstSize = dst, alpha = alpha, colorFilter = filter, blendMode = blend, filterQuality = FilterQuality.Medium)
    fun masked(k: Int, mask: ImageBitmap, keep: BlendMode, layer: BlendMode = BlendMode.SrcOver, alpha: Float = 1f, filter: ColorFilter? = null) {
        canvas.saveLayer(area, Paint().apply { blendMode = layer; this.alpha = alpha })
        whole(k, filter = filter)
        drawImage(mask, dstOffset = off, dstSize = dst, blendMode = keep, filterQuality = FilterQuality.Low)
        canvas.restore()
    }
    val t = fx.tr
    val repairing = t < 1f && fx.up
    val env = if (repairing) (t * 6f).coerceIn(0f, 1f) * ((1f - t) * 5f).coerceIn(0f, 1f) else 0f
    val ring = if (fx.kind == RepairKind.SCAFFOLD) 0f else max(env, fx.pulse * 0.6f)
    if (ring > 0.01f) drawRuneRing(fx, ring, back = true)
    if (repairing && fx.kind == RepairKind.SCAFFOLD && scaffold != null) drawScaffold(fx, scaffold, front = false)
    when {
        t >= 1f -> whole(fx.stage)
        fx.up -> {
            canvas.saveLayer(area, Paint())
            masked(fx.prev, fx.front, BlendMode.DstOut)
            masked(fx.stage, fx.front, BlendMode.DstIn, BlendMode.Plus)
            canvas.restore()
            drawRepairStones(fx)
            if (fx.kind == RepairKind.MAGIC) {
                masked(fx.stage, fx.glow, BlendMode.DstIn, BlendMode.Plus, 0.75f, if (fx.side0 == TealLight) TEAL_FILTER else CRIMSON_FILTER)
            } else if (fx.kind == RepairKind.RUNES) {
                masked(fx.stage, fx.glow, BlendMode.DstIn, BlendMode.Plus, 1f, HOT_FILTER)
                masked(fx.stage, fx.glow, BlendMode.DstIn, BlendMode.Plus, 0.45f, HOT_FILTER)
            }
        }
        else -> {
            whole(fx.stage)                                    // hned celý, jinak mezi odpadlými kusy prosvítalo pozadí
            masked(fx.prev, fx.front, BlendMode.DstOut)
        }
    }
    if (fx.pulse > 0.01f && fx.kind != RepairKind.SCAFFOLD) {
        val f = when { fx.kind == RepairKind.RUNES -> HOT_FILTER; fx.side0 == TealLight -> TEAL_FILTER; else -> CRIMSON_FILTER }
        whole(fx.stage, sin(fx.pulse * PI.toFloat()) * 0.2f, f, BlendMode.Plus)
    }
    if (repairing && fx.kind == RepairKind.SCAFFOLD && scaffold != null) drawScaffold(fx, scaffold, front = true)
    drawSeatFront(fx)
    if (!repairing) fx.spec.fires[fx.stage].forEach { (u, v, p) ->
        val x = fx.px(u); val y = fx.py(v)
        val fl = 0.6f + 0.25f * sin(fx.time * 9f + u * 20f) + 0.15f * sin(fx.time * 23f + v * 31f)
        val r = fx.side * 0.098f * p * (0.9f + 0.15f * fl)
        drawCircle(
            Brush.radialGradient(
                0f to Color(1f, 0.59f, 0.2f, (0.55f * fl * t).coerceIn(0f, 1f)), 0.4f to Color(0.9f, 0.31f, 0.08f, (0.25f * fl * t).coerceIn(0f, 1f)), 1f to Color.Transparent,
                center = Offset(x, y), radius = r
            ), r, Offset(x, y), blendMode = BlendMode.Plus
        )
    }
    if (fx.flash > 0.03f) {
        val c = Offset(fx.flashX, fx.flashY); val r = fx.side * 0.15f
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE1AA).copy(alpha = fx.flash * 0.9f), Color.Transparent), c, r), r, c, blendMode = BlendMode.Plus)
    }
    fx.chunks.forEach { c ->
        val a = if (c.hitAt >= 0f) (1f - (c.t - c.hitAt) / 0.8f).coerceIn(0f, 1f) else 1f
        drawStone(fx, c.stage, c.cell, c.path, c.x, c.y, c.a, c.k, a)
    }
    fx.puffs.forEach { p ->
        val k = (p.t / p.life).coerceIn(0f, 1f); val r = p.r * (1f + 1.8f * k)
        val a = (if (p.kind == DustKind.SMOKE) 0.5f else 0.62f) * sin(k * PI.toFloat()) * (1f - 0.3f * k)
        dot(p.x, p.y, r, a, when (p.kind) { DustKind.STONE -> TINT_STONE; DustKind.GOLD -> TINT_GOLD; DustKind.SMOKE -> TINT_SMOKE })
    }
    fx.motes.forEach { m ->
        val a = ((1f - m.t / m.life) * 2f).coerceIn(0f, 1f)
        drawImage(
            castleDot, dstOffset = IntOffset((m.x - m.s * 3f).roundToInt(), (m.y - m.s * 3f).roundToInt()), dstSize = IntSize((m.s * 6f).roundToInt(), (m.s * 6f).roundToInt()),
            alpha = a, colorFilter = ColorFilter.tint(m.color), blendMode = BlendMode.Plus
        )
        drawCircle(Color.White, m.s * 0.55f, Offset(m.x, m.y), alpha = a * 0.9f, blendMode = BlendMode.Plus)
    }
    fx.sparks.forEach { sp ->
        val a = ((1f - sp.t / sp.life) * 2f).coerceIn(0f, 1f)
        val o = Offset(sp.x - sp.s / 2, sp.y - sp.s / 2)
        when (sp.kind) {
            RubbleKind.STONE -> rotate(sp.a, Offset(sp.x, sp.y)) {
                drawRect(Color(0xFF4B4A44), o, Size(sp.s, sp.s * 0.8f), alpha = a)
                drawRect(Color(0xFF6D6B62), o, Size(sp.s, sp.s * 0.3f), alpha = a)
            }
            RubbleKind.EMBER -> drawRect(Color(0xFFFF9A3C), o, Size(sp.s, sp.s), alpha = a, blendMode = BlendMode.Plus)
            RubbleKind.GLINT -> drawRect(Color(0xFFFFD682), o, Size(sp.s, sp.s), alpha = a, blendMode = BlendMode.Plus)
        }
    }
    if (ring > 0.01f) drawRuneRing(fx, ring, back = false)
}

private fun DrawScope.dot(x: Float, y: Float, r: Float, alpha: Float, filter: ColorFilter) = drawImage(
    castleDot, dstOffset = IntOffset((x - r).roundToInt(), (y - r).roundToInt()), dstSize = IntSize((2 * r).roundToInt(), (2 * r).roundToInt()),
    alpha = alpha.coerceIn(0f, 1f), colorFilter = filter
)

/** Nepravidelný kus kresby stavu [stage] se středem v [x], [y]. */
private fun DrawScope.drawStone(fx: CastleFx, stage: Int, cell: Int, path: Path, x: Float, y: Float, deg: Float, k: Float, alpha: Float) {
    if (alpha <= 0.01f) return
    val c = fx.stoneImg
    val cx = (cell % GRID + 0.5f) * c; val cy = (cell / GRID + 0.5f) * c
    withTransform({
        translate(x, y); rotate(deg, Offset.Zero); scale(k, k, Offset.Zero); translate(-cx, -cy)
    }) {
        val p = Path().apply { addPath(path, Offset(cx, cy)) }
        drawPath(p, fx.art.brushes[stage], alpha)
    }
}

/** Kameny letící po oblouku ze země (magie) nebo spouštěné shora (stavění). */
private fun DrawScope.drawRepairStones(fx: CastleFx) {
    val e = fx.progress
    val k0 = fx.side * fx.vis / fx.art.images[0].width
    val z = fx.side * fx.vis / GRID
    fx.stones.forEach { st ->
        val u = (e - (st.at - st.flight)) / st.flight
        if (u <= 0f || u >= 1.04f) return@forEach
        val ex = fx.px((st.cell % GRID + 0.5f) / GRID); val ey = fx.py((st.cell / GRID + 0.5f) / GRID)
        val out = ((1.04f - u) * 8f).coerceIn(0f, 1f)
        if (fx.kind == RepairKind.MAGIC) {
            val q = ease(u.coerceIn(0f, 1f)); val bow = sin(q * PI.toFloat())
            val sx = fx.w / 2f + st.sx * fx.halfWidth * 1.05f; val sy = fx.groundY - 4f * fx.unit
            val x = sx + (ex - sx) * q + bow * st.sw * 75f * fx.unit; val y = sy + (ey - sy) * q - bow * 30f * fx.unit
            val a = (u * 5f).coerceIn(0f, 1f) * out
            drawImage(
                castleDot, dstOffset = IntOffset((x - z * 1.5f).roundToInt(), (y - z * 1.5f).roundToInt()), dstSize = IntSize((z * 3f).roundToInt(), (z * 3f).roundToInt()),
                alpha = (0.45f * bow + 0.1f) * a, colorFilter = ColorFilter.tint(fx.side0), blendMode = BlendMode.Plus
            )
            drawStone(fx, fx.stage, st.cell, st.path, x, y, (1f - q) * st.spin, k0 * (0.5f + 0.6f * q), a)
        } else {
            val v = u.coerceIn(0f, 1f)
            drawStone(fx, fx.stage, st.cell, st.path, ex + st.sw * 3f * (1f - v), ey - (1f - v * v) * 46f * fx.unit, (1f - v) * st.spin * 0.05f, k0 * 1.05f, (u * 3f).coerceIn(0f, 1f) * out)
        }
    }
}

/** Runový kruh na zemi kolem paty: zadní polovina pod stavbou, přední nad ní. */
private fun DrawScope.drawRuneRing(fx: CastleFx, alpha: Float, back: Boolean) {
    val c = Offset(fx.w / 2f, fx.groundY - 3f * fx.unit)
    val r = fx.halfWidth * 1.02f
    val col = fx.glowColor
    withTransform({ scale(1f, 0.2f, c) }) {
        clipRect(c.x - r * 1.3f, if (back) c.y - r * 1.3f else c.y, c.x + r * 1.3f, if (back) c.y else c.y + r * 1.3f) {
            drawCircle(
                Brush.radialGradient(0.2f to Color.Transparent, 0.78f to col.copy(alpha = 0.3f * alpha), 1f to Color.Transparent, center = c, radius = r * 1.14f),
                r * 1.14f, c, blendMode = BlendMode.Plus
            )
            val w1 = r * 0.02f
            drawCircle(col.copy(alpha = 0.95f * alpha), r, c, style = Stroke(w1 * 1.2f), blendMode = BlendMode.Plus)
            drawCircle(col.copy(alpha = 0.8f * alpha), r * 0.835f, c, style = Stroke(w1 * 0.7f), blendMode = BlendMode.Plus)
            for (k in 0 until 20) rotate(k * 18f + fx.time * 28f, c) {
                fun ln(x0: Float, y0: Float, x1: Float, y1: Float) =
                    drawLine(col.copy(alpha = 0.95f * alpha), Offset(c.x + r * x0, c.y + r * y0), Offset(c.x + r * x1, c.y + r * y1), w1 * 1.4f, blendMode = BlendMode.Plus)
                when (k % 4) {
                    0 -> ln(0.87f, -0.03f, 0.96f, 0.03f)
                    1 -> { ln(0.87f, -0.03f, 0.96f, -0.03f); ln(0.96f, -0.03f, 0.9f, 0.04f) }
                    2 -> { ln(0.87f, -0.03f, 0.96f, 0.04f); ln(0.96f, -0.03f, 0.87f, 0.04f) }
                    else -> { ln(0.87f, -0.03f, 0.96f, -0.03f); ln(0.96f, -0.03f, 0.96f, 0.04f) }
                }
            }
        }
    }
}

/** Lešení kolem místa, kde se právě staví: nahoře roste, pod ním se rozebírá. */
private fun DrawScope.drawScaffold(fx: CastleFx, img: ImageBitmap, front: Boolean) {
    val h = fx.spec.heightV * fx.side * fx.vis * 1.04f
    val w = max(h * img.width / img.height, fx.halfWidth * 1.5f)
    val x = fx.w / 2f - w / 2f + (if (front) -6f else 14f) * fx.unit
    val bottom = fx.groundY + (if (front) 6f else -10f) * fx.unit
    val lv = fx.progress.coerceIn(0f, 1f)
    val alpha = ((1f - fx.tr) / 0.1f).coerceIn(0f, 1f) * (fx.tr / 0.08f).coerceIn(0f, 1f) * if (front) 1f else 0.6f
    val area = Rect(x, bottom - h, x + w, bottom)
    val canvas = drawContext.canvas
    canvas.saveLayer(area, Paint().apply { this.alpha = alpha })
    drawImage(img, dstOffset = IntOffset(x.roundToInt(), (bottom - h).roundToInt()), dstSize = IntSize(w.roundToInt(), h.roundToInt()), filterQuality = FilterQuality.Medium)
    val top = (lv * 0.8f + 0.22f).coerceAtMost(1f); val lo = (lv * 0.8f - 0.26f).coerceAtLeast(0f); val hi = (lv * 0.8f - 0.08f).coerceAtLeast(lo)
    val base = if (lo > 0f) Color.Transparent else Color.Black
    val tip  = if (top >= 1f) Color.Black else Color.Transparent
    drawRect(
        Brush.verticalGradient(
            0f to tip, (1f - top) to tip, (1f - top + 0.03f).coerceAtMost(1f) to Color.Black,
            (1f - hi).coerceAtLeast((1f - top + 0.03f).coerceAtMost(1f)) to Color.Black, (1f - lo).coerceAtLeast(1f - hi) to base, 1f to base,
            startY = bottom - h, endY = bottom
        ),
        Offset(x, bottom - h), Size(w, h), blendMode = BlendMode.DstIn
    )
    canvas.restore()
}
