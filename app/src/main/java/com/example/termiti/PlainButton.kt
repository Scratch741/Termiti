package com.example.termiti

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.paint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Podklad z textury plain_button* bez deformace rohů.
 *
 * FillBounds roztáhne celou texturu do tvaru prvku – plain_button (297×107) na tlačítku
 * 190×28 dp má pak rohové ozdoby s nýty dvakrát širší než vyšší. Tady se textura kreslí
 * devítidílně: čtyři rohy v jednom měřítku (podle výšky prvku), natahují se jen rovné hrany
 * a střed. Když je prvek užší než dva rohy, měřítko se řídí šířkou a natahuje se svislý střed.
 *
 * Rozměry prvku určuje dál neviditelný paint() – tlačítka bez vlastní velikosti se odjakživa
 * měří podle textury, takže se rozložení obrazovek nemění, jen vykreslení.
 */
@Composable
fun Modifier.buttonTexture(
    @DrawableRes res: Int,
    colorFilter: ColorFilter? = null,
    alpha: Float = 1f
): Modifier {
    val bmp = ImageBitmap.imageResource(res)
    return paint(painterResource(res), contentScale = ContentScale.FillBounds, alpha = 0f).drawBehind {
        val w = size.width.roundToInt(); val h = size.height.roundToInt()
        if (w <= 0 || h <= 0) return@drawBehind
        // Roh = čtverec 40/107 výšky textury (ozdoba s nýtem sahá ~36 px od kraje)
        val c  = (bmp.height * 40f / 107f).roundToInt()
        val s  = minOf(size.height / bmp.height, size.width / (2f * c))
        val cd = (c * s).roundToInt().coerceAtMost(minOf(w, h) / 2)
        val srcX = intArrayOf(0, c, bmp.width - c, bmp.width)
        val srcY = intArrayOf(0, c, bmp.height - c, bmp.height)
        val dstX = intArrayOf(0, cd, w - cd, w)
        val dstY = intArrayOf(0, cd, h - cd, h)
        for (iy in 0..2) for (ix in 0..2) {
            val dw = dstX[ix + 1] - dstX[ix]; val dh = dstY[iy + 1] - dstY[iy]
            if (dw <= 0 || dh <= 0) continue
            drawImage(
                image       = bmp,
                srcOffset   = IntOffset(srcX[ix], srcY[iy]),
                srcSize     = IntSize(srcX[ix + 1] - srcX[ix], srcY[iy + 1] - srcY[iy]),
                dstOffset   = IntOffset(dstX[ix], dstY[iy]),
                dstSize     = IntSize(dw, dh),
                alpha       = alpha,
                colorFilter = colorFilter
            )
        }
    }
}

/**
 * Pozadí panelu z textury rámu (dialog_frame) bez deformace a bez ořezu rohů.
 *
 * Devítidílně jako [buttonTexture], ale rohy mají pevnou velikost [corner] nezávisle na
 * velikosti panelu a výřez rohu v textuře je [srcCornerPx] px – rám tak vypadá stejně na
 * malém i velkém panelu (ContentScale.Crop dřív u jiných poměrů stran usekl rohové ozdoby).
 */
@Composable
fun Modifier.frameTexture(
    @DrawableRes res: Int,
    srcCornerPx: Int,
    corner: Dp
): Modifier {
    val bmp = ImageBitmap.imageResource(res)
    return drawBehind {
        val w = size.width.roundToInt(); val h = size.height.roundToInt()
        if (w <= 0 || h <= 0) return@drawBehind
        val c  = srcCornerPx.coerceAtMost(minOf(bmp.width, bmp.height) / 2)
        val cd = corner.toPx().roundToInt().coerceAtMost(minOf(w, h) / 2)
        val srcX = intArrayOf(0, c, bmp.width - c, bmp.width)
        val srcY = intArrayOf(0, c, bmp.height - c, bmp.height)
        val dstX = intArrayOf(0, cd, w - cd, w)
        val dstY = intArrayOf(0, cd, h - cd, h)
        for (iy in 0..2) for (ix in 0..2) {
            val dw = dstX[ix + 1] - dstX[ix]; val dh = dstY[iy + 1] - dstY[iy]
            if (dw <= 0 || dh <= 0) continue
            drawImage(
                image     = bmp,
                srcOffset = IntOffset(srcX[ix], srcY[iy]),
                srcSize   = IntSize(srcX[ix + 1] - srcX[ix], srcY[iy + 1] - srcY[iy]),
                dstOffset = IntOffset(dstX[ix], dstY[iy]),
                dstSize   = IntSize(dw, dh)
            )
        }
    }
}

/**
 * Rám jako [frameTexture], ale s vlastní výplní uprostřed: [fillRes] se kreslí POD rám
 * ořezem na poměr plochy (ContentScale.Crop), takže se jeho textura neroztahuje jako střed
 * devítidílného rámu. [frameRes] musí mít průhledný střed (dialog_frame_open).
 * [fillInset] = odsazení výplně od okraje panelu jako zlomek rohu; výplň musí sahat pod
 * vnitřní lem rámu (u dialog_frame začíná otvor ~0,29 rohu shora a ~0,48 rohu z boku).
 */
@Composable
fun Modifier.frameTextureFilled(
    @DrawableRes frameRes: Int,
    @DrawableRes fillRes: Int,
    srcCornerPx: Int,
    corner: Dp,
    fillInset: Float = 0.22f
): Modifier {
    val fill = ImageBitmap.imageResource(fillRes)
    return drawBehind {
        val ins = corner.toPx() * fillInset
        val dw = size.width - 2 * ins; val dh = size.height - 2 * ins
        if (dw <= 1f || dh <= 1f) return@drawBehind
        val k  = maxOf(dw / fill.width, dh / fill.height)
        val sw = (dw / k).roundToInt().coerceIn(1, fill.width)
        val sh = (dh / k).roundToInt().coerceIn(1, fill.height)
        drawImage(
            image     = fill,
            srcOffset = IntOffset((fill.width - sw) / 2, (fill.height - sh) / 2),
            srcSize   = IntSize(sw, sh),
            dstOffset = IntOffset(ins.roundToInt(), ins.roundToInt()),
            dstSize   = IntSize(dw.roundToInt(), dh.roundToInt())
        )
    }.frameTexture(frameRes, srcCornerPx, corner)
}

/**
 * Společný rám dialogů: začernalý bronz s gotickými rohy (návrh UI 2026-11-21) a uvnitř
 * malovaná béžovo-bronzová deska s runami (mulligan_bronz) – stejná jako u mulliganu.
 * Rohy 40 dp → boční lem ~22 dp, horní ~14 dp; obsah dialogu proto potřebuje odsazení
 * aspoň ~22 dp do stran a ~16 dp dolů. Nahoru jen [DialogTitleTop]: deska s nadpisem
 * leží přímo na horním lemu rámu (viz [DialogPanel]).
 */
@Composable
fun Modifier.dialogFrame(corner: Dp = 40.dp): Modifier =
    frameTextureFilled(R.drawable.dialog_frame_open, R.drawable.mulligan_bronz, srcCornerPx = 170, corner = corner)

/**
 * Horní odsazení obsahu dialogu, jehož prvním prvkem je [DialogTitle]. Deska nadpisu tak
 * začíná těsně pod horní hranou rámu a překrývá jeho horní lem – splývá s rámem jako
 * v návrhu (po_dialog.jpg), místo aby visela jako tlačítko uprostřed pergamenu.
 */
internal val DialogTitleTop = 3.dp

/** Stín textů na bronzové desce dialogů – na malované desce s runami by světlý text splýval. */
internal val DialogTextShadow = Shadow(Color.Black.copy(alpha = 0.9f), Offset(0f, 2f), 6f)

/**
 * Panel dialogu: rám [dialogFrame], obsah na střed, nahoře odsazení jen [DialogTitleTop]
 * (první prvek má být [DialogTitle]) a všem textům bez vlastního stylu přidá [DialogTextShadow].
 */
@Composable
internal fun DialogPanel(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 28.dp,
    bottomPadding: Dp = 22.dp,
    corner: Dp = 40.dp,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .dialogFrame(corner)
            .padding(start = horizontalPadding, end = horizontalPadding, top = DialogTitleTop, bottom = bottomPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = verticalArrangement
    ) {
        val scope = this
        CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.merge(TextStyle(shadow = DialogTextShadow))) {
            scope.content()
        }
    }
}

/**
 * Nadpis dialogu na kamenné desce s gotickými konci (dialog_title_plaque). Deska se natahuje
 * jen uprostřed (konce mají pevnou velikost), takže pojme krátký i dlouhý nadpis.
 * Patří na horní lem rámu (odsazení [DialogTitleTop]); měkký stín pod deskou ji usadí
 * do rámu, aby nepůsobila jako samostatné tlačítko položené na pergamenu.
 */
@Composable
internal fun DialogTitle(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 22.sp,
    gradient: List<Color> = TitleGold
) {
    // Třídílně: levý a pravý konec (165 px textury) se jen škálují podle výšky desky,
    // natahuje se pouze rovný střed – konce s ozdobami a oválným lícem zůstanou celé.
    val bmp = ImageBitmap.imageResource(R.drawable.dialog_title_plaque)
    Box(
        modifier = modifier
            .widthIn(min = 228.dp)
            .height(52.dp)
            .drawBehind {
                // Vržený stín pod deskou (desku „nese“ rám, ne pergamen pod ní)
                val sh = 12.dp.toPx()
                drawRect(
                    brush   = Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.55f), 1f to Color.Transparent,
                        startY = size.height * 0.80f, endY = size.height * 0.80f + sh
                    ),
                    topLeft = Offset(size.height * 0.45f, size.height * 0.80f),
                    size    = Size(size.width - size.height * 0.9f, sh)
                )
            }
            .drawBehind {
                val w = size.width.roundToInt(); val h = size.height.roundToInt()
                if (w <= 0 || h <= 0) return@drawBehind
                val cap  = 165
                val capD = (cap * h / bmp.height.toFloat()).roundToInt().coerceAtMost(w / 2)
                val srcX = intArrayOf(0, cap, bmp.width - cap, bmp.width)
                val dstX = intArrayOf(0, capD, w - capD, w)
                for (i in 0..2) {
                    val dw = dstX[i + 1] - dstX[i]
                    if (dw <= 0) continue
                    drawImage(
                        image     = bmp,
                        srcOffset = IntOffset(srcX[i], 0),
                        srcSize   = IntSize(srcX[i + 1] - srcX[i], bmp.height),
                        dstOffset = IntOffset(dstX[i], 0),
                        dstSize   = IntSize(dw, h)
                    )
                }
            }
            .padding(horizontal = 36.dp),
        contentAlignment = Alignment.Center
    ) {
        CampaignTitle(text, fontSize = fontSize, gradient = gradient, modifier = Modifier.offset(y = titleShift(text, fontSize.value).dp).padding(top = 2.dp).shrinkToWidth())
    }
}

/** Háčky a čárky táhnou nadpis nahoru – posun, po kterém má písmo i s nimi na desce nad sebou a pod sebou stejně místa. */
private fun titleShift(text: String, size: Float): Float {
    val accents = java.text.Normalizer.normalize(text.uppercase(), java.text.Normalizer.Form.NFD).any { it in '\u0300'..'\u036F' }
    return -0.9f - 0.048f * (26f - size) + if (accents) 0.095f * size else 0f
}

/** Ztlumený text na pergamenu rámu dialogu (TextMuted je tam málo čitelný). */
internal val DialogTextMuted = Color(0xFFC9B48A)


