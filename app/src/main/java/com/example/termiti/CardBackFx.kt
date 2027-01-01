package com.example.termiti

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.*

// ============================================================
// CardBackFx.kt – živé ruby karet (profil, balíčky a ruka soupeře v Aréně)
//
// Rub stojí, hýbe se jen jeho motiv: dračí oko se rozhlíží a mrká, runový kruh se otáčí, havran mává křídly.
// Přisvícení (rub_*_zar) dělá tools/cardback_fx.py. Všechny souřadnice jsou v obrázku 512 × 832.
// ============================================================

private const val BW = 512f
private const val BH = 832f

private enum class Warp { EYE, WINGS, TENTACLES, FLAME, WATER }
/** Část motivu, která se ohýbá na síti; okraje obdélníku stojí, takže navazuje na zbytek rubu. */
private class WarpZone(val kind: Warp, val x0: Float, val y0: Float, val x1: Float, val y1: Float)
/** Otáčející se mezikruží [r0]–[r1]; [turn] = s na otáčku, nebo výkyv [swing]° jako střelka kompasu. */
private class Spin(val r1: Float, val r0: Float = 0f, val turn: Float = 0f, val swing: Float = 0f, val cy: Float = 415f)
/** Jiskry stoupající (záporný [rise] = okvětní lístky padají) z pruhu x0–x1 od výšky [y]. */
private class Sparks(val n: Int, val x0: Float, val x1: Float, val y: Float, val rise: Float, val hot: Color, val cold: Color, val petals: Boolean = false)
/** Světlušky a hvězdy: každá pohasíná a rozsvěcí se jindy. */
private class Dots(val color: Color, val r: Float, vararg val at: Float)

private class BackFx(
    val glow: Int? = null, val lo: Float = 0f, val hi: Float = .7f, val period: Float = 4.4f, val flicker: Boolean = false,
    val flash: Int? = null, val warp: WarpZone? = null, val spin: Spin? = null, val sparks: Sparks? = null, val dots: Dots? = null,
    val sand: Boolean = false
)

private val Fire1 = Color(0xFFFFD890); private val Fire2 = Color(0xFFFF5A1A)

private val BACK_FX: Map<Int, BackFx> = mapOf(
    R.drawable.card_back_draci_oko to BackFx(R.drawable.rub_draci_oko_zar, hi = .28f, period = 5f, warp = WarpZone(Warp.EYE, 158f, 319f, 354f, 515f)),
    R.drawable.card_back_baziny to BackFx(R.drawable.rub_baziny_zar, hi = .55f, period = 5f,
        dots = Dots(Color(0xFFF2FF8A), 15f, 203f, 238f, 342f, 240f, 430f, 295f, 108f, 330f, 462f, 360f, 118f, 512f, 452f, 497f, 175f, 565f, 324f, 565f)),
    R.drawable.card_back_citadela to BackFx(R.drawable.rub_citadela_zar, hi = .75f, dots = Dots(Color(0xFFE6D2FF), 13f, 238f, 318f, 285f, 400f, 236f, 470f)),
    R.drawable.card_back_drak to BackFx(R.drawable.rub_drak_zar, hi = .7f, flicker = true, warp = WarpZone(Warp.FLAME, 190f, 165f, 322f, 335f), sparks = Sparks(7, 215f, 300f, 300f, 230f, Fire1, Fire2)),
    R.drawable.card_back_fenix to BackFx(R.drawable.rub_fenix_zar, hi = .5f, flicker = true, warp = WarpZone(Warp.FLAME, 75f, 180f, 437f, 660f), sparks = Sparks(12, 110f, 400f, 560f, 400f, Fire1, Fire2)),
    R.drawable.card_back_frame to BackFx(R.drawable.rub_frame_zar, lo = .1f, hi = .9f, spin = Spin(101f, turn = 36f, cy = 409f)),
    R.drawable.card_back_frame_2 to BackFx(spin = Spin(166f, swing = 11f, cy = 412f), dots = Dots(Color(0xFFFFE9B0), 15f, 256f, 412f, 163f, 319f, 349f, 319f, 163f, 505f, 349f, 505f)),
    R.drawable.card_back_frame_3 to BackFx(R.drawable.rub_frame_3_zar, hi = .95f),
    R.drawable.card_back_frame_4 to BackFx(R.drawable.rub_frame_4_zar, hi = .8f, flash = R.drawable.rub_frame_4_blesk),
    R.drawable.card_back_frame_5 to BackFx(R.drawable.rub_frame_5_zar, hi = .7f, spin = Spin(156f, 124f, turn = 40f)),
    R.drawable.card_back_frame_6 to BackFx(R.drawable.rub_frame_6_zar, hi = .75f, dots = Dots(Color(0xFFD8F6FF), 13f, 246f, 355f, 272f, 440f)),
    R.drawable.card_back_frame_7 to BackFx(R.drawable.rub_frame_7_zar, hi = .9f, sparks = Sparks(6, 170f, 342f, 480f, 250f, Color(0xFFE6FFC0), Color(0xFF5FB03A))),
    R.drawable.card_back_frame_8 to BackFx(dots = Dots(Color(0xFFFFFFFF), 17f, 228f, 330f, 285f, 380f, 222f, 440f, 256f, 520f)),
    R.drawable.card_back_gehenna to BackFx(R.drawable.rub_gehenna_zar, hi = .8f, sparks = Sparks(8, 110f, 402f, 620f, 420f, Color(0xFFFFC0D8), Color(0xFFE02868))),
    R.drawable.card_back_goblin to BackFx(R.drawable.rub_goblin_zar, hi = .6f, period = 5f),
    R.drawable.card_back_had to BackFx(R.drawable.rub_had_zar, hi = .9f),
    R.drawable.card_back_havran to BackFx(R.drawable.rub_havran_zar, hi = .22f, period = 6f, warp = WarpZone(Warp.WINGS, 66f, 290f, 446f, 545f)),
    R.drawable.card_back_hodiny to BackFx(R.drawable.rub_hodiny_zar, hi = .5f, sand = true),
    R.drawable.card_back_kosti to BackFx(R.drawable.rub_kosti_zar, hi = .95f, period = 5f),
    R.drawable.card_back_kraken to BackFx(R.drawable.rub_kraken_zar, hi = .35f, warp = WarpZone(Warp.TENTACLES, 136f, 225f, 376f, 605f)),
    R.drawable.card_back_krystal to BackFx(R.drawable.rub_krystal_zar, hi = .4f, dots = Dots(Color(0xFFFFFFFF), 15f, 250f, 300f, 205f, 440f, 318f, 420f, 262f, 390f)),
    R.drawable.card_back_mag to BackFx(R.drawable.rub_mag_zar, hi = .85f, flicker = true, sparks = Sparks(9, 80f, 432f, 700f, 520f, Fire1, Fire2)),
    R.drawable.card_back_maska to BackFx(R.drawable.rub_maska_zar, lo = -.8f, hi = .95f, period = 7f),
    R.drawable.card_back_mesic to BackFx(R.drawable.rub_mesic_zar, hi = .22f, period = 6f, warp = WarpZone(Warp.WATER, 45f, 545f, 467f, 740f),
        dots = Dots(Color(0xFFE8F2FF), 15f, 320f, 148f, 132f, 240f, 342f, 322f, 312f, 262f, 385f, 335f)),
    R.drawable.card_back_ruze to BackFx(R.drawable.rub_ruze_zar, hi = .4f, period = 5.5f, sparks = Sparks(5, 110f, 402f, 150f, -560f, Color(0xFFE0476A), Color(0xFF8E1F3C), petals = true)),
    R.drawable.card_back_sever to BackFx(R.drawable.rub_sever_zar, hi = .95f),
    R.drawable.card_back_slunce to BackFx(R.drawable.rub_slunce_zar, hi = .5f, period = 5f),
    R.drawable.card_back_strom to BackFx(R.drawable.rub_strom_zar, hi = .5f, period = 5f, sparks = Sparks(9, 130f, 382f, 480f, 330f, Color(0xFFF4FFC8), Color(0xFF9BE05A))),
    R.drawable.card_back_trpaslik to BackFx(R.drawable.rub_trpaslik_zar, hi = .8f),
    R.drawable.card_back_duch to BackFx(R.drawable.rub_duch_zar, hi = .45f, flicker = true, warp = WarpZone(Warp.FLAME, 170f, 90f, 345f, 450f)),
    R.drawable.card_back_brana to BackFx(R.drawable.rub_brana_zar, hi = .5f, period = 5f, warp = WarpZone(Warp.WATER, 186f, 206f, 322f, 541f)),
    R.drawable.card_back_drak_vejce to BackFx(R.drawable.rub_drak_vejce_zar, hi = .55f, period = 5f),
    R.drawable.card_back_lucerna to BackFx(R.drawable.rub_lucerna_zar, hi = .6f, flicker = true, warp = WarpZone(Warp.FLAME, 228f, 345f, 290f, 452f)),
    R.drawable.card_back_mura to BackFx(R.drawable.rub_mura_zar, hi = .5f, period = 5f, warp = WarpZone(Warp.WINGS, 36f, 290f, 470f, 550f)),
    // Za výzvy: srdce tluče, pečeť a měsíc doutnají, lebce se rozsvěcí oči, kostky hoří
    R.drawable.card_back_srdce to BackFx(R.drawable.rub_srdce_zar, hi = .95f, period = 1.5f),
    R.drawable.card_back_pecet to BackFx(R.drawable.rub_pecet_zar, hi = .8f, period = 3.6f, sparks = Sparks(6, 170f, 342f, 480f, 320f, Color(0xFFFFB090), Color(0xFFD01818))),
    R.drawable.card_back_koruna to BackFx(R.drawable.rub_koruna_zar, lo = -.5f, hi = .95f, period = 5.5f),
    R.drawable.card_back_kosa to BackFx(R.drawable.rub_kosa_zar, hi = .6f, period = 5f, sparks = Sparks(5, 120f, 392f, 560f, 300f, Color(0xFFFF9070), Color(0xFFA01818))),
    R.drawable.card_back_kostky to BackFx(R.drawable.rub_kostky_zar, hi = .75f, flicker = true, sparks = Sparks(12, 140f, 372f, 590f, 460f, Color(0xFFFFC090), Color(0xFFE02818)))
)

// ── Obrázky ───────────────────────────────────────────────────────────────────
// Rub leží ve složce bez hustoty a systém by ho při běžném načtení zvětšil na 2,75× (13 MB); tady se čte tak, jak je.
private val artCache = object : LruCache<Long, ImageBitmap>(24 * 1024) { override fun sizeOf(key: Long, value: ImageBitmap) = value.width * value.height / 256 }

private fun rawBitmap(r: Resources, @DrawableRes res: Int, half: Boolean): ImageBitmap {
    val key = res.toLong() * 2 + (if (half) 1 else 0)
    artCache.get(key)?.let { return it }
    val o = BitmapFactory.Options().apply { inScaled = false; inSampleSize = if (half) 2 else 1 }
    return BitmapFactory.decodeResource(r, res, o).asImageBitmap().also { artCache.put(key, it) }
}

/** Obrázek bez zvětšování podle hustoty; [wait] = načíst hned (na bojišti), jinak na pozadí (mřížka v profilu). */
@Composable
private fun rawImage(@DrawableRes res: Int, half: Boolean, wait: Boolean): ImageBitmap? {
    val r = LocalContext.current.resources
    if (wait) return remember(res, half) { rawBitmap(r, res, half) }
    val im by produceState(artCache.get(res.toLong() * 2 + (if (half) 1 else 0)), res, half) { if (value == null) value = withContext(Dispatchers.Default) { rawBitmap(r, res, half) } }
    return im
}

/** Běžící čas v sekundách, ~30× za sekundu a pro všechny na stejném snímku; stojí, když [run] = false. */
@Composable
internal fun rememberArtClock(run: Boolean): FloatState {
    val time = remember { mutableFloatStateOf(0f) }
    if (run) LaunchedEffect(Unit) {
        var last = 0L
        while (true) withFrameNanos { val k = it / 33_000_000L; if (k != last) { last = k; time.floatValue = (k % 109_000L) * .033f } }
    }
    return time
}

/** Smí se obrázky hýbat? Ne na slabém zařízení a při omezených animacích. */
@Composable
internal fun artMoves(): Boolean { val c = LocalContext.current; return remember { !isLowEndDevice(c) } && !GameSettings.reduceMotion }

/** Rub karty přes celou plochu, živý, pokud pro něj je efekt. Mimo výřez (odrolovaný v profilu) se zastaví. */
@Composable
internal fun CardBackArt(@DrawableRes res: Int, modifier: Modifier = Modifier, wait: Boolean = true) {
    val base = rawImage(res, half = true, wait)
    val fx = BACK_FX[res]?.takeIf { artMoves() }
    val glow = fx?.glow?.let { rawImage(it, half = false, wait) }
    val flash = fx?.flash?.let { rawImage(it, half = false, wait) }
    var seen by remember { mutableStateOf(true) }
    val time = rememberArtClock(fx != null && seen)
    val mesh = remember { FloatArray(2 * (MESH + 1) * (MESH + 1)) }
    val paint = remember { Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG) }
    val zone = remember(base, fx) { if (base == null) null else fx?.warp?.let { z -> base.crop(z.x0, z.y0, z.x1, z.y1) } }
    Spacer(modifier
        .onGloballyPositioned { c -> val b = c.boundsInRoot(); seen = b.width > 0f && b.height > 0f }
        .clipToBounds()
        .drawBehind {
            if (base == null) return@drawBehind
            scale(size.width / BW, size.height / BH, Offset.Zero) {
                full(base)
                if (fx != null) backMotion(fx, base, glow, flash, zone, mesh, paint, time.floatValue)
            }
        })
}

private val Full = IntSize(BW.toInt(), BH.toInt())
private fun DrawScope.full(im: ImageBitmap, alpha: Float = 1f, add: Boolean = false) =
    drawImage(im, dstSize = Full, alpha = alpha, blendMode = if (add) BlendMode.Plus else BlendMode.SrcOver, filterQuality = FilterQuality.Medium)

private fun ImageBitmap.crop(x0: Float, y0: Float, x1: Float, y1: Float): Bitmap {
    val k = width / BW
    return Bitmap.createBitmap(asAndroidBitmap(), (x0 * k).roundToInt(), (y0 * k).roundToInt(), ((x1 - x0) * k).roundToInt(), ((y1 - y0) * k).roundToInt())
}

private const val MESH = 14
private fun hash(n: Float): Float { val v = sin(n * 127.1f + 3.7f) * 43758.547f; return v - floor(v) }
private fun smooth(v: Float): Float { val k = v.coerceIn(0f, 1f); return k * k * (3 - 2 * k) }

private fun DrawScope.backMotion(fx: BackFx, base: ImageBitmap, glow: ImageBitmap?, flash: ImageBitmap?, zone: Bitmap?, mesh: FloatArray, paint: Paint, t: Float) {
    if (fx.warp != null && zone != null) warp(fx.warp, zone, mesh, paint, t)
    val a = fx.lo + (fx.hi - fx.lo) * if (fx.flicker) (.5f + .24f * sin(t * 2.3f) + .16f * sin(t * 5.1f + 1f) + .1f * sin(t * 8.3f + 2f)).coerceIn(0f, 1f)
        else .5f - .5f * cos(t * 2f * PI.toFloat() / fx.period)
    val shine: DrawScope.() -> Unit = { if (glow != null && a > .004f) full(glow, a, add = true) }
    val s = fx.spin
    if (s != null) {
        val ring = Path().apply {
            fillType = PathFillType.EvenOdd
            addOval(Rect(Offset(256f, s.cy), s.r1)); if (s.r0 > 0f) addOval(Rect(Offset(256f, s.cy), s.r0))
        }
        val deg = if (s.turn > 0f) t / s.turn * 360f % 360f else s.swing * (sin(t * .9f) * .7f + sin(t * 2.1f + 1f) * .3f)
        clipPath(ring) { rotate(deg, Offset(256f, s.cy)) { full(base); if (s.r0 == 0f) shine() } }
        if (s.r0 > 0f) shine()
    } else shine()
    if (flash != null) { val q = t % 6.5f; if (q < .9f) full(flash, strike(q), add = true) }
    if (fx.warp?.kind == Warp.EYE) eyelids(base, t)
    fx.dots?.let { d ->
        for (i in 0 until d.at.size / 2) {
            val b = max(0f, sin(t * (.9f + .5f * hash(i + .5f)) + i * 2.4f)).pow(3); if (b < .02f) continue
            val o = Offset(d.at[2 * i], d.at[2 * i + 1]); val r = d.r * (.7f + .5f * b)
            drawCircle(Brush.radialGradient(listOf(d.color.copy(alpha = .75f * b), Color.Transparent), o, r), r, o, blendMode = BlendMode.Plus)
            drawCircle(Color.White, r * .16f, o, alpha = .9f * b)
        }
    }
    if (fx.sand) sand(t)
    fx.sparks?.let { sparks(it, t) }
}

/** Blesk v pozadí: úder, pohasnutí, druhý slabší záblesk a dohasnutí. */
private fun strike(s: Float): Float = when {
    s < .06f -> s / .06f
    s < .16f -> 1f - .8f * (s - .06f) / .1f
    s < .22f -> .2f + .7f * (s - .16f) / .06f
    else -> .9f * (1f - (s - .22f) / .68f).coerceIn(0f, 1f).pow(2f)
}

private fun DrawScope.warp(z: WarpZone, part: Bitmap, v: FloatArray, paint: Paint, t: Float) {
    val cx = (z.x0 + z.x1) / 2; val cy = (z.y0 + z.y1) / 2; val rx = (z.x1 - z.x0) / 2; val ry = (z.y1 - z.y0) / 2
    // Pohled: chvíli drží, pak rychle přeskočí jinam; každý třetí pohled míří rovně
    val step = floor(t / 1.8f); fun look(n: Float) = if (n.toInt() % 3 == 0) 0f else (hash(n) - .5f) * 2f
    val go = smooth((t - step * 1.8f) / .16f)
    val gx = (look(step - 1) + (look(step) - look(step - 1)) * go) * 30f; val gy = (look(step + 40) * go + look(step + 39) * (1 - go)) * 9f
    val wide = .28f * sin(t * .8f)
    var n = 0
    for (r in 0..MESH) for (c in 0..MESH) {
        val u = c * 2f / MESH - 1f; val w = r * 2f / MESH - 1f
        val hold = (1f - u * u) * (1f - w * w)                                  // na okraji nula
        var dx = 0f; var dy = 0f
        when (z.kind) {
            Warp.EYE -> { val k = (1f - u * u) * (1f - w.pow(4)); dx = gx * k + u * rx * wide * exp(-(u * 3.2f).pow(2)) * (1f - w.pow(4)); dy = gy * hold }
            Warp.WINGS -> { val k = abs(u).pow(1.4f) * min(1f, (1f - abs(u)) / .12f) * min(1f, (1f - abs(w)) / .35f); dy = 15f * k * sin(t * 2.6f); dx = -u * 6f * k * (.5f + .5f * sin(t * 2.6f)) }
            Warp.TENTACLES -> {
                val far = ((hypot(u * rx, w * ry) - 50f) / 45f).coerceIn(0f, 1f) * min(1f, min(1f - abs(u), 1f - abs(w)) / .2f)   // perla uprostřed stojí
                dx = 8f * far * sin(t * 1.5f + w * 4f + (if (u < 0) 0f else 2f)); dy = 6f * far * cos(t * 1.2f + u * 4f)
            }
            Warp.FLAME -> { val up = 1f - (w + 1f) / 2f; dx = 9f * hold * sin(t * 4.2f + w * 7f); dy = -8f * hold * (.4f + up) * sin(t * 3.1f + u * 4f) }
            Warp.WATER -> dx = 7f * min(1f, min(1f - abs(u), 1f - abs(w)) / .25f) * sin(t * 1.6f + w * 11f)
        }
        v[n++] = cx + u * rx + dx; v[n++] = cy + w * ry + dy
    }
    drawIntoCanvas { c ->
        // Oko je kulaté: ohýbá se jen vnitřek, šupiny kolem zůstanou
        if (z.kind == Warp.EYE) { c.save(); c.clipPath(Path().apply { addOval(Rect(Offset(cx, cy), 95f)) }) }
        c.nativeCanvas.drawBitmapMesh(part, MESH, MESH, v, 0, null, 0, paint)
        if (z.kind == Warp.EYE) c.restore()
    }
}

/** Mrknutí dračího oka: víčka ze šupin sjedou k sobě, občas dvakrát po sobě. */
private fun DrawScope.eyelids(base: ImageBitmap, t: Float) {
    val n = floor(t / 5.4f); val q = t - n * 5.4f
    fun wink(s: Float) = if (s < 0f || s > .34f) 0f else if (s < .11f) smooth(s / .11f) else if (s < .16f) 1f else 1f - smooth((s - .16f) / .18f)
    val shut = max(wink(q), if (hash(n) > .6f) wink(q - .42f) else 0f)
    if (shut <= .01f) return
    val c = Offset(256f, 417f); val r = 100f; val h = r * (1f - shut)
    val gap = Rect(c.x - r - 6f, c.y - h, c.x + r + 6f, c.y + h); val k = base.width / BW
    clipPath(Path().apply { addOval(Rect(c, r)) }) {
        clipPath(Path().apply { addOval(gap) }, ClipOp.Difference) {
            fun lid(srcY: Float, dstY: Float) = drawImage(base, IntOffset((150 * k).toInt(), (srcY * k).toInt()), IntSize((212 * k).toInt(), (104 * k).toInt()),
                IntOffset(150, dstY.toInt()), IntSize(212, 104), colorFilter = ColorFilter.tint(Color(0xFFB8A4A0), BlendMode.Modulate), filterQuality = FilterQuality.Medium)
            lid(205f, 314f); lid(520f, 417f)
        }
        drawOval(Color(0xFF1A0504), gap.topLeft, gap.size, style = Stroke(7f), alpha = shut.coerceAtMost(.9f))
    }
}

/** Písek: zrnka padají hrdlem přesýpacích hodin a dole se rozprsknou. */
private fun DrawScope.sand(t: Float) {
    drawLine(Color(0xFFFFC866), Offset(256f, 404f), Offset(256f, 470f), 3f, alpha = .55f)
    for (i in 0 until 14) {
        val q = (t * 1.5f + i / 14f) % 1f; val k = i * 1.7f + floor(t * 1.5f + i / 14f)
        val y = 400f + 72f * q * q; drawCircle(Color(0xFFFFE2A0), 2.6f, Offset(256f + 2.4f * sin(k * 9f), y), alpha = .9f)
        if (i % 3 == 0) drawCircle(Color(0xFFFFD27A), 2.4f * (1 - q), Offset(256f + (hash(k) - .5f) * 60f * q, 470f - 20f * sin(q * PI.toFloat()) + 14f * q), alpha = 1f - q)
    }
}

private fun DrawScope.sparks(e: Sparks, t: Float) {
    for (i in 0 until e.n) {
        val life = (if (e.petals) 6.5f else 2.6f) + hash(i + .2f) * 1.6f; val a = t / life + i * .618f; val q = a % 1f; val k = floor(a) * 31f + i * 17f
        val x = e.x0 + (e.x1 - e.x0) * hash(k) + 14f * sin(q * (if (e.petals) 9f else 6f) + k); val y = e.y - e.rise * q
        val al = min(1f, q / .12f) * min(1f, (1f - q) / .35f)
        if (e.petals) rotate(k * 50f + q * 300f, Offset(x, y)) {
            drawOval(lerp(e.hot, e.cold, hash(k + 1f)), Offset(x - 11f, y - 6f), Size(22f, 12f), alpha = .85f * al)
        } else {
            drawCircle(e.cold, 9f * (1f - .5f * q), Offset(x, y), alpha = .28f * al, blendMode = BlendMode.Plus)
            drawCircle(lerp(e.hot, e.cold, q), 3.6f * (1f - .4f * q), Offset(x, y), alpha = al)
        }
    }
}

// ── Prapor v profilu ──────────────────────────────────────────────────────────

/** Prapor vlající stejně jako v Aréně, vepsaný do plochy; [phase] = ať nevlají všechny stejně, [shadow] = stín na desce za ním. */
@Composable
internal fun WavingBanner(@DrawableRes res: Int, phase: Float, modifier: Modifier = Modifier, shadow: Boolean = false) {
    val im = rawImage(res, half = false, wait = false)
    val moves = artMoves(); var seen by remember { mutableStateOf(true) }
    val time = rememberArtClock(moves && seen)
    val verts = remember { FloatArray((BANNER_COLS + 1) * (BANNER_ROWS + 1) * 2) }; val colors = remember { IntArray((BANNER_COLS + 1) * (BANNER_ROWS + 1)) }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    val dark = remember {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = 120; colorFilter = android.graphics.PorterDuffColorFilter(android.graphics.Color.BLACK, android.graphics.PorterDuff.Mode.SRC_IN)
        }
    }
    val pole = isPoleBanner(res)
    Spacer(modifier
        .onGloballyPositioned { c -> val b = c.boundsInRoot(); seen = b.width > 0f && b.height > 0f }
        .drawBehind {
            if (im == null) return@drawBehind
            val k = min(size.width / im.width, size.height / im.height); val w = im.width * k; val h = im.height * k; val t = time.floatValue + phase
            val gust = if (moves) (if (pole) .7f else 1f) * (.75f + .25f * sin(t * .55f + phase)) else 0f
            bannerMesh(verts, colors, w, h, t, w * .09f * gust, w * .03f * gust, gust, false, .16f, .28f, pole)
            if (shadow) translate((size.width - w) / 2 + w * .03f, (size.height - h) / 2 + w * .05f) {
                drawIntoCanvas { it.nativeCanvas.drawBitmapMesh(im.asAndroidBitmap(), BANNER_COLS, BANNER_ROWS, verts, 0, null, 0, dark) }
            }
            translate((size.width - w) / 2, (size.height - h) / 2) { drawIntoCanvas { it.nativeCanvas.drawBitmapMesh(im.asAndroidBitmap(), BANNER_COLS, BANNER_ROWS, verts, 0, colors, 0, paint) } }
        })
}
