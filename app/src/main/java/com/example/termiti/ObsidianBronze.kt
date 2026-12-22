package com.example.termiti

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.translate
import kotlinx.coroutines.launch
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Styl „Obsidián a bronz" (Tvorba balíčku, návrh design/ui_redesign/deck/obsidian_bronz.png):
 * tmavý kámen, kovaný bronz a zlatavé popisky. Od 0.10.14 jsou plochy, oddělovače a medailony
 * malované textury (tools/tlacitka.py), kovové rámy a drobnosti jsou v ForgedUi.kt.
 */

internal val ObsTop      = Color(0xFF1A161A)
internal val ObsBottom   = Color(0xFF0C0A0D)
internal val BronzeLight = Color(0xFFDEB270)
internal val Bronze      = Color(0xFFA87A40)
internal val BronzeDark  = Color(0xFF604222)
/** Zlatavý text na obsidiánu (nadpisy, popisky tlačítek). */
internal val BronzeText  = Color(0xFFE2BC76)
internal val ObsText      = Color(0xFFEADEC8)
internal val ObsTextMuted = Color(0xFF968874)

/** Cinzel SemiBold – římské verzálky pro nadpisy a tlačítka v tomto stylu. */
@OptIn(ExperimentalTextApi::class)
internal val ObsCinzel = FontFamily(
    Font(R.font.cinzel, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600)))
)

private fun Color.lit(k: Float) = Color(
    (red * k).coerceIn(0f, 1f), (green * k).coerceIn(0f, 1f), (blue * k).coerceIn(0f, 1f), alpha
)

/**
 * Plocha z tmavého kamene: svislý přechod a přes něj malovaná kresba (kov_kamen.webp – tahy štětce,
 * praskliny). Kresba má pevné měřítko a na různě velkých deskách je posunutá, ať nejsou stejné.
 */
@Composable
internal fun Modifier.obsidianSurface(
    radius: Dp = 6.dp,
    top: Color = ObsTop,
    bottom: Color = ObsBottom,
    alpha: Float = 0.94f,
    sheen: Boolean = true
): Modifier {
    val stone = rememberStone()
    return drawBehind {
        val r = CornerRadius(radius.toPx())
        drawRoundRect(Brush.verticalGradient(listOf(top.copy(alpha = alpha), bottom.copy(alpha = alpha))), cornerRadius = r)
        val ox = size.width * 0.37f + size.height * 0.61f; val oy = size.height * 0.83f
        translate(-ox, -oy) { drawRoundRect(stone, Offset(ox, oy), size, r, alpha = if (sheen) alpha else alpha * 0.8f) }
    }
}

/** Vodorovný oddělovač: bronzová linka mizející do stran, uprostřed kosočtverec. */
@Composable
internal fun BronzeDivider(modifier: Modifier = Modifier, alpha: Float = 0.8f) {
    Canvas(modifier.fillMaxWidth().height(8.dp)) { drawBronzeLine(size.width, size.height / 2, alpha) }
}

/** Bronzová linka od levého okraje do [length] ve výšce [y]. */
internal fun DrawScope.drawBronzeLine(length: Float, y: Float, alpha: Float = 0.8f) {
    val t = 1.dp.toPx(); val c = Bronze.copy(alpha = alpha)
    drawLine(Brush.horizontalGradient(listOf(Color.Transparent, c, c, Color.Transparent), endX = length), Offset(0f, y), Offset(length, y), t)
    drawLine(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f), Color.Transparent), endX = length),
        Offset(0f, y + t), Offset(length, y + t), 1f)
    drawDiamond(Offset(length / 2, y), 3.dp.toPx())
}

/** Svislý oddělovač (mezi katalogem a balíčkem). */
@Composable
internal fun BronzeDividerVertical(modifier: Modifier = Modifier, alpha: Float = 0.8f) {
    Canvas(modifier.fillMaxHeight().width(8.dp)) {
        val x = size.width / 2; val c = Bronze.copy(alpha = alpha)
        drawLine(Brush.verticalGradient(listOf(Color.Transparent, c, c, Color.Transparent)), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
        drawDiamond(Offset(x, size.height / 2), 3.dp.toPx())
    }
}

private fun DrawScope.drawDiamond(c: Offset, s: Float) {
    fun poly(k: Float) = Path().apply {
        moveTo(c.x, c.y - s * k); lineTo(c.x + s * k, c.y); lineTo(c.x, c.y + s * k); lineTo(c.x - s * k, c.y); close()
    }
    drawPath(poly(1f), BronzeDark)
    drawPath(poly(0.55f), BronzeLight)
}

/**
 * Kované tlačítko (viz [forged]): železný rám s drápy a kamenná deska. [primary] = deska rozžhavená
 * žárem (hlavní akce nebo zapnutá volba), vypnuté je vyhaslé. Text je verzálkami; když se nevejde,
 * zmenší se. Úvodní „←“ v textu se kreslí jako kovaný hrot.
 */
@Composable
internal fun ObsButton(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    @DrawableRes iconRes: Int? = null,
    fontSize: TextUnit = 10.sp,
    textColor: Color? = null,
    /** Odsazení textu do stran; 0 = malé čtvercové tlačítko se znakem. */
    paddingH: Dp = 8.dp,
    /** Volitelný drobný druhý řádek pod textem (např. číslo kola na tlačítku Konec tahu). */
    subText: String? = null,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by androidx.compose.animation.core.animateFloatAsState(
        if (pressed && enabled) 0.95f else 1f,
        androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 900f), label = "obsPress"
    )
    val brush = when {
        !enabled          -> androidx.compose.ui.graphics.SolidColor(ForgedOffText)
        textColor != null -> androidx.compose.ui.graphics.SolidColor(textColor)
        primary           -> ForgedEmberText
        else              -> ForgedGold
    }
    val back   = text.startsWith("←")
    Box(
        modifier
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .forged(if (!enabled) Forged.OFF else if (primary) Forged.EMBER else Forged.IDLE)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled
            ) { SoundManager.playMenuTap(); onClick() }
            // drápy a rám zaberou kraje – text nesmí až k nim
            .padding(horizontal = if (paddingH == 0.dp) 0.dp else paddingH.coerceAtLeast(9.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(Modifier.shrinkToWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (back) ForgedArrow(left = true, brush, Modifier.size(fontSize.value.dp * 0.62f, fontSize.value.dp * 0.8f))
                if (iconRes != null) Image(
                    painterResource(iconRes), null,
                    Modifier.size(fontSize.value.dp * 1.4f).alpha(if (enabled) 1f else 0.45f), contentScale = ContentScale.Fit
                )
                ForgedText(text.removePrefix("←").trim().uppercase(), obsLabelStyle(fontSize, Color.Unspecified), brush)
            }
            if (subText != null) Text(
                subText, maxLines = 1, softWrap = false,
                style = obsLabelStyle(fontSize * 0.68f, Color.Unspecified, 1.sp)
                    .copy(brush = brush, alpha = 0.8f, fontFamily = null, fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

/** Text Cinzelem bez horního/dolního odsazení písma (aby seděl přesně na střed). */
internal fun obsLabelStyle(fontSize: TextUnit, color: Color, letterSpacing: TextUnit = 0.5.sp) = TextStyle(
    color           = color,
    fontFamily      = ObsCinzel,
    fontWeight      = FontWeight.SemiBold,
    fontSize        = fontSize,
    letterSpacing   = letterSpacing,
    textAlign       = TextAlign.Center,
    platformStyle   = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)
)

/** Cena karty v bronzovém medailonu (seznam balíčku). */
@Composable
internal fun BronzeMedallion(label: String, size: Dp = 20.dp) {
    Box(
        Modifier.size(size).forgedDisc(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = TextStyle(
                color = ObsText, fontSize = (size.value * 0.5f).sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)
            )
        )
    }
}

/**
 * Medailon výměny karty (mulligan): kovaný bronzový prstenec, obsidiánový střed a dvě
 * zahnuté šipky do kruhu – kreslené, takže jsou přesně na středu (znak „⇄“ z písma nebyl).
 */
@Composable
internal fun SwapMedallion(size: Dp = 40.dp, modifier: Modifier = Modifier) {
    val disc = forgedBitmap(R.drawable.kov_krouzek)
    Canvas(modifier.size(size)) {
        val c = center
        val r = this.size.minDimension / 2 - 1.dp.toPx()
        // stín pod medailonem, kovaný kroužek a kamenný střed
        drawCircle(Color.Black.copy(alpha = 0.55f), r + 1.dp.toPx(), c + Offset(0f, 2.dp.toPx()))
        drawForgedDisc(disc)
        val ri = r * 0.76f

        // dvě šipky po kružnici, otočené o 180° – symbol výměny
        val ra  = ri * 0.52f
        val sw  = ri * 0.15f
        val head = ri * 0.30f
        fun arrow(start: Float, sweep: Float, color: Brush, shift: Offset) {
            val end = Math.toRadians((start + sweep).toDouble())
            drawArc(
                color, start, sweep - 14f, useCenter = false,
                topLeft = c - Offset(ra, ra) + shift, size = Size(ra * 2, ra * 2),
                style = Stroke(sw, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            )
            val p   = c + shift + Offset((ra * kotlin.math.cos(end)).toFloat(), (ra * kotlin.math.sin(end)).toFloat())
            val t   = Offset((-kotlin.math.sin(end)).toFloat(), kotlin.math.cos(end).toFloat())   // tečna po směru
            val n   = Offset(kotlin.math.cos(end).toFloat(), kotlin.math.sin(end).toFloat())      // radiála
            val tip = p + t * (head * 0.55f)
            val b1  = p - t * (head * 0.45f) + n * (head * 0.55f)
            val b2  = p - t * (head * 0.45f) - n * (head * 0.55f)
            drawPath(Path().apply { moveTo(tip.x, tip.y); lineTo(b1.x, b1.y); lineTo(b2.x, b2.y); close() }, color)
        }
        val shadow = Brush.linearGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Black.copy(alpha = 0.7f)))
        val metal  = Brush.verticalGradient(listOf(Color(0xFFF2D49A), BronzeLight, Bronze), startY = c.y - ra, endY = c.y + ra)
        val drop = Offset(0f, 1.2.dp.toPx())
        for ((brush, shift) in listOf(shadow to drop, metal to Offset.Zero)) {
            arrow(200f, 125f, brush, shift)
            arrow(20f, 125f, brush, shift)
        }
    }
}

/**
 * Křížek přes kartu vybranou k výměně (mulligan): malovaný ohnivý řez rudé magie
 * (mulligan_x.png, ComfyUI + darkmage) s měkkou rudou září pod ním. Při objevení se
 * „vrazí“ na kartu (zvětšený → skutečná velikost s lehkým zákmitem).
 * [centerY] = střed křížku jako podíl výšky karty (sedí v obrázku nad názvem).
 */
@Composable
internal fun MulliganCross(modifier: Modifier = Modifier, centerY: Float = 0.40f) {
    val scale = remember { androidx.compose.animation.core.Animatable(1.7f) }
    val alpha = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        launch { alpha.animateTo(1f, androidx.compose.animation.core.tween(110)) }
        scale.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.45f, stiffness = 800f))
    }
    BoxWithConstraints(modifier) {
        val side = maxWidth * 1.02f
        val cy   = maxHeight * centerY
        // záře
        Canvas(Modifier.matchParentSize()) {
            val c = Offset(size.width / 2, size.height * centerY)
            drawCircle(
                Brush.radialGradient(listOf(Color(0xCCD2321E).copy(alpha = 0.55f * alpha.value), Color.Transparent), center = c, radius = size.width * 0.55f),
                radius = size.width * 0.55f, center = c
            )
        }
        Image(
            painterResource(R.drawable.mulligan_x),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(side)
                .offset(x = (maxWidth - side) / 2, y = cy - side / 2)
                .graphicsLayer { scaleX = scale.value; scaleY = scale.value; this.alpha = alpha.value }
        )
    }
}
