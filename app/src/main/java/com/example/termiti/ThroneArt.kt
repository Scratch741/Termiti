package com.example.termiti

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

// ============================================================
// ThroneArt.kt – dlaždice Kampaň: trůn s živým zeleným ohněm a hořícími svíčkami
//
// Namalované plameny z obrazu odstranil tools/kampan_trun.py, tady hoří místo nich živé. Zelený oheň je tatáž
// simulace jako v menu a u bran hradů. Všechny body jsou v pixelech obrazu 832×1296.
// ============================================================

private const val IMG_W = 832f
private const val IMG_H = 1296f
private const val FW = 84
private const val FH = 112

/** Pata plamínku a jeho výška; body musí sedět s tools/kampan_trun.py. */
private class ThroneCandle(val x: Float, val y: Float, val h: Float)
private val CANDLES = listOf(
    ThroneCandle(26.5f, 757f, 16f), ThroneCandle(44f, 741f, 20f), ThroneCandle(139f, 722f, 17f), ThroneCandle(153f, 734f, 13f), ThroneCandle(82f, 800f, 21f),
    ThroneCandle(97f, 822f, 14f), ThroneCandle(110f, 803f, 15f), ThroneCandle(257.5f, 531f, 15f), ThroneCandle(245f, 547f, 10f), ThroneCandle(269f, 547f, 10f),
    ThroneCandle(598.5f, 531f, 14f), ThroneCandle(585f, 545f, 9f), ThroneCandle(615f, 546f, 9f), ThroneCandle(639.5f, 726f, 14f), ThroneCandle(672f, 777f, 17f),
    ThroneCandle(661f, 801f, 14f), ThroneCandle(688f, 803f, 16f)
)
/** Svícny osvětlují kámen kolem sebe: střed a poloměr světla. */
private val POOLS = listOf(Offset(38f, 752f) to 95f, Offset(146f, 730f) to 80f, Offset(96f, 805f) to 105f, Offset(640f, 724f) to 70f, Offset(674f, 795f) to 105f)

/** Zelené ohně za svíčkami: pata, šířka, posun smyčky. */
private class ThroneFire(val x: Float, val y: Float, val w: Float, val shift: Int)
private val FIRES = listOf(ThroneFire(256f, 572f, 88f, 0), ThroneFire(208f, 580f, 54f, 21), ThroneFire(602f, 570f, 86f, 37), ThroneFire(658f, 575f, 50f, 11))

/** Plamínek svíčky s patou uprostřed dole (48×96), nakreslený jednou; při hoření se jen natahuje a naklání. */
private val drop: ImageBitmap by lazy {
    val b = Bitmap.createBitmap(48, 96, Bitmap.Config.ARGB_8888); val c = Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG)
    for ((s, color, soft) in listOf(Triple(1f, 0x90FF8A2A.toInt(), 3f), Triple(.84f, 0xF0FFD27A.toInt(), 2f), Triple(.60f, 0xFFFFF8E2.toInt(), 1.5f))) {
        val h = 92f * s; val w = 15f * s; val y = 94f
        p.color = color; p.maskFilter = BlurMaskFilter(soft, BlurMaskFilter.Blur.NORMAL)
        c.drawPath(Path().apply { moveTo(24f, y); cubicTo(24f - w * 1.5f, y - h * .1f, 24f - w * 1.1f, y - h * .48f, 24f, y - h); cubicTo(24f + w * 1.1f, y - h * .48f, 24f + w * 1.5f, y - h * .1f, 24f, y); close() }, p)
    }
    b.asImageBitmap()
}

private val FIRE_GREEN = flameTint(.92f, 1.22f, .42f)   // žlutozelená jako na původní malbě
private val GREEN = Color(0xFF7FC23A)
private val WARM = Color(0xFFFF9A3C)

@Composable
internal fun ThroneArt(modifier: Modifier, decode: Dp) {
    val art = rememberCardBitmap(R.drawable.kampan_trun, decode, decode)
    val front = rememberCardBitmap(R.drawable.kampan_trun_popredi, decode, decode)
    val sheet = rememberFireSheet(); val move = !GameSettings.reduceMotion; val time = rememberArtTime()
    val green = remember { ColorFilter.tint(GREEN) }; val warm = remember { ColorFilter.tint(WARM) }; val violet = remember { ColorFilter.tint(Color(0xFF9A4CFF)) }
    Spacer(modifier.clipToBounds().drawBehind {
        if (art == null || front == null) return@drawBehind
        val t = time.value; val crop = Crop(this, IMG_W, IMG_H); val k = crop.k; val o = Offset(crop.x, crop.y)
        fun at(x: Float, y: Float) = crop.at(x, y)
        fun glow(c: Offset, r: Float, a: Float, f: ColorFilter) = artGlow(c, r, a, f)
        drawImage(art, dstOffset = IntOffset(o.x.roundToInt(), o.y.roundToInt()), dstSize = IntSize((IMG_W * k).roundToInt(), (IMG_H * k).roundToInt()), filterQuality = FilterQuality.Medium)

        // Zelený oheň: záře na stěně, plameny a jiskry, vše za trůnem a svíčkami
        val fire = sheet
        if (fire != null) {
            FIRES.forEachIndexed { i, f ->
                val p = .62f + .38f * fireNoise(t * 5f + i * 17f)
                val foot = at(f.x, f.y); val w = f.w * k; val h = w * FH / FW
                glow(foot.copy(y = foot.y - h * .4f), w * 1.5f, .30f * p, green)
                artFire(fire, foot, w, t, f.shift, FIRE_GREEN)
                if (move) for (s in 0 until 7) {
                    val a = t / (2.2f + s * 5 % 7 * .3f) + s * .618f + i * .37f; val q = a - a.toInt(); val b = a.toInt() * 7f + s * 3.1f + i * 50f
                    val c = at(f.x + ((fireNoise(b) - .5f) * .6f + (fireNoise(b + 40f) - .5f) * .9f * q + .08f * sin(q * 8f + b)) * f.w, f.y - f.w * (.3f + 1.7f * q))
                    val e = sin(q * PI.toFloat())
                    glow(c, 5f * k, .35f * e, green); drawCircle(Color(0xFFD8FF8A), 1.3f * k * (1f - .4f * q), c, alpha = .9f * e, blendMode = BlendMode.Plus)
                }
            }
            val a = at(150f, 420f); val b = at(730f, 620f)
            drawImage(front, dstOffset = IntOffset(a.x.roundToInt(), a.y.roundToInt()), dstSize = IntSize((b.x - a.x).roundToInt(), (b.y - a.y).roundToInt()), filterQuality = FilterQuality.Medium)
        }
        // Magie v ruce postavy
        glow(at(434f, 776f), 24f * k, .22f + .30f * fireNoise(t * 2.2f + 9f), violet)

        POOLS.forEachIndexed { i, (c, r) -> glow(at(c.x, c.y), r * k, .10f + .09f * fireNoise(t * 3.1f + i * 11f), warm) }
        CANDLES.forEachIndexed { i, c ->
            // Plamínek se nepravidelně natahuje a naklání, špička víc než pata
            val n = fireNoise(t * 4.3f + i * 7.7f); val h = c.h * 1.12f * (.84f + .32f * n) * k; val w = c.h * .17f * (1.1f - .15f * n) * k
            val lean = ((fireNoise(t * 1.9f + i * 3.3f) - .5f) * .55f + (fireNoise(t * 6.1f + i * 5.1f) - .5f) * .22f) * h * if (move) 1f else 0f
            val f = at(c.x, c.y)
            glow(f.copy(y = f.y - h * .5f), h * 1.9f, .34f + .20f * n, warm)
            withTransform({ translate(f.x, f.y + h * .04f); transform(Matrix().apply { values[Matrix.SkewX] = -lean / h }) }) {
                drawImage(drop, dstOffset = IntOffset((-w * 1.6f).roundToInt(), (-h * 1.1f).roundToInt()), dstSize = IntSize((w * 3.2f).roundToInt(), (h * 1.1f).roundToInt()), filterQuality = FilterQuality.Medium)
            }
        }
    })
}
