package com.example.termiti

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Nejvyšší přiblížení mapy. */
private const val MAX_ZOOM = 2f

/**
 * Přiblížení mapy dvěma prsty. Mapa se dál posouvá přes [scroll]; [x] a [y] je posun navíc v pixelech displeje,
 * kterým se u přiblížené mapy dojede až na okraj a nahoru či dolů.
 */
@Stable
internal class MapZoom(private val scroll: ScrollState) {
    var z by mutableFloatStateOf(1f); private set
    var x by mutableFloatStateOf(0f); private set
    var y by mutableFloatStateOf(0f); private set
    /** Velikost displeje v pixelech. */
    var w = 0f; var h = 0f
    val close by derivedStateOf { z > 1.01f }

    fun pan(dx: Float, dy: Float) {
        // Nejdřív se vrátí posun navíc, pak jede mapa, a teprve na jejím konci zase posun navíc
        val back = if (x > 0f && dx < 0f) maxOf(dx, -x) else if (x < 0f && dx > 0f) minOf(dx, -x) else 0f
        x += back
        val rest = dx - back
        if (rest != 0f) x += rest + scroll.dispatchRawDelta(-rest / z) * z
        y += dy
        keep()
    }

    /** Přiblíží [k]krát tak, aby místo pod prsty [c] zůstalo pod prsty. */
    fun zoom(k: Float, c: Offset) {
        val n = (z * k).coerceIn(1f, MAX_ZOOM); val r = 1f - n / z
        val dx = (c.x - w / 2 - x) * r; val dy = (c.y - h / 2 - y) * r
        z = n; pan(dx, dy)
    }

    private fun keep() { val mx = w / 2 * (z - 1f); val my = h / 2 * (z - 1f); x = x.coerceIn(-mx, mx); y = y.coerceIn(-my, my) }

    /** Kde na displeji je místo, které má v nepřiblížené mapě vodorovnou polohu [at] od jejího levého okraje. */
    fun onScreen(at: Float) = (at - scroll.value - w / 2) * z + w / 2 + x
}

/** Gesta: dva prsty přibližují, u přiblížené mapy jeden prst posouvá všemi směry. Jinak nechá posun na mapě samotné. */
internal fun Modifier.mapZoom(m: MapZoom): Modifier = pointerInput(m) {
    m.w = size.width.toFloat(); m.h = size.height.toFloat()
    coroutineScope {
        var fling: Job? = null
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            fling?.cancel()
            val speed = VelocityTracker(); var moved = false; var two = false; var way = Offset.Zero
            while (true) {
                val e = awaitPointerEvent(PointerEventPass.Initial); val down = e.changes.filter { it.pressed }
                if (down.isEmpty()) break
                if (down.size > 1) {
                    two = true; moved = true; speed.resetTracking()
                    val c = e.calculateCentroid(useCurrent = false)
                    if (c.isSpecified) { m.zoom(e.calculateZoom(), c); e.calculatePan().let { m.pan(it.x, it.y) } }
                    e.changes.forEach { it.consume() }
                } else if (m.close || two) {
                    val p = down[0]; val d = p.positionChange(); way += d
                    if (way.getDistance() > viewConfiguration.touchSlop) moved = true
                    if (moved) { m.pan(d.x, d.y); speed.addPosition(p.uptimeMillis, p.position); p.consume() }
                }
            }
            if (moved && m.close) {
                val v = speed.calculateVelocity().let { Offset(it.x, it.y) }; val len = v.getDistance()
                if (len > 200f) fling = launch {
                    var last = 0f
                    AnimationState(0f, len).animateDecay(exponentialDecay(1.6f)) { val s = (value - last) / len; last = value; m.pan(v.x * s, v.y * s) }
                }
            }
        }
    }
}

/**
 * Díly malby v dvojnásobném rozlišení pro přiblíženou mapu. Každý má v paměti 25 MB, proto se drží jen ty,
 * které jsou vidět, a slabé zařízení si vystačí s běžnými. [visible] = které díly jsou na displeji.
 */
@Composable
internal fun rememberSharpTiles(sharp: List<Int>, active: Boolean, visible: IntRange): List<ImageBitmap?> {
    val context = LocalContext.current.applicationContext
    val slow = remember { isLowEndDevice(context) }
    val held = remember(sharp) { mutableStateMapOf<Int, ImageBitmap>() }
    LaunchedEffect(sharp, active, visible) {
        if (!active || slow) { held.clear(); return@LaunchedEffect }
        held.keys.filter { it !in visible }.forEach { held.remove(it) }
        for (i in visible) if (i in sharp.indices && i !in held) withContext(Dispatchers.IO) { decodeSharp(context, sharp[i]) }?.let { held[i] = it }
    }
    return sharp.indices.map { held[it] }
}

private fun decodeSharp(context: Context, res: Int): ImageBitmap? = try {
    BitmapFactory.decodeResource(context.resources, res, BitmapFactory.Options().apply { inScaled = false })?.also { it.prepareToDraw() }?.asImageBitmap()
} catch (_: OutOfMemoryError) { null }   // zůstane běžný díl
