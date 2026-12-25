package com.example.termiti

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

private const val FRAMES = 64
private const val FRAME_W = 168
private const val FRAME_H = 224

/** Plynulý šum 0–1: oheň mihotá nepravidelně, ne jako sinus. */
private fun noise(t: Float): Float {
    val i = floor(t); val f = t - i; val k = f * f * (3f - 2f * f)
    fun h(n: Float): Float { val s = sin(n * 127.1f) * 43758.547f; return s - floor(s) }
    return h(i) + (h(i + 1f) - h(i)) * k
}

/**
 * Pochodeň menu: louč v kovaném držáku přišroubovaném ke zdi, nad ní oheň ze simulace hořícího plynu
 * (menu_ohen.webp, 64 snímků, `tools/menu_ohen.py`), stoupající jiskry a světlo, které se mihotá na stěně.
 *
 * Hlava louče je ve čtverci [size] zhruba na 45 % výšky; držák, oheň, jiskry i světlo přesahují ven.
 * [holder] = false: jen oheň pro louč namalovanou v pozadí, její hrdlo leží na 80 % výšky čtverce.
 * [seed] posune smyčku, aby dvě pochodně vedle sebe nehořely stejně.
 */
@Composable
fun TorchFlame(modifier: Modifier = Modifier, size: Dp = 28.dp, seed: Float = 0f, holder: Boolean = true) {
    val clock by rememberMenuTime()   // sdílené hodiny menu: při přepnutí obrazovky oheň pokračuje
    val sheet = ImageBitmap.imageResource(R.drawable.menu_ohen)
    val louc = ImageBitmap.imageResource(R.drawable.menu_louc)
    Canvas(modifier.size(size)) {
        val s = this.size.width; val t = clock + seed * 13f; val cx = s / 2f
        val top = s * .42f; val bw = s * .62f; val bh = bw * louc.height / louc.width
        val coals = if (holder) top + bh * .035f else s * .8f                                            // žhavý konec louče
        val power = .62f + .38f * noise(t * 7f) * (.6f + .4f * noise(t * 2.3f))

        // Světlo na stěně: široké teplé a užší jasné, obě se mihotají s ohněm
        light(Offset(cx, coals - s * .35f), s * (1.9f + .1f * power), Color(0xFFFF6A1A), .30f * power)
        light(Offset(cx, coals - s * .25f), s * .85f, Color(0xFFFFA040), .34f * power)

        if (holder) drawImage(louc, dstOffset = IntOffset((cx - bw / 2f).roundToInt(), top.roundToInt()), dstSize = IntSize(bw.roundToInt(), bh.roundToInt()), filterQuality = FilterQuality.Medium)
        light(Offset(cx, coals + bh * .03f), bw * .34f, Color(0xFFFF5A18), .55f + .3f * noise(t * 1.7f + 5f))   // žhavý konec
        if (holder) light(Offset(cx, coals + bh * .22f), bw * .8f, Color(0xFFFF7A2A), .26f * power)   // oheň osvětluje kov pod sebou

        val i = (t * 30f).toInt().mod(FRAMES); val fw = s * .76f; val fh = fw * FRAME_H / FRAME_W
        drawImage(sheet, IntOffset(i % 8 * FRAME_W, i / 8 * FRAME_H), IntSize(FRAME_W, FRAME_H),
            IntOffset((cx - fw / 2f).roundToInt(), (coals + s * .05f - fh).roundToInt()), IntSize(fw.roundToInt(), fh.roundToInt()), filterQuality = FilterQuality.Medium)

        // Jiskry: vyletí z uhlíků, kličkují a hasnou z bílé do ruda
        for (n in 0 until 11) {
            val life = 1.1f + n * 5 % 7 * .16f; val a = t / life + n * .618f; val q = a - floor(a); val k = floor(a) * 7f + n * 3.1f
            val x = cx + ((noise(k) - .5f) * .55f + (noise(k + 40f) - .5f) * .9f * q + .05f * sin(q * 8f + k)) * s
            val y = coals - (.1f + (1.1f + .5f * noise(k + 9f)) * q) * s; val al = (q / .08f).coerceAtMost(1f) * (1f - q)
            drawCircle(Color(0xFFFF6A1E), s * .022f * (1f - .5f * q), Offset(x, y), alpha = .28f * al, blendMode = BlendMode.Plus)
            drawCircle(lerp(Color(0xFFFFE2A0), Color(0xFFFF5A1A), q), s * .0085f * (1f - .4f * q), Offset(x, y), alpha = al)
        }
    }
}

/** Měkké světlo přičtené k pozadí; [flat] ho zploští na výšku. */
private fun DrawScope.light(c: Offset, r: Float, color: Color, alpha: Float, flat: Float = 1f) {
    val brush = Brush.radialGradient(0f to color, .35f to color.copy(alpha = .42f), .7f to color.copy(alpha = .1f), 1f to Color.Transparent, center = c, radius = r)
    drawContext.canvas.save(); drawContext.transform.scale(1f, flat, c)
    drawCircle(brush, r, c, alpha = alpha.coerceIn(0f, 1f), blendMode = BlendMode.Plus)
    drawContext.canvas.restore()
}
