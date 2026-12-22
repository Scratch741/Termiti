package com.example.termiti

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/** Barvy světla zpod karty – teplé a tlumené, žádná neonová čára kolem okraje. */
internal object CardLight {
    val Playable  = Color(0xFFD6A054)
    val Combo     = Color(0xFFFF8C34)
    val Condition = Color(0xFF78BE6E)
    val Morph     = Color(0xFF9C62DC)
    val Discard   = Color(0xFFD23A2C)
    val Core      = Color(0xFFFFECC8)
}

/** Textury (tools/ohraniceni_textury.py) se dekódují jednou pro celou hru, ne pro každou kartu zvlášť. */
private val textures = HashMap<Int, ImageBitmap>()
internal fun sharedTexture(context: Context, resId: Int): ImageBitmap = textures.getOrPut(resId) {
    BitmapFactory.decodeResource(context.resources, resId, BitmapFactory.Options().apply { inScaled = false }).asImageBitmap()
}
@Composable
internal fun rememberSharedTexture(resId: Int): ImageBitmap {
    val context = LocalContext.current.applicationContext
    return remember(resId) { sharedTexture(context, resId) }
}

/** Okraj záře kolem karty (podíl šířky karty) – stejný jako v textuře card_glow. */
private const val GLOW_MARGIN = 0.16f

/**
 * Nerovné světlo zpod karty. Patří PŘED ořez karty (clip). [strength] se čte až při kreslení,
 * takže pulzování kartu nepřekomponovává. [flow] (0..2π, dokola) světlo jemně přelévá po obvodu.
 */
@Composable
internal fun Modifier.cardGlow(color: Color, flow: (() -> Float)? = null, strength: () -> Float = { 1f }): Modifier {
    val glow = rememberSharedTexture(R.drawable.card_glow)
    val core = rememberSharedTexture(R.drawable.card_glow_core)
    return this.drawBehind {
        val a = (strength() * color.alpha).coerceIn(0f, 1f)
        if (a <= 0.01f) return@drawBehind
        val tint = ColorFilter.tint(color.copy(alpha = 1f)); val hot = ColorFilter.tint(CardLight.Core)
        val m = (size.width * GLOW_MARGIN).roundToInt()
        val at = IntOffset(-m, -m); val sz = IntSize(size.width.roundToInt() + 2 * m, size.height.roundToInt() + 2 * m)
        if (flow == null) {
            drawImage(glow, dstOffset = at, dstSize = sz, alpha = a, colorFilter = tint)
        } else {
            // Nerovná záře ve čtyřech zrcadleních po obvodu. Svítí vždy jen dvě sousední a plynule si předávají
            // sílu (cos² + sin² = 1), takže světlo obíhá kolem karty bez skoků.
            val t = flow()
            val quarter = (Math.PI / 2).toFloat()
            val turn = t / quarter
            val k = floor(turn).toInt()
            val w = sin((turn - k) * quarter).let { it * it }
            // Dýchání okraje jde přes měřítko (zlomky pixelu), ne přes zaokrouhlenou velikost – ta poskakovala
            val grow = 1f + .012f * sin(t)
            fun light(side: Int, alpha: Float) {
                val q = side.mod(4)
                scale(if (q == 1 || q == 2) -grow else grow, if (q >= 2) -grow else grow) {
                    drawImage(glow, dstOffset = at, dstSize = sz, alpha = alpha.coerceIn(0f, 1f), colorFilter = tint)
                }
            }
            // Dvě průsvitné vrstvy přes sebe kryjí méně než jejich součet → spodní se o to zesílí
            light(k, a * (1f - w) / (1f - .6f * a * w))
            light(k + 1, a * w)
        }
        drawImage(core, dstOffset = at, dstSize = sz, alpha = a, colorFilter = hot)
    }
}

/** Tenký poloprůhledný proužek v barvě světla přímo na hraně karty: světlo do ní přechází plynule. Patří ZA ořez. */
internal fun Modifier.cardRim(color: Color, corner: Dp, strength: () -> Float = { 1f }): Modifier = drawWithContent {
    drawContent()
    val a = (strength() * color.alpha).coerceIn(0f, 1f) * .45f
    val w = 1.dp.toPx()
    if (a > .01f) drawRoundRect(color.copy(alpha = a), Offset(w / 2, w / 2), Size(size.width - w, size.height - w),
        CornerRadius(corner.toPx() - w / 2), Stroke(w))
}

/** Barva světla karty v ruce (null = nesvítí): fialová proměnlivá, oranžová Combo, zelená splněná podmínka, zlatá hratelná. */
internal fun handLight(card: Card, canPlay: Boolean, conditionMet: Boolean?): Color? = when {
    card.isMorphing                    -> CardLight.Morph
    !canPlay                           -> null
    card.isCombo                       -> CardLight.Combo
    conditionMet == true               -> CardLight.Condition
    else                               -> CardLight.Playable
}

/** Proměnlivá karta (Zrcadlo, Klon, Shapeshifter) – i po přeměně a online, kde efekty chybí (localizationId). */
internal val Card.isMorphing: Boolean get() = isShapeShifterInstance() ||
    effects.any { it is CardEffect.Mirror || it is CardEffect.Clone } || localizationId == "__mirror__" || localizationId == "__clone__"
