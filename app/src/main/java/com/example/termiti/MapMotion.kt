package com.example.termiti

import android.content.Context
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import java.io.DataInputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

// ─── Pohyb samotné malby ──────────────────────────────────────────────────────
// Moře, láva, plyn, mraky, plameny, stromy, praporky a lodě: hra znovu kreslí kusy malby po malých trojúhelnících
// a posouvá, odkud se do nich bere obraz. Kam se co hýbe, počítá tools/mapa_pohyb.py (assets/mapa_pohyb.bin);
// stejné vzorce má tam funkce frame(), kterou jde pohyb prohlédnout bez telefonu.

/** Kus malby: [kind] 0 tok, 1 vítr, 2 vlajka, 3 loď; [tile] = díl mapy; posun a fáze jsou ve vrcholech. */
internal class MotionPart(val kind: Int, val tile: Int, private val period: Float, private val at: FloatArray, private val move: FloatArray, private val phase: FloatArray, private val index: ShortArray) {
    val from: Float = at.filterIndexed { i, _ -> i % 2 == 0 }.min()
    val to: Float = at.filterIndexed { i, _ -> i % 2 == 0 }.max()
    private val tex = FloatArray(at.size)
    private val alpha = IntArray(at.size / 2)

    /** Plátno i textura jsou v jednotkách malby, přepočet dělají matice plátna a [paint]. */
    @RequiresApi(Build.VERSION_CODES.Q)
    fun draw(canvas: Canvas, paint: Paint, t: Float) {
        if (kind == 0) {
            // Dvě kopie téhož obrazu tečou o půl cyklu posunuté a prolínají se, takže návrat na začátek není vidět
            for (i in phase.indices) shift(i, frac(t / period + phase[i] + .5f) - .5f)
            mesh(canvas, paint, null)
            for (i in phase.indices) {
                val p = frac(t / period + phase[i]); shift(i, p - .5f)
                alpha[i] = (((1f - abs(2f * p - 1f)) * 255f).toInt() shl 24) or 0xFFFFFF
            }
            mesh(canvas, paint, alpha)
        } else {
            for (i in phase.indices) {
                val u = TURN * (t / period - phase[i])
                val gust = if (kind == 1) max(0f, sin(.5f * t - phase[i] * .9f)).let { .3f + .7f * it * it } else 1f   // poryv jednou za čas
                shift(i, if (kind == 1) gust * (sin(u) + .35f * sin(2.3f * u)) else sin(u))
            }
            mesh(canvas, paint, null)
        }
    }

    private fun shift(i: Int, k: Float) { tex[2 * i] = at[2 * i] - move[2 * i] * k; tex[2 * i + 1] = at[2 * i + 1] - move[2 * i + 1] * k }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun mesh(canvas: Canvas, paint: Paint, colors: IntArray?) =
        canvas.drawVertices(Canvas.VertexMode.TRIANGLES, at.size, at, 0, tex, 0, colors, 0, index, 0, index.size, paint)
}

private const val TURN = (2 * PI).toFloat()
private fun frac(x: Float) = x - kotlin.math.floor(x)

internal fun loadMotion(context: Context): List<MotionPart> = DataInputStream(context.assets.open("mapa_pohyb.bin").buffered(1 shl 16)).use { d ->
    List(d.readInt()) {
        val kind = d.readByte().toInt(); val tile = d.readByte().toInt(); val period = d.readShort() / 100f
        val n = d.readShort().toInt(); val m = d.readInt()
        val at = FloatArray(2 * n); val move = FloatArray(2 * n); val phase = FloatArray(n)
        for (i in 0 until n) {
            at[2 * i] = d.readShort() / 4f; at[2 * i + 1] = d.readShort() / 4f
            move[2 * i] = d.readByte() / 2.5f; move[2 * i + 1] = d.readByte() / 2.5f
            phase[i] = d.readUnsignedByte() / 255f; d.readByte()
        }
        MotionPart(kind, tile, period, at, move, phase, ShortArray(m) { d.readShort() })
    }
}

/** Štětec, který bere barvu z dílu mapy; souřadnice textury jsou v jednotkách malby. */
internal fun tilePaint(art: ImageBitmap, tile: Int, tiles: Int): Paint {
    val bmp = art.asAndroidBitmap(); val width = 5840f / tiles; val k = width / bmp.width
    return Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
        shader = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(android.graphics.Matrix().apply { setScale(k, 800f / bmp.height); postTranslate(tile * width, 0f) })
        }
    }
}
