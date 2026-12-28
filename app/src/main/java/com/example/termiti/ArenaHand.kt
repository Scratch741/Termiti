package com.example.termiti

import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Size
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Výška plochy ruky v rozložení Aréna. Je vyšší než samotný vějíř, aby se do ní vešla
 * zvětšená zaměřená karta. Plocha nemá vlastní gesta – dotyky mimo karty projdou dál
 * (tlačítka, hrady pod ní).
 */
internal val ARENA_HAND_BOX = 250.dp

/** Pás ruky v klidu (od spodní hrany): tažená karta nad ním se zahraje. */
internal val ARENA_HAND_BAND = 150.dp
/** Pruh u levého i pravého kraje (podíl šířky), kde se tažená karta zahodí v kterékoli výšce. */
internal const val DISCARD_SIDE = 1f / 6f

/** Pozice karty ve vějíři: střed (v rámci plochy ruky) a natočení ve stupních. */
internal data class FanSlot(val x: Float, val y: Float, val rot: Float)

/**
 * Vějíř: karty rozložené po oblouku o poloměru [radius] kolem společného bodu. Střed
 * prostřední karty je [centerX], [centerY]; [down] = true → bod otáčení je pod kartami
 * (moje ruka, krajní karty klesají), false → nad nimi (ruka soupeře, krajní karty stoupají).
 * Úhel každé karty sedí přesně s její polohou na oblouku.
 */
internal fun fanSlot(i: Int, n: Int, step: Float, radius: Float, centerX: Float, centerY: Float, down: Boolean): FanSlot {
    val phi = (i - (n - 1) / 2f) * step / radius
    val dx  = radius * sin(phi)
    val dy  = radius * (1f - cos(phi))
    val deg = Math.toDegrees(phi.toDouble()).toFloat()
    return if (down) FanSlot(centerX + dx, centerY + dy, deg)
           else      FanSlot(centerX + dx, centerY - dy, -deg)
}

/** Stín karet v ruce (výška nad stolem) a jeho tvar. */
/** Přesah předkresleného stínu karty (arena_card_shadow.png je karta + 16 dp z každé strany). */
private val CARD_SHADOW = 16.dp

// Velikosti karty v ruce (násobek přirozených 100 × 140 dp)
private const val HAND_SCALE      = 0.95f   // v klidu
private const val HAND_ZOOM_SCALE = 1.30f   // přiblížená ruka
private const val FOCUS_SCALE     = 1.62f   // zaměřená karta – celý text jde v klidu přečíst
private const val HAND_TEX        = FOCUS_SCALE // rozlišení textury karty

/** O kolik se prst musí posunout, než se karta utrhne z ruky (systémových 8 dp bylo moc málo). */
private val HAND_DRAG_SLOP = 20.dp
/** Rychlé ťuknutí se smí svézt až sem a pořád je to klepnutí. */
private val HAND_TAP_REACH = 28.dp

/**
 * Moje ruka v rozložení Aréna – vějíř jako v Hearthstone.
 *
 * - **V klidu** jsou karty menší a překrývají se v oblouku.
 * - **Klepnutí na kartu** ([onTapCard]) ruku přiblíží: karty se zvětší, rozprostřou skoro
 *   přes celou šířku (téměř bez překrytí) a oblouk se srovná. Klepnutá karta je navíc
 *   **zaměřená** – narovná se, vyjede nahoru, zvětší se a ostatní jí uhnou, takže jde
 *   přečíst celý popis. Dotyk jiné karty v přiblížené ruce ([onPressCard]) přepne zaměření.
 * - Tažení karty ruku hned vrátí do klidu (řeší GameScreen přes dragGhost).
 *
 * Natočení a zvětšení je ve vrstvě VNĚ gest, takže dotyková plocha odpovídá tomu, co je
 * vidět (v LazyRow se oblouk kreslil až uvnitř gesta a karty šly chytit jen za levou část).
 * Zdroj letu/tažení je nenatočená poloha karty – tažená kopie má přirozenou velikost.
 */
@Composable
fun ArenaHand(
    hand: List<Card>,
    isPlayerTurn: Boolean,
    playerResources: Map<ResourceType, Int>,
    onPlayCard: (Card) -> Unit,
    onDiscardCard: (Card) -> Unit,
    playerWallHp: Int,
    playerCastleHp: Int,
    oppResources: Map<ResourceType, Int>,
    lastPlayedType: String?,
    onLongPressCard: ((Card) -> Unit)?,
    /** Hradby soupeře (✓/✗ u Průlomu). */
    oppWallHp: Int? = null,
    oppCursed: Boolean = false,
    uniqueDeck: Boolean = false,
    animateDraws: Boolean,
    canDiscard: Boolean,
    zoomed: Boolean,
    focusKey: String?,
    onPressCard: (String) -> Unit,
    onTapCard: (String) -> Unit,
    /** Karta pod prstem nebo zvětšená v ruce (id, null = žádná) a kam by ji puštění poslalo (look/play/discard) – online se ukáže soupeři. */
    onHoldCard: (String?, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    /** Balíček majitele ruky – podle něj se pozná líznutá karta od vytvořené. */
    deck: List<Card>? = null,
    /** Tutoriál: karta, kterou má hráč zahrát/zahodit (svítí zlatě), "" = žádná, null = tutoriál neběží. */
    tutorialCardBaseId: String? = null,
    /** Strop ruky pro počítadlo pod kartami. */
    maxHand: Int = 7
) {
    val flight   = LocalFlightOverlay.current
    val dragMode = flight != null
    val density  = LocalDensity.current
    var handRect by remember { mutableStateOf<Rect?>(null) }
    val pressCard by rememberUpdatedState(onPressCard)
    val tapCard   by rememberUpdatedState(onTapCard)
    // Jen „táhne se / netáhne“ – samotný dragGhost se mění každý snímek tažení
    // Předkreslený rozmazaný stín karty (bitmapa) – shadowElevation u 8 natočených karet
    // se přepočítával každý snímek a ke konci hry srážel plynulost (měřeno: 40 % zaseknutých snímků)
    val cardShadow = androidx.compose.ui.res.painterResource(R.drawable.arena_card_shadow)
    val dragging by remember(flight) { androidx.compose.runtime.derivedStateOf { flight?.dragGhost != null } }
    var pressedKey by remember { mutableStateOf<String?>(null) }
    val holdCard by rememberUpdatedState(onHoldCard)
    val enlarged by rememberUpdatedState(focusKey.takeIf { zoomed })
    LaunchedEffect(Unit) {
        androidx.compose.runtime.snapshotFlow {
            val g = flight?.dragGhost?.takeIf { it.land == 0f }
            if (g != null) g.card.id to when {
                g.zone == DragZone.PLAY && g.playable -> "play"
                g.zone == DragZone.DISCARD && canDiscard -> "discard"
                else                                  -> "look"
            } else (pressedKey ?: enlarged)?.substringBefore("#dup") to "look"
        }.collect { (id, mode) -> holdCard(id, mode) }
    }
    val zoom     = zoomed && !dragging
    val bandPx   = with(density) { ARENA_HAND_BAND.toPx() }

    // Unikátní klíče (online server může poslat dvě karty se stejným id) – viz HandPanel
    val handKeys = run {
        val seen = HashMap<String, Int>()
        hand.map { card ->
            val n = seen.getOrDefault(card.id, 0)
            seen[card.id] = n + 1
            if (n == 0) card.id else "${card.id}#dup$n"
        }
    }
    // Animace lízání: nové karty přilétají zprava (od balíčku), úvodní ruka ne
    val dealtIds = remember { mutableStateOf(hand.map { it.id }.toSet()) }
    val newIds   = if (animateDraws) hand.map { it.id }.filter { it !in dealtIds.value } else emptyList()
    val conjured = conjuredIds(hand, newIds, deck)
    LaunchedEffect(handKeys) { dealtIds.value = hand.map { it.id }.toSet() }

    // Ztmavení za přiblíženou rukou – světlé pozadí bojiště pak neruší čtení karet
    val dim = animateFloatAsState(if (zoom) 1f else 0f, tween(220), label = "handDim")

    BoxWithConstraints(modifier.onGloballyPositioned { handRect = it.boundsInRoot() }) {
        // Hodnota se čte až při kreslení – ruka se kvůli ztmavení nepřekomponovává
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(ARENA_HAND_BOX)
                .graphicsLayer { alpha = dim.value }
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))))
        )

        // Počítadlo pod vějířem; v přiblížené ruce by leželo přes karty, tak zmizí
        ArenaHandCount(hand.size, maxHand, Modifier.align(Alignment.BottomCenter).zIndex(600f).padding(bottom = 2.dp).graphicsLayer { alpha = 1f - dim.value })

        val n      = hand.size
        val px     = { v: Float -> v * density.density }       // dp → px
        val W      = constraints.maxWidth.toFloat()
        val H      = constraints.maxHeight.toFloat()
        val cx     = W / 2f
        val cardW  = px(100f)
        val cardH  = px(140f)

        // ── Klid: oblouk, krok po oblouku 44–80 dp (5 karet skoro vedle sebe, plná ruka víc přes sebe)
        val restStep = if (n <= 1) 0f else px(((330f / (n - 1)).coerceIn(44f, 80f)) * HAND_SCALE)
        // Vedle vějíře v klidu (střed karty dál než tohle od středu ruky) se karta zahazuje
        val sideX    = maxOf(restStep * (n - 1) / 2f + cardW * HAND_SCALE / 2f + px(30f), px(150f))
        // Nad rukou se zahazuje v pruhu u kraje; okrajová karta tažená rovně nahoru do něj nesmí spadnout
        val sideColumn = maxOf(W * (0.5f - DISCARD_SIDE), sideX)
        // ── Přiblížení: skoro rovná řada přes celou šířku, mezi kartami jen malá mezera
        val zW       = cardW * HAND_ZOOM_SCALE
        val zoomStep = if (n <= 1) 0f else minOf(zW + px(4f), (W - px(24f) - zW) / (n - 1))
        val step     = if (zoom) zoomStep else restStep
        val radius   = if (zoom) px(3200f) else px(900f * HAND_SCALE)
        val scale    = if (zoom) HAND_ZOOM_SCALE else HAND_SCALE
        val margin   = if (zoom) px(8f) else px(27f)
        val cy       = H - margin - cardH / 2f * scale

        val focusIdx = if (zoom) handKeys.indexOf(focusKey) else -1
        // Sousedé zaměřené karty uhnou do stran, aby zvětšená karta nikoho nepřekrývala
        val push = if (focusIdx < 0) 0f else ((cardW * FOCUS_SCALE - step) / 2f).coerceAtLeast(0f) * 0.75f

        // Světlo pod kartami se pomalu přelévá; hodiny jsou jedny pro celou ruku, čtou se až při kreslení
        // a běží jen když je co zahrát
        val flowing = dragMode && isPlayerTurn && hand.any { it.isXCost || (playerResources[it.costType] ?: 0) >= it.effectiveCost }
        val flow = if (flowing) androidx.compose.animation.core.rememberInfiniteTransition(label = "handLight").animateFloat(
            0f, 2f * Math.PI.toFloat(),
            androidx.compose.animation.core.infiniteRepeatable(tween(HAND_LIGHT_MS, easing = androidx.compose.animation.core.LinearEasing)), label = "flow"
        ) else null

        if (HandPrices.off != 0) LaunchedEffect(HandPrices.off) { kotlinx.coroutines.delay(HandPrices.MAX_MS); HandPrices.release() }

        hand.forEachIndexed { idx, card ->
            val handKey = handKeys[idx]
            key(handKey) {
                val focused = idx == focusIdx
                val slot = fanSlot(idx, n, step, radius, cx, cy, down = true)
                val fw   = cardW * FOCUS_SCALE / 2f + px(8f)
                val tx = when {
                    focused        -> slot.x.coerceIn(fw, W - fw)
                    focusIdx < 0   -> slot.x
                    idx < focusIdx -> slot.x - push
                    else           -> slot.x + push
                }
                val lifted = !focused && pressedKey == handKey && !zoom
                val ty = when {
                    focused -> H - px(6f) - cardH / 2f * FOCUS_SCALE
                    lifted  -> slot.y - px(16f)
                    else    -> slot.y
                }
                val tr = if (focused) 0f else slot.rot
                val ts = when { focused -> FOCUS_SCALE; lifted -> scale * 1.06f; else -> scale }

                val spec = spring<Float>(dampingRatio = 0.82f, stiffness = 520f)
                val ax by animateFloatAsState(tx, spec, label = "fanX")
                val ay by animateFloatAsState(ty, spec, label = "fanY")
                val ar by animateFloatAsState(tr, spec, label = "fanRot")
                val asc by animateFloatAsState(ts, spec, label = "fanScale")

                val affordable = card.isXCost || (playerResources[card.costType] ?: 0) >= card.effectiveCost
                // Tutoriál: barevná je jen karta, kterou krok chce; jiná se z tažení hned vrátí do ruky
                val playable   = isPlayerTurn && affordable && (tutorialCardBaseId == null || card.baseId == tutorialCardBaseId)
                val discardOk  = isPlayerTurn && canDiscard
                // Archmág: cena i světlo se změní až se zásahem blesku; hrát kartu jde už teď
                val shown = HandPrices.shown(card, idx)
                val lit   = playable && (shown === card || shown.isXCost || (playerResources[shown.costType] ?: 0) >= shown.effectiveCost)

                val met = cardConditionMet(card, playerResources, playerWallHp, playerCastleHp, oppResources, lastPlayedType, oppWallHp, oppCursed, uniqueDeck)
                val light = if (dragMode) handLight(card, lit, met) else null

                val conjureIdx = remember(card.id) { newIds.filter { it in conjured }.indexOf(card.id) }
                val appearIdx = remember(card.id) { newIds.filter { it !in conjured }.indexOf(card.id) }
                val flyIn     = remember(card.id) { Animatable(if (appearIdx >= 0) 1f else 0f) }
                var flyStartPx by remember(card.id) { mutableFloatStateOf(0f) }
                val touchNode = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
                var cardPos by remember(card.id) { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
                // Vytvořená karta se zhmotní rovnou na svém místě
                val conj = conjureProgress(card.id, conjureIdx >= 0, conjureIdx, Size(cardW * HAND_SCALE, cardH * HAND_SCALE)) {
                    androidx.compose.ui.geometry.Offset(cardPos.x + cardW / 2f, cardPos.y + cardH / 2f)
                }
                val conjMask = remember(card.id) { if (conjureIdx >= 0) BurnMask(magic = true) else null }
                if (appearIdx >= 0) LaunchedEffect(card.id) {
                    kotlinx.coroutines.delay(DRAW_STAGGER_MS * appearIdx)
                    SoundManager.playCardDraw()
                    flyIn.animateTo(0f, tween(durationMillis = DRAW_FLIGHT_MS, easing = FastOutSlowInEasing))
                }

                Box(
                    Modifier
                        // Zaměřená karta je nad ostatními (i pro dotyk)
                        .zIndex(if (focused) 1000f else if (pressedKey == handKey) 500f else idx.toFloat())
                        .offset { IntOffset((ax - cardW / 2f).roundToInt(), (ay - cardH / 2f).roundToInt()) }
                        .size(100.dp, 140.dp)
                        // Zdroj letu/tažení = nenatočená poloha karty (vně natočení a zvětšení)
                        .trackFlightSource(card.id)
                        .onGloballyPositioned { c ->
                            flyStartPx = c.findRootCoordinates().size.width - c.positionInRoot().x
                            cardPos = c.positionInRoot()
                        }
                        // Natočení, zvětšení a přílet líznuté karty. Gesta jsou až ZA touto
                        // vrstvou → dotyková plocha je natočená a zvětšená stejně jako karta.
                        .graphicsLayer {
                            val p = flyIn.value
                            val deck = ArenaDecks.mine
                            if (p > 0f && deck != null) {
                                // Líznutá karta vyletí z balíčku a cestou doroste do velikosti v ruce
                                translationX = p * (deck.center.x - (cardPos.x + size.width / 2f))
                                translationY = p * (deck.center.y - (cardPos.y + size.height / 2f))
                                rotationZ    = ar * (1f - p) - 40f * p * (1f - p)
                                val k = asc + (deck.width / size.width - asc) * p
                                scaleX = k; scaleY = k
                            } else {
                                val startX = if (flyStartPx > 0f) flyStartPx else 700.dp.toPx()
                                translationX = p * startX
                                translationY = -p * 30.dp.toPx()
                                rotationZ    = ar + p * 8f
                                scaleX = asc; scaleY = asc
                            }
                            alpha = when {
                                p > 0.98f || conj.value > 0.99f -> 0f             // čeká na svůj delay
                                flight?.isHiddenByDrag(card.id) == true -> 0f     // táhne se kopie
                                else -> 1f
                            }
                            clip  = false
                        }
                        // Stín pod kartou – karta pak leží nad okrajem stolu, ne ve vzduchu.
                        // Bitmapa 16 dp přes okraje karty, posunutá o 5 dp dolů.
                        .drawBehind {
                            val pad = CARD_SHADOW.toPx()
                            translate(left = -pad, top = -pad + 5.dp.toPx()) {
                                with(cardShadow) { draw(Size(size.width + 2 * pad, size.height + 2 * pad)) }
                            }
                        }
                        // Světlo zpod karty je mimo její texturu (HAND_TEX) → smí se hýbat, karta se nepřekresluje
                        .then(if (light != null) Modifier.cardGlow(light, { (flow?.value ?: 0f) + idx * 1.3f }) {
                            (if (card.isMorphing && !playable) .4f else 1f) * (1f - conj.value)
                        } else Modifier)
                        // Dotyk = zaměřit (v přiblížené ruce), klepnutí = přiblížit a zaměřit.
                        // Jen sleduje (Initial), nic nekonzumuje – tažení a dlouhý stisk běží dál.
                        // Pohyb prstu se měří v kořeni: karta se pod prstem zvedá a zvětšuje a její místní
                        // souřadnice by ukázaly pohyb, i když prst stojí (klepnutí pak nevyšlo).
                        .onGloballyPositioned { touchNode[0] = it }
                        .then(if (dragMode) Modifier.pointerInput(handKey) {
                            fun root(p: androidx.compose.ui.geometry.Offset) =
                                touchNode[0]?.takeIf { it.isAttached }?.localToRoot(p) ?: p
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                val start = root(down.position)
                                pressCard(handKey)
                                pressedKey = handKey
                                var far = 0f
                                try {
                                    while (true) {
                                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        far = maxOf(far, (root(ch.position) - start).getDistance())
                                        if (!ch.pressed) {
                                            // Krátký dotyk s malým posunem je pořád klepnutí (i když se karta už stihla utrhnout)
                                            val time = ch.uptimeMillis - down.uptimeMillis
                                            if (time < viewConfiguration.longPressTimeoutMillis && far < HAND_DRAG_SLOP.toPx() ||
                                                time < 220 && far < HAND_TAP_REACH.toPx()) tapCard(handKey)
                                            break
                                        }
                                    }
                                } finally {
                                    if (pressedKey == handKey) pressedKey = null
                                }
                            }
                        } else Modifier)
                        .then(if (dragMode && isPlayerTurn) Modifier.cardDragToPlay(
                            card         = card,
                            canPlay      = playable,
                            canDiscard   = discardOk && (tutorialCardBaseId == null || card.baseId == tutorialCardBaseId),
                            // Dole stačí střed karty 42 dp nad okrajem: prst u okraje displeje dál nemůže.
                            // Zóny tažení podle pásu ruky v klidu (plocha ruky je vyšší kvůli zaměřené kartě)
                            handBounds   = { handRect?.let { Rect(it.center.x - sideX, it.bottom - bandPx, it.center.x + sideX, it.bottom - px(42f)) } },
                            sideColumn   = { sideColumn },
                            onPlay       = { onPlayCard(card) },
                            onDiscard    = { onDiscardCard(card) },
                            anyDirection = true,
                            slopDp       = HAND_DRAG_SLOP,
                            rotation     = { ar },
                            handScale    = { asc },
                            conditionMet = met,
                            xPreview     = cardPreviewInput(card, playerResources)
                        ) else Modifier)
                ) {
                  // Karta = hotová textura: zaoblený ořez a texty v natočené, měnící se vrstvě jsou pro
                  // RenderThread drahé (8 karet při přiblížení 12–15 ms na snímek, při 120 Hz je čas 8,3).
                  // Textura má rovnou velikost zaměřené karty (HAND_TEX), takže je ostrá i přiblížená a při
                  // změně velikosti se nepřekresluje. Přesah 16 dp kvůli světlu zpod karty (cardGlow).
                  Box(
                    Modifier
                        .then(if (conjMask != null) Modifier.conjured(conj, conjMask) else Modifier)
                        .requiredSize(132.dp, 172.dp),
                    contentAlignment = Alignment.Center
                  ) {
                   Box(
                    Modifier
                        .requiredSize(132.dp * HAND_TEX, 172.dp * HAND_TEX)
                        .graphicsLayer {
                            scaleX = 1f / HAND_TEX; scaleY = 1f / HAND_TEX
                            compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                        },
                    contentAlignment = Alignment.Center
                   ) {
                    // Samostatný Box: ve stejném řetězu by vrstva měla velikost vnitřního requiredSize a kartu by ořízla
                    Box(Modifier.requiredSize(132.dp, 172.dp).graphicsLayer { scaleX = HAND_TEX; scaleY = HAND_TEX }, contentAlignment = Alignment.Center) {
                    CardView(
                        card         = shown,
                        canPlay      = playable,
                        isComboCard  = card.isCombo,
                        discardMode  = false,
                        ownLight     = !dragMode,
                        dim          = !lit,   // mimo můj tah ztmavnou všechny
                        onClick      = { if (!dragMode) onPlayCard(card) },
                        onDiscard    = if (discardOk && !dragMode) { { onDiscardCard(card) } } else null,
                        onLongPress  = if (onLongPressCard != null) { { onLongPressCard(card) } } else null,
                        xPreview     = cardPreviewInput(card, playerResources),
                        conditionMet = met
                    )
                    // Tutoriál: karta, kterou má hráč zahrát / zahodit, svítí zlatě (nad kartou)
                    if (tutorialCardBaseId != null && card.baseId == tutorialCardBaseId)
                        Box(Modifier.requiredSize(102.dp, 142.dp).tutorialCardGlow())
                    }
                   }
                  }
                }
            }
        }
    }
}

/** Jak dlouho se světlo pod kartami přelévá dokola. */
private const val HAND_LIGHT_MS = 7000
