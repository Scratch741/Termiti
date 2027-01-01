package com.example.termiti

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// ─── Oživení mapy světa ───────────────────────────────────────────────────────
// Nejdřív se pohne sama malba (MapMotion.kt), přes ni jdou kreslené věci: kouř, vlnky, světla, lopatky mlýnů, ptáci.
// Co je kde, stojí v assets/mapa_fx.json (souřadnice v pixelech malby 5840×800).

/** Šířka malby, ve které jsou zapsané souřadnice efektů. */
private const val MAP_UNIT = 5840f
private const val TURN = (2 * PI).toFloat()

/** Obrázky, ze kterých se skládají pohyblivé věci. Ptáci mají 32 fází mávnutí ve 4 řadách (tools/ptaci_faze.py), dým 4 různé chomáče. */
private class MapSprites(val sails: ImageBitmap, val smoke: ImageBitmap, val crest: ImageBitmap, val gull: ImageBitmap, val raven: ImageBitmap)

/** Vrstva velká jako displej, jede s posunem mapy a kreslí jen to, co je vidět. [art] = díly malby, [seam] = o kolik se díly překrývají,
 * [between] = co patří nad pohyb malby a pod kreslené věci (světlo cesty – pohyb by ho jinak po kusech zakryl). */
@Composable
internal fun MapLife(art: List<ImageBitmap?>, mapW: Dp, mapH: Dp, shift: Dp, view: Dp, seam: Dp, live: Boolean, scroll: () -> Int, between: @Composable () -> Unit) {
    val context = LocalContext.current
    val all = remember { loadMapFx(context.applicationContext) }
    // Android 9 a starší neumí malbu po trojúhelnících kreslit grafickým čipem, tam zůstanou jen kreslené věci
    val motion = remember { if (Build.VERSION.SDK_INT >= 29) loadMotion(context.applicationContext) else emptyList() }
    val paints = remember(art) { art.mapIndexed { i, b -> b?.let { tilePaint(it, i, art.size) } } }
    val sprites = MapSprites(forgedBitmap(R.drawable.mapa_lopatky), forgedBitmap(R.drawable.mapa_dym), forgedBitmap(R.drawable.mapa_vlnka), forgedBitmap(R.drawable.mapa_racek), forgedBitmap(R.drawable.mapa_havran))
    val slow = remember { isLowEndDevice(context) }
    val time = remember { mutableFloatStateOf(0f) }
    if (live) LaunchedEffect(Unit) {
        val start = withFrameNanos { it }; var last = -1L
        // Slabé zařízení překresluje 20× za sekundu
        while (true) withFrameNanos { val d = it - start; val k = d / 50_000_000L; if (!slow || k != last) { last = k; time.floatValue = d / 1_000_000_000f } }
    }
    val onScreen = Modifier.absoluteOffset { IntOffset(scroll(), 0) }.requiredSize(minOf(view, mapW), mapH + shift * 2).graphicsLayer { clip = true }
    if (live && Build.VERSION.SDK_INT >= 29) Canvas(onScreen) {
        val w = mapW.toPx(); val k = w / MAP_UNIT; val left = -scroll().toFloat(); val top = shift.toPx()
        val from = -left / k; val to = from + size.width / k
        val t = time.floatValue
        drawIntoCanvas { c ->
            val canvas = c.nativeCanvas; val tileW = w / art.size
            for (m in motion) {
                val paint = paints[m.tile]
                if (paint == null || m.to < from || m.from > to) continue
                // Stejné umístění, jaké má pod vrstvou nehybný díl: o [seam] širší a svisle na střed
                val s = k * (tileW + if (m.tile < art.lastIndex) seam.toPx() else 0f) / tileW
                canvas.save()
                canvas.translate(left + tileW * m.tile, size.height / 2); canvas.scale(s, s); canvas.translate(-m.tile * MAP_UNIT / art.size, -400f)
                m.draw(canvas, paint, t)
                canvas.restore()
            }
        }
    }
    between()
    Canvas(onScreen) {
        val w = mapW.toPx(); val k = w / MAP_UNIT; val left = -scroll().toFloat(); val top = shift.toPx()
        val from = -left / k; val to = from + size.width / k
        val t = time.floatValue
        val scope = AmbienceScope(this, sprites.sails, t, slow, Rect(left, top, left + w, top + mapH.toPx()), MAP_UNIT)
        withTransform({ translate(left, top); scale(k, k, Offset.Zero) }) {
            for (e in all) {
                if (e.reach.endInclusive < from || e.reach.start > to) continue
                // Při omezených animacích zůstanou jen lopatky mlýnů, bez nich by mlýn nebyl celý
                if (e.kind == "mill") sprite(sprites.sails, 0, 1, e.n[0], e.n[1], e.n[2] * 2, t * 360f / e.n[3] + 45f, 1f)
                else if (live) mapThing(e, sprites, t, from, to)
            }
        }
        if (live) for (e in all) if (e.kind !in MAP_KINDS && e.reach.endInclusive >= from && e.reach.start <= to) scope.battlefieldFx(e)
        if (live) withTransform({ translate(left, top); scale(k, k, Offset.Zero) }) {
            for (e in all) if (e.kind == "flock" && e.reach.endInclusive >= from && e.reach.start <= to) flock(e, sprites, t)
        }
    }
}

/** Druhy, které kreslí mapa sama; ostatní jsou společné s bojišti. */
internal val MAP_KINDS = setOf("mill", "plume", "gas", "crest", "sky", "flock")

/** [cell]. políčko z mřížky s [cells] políčky v řadě a [rows] řadami, střed v [x], [y], šířka [size]. Posun po zlomcích pixelu, ať se drobné věci netřesou. */
private fun DrawScope.sprite(img: ImageBitmap, cell: Int, cells: Int, x: Float, y: Float, size: Float, angle: Float, alpha: Float, tint: ColorFilter? = null, sx: Float = 1f, sy: Float = 1f, rows: Int = 1) {
    if (alpha <= .01f) return
    val cw = img.width / cells; val ch = img.height / rows; val s = size / cw
    withTransform({ translate(x, y); rotate(angle, Offset.Zero); scale(s * sx, s * sy, Offset.Zero) }) {
        drawImage(img, IntOffset(cell % cells * cw, cell / cells * ch), IntSize(cw, ch), IntOffset(-cw / 2, -ch / 2), IntSize(cw, ch), alpha.coerceAtMost(1f), colorFilter = tint, filterQuality = FilterQuality.Medium)
    }
}

private fun frac(x: Float) = x - kotlin.math.floor(x)

private fun DrawScope.mapThing(e: BgFx, s: MapSprites, t: Float, from: Float, to: Float) {
    val n = e.n; val ph = e.phase
    when (e.kind) {
        // Kouř: [x, y, výška, šířka nahoře, odnos větrem, síla, vteřin]
        "plume" -> for (i in 0 until 7) {
            val p = frac(t / n[6] + ph + i / 7f)
            val x = n[0] + n[4] * p * p + sin(t * .7f + ph + p * 5f) * n[3] * .22f * p; val y = n[1] - n[2] * p * (1.35f - .35f * p)
            sprite(s.smoke, (i + (ph * 7).toInt()) % 4, 4, x, y, n[3] * (.28f + 1.1f * p), i * 97f + t * (if (i % 2 == 0) 9f else -7f), n[5] * minOf(p / .12f, 1f) * (1f - p), e.tint)
        }
        // Chomáče plynu: místa [x, y, velikost], číslo = síla
        "gas" -> e.pts.forEachIndexed { i, q ->
            if (q[0] in from - 120f..to + 120f) for (j in 0 until 2) {
                val p = frac(t / (7.5f + i % 3) + j * .5f + i * .29f)
                sprite(s.smoke, (i + j) % 4, 4, q[0] + (p - .4f) * q[2] * 1.1f, q[1] - (p - .3f) * q[2] * .55f, q[2] * (1.3f + .7f * p), i * 83f + t * (if (i % 2 == 0) 5f else -4f), n[0] * sin(p * PI.toFloat()), e.tint, sy = .72f)
            }
        }
        // Hřebínky vln: místa [x, y, velikost]
        "crest" -> e.pts.forEachIndexed { i, q ->
            if (q[0] in from - 30f..to + 30f) {
                val p = frac(t / (4.2f + (i * .61f) % 2.2f) + i * .377f); val a = sin(p * PI.toFloat())
                sprite(s.crest, 0, 1, q[0] + (p - .5f) * 9f, q[1] + (p - .5f) * 11f, q[2] * (.7f + .45f * p), sin(i * 1.7f) * 7f, .5f * a * a, e.tint, sy = .7f + .5f * a)
            }
        }
        // Mrak pluje po obloze: [začátek, y, šířka, rychlost, síla]
        "sky" -> {
            val x = (n[0] + t * n[3]) % 6700f - 430f
            if (x in from - n[2]..to + n[2]) for (i in 0 until 5) {
                val o = (i - 2) * n[2] * .19f
                sprite(s.smoke, (i + (ph * 5).toInt()) % 4, 4, x + o, n[1] - n[2] * .035f * cos(o * .02f + ph) * (i % 2), n[2] * (.52f - .07f * abs(i - 2)), (i % 2) * 180f, n[4], e.tint, sy = .34f)
            }
        }
    }
}

/** Hejno krouží: [střed x, y, poloměry, počet, 0 rackové / 1 havrani, velikost]. Chvíli mávají, chvíli plachtí. */
private fun DrawScope.flock(e: BgFx, s: MapSprites, t: Float) {
    val n = e.n
    repeat(n[4].toInt()) { i ->
        val r = .62f + .38f * frac(i * .618f); val speed = (.16f + .05f * frac(i * .37f)) * if (i % 3 == 1) -1f else 1f
        fun at(u: Float): Offset {
            val a = u * speed + i * 2.4f + e.phase
            return Offset(n[0] + cos(a) * n[2] * r + sin(u * .23f + i) * 16f, n[1] + sin(a) * n[3] * r + sin(u * .41f + i * 1.9f) * 7f)
        }
        val p = at(t); val v = (at(t + .1f) - p) * 10f
        // V zatáčce se pták natočí k nám nebo od nás, proto se zúží, místo aby se překlopil
        val turn = (v.x / 7f).coerceIn(-1f, 1f); val sx = (if (turn < 0f) -1f else 1f) * (.42f + .58f * abs(turn))
        val beat = frac(t / (5.5f + i % 4) + i * .31f)
        val frame = if (beat < .55f) ((t * 42f + i * 12) % 32f).toInt() else 8
        val near = .82f + .3f * ((p.y - n[1]) / n[3] * .5f + .5f)                    // níž na mapě = blíž
        sprite(if (n[5] < .5f) s.gull else s.raven, frame, 8, p.x, p.y, n[6] * near, (v.y / (abs(v.x) + 6f) * 26f).coerceIn(-24f, 24f) * (if (turn < 0f) -1f else 1f), .96f, sx = sx, rows = 4)
    }
}
