package com.example.termiti

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

// ── Vlnění praporu (sdílí ArenaBanner a prapory na hradech) ───────────────────
internal const val BANNER_COLS = 5
internal const val BANNER_ROWS = 16

/**
 * Spočítá vrcholy sítě vlajícího praporu velikosti [w] × [h] (horní okraj drží v [rod] výšky)
 * a barvy pro stín v záhybech. [pole] = prapor na svislé žerdi uprostřed (goblini): prostřední
 * pruh se nehýbe, vlají jen cáry po stranách.
 */
internal fun bannerMesh(
    verts: FloatArray, colors: IntArray, w: Float, h: Float, time: Float, sway: Float, lift: Float,
    gust: Float, mirrored: Boolean, rod: Float, shade: Float, pole: Boolean
) {
    val dir = if (mirrored) -1f else 1f
    var i = 0
    for (r in 0..BANNER_ROWS) {
        val v = r / BANNER_ROWS.toFloat()
        val k = ((v - rod) / (1f - rod)).coerceAtLeast(0f).pow(1.25f)
        for (c in 0..BANNER_COLS) {
            val u = c / BANNER_COLS.toFloat()
            val m = if (pole) ((abs(u - 0.5f) - 0.1f) / 0.3f).coerceIn(0f, 1f) else 1f
            val ph = time * 2.3f - v * 5.2f - (if (mirrored) 1f - u else u) * 1.1f
            val dx = sway * k * m * (0.25f + 0.7f * sin(ph) + 0.25f * sin(ph * 1.7f + 1.3f))
            val dy = lift * k * m * cos(ph + 0.6f)
            verts[i * 2] = u * w + dir * dx
            verts[i * 2 + 1] = v * h + dy
            val lum = (255 * (1f - shade * gust * k * m * (0.5f + 0.5f * cos(ph)))).roundToInt().coerceIn(0, 255)
            colors[i] = (0xFF shl 24) or (lum shl 16) or (lum shl 8) or lum
            i++
        }
    }
}

/** Prapor na žerdi uprostřed (goblini) – žerď se nesmí ohýbat. */
internal fun isPoleBanner(@DrawableRes resId: Int) = resId == R.drawable.arena_banner_goblins

/**
 * Prapory hráče visící na hradu (body z [CASTLE_BANNERS]). Kreslí se nad stavbou ve stejném
 * plátně jako světla v oknech; při těžkém poškození (stav 2+) spadnou – zmizí. Lehce vlají,
 * na slabém zařízení visí nehybně.
 */
@Composable
internal fun CastleBanners(fx: CastleFx, isPlayer: Boolean, anchors: List<CastleBannerSpot>, @DrawableRes bannerRes: Int, tick: () -> Long) {
    val context = LocalContext.current
    val still = remember { isLowEndDevice(context) }
    val bmp by produceState<Bitmap?>(null, bannerRes) {
        value = withContext(Dispatchers.Default) {
            BitmapFactory.decodeResource(context.resources, bannerRes, BitmapFactory.Options().apply { inScaled = false })
                ?.let { Bitmap.createScaledBitmap(it, 64, 128, true) }
        }
    }
    val b = bmp ?: return
    var t by remember { mutableFloatStateOf(0f) }
    if (!still) LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        var shown = 0L
        while (true) withFrameNanos { now -> if (now - shown > 33_000_000L) { shown = now; t = (now - start) / 1e9f } }
    }
    val verts = remember { FloatArray((BANNER_COLS + 1) * (BANNER_ROWS + 1) * 2) }
    val colors = remember { IntArray((BANNER_COLS + 1) * (BANNER_ROWS + 1)) }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    val pole = isPoleBanner(bannerRes)
    Canvas(Modifier.fillMaxSize().graphicsLayer {}) {
        tick()
        if (fx.side <= 0f || fx.stage < 0) return@Canvas
        // Stav 0–1 visí, ve stavu 2 (těžké poškození) a níž spadnou; při přechodu se rozplynou
        val up = fx.stage <= 1
        val fade = if (fx.tr >= 1f) (if (up) 1f else 0f) else {
            val wasUp = fx.prev <= 1
            if (up == wasUp) (if (up) 1f else 0f) else if (up) fx.tr else 1f - fx.tr
        }
        if (fade <= 0.01f) return@Canvas
        paint.alpha = (255 * fade).roundToInt()
        val unit = fx.side * fx.vis
        scale(if (isPlayer) 1f else -1f, 1f, center) {
            drawIntoCanvas { cv ->
                val n = cv.nativeCanvas
                anchors.forEachIndexed { i, s ->
                    val u = s.u; val v = s.v; val slope = s.slope
                    val bh = 2f * s.w * unit
                    // Stěna ubíhá šikmo: prapor je užší a jeho okraje klesají se sklonem stěny
                    val bw = s.w * unit * (1f - 0.7f * abs(slope))
                    val time = t + i * 1.7f + (if (isPlayer) 0f else 2.1f)
                    val gust = if (still) 0f else (if (pole) 0.6f else 1f) * (0.75f + 0.25f * sin(time * 0.55f))
                    bannerMesh(verts, colors, bw, bh, time, bw * 0.09f * gust, bh * 0.012f * gust, gust, !isPlayer, 0.16f, 0.16f, pole)
                    if (slope != 0f) for (j in 0 until verts.size / 2) verts[j * 2 + 1] += slope * (verts[j * 2] - bw / 2f)
                    n.save()
                    n.translate(fx.px(u) - bw / 2f, fx.py(v))
                    n.drawBitmapMesh(b, BANNER_COLS, BANNER_ROWS, verts, 0, colors, 0, paint)
                    n.restore()
                }
            }
        }
    }
}
