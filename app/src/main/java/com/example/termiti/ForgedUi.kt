package com.example.termiti

import androidx.compose.ui.graphics.graphicsLayer
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt

/*
 * Kovaná tlačítka: rám z černého železa s drápy v rozích a deska z popraskaného kamene, ve stylu
 * desky nadpisu dialogu. Textury dělá tools/tlacitka.py. Drápy tlačítko o pár dp přesahují,
 * proto se kolem něj nesmí ořezávat (Modifier.alpha < 1 ořezává – vypnutý stav řeší [Forged.OFF]).
 */

/** Stav kovaného tlačítka: běžné, rozžhavené (hlavní akce / zapnuto), vyhaslé (vypnuto). */
internal enum class Forged { IDLE, EMBER, OFF }

/** Zlatý přechod popisků; na žáru světlejší. */
internal val ForgedGold      = Brush.verticalGradient(listOf(Color(0xFFF6D88A), Color(0xFFC08040)))
internal val ForgedEmberText = Brush.verticalGradient(listOf(Color(0xFFFFF0CD), Color(0xFFFFC27A)))
internal val ForgedOffText   = Color(0xFF84796A)

/** Barva kovu a kamene vypnutého tlačítka: skoro bez barvy a tmavší. */
private val OffFilter = ColorFilter.colorMatrix(ColorMatrix().apply {
    setToSaturation(0.35f)
    for (row in 0..2) for (col in 0..2) this[row, col] *= 0.62f
})

/** Textury tlačítek jsou malé a sdílené: dekódují se jednou pro celou aplikaci, s mipmapami (na tabletu se kreslí třikrát menší). */
private object ForgedBitmaps {
    private val cache = HashMap<Int, ImageBitmap>()
    fun get(context: android.content.Context, @DrawableRes res: Int): ImageBitmap = synchronized(cache) {
        cache.getOrPut(res) {
            BitmapFactory.decodeResource(context.resources, res, BitmapFactory.Options().apply { inScaled = false })
                .also { it.setHasMipMap(true) }.asImageBitmap()
        }
    }
}

@Composable
internal fun forgedBitmap(@DrawableRes res: Int): ImageBitmap {
    val context = LocalContext.current.applicationContext
    return remember(res) { ForgedBitmaps.get(context, res) }
}

/** Devítidílně: rohy [sx]×[sy] px textury se kreslí jako [dx]×[dy], natahuje se jen střed. */
private fun DrawScope.nine(
    bmp: ImageBitmap, x: Float, y: Float, w: Float, h: Float,
    sx: Int, sy: Int, dx: Float, dy: Float, filter: ColorFilter? = null, alpha: Float = 1f
) {
    val l = x.roundToInt(); val t = y.roundToInt()
    val r = (x + w).roundToInt(); val b = (y + h).roundToInt()
    if (r - l < 2 || b - t < 2) return
    val cx = dx.roundToInt().coerceIn(0, (r - l) / 2); val cy = dy.roundToInt().coerceIn(0, (b - t) / 2)
    val srcX = intArrayOf(0, sx, bmp.width - sx, bmp.width); val srcY = intArrayOf(0, sy, bmp.height - sy, bmp.height)
    val dstX = intArrayOf(l, l + cx, r - cx, r);              val dstY = intArrayOf(t, t + cy, b - cy, b)
    for (j in 0..2) for (i in 0..2) {
        val sw = srcX[i + 1] - srcX[i]; val sh = srcY[j + 1] - srcY[j]
        val dw = dstX[i + 1] - dstX[i]; val dh = dstY[j + 1] - dstY[j]
        if (sw <= 0 || sh <= 0 || dw <= 0 || dh <= 0) continue
        drawImage(bmp, IntOffset(srcX[i], srcY[j]), IntSize(sw, sh), IntOffset(dstX[i], dstY[j]), IntSize(dw, dh), alpha, colorFilter = filter)
    }
}

/** Měkká skvrna pod tlačítkem: černá = stín, oranžová = záře žáru. Okraj textury (32 px) je přesah. */
private fun DrawScope.softBlob(bmp: ImageBitmap, color: Color, spread: Float, shiftY: Float = 0f) =
    nine(bmp, -spread, -spread + shiftY, size.width + 2 * spread, size.height + 2 * spread, 60, 60,
        spread * 1.8f, spread * 1.8f, ColorFilter.tint(color.copy(alpha = 1f)), color.alpha)

/**
 * Kovaný podklad. Podle poměru stran se vezme široká deska (natahuje se jen střed)
 * nebo čtvercová s vlastními drápy – zmenšená široká by se na malém tlačítku slila.
 */
@Composable
internal fun Modifier.forged(state: Forged): Modifier {
    val ember  = state == Forged.EMBER
    val wide   = forgedBitmap(if (ember) R.drawable.btn_kov_zar else R.drawable.btn_kov)
    val square = forgedBitmap(if (ember) R.drawable.btn_ctverec_zar else R.drawable.btn_ctverec)
    val blob   = forgedBitmap(R.drawable.btn_svit)
    return drawBehind {
        val w = size.width; val h = size.height
        if (w < 2f || h < 2f) return@drawBehind
        val filter = if (state == Forged.OFF) OffFilter else null
        softBlob(blob, Color.Black.copy(alpha = 0.7f), h * 0.12f, h * 0.05f)
        if (ember) softBlob(blob, Color(0xFFFF641C).copy(alpha = 0.55f), h * 0.26f)
        if (w < h * 1.6f) {
            val m = minOf(w, h); val e = m * 0.05f; val c = (m + 2 * e) * 0.27f
            val s = (square.height * 0.27f).roundToInt()
            nine(square, -e, -e, w + 2 * e, h + 2 * e, s, s, c, c, filter)
        } else {
            val ey = h * 0.09f; val ex = h * 0.04f; val s = (wide.height * 170f / 439f).roundToInt()
            nine(wide, -ex, -ey, w + 2 * ex, h + 2 * ey, s, 0, s * (h + 2 * ey) / wide.height, 0f, filter)
        }
    }
}

/**
 * Zapuštěné místo v desce okna: jen ztmavené, se stínem nahoře a slabým odleskem dole, bez rámečku.
 * Rámeček na každém prvku dělal na telefonu z oken šum – kov má jen okno samo a tlačítka.
 */
internal fun Modifier.calmTray(alpha: Float = 0.36f): Modifier = drawBehind { drawTray(Color.Black.copy(alpha = alpha), null) }

private fun DrawScope.drawTray(fill: Color, glow: Color?) {
    val r = CornerRadius(4.dp.toPx())
    drawRoundRect(fill, cornerRadius = r)
    if (glow != null) drawRoundRect(glow.copy(alpha = 0.55f), cornerRadius = r)
    drawRoundRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.4f), Color.Transparent), endY = 5.dp.toPx()), cornerRadius = r)
    drawLine(Color(0x26FFDCA0), Offset(r.x, size.height), Offset(size.width - r.x, size.height), 1.dp.toPx())
}

/** Prázdné místo na kartu (odhazovací balíček, dobraný balíček): prohlubeň ve ztlumeném kovovém rámečku. */
@Composable
internal fun EmptyCardSlot(modifier: Modifier) =
    Box(modifier.graphicsLayer { alpha = 0.6f }.calmTray(0.5f).forgedEdge())

/** Vtlačené textové pole. */
internal fun Modifier.forgedField(): Modifier = calmTray(0.5f)

/**
 * Rám s pevnou tloušťkou kreslený nad obsahem: rohy se neroztahují a hrany se skládají ze
 * zrcadlených dílů, takže se praskliny v kovu na širokém panelu nerozmažou do čar.
 * [corner] = velikost rohu na obrazovce, [share] = podíl rohu v textuře, [out] = přesah ven.
 */
private fun DrawScope.forgedFrame(bmp: ImageBitmap, share: Float, cornerPx: Float, out: Float, filter: ColorFilter? = null) {
    val corner = minOf(cornerPx, (size.minDimension + 2 * out) * 0.45f)   // nízká destička: rohy se zmenší, ať se nepřekryjí
    val s = bmp.width; val c = (s * share).roundToInt(); val mid = s - 2 * c
    val cd = corner.roundToInt()
    val l = (-out).roundToInt(); val t = l
    val r = (size.width + out).roundToInt(); val b = (size.height + out).roundToInt()
    if (r - l < 2 * cd || b - t < 2 * cd) return
    for ((sx, dx) in listOf(0 to l, s - c to r - cd)) for ((sy, dy) in listOf(0 to t, s - c to b - cd))
        drawImage(bmp, IntOffset(sx, sy), IntSize(c, c), IntOffset(dx, dy), IntSize(cd, cd), colorFilter = filter)
    val tile = mid * corner / c
    fun edge(from: Int, to: Int, draw: (Int, Int, Boolean) -> Unit) {
        val n = ((to - from) / tile).roundToInt().coerceAtLeast(1)
        for (i in 0 until n) {
            val a = from + (to - from) * i / n; val e = from + (to - from) * (i + 1) / n
            if (e > a) draw(a, e - a, i % 2 == 1)
        }
    }
    for ((sy, dy) in listOf(0 to t, s - c to b - cd)) edge(l + cd, r - cd) { a, len, flip ->
        scale(if (flip) -1f else 1f, 1f, Offset(a + len / 2f, 0f)) {
            drawImage(bmp, IntOffset(c, sy), IntSize(mid, c), IntOffset(a, dy), IntSize(len, cd), colorFilter = filter)
        }
    }
    for ((sx, dx) in listOf(0 to l, s - c to r - cd)) edge(t + cd, b - cd) { a, len, flip ->
        scale(1f, if (flip) -1f else 1f, Offset(0f, a + len / 2f)) {
            drawImage(bmp, IntOffset(sx, c), IntSize(c, mid), IntOffset(dx, a), IntSize(cd, len), colorFilter = filter)
        }
    }
}

/** Rozsvícení kovu rámu barvou (vybraný balíček, zapnutá akce). */
private fun metalLight(color: Color?): ColorFilter? = color?.let { ColorFilter.lighting(Color.White, it) }

/** Kov prohřátý žárem – vybraná nebo zapnutá destička. */
internal val ForgedWarm = Color(0xFF6A3C10)

/**
 * Panel: tmavá deska v kovaném rámu s drápy v rozích. Rám zabere ~5 dp dovnitř a 2 dp ven.
 * [tint] = kresba na desku pod rámem (nádech barvou).
 */
@Composable
internal fun Modifier.forgedPanel(alpha: Float = 0.94f, tint: (DrawScope.() -> Unit)? = null): Modifier {
    val frame = forgedBitmap(R.drawable.ram_drapy)
    return this.obsidianSurface(2.dp, Color(0xFF1E1916), Color(0xFF100D0B), alpha).drawBehind { tint?.invoke(this); forgedFrame(frame, 0.27f, 17.dp.toPx(), 2.dp.toPx()) }
}

/** Tichý kovový rámeček bez drápů (řádky seznamu, dlaždice uvnitř panelu); kreslí se přes obsah. */
@Composable
internal fun Modifier.forgedEdge(light: Color? = null): Modifier {
    val frame = forgedBitmap(R.drawable.ram_tichy)
    return drawWithContent { drawContent(); forgedFrame(frame, 0.2f, 5.dp.toPx(), 0f, metalLight(light)) }
}

/** Odsazení výplně pod [forgedClaws]: lišta rámu leží 3–8 dp od kraje (na kraj sahají jen drápy), výplň musí končit pod ní. */
internal val CLAWS_INSET = 4.dp

/** Rám s drápy přes vlastní výplň (dlaždice s texturou); nepřesahuje ven, takže snese ořez. Výplň odsadit o [CLAWS_INSET]. */
@Composable
internal fun Modifier.forgedClaws(light: Color? = null): Modifier {
    val frame = forgedBitmap(R.drawable.ram_drapy)
    return drawWithContent { drawContent(); forgedFrame(frame, 0.27f, 15.dp.toPx(), 0f, metalLight(light)) }
}

/** Pruh z desky oken (mulligan_bronz) v tenkém kovovém rámečku – společný podklad skupiny filtrů. */
@Composable
internal fun Modifier.bronzeStrip(): Modifier {
    val fill = forgedBitmap(R.drawable.mulligan_bronz)
    return this.drawBehind {
        val w = size.width.roundToInt(); val h = size.height.roundToInt()
        if (w <= 0 || h <= 0) return@drawBehind
        // stejné zvětšení u krátkých i dlouhých pruhů, ať má malba všude stejné zrno
        val k  = maxOf(size.width / fill.width, 0.15f * density)
        val sw = (w / k).roundToInt().coerceIn(1, fill.width); val sh = (h / k).roundToInt().coerceIn(1, fill.height / 2)
        drawImage(fill, IntOffset((fill.width - sw) / 2, fill.height / 3), IntSize(sw, sh), IntOffset.Zero, IntSize(w, h))
        drawRect(Brush.verticalGradient(listOf(Color(0x66000000), Color(0x14000000), Color(0x59000000))))
    }.forgedEdge()
}

/** Tah štětcem pod zprávou: [right] = bronzová malba od pravého kraje, jinak tmavý kámen od levého; druhý konec se rozplyne. */
@Composable
internal fun Modifier.paintedStroke(right: Boolean): Modifier {
    val fill = forgedBitmap(R.drawable.mulligan_bronz)
    return drawWithCache {
        val w = size.width; val h = size.height
        val fade = minOf(72.dp.toPx(), w * 0.6f) / w; val soft = minOf(3.dp.toPx() / h, 0.3f)
        val side = if (right) Brush.horizontalGradient(0f to Color.Transparent, fade to Color.Black, endX = w)
                   else Brush.horizontalGradient(1f - fade to Color.Black, 1f to Color.Transparent, endX = w)
        val rows = Brush.verticalGradient(0f to Color.Transparent, soft to Color.Black, 1f - soft to Color.Black, 1f to Color.Transparent, endY = h)
        val k = maxOf(w / fill.width, h / (fill.height / 2f), 0.3f * density)
        val part = IntSize((w / k).roundToInt().coerceIn(1, fill.width), (h / k).roundToInt().coerceIn(1, fill.height / 2))
        onDrawBehind {
            drawContext.canvas.saveLayer(Rect(Offset.Zero, size), Paint())
            if (right) {
                drawImage(fill, IntOffset((fill.width - part.width) / 2, fill.height / 3), part, IntOffset.Zero, IntSize(w.roundToInt(), h.roundToInt()), colorFilter = ColorFilter.lighting(Color(0xFFE0B98C), Color(0xFF1C1006)))
            } else drawRect(Color(0xC40A0807))
            drawRect(side, blendMode = BlendMode.DstIn); drawRect(rows, blendMode = BlendMode.DstIn)
            drawContext.canvas.restore()
        }
    }
}

/** Malá destička (štítek, počítadlo, jmenovka): tmavá ploška bez rámečku; [light] = nádech zapnuté položky. */
internal fun Modifier.forgedPlate(light: Color? = null): Modifier = drawBehind { drawTray(Color(0xEB120E0C), light) }

/** Čtvercový portrét v kovovém rámečku. */
@Composable
internal fun Modifier.portraitFrame(light: Color? = null): Modifier =
    this.obsidianSurface(2.dp, alpha = 0.97f, sheen = false).forgedEdge(light)

/** Kresba kamene jako nekonečná (bezešvá) plocha v pevném měřítku: 1 díl textury = 190 dp. */
@Composable
internal fun rememberStone(): ShaderBrush {
    val bmp = forgedBitmap(R.drawable.kov_kamen); val density = LocalDensity.current.density
    return remember(bmp, density) {
        ShaderBrush(ImageShader(bmp, TileMode.Repeated, TileMode.Repeated).apply {
            setLocalMatrix(android.graphics.Matrix().apply { val k = 190f * density / bmp.width; setScale(k, k) })
        })
    }
}

/** Kovaný kroužek ([kov_krouzek] i s kamenným středem, [kov_prsten] dutý); drápy přesahují o 9 %. */
internal fun DrawScope.drawForgedDisc(bmp: ImageBitmap, grow: Float = 1.18f, filter: ColorFilter? = null) {
    val d = (size.minDimension * grow).roundToInt()
    drawImage(bmp, dstOffset = IntOffset(((size.width - d) / 2).roundToInt(), ((size.height - d) / 2).roundToInt()), dstSize = IntSize(d, d), colorFilter = filter)
}

/** Medailon pod číslo nebo ikonu: hladký bronzový kroužek s tmavým středem (kovaný se v malém slil). */
internal fun Modifier.forgedDisc(color: Color? = null): Modifier = drawBehind {
    val r = size.minDimension / 2; val ri = r - 1.5.dp.toPx()
    drawCircle(Color.Black.copy(alpha = 0.8f), r)
    if (color == null) {
        drawCircle(Brush.verticalGradient(listOf(BronzeLight, BronzeDark)), r - 0.5f)
        drawCircle(Brush.verticalGradient(listOf(Color(0xFF221C1E), Color(0xFF0C0A0C))), ri)
    } else {
        // kámen v barvě suroviny: nahoře světlejší, dole tmavý, aby bílé číslo zůstalo čitelné
        drawCircle(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.35f), lerp(color, Color.Black, 0.45f))), r - 0.5f)
        drawCircle(Brush.verticalGradient(listOf(lerp(color, Color.Black, 0.28f), lerp(color, Color.Black, 0.68f))), ri)
    }
}

/** Dutý kovaný kroužek přes okraj kulatého portrétu. Patří PŘED ořez (clip) – přesahuje. */
@Composable
internal fun Modifier.forgedHoop(light: Color? = null): Modifier {
    val bmp = forgedBitmap(R.drawable.kov_prsten)
    return drawWithContent { drawContent(); drawForgedDisc(bmp, 1.36f, metalLight(light)) }
}

/** Štítek na kartě nebo v logu (ikona stavu): tmavý kámen, kov rámečku dostane nádech barvy významu. */
@Composable
internal fun Modifier.forgedTag(color: Color): Modifier =
    portraitFrame(Color(color.red * 0.3f, color.green * 0.3f, color.blue * 0.3f))

/** Měkká záře kolem desky (doporučené tlačítko, vybraná položka). [strength] se čte až při kreslení. */
@Composable
internal fun Modifier.forgedGlow(color: Color, spread: Dp = 10.dp, strength: () -> Float = { 1f }): Modifier {
    val blob = forgedBitmap(R.drawable.btn_svit)
    return drawBehind {
        val a = (color.alpha * strength()).coerceIn(0f, 1f)
        if (a > 0.01f) softBlob(blob, color.copy(alpha = a), spread.toPx())
    }
}

/** Barva s malovanou kresbou žhavého krystalu ([kov_pruh]) – výplně ukazatelů a sloupců grafu. */
internal fun DrawScope.drawVein(bmp: ImageBitmap, color: Color, at: Offset, area: Size) {
    if (area.width < 1f || area.height < 1f) return
    drawRect(color, at, area)
    val band = 16.dp.toPx()   // výška pruhu kresby; na tenkém ukazateli je vidět jen její střed
    val step = band * bmp.width / bmp.height
    clipRect(at.x, at.y, at.x + area.width, at.y + area.height) {
        var y = at.y + minOf(0f, (area.height - band) / 2); var row = 0
        while (y < at.y + area.height) {
            var x = at.x - if (row % 2 == 1) step * 0.43f else 0f
            while (x < at.x + area.width) {
                drawImage(bmp, dstOffset = IntOffset(x.roundToInt(), y.roundToInt()), dstSize = IntSize(step.roundToInt() + 1, band.roundToInt() + 1))
                x += step
            }
            y += band; row++
        }
    }
}

/** Ukazatel (zkušenosti, postup, suroviny): tmavá drážka a hladká výplň [color]. */
internal fun Modifier.forgedGauge(color: Color, fraction: () -> Float): Modifier =
    drawBehind { drawGauge(color, 0f, fraction().coerceIn(0f, 1f)) }

/** Výplň drážky od [from] do [to] (podíl délky); [vertical] = svislá lišta. */
internal fun DrawScope.drawGauge(color: Color, from: Float, to: Float, vertical: Boolean = false) {
    val r = CornerRadius(size.minDimension / 2)
    drawRoundRect(Color.Black.copy(alpha = 0.6f), cornerRadius = r)
    if (to <= from) return
    val shades = listOf(lerp(color, Color.White, 0.18f), lerp(color, Color.Black, 0.3f))
    if (vertical) drawRoundRect(Brush.horizontalGradient(shades), Offset(1f, size.height * from + 1f), Size(size.width - 2f, (size.height * (to - from) - 2f).coerceAtLeast(1f)), r)
    else drawRoundRect(Brush.verticalGradient(shades), Offset(size.width * from + 1f, 1f), Size((size.width * (to - from) - 2f).coerceAtLeast(1f), size.height - 2f), r)
}

/** Obsah, který se do šířky nevejde, se celý zmenší (místo tří teček). */
internal fun Modifier.shrinkToWidth(min: Float = 0f): Modifier = layout { measurable, constraints ->
    val limit = if (min > 0f && constraints.hasBoundedWidth) (constraints.maxWidth / min).toInt() else Constraints.Infinity
    val p = measurable.measure(Constraints(maxWidth = limit, maxHeight = constraints.maxHeight))
    val k = if (constraints.hasBoundedWidth && p.width > constraints.maxWidth) constraints.maxWidth / p.width.toFloat() else 1f
    val w = (p.width * k).roundToInt().coerceIn(constraints.minWidth, constraints.maxWidth)
    val h = p.height.coerceIn(constraints.minHeight, constraints.maxHeight)
    layout(w, h) {
        p.placeWithLayer((w - p.width) / 2, (h - p.height) / 2) { scaleX = k; scaleY = k }
    }
}

/**
 * Popisek tlačítka se zlatým přechodem a tmavým stínem. Stín je zvláštní text pod ním: stín
 * z TextStyle by u textu s přechodem převzal jeho barvu a kolem písmen by byl oranžový opar.
 */
@Composable
internal fun ForgedText(text: String, style: TextStyle, brush: Brush) {
    Box {
        Text(text, maxLines = 1, softWrap = false, modifier = Modifier.clearAndSetSemantics {},
            style = style.copy(color = Color.Black, shadow = Shadow(Color.Black, Offset(0f, 2.5f), 5f)))
        Text(text, maxLines = 1, softWrap = false, style = style.copy(brush = brush))
    }
}

/** Kovaný hrot – šipka zpět / listování. */
@Composable
internal fun ForgedArrow(left: Boolean, brush: Brush, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        fun x(f: Float) = if (left) w * f else w * (1 - f)
        val p = Path().apply { moveTo(x(0f), h / 2); lineTo(x(1f), 0f); lineTo(x(0.72f), h / 2); lineTo(x(1f), h); close() }
        translateDraw(0f, h * 0.12f) { drawPath(p, Color.Black.copy(alpha = 0.75f)) }
        drawPath(p, brush)
    }
}

private inline fun DrawScope.translateDraw(x: Float, y: Float, block: DrawScope.() -> Unit) {
    drawContext.transform.translate(x, y); block(); drawContext.transform.translate(-x, -y)
}
