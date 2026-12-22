package com.example.termiti

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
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
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import kotlin.math.PI
import kotlin.math.roundToInt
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
    AURA_BONFIRE    -> AuraInfo("160", Color(0xFFFF9A3C))
    AURA_FORGE      -> AuraInfo("161", Color(0xFFE07A2A))
    AURA_OBSERVATORY -> AuraInfo("162", Color(0xFFE6C35A))
    AURA_SINKHOLE   -> AuraInfo("C51", Color(0xFFB45AC8))
    AURA_CRIPPLE    -> AuraInfo("163", Color(0xFF6E9CFF))
    AURA_LEECH      -> AuraInfo("176", Color(0xFFE0485A))
    AURA_PRICE      -> AuraInfo("121", Color(0xFFFFA040))
    AURA_HEX        -> AuraInfo("107", Color(0xFFB46EFF))
    AURA_LEGION     -> AuraInfo("168", Color(0xFF9FE0C0))
    AURA_SHRINE     -> AuraInfo("171", Color(0xFF5AA0FF))
    AURA_QUARRY     -> AuraInfo("172", Color(0xFFB8A27A))
    AURA_ALTAR      -> AuraInfo("174", Color(0xFFFFE6A0))
    AURA_LICH       -> AuraInfo("175", Color(0xFF8EC8FF))
    AURA_CODEX      -> AuraInfo("185", Color(0xFF5ADC82))
    AURA_CROWN      -> AuraInfo("186", Color(0xFFE6B43C))
    AURA_FOREMAN    -> AuraInfo("178", Color(0xFFE6B450))
    AURA_DRUMS      -> AuraInfo("027", Color(0xFFE08A3C))
    AURA_ZEAL       -> AuraInfo("125", Color(0xFFFF5A3C))
    AURA_FLOW       -> AuraInfo("126", Color(0xFFB46EFF))
    AURA_CURSED_GATE -> AuraInfo("191", Color(0xFFB06AE0))
    AURA_BLEED      -> AuraInfo("179", Color(0xFFC81E28))
    AURA_WATCH      -> AuraInfo("183", Color(0xFFE07050))
    AURA_SHELLING   -> AuraInfo("021", Color(0xFFA0A0A0))
    AURA_TUNNELS    -> AuraInfo("061", Color(0xFFB08A5A))
    AURA_SABOTAGE   -> AuraInfo("C13", Color(0xFF5A8CFF))
    AURA_QUARRY_WRECK -> AuraInfo("C14", Color(0xFF9A8A70))
    AURA_TREACHERY  -> AuraInfo("C15", Color(0xFFD05050))
    AURA_GREAT_SABOTAGE -> AuraInfo("C16", Color(0xFFFF8C3C))
    AURA_FREEZE     -> AuraInfo("C09", Color(0xFF8FD8FF))
    else      -> null
}

/** Řada odznaků aur (max 3). [alignEnd] = zrcadlově u soupeře. */
@Composable
fun AuraBadges(
    auras: List<Aura>, modifier: Modifier = Modifier, alignEnd: Boolean = false,
    /** Počítadlo a druhy tiků aur ([PlayerState.auraTickSeq] / [PlayerState.lastAuraTick]) – viz [staggeredAuras]. */
    tickSeq: Int = -1, ticks: List<String> = emptyList(), isPlayer: Boolean = !alignEnd
) {
    val src = staggeredAuras(auras, tickSeq, ticks, isPlayer)
    // Kletba z Prokleté brány: odznak až s dopadem animace
    val held = LocalBattleFx.current?.heldCurses(isPlayer).orEmpty()
    // Aura „0“ (Krvavý měsíc, Ochromení po posledním tiku) platí ještě do konce tahu → zobrazit
    val shown = src.filter { (it.turnsLeft > 0 || it.kind in LINGER_AURAS) && auraInfo(it.kind) != null && it.kind !in held }
    // Odznaky, které právě zmizely (zrušení Očistou/Průzkumníkem nebo vypršení): chvíli zůstanou
    // na svém místě a rozpadnou se (AuraBadgeVanish), pak se vyřadí.
    val last = remember { mutableStateListOf<Aura>() }
    val leaving = remember { mutableStateListOf<Aura>() }
    val kinds = shown.map { it.kind }
    // Druhy, které už na řadě byly – ostatní odznaky přiletí s animací. Aury z obnovené hry se neanimují.
    val settled = remember { kinds.toMutableSet() }
    LaunchedEffect(kinds) {
        settled.clear(); settled.addAll(kinds)
        last.filter { a -> a.kind !in kinds && a.kind !in held && leaving.none { it.kind == a.kind } }.forEach { leaving.add(it) }
        leaving.removeAll { it.kind in kinds }
        last.clear(); last.addAll(shown)
    }
    if (shown.isEmpty() && leaving.isEmpty()) return
    val all = shown.map { it to false } + leaving.map { it to true }
    // První řada aury, pod ní kletby (každých max [MAX_AURAS])
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        for (curses in listOf(false, true)) {
            val row = all.filter { (it.first.kind in CURSE_AURAS) == curses }
            // Bez aur zůstane jejich řada prázdná, aby kletby byly vždy ve druhé řadě
            if (row.isEmpty()) { if (!curses && all.isNotEmpty()) Spacer(Modifier.height(44.dp)); continue }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp, if (alignEnd) Alignment.End else Alignment.Start)) {
                (if (alignEnd) row.reversed() else row).forEach { (a, gone) ->
                    key(a.kind, gone) { if (gone) AuraBadgeVanish(a) { leaving.removeAll { it.kind == a.kind } } else AuraBadge(a, alignEnd, appear = a.kind !in settled) }
                }
            }
        }
    }
}

/**
 * Online přijdou všechny tiky aur jednoho tahu v jednom stavu (počet kol už odečtený, vypršené aury
 * pryč), ale animace běží postupně po 1 s (BattleFxHost.auraTicks). Odznak každé tikající aury proto
 * drží předchozí podobu, dokud její animace nedoběhne – teprve pak ubude kolo nebo odznak zmizí.
 * Netikající změny (kletby na doly, Neprůrazná magie…) se ukážou hned. Offline jde každý tik
 * zvlášť (GameViewModel.runAuraTicksSeq), takže tady se jen převezme stav.
 */
@Composable
private fun staggeredAuras(auras: List<Aura>, tickSeq: Int, ticks: List<String>, isPlayer: Boolean): List<Aura> {
    var shown by remember { mutableStateOf(auras) }
    var seenSeq by remember { mutableIntStateOf(tickSeq) }
    val online = LocalBattleFx.current?.onlineTurnLead == true
    val lead = if (isPlayer && online) TURN_BANNER_MS + 80L else 0L
    LaunchedEffect(auras, tickSeq) {
        val order = ticks.distinct()
        if (tickSeq <= seenSeq || order.isEmpty() || !online) { seenSeq = tickSeq; shown = auras; return@LaunchedEffect }
        seenSeq = tickSeq
        val prev = shown
        fun build(done: Int): List<Aura> {
            val waiting = order.drop(done).toSet()
            return prev.mapNotNull { p -> if (p.kind in waiting) p else auras.find { it.kind == p.kind } } +
                auras.filter { a -> prev.none { it.kind == a.kind } }
        }
        // Kolo ubude (nebo odznak zmizí) až po dohrání animace dané aury: animace i začíná v lead + i s
        shown = build(0)
        delay(lead)
        for (i in order.indices) {
            delay(if (i < order.lastIndex) 1000L else 900L)
            shown = build(i + 1)
        }
    }
    // Offline rovnou aktuální stav: zapamatovaný seznam mohl patřit živému PlayerState, kterému
    // generateResources odečte kola na místě (odznak pak ukázal −1, +1, −1).
    return if (online) shown else auras
}

/** Zmizelá aura: odznak se rozzáří, mírně zvětší a rozprskne na jiskry v barvě aury (~0,85 s). */
@Composable
private fun AuraBadgeVanish(aura: Aura, onDone: () -> Unit) {
    val info = auraInfo(aura.kind) ?: return
    val art = CardPresentation.presentations[info.cardId]?.artResId
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) { p.animateTo(1f, tween(850, easing = FastOutSlowInEasing)); onDone() }
    val t = p.value
    Box(
        Modifier.size(44.dp).drawBehind {
            val c = Offset(size.width / 2, size.height / 2); val r0 = size.minDimension * .45f
            // rozpínající se kroužek a záblesk
            drawCircle(Color.White.copy(alpha = (1 - t) * .55f), radius = r0 * (1 + t * .9f), center = c, style = Stroke(width = 3f * (1 - t) + 1f))
            drawCircle(info.color.copy(alpha = (1 - t) * (1 - t) * .5f), radius = r0 * (.6f + t), center = c)
            // jiskry rozletující se ven
            for (i in 0 until 10) {
                val a = i / 10.0 * 2 * PI + aura.kind.hashCode() % 7
                val d = r0 * (.7f + t * 1.4f) * (if (i % 2 == 0) 1f else .8f)
                drawCircle((if (i % 3 == 0) Color.White else info.color).copy(alpha = (1 - t)),
                    radius = 3.2f * (1 - t) + .6f, center = Offset(c.x + cos(a).toFloat() * d, c.y + sin(a).toFloat() * d))
            }
        }
    ) {
        Box(
            Modifier
                .size(40.dp)
                .align(Alignment.Center)
                .graphicsLayer { val k = 1f + t * .35f; scaleX = k; scaleY = k; alpha = (1 - t * 1.3f).coerceAtLeast(0f) }
                .clip(CircleShape)
                .background(Color(0xFF120E14))
                .border(2.5.dp, Color.White.copy(alpha = 1 - t), CircleShape)
        ) {
            if (art != null) Image(
                painterResource(art), contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.size(34.dp).align(Alignment.Center).clip(CircleShape)
            )
            // bílý závoj – odznak „vybledne“
            Box(Modifier.size(40.dp).background(Color.White.copy(alpha = (t * 1.6f).coerceAtMost(.7f) * (1 - t))))
        }
    }
}

private val CURSE_RIM = Color(0xFF9646E6)

/** Šířka textury kroužku na displeji: kov má poloměr 20 dp jako odznak, hroty kletby přesahují. */
private const val RING_TEX_DP = 58.6f

/**
 * Kovaný kroužek kolem odznaku. Aura má nahoře kamínek ve své barvě, kletba nepravidelné hroty
 * a fialové praskliny v kovu. [pulse] se čte jen při kreslení.
 */
@Composable
private fun Modifier.forgedRing(gem: Color, curse: Boolean, pulse: () -> Float): Modifier {
    val ring = rememberSharedTexture(if (curse) R.drawable.ring_curse else R.drawable.ring_aura)
    val cracks = if (curse) rememberSharedTexture(R.drawable.ring_curse_glow) else null
    return this.drawWithContent {
        drawContent()
        val w = RING_TEX_DP.dp.toPx().roundToInt()
        val at = IntOffset(((size.width - w) / 2).roundToInt(), ((size.height - w) / 2).roundToInt()); val sz = IntSize(w, w)
        drawImage(ring, dstOffset = at, dstSize = sz)
        if (cracks != null) drawImage(cracks, dstOffset = at, dstSize = sz, alpha = pulse(), blendMode = BlendMode.Screen)
        // Kamínek nahoře: surovina, za kterou se karta aury / kletby hraje
        val c = Offset(size.width / 2, size.height / 2 - 19.dp.toPx())
        drawCircle(gem.copy(alpha = .35f * pulse()), 6.dp.toPx(), c)
        drawCircle(Color(0xFF1E1612), 3.9.dp.toPx(), c)
        drawCircle(gem, 3.dp.toPx(), c)
        drawCircle(Color.White.copy(alpha = .75f), .9.dp.toPx(), c - Offset(.9.dp.toPx(), 1.dp.toPx()))
    }
}

private const val AURA_APPEAR_MS = 620
/** Okamžik dosednutí odznaku (podíl [AURA_APPEAR_MS]) – z něj vychází záblesk a jiskry. */
private const val AURA_LAND = 0.45f

/**
 * Získaná aura: jiskry a kroužek se stáhnou do středu, odznak z nich vyskočí a zableskne se.
 * Kletba: odznak dopadne shora (zmenší se z dvojnásobku), otřese se a odletí z něj fialové střepiny.
 * [p] se čte jen při kreslení, takže se odznak kvůli animaci nepřekomponovává.
 */
private fun Modifier.auraAppear(p: Animatable<Float, *>, color: Color, curse: Boolean): Modifier = this
    .drawBehind {
        val t = p.value
        if (t >= 1f) return@drawBehind
        val c = Offset(size.width / 2, size.height / 2); val r0 = size.minDimension * .45f
        val pre = (t / AURA_LAND).coerceAtMost(1f)                          // před dosednutím 0 → 1
        val post = ((t - AURA_LAND) / (1f - AURA_LAND)).coerceIn(0f, 1f)    // po dosednutí 0 → 1
        val n = if (curse) 10 else 8
        fun spark(i: Int, dist: Float, alpha: Float, radius: Float) {
            val a = i * 2 * PI / n + .3
            drawCircle((if (i % 3 == 0) Color.White else color).copy(alpha = alpha.coerceIn(0f, 1f)), radius,
                Offset(c.x + cos(a).toFloat() * dist, c.y + sin(a).toFloat() * dist))
        }
        if (!curse && pre < 1f) {
            drawCircle(color.copy(alpha = pre * .8f), r0 * (2.1f - 1.1f * pre), c, style = Stroke(1.5.dp.toPx()))
            for (i in 0 until n) spark(i, r0 * (2.2f - 1.7f * pre * pre), pre, 1.6.dp.toPx())
        }
        if (t >= AURA_LAND) {
            drawCircle(color.copy(alpha = (1 - post) * (1 - post) * .6f), r0 * (1.1f + post * .5f), c)
            drawCircle(color.copy(alpha = (1 - post) * .9f), r0 * (1f + post * .9f), c, style = Stroke(2.5.dp.toPx() * (1 - post) + 1f))
            if (curse) for (i in 0 until n) spark(i, r0 * (1f + post * (if (i % 2 == 0) 1.1f else .7f)), 1 - post, 2.dp.toPx() * (1 - post) + .5f)
        }
    }
    .graphicsLayer {
        val t = p.value
        if (t >= 1f) return@graphicsLayer
        val pre = (t / AURA_LAND).coerceAtMost(1f)
        val post = ((t - AURA_LAND) / (1f - AURA_LAND)).coerceIn(0f, 1f)
        val k = if (curse) 2f - pre * pre                                   // dopad se zrychlením
                else .3f + .7f * pre + .18f * sin(post * PI).toFloat()      // vyskočí a lehce přestřelí
        scaleX = k; scaleY = k
        alpha = if (curse) (pre * 1.6f).coerceAtMost(1f) else pre * pre
        if (curse) rotationZ = 10f * (1 - post) * sin(post * 5 * PI).toFloat()
    }
    .drawWithContent {
        drawContent()
        val post = (p.value - AURA_LAND) / (1f - AURA_LAND)
        if (post in 0f..1f) drawCircle(Color.White.copy(alpha = .65f * (1 - post) * (1 - post)), 20.dp.toPx())
    }

@Composable
private fun AuraBadge(aura: Aura, alignEnd: Boolean, appear: Boolean = false) {
    val info = auraInfo(aura.kind) ?: return
    val pres = CardPresentation.presentations[info.cardId]
    var open by remember { mutableStateOf(false) }
    val pulse = rememberInfiniteTransition(label = "aura").animateFloat(
        0.55f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "aura_pulse"
    )
    val gem = remember(info.cardId) { resourceColor(CardRepository.allCards.firstOrNull { it.id == info.cardId }?.costType ?: ResourceType.MAGIC) }
    val last = aura.turnsLeft <= 0   // poslední tah účinku – odznak ztlumený
    val curse = aura.kind in CURSE_AURAS   // kletba: kovaný kroužek s hroty
    val birth = remember { Animatable(if (appear) 0f else 1f) }
    LaunchedEffect(Unit) { if (birth.value < 1f) birth.animateTo(1f, tween(AURA_APPEAR_MS, easing = LinearEasing)) }
    // Změna počtu kol (tik −1, Věčný plamen +2…) – letící „+N“ / „−N“ jako u surovin
    var prevTurns by remember { mutableIntStateOf(aura.turnsLeft) }
    val turnFloats = remember { mutableStateListOf<Pair<Long, Int>>() }
    LaunchedEffect(aura.turnsLeft) {
        val d = aura.turnsLeft - prevTurns
        prevTurns = aura.turnsLeft
        if (d != 0) turnFloats.add(System.nanoTime() to d)
    }
    Box(
        Modifier
            .size(44.dp)
            .auraAppear(birth, if (curse) CURSE_RIM else info.color, curse)
            .graphicsLayer { alpha = if (last) .72f else 1f }
            .clickable(remember { MutableInteractionSource() }, indication = null) { open = !open }
    ) {
        Box(
            Modifier
                .size(39.dp)
                .align(Alignment.Center)
                .clip(CircleShape)
                .background(Color(0xFF120E14))
        ) {
            val art = pres?.artResId
            if (art != null) Image(
                painterResource(art), contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.size(34.dp).align(Alignment.Center).clip(CircleShape)
            )
        }
        Box(Modifier.matchParentSize().forgedRing(gem, curse) { pulse.value })
        // Počet zbývajících kol
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 2.dp, y = 2.dp)
                .size(19.dp)
                .forgedDisc(),
            contentAlignment = Alignment.Center
        ) {
            // Bez písmového odsazení – jinak číslice sedí v kroužku níž než střed
            Text(if (aura.kind in PERMANENT_AURAS) "∞" else "${aura.turnsLeft}", textAlign = TextAlign.Center, style = TextStyle(
                color = Color(0xFFFFF0C8), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 12.sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)))
        }
        Box(Modifier.size(0.dp).align(Alignment.BottomEnd).offset(x = (-4).dp, y = (-6).dp)) {
            turnFloats.forEach { (id, d) -> key(id) { DeltaFloat(d, 12.dp) { turnFloats.removeAll { it.first == id } } } }
        }
        if (open) Popup(
            alignment = if (alignEnd) Alignment.TopEnd else Alignment.TopStart,
            offset = IntOffset(0, 130),
            onDismissRequest = { open = false }
        ) {
            AuraDetail(aura, info, pres, last) { open = false }
        }
    }
}

private val AURA_PART = Regex("""\*\*[^*]+\((\d+|∞)\):\*\*""")
/** Text karty od „**Aura (N):**“ nebo „**Kletba (N):**“ dál; bez klíčového slova celý text. */
internal fun auraPart(desc: String): String = AURA_PART.find(desc)?.let { desc.substring(it.range.first) } ?: desc

/**
 * Detail aury po klepnutí na odznak – obsidiánová karta s bronzovou hranou:
 * art v bronzovém prstenu, název Cinzelem v barvě aury a štítek Aura/Kletba,
 * popis s tučnými klíčovými slovy, zbývající kola jako řada kosočtverců a dole vysvětlivka.
 */
@Composable
private fun AuraDetail(aura: Aura, info: AuraInfo, pres: CardPres?, last: Boolean, onClose: () -> Unit) {
    val s = LocalStrings.current
    val name = LanguageManager.cardName(info.cardId, info.cardId)
    val desc = auraPart(LanguageManager.cardDesc(info.cardId, pres?.description ?: ""))
    val curse = aura.kind in CURSE_AURAS
    Column(
        Modifier
            .widthIn(min = 210.dp, max = 250.dp)
            .drawBehind {
                // měkký stín a slabý nádech barvy aury shora
                drawRoundRect(Color.Black.copy(alpha = 0.5f), topLeft = Offset(0f, 3.dp.toPx()), size = size,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(9.dp.toPx()))
            }
            .forgedPanel(alpha = 0.97f) {
                drawRect(Brush.radialGradient(0f to info.color.copy(alpha = 0.18f), 1f to Color.Transparent,
                    center = Offset(0f, 0f), radius = size.width * 0.9f))
            }
            .clickable(remember { MutableInteractionSource() }, indication = null) { onClose() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Hlavička: art v prstenu + název a štítek
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.size(42.dp).drawBehind {
                    val r = size.minDimension / 2
                    drawCircle(Color.Black.copy(alpha = 0.9f), r)
                    drawCircle(Brush.verticalGradient(listOf(BronzeLight, Bronze, BronzeDark)), r - 1f)
                    drawCircle(info.color, r - 2.5.dp.toPx(), style = Stroke(1.5.dp.toPx()))
                },
                contentAlignment = Alignment.Center
            ) {
                pres?.artResId?.let {
                    Image(painterResource(it), null, contentScale = ContentScale.Crop,
                        modifier = Modifier.size(34.dp).clip(CircleShape))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(name, style = obsLabelStyle(13.sp, info.color, 0.4.sp).copy(textAlign = TextAlign.Start), maxLines = 2)
                if (aura.kind != AURA_WARD) Text(
                    (if (curse) s.auraTagCurse else s.auraTagAura).uppercase(),
                    style = obsLabelStyle(8.sp, if (curse) Color(0xFFE07A6A) else BronzeText, 1.sp),
                    modifier = Modifier
                        .forgedPlate()
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                )
            }
        }

        BronzeDivider()

        // Jen část karty od „Aura (N):“ – co karta udělala při zahrání, už tady není důležité
        Text(parseCardDesc(desc.replace("\n", " "), BronzeText), color = ObsText, fontSize = 11.sp, lineHeight = 14.sp)

        // Zbývající kola: kosočtverce (plné = zbývá) a číslo
        Row(
            Modifier.fillMaxWidth()
                .forgedPlate()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (aura.kind in PERMANENT_AURAS) {
                Text(s.auraPermanent, color = info.color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            } else if (last) {
                Text(s.auraThisTurn, color = info.color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            } else {
                Text(s.auraTurnsLabel, color = ObsTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically) {
                    repeat(aura.turnsLeft.coerceAtMost(6)) {
                        Box(Modifier.size(9.dp).drawBehind {
                            val c = center; val d = size.minDimension / 2
                            val path = androidx.compose.ui.graphics.Path().apply {
                                moveTo(c.x, c.y - d); lineTo(c.x + d, c.y); lineTo(c.x, c.y + d); lineTo(c.x - d, c.y); close()
                            }
                            drawPath(path, BronzeDark)
                            drawPath(path, info.color, style = Stroke(1.dp.toPx()))
                            drawCircle(info.color, d * 0.35f)
                        })
                    }
                    Text("${aura.turnsLeft}", style = obsLabelStyle(12.sp, ObsText))
                }
            }
        }

        // Vysvětlivka klíčového slova
        if (aura.kind != AURA_WARD) Text(parseCardDesc(if (aura.kind in PERMANENT_AURAS) s.auraKeywordPermanent else if (aura.kind in CURSE_AURAS) s.curseKeyword else s.auraKeyword, BronzeText),
            color = ObsTextMuted, fontSize = 9.sp, lineHeight = 12.sp)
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
