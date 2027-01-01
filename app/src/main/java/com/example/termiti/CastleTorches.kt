package com.example.termiti

import android.graphics.BitmapFactory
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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.math.sin

// ============================================================
// CastleTorches.kt – živé pochodně u bran a oheň v namalovaných koších, svíčkách a výhních hradů
//
// Body jsou v podílech plátna stavby (0–1, jako okna v CastleDamageData.kt). Oheň je tatáž
// simulace jako v menu (menu_ohen.webp), jen zmenšená. Pochodeň zhasne, když se kus hradu,
// na kterém visí, zřítí ([Torch.last] = poslední stav poškození, ve kterém ještě hoří).
// ============================================================

/** Oheň na hradě: [x], [y] = pata plamene, [size] = šířka plamene, [holder] = kreslit i dřevěnou pochodeň, [last] = poslední stav, kdy hoří. */
internal class Torch(val x: Float, val y: Float, val size: Float = .05f, val holder: Boolean = true, val last: Int = 2)

internal enum class FlameTint { WARM, BLUE, GREEN, TEAL, VIOLET, RED }

internal class TorchSet(val tint: FlameTint, val torches: List<Torch>)

private fun gate(x1: Float, x2: Float, y: Float, tint: FlameTint = FlameTint.WARM, size: Float = .05f) = TorchSet(tint, listOf(Torch(x1, y, size), Torch(x2, y, size)))
private fun painted(vararg p: Torch) = TorchSet(FlameTint.WARM, p.toList())
private fun spot(x: Float, y: Float, size: Float, last: Int = 1) = Torch(x, y, size, holder = false, last = last)

/** Kde na hradech hoří oheň. Hrad, který tu není, má jen mihotavá okna. */
private val CASTLE_TORCHES: Map<Int, TorchSet> = mapOf(
    R.drawable.castle_player    to gate(.580f, .757f, .690f, size = .042f),
    R.drawable.castle_player_35 to gate(.603f, .757f, .740f, size = .042f),
    R.drawable.castle_player_3  to gate(.672f, .790f, .760f, size = .042f),
    R.drawable.castle_player_10 to gate(.645f, .768f, .790f, size = .042f),
    R.drawable.castle_player_12 to gate(.643f, .762f, .700f, size = .042f),
    R.drawable.castle_player_13 to gate(.648f, .776f, .740f, size = .042f),
    R.drawable.castle_player_15 to painted(
        spot(.434f, .095f, .022f, 0), spot(.464f, .150f, .018f, 0), spot(.392f, .172f, .018f, 0), spot(.364f, .236f, .018f, 0), spot(.544f, .222f, .022f, 0),
        spot(.568f, .290f, .018f, 0), spot(.354f, .350f, .018f), spot(.620f, .443f, .022f), spot(.650f, .564f, .018f)),
    R.drawable.castle_player_16 to painted(spot(.656f, .848f, .075f, 2), spot(.622f, .570f, .040f)),
    R.drawable.castle_player_17 to painted(spot(.606f, .832f, .030f, 2), spot(.741f, .802f, .030f, 2), spot(.632f, .402f, .024f)),
    R.drawable.castle_player_18 to gate(.538f, .632f, .790f, FlameTint.VIOLET),
    R.drawable.castle_player_19 to gate(.556f, .645f, .800f),
    R.drawable.castle_player_20 to gate(.542f, .660f, .770f, FlameTint.BLUE),
    R.drawable.castle_player_21 to gate(.560f, .668f, .760f),
    R.drawable.castle_player_22 to gate(.565f, .658f, .790f, FlameTint.RED),
    R.drawable.castle_player_23 to TorchSet(FlameTint.WARM, listOf(spot(.264f, .325f, .036f, 1), Torch(.338f, .765f, .042f), Torch(.428f, .765f, .042f))),
    R.drawable.castle_player_24 to gate(.578f, .748f, .800f, FlameTint.GREEN),
    R.drawable.castle_player_25 to painted(spot(.294f, .487f, .050f), spot(.702f, .487f, .050f), spot(.481f, .572f, .050f), spot(.220f, .605f, .050f), spot(.778f, .605f, .050f), spot(.481f, .745f, .050f, 2)),
    R.drawable.castle_player_26 to gate(.585f, .690f, .810f, size = .042f),
    R.drawable.castle_player_27 to gate(.556f, .672f, .810f),
    R.drawable.castle_player_28 to gate(.522f, .675f, .800f),
    R.drawable.castle_player_29 to gate(.546f, .645f, .805f),
    R.drawable.castle_player_30 to gate(.653f, .742f, .815f),
    R.drawable.castle_player_31 to gate(.566f, .678f, .780f),
    R.drawable.castle_player_32 to gate(.512f, .654f, .735f, FlameTint.TEAL),
    R.drawable.castle_player_33 to painted(spot(.424f, .185f, .045f)),
    R.drawable.castle_player_34 to gate(.532f, .612f, .815f, size = .042f),
    R.drawable.castle_player_36 to gate(.598f, .765f, .770f, FlameTint.RED, .042f),
    R.drawable.castle_player_37 to TorchSet(FlameTint.RED, listOf(spot(.613f, .580f, .050f), spot(.757f, .555f, .038f))),   // plameny v očích lebky
    R.drawable.castle_player_4  to painted(spot(.524f, .668f, .060f, 2)),
    R.drawable.castle_baziny    to gate(.462f, .605f, .775f, FlameTint.TEAL),
    R.drawable.castle_hory      to gate(.530f, .630f, .780f),
    R.drawable.castle_citadela  to painted(spot(.664f, .760f, .045f, 2), spot(.482f, .772f, .045f, 2)),
    R.drawable.castle_drak      to gate(.520f, .722f, .790f),
    R.drawable.castle_gehenna   to TorchSet(FlameTint.VIOLET, listOf(Torch(.566f, .800f, .045f), Torch(.683f, .795f, .042f), spot(.622f, .634f, .030f)))
)

/** Přebarvení ohně podle jasu: bílé jádro zůstane, okraj dostane barvu hradu. */
internal fun flameTint(r: Float, g: Float, b: Float): ColorFilter {
    val k = floatArrayOf(.42f, .48f, .30f)
    fun row(c: Float) = FloatArray(5) { if (it < 3) k[it] * c else 0f }
    return ColorFilter.colorMatrix(ColorMatrix(row(r) + row(g) + row(b) + floatArrayOf(0f, 0f, 0f, 1f, 0f)))
}
private val FLAMES: Map<FlameTint, ColorFilter?> = mapOf(
    FlameTint.WARM to null, FlameTint.BLUE to flameTint(.62f, .95f, 1.45f), FlameTint.GREEN to flameTint(.72f, 1.4f, .42f),
    FlameTint.TEAL to flameTint(.40f, 1.35f, 1.15f), FlameTint.VIOLET to flameTint(1.0f, .55f, 1.5f), FlameTint.RED to flameTint(1.5f, .42f, .34f))
private fun light(t: FlameTint) = when (t) {
    FlameTint.WARM -> Color(0xFFFF8A34); FlameTint.BLUE -> Color(0xFF5AA8FF); FlameTint.GREEN -> Color(0xFF8CFF3C)
    FlameTint.TEAL -> Color(0xFF2FE0C0); FlameTint.VIOLET -> Color(0xFFA050FF); FlameTint.RED -> Color(0xFFFF3A28)
}

private const val FW = 84
private const val FH = 112
private const val FRAMES = 64

private class TorchArt(val fire: ImageBitmap, val stick: ImageBitmap)
/** Obrázky společné pro oba hrady – oheň v poloviční velikosti stačí i na tabletu. */
private var torchArt: TorchArt? = null

/** Vrstva s ohni hradu [castleRes]; zrcadlí se se stavbou soupeře. */
@Composable
internal fun CastleTorches(fx: CastleFx, isPlayer: Boolean, castleRes: Int, tick: () -> Long) {
    val set = CASTLE_TORCHES[castleRes] ?: return
    if (set.torches.isEmpty()) return
    val res = LocalContext.current.resources
    val art by produceState(torchArt) {
        if (value == null) value = withContext(Dispatchers.Default) {
            fun load(id: Int, k: Int) = BitmapFactory.decodeResource(res, id, BitmapFactory.Options().apply { inScaled = false; inSampleSize = k }).asImageBitmap()
            TorchArt(load(R.drawable.menu_ohen, 2), load(R.drawable.castle_pochoden, 1)).also { torchArt = it }
        }
    }
    val a = art ?: return
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(fx) {
        val start = withFrameNanos { it }
        var shown = 0L
        while (true) withFrameNanos { now -> if (now - shown > 40_000_000L) { shown = now; t = (now - start) / 1e9f } }   // 25× za sekundu stačí
    }
    val glow = remember(set) { ColorFilter.tint(light(set.tint)) }
    Canvas(Modifier.fillMaxSize().graphicsLayer {}) {
        tick()
        if (fx.side <= 0f) return@Canvas
        val s = fx.side * fx.vis; val filter = FLAMES[set.tint]
        withTransform({ if (!isPlayer) scale(-1f, 1f, center) }) {
            set.torches.forEachIndexed { i, o ->
                // Při pádu do stavu, kde už pochodeň není, hned zhasne; po opravě se rozhoří až na konci
                if (fx.stage > o.last) return@forEachIndexed
                val on = if (fx.tr >= 1f || !fx.up || fx.prev <= o.last) 1f else (fx.tr * 4f - 3f).coerceIn(0f, 1f)
                if (on <= 0f) return@forEachIndexed
                val x = fx.px(o.x); val y = fx.py(o.y); val w = o.size * s; val h = w * FH / FW
                val k = .72f + .16f * sin(t * 7.3f + i * 2.1f) + .12f * sin(t * 17.9f + i * 4.7f)
                fun glow(r: Float, a: Float) = drawImage(castleDot, dstOffset = IntOffset((x - r).roundToInt(), (y - h * .35f - r).roundToInt()),
                    dstSize = IntSize((2 * r).roundToInt(), (2 * r).roundToInt()), alpha = a * k * on, colorFilter = glow, blendMode = BlendMode.Plus)
                glow(w * 2.6f, .34f)
                if (o.holder) {
                    val sw = w * .34f; val sh = sw * a.stick.height / a.stick.width
                    drawImage(a.stick, dstOffset = IntOffset((x - sw / 2f).roundToInt(), (y - sh * .16f).roundToInt()), dstSize = IntSize(sw.roundToInt(), sh.roundToInt()),
                        alpha = on, filterQuality = FilterQuality.Medium)
                }
                val f = ((t * 25f).toInt() + i * 23).mod(FRAMES)
                drawImage(a.fire, IntOffset(f % 8 * FW, f / 8 * FH), IntSize(FW, FH), IntOffset((x - w / 2f).roundToInt(), (y - h * .93f).roundToInt()),
                    IntSize(w.roundToInt(), h.roundToInt()), alpha = on, colorFilter = filter, filterQuality = FilterQuality.Medium)
                glow(w * .9f, .30f)
            }
        }
    }
}
