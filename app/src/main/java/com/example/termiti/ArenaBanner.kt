package com.example.termiti

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/** Šířka a výška praporu pod portrétem (obrázky 256 × 512, tyč nahoře). */
private val BANNER_W = 62.dp
private val BANNER_H = 124.dp
/** Horní okraj praporu od vrchu rohu: tyč je schovaná za spodkem prstence a jmenovkou. */
private val BANNER_TOP = 50.dp

// ── Vlnění ────────────────────────────────────────────────────────────────────
private const val COLS = 5              // buňky sítě napříč
private const val ROWS = 16             // buňky sítě dolů
private const val ROD  = 0.16f          // horní část (tyč a poutka) se nehýbe
private const val SWAY_DP  = 3.2f       // výchylka cípu do stran
private const val LIFT_DP  = 1.0f       // zvlnění na výšku
private const val SHADE    = 0.16f      // ztmavení v záhybu

/** Zmenší bitmapu po polovinách (jedno zmenšení 4× by zubatělo). */
private fun Bitmap.shrinkTo(w: Int, h: Int): Bitmap {
    var b = this
    while (b.width / 2 >= w && b.height / 2 >= h) b = Bitmap.createScaledBitmap(b, b.width / 2, b.height / 2, true)
    return if (b.width == w && b.height == h) b else Bitmap.createScaledBitmap(b, w, h, true)
}

/**
 * Prapor visící zpod portrétu (tyč za jmenovkou, znak je vidět pod ní). Kreslí se mimo rozměry
 * rohu, rozložení se tím nemění; soupeřův je zrcadlený.
 *
 * Látka se lehce vlní ve větru: obrázek je natažený na síť, horní část s tyčí drží, výchylka
 * roste k cípu a záhyby se stínují barvou vrcholů. Čas se čte jen při kreslení a prapor má
 * vlastní vrstvu, takže se každý snímek překreslí jen on. Na slabém zařízení visí nehybně.
 */
@Composable
internal fun ArenaBanner(@DrawableRes resId: Int, mirrored: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val still   = remember { isLowEndDevice(context) }
    val image   = ImageBitmap.imageResource(resId)
    val wPx = with(density) { BANNER_W.toPx() }
    val hPx = with(density) { BANNER_H.toPx() }
    val bmp = remember(image, wPx, hPx) { image.asAndroidBitmap().shrinkTo(wPx.roundToInt(), hPx.roundToInt()) }

    val verts  = remember { FloatArray((COLS + 1) * (ROWS + 1) * 2) }
    val colors = remember { IntArray((COLS + 1) * (ROWS + 1)) }
    val paint  = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    val shadow = remember {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = 128
            colorFilter = PorterDuffColorFilter(android.graphics.Color.BLACK, PorterDuff.Mode.SRC_IN)
        }
    }

    // Soupeřův prapor se vlní v jiné chvíli; skutečné žerdi (goblini) se ohýbají jen málo
    var t by remember { mutableFloatStateOf(0f) }
    val phase = if (mirrored) 2.1f else 0f
    val stiff = if (resId == R.drawable.arena_banner_goblins) 0.35f else 1f
    if (!still) LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) t = (withFrameNanos { it } - start) / 1_000_000_000f
    }

    Canvas(
        modifier
            .wrapContentSize(Alignment.TopCenter, unbounded = true)
            .offset(y = BANNER_TOP)
            .size(BANNER_W, BANNER_H)
            .graphicsLayer { if (mirrored) scaleX = -1f }
    ) {
        val time = t + phase
        // pomalé poryvy: vítr chvíli zesílí a zase poleví
        val gust = if (still) 0f else stiff * (0.75f + 0.25f * sin(time * 0.55f + phase))
        val sway = SWAY_DP.dp.toPx() * gust
        val lift = LIFT_DP.dp.toPx() * gust
        val dir  = if (mirrored) -1f else 1f        // vítr fouká u obou praporů stejným směrem
        var i = 0
        for (r in 0..ROWS) {
            val v = r / ROWS.toFloat()
            val k = ((v - ROD) / (1f - ROD)).coerceAtLeast(0f).pow(1.25f)
            for (c in 0..COLS) {
                val u  = c / COLS.toFloat()
                val ph = time * 2.3f - v * 5.2f - (if (mirrored) 1f - u else u) * 1.1f
                val dx = sway * k * (0.25f + 0.7f * sin(ph) + 0.25f * sin(ph * 1.7f + 1.3f))
                val dy = lift * k * cos(ph + 0.6f)
                verts[i * 2]     = u * size.width + dir * dx
                verts[i * 2 + 1] = v * size.height + dy
                val lum = (255 * (1f - SHADE * gust * k * (0.5f + 0.5f * cos(ph)))).roundToInt().coerceIn(0, 255)
                colors[i] = (0xFF shl 24) or (lum shl 16) or (lum shl 8) or lum
                i++
            }
        }
        drawIntoCanvas { cv ->
            val n = cv.nativeCanvas
            n.save()
            n.translate(2.dp.toPx(), 4.dp.toPx())           // měkký stín: tmavá kopie posunutá dolů
            n.drawBitmapMesh(bmp, COLS, ROWS, verts, 0, null, 0, shadow)
            n.restore()
            n.drawBitmapMesh(bmp, COLS, ROWS, verts, 0, colors, 0, paint)
        }
    }
}
