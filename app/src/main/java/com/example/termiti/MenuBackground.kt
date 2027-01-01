package com.example.termiti

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * Animované pozadí menu s Temným mágem (2026-12-25, vrstvy skládá tools/menu_scena.py).
 *
 * Od spodu:
 * - menu_scena: gotická síň i s mágem, bez košů;
 * - menu_kolo: runové kolo za kápí, přičítá se ke scéně a pomalu se otáčí po směru hodinových ručiček;
 * - menu_bg_crystals: levitující krystaly, každý se vznáší a kývá v jiném rytmu;
 * - menu_mag: mág s trůnem vyříznutý ze scény, takže zakrývá kolo;
 * - prsty: oblast rukou se jemně prohýbá (drawBitmapMesh);
 * - nad dlaněmi se vznášejí ohnivé koule (menu_koule) a jejich mihotavé světlo dopadá na ruce (menu_ruce);
 * - v koších (menu_kos) hoří oheň (menu_ohen_misa) a stoupá z nich kouř (menu_smoke). Koule i oheň jsou simulace
 *   o 64 snímcích se září a jiskrami;
 * - u podlahy se válí fialovošedá mlha (menu_mlha): jedna vrstva za mágem, druhá přede vším.
 *
 * Čas je sdílený pro celou aplikaci (rememberMenuTime), takže při přepnutí menu animace pokračují.
 * Souřadnice jsou v pixelech scény (2048×928). Scéna vyplní displej; co přesahuje do stran, se ořízne tak,
 * aby mág zůstal uprostřed, a koše se na užším displeji posunou dovnitř, ať nejsou uříznuté.
 */

private const val BG_W = 2048f
private const val BG_H = 928f
/** Osa mága ve scéně. */
private const val MAGE_X = 1035f

/** Výška celého obrázku pozadí na ploše [W] × [H]: vyplní plochu, co přesahuje, se ořízne napůl z obou stran. */
internal fun menuBgHeight(W: Dp, H: Dp): Dp = maxOf(H, W * (BG_H / BG_W))

private const val ATLAS_X = 557
private const val ATLAS_Y = 86
/** Krystaly v atlasu: x, y, šířka, výška (souřadnice původního pozadí, atlas začíná v [ATLAS_X], [ATLAS_Y]). */
private val CRYSTALS = intArrayOf(
    582, 105, 35, 90,
    558, 195, 26, 65,
    557, 303, 33, 89,
    577, 424, 24, 55,
    1100, 86, 35, 68,
    1140, 185, 27, 74,
    1145, 302, 40, 97,
    1149, 419, 26, 61,
)
/** Levý horní roh krystalů ve scéně. */
private val CRYSTAL_AT = intArrayOf(618, 60, 548, 150, 640, 268, 498, 292, 1402, 66, 1478, 150, 1398, 276, 1530, 292)
private const val CRYSTAL_SCALE = 1.1f

/** Runové kolo: střed, poloměr obrázku (kresba končí na ~82 %) a doba jedné otáčky v sekundách. */
private val WHEEL = Offset(1035f, 400f)
private const val WHEEL_R = 385f
private const val WHEEL_TURN = 140f

/** Levý horní roh vyříznutého mága ve scéně. */
private val MAGE_AT = Offset(460f, 190f)

/** Ohnivé koule: střed ve scéně, střed ve snímku a zvětšení snímku. */
private val ORBS = arrayOf(Offset(572f, 456f), Offset(1482f, 458f))
private const val ORB_W = 168
private const val ORB_H = 248
private val ORB_C = Offset(84f, 186f)
private const val ORB_SCALE = 0.88f

/** Koše: osa ve scéně, nejmenší vzdálenost osy od okraje displeje, horní okraj obrázku a pata ohně. */
private val BOWLS = floatArrayOf(279f, 1773f)
private const val BOWL_EDGE = 96f
private const val BOWL_TOP = 500f
private const val BOWL_FIRE = 584f

private const val FIRE_W = 200
private const val FIRE_H = 248

private val EmberHot  = Color(0xFFFFE6A0)
private val EmberCool = Color(0xFFFF5A14)
private val FireGlow  = Color(0xFFFF8A2A)
private val SmokeGrey = Color(0xFF9A90A0)
/** Deterministický „náhodný“ hash 0..1 (žádné alokace ani Random v kreslení). */
private fun hash01(n: Int): Float {
    var x = n * 374761393 + 668265263
    x = (x xor (x ushr 13)) * 1274126177
    return ((x xor (x ushr 16)) and 0xFFFFFF) / 16777216f
}

/** Načte drawable v původní velikosti (res/drawable se jinak zvětšuje podle hustoty displeje). */
internal fun decodeRaw(res: Resources, @DrawableRes id: Int): ImageBitmap =
    BitmapFactory.decodeResource(res, id, BitmapFactory.Options().apply { inScaled = false }).asImageBitmap()

/** Obrázky pozadí se načtou jednou za běh aplikace – přepnutí menu je nenačítá znovu. */
private object MenuBgImages {
    var bg: ImageBitmap? = null
    var mage: ImageBitmap? = null
    var wheel: ImageBitmap? = null
    var bowl: ImageBitmap? = null
    var fire: ImageBitmap? = null
    var orb: ImageBitmap? = null
    /** Světlo koulí na rukou (výřezy [HAND_RECTS] vedle sebe). */
    var handLight: Array<android.graphics.Bitmap>? = null
    var atlas: ImageBitmap? = null
    var smoke: ImageBitmap? = null
    var fog: ImageBitmap? = null
    /** Výřezy rukou ze scény (i s pozadím, takže zakryjí nehybné ruce) pro jemné prohýbání prstů (drawBitmapMesh). */
    var hands: Array<android.graphics.Bitmap>? = null
}

/** Oblasti rukou v pixelech pozadí: x, y, šířka, výška (prsty a dlaň, okraje se nehýbou). */
private val HAND_RECTS = intArrayOf(470, 455, 160, 145, 1434, 455, 155, 145)
private const val MESH = 10
private val handVerts = FloatArray((MESH + 1) * (MESH + 1) * 2)
private val handLightPaint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG).apply {
    xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.ADD)
}
private val meshPaint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG)

/**
 * Společné hodiny animací menu (pozadí, pochodně). Počátek je první snímek po spuštění
 * aplikace, takže animace při přepnutí obrazovky (menu → Hrát → lobby…) plynule pokračují
 * a nezačínají znovu. Čas snímku je z Choreographeru, na všech obrazovkách stejná osa.
 */
private var menuClockOrigin = -1L

@Composable
internal fun rememberMenuTime(): State<Float> {
    // Hned od prvního snímku nové obrazovky aktuální čas (osa Choreographeru = System.nanoTime);
    // s nulou by první snímek po přepnutí menu nakreslil krystaly, jiskry i pochodně ve stavu
    // z času 0 a pak skočily zpět – to bylo vidět jako probliknutí.
    val time = remember {
        mutableFloatStateOf(if (menuClockOrigin < 0) 0f else (System.nanoTime() - menuClockOrigin) / 1_000_000_000f)
    }
    val still = GameSettings.reduceMotion   // méně pohybu: hodiny stojí, a s nimi pozadí i pochodně
    LaunchedEffect(still) {
        while (!still) withFrameNanos { n ->
            if (menuClockOrigin < 0) menuClockOrigin = n
            time.floatValue = (n - menuClockOrigin) / 1_000_000_000f
        }
    }
    return time
}

@Composable
fun MenuBackground(modifier: Modifier = Modifier) {
    val res   = LocalContext.current.resources
    val bg    = remember { MenuBgImages.bg    ?: decodeRaw(res, R.drawable.menu_scena).also { MenuBgImages.bg = it } }
    val mage  = remember { MenuBgImages.mage  ?: decodeRaw(res, R.drawable.menu_mag).also { MenuBgImages.mage = it } }
    val wheel = remember { MenuBgImages.wheel ?: decodeRaw(res, R.drawable.menu_kolo).also { MenuBgImages.wheel = it } }
    val bowl  = remember { MenuBgImages.bowl  ?: decodeRaw(res, R.drawable.menu_kos).also { MenuBgImages.bowl = it } }
    val fire  = remember { MenuBgImages.fire  ?: decodeRaw(res, R.drawable.menu_ohen_misa).also { MenuBgImages.fire = it } }
    val atlas = remember { MenuBgImages.atlas ?: decodeRaw(res, R.drawable.menu_bg_crystals).also { MenuBgImages.atlas = it } }
    val smoke = remember { MenuBgImages.smoke ?: decodeRaw(res, R.drawable.menu_smoke).also { MenuBgImages.smoke = it } }
    val fog   = remember { MenuBgImages.fog   ?: decodeRaw(res, R.drawable.menu_mlha).also { MenuBgImages.fog = it } }
    val hands = remember {
        MenuBgImages.hands ?: Array(2) { h ->
            android.graphics.Bitmap.createBitmap(bg.asAndroidBitmap(), HAND_RECTS[h * 4], HAND_RECTS[h * 4 + 1], HAND_RECTS[h * 4 + 2], HAND_RECTS[h * 4 + 3])
        }.also { MenuBgImages.hands = it }
    }

    val orb   = remember { MenuBgImages.orb   ?: decodeRaw(res, R.drawable.menu_koule).also { MenuBgImages.orb = it } }
    val handLight = remember {
        MenuBgImages.handLight ?: decodeRaw(res, R.drawable.menu_ruce).asAndroidBitmap().let { b ->
            Array(2) { h -> android.graphics.Bitmap.createBitmap(b, h * HAND_RECTS[2], 0, HAND_RECTS[h * 4 + 2], HAND_RECTS[h * 4 + 3]) }
        }.also { MenuBgImages.handLight = it }
    }

    // Čas v sekundách (sdílený); čte se jen při kreslení → animace nerekomponuje obsah menu
    val time by rememberMenuTime()

    // Ořez: na displejích širších než 13:6 má hra černé okraje a široká scéna by do nich přetékala
    Canvas(modifier.fillMaxSize().clipToBounds()) {
        val t  = time
        val s  = max(size.width / BG_W, size.height / BG_H)
        val ox = (size.width / 2f - MAGE_X * s).coerceIn(size.width - BG_W * s, 0f)   // mág uprostřed, bez prázdných okrajů
        val oy = (size.height - BG_H * s) / 2f
        fun px(x: Float, y: Float) = Offset(ox + x * s, oy + y * s)

        drawImage(
            bg,
            dstOffset     = IntOffset(ox.roundToInt(), oy.roundToInt()),
            dstSize       = IntSize((BG_W * s).roundToInt(), (BG_H * s).roundToInt()),
            filterQuality = FilterQuality.Medium
        )

        // ── Runové kolo za mágem: pomalu po směru hodinových ručiček, žár lehce dýchá ──
        val wc = px(WHEEL.x, WHEEL.y); val wr = WHEEL_R * s
        val breath = 0.86f + 0.10f * sin(t * 0.9f) + 0.04f * sin(t * 2.3f)
        fireLight(wc, wr * 1.15f, FireGlow, 0.13f * breath)
        rotate(t / WHEEL_TURN * 360f % 360f, wc) {
            drawImage(
                wheel,
                dstOffset     = IntOffset((wc.x - wr).roundToInt(), (wc.y - wr).roundToInt()),
                dstSize       = IntSize((wr * 2f).roundToInt(), (wr * 2f).roundToInt()),
                alpha         = breath,
                blendMode     = BlendMode.Plus,
                filterQuality = FilterQuality.Medium
            )
        }

        // ── Levitující krystaly ──────────────────────────────────────────────
        for (i in 0 until CRYSTALS.size / 4) {
            val x = CRYSTALS[i * 4]; val y = CRYSTALS[i * 4 + 1]
            val w = CRYSTALS[i * 4 + 2]; val h = CRYSTALS[i * 4 + 3]
            val period = 3.6f + (i % 4) * 0.7f
            val ph     = i * 1.9f
            val dy     = sin(2f * PI.toFloat() * t / period + ph) * 5f * s
            val rot    = sin(2f * PI.toFloat() * t / (period * 1.37f) + ph * 0.7f) * 3f
            val dst    = px(CRYSTAL_AT[i * 2].toFloat(), CRYSTAL_AT[i * 2 + 1].toFloat())
            val dw = (w * s * CRYSTAL_SCALE).roundToInt(); val dh = (h * s * CRYSTAL_SCALE).roundToInt()
            translate(top = dy) {
                rotate(rot, pivot = Offset(dst.x + dw / 2f, dst.y + dh / 2f)) {
                    drawImage(
                        atlas,
                        srcOffset     = IntOffset(x - ATLAS_X, y - ATLAS_Y),
                        srcSize       = IntSize(w, h),
                        dstOffset     = IntOffset(dst.x.roundToInt(), dst.y.roundToInt()),
                        dstSize       = IntSize(dw, dh),
                        filterQuality = FilterQuality.Medium
                    )
                }
            }
        }

        // ── Mlha u podlahy za mágem ──────────────────────────────────────────
        fogBand(fog, t * 9f, ox, oy + 935f * s, 1300f, 290f, s, 0.85f)

        // ── Mág s trůnem přes kolo ───────────────────────────────────────────
        val mp = px(MAGE_AT.x, MAGE_AT.y)
        drawImage(
            mage,
            dstOffset     = IntOffset(mp.x.roundToInt(), mp.y.roundToInt()),
            dstSize       = IntSize((mage.width * s).roundToInt(), (mage.height * s).roundToInt()),
            filterQuality = FilterQuality.Medium
        )

        // ── Prsty: oblast každé ruky se nepatrně prohýbá (síť 10×10, okraje stojí, uprostřed
        //    nejvýš ~2 px pozadí; fáze se mění napříč rukou, takže se každý prst hne trochu jinak)
        drawIntoCanvas { cv ->
            for (h in 0 until 2) {
                val rx = HAND_RECTS[h * 4]; val ry = HAND_RECTS[h * 4 + 1]
                val rw = HAND_RECTS[h * 4 + 2]; val rh = HAND_RECTS[h * 4 + 3]
                var vi = 0
                for (j in 0..MESH) for (i in 0..MESH) {
                    val u = i / MESH.toFloat(); val v = j / MESH.toFloat()
                    val w = sin(PI.toFloat() * u) * sin(PI.toFloat() * v)
                    val dx = 2.0f * w * sin(t * 1.9f + u * 5.5f + h * 1.3f)
                    val dy = 1.4f * w * sin(t * 1.55f + u * 4.3f + 1f + h * 0.7f)
                    handVerts[vi++] = ox + (rx + u * rw + dx) * s
                    handVerts[vi++] = oy + (ry + v * rh + dy) * s
                }
                cv.nativeCanvas.drawBitmapMesh(hands[h], MESH, MESH, handVerts, 0, null, 0, meshPaint)
                // světlo ohnivé koule se hýbe s prsty a mihotá se s ohněm
                handLightPaint.alpha = (255 * firePower(t + h * 1.1f)).roundToInt()
                cv.nativeCanvas.drawBitmapMesh(handLight[h], MESH, MESH, handVerts, 0, null, 0, handLightPaint)
            }
        }

        // ── Ohnivé koule nad dlaněmi: volně se vznášejí ──────────────────────
        for (h in ORBS.indices) {
            val c = px(ORBS[h].x, ORBS[h].y + 4f * sin(t * 1.3f + h * 1.7f)); val ot = t + h * 1.1f
            val k = ORB_SCALE * s; val i = (ot * 30f).toInt().mod(64); val power = firePower(ot)
            fireLight(c, 150f * s, FireGlow, 0.34f * power)
            scale(if (h == 1) -1f else 1f, 1f, c) {
                drawImage(
                    orb, IntOffset(i % 8 * ORB_W, i / 8 * ORB_H), IntSize(ORB_W, ORB_H),
                    IntOffset((c.x - ORB_C.x * k).roundToInt(), (c.y - ORB_C.y * k).roundToInt()), IntSize((ORB_W * k).roundToInt(), (ORB_H * k).roundToInt()),
                    filterQuality = FilterQuality.Medium
                )
            }
            fireLight(c, 60f * s, EmberHot, 0.22f * power)
            embers(c, 110f * s, 150f * s, ot, h * 100)
        }

        // ── Koše po stranách ─────────────────────────────────────────────────
        for (h in BOWLS.indices) {
            val edge = BOWL_EDGE * s
            val x = (ox + BOWLS[h] * s).coerceIn(edge, size.width - edge)
            val bw = (bowl.width * s).roundToInt(); val bh = (bowl.height * s).roundToInt()
            // světlo ohně na sloupech za košem
            fireLight(Offset(x, oy + (BOWL_FIRE - 70f) * s), 330f * s, FireGlow, 0.26f * firePower(t + h * 0.6f))
            scale(if (h == 0) 1f else -1f, 1f, Offset(x, 0f)) {
                drawImage(bowl, dstOffset = IntOffset((x - bw / 2f).roundToInt(), (oy + BOWL_TOP * s).roundToInt()), dstSize = IntSize(bw, bh), filterQuality = FilterQuality.Medium)
            }
            smoke(smoke, Offset(x, oy + (BOWL_FIRE - 130f) * s), s, t, 1000 + h * 50)
            flame(fire, Offset(x, oy + BOWL_FIRE * s), 190f * s, t + h * 0.6f, h == 1)
        }

        // ── Mlha u podlahy vepředu: plyne proti zadní vrstvě ─────────────────
        fogBand(fog, -t * 15f - 700f, ox, oy + 975f * s, 1500f, 250f, s, 0.75f)
    }
}

/** Pás mlhy se spodním okrajem [bottom]; textura [w] × [h] px scény se opakuje a posouvá o [shift] px scény. */
internal fun DrawScope.fogBand(img: ImageBitmap, shift: Float, ox: Float, bottom: Float, w: Float, h: Float, s: Float, alpha: Float) {
    val tw = (w * s).roundToInt(); val th = (h * s).roundToInt()
    var x = (ox + shift.mod(w) * s).roundToInt()
    while (x > 0) x -= tw
    while (x < size.width) {
        drawImage(img, dstOffset = IntOffset(x, bottom.roundToInt() - th), dstSize = IntSize(tw, th), alpha = alpha, filterQuality = FilterQuality.Medium)
        x += tw
    }
}

/** Kouř z ohně: chuchvalce (menu_smoke, 2×256 px) stoupají od špiček plamenů [from], rozšiřují se, točí a mizí. */
private fun DrawScope.smoke(img: ImageBitmap, from: Offset, s: Float, t: Float, seed0: Int) {
    for (k in 0 until 6) {
        val seed = seed0 + k
        val life = 6f + hash01(seed) * 3f
        val u    = ((t + hash01(seed + 1) * life) % life) / life
        val sz   = (70f + hash01(seed + 3) * 30f + 150f * u) * s
        val c    = Offset(from.x + ((hash01(seed + 2) - 0.5f) * (30f + 70f * u) + sin(t * 0.5f + k) * 16f * u) * s, from.y - 330f * u * s)
        val isz  = sz.roundToInt()
        translate(c.x - sz / 2f, c.y - sz / 2f) {
            rotate(hash01(seed + 4) * 360f + (if (k % 2 == 0) 40f else -40f) * u, Offset(sz / 2f, sz / 2f)) {
                drawImage(
                    img, IntOffset((k % 2) * 256, 0), IntSize(256, 256), dstSize = IntSize(isz, isz),
                    alpha = 0.55f * sin(PI.toFloat() * u.pow(0.6f)), colorFilter = smokeTint
                )
            }
        }
    }
}
private val smokeTint = ColorFilter.tint(SmokeGrey, BlendMode.Modulate)

/** Síla ohně 0,62–1: mihotá se nepravidelně. */
private fun firePower(t: Float) = 0.62f + 0.38f * fireNoise(t * 7f) * (0.6f + 0.4f * fireNoise(t * 2.3f))

/** Oheň široký [w] px s patou v [foot]: záře, plameny ze simulace a stoupající jiskry. [flip] zrcadlí, ať dva ohně nejsou stejné. */
private fun DrawScope.flame(sheet: ImageBitmap, foot: Offset, w: Float, t: Float, flip: Boolean) {
    val power = firePower(t); val fh = w * FIRE_H / FIRE_W
    fireLight(foot.copy(y = foot.y - fh * 0.30f), w * 1.05f, FireGlow, 0.38f * power)
    val i = (t * 30f).toInt().mod(64)
    scale(if (flip) -1f else 1f, 1f, foot) {
        drawImage(
            sheet, IntOffset(i % 8 * FIRE_W, i / 8 * FIRE_H), IntSize(FIRE_W, FIRE_H),
            IntOffset((foot.x - w / 2f).roundToInt(), (foot.y - fh).roundToInt()), IntSize(w.roundToInt(), fh.roundToInt()),
            filterQuality = FilterQuality.Medium
        )
    }
    embers(foot, w, fh, t, if (flip) 300 else 200)
}

/** Jiskry stoupající z ohně širokého [w] a vysokého [h] px s patou v [foot]. */
private fun DrawScope.embers(foot: Offset, w: Float, h: Float, t: Float, seed0: Int) {
    for (k in 0 until 16) {
        val seed = seed0 + k
        val life = 1.5f + hash01(seed) * 1.7f
        val u    = ((t + hash01(seed + 7) * life) % life) / life
        val x    = foot.x + ((hash01(seed + 3) - 0.5f) * 0.6f + (hash01(seed + 6) - 0.5f) * 0.6f * u + 0.07f * sin(t * 1.7f + k) * u) * w
        val y    = foot.y - h * (0.15f + (0.8f + 0.7f * hash01(seed + 5)) * u)
        val a    = sin(PI.toFloat() * u).pow(0.8f) * (0.55f + 0.45f * hash01(seed + 8))
        val r    = (0.007f + hash01(seed + 9) * 0.008f) * w * (1f - 0.5f * u)
        val col  = lerp(EmberHot, EmberCool, u)
        drawCircle(col.copy(alpha = a * 0.25f), radius = r * 3f, center = Offset(x, y), blendMode = BlendMode.Plus)
        drawCircle(col.copy(alpha = a), radius = r, center = Offset(x, y), blendMode = BlendMode.Plus)
    }
}
