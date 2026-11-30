package com.example.termiti


import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.paint
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ─── Floating HP-delta animace ───────────────────────────────────────────────

private data class DeltaEvt(val id: Long, val delta: Int)

/**
 * Jedno plovoucí číslo: zelené (+N) při léčení / stavbě,
 * červené (-N) při poškození. Animuje se nahoru a postupně mizí.
 */
@Composable
private fun FloatingDeltaNumber(delta: Int, sizeSp: Float = 15f, startOffsetY: Dp = 0.dp) {
    val positive = delta > 0
    val color    = if (positive) Color(0xFF4CAF50) else Color(0xFFE53935)
    val text     = if (positive) "+$delta" else "$delta"

    val animY  = remember { Animatable(0f) }
    val alpha  = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch { animY.animateTo(-32f, tween(2600, easing = EaseOutCubic)) }
        delay(1400)
        alpha.animateTo(0f, tween(1000))
    }

    // startOffsetY posune číslo na úroveň vrcholu hradu/hradby v rámci outer Boxu
    Box(
        modifier         = Modifier.fillMaxWidth().offset(y = startOffsetY),
        contentAlignment = Alignment.TopCenter
    ) {
        Text(
            text       = text,
            color      = color,
            fontSize   = sizeSp.sp,
            fontWeight = FontWeight.ExtraBold,
            style      = androidx.compose.ui.text.TextStyle(
                shadow = androidx.compose.ui.graphics.Shadow(
                    color      = Color.Black,
                    offset     = Offset(0f, 1.5f),
                    blurRadius = 6f
                )
            ),
            modifier = Modifier.graphicsLayer {
                translationY = animY.value
                this.alpha   = alpha.value
            }
        )
    }
}

/**
 * Sleduje změny [hp] a pro každou změnu zobrazí plovoucí delta číslo.
 * Umísti jako overlay do Box nad vizuál hradu nebo hradby.
 */
@Composable
internal fun HpFloats(hp: Int, sizeSp: Float = 15f, startOffsetY: Dp = 0.dp) {
    val events = remember { mutableStateListOf<DeltaEvt>() }
    val prev   = remember { mutableIntStateOf(hp) }

    LaunchedEffect(hp) {
        val d = hp - prev.intValue
        prev.intValue = hp
        if (d == 0) return@LaunchedEffect
        // Zásah po částech (dvě rány po 2): číslo naskočí znovu s celkovým součtem, ne jako druhé −2.
        // Časovač odstranění běží v tomto efektu a další změna ho zruší – staré záznamy uklidit tady.
        val now = System.nanoTime()
        events.removeAll { now - it.id > 3_000_000_000L }
        val old = events.lastOrNull()?.takeIf { (it.delta < 0) == (d < 0) && now - it.id < 1_200_000_000L }
        if (old != null) events -= old
        val evt = DeltaEvt(now, d + (old?.delta ?: 0))
        events += evt
        delay(3000)
        events -= evt
    }

    events.forEach { evt ->
        key(evt.id) { FloatingDeltaNumber(evt.delta, sizeSp, startOffsetY) }
    }
}

// ─── Resource delta badge ────────────────────────────────────────────────────
// Statický (+N / -N), nevznáší se – jen zobrazí na ~2 s a zmizí.

/** Jedno číslo změny suroviny: zelené pro přírůstek, červené pro úbytek. */
@Composable
private fun ResourceDeltaNumber(delta: Int) {
    val positive = delta > 0
    val color    = if (positive) Color(0xFF4CAF50) else Color(0xFFE53935)
    val text     = if (positive) "+$delta" else "$delta"
    val alpha    = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        delay(1200)
        alpha.animateTo(0f, tween(900))
    }

    Text(
        text       = text,
        color      = color,
        fontSize   = 13.sp,
        fontWeight = FontWeight.ExtraBold,
        style      = androidx.compose.ui.text.TextStyle(
            shadow = androidx.compose.ui.graphics.Shadow(
                color = Color.Black, offset = Offset(0f, 1f), blurRadius = 4f
            )
        ),
        modifier   = Modifier.graphicsLayer { this.alpha = alpha.value }
    )
}

/**
 * Wrapper sledující změny [amount]: pro každou změnu zobrazí [ResourceDeltaNumber].
 * Vkládej do Row vedle čísla suroviny.
 */
@Composable
internal fun ResourceDelta(amount: Int, modifier: Modifier = Modifier) {
    val events = remember { mutableStateListOf<DeltaEvt>() }
    val prev   = remember { mutableIntStateOf(amount) }

    LaunchedEffect(amount) {
        val d = amount - prev.intValue
        prev.intValue = amount
        if (d == 0) return@LaunchedEffect
        val evt = DeltaEvt(System.nanoTime(), d)
        events += evt
        delay(2500)
        events -= evt
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        events.forEach { evt ->
            key(evt.id) { ResourceDeltaNumber(evt.delta) }
        }
    }
}

// ─── Mulligan Overlay ────────────────────────────────────────────────────────

/** Tmavý stín pod texty mulliganu – na texturované bronzové desce by světlý text splýval. */
private val MullTextStyle = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.9f), Offset(0f, 2f), 6f))
/**
 * Fáze animace mulliganu. Overlay si ji drží sám — ViewModel jen dodává ruku
 * a dostane zpět zprávu, až animace doběhne.
 */
private enum class MulliganAnim {
    /** Karty se právě rozdávají do mulliganu (přilétají od balíčku). */
    DEALING,
    /** Rozdáno, hráč vybírá. */
    IDLE,
    /** Vybrané karty odlétají doprava zpět do balíčku. */
    LEAVING,
    /** Karty odcházejí dolů do ruky a mulligan se zavírá. */
    HANDOFF
}

// Rozdávání do mulliganu je TOTÉŽ lízání jako do ruky – bere konstanty
// z HandPanel, aby se obě animace nemohly rozejít.
private const val MULL_DEAL_STAGGER = DRAW_STAGGER_MS
private const val MULL_DEAL_MS      = DRAW_FLIGHT_MS.toLong()
/** Odlet vyměněné karty zpět k balíčku (doprava). */
private const val MULL_LEAVE_MS     = 420L
/** Přesun karet z mulliganu dolů do ruky. */
private const val MULL_HANDOFF_MS   = 460L
/** Zvětšení celého panelu – musí sedět s .scale() níž (viz výpočet doletu). */
private const val MULL_PANEL_SCALE  = 1.15f
/** Plynulé objevení overlaye (ztmavení + panel). */
private const val MULL_APPEAR_MS    = 650

@Composable
fun MulliganOverlay(
    hand: List<Card>,
    selectedIds: Set<String>,
    onToggle: (String) -> Unit,
    onConfirm: () -> Unit,
    onSkip: () -> Unit,
    submitted: Boolean = false,
    goesFirst: Boolean? = null,
    secondsLeft: Int? = null,     // null = bez timeru (offline / WiFi)
    /**
     * Zbývající sekundy SOUPEŘOVA rozhodnutí – zobrazí se v závorce za
     * „Čekám na soupeře…" poté, co jsme sami potvrdili. null = neznámé
     * (offline, nebo soupeř už potvrdil a čeká se jen na server).
     */
    waitingSecondsLeft: Int? = null,
    /**
     * Zavolá se, až karty „odejdou do ruky" (po [MulliganAnim.HANDOFF]).
     * Offline tím ViewModel zavře mulligan a rozjede první tah. Online tím
     * obrazovka odstraní overlay, až animace doběhne (viz [startHandoff]).
     */
    onFinished: (() -> Unit)? = null,
    /**
     * null = overlay si předání do ruky spustí SÁM hned po výměně/přeskočení
     * (offline – hra pokračuje okamžitě).
     *
     * true/false = čeká na externí signál (online): po vlastním potvrzení
     * zůstane viset a čeká na soupeře; jakmile server hru rozjede, přepne se
     * na true a overlay teprve teď dorozdá a předá karty do ruky.
     */
    startHandoff: Boolean? = null,
    /** Tutoriál: text místo běžného pokynu pod nadpisem. */
    tutorialHint: String? = null,
    /** Tutoriál: karta (baseId), kterou je třeba vyměnit – svítí zlatě a „Hrát bez výměny" nejde. */
    forcedCardBaseId: String? = null
) {
    val s = LocalStrings.current

    // ── Stav animace ─────────────────────────────────────────────────────────
    // dealtIds: karty, které už „dolétly". Nové id v [hand] = karta k rozdání.
    val dealtIds    = remember { mutableStateOf(emptySet<String>()) }
    var outgoingIds by remember { mutableStateOf(emptySet<String>()) }
    var phase       by remember { mutableStateOf(MulliganAnim.DEALING) }
    // Po výměně se čeká na dolíznuté karty; jakmile dojdou a rozdají se,
    // spustí se předání do ruky.
    var finishAfterDeal by remember { mutableStateOf(false) }

    val pendingDeal = hand.map { it.id }.filter { it !in dealtIds.value }

    // Rozdávání: po doběhnutí poslední karty přepni do IDLE (nebo rovnou předej)
    LaunchedEffect(pendingDeal.joinToString("|")) {
        if (pendingDeal.isEmpty()) return@LaunchedEffect
        phase = MulliganAnim.DEALING
        delay(MULL_DEAL_STAGGER * (pendingDeal.size - 1) + MULL_DEAL_MS)
        dealtIds.value = dealtIds.value + pendingDeal
        phase = if (finishAfterDeal) MulliganAnim.HANDOFF else MulliganAnim.IDLE
    }

    // Předání do ruky – karty sjedou dolů, zmizí a overlay se zavře
    LaunchedEffect(phase) {
        if (phase != MulliganAnim.HANDOFF) return@LaunchedEffect
        delay(MULL_HANDOFF_MS)
        onFinished?.invoke()
    }

    // Externí signál (online): server rozjel hru → dorozdej a předej karty do ruky.
    // finishAfterDeal zajistí, že rozehrané lízání DOBĚHNE a teprve pak se předává
    // (jinak by karty zmizely v půlce letu, když potvrdím jako druhý a GAME_STATE
    // dorazí prakticky okamžitě).
    LaunchedEffect(startHandoff) {
        if (startHandoff != true) return@LaunchedEffect
        finishAfterDeal = true
        if (phase == MulliganAnim.IDLE) phase = MulliganAnim.HANDOFF
    }

    val busy = phase != MulliganAnim.IDLE

    // Plynulý příchod a odchod: ztmavení a panel se rozplynou dovnitř (~0,7 s, panel se
    // lehce přiblíží) a při předání do ruky zase ven – dřív overlay naskočil a zmizel naráz.
    val appear = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, androidx.compose.animation.core.tween(MULL_APPEAR_MS, easing = androidx.compose.animation.core.FastOutSlowInEasing))
    }
    // Odchod: rám a ztmavení mizí až ve druhé půlce předání, aby bylo vidět, kam karty letí
    // (karty samy blednou až v poslední třetině – viz toHand níž).
    val leave = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(phase) {
        if (phase == MulliganAnim.HANDOFF) {
            leave.animateTo(1f, androidx.compose.animation.core.tween(MULL_HANDOFF_MS.toInt(), easing = androidx.compose.animation.core.LinearEasing))
        }
    }
    val fadeOut = { (1f - (leave.value - 0.4f) / 0.6f).coerceIn(0f, 1f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Color.Black, alpha = 0.45f * appear.value * fadeOut()) }
            // Blokuje dotyky pod overlayem na pozadí (ne na kartách/tlačítkách).
            // detectTapGestures čeká jen na NEkonsumovaný DOWN — pokud karta DOWN
            // pohltí dřív (child = Main pass dříve), outer Box čeká dál a gesto
            // karty neruší. Pokud DOWN nespolykl nikdo (pozadí), outer Box ho
            // pohltí a game UI pod ním nic nedostane.
            .pointerInput(Unit) { detectTapGestures {} },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .scale(MULL_PANEL_SCALE)
                .graphicsLayer {
                    alpha = appear.value * fadeOut()
                    // Přiblížení jen při příchodu – při odchodu se panel nesmí zmenšovat,
                    // dolet karet do ruky počítá s pevným měřítkem panelu (MULL_PANEL_SCALE).
                    val s = 0.92f + 0.08f * appear.value
                    scaleX = s; scaleY = s
                }
                // Rám „kámen + pergamen, začernalý bronz“ (návrh UI 2026-11-21) –
                // devítidílně, rohy pevné, takže se ozdoby neořezávají. Střed není roztažený
                // pergamen rámu, ale samostatná malovaná bronzová deska (mulligan_bronz, ořez Crop).
                .frameTextureFilled(R.drawable.dialog_frame_open, R.drawable.mulligan_bronz, srcCornerPx = 170, corner = 54.dp)
                // Nahoře jen malé odsazení: deska s nadpisem schválně přesahuje přes horní lem rámu
                .padding(start = 36.dp, end = 36.dp, top = 6.dp, bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Nadpis + timer
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Neviditelné zrcadlo timeru vlevo: nadpis tak stojí vždy přesně uprostřed.
                // Bez něj byl posunutý doleva o půl šířky timeru – nejvíc vidět po potvrzení,
                // kdy je timer průhledný a zbyde jen nadpis.
                if (secondsLeft != null) {
                    Text("${secondsLeft}s", color = Color.Transparent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                DialogTitle(s.mulliganTitle, fontSize = 22.sp, modifier = Modifier.widthIn(min = 248.dp))
                if (secondsLeft != null) {
                    // Po odeslání se timer jen ZPRŮHLEDNÍ, nemizí – jinak by se
                    // panel po potvrzení zúžil a vycentrovaný obsah poskočil.
                    // (odpočet soupeře se pak ukazuje v podtitulku níž)
                    val timerColor = when {
                        submitted         -> Color.Transparent
                        secondsLeft <= 10 -> Color(0xFFFF4444)
                        else              -> TextMuted
                    }
                    Text(
                        "${secondsLeft}s",
                        color = timerColor, fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        style = if (submitted) TextStyle.Default else MullTextStyle
                    )
                }
            }

            // Jeden JEDNOŘÁDKOVÝ slot pro badge „kdo jde první" i pro podtitulek.
            // Schválně jsou pohromadě: jako dva samostatné potomky Column by je
            // spacedBy(14.dp) odsadilo dvakrát (díra pod nadpisem) a naskočení
            // badge po potvrzení obou hráčů by navíc posunulo karty pod ním.
            // Badge podtitulek nahrazuje – jakmile soupeř potvrdí, „čekám na
            // soupeře" už stejně neplatí.
            Box(contentAlignment = Alignment.Center) {
                when {
                    goesFirst != null -> Row(
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (goesFirst) {
                            Image(painterResource(R.drawable.utok_icon), contentDescription = null, modifier = Modifier.size(12.dp))
                        }
                        Text(
                            if (goesFirst) s.mulliganYouFirst else "⏳ ${s.mulliganOpponentFirst}",
                            color = if (goesFirst) Teal else TextMuted,
                            fontSize = 10.sp, fontWeight = FontWeight.Bold, style = MullTextStyle
                        )
                    }
                    submitted -> Text(
                        if (waitingSecondsLeft != null)
                            s.mulliganWaitingOpponentTimer.format(waitingSecondsLeft)
                        else
                            s.mulliganWaitingOpponent,
                        color = Teal, fontSize = 10.sp, textAlign = TextAlign.Center, style = MullTextStyle
                    )
                    tutorialHint != null -> Text(
                        tutorialHint,
                        color = Gold, fontSize = 11.sp, lineHeight = 15.sp, textAlign = TextAlign.Center, style = MullTextStyle,
                        modifier = Modifier.widthIn(max = 430.dp)
                    )
                    else -> Text(
                        parseCardDesc(
                            if (selectedIds.isEmpty())
                                s.mulliganInstruction
                            else
                                s.mulliganSelected.format(selectedIds.size),
                            boldColor = Gold
                        ),
                        color = TextPrimary, fontSize = 10.sp, textAlign = TextAlign.Center, style = MullTextStyle
                    )
                }
            }

            // ── Karty ────────────────────────────────────────────────────────
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                hand.forEach { card ->
                    val isSelected = card.id in selectedIds
                    val isLeaving  = card.id in outgoingIds
                    // Pořadí mezi právě rozdávanými (latch při vstupu do kompozice)
                    val dealIdx = remember(card.id) { pendingDeal.indexOf(card.id) }
                    // 1 = mimo obraz vpravo (u balíčku), 0 = na svém místě
                    val fly = remember(card.id) { Animatable(if (dealIdx >= 0) 1f else 0f) }
                    // Vzdálenost k pravému okraji obrazovky → let vždy startuje za krajem
                    var edgeDistPx by remember(card.id) { mutableFloatStateOf(0f) }
                    // Vzdálenost od středu karty ke spodku obrazovky → o tolik karta
                    // sjede při předání do ruky, takže skutečně DOLETÍ k ruce místo
                    // pouhého posunutí o pár dp.
                    var handDistPx by remember(card.id) { mutableFloatStateOf(0f) }
                    // Sesun do ruky
                    val toHand = remember(card.id) { Animatable(0f) }

                    if (dealIdx >= 0) LaunchedEffect(card.id) {
                        delay(MULL_DEAL_STAGGER * dealIdx)
                        SoundManager.playCardDraw()
                        fly.animateTo(0f, tween(MULL_DEAL_MS.toInt(), easing = FastOutSlowInEasing))
                    }
                    // Výměna: vybraná karta odlétá zpět k balíčku (doprava)
                    LaunchedEffect(isLeaving) {
                        if (isLeaving) fly.animateTo(1f, tween(MULL_LEAVE_MS.toInt(), easing = FastOutSlowInEasing))
                    }
                    // Předání do ruky: všechny karty sjedou dolů a zmizí
                    LaunchedEffect(phase) {
                        if (phase == MulliganAnim.HANDOFF) {
                            toHand.animateTo(1f, tween(MULL_HANDOFF_MS.toInt(), easing = FastOutSlowInEasing))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .onGloballyPositioned { c ->
                                val root = c.findRootCoordinates()
                                val pos  = c.positionInRoot()
                                edgeDistPx = root.size.width - pos.x
                                handDistPx = root.size.height - (pos.y + c.size.height / 2f)
                            }
                            .graphicsLayer {
                                val p  = fly.value
                                val h  = toHand.value
                                val startX = if (edgeDistPx > 0f) edgeDistPx else 700.dp.toPx()
                                // handDistPx je měřený na obrazovce, ale translace se
                                // aplikuje UVNITŘ panelu zvětšeného .scale(MULL_PANEL_SCALE)
                                // – bez dělení by karta přeletěla o těch 15 % níž.
                                val drop = (if (handDistPx > 0f) handDistPx else 260.dp.toPx()) / MULL_PANEL_SCALE
                                translationX = p * startX
                                translationY = -p * 30.dp.toPx() + h * drop
                                rotationZ    = p * 8f
                                // Karty cestou k ruce ZÁMĚRNĚ nezmenšujeme. Zmenšení
                                // kolem středu každé karty nechá rozestupy v řadě
                                // beze změny, takže se mezery opticky roztáhnou a
                                // skupina se rozpadne. Buď by musely zároveň
                                // konvergovat ke středu řady, nebo nezmenšovat vůbec –
                                // druhá varianta vypadá čistěji a nic si nevymýšlí.
                                // Průhlednost nastupuje až v poslední třetině, aby
                                // bylo do konce vidět, kam karta letí.
                                alpha = when {
                                    p > 0.98f -> 0f          // čeká na svůj odstup
                                    else      -> (1f - (h - 0.65f) / 0.35f).coerceIn(0f, 1f)
                                }
                            }
                            .then(
                                if (!submitted && !busy) Modifier.clickable { onToggle(card.id) }
                                else Modifier
                            )
                    ) {
                        CardView(
                            card        = card,
                            canPlay     = !submitted,
                            discardMode = false,
                            onClick    = { if (!submitted && !busy) onToggle(card.id) },
                            showGlow    = false
                        )
                        // Tutoriál: karta, kterou je třeba vyměnit
                        if (forcedCardBaseId != null && card.baseId == forcedCardBaseId && !isSelected && !busy) {
                            Box(Modifier.matchParentSize().tutorialGlow(true))
                        }
                        // Vybraná k výměně: přes kartu se „vrazí" kovaný rudý kříž (karta zůstává
                        // čitelná – jen lehce ztmavená, kříž prosvítá obrázek i název)
                        if (isSelected) {
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.18f))
                            )
                            MulliganCross(Modifier.matchParentSize(), centerY = 0.5f)
                        }
                        // Ztmavení karet po odeslání
                        if (submitted) {
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.45f))
                            )
                        }
                    }
                }
            }

            // Tlačítka — po odeslání ZŮSTÁVAJÍ na místě, jen zešednou (disabled).
            // Dřív mizela úplně (if (!submitted)), což i s mezerou nad nimi (spacedBy)
            // zmenšilo panel a posunulo karty výš/níž hned po odeslání.
            val locked     = submitted || busy
            val canConfirm = selectedIds.isNotEmpty() && !locked
            // Šířka „Vyměnit“ podle nejdelší varianty textu („… (88)“) – počet vybraných
            // karet tak tlačítko nerozšíří a řada tlačítek neposkočí.
            val swapMeasurer = rememberTextMeasurer()
            val swapMinWidth = with(LocalDensity.current) {
                swapMeasurer.measure(
                    "${s.mulliganSwap} (88)",   // o číslici navíc: měření vychází o pár px užší než vykreslený text
                    TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold)
                ).size.width.toDp()
            } + 44.dp   // + paddingH 22 dp z obou stran
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val canSkip = !locked && forcedCardBaseId == null
                PlainButton(
                    text      = s.mulliganPlayNoSwap,
                    buttonRes = R.drawable.button_iron,
                    textColor = if (canSkip) Gold else TextMuted.copy(alpha = 0.6f),
                    fontSize  = 11.sp,
                    enabled   = canSkip,
                    disabledAlpha = 0.75f,   // na bronzové desce by 35 % tlačítko schovalo
                    paddingH  = 22.dp,
                    paddingV  = 10.dp,
                    onClick   = {
                        onSkip()
                        // Bez výměny se nic nedolízává → rovnou do ruky.
                        // Online (startHandoff != null) se čeká na soupeře.
                        if (onFinished != null && startHandoff == null) phase = MulliganAnim.HANDOFF
                    }
                )
                PlainButton(
                    text      = if (canConfirm) "${s.mulliganSwap} (${selectedIds.size})" else s.mulliganSwap,
                    modifier  = Modifier.width(swapMinWidth).tutorialGlow(forcedCardBaseId != null && canConfirm, corner = 5.dp),
                    // Bronzové hlavní tlačítko s tmavým textem. Dokud není co měnit, je železné
                    // se ztlumeným textem: bronz na bronzové desce mulliganu splýval.
                    buttonRes = if (canConfirm) R.drawable.button_bronze else R.drawable.button_iron,
                    textColor = if (canConfirm) BronzeButtonText else TextMuted.copy(alpha = 0.6f),
                    fontSize  = 11.sp,
                    enabled   = canConfirm,
                    disabledAlpha = 0.75f,
                    paddingH  = 22.dp,
                    paddingV  = 10.dp,
                    onClick   = {
                        // Nejdřív ať vybrané karty odletí zpět k balíčku, teprve
                        // pak ViewModel provede výměnu — jinak by karty zmizely
                        // dřív, než je stihne animace odnést.
                        outgoingIds     = selectedIds
                        // Online (startHandoff != null): po dolíznutí se NEpředává
                        // hned – čeká se, až server hru rozjede (viz startHandoff).
                        finishAfterDeal = onFinished != null && startHandoff == null
                        phase           = MulliganAnim.LEAVING
                    }
                )
            }
        }
    }

    // Po doletu odcházejících karet spusť samotnou výměnu
    LaunchedEffect(phase) {
        if (phase != MulliganAnim.LEAVING) return@LaunchedEffect
        delay(MULL_LEAVE_MS)
        // Odcházející karty už v ruce nebudou; ať se po návratu nepovažují
        // za „nerozdané" a nezkusí se animovat znovu.
        dealtIds.value  = dealtIds.value - outgoingIds
        outgoingIds     = emptySet()
        onConfirm()
    }
}

// ─── Změna limitů kopií ──────────────────────────────────────────────────────
/**
 * Hlášení po srovnání limitů kopií (viz [GameViewModel.reconcileCardLimits]).
 * Vizuálně navazuje na [MulliganOverlay] — stejné pozadí, rám i rytmus —
 * protože jde o stejný typ momentu: hráč se dívá na karty a bere na vědomí,
 * co se s nimi stalo.
 */
@Composable
fun CardLimitChangeOverlay(
    changes    : List<Pair<Card, CardLimitChange>>,
    dustGained : Int,
    deckRemoved: Int,
    onDismiss  : () -> Unit
) {
    val s = LocalStrings.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .pointerInput(Unit) { detectTapGestures {} },
        contentAlignment = Alignment.Center
    ) {
        DialogPanel(
            bottomPadding = 20.dp,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DialogTitle(s.limitChangeTitle, fontSize = 21.sp)
            Text(
                s.limitChangeSubtitle,
                color = TextPrimary, fontSize = 10.sp,
                textAlign = TextAlign.Center, lineHeight = 14.sp
            )

            // Dotčené karty – při větším počtu se dá scrollovat vodorovně
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding        = PaddingValues(horizontal = 4.dp)
            ) {
                items(changes, key = { it.first.id }) { (card, change) ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box {
                            CardView(
                                card        = card,
                                canPlay     = false,
                                discardMode = false,
                                onClick     = {},
                                showFade    = false,
                                showGlow    = false
                            )
                            // Kolik kopií zmizelo – červený odznak přes roh karty
                            val removed = maxOf(change.fromCollection, change.fromDecks)
                            if (removed > 0) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-4).dp, y = 4.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(DiscardRed.copy(alpha = 0.9f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        "−$removed",
                                        color = Color.White, fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Text(
                            s.limitChangeNewLimit.format(card.rarity.maxCopies),
                            color = TextMuted, fontSize = 8.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Souhrn – řádky se ukážou jen když opravdu nastaly
            if (dustGained > 0) {
                Text(
                    s.limitChangeDust.format(dustGained),
                    color = Teal, fontSize = 10.sp, fontWeight = FontWeight.Bold
                )
            }
            if (deckRemoved > 0) {
                Text(
                    s.limitChangeDecks.format(deckRemoved),
                    color = TextMuted, fontSize = 10.sp
                )
            }

            PlainButton(
                text      = s.limitChangeConfirm,
                textColor = Gold,
                fontSize  = 11.sp,
                paddingH  = 26.dp,
                paddingV  = 10.dp,
                onClick   = onDismiss
            )
        }
    }
}

// ─── Lost Cards Overlay ───────────────────────────────────────────────────────
@Composable
fun LostCardsOverlay(lostCards: List<CardHistoryEntry>, onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD8000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        DialogPanel(
            modifier = Modifier
                .offset(y = (-18).dp)
                .clickable(enabled = false, onClick = {})
                .widthIn(max = 420.dp),
            horizontalPadding = 24.dp,
            bottomPadding = 16.dp,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Nadpis na horním lemu rámu
            DialogTitle(LocalStrings.current.lostCardsTitle, fontSize = 18.sp)
            Text(
                LocalStrings.current.lostCardsSubtitle,
                color = TextMuted, fontSize = 10.sp
            )

            if (lostCards.isEmpty()) {
                Text(
                    LocalStrings.current.lostCardsEmpty,
                    color = TextMuted.copy(alpha = 0.6f), fontSize = 10.sp,
                    textAlign = TextAlign.Center
                )
            } else {
                // Scrollovatelná mřížka karet
                val scroll = rememberScrollState()
                Row(
                    modifier = Modifier
                        // lišta pod kartami ukáže, že řada pokračuje mimo panel
                        .horizontalScrollRail(scroll)
                        .horizontalScroll(scroll)
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    lostCards.forEach { entry ->
                        val badgeColor = if (entry.action == CardAction.STOLEN)
                            Color(0xFF9B59B6) else Color(0xFFE07B39)
                        val badgeText  = if (entry.action == CardAction.STOLEN) LocalStrings.current.badgeStolen else LocalStrings.current.badgeBurned
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .border(1.5.dp, badgeColor.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                            ) {
                                CardView(card = entry.card, canPlay = false, discardMode = false, onClick = {})
                            }
                            PlainButton(
                                text      = badgeText,
                                textColor = badgeColor,
                                fontSize  = 7.sp,
                                paddingH  = 6.dp,
                                paddingV  = 2.dp,
                                onClick   = {}
                            )
                        }
                    }
                }
            }

            PlainButton(
                text      = LocalStrings.current.close,
                textColor = TextMuted,
                fontSize  = 11.sp,
                paddingH  = 28.dp,
                paddingV  = 9.dp,
                buttonRes = R.drawable.plain_button_longer,
                onClick   = onDismiss
            )
        }
    }
}

// ─── Statistiky hráče (online, klepnutí na avatar v horní liště) ──────────────
/**
 * Malé okno se statistikami hráče nebo soupeře v online zápase – stejný rám jako
 * [LostCardsOverlay]. Data přišla se zahájením zápasu (MATCH_FOUND), nic se nenačítá.
 *
 * @param stats  výsledky v módu tohoto zápasu (null = první zápas v módu / neznámé)
 * @param rating hodnocení v módu zápasu (null = neznámé)
 */
@Composable
fun OnlinePlayerStatsOverlay(
    name: String,
    avatar: String,
    level: Int,
    isMe: Boolean,
    modeLabel: String,
    rating: Int?,
    stats: OnlineModeStats?,
    abilities: List<PassiveAbility>,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val accent = if (isMe) Gold else Crimson
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD8000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        DialogPanel(
            modifier = Modifier
                .offset(y = (-18).dp)
                .clickable(enabled = false, onClick = {})
                .widthIn(min = 300.dp, max = 380.dp),
            horizontalPadding = 24.dp,
            bottomPadding = 16.dp,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DialogTitle(s.playerStatsTitle, fontSize = 18.sp)

            // Avatar, jméno, úroveň a mód zápasu
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF2A1810))
                        .border(1.5.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center
                ) { AvatarDisplay(avatar, sizeDp = if (avatarResId(avatar) != null) 44f else 32f) }
                Column {
                    Text(name, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(
                        listOfNotNull(if (level >= 0) s.profileLevel.format(level) else null, modeLabel).joinToString("  ·  "),
                        color = TextMuted, fontSize = 10.sp
                    )
                }
            }

            // Hodnocení a výsledky v tomto módu
            if (stats == null || stats.games == 0) {
                Text(s.vsFirstGame, color = TextMuted, fontSize = 11.sp, textAlign = TextAlign.Center)
                if (rating != null) StatRow(s.statRating, "$rating", Gold)
            } else {
                Column(Modifier.widthIn(min = 220.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (rating != null) StatRow(s.statRating, "$rating", Gold)
                    StatRow(s.profileGames, "${stats.games}", TextPrimary)
                    StatRow(s.profileWins, "${stats.wins}", Color(0xFF6FCF73))
                    StatRow(s.profileLosses, "${stats.losses}", Color(0xFFCF4A4A))
                    if (stats.draws > 0) StatRow(s.statDraws, "${stats.draws}", TextMuted)
                    StatRow(s.profileWinRate, "${stats.winRate} %", Gold)
                }
            }

            // Pasivní schopnosti
            Text(s.statAbilities, color = TextMuted, fontSize = 10.sp)
            if (abilities.isEmpty()) {
                Text(s.vsNoAbilities, color = TextMuted.copy(alpha = 0.7f), fontSize = 10.sp)
            } else {
                abilities.forEach { a ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Image(painterResource(a.iconRes), contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(a.localizedTitle(), color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            PlainButton(
                text      = s.close,
                textColor = TextMuted,
                fontSize  = 11.sp,
                paddingH  = 28.dp,
                paddingV  = 9.dp,
                buttonRes = R.drawable.plain_button_longer,
                onClick   = onDismiss
            )
        }
    }
}

@Composable
private fun StatRow(label: String, value: String, valueColor: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = TextMuted, fontSize = 11.sp, modifier = Modifier.weight(1f))
        Text(value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

// ─── Game Over ────────────────────────────────────────────────────────────────
@Composable
fun GameOverDialog(result: GameResult, onRestart: () -> Unit, onMenu: () -> Unit, onReview: () -> Unit = {}, onReplay: () -> Unit = {}) {
    val s = LocalStrings.current
    val (title, sub) = when (result) {
        GameResult.PLAYER_CASTLE_DESTROYED -> s.resultDefeat  to s.resultCastleDestroyedSelf
        GameResult.AI_CASTLE_DESTROYED     -> s.resultVictory to s.resultCastleDestroyed
        GameResult.PLAYER_CASTLE_BUILT     -> s.resultVictory to s.resultCastleBuilt
        GameResult.AI_CASTLE_BUILT         -> s.resultDefeat  to s.resultCastleBuiltOpponent
        GameResult.PLAYER_HP_WINS          -> s.resultVictory to s.resultHpWins
        GameResult.AI_HP_WINS              -> s.resultDefeat  to s.resultHpLose
        GameResult.PLAYER_HP_WINS_TURN_LIMIT -> s.resultVictory to s.resultHpWinsTurnLimit
        GameResult.AI_HP_WINS_TURN_LIMIT   -> s.resultDefeat  to s.resultHpLoseTurnLimit
        GameResult.DRAW                    -> s.resultDraw    to s.resultHpDraw
        GameResult.DRAW_BOTH_DEAD          -> s.resultDraw    to s.resultBothDead
    }
    val isWin = result.isPlayerWin()

    GameDialog(onDismissRequest = {}) {
        DialogPanel(bottomPadding = 28.dp) {
            // Nadpis výsledku stejně jako v kampani (Cinzel + přechod), bez poháru/lebky
            val isDraw = result == GameResult.DRAW || result == GameResult.DRAW_BOTH_DEAD
            DialogTitle(
                title,
                fontSize = 25.sp,
                gradient = when { isWin -> TitleGold; isDraw -> TitleSilver; else -> TitleBlood }
            )
            Spacer(Modifier.height(8.dp))
            Text(sub, color = TextPrimary, fontSize = 13.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            PlainButton(
                text      = s.resultPlayAgain.uppercase(),
                modifier  = Modifier.fillMaxWidth(),
                textColor = BronzeButtonText,
                fontSize  = 13.sp,
                paddingH  = 0.dp,
                paddingV  = 10.dp,
                buttonRes = R.drawable.button_bronze,
                onClick   = onRestart
            )
            Spacer(Modifier.height(8.dp))
            PlainButton(
                text      = LocalStrings.current.inspectGameCaps,
                modifier  = Modifier.fillMaxWidth(),
                textColor = TextPrimary,
                fontSize  = 13.sp,
                paddingH  = 0.dp,
                paddingV  = 10.dp,
                buttonRes = R.drawable.button_iron,
                onClick   = onReview
            )
            Spacer(Modifier.height(8.dp))
            PlainButton(
                text      = s.resultBackToMenu.uppercase(),
                modifier  = Modifier.fillMaxWidth(),
                textColor = DialogTextMuted,
                fontSize  = 13.sp,
                paddingH  = 0.dp,
                paddingV  = 10.dp,
                buttonRes = R.drawable.button_iron,
                onClick   = onMenu
            )
        }
    }
}

// ─── Arena Game Over Dialog ───────────────────────────────────────────────────
@Composable
fun ArenaGameOverDialog(
    result: GameResult,
    wins: Int,
    isPlayerWin: Boolean,
    onNextBattle: () -> Unit,
    onEndArena: () -> Unit
) {
    val (title, sub) = when (result) {
        GameResult.PLAYER_CASTLE_DESTROYED -> LocalStrings.current.arenaYouLost  to LocalStrings.current.resultYourCastleDestroyed
        GameResult.AI_CASTLE_DESTROYED     -> LocalStrings.current.arenaVictory   to LocalStrings.current.resultCastleDestroyed
        GameResult.PLAYER_CASTLE_BUILT     -> LocalStrings.current.arenaVictory   to LocalStrings.current.resultCastleBuilt
        GameResult.AI_CASTLE_BUILT         -> LocalStrings.current.arenaYouLost  to LocalStrings.current.resultEnemyCastleBuilt
        GameResult.PLAYER_HP_WINS          -> LocalStrings.current.arenaVictory   to LocalStrings.current.resultHpWins
        GameResult.AI_HP_WINS              -> LocalStrings.current.arenaYouLost  to LocalStrings.current.resultHpLose
        GameResult.PLAYER_HP_WINS_TURN_LIMIT -> LocalStrings.current.arenaVictory to LocalStrings.current.resultHpWinsTurnLimit
        GameResult.AI_HP_WINS_TURN_LIMIT   -> LocalStrings.current.arenaYouLost  to LocalStrings.current.resultHpLoseTurnLimit
        GameResult.DRAW                    -> LocalStrings.current.arenaDraw       to LocalStrings.current.resultDrawEqual
        GameResult.DRAW_BOTH_DEAD          -> LocalStrings.current.arenaDraw       to LocalStrings.current.resultBothDead
    }

    GameDialog(onDismissRequest = {}) {
        DialogPanel(
            bottomPadding = 28.dp,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val isDraw = result == GameResult.DRAW || result == GameResult.DRAW_BOTH_DEAD
            DialogTitle(
                title,
                fontSize = 24.sp,
                gradient = when { isPlayerWin -> TitleGold; isDraw -> TitleSilver; else -> TitleBlood }
            )
            Text(sub, color = TextPrimary, fontSize = 12.sp, textAlign = TextAlign.Center)

            // Win counter
            Box(
                Modifier.clip(RoundedCornerShape(8.dp))
                    .background(Gold.copy(alpha = 0.08f))
                    .border(1.dp, Gold.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    LocalStrings.current.arenaWinsCount.format(wins),
                    color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(8.dp))

            if (isPlayerWin) {
                PlainButton(
                    text      = LocalStrings.current.arenaNextBattle,
                    modifier  = Modifier.fillMaxWidth(),
                    textColor = TealLight,
                    fontSize  = 12.sp,
                    paddingH  = 0.dp,
                    paddingV  = 10.dp,
                    buttonRes = R.drawable.plain_button_longer,
                    onClick   = onNextBattle
                )
            } else {
                PlainButton(
                    text      = LocalStrings.current.arenaEnd,
                    modifier  = Modifier.fillMaxWidth(),
                    textColor = Crimson,
                    fontSize  = 12.sp,
                    paddingH  = 0.dp,
                    paddingV  = 10.dp,
                    buttonRes = R.drawable.plain_button_longer,
                    onClick   = onEndArena
                )
            }
        }
    }
}

