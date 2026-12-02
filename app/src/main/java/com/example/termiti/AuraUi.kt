package com.example.termiti

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ============================================================
// AuraUi.kt – trvající efekty (aury) na bojišti, varianta C z design/ui_redesign/enchant:
// aura přímo na hradu (Neprůrazná magie = fialová kopule) + odznak s počtem zbývajících kol
// u panelu karet. Klepnutím na odznak se ukáže název, popis a zbývající kola.
// ============================================================

/** Karta, ze které aura pochází (art, název, popis) a barva jejího okraje. */
private data class AuraInfo(val cardId: String, val color: Color)

private fun auraInfo(kind: String): AuraInfo? = when (kind) {
    AURA_WARD       -> AuraInfo("156", Color(0xFFB48CFF))
    AURA_MASONS     -> AuraInfo("157", Color(0xFFD9A55B))
    AURA_CAMP       -> AuraInfo("158", Color(0xFFE0693A))
    AURA_BLOOD_MOON -> AuraInfo("C49", Color(0xFFE0303F))
    AURA_PLAGUE     -> AuraInfo("C50", Color(0xFF8FCB4A))
    else      -> null
}

/** Řada odznaků aur (max 3). [alignEnd] = zrcadlově u soupeře. */
@Composable
fun AuraBadges(auras: List<Aura>, modifier: Modifier = Modifier, alignEnd: Boolean = false) {
    val shown = auras.filter { it.turnsLeft > 0 && auraInfo(it.kind) != null }
    if (shown.isEmpty()) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp, if (alignEnd) Alignment.End else Alignment.Start)) {
        (if (alignEnd) shown.reversed() else shown).forEach { AuraBadge(it, alignEnd) }
    }
}

@Composable
private fun AuraBadge(aura: Aura, alignEnd: Boolean) {
    val info = auraInfo(aura.kind) ?: return
    val pres = CardPresentation.presentations[info.cardId]
    var open by remember { mutableStateOf(false) }
    val pulse by rememberInfiniteTransition(label = "aura").animateFloat(
        0.55f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "aura_pulse"
    )
    Box(
        Modifier
            .size(44.dp)
            .clickable(remember { MutableInteractionSource() }, indication = null) { open = !open }
    ) {
        Box(
            Modifier
                .size(40.dp)
                .align(Alignment.Center)
                .clip(CircleShape)
                .background(Color(0xFF120E14))
                .border(2.5.dp, info.color.copy(alpha = pulse), CircleShape)
        ) {
            val art = pres?.artResId
            if (art != null) Image(
                painterResource(art), contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.size(34.dp).align(Alignment.Center).clip(CircleShape)
            )
        }
        // Počet zbývajících kol
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 2.dp, y = 2.dp)
                .size(19.dp)
                .clip(CircleShape)
                .background(Color(0xFF0F0C0A))
                .border(1.dp, Color(0xFFE6C88C), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            // Bez písmového odsazení – jinak číslice sedí v kroužku níž než střed
            Text("${aura.turnsLeft}", textAlign = TextAlign.Center, style = TextStyle(
                color = Color(0xFFFFF0C8), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 12.sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)))
        }
        if (open) Popup(
            alignment = if (alignEnd) Alignment.TopEnd else Alignment.TopStart,
            offset = IntOffset(0, 130),
            onDismissRequest = { open = false }
        ) {
            val s = LocalStrings.current
            val name = LanguageManager.cardName(info.cardId, info.cardId)
            val desc = LanguageManager.cardDesc(info.cardId, pres?.description ?: "")
            Column(
                Modifier
                    .widthIn(max = 230.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xEE14100D))
                    .border(1.5.dp, Color(0xFFB08C50), RoundedCornerShape(8.dp))
                    .clickable { open = false }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(name, color = info.color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(desc.replace("\n", " "), color = Color(0xFFE6DCC8), fontSize = 11.sp)
                Text(s.auraTurnsLeft.format(aura.turnsLeft), color = Color(0xFFE6C88C), fontSize = 10.sp,
                    modifier = Modifier.padding(top = 3.dp))
                if (aura.kind != AURA_WARD) Text(s.auraKeyword, color = Color(0xFFB4A68C), fontSize = 10.sp)
            }
        }
    }
}

/**
 * Neprůrazná magie: přes hrad a hradbu se klene průsvitná fialová kopule s pomalu kroužícími
 * runami a pulzujícím okrajem. Kreslí se nad obsahem (stavbou), nic neblokuje.
 */
fun Modifier.wardDome(active: Boolean): Modifier = if (!active) this else composed {
    val t by rememberInfiniteTransition(label = "ward").animateFloat(
        0f, 1f, infiniteRepeatable(tween(4000, easing = LinearEasing)), label = "ward_t"
    )
    drawWithContent {
        drawContent()
        clipRect(left = -size.width, top = -size.height, right = size.width * 2, bottom = size.height) {
        val w = size.width; val h = size.height
        // Kupole roste od země (spodní hrana stavby) – spodní polovina elipsy se ořízne
        val c = Offset(w / 2f, h * 0.97f)
        val rx = w * 0.6f; val ry = h * 0.86f
        val pulse = 0.75f + 0.25f * sin(t * 2 * PI.toFloat() * 2)
        val topLeft = Offset(c.x - rx, c.y - ry)
        val sz = Size(rx * 2, ry * 2)
        // Výplň: světlejší u okraje (fresnel), střed skoro průhledný
        drawOval(
            Brush.radialGradient(
                0f to Color(0x00B48CFF), 0.72f to Color(0x22B48CFF), 1f to Color(0x66C8A8FF),
                center = c, radius = maxOf(rx, ry)
            ),
            topLeft, sz
        )
        drawOval(Color(0xFFD9C4FF).copy(alpha = 0.55f * pulse), topLeft, sz, style = Stroke(2.5.dp.toPx()))
        drawOval(Color(0xFF9A6BFF).copy(alpha = 0.35f * pulse), Offset(topLeft.x + 4.dp.toPx(), topLeft.y + 4.dp.toPx()),
            Size(sz.width - 8.dp.toPx(), sz.height - 8.dp.toPx()), style = Stroke(5.dp.toPx()))
        // Runy kroužící po okraji kopule (jen horní polovina, kde je kopule nad zemí)
        val n = 9
        for (i in 0 until n) {
            val a = PI.toFloat() * (1f + ((i.toFloat() / n + t) % 1f))   // π..2π = horní oblouk
            val p = Offset(c.x + cos(a) * rx * 0.97f, c.y + sin(a) * ry * 0.97f)
            if (p.y > h) continue
            val r = 2.2.dp.toPx() * (0.7f + 0.3f * sin((t * 6 + i) * 2 * PI.toFloat()))
            drawCircle(Color(0xFFF0E6FF).copy(alpha = 0.85f * pulse), r, p)
            drawCircle(Color(0xFFB48CFF).copy(alpha = 0.35f), r * 2.6f, p)
        }
        }
    }
}
