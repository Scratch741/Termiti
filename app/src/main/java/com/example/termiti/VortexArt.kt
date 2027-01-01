package com.example.termiti

import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// ============================================================
// VortexArt.kt – živý vír na dlaždici Super náhodný
//
// Obrázek se neotáčí jako talíř: dva namalované víry (tools/mod_vir.py) se natahují po síti bodů, střed se točí
// rychleji než kraj a hmota se pomalu stahuje dovnitř. Než se malba moc zkroutí, prolne se do druhé, takže to
// nemá konec ani šev. Blesky a jiskry se kreslí živě a blesk na okamžik osvítí celou scénu.
// ============================================================

private const val MESH = 36
private const val TURN = 7.5f      // stupňů za sekundu na kraji víru (celá otáčka 48 s)
private const val INNER = 20f      // o kolik stupňů za sekundu je střed rychlejší
private const val CYCLE = 7f       // za kolik sekund se malby vystřídají
private val BOLT_EVERY = floatArrayOf(2.6f, 4.3f)
private const val BOLT_LIFE = 0.5f

/** O kolik rychleji se točí místo ve vzdálenosti [r] od středu (1 = kraj). */
private fun inner(r: Float) = INNER / (1f + (r / 0.38f) * (r / 0.38f))

/** Jeden blesk v jednotkách víru: [lines] = hlavní čára a větve, [mid] = odkud svítí. */
private class Bolt(val lines: List<List<Offset>>, val mid: Offset)

private fun jag(a: List<Offset>, amount: Float, rnd: Random): List<Offset> = a.mapIndexed { i, p ->
    if (i == 0 || i == a.lastIndex) p else Offset(p.x + (rnd.nextFloat() - .5f) * amount, p.y + (rnd.nextFloat() - .5f) * amount)
}

/** Blesk se stáčí s ramenem víru: od okraje dovnitř proti směru hodin, z něj vybíhají krátké větve. */
private fun bolt(seed: Int): Bolt {
    val rnd = Random(seed * 7919 + 13)
    val a0 = rnd.nextFloat() * 2f * PI.toFloat(); val sweep = .5f + rnd.nextFloat() * 1.1f
    val from = .80f + .14f * rnd.nextFloat(); val to = .22f + .16f * rnd.nextFloat()
    fun at(u: Float): Offset { val a = a0 - sweep * u; val r = from + (to - from) * u; return Offset(cos(a) * r, sin(a) * r) }
    val main = jag(List(20) { at(it / 19f) }, .085f, rnd)
    val lines = mutableListOf(main)
    repeat(2 + rnd.nextInt(3)) {
        val i = 2 + rnd.nextInt(13); val d = main[i + 1] - main[i]; val l = hypot(d.x, d.y).coerceAtLeast(.001f)
        val turn = (.5f + .6f * rnd.nextFloat()) * if (rnd.nextBoolean()) 1f else -1f
        val dx = (d.x * cos(turn) - d.y * sin(turn)) / l; val dy = (d.x * sin(turn) + d.y * cos(turn)) / l
        val len = .14f + .2f * rnd.nextFloat()
        lines += jag(List(7) { k -> main[i] + Offset(dx, dy) * (len * k / 6f) }, .05f, rnd)
    }
    return Bolt(lines, at(.4f))
}

/** Čára, která se ke konci ztenčuje do špičky. */
private fun DrawScope.streak(p: List<Offset>, c: Offset, r: Float, width: Float, color: Color, alpha: Float) {
    val left = ArrayList<Offset>(p.size); val right = ArrayList<Offset>(p.size)
    for (i in p.indices) {
        val d = p[minOf(i + 1, p.lastIndex)] - p[max(i - 1, 0)]; val l = hypot(d.x, d.y).coerceAtLeast(.0001f)
        val u = i / p.lastIndex.toFloat(); val w = width * .5f * minOf(1f, .3f + u * 6f) * (1f - .85f * u)
        val q = c + p[i] * r; val n = Offset(-d.y / l, d.x / l) * w
        left += q + n; right += q - n
    }
    val path = Path().apply {
        moveTo(left[0].x, left[0].y); left.forEach { lineTo(it.x, it.y) }; right.asReversed().forEach { lineTo(it.x, it.y) }; close()
    }
    drawPath(path, color, alpha = alpha.coerceIn(0f, 1f), blendMode = BlendMode.Plus)
}

/** Síla blesku v čase [q] (0–1): úder, pohasnutí, druhý záblesk a doznění. */
private fun flash(q: Float) = when {
    q < .08f -> q / .08f
    q < .22f -> 1f - .7f * (q - .08f) / .14f
    q < .32f -> .3f + .6f * (q - .22f) / .10f
    else -> .9f * (1f - (q - .32f) / .68f).let { it * it }
}

/** [cx], [cy] = střed víru v podílu plochy, [rad] = poloměr v podílu její kratší strany. */
@Composable
internal fun VortexArt(modifier: Modifier, decode: Dp, @DrawableRes sceneRes: Int = R.drawable.mod_vir_scena, cx: Float = .5f, cy: Float = .335f, rad: Float = .53f) {
    val scene = rememberCardBitmap(sceneRes, decode, decode)
    val a = rememberCardBitmap(R.drawable.mod_vir_a, decode, decode)
    val b = rememberCardBitmap(R.drawable.mod_vir_b, decode, decode)
    val move = !GameSettings.reduceMotion
    val time = remember { mutableFloatStateOf(0f) }
    if (move) LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { time.floatValue = (it - start) / 1_000_000 * .001f }
    }
    val verts = remember { FloatArray((MESH + 1) * (MESH + 1) * 2) }
    val paint = remember { Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD) } }
    val bolts = remember { arrayOfNulls<Pair<Int, Bolt>>(BOLT_EVERY.size) }
    Spacer(modifier.clipToBounds().drawBehind {
        if (scene == null || a == null || b == null) return@drawBehind
        val t = time.floatValue
        val k = max(size.width / scene.width, size.height / scene.height)
        val dst = IntSize((scene.width * k).roundToInt(), (scene.height * k).roundToInt())
        val at = IntOffset(((size.width - dst.width) / 2f).roundToInt(), 0)
        drawImage(scene, dstOffset = at, dstSize = dst, filterQuality = FilterQuality.Medium)

        // Blesky, které právě šlehají: [0–1] síla a tvar
        val live = ArrayList<Pair<Bolt, Float>>(2)
        if (move) BOLT_EVERY.forEachIndexed { s, every ->
            val n = (t / every).toInt(); val seed = n * 2 + s
            val q = (t - n * every - Random(seed).nextFloat() * (every - BOLT_LIFE)) / BOLT_LIFE
            if (q in 0f..1f) {
                val shape = bolts[s]?.takeIf { it.first == seed } ?: (seed to bolt(seed)).also { bolts[s] = it }
                live += shape.second to flash(q)
            }
        }
        val light = live.maxOfOrNull { it.second } ?: 0f
        if (light > 0f) drawImage(scene, dstOffset = at, dstSize = dst, alpha = light * .8f, blendMode = BlendMode.Plus, filterQuality = FilterQuality.Low)

        val c = Offset(size.width * cx, size.height * cy); val r = size.minDimension * rad
        drawCircle(Brush.radialGradient(listOf(Color(0x66305CD0), Color(0x2A3A2A90), Color.Transparent), c, r * 1.35f), r * 1.35f, c, alpha = .8f + .2f * sin(t * .6f))

        val canvas = drawContext.canvas.nativeCanvas
        val layer = canvas.saveLayer(0f, 0f, size.width, size.height, null)
        for (i in 0..1) {
            val x = t / CYCLE + i * .5f; val n = x.toInt(); val p = if (move) x - n else .5f * (1 - i)
            val w = sin(p * PI.toFloat()).let { it * it }
            if (w < .004f) continue
            // Každé kolo začíná jinak natočené – vymění se, zrovna když není vidět
            val turn = t * TURN + n * 137.5f
            val zoom = 1.06f - .12f * p
            var o = 0
            for (my in 0..MESH) for (mx in 0..MESH) {
                val ux = mx * 2f / MESH - 1f; val uy = my * 2f / MESH - 1f
                val g = -(turn + inner(hypot(ux, uy)) * (p - .5f) * CYCLE) * PI.toFloat() / 180f
                val cs = cos(g); val sn = sin(g)
                verts[o++] = c.x + (ux * cs - uy * sn) * r * zoom
                verts[o++] = c.y + (ux * sn + uy * cs) * r * zoom
            }
            paint.alpha = (w * 255).roundToInt()
            canvas.drawBitmapMesh((if (i == 0) a else b).asAndroidBitmap(), MESH, MESH, verts, 0, null, 0, paint)
        }
        canvas.restoreToCount(layer)
        if (!move) return@drawBehind

        val u = r / 106f
        // Jiskry, které vír stahuje do středu
        for (i in 0 until 22) {
            val z = t / (9f + 5f * Random(i).nextFloat()) + i * .618f; val n = z.toInt(); val q = z - n
            val rnd = Random(i * 31 + n); val rr = .95f - .80f * q * q.coerceAtLeast(.3f)
            val g = rnd.nextFloat() * 6.283f - (TURN * 1.4f + inner(rr)) * q * 11f * PI.toFloat() / 180f
            val pos = c + Offset(cos(g), sin(g)) * (rr * r); val e = sin(q * PI.toFloat())
            val col = if (i % 3 == 0) Color(0xFFFFC46A) else Color(0xFF8FB8FF)
            drawCircle(col, 2.2f * u, pos, alpha = .16f * e, blendMode = BlendMode.Plus)
            drawCircle(col, .6f * u, pos, alpha = .9f * e, blendMode = BlendMode.Plus)
        }
        for ((shape, f) in live) {
            val m = c + shape.mid * r
            drawCircle(Brush.radialGradient(listOf(Color(0xFF6E8CFF), Color.Transparent), m, r * .75f), r * .75f, m, alpha = .34f * f, blendMode = BlendMode.Plus)
            shape.lines.forEachIndexed { i, line ->
                val s = if (i == 0) 1f else .55f
                streak(line, c, r, 9f * u * s, Color(0xFF3D5BFF), .20f * f)
                streak(line, c, r, 4.2f * u * s, Color(0xFF6F8DFF), .42f * f)
                streak(line, c, r, 1.5f * u * s, Color(0xFFEFF4FF), f)
            }
        }
    })
}
