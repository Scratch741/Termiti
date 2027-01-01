package com.example.termiti

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Jemně animované profilovky: obrázek stojí, hýbe se jen jedna jeho část. Vrstvy dělá `tools/avatar_fx.py`:
 * `avatar_N_zar` = přisvícení (přičítá se: mihotá, dýchá, nebo jednou za čas zasvítí), `avatar_N_lesk` = maska odlesku.
 * Ohně mága a vikinga, světla hradů, blesk a obrázky bez namalovaného kouře dělá `tools/avatar_ohen.py`.
 * Plamínky svíček se vlní samy (síť přes kus obrázku). Čas se čte jen při kreslení, takže se nic nepřeskládává.
 */
private class AvatarFx(
    val glow: Int? = null, val mode: Glow = Glow.BREATHE, val lo: Float = .1f, val hi: Float = .75f, val period: Float = 4f,
    val waves: List<Wave> = emptyList(),
    val glintMask: Int? = null, val glint: Glint? = null,
    val base: Int? = null, val mist: Mist? = null, val front: Int? = null,
    val fire: Fire? = null, val smokes: List<Smoke> = emptyList(), val embers: Embers? = null,
    /** Okna ve 4 skupinách (mřížka 2×2), každá skupina svítí po svém. */
    val lights: Int? = null,
    /** Blesky, které se střídají jednou za 15 s. */
    val bolts: List<Int> = emptyList()
) { val continuous get() = waves.isNotEmpty() || mist != null || fire != null || smokes.isNotEmpty() || embers != null || lights != null || (glow != null && mode != Glow.FLASH) }

private enum class Glow { FLICKER, BREATHE, FLASH }
/** Vlnící se plamen v obdélníku (souřadnice obrázku 400×400): dole drží, nahoru se vlní víc; [amp] = největší výchylka. */
private class Wave(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val amp: Float, val speed: Float = 5f)
/** Odlesk přejede z bodu do bodu (podíl velikosti), [width] = půlka šířky pruhu. */
private class Glint(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val width: Float, val color: Color, val alpha: Float = 1f)
/** Oheň po snímcích: mřížka 8×8 obrázků [w]×[h], levý horní roh v (x, y) obrázku 400×400. */
private class Fire(val sheet: Int, val x: Int, val y: Int, val w: Int, val h: Int)
/** Stoupající kouř z bodu (x, y): [dx] = kam ho nese, [rise] = jak vysoko, [z0]–[z1] = velikost obláčku; [from] = barva u zdroje. Vše v podílech velikosti. */
private class Smoke(val x: Float, val y: Float, val dx: Float, val rise: Float, val sway: Float, val z0: Float, val z1: Float, val alpha: Float, val color: Color, val from: Color? = null, val count: Int = 16, val life: Float = 9.5f, val seed: Float = 0f)
/** Žhavé jiskry stoupající z úseku x0–x1 ve výšce y; barvy: [hot] při zrodu, [cold] při dohasnutí. */
private class Embers(val x0: Float, val x1: Float, val y: Float, val rise: Float, val n: Int, val hot: Color = Color(0xFFFFD890), val cold: Color = Color(0xFFFF5A1A))
private enum class Mist { NOSTRIL, RAVEN }

private val AVATAR_FX = mapOf(
    // ohně a svíčky
    "player_icon_44" to AvatarFx(R.drawable.avatar_44_zar, Glow.FLICKER, .05f, .55f, waves = listOf(Wave(8f, 138f, 68f, 268f, 5f, 4.5f))),
    "player_icon_2"  to AvatarFx(R.drawable.avatar_2_zar, Glow.FLICKER, .15f, .8f, waves = listOf(Wave(74f, 122f, 118f, 186f, 3f, 4.5f)), base = R.drawable.avatar_2_zaklad,
        smokes = listOf(Smoke(.232f, .335f, .10f, .40f, .06f, .035f, .17f, .5f, Color(0xFF8C9AA0)))),
    "player_icon_14" to AvatarFx(base = R.drawable.avatar_14_zaklad, fire = Fire(R.drawable.avatar_14_ohen, 0, 0, 136, 232), embers = Embers(.09f, .27f, .42f, .46f, 9)),
    "player_icon_34" to AvatarFx(R.drawable.avatar_34_zar, Glow.FLICKER, .0f, .5f, waves = listOf(Wave(40f, 0f, 360f, 150f, 6f, 4f)), embers = Embers(.05f, .95f, .75f, .8f, 16)),
    "player_icon_16" to AvatarFx(R.drawable.avatar_16_zar, Glow.FLICKER, .0f, .3f, fire = Fire(R.drawable.avatar_16_ohen, 0, 15, 150, 190), embers = Embers(.0f, .95f, .55f, .55f, 12)),
    "player_icon_18" to AvatarFx(R.drawable.avatar_18_zar, Glow.FLICKER, .05f, .65f),
    "player_icon_25" to AvatarFx(R.drawable.avatar_25_zar, Glow.BREATHE, .0f, .7f, 3.6f, waves = listOf(Wave(188f, 298f, 268f, 385f, 5f, 2.6f), Wave(115f, 340f, 160f, 392f, 3f, 2.6f))),
    // žhnoucí oči, praskliny a láva
    "player_icon_43" to AvatarFx(R.drawable.avatar_43_zar, lo = 0f, hi = 1f),
    "player_icon_32" to AvatarFx(R.drawable.avatar_32_zar, lo = 0f, hi = .7f, period = 4.4f),
    "player_icon_3"  to AvatarFx(R.drawable.avatar_3_zar, lo = 0f, hi = .85f, period = 3.8f, base = R.drawable.avatar_3_zaklad,
        smokes = listOf(Smoke(.685f, .20f, .20f, .34f, .05f, .07f, .24f, .85f, Color(0xFF0B0A0C), Color(0xFFA01A16)), Smoke(.215f, .37f, -.06f, .44f, .045f, .06f, .20f, .8f, Color(0xFF0B0A0C), seed = 5f))),
    "player_icon_17" to AvatarFx(smokes = listOf(Smoke(.27f, .42f, -.10f, .46f, .05f, .08f, .26f, .7f, Color(0xFF0B0B0D)), Smoke(.72f, .42f, .10f, .46f, .05f, .08f, .26f, .7f, Color(0xFF0B0B0D), seed = 4f)), embers = Embers(.3f, .7f, .8f, .45f, 7)),
    "player_icon_4"  to AvatarFx(R.drawable.avatar_4_zar, lo = 0f, hi = .7f, period = 4.2f),
    "player_icon_13" to AvatarFx(R.drawable.avatar_13_zar, lo = 0f, hi = .85f, period = 4.6f),
    "player_icon_22" to AvatarFx(R.drawable.avatar_22_zar, lo = 0f, hi = .7f, period = 5f),
    "player_icon_24" to AvatarFx(R.drawable.avatar_24_zar, lo = 0f, hi = .75f, period = 4.8f),
    "player_icon_28" to AvatarFx(R.drawable.avatar_28_zar, lo = 0f, hi = .95f, period = 4.4f),
    "player_icon_31" to AvatarFx(R.drawable.avatar_31_zar, lo = 0f, hi = .75f, period = 4.8f),
    "player_icon_49" to AvatarFx(R.drawable.avatar_49_zar, lo = 0f, hi = 1f, period = 4f),
    // magie
    "player_icon_7"  to AvatarFx(R.drawable.avatar_7_zar, lo = 0f, hi = .7f, period = 4.6f),
    "player_icon_9"  to AvatarFx(R.drawable.avatar_9_zar, lo = 0f, hi = .8f, period = 4.6f, glintMask = R.drawable.avatar_9_lesk, glint = Glint(.02f, .6f, .98f, .2f, .13f, Color(0xFFD8F6FF), .9f)),
    "player_icon_19" to AvatarFx(R.drawable.avatar_19_zar, lo = 0f, hi = .7f, period = 4.2f),
    "player_icon_48" to AvatarFx(R.drawable.avatar_48_zar, lo = 0f, hi = .8f, period = 4f, waves = listOf(Wave(258f, 50f, 355f, 145f, 5f, 2.4f))),
    "player_icon_38" to AvatarFx(R.drawable.avatar_38_zar, Glow.FLASH, 0f, 1f),
    // hrady: světélka v oknech, u bouřky blesk
    "player_icon_5"  to AvatarFx(base = R.drawable.avatar_5_zaklad, lights = R.drawable.avatar_5_svetla, bolts = listOf(R.drawable.avatar_5_blesk1, R.drawable.avatar_5_blesk2)),
    "player_icon_6"  to AvatarFx(base = R.drawable.avatar_6_zaklad, lights = R.drawable.avatar_6_svetla),
    // odlesky
    "player_icon_35" to AvatarFx(glintMask = R.drawable.avatar_35_lesk, glint = Glint(-.12f, .72f, .40f, .20f, .055f, Color(0xFFFFD8CC))),
    "player_icon_45" to AvatarFx(glintMask = R.drawable.avatar_45_lesk, glint = Glint(.44f, .24f, .82f, .06f, .05f, Color(0xFFFFF3CC))),
    "player_icon_47" to AvatarFx(glintMask = R.drawable.avatar_47_lesk, glint = Glint(.08f, .85f, .85f, .10f, .08f, Color(0xFFFFE9F6), .75f)),
    // kouř a mlha
    "player_icon_42" to AvatarFx(base = R.drawable.avatar_42_zaklad, mist = Mist.NOSTRIL),
    "player_icon_27" to AvatarFx(mist = Mist.RAVEN, front = R.drawable.avatar_27_telo),
    // druhá půlka (2026-12-24): oheň a jiskry
    "player_icon_1"  to AvatarFx(R.drawable.avatar_1_zar, Glow.FLICKER, .0f, .8f, embers = Embers(.2f, .8f, .62f, .5f, 12, cold = Color(0xFFFF2A14))),
    "player_icon_10" to AvatarFx(R.drawable.avatar_10_zar, Glow.FLICKER, .0f, .5f, waves = listOf(Wave(180f, 280f, 320f, 400f, 6f, 4f)), embers = Embers(.4f, .75f, .88f, .5f, 8)),
    "player_icon_11" to AvatarFx(R.drawable.avatar_11_zar, Glow.FLICKER, .0f, .65f, embers = Embers(.02f, .95f, .85f, .6f, 12)),
    "player_icon_26" to AvatarFx(R.drawable.avatar_26_zar, Glow.FLICKER, .0f, .9f, embers = Embers(.0f, .9f, .85f, .7f, 13)),
    "player_icon_40" to AvatarFx(R.drawable.avatar_40_zar, Glow.FLICKER, .0f, .85f, embers = Embers(.05f, .95f, .85f, .55f, 10)),
    // oči a magie
    "player_icon_8"  to AvatarFx(R.drawable.avatar_8_zar, lo = 0f, hi = .95f, period = 4.4f, embers = Embers(.05f, .95f, .8f, .6f, 8, Color(0xFFFF9A7A), Color(0xFFD01A30))),
    "player_icon_12" to AvatarFx(R.drawable.avatar_12_zar, lo = 0f, hi = 1f, period = 4.8f),
    "player_icon_15" to AvatarFx(R.drawable.avatar_15_zar, lo = 0f, hi = .95f, period = 4.2f),
    "player_icon_20" to AvatarFx(R.drawable.avatar_20_zar, lo = 0f, hi = .85f, period = 3.8f),
    "player_icon_21" to AvatarFx(R.drawable.avatar_21_zar, lo = 0f, hi = .9f, period = 4.6f,
        smokes = listOf(Smoke(.12f, .62f, -.08f, .42f, .05f, .08f, .24f, .5f, Color(0xFF0C0E12)), Smoke(.86f, .56f, .08f, .42f, .05f, .08f, .24f, .5f, Color(0xFF0C0E12), seed = 4f))),
    "player_icon_23" to AvatarFx(R.drawable.avatar_23_zar, lo = 0f, hi = .85f, period = 5f),
    "player_icon_29" to AvatarFx(R.drawable.avatar_29_zar, lo = 0f, hi = .85f, period = 4.6f),
    "player_icon_30" to AvatarFx(R.drawable.avatar_30_zar, lo = 0f, hi = .85f, period = 4.2f),
    "player_icon_33" to AvatarFx(R.drawable.avatar_33_zar, lo = 0f, hi = .75f, period = 5f),
    "player_icon_36" to AvatarFx(R.drawable.avatar_36_zar, lo = 0f, hi = .8f, period = 5f, smokes = listOf(Smoke(.5f, .98f, .0f, .30f, .10f, .16f, .34f, .22f, Color(0xFF6E8A5A), count = 10))),
    "player_icon_41" to AvatarFx(embers = Embers(.05f, .95f, .95f, .7f, 9, Color(0xFFF2FFB0), Color(0xFF86C43A))),
    "player_icon_50" to AvatarFx(R.drawable.avatar_50_zar, Glow.FLICKER, .0f, .9f, glintMask = R.drawable.avatar_50_lesk, glint = Glint(.06f, .56f, .30f, .06f, .07f, Color(0xFFFFE0B0))),
    // dech
    "player_icon_37" to AvatarFx(smokes = listOf(Smoke(.10f, .70f, -.10f, .16f, .03f, .03f, .20f, .35f, Color(0xFFB9CBD8), count = 10, life = 6f))),
    "player_icon_39" to AvatarFx(smokes = listOf(Smoke(.51f, .60f, -.24f, .10f, .03f, .03f, .19f, .38f, Color(0xFFB89A94), count = 10, life = 6f), Smoke(.70f, .58f, .20f, .10f, .03f, .03f, .19f, .38f, Color(0xFFB89A94), count = 10, life = 6f, seed = 3f))),
    // odlesky
    "player_icon_46" to AvatarFx(glintMask = R.drawable.avatar_46_lesk, glint = Glint(.02f, .75f, .95f, .25f, .10f, Color(0xFFFFF0C0))),
    "player_icon_51" to AvatarFx(glintMask = R.drawable.avatar_51_lesk, glint = Glint(.05f, .90f, .95f, .20f, .07f, Color(0xFFB9A2FF), .6f)),
    "player_icon_52" to AvatarFx(R.drawable.avatar_52_zar, lo = 0f, hi = .8f, period = 4.4f, glintMask = R.drawable.avatar_52_lesk, glint = Glint(.50f, .95f, .92f, .08f, .07f, Color(0xFFFFD0DC))),
    // soupeři kampaně: Sinister, Sitri, Baal, Shadowsoul, Deathhand, Flamewaker, Kasadya, Efrít, Shadowbeast
    "player_icon_53" to AvatarFx(R.drawable.avatar_53_zar, lo = 0f, hi = .85f, period = 4.4f, embers = Embers(.05f, .95f, .95f, .8f, 10)),
    "player_icon_54" to AvatarFx(R.drawable.avatar_54_zar, lo = 0f, hi = .95f, period = 4.2f),
    "player_icon_55" to AvatarFx(R.drawable.avatar_55_zar, lo = 0f, hi = .9f, period = 5f),
    "player_icon_56" to AvatarFx(R.drawable.avatar_56_zar, lo = 0f, hi = .8f, period = 4.8f,
        smokes = listOf(Smoke(.10f, .60f, -.08f, .40f, .05f, .07f, .22f, .45f, Color(0xFF4A3568)), Smoke(.92f, .58f, .08f, .40f, .05f, .07f, .22f, .45f, Color(0xFF4A3568), seed = 4f))),
    "player_icon_57" to AvatarFx(smokes = listOf(Smoke(.58f, .26f, .06f, .28f, .05f, .04f, .17f, .4f, Color(0xFF9FB4C4)), Smoke(.72f, .28f, -.04f, .28f, .05f, .04f, .17f, .4f, Color(0xFF9FB4C4), seed = 4f))),
    "player_icon_58" to AvatarFx(R.drawable.avatar_58_zar, Glow.FLICKER, .0f, .7f, embers = Embers(.2f, .9f, .95f, .7f, 12)),
    "player_icon_59" to AvatarFx(R.drawable.avatar_59_zar, Glow.FLICKER, .0f, .7f, embers = Embers(.1f, .95f, .9f, .7f, 12)),
    "player_icon_60" to AvatarFx(R.drawable.avatar_60_zar, Glow.FLICKER, .0f, .28f, waves = listOf(Wave(95f, 0f, 290f, 150f, 6f, 4.5f)), embers = Embers(.3f, .7f, .35f, .35f, 9)),
    "player_icon_61" to AvatarFx(R.drawable.avatar_61_zar, lo = .1f, hi = .95f, period = 4.8f,
        smokes = listOf(Smoke(.12f, .68f, -.06f, .42f, .05f, .08f, .24f, .4f, Color(0xFF6E7B7E)), Smoke(.90f, .68f, .06f, .42f, .05f, .08f, .24f, .4f, Color(0xFF6E7B7E), seed = 4f)))
)
internal val ANIMATED_AVATARS: Set<String> get() = AVATAR_FX.keys

private const val WAVE_COLS = 6
private const val WAVE_ROWS = 12

@Composable
internal fun AnimatedAvatar(avatar: String, modifier: Modifier) {
    val fx = AVATAR_FX.getValue(avatar)
    val base = ImageBitmap.imageResource(fx.base ?: avatarResId(avatar)!!)
    val glow = fx.glow?.let { ImageBitmap.imageResource(it) }
    val mask = fx.glintMask?.let { ImageBitmap.imageResource(it) }
    val front = fx.front?.let { ImageBitmap.imageResource(it) }
    val fire = fx.fire?.let { ImageBitmap.imageResource(it.sheet) }
    val lights = fx.lights?.let { ImageBitmap.imageResource(it) }
    val bolts = fx.bolts.map { ImageBitmap.imageResource(it) }
    val bolt = remember(avatar) { mutableFloatStateOf(-1f) }    // sekundy od úderu, mimo blesk -1
    val boltNo = remember(avatar) { mutableIntStateOf(0) }
    val puffs = if (fx.mist != null || fx.smokes.isNotEmpty()) listOf(R.drawable.fx_kour1, R.drawable.fx_kour2, R.drawable.fx_kour3, R.drawable.fx_kour4).map { ImageBitmap.imageResource(it) } else emptyList()
    val time = remember(avatar) { mutableFloatStateOf(0f) }     // běžící čas v sekundách
    val flash = remember(avatar) { mutableFloatStateOf(-1f) }   // průběh záblesku 0–1, mimo něj -1
    val phase = remember(avatar) { avatar.hashCode().mod(97) * .37f }   // ať nedýchají všechny naráz
    if (fx.continuous) LaunchedEffect(avatar) {
        var last = 0L
        // ~30 fps a všechny profilovky na stejném snímku, ať se mřížka nepřekresluje pokaždé kvůli jiné
        while (true) withFrameNanos { val k = it / 33_000_000L; if (k != last) { last = k; time.floatValue = (k % 109_000L) * .033f } }
    }
    if (mask != null || fx.mode == Glow.FLASH) LaunchedEffect(avatar) {
        val length = if (fx.mode == Glow.FLASH) 2.4f else if (avatar == "player_icon_9") 2.2f else if (avatar == "player_icon_47") 1.4f else .9f
        delay(1500L + (Math.random() * 1500).toLong())
        while (true) {
            val t0 = withFrameNanos { it }
            do { val q = withFrameNanos { (it - t0) / 1e9f } / length; flash.floatValue = if (q < 1f) q else -1f } while (q < 1f)
            delay(8000L + (Math.random() * 1500).toLong())
        }
    }
    if (bolts.isNotEmpty()) LaunchedEffect(avatar) {
        delay(3000L)
        while (true) {
            val t0 = withFrameNanos { it }
            do { val s = withFrameNanos { (it - t0) / 1e9f }; bolt.floatValue = if (s < BOLT_S) s else -1f } while (s < BOLT_S)
            boltNo.intValue++; delay(15_000L)
        }
    }
    val verts = remember { FloatArray(2 * (WAVE_COLS + 1) * (WAVE_ROWS + 1)) }
    val parts = remember(base) { fx.waves.map { w -> Bitmap.createBitmap(base.asAndroidBitmap(), w.x0.toPx(base), w.y0.toPx(base), (w.x1 - w.x0).toPx(base), (w.y1 - w.y0).toPx(base)) } }
    val paint = remember { android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG) }
    Spacer(modifier.clipToBounds().drawBehind {
        val dst = IntSize(size.width.roundToInt(), size.height.roundToInt())
        drawImage(base, dstSize = dst, filterQuality = FilterQuality.Medium)
        if (fx.continuous) {
            val t = time.floatValue + phase
            if (lights != null) for (i in 0..3) drawImage(lights, IntOffset(i % 2 * lights.width / 2, i / 2 * lights.height / 2), IntSize(lights.width / 2, lights.height / 2),
                dstSize = dst, alpha = windowLight(t, i), blendMode = BlendMode.Plus, filterQuality = FilterQuality.Medium)
            fx.fire?.let { f ->
                val i = (t * 30f).toInt() % 64; val k = size.width / 400f
                drawImage(fire!!, IntOffset(i % 8 * f.w, i / 8 * f.h), IntSize(f.w, f.h), IntOffset((f.x * k).roundToInt(), (f.y * k).roundToInt()), IntSize((f.w * k).roundToInt(), (f.h * k).roundToInt()), filterQuality = FilterQuality.Medium)
            }
            fx.smokes.forEach { stream(puffs, it, t) }
            fx.embers?.let { embers(it, t) }
            fx.waves.forEachIndexed { i, w -> wave(parts[i], w, t, verts, paint) }
            when (fx.mist) { Mist.NOSTRIL -> smoke(puffs, t); Mist.RAVEN -> ravenMist(puffs, t); null -> {} }
            front?.let { drawImage(it, dstSize = dst, filterQuality = FilterQuality.Medium) }
        }
        if (glow != null) {
            val k = when (fx.mode) {
                Glow.FLASH -> flash.floatValue.let { if (it < 0f) 0f else sin(it * PI.toFloat()).pow(2) }
                Glow.BREATHE -> .5f - .5f * cos((time.floatValue + phase) * 2f * PI.toFloat() / fx.period)
                Glow.FLICKER -> (time.floatValue + phase).let { (.5f + .24f * sin(it * 3.1f) + .16f * sin(it * 7.3f + 1f) + .10f * sin(it * 12.7f + 2f)).coerceIn(0f, 1f) }
            }
            val a = fx.lo + (fx.hi - fx.lo) * k
            if (a > .004f) drawImage(glow, dstSize = dst, alpha = a, blendMode = BlendMode.Plus, filterQuality = FilterQuality.Medium)
        }
        if (bolts.isNotEmpty() && bolt.floatValue >= 0f) bolts[boltNo.intValue % bolts.size].let { drawImage(it, dstSize = dst, alpha = boltLight(bolt.floatValue), blendMode = BlendMode.Plus, filterQuality = FilterQuality.Medium) }
        if (mask != null && flash.floatValue >= 0f) glint(mask, fx.glint!!, dst, flash.floatValue)
    })
}

private fun Float.toPx(b: ImageBitmap) = (this * b.width / 400f).roundToInt()

/** Kus obrázku na síti; okraje stojí (navazuje na zbytek), vlna běží zdola nahoru. */
private fun DrawScope.wave(part: Bitmap, w: Wave, t: Float, verts: FloatArray, paint: android.graphics.Paint) {
    val s = size.width / 400f; var n = 0
    for (r in 0..WAVE_ROWS) for (c in 0..WAVE_COLS) {
        val u = c / WAVE_COLS.toFloat(); val up = 1f - r / WAVE_ROWS.toFloat()
        // nahoře dojede do nuly, jen když tam obrázek pokračuje
        val hold = sin(PI.toFloat() * u) * up.pow(.8f) * (if (w.y0 > 0f) ((1f - up) / .22f).coerceAtMost(1f) else 1f)
        val dx = w.amp * .6f * hold * (sin(up * 6.5f - t * w.speed) * .7f + sin(up * 11f - t * w.speed * 1.7f + u * 3f) * .4f)
        // hlavně se natahuje a krčí, špička kmitne vzhůru
        val dy = -w.amp * 1.7f * hold * (.55f * sin(t * 2.3f) + .45f * sin(t * 5.1f + 1f) + .35f * sin(t * 9.7f + u * 2f))
        verts[n++] = (w.x0 + u * (w.x1 - w.x0) + dx) * s
        verts[n++] = (w.y0 + (1f - up) * (w.y1 - w.y0) + dy) * s
    }
    drawIntoCanvas { it.nativeCanvas.drawBitmapMesh(part, WAVE_COLS, WAVE_ROWS, verts, 0, null, 0, paint) }
}

private const val BOLT_S = .9f
/** Jas blesku: úder, pohasnutí, druhý slabší záblesk a dohasnutí. */
private fun boltLight(s: Float): Float = when {
    s < .05f -> s / .05f
    s < .13f -> 1f - .8f * (s - .05f) / .08f
    s < .18f -> .2f + .75f * (s - .13f) / .05f
    else -> .95f * (1f - (s - .18f) / (BOLT_S - .18f)).coerceIn(0f, 1f).pow(2.2f)
}

/** Světlo v oknech skupiny [i]: mihotá se jako svíčky a občas na chvíli zhasne, každá skupina jindy. */
private fun windowLight(t: Float, i: Int): Float {
    val p = 11f + i * 2.7f; val q = ((t + i * 4.3f) % p) / p                 // jednou za p sekund zhasne
    val on = ((q - .80f).let { if (it < 0f) 1f else 1f - (it / .03f).coerceAtMost(1f) }).coerceAtLeast(((q - .96f) / .03f).coerceIn(0f, 1f))
    return on * (.82f + .10f * sin(t * (2.1f + i * .5f) + i * 2f) + .08f * sin(t * (6.3f + i) + i)).coerceIn(0f, 1f)
}

/** Kouř podle [s]: stejný princip jako u draka – vybočení dostane obláček při vzniku, prohnutí putuje nahoru. */
private fun DrawScope.stream(puffs: List<ImageBitmap>, s: Smoke, t0: Float) {
    val t = t0 + s.life; val w = size.width
    for (i in 0 until s.count) {
        val q = (t / s.life + i / s.count.toFloat()) % 1f; val birth = t - q * s.life; val k = (birth / s.life * s.count).roundToInt()
        val x = (s.x + s.dx * q + s.sway * q.pow(.8f) * sin(birth * .84f + s.seed) + .02f * q * sin(k * 2.4f)) * w
        val y = (s.y - s.rise * q.pow(.9f)) * w; val z = (s.z0 + (s.z1 - s.z0) * q) * w; val im = puffs[k.mod(puffs.size)]
        val c = if (s.from != null) lerp(s.from, s.color, (q / .4f).coerceAtMost(1f)) else s.color
        withTransform({ translate(x, y); scale(z / im.width, z / im.width, Offset.Zero); rotate(k * 77f + q * 50f * (if (k % 2 == 0) -1 else 1), Offset.Zero) }) {
            drawImage(im, dstOffset = IntOffset(-im.width / 2, -im.height / 2), dstSize = IntSize(im.width, im.height),
                alpha = s.alpha * (q / .06f).coerceAtMost(1f) * (1f - q).pow(1.1f), colorFilter = ColorFilter.tint(c), filterQuality = FilterQuality.Medium)
        }
    }
}

/** Jiskry: stoupají, kličkují, blikají a hasnou z oranžové do ruda. */
private fun DrawScope.embers(e: Embers, t0: Float) {
    val w = size.width; val r = w / 400f
    for (i in 0 until e.n) {
        val life = 1.7f + (i * 37 % 11) * .12f; val a = t0 / life + i * .618f; val q = a % 1f; val k = a.toInt() * 31 + i * 17
        val x = (e.x0 + (e.x1 - e.x0) * ((k * 53 % 97 + 97) % 97 / 97f) + .03f * sin(q * 7f + k) + .03f * q * sin(k * 1.7f)) * w
        val y = (e.y - e.rise * q) * w; val al = (q / .1f).coerceAtMost(1f) * (1f - q) * (.7f + .3f * sin(t0 * 17f + k))
        drawCircle(e.cold, 4.2f * r * (1f - .5f * q), Offset(x, y), alpha = .25f * al, blendMode = BlendMode.Plus)
        drawCircle(lerp(e.hot, e.cold, q), 1.7f * r * (1f - .4f * q), Offset(x, y), alpha = al)
    }
}

private const val PUFFS = 16
/** Stejně pomalu jako kouř v hlavním menu (tam obláček žije 7–12 s). */
private const val PUFF_LIFE = 9.5f
private val SmokeTint = ColorFilter.tint(Color(0xFF807C7E))

/** Proud kouře: obláčky vylétají z nozdry, stoupají, rostou a mizí. Vybočení dostane obláček při vzniku, prohnutí proto putuje nahoru s kouřem. */
private fun DrawScope.smoke(puffs: List<ImageBitmap>, t0: Float) {
    val t = t0 + PUFF_LIFE; val w = size.width   // začít už s hotovým proudem
    for (i in 0 until PUFFS) {
        val q = (t / PUFF_LIFE + i / PUFFS.toFloat()) % 1f; val birth = t - q * PUFF_LIFE; val k = (birth / PUFF_LIFE * PUFFS).roundToInt()
        val x = (.752f + .075f * q + .055f * q.pow(.8f) * sin(birth * .84f) + .02f * q * sin(k * 2.4f)) * w
        val y = (.65f - .705f * q.pow(.9f)) * w
        val z = (.055f + .20f * q) * w;
        val im = puffs[k.mod(puffs.size)]
        withTransform({ translate(x, y); scale(z / im.width, z / im.width, Offset.Zero); rotate(k * 77f + q * 50f * (if (k % 2 == 0) -1 else 1), Offset.Zero) }) {
            drawImage(im, dstOffset = IntOffset(-im.width / 2, -im.height / 2), dstSize = IntSize(im.width, im.height),
                alpha = .5f * (q / .06f).coerceAtMost(1f) * (1f - q).pow(1.1f), colorFilter = SmokeTint, filterQuality = FilterQuality.Medium)
        }
    }
}

private val MistTint = ColorFilter.tint(Color(0xFF8E55D6))

/** Fialová mlha: vychází zpod křídel, klesá dolů, rozšiřuje se do stran a mizí. Pták se kreslí přes ni. */
private fun DrawScope.ravenMist(puffs: List<ImageBitmap>, t0: Float) {
    val t = t0 + 9f; val w = size.width
    for (side in 0..1) for (i in 0 until 8) {
        val d = if (side == 0) -1f else 1f; val life = 8f
        val q = (t / life + i / 8f + side * .06f) % 1f; val birth = t - q * life; val k = (birth / life * 8f).roundToInt() + side * 3
        val x = (.5f + d * (.17f + .10f * sin(k * 2.4f).let { it * it } + .13f * q) + .02f * sin(t * .5f + k)) * w
        val y = (.55f + .42f * q) * w; val z = (.20f + .20f * q) * w; val im = puffs[k.mod(puffs.size)]
        withTransform({ translate(x, y); scale(z / im.width, z / im.width, Offset.Zero); rotate(k * 77f + d * q * 45f, Offset.Zero) }) {
            drawImage(im, dstOffset = IntOffset(-im.width / 2, -im.height / 2), dstSize = IntSize(im.width, im.height),
                alpha = .28f * sin(PI.toFloat() * q.pow(.7f)), colorFilter = MistTint, filterQuality = FilterQuality.Medium)
        }
    }
}

/** Odlesk: úzký světlý pruh přejede šikmo přes masku, mimo ni není vidět. */
private fun DrawScope.glint(mask: ImageBitmap, g: Glint, dst: IntSize, t: Float) {
    val e = t * t * (3 - 2 * t); val w = size.width; val h = size.height
    val x = w * (g.x0 + (g.x1 - g.x0) * e); val y = h * (g.y0 + (g.y1 - g.y0) * e); val d = w * g.width
    drawIntoCanvas { c ->
        c.saveLayer(Rect(0f, 0f, w, h), Paint().apply { blendMode = BlendMode.Plus })
        drawImage(mask, dstSize = dst, filterQuality = FilterQuality.Medium)
        drawRect(
            Brush.linearGradient(0f to Color.Transparent, .5f to g.color, 1f to Color.Transparent, start = Offset(x - d, y + d), end = Offset(x + d, y - d)),
            alpha = g.alpha * sin(t * PI.toFloat()), blendMode = BlendMode.SrcIn
        )
        c.restore()
    }
}
