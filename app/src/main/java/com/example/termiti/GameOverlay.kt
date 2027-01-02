package com.example.termiti


import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
            fontFamily = ObsNum, fontSize   = sizeSp.sp,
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
    secondsLeft: Int? = null,     // null = bez timeru (offline)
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
            verticalArrangement = Arrangement.spacedBy(7.dp)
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
                    Text("${secondsLeft}s", color = Color.Transparent, fontFamily = ObsNum, fontSize = 13.sp, fontWeight = FontWeight.Bold)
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
                        color = timerColor, fontFamily = ObsNum, fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        style = if (submitted) TextStyle.Default else MullTextStyle
                    )
                }
            }

            // Jeden JEDNOŘÁDKOVÝ slot pro badge „kdo jde první" i pro podtitulek.
            // Schválně jsou pohromadě: jako dva samostatné potomky Column by je
            // spacedBy odsadilo dvakrát (díra pod nadpisem) a naskočení
            // badge po potvrzení obou hráčů by navíc posunulo karty pod ním.
            // Badge podtitulek nahrazuje – jakmile soupeř potvrdí, „čekám na
            // soupeře" už stejně neplatí.
            Box(Modifier.heightIn(min = 14.dp), contentAlignment = Alignment.Center) {
                when {
                    goesFirst != null -> Row(
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (goesFirst) {
                            Image(painterResource(R.drawable.utok_icon), contentDescription = null, modifier = Modifier.size(12.dp))
                        }
                        Text(
                            if (goesFirst) s.mulliganYouFirst else s.mulliganOpponentFirst,
                            color = if (goesFirst) Teal else TextMuted,
                            fontSize = 10.sp, fontWeight = FontWeight.Bold, style = MullTextStyle
                        )
                    }
                    submitted -> Text(
                        if (waitingSecondsLeft != null)
                            s.mulliganWaitingOpponentTimer.format(waitingSecondsLeft)
                        else
                            s.mulliganWaitingOpponent,
                        color = Teal, fontFamily = ObsNum, fontSize = 10.sp, textAlign = TextAlign.Center, style = MullTextStyle
                    )
                    tutorialHint != null -> Text(
                        tutorialHint,
                        color = Gold, fontSize = 11.sp, lineHeight = 15.sp, textAlign = TextAlign.Center, style = MullTextStyle,
                        modifier = Modifier.widthIn(max = 430.dp)
                    )
                }
            }

            // ── Karty ────────────────────────────────────────────────────────
            // Stejná mezera nad kartami (7 + slot 14 + 7) i pod nimi (21 + 7)
            Row(Modifier.padding(bottom = 21.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            showGlow    = false,
                            ownLight    = forcedCardBaseId == null   // tutoriál: svítí jen karta, kterou má vyměnit
                        )
                        // Tutoriál: karta, kterou je třeba vyměnit
                        if (forcedCardBaseId != null && card.baseId == forcedCardBaseId && !isSelected && !busy) {
                            Box(Modifier.matchParentSize().tutorialCardGlow())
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
                    "${s.mulliganSwap} (88)".uppercase(),   // o číslici navíc: měření vychází o pár px užší než vykreslený text
                    obsLabelStyle(11.sp, Color.White)
                ).size.width.toDp()
            } + 44.dp   // + paddingH 22 dp z obou stran
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val canSkip = !locked && forcedCardBaseId == null
                ObsButton(
                    text      = s.mulliganPlayNoSwap,
                    modifier  = Modifier.height(36.dp),
                    fontSize  = 11.sp,
                    enabled   = canSkip,
                    paddingH  = 22.dp,
                    onClick   = {
                        onSkip()
                        // Bez výměny se nic nedolízává → rovnou do ruky.
                        // Online (startHandoff != null) se čeká na soupeře.
                        if (onFinished != null && startHandoff == null) phase = MulliganAnim.HANDOFF
                    }
                )
                ObsButton(
                    text      = if (canConfirm) "${s.mulliganSwap} (${selectedIds.size})" else s.mulliganSwap,
                    modifier  = Modifier.width(swapMinWidth).height(36.dp).tutorialGlow(forcedCardBaseId != null && canConfirm, corner = 5.dp),
                    // Hlavní akce = bronz; dokud není co měnit, tmavé a ztlumené
                    primary   = canConfirm,
                    fontSize  = 11.sp,
                    enabled   = canConfirm,
                    paddingH  = 4.dp,   // šířku drží swapMinWidth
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
            DialogTitle(LocalStrings.current.lostCardsTitle, fontSize = 15.sp)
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
                        .moreArrows(scroll).horizontalScrollRail(scroll)
                        .horizontalScroll(scroll)
                        .padding(horizontal = 14.dp),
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
                                    .cardGlow(badgeColor) { 0.8f }
                                    .clip(RoundedCornerShape(3.dp))
                            ) {
                                CardView(card = entry.card, canPlay = false, discardMode = false, onClick = {})
                            }
                            // Štítek, ne tlačítko
                            Text(
                                badgeText,
                                style    = obsLabelStyle(7.sp, badgeColor),
                                modifier = Modifier.forgedPlate().padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            ObsButton(
                text     = LocalStrings.current.close,
                modifier = Modifier.height(34.dp),
                fontSize = 11.sp,
                paddingH = 28.dp,
                onClick  = onDismiss
            )
        }
    }
}

// ─── Statistiky hráče (online, klepnutí na avatar v horní liště) ──────────────
/**
 * Okno se statistikami hráče nebo soupeře v online zápase, obsah viz [PlayerInfoPanel].
 * Data přišla se zahájením zápasu (MATCH_FOUND), nic se nenačítá.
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
    bannerSkin: String,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD8000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        DialogPanel(
            modifier = Modifier
                .clickable(enabled = false, onClick = {})
                .width(500.dp),
            bottomPadding = 20.dp,
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            PlayerInfoPanel(name, avatar, level, modeLabel, isMe, rating, stats, abilities, bannerSkin)
            ObsButton(
                text     = s.close,
                modifier = Modifier.height(34.dp),
                fontSize = 11.sp,
                paddingH = 28.dp,
                onClick  = onDismiss
            )
        }
    }
}

/**
 * Okno soupeře v kampani a roguelike (klepnutí na jeho portrét): stejná hlavička jako [PlayerInfoPanel],
 * místo výsledků prapor a popis. V kampani i příběh z úvodu před bojem, roguelike soupeř má popis podle archetypu.
 */
@Composable
internal fun OpponentInfoOverlay(opponent: CampaignOpponent, place: String?, bannerSkin: String, onDismiss: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color(0xD8000000)).clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        DialogPanel(
            modifier = Modifier.clickable(enabled = false, onClick = {}).width(500.dp),
            bottomPadding = 20.dp,
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            InfoHeader(opponent.displayName.removeSuffix(" ★"), opponent.portrait, isMe = false, listOfNotNull(opponent.displayTitle.ifBlank { null }, place))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                WavingBanner(bannerSkinDrawable(bannerSkin), phase = 2.1f, Modifier.size(70.dp, 128.dp))
                Column(
                    Modifier.weight(1f).heightIn(max = 150.dp).run { val st = rememberScrollState(); scrollRail(st).verticalScroll(st) },
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(opponent.displayDescription.trim(), color = Color(0xFFE8C467), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold)
                    opponent.storyBefore?.let { Text(it, color = Color(0xFFEDE0C4), fontSize = 12.sp, lineHeight = 16.sp) }
                }
            }
            ObsButton(LocalStrings.current.close, Modifier.height(34.dp), fontSize = 11.sp, paddingH = 28.dp, onClick = onDismiss)
        }
    }
}

/** Hlavička okna hráče i soupeře: portrét a jméno se středí jako celek, pod jménem řádek [sub]; pod ní linka. */
@Composable
private fun InfoHeader(name: String, avatar: String, isMe: Boolean, sub: List<String>, mirrored: Boolean = false) {
    Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        if (!mirrored) ArenaPortrait(avatar, null, isPlayer = isMe, active = true)
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            CampaignTitle(name, fontSize = nameSize(name) * 1.15f, gradient = if (isMe) TitleTeal else TitleBlood)
            Text(
                sub.joinToString("  ·  "),
                style = obsLabelStyle(11.sp, BronzeText, 0.8.sp).copy(shadow = Shadow(Color.Black, Offset(0f, 2f), 6f)), maxLines = 1
            )
        }
        if (mirrored) ArenaPortrait(avatar, null, isPlayer = isMe, active = true)
    }
    BronzeDivider(Modifier.fillMaxWidth(), alpha = 0.6f)
}

/**
 * Okno hráče – statistiky v zápase i úvod „versus“. Všechno je souměrné podle svislé osy: nahoře řádek
 * s portrétem, jménem a úrovní, pod ním prapor uprostřed a výsledky po jeho stranách
 * (vlevo hodnocení a výhry, vpravo úspěšnost a prohry), dole poměr výher a schopnosti vedle sebe.
 * [mirrored] = portrét vpravo od jména (soupeř ve „versus“, ať se obě okna zrcadlí).
 */
@Composable
internal fun ColumnScope.PlayerInfoPanel(
    name: String, avatar: String, level: Int, modeLabel: String?, isMe: Boolean, rating: Int?, stats: OnlineModeStats?,
    abilities: List<PassiveAbility>, bannerSkin: String, mirrored: Boolean = false
) {
    val s = LocalStrings.current
    val played = stats?.takeIf { it.games > 0 }
    InfoHeader(name, avatar, isMe, listOfNotNull(if (level >= 0) s.profileLevel.format(level) else null, modeLabel), mirrored)

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatTile(R.drawable.star_icon, rating?.toString() ?: "–", s.statRating, Modifier.fillMaxWidth())
            CountTile("${played?.wins ?: 0}", s.profileWins, Color(0xFF8FDB97))
        }
        WavingBanner(bannerSkinDrawable(bannerSkin), phase = if (isMe) 0f else 2.1f, Modifier.size(58.dp, 106.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatTile(R.drawable.trophy_icon, if (played != null) "${played.winRate} %" else "–", s.profileWinRate, Modifier.fillMaxWidth())
            CountTile("${played?.losses ?: 0}", s.profileLosses, Color(0xFFF0857D))
        }
    }
    if (played != null) WinLossBar(played, showGames = modeLabel != null) else Text(s.vsFirstGame, color = StatsMuted, fontSize = 10.sp, textAlign = TextAlign.Center)

    if (abilities.isEmpty()) Text(s.vsNoAbilities, color = StatsMuted, fontSize = 10.sp, textAlign = TextAlign.Center)
    else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
        abilities.take(2).forEach { a ->
            Column(Modifier.weight(1f, fill = abilities.size > 1), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Image(painterResource(a.iconRes), contentDescription = null, modifier = Modifier.size(15.dp))
                    Text(a.localizedTitle(), style = obsLabelStyle(11.sp, ObsText, 0.3.sp), maxLines = 1)
                }
                Text(a.localizedDescription(), color = StatsMuted, fontSize = 9.sp, lineHeight = 11.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Počet výher nebo proher: stejné pole jako [StatTile], místo ikony nese význam barva čísla. */
@Composable
private fun CountTile(value: String, label: String, color: Color) = TexturedPanel(R.drawable.plain_button, Modifier.fillMaxWidth().height(50.dp)) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(value, style = obsLabelStyle(16.sp, color), maxLines = 1)
        Text(label.uppercase(), style = obsLabelStyle(7.5.sp, ObsTextMuted, letterSpacing = 0.6.sp), maxLines = 1)
    }
}

/** Velikost jména hráče v nadpisu: server dovolí 20 znaků, dlouhé se zmenší, ať zůstane na jednom řádku. */
internal fun nameSize(name: String) = (17f * minOf(1f, 13f / name.length.coerceAtLeast(1))).sp

/** Vedlejší text na pergamenu okna – ObsTextMuted je na hnědé málo čitelný. */
private val StatsMuted = Color(0xFFCDBFA8)

/** Poměr výher (zeleně zleva) a proher (červeně zprava) v jedné drážce; mezera uprostřed = remízy. */
@Composable
private fun WinLossBar(stats: OnlineModeStats, showGames: Boolean) {
    val s = LocalStrings.current
    val win = Color(0xFF5FB56A); val loss = Color(0xFFC2463F)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(Modifier.fillMaxWidth().height(8.dp).drawBehind {
            val g = stats.games.toFloat()
            drawGauge(win, 0f, stats.wins / g)
            // Druhá výplň bez vlastní drážky – ta už je nakreslená
            if (stats.losses > 0) clipRect(left = size.width * (1f - stats.losses / g)) { drawGauge(loss, 1f - stats.losses / g, 1f) }
        })
        // V nižším okně „versus“ dostane místo popis schopností
        if (showGames) Text(
            listOfNotNull("${s.profileGames}  ${stats.games}", if (stats.draws > 0) "${s.statDraws}  ${stats.draws}" else null).joinToString("   ·   "),
            color = StatsMuted, fontFamily = ObsNum, fontSize = 10.sp, fontWeight = FontWeight.Bold
        )
    }
}

// ─── Game Over ────────────────────────────────────────────────────────────────
/** Nadpis a věta, jak hra skončila. */
internal fun resultTexts(result: GameResult, s: AppStrings): Pair<String, String> = when (result) {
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

@Composable
fun GameOverDialog(result: GameResult, onRestart: () -> Unit, onMenu: () -> Unit, onReview: () -> Unit = {}, onReplay: () -> Unit = {}) {
    val s = LocalStrings.current
    val (title, sub) = resultTexts(result, s)
    val isWin = result.isPlayerWin()

    GameDialog(onDismissRequest = {}) {
        DialogPanel(bottomPadding = 28.dp) {
            // Nadpis výsledku stejně jako v kampani (Cinzel + přechod), bez poháru/lebky
            val isDraw = result.isDraw
            DialogTitle(
                title,
                fontSize = 25.sp,
                gradient = when { isWin -> TitleGold; isDraw -> TitleSilver; else -> TitleBlood }
            )
            Spacer(Modifier.height(8.dp))
            Text(sub, color = TextPrimary, fontSize = 13.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            ObsButton(
                text     = s.resultPlayAgain.uppercase(),
                modifier = Modifier.fillMaxWidth().height(38.dp),
                primary  = true,
                fontSize = 13.sp,
                onClick  = onRestart
            )
            Spacer(Modifier.height(8.dp))
            ObsButton(
                text     = LocalStrings.current.inspectGameCaps,
                modifier = Modifier.fillMaxWidth().height(38.dp),
                fontSize = 13.sp,
                onClick  = onReview
            )
            Spacer(Modifier.height(8.dp))
            ObsButton(
                text     = s.resultBackToMenu.uppercase(),
                modifier = Modifier.fillMaxWidth().height(38.dp),
                fontSize = 13.sp,
                onClick  = onMenu
            )
        }
    }
}

