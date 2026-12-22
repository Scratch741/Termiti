package com.example.termiti

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Po jaké době klidného podržení se karta zvedne, i když se prst ještě nepohnul. */
private const val HOLD_CATALOG_MS = 320L
private const val HOLD_DECK_MS = 320L
/** O kolik se prst musí posunout, než se karta zvedne. */
private val LIFT_DIST = 16.dp
/** Pás u mezery mezi řadami karet (podíl výšky karty), kde vodorovný tah jen listuje. */
private const val PAGE_BAND = .16f
/** Rychlý švih doprava v albu = předchozí stránka, ne přesun karty. */
private const val FLICK_MS = 340L

/** Tažená karta v Tvorbě balíčku. Souřadnice jsou v místě, kde leží [DeckDragGhost] (celá obrazovka editoru). */
@Stable
internal class DeckDragState(private val scope: CoroutineScope) {
    var card by mutableStateOf<Card?>(null); private set
    var fromDeck by mutableStateOf(false); private set
    /** Kartu lze přidat (volná kopie, místo v balíčku). Když ne, jde zvednout, ale do balíčku nepadne. */
    var valid by mutableStateOf(true); private set
    var pos by mutableStateOf(Offset.Zero); private set
    var tilt by mutableFloatStateOf(0f)
    var overlay: LayoutCoordinates? = null
    var deckArea: LayoutCoordinates? = null
    private var origin = Offset.Zero
    private var returning = false

    val overDeck: Boolean get() = deckArea?.takeIf { it.isAttached }
        ?.let { a -> overlay?.takeIf { it.isAttached }?.localBoundingBoxOf(a) ?: Rect.Zero }?.contains(pos) == true
    val busy: Boolean get() = card != null

    fun toOverlay(node: LayoutCoordinates?, p: Offset): Offset {
        val o = overlay ?: return pos
        return if (node?.isAttached == true && o.isAttached) o.localPositionOf(node, p) else pos
    }
    fun pick(c: Card, deck: Boolean, ok: Boolean, at: Offset) { returning = false; fromDeck = deck; valid = ok; pos = at; origin = at; tilt = 0f; card = c }
    fun move(at: Offset) { tilt = (tilt * .7f + (at.x - pos.x) * .3f).coerceIn(-11f, 11f); pos = at }
    fun clear() { if (!returning) card = null }
    /** Karta nikam nedopadla → vrátí se, odkud přišla. */
    fun flyBack() {
        returning = true
        val from = pos
        scope.launch {
            Animatable(0f).animateTo(1f, tween(190, easing = FastOutSlowInEasing)) { if (returning) pos = from + (origin - from) * value }
            if (returning) { returning = false; card = null }
        }
    }
}

/**
 * Přetahování jako v Hearthstone. Z alba ([fromDeck] = false) se karta zvedne pohybem doprava, nahoru, dolů nebo
 * podržením; pohyb doleva a rychlý švih doprava ([onPageBack]) listují stránky. Vodorovný tah začatý u mezery mezi
 * řadami ([gapBelow] = mezera je pod kartou, false = nad ní) listuje vždy, oběma směry. Ze seznamu balíčku se zvedne pohybem
 * doleva nebo podržením, svislý pohyb dál posouvá seznam. Klepnutí nechává na clickable (náhled karty).
 */
@Composable
internal fun Modifier.deckDrag(
    state: DeckDragState, card: Card, fromDeck: Boolean, valid: Boolean,
    onDrop: () -> Unit, onPageBack: () -> Unit = {}, gapBelow: Boolean? = null
): Modifier {
    val ok by rememberUpdatedState(valid)
    val drop by rememberUpdatedState(onDrop)
    val pageBack by rememberUpdatedState(onPageBack)
    val haptic = LocalHapticFeedback.current
    val node = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return this
        .onGloballyPositioned { node[0] = it }
        .pointerInput(card.id, fromDeck, gapBelow) {
            val hold = if (fromDeck) HOLD_DECK_MS else HOLD_CATALOG_MS
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (state.busy) return@awaitEachGesture
                var picked = false; var moved = false; var done = false; var elapsed = 0L
                var aimed = false       // směr už patří kartě, zvedne se po LIFT_DIST
                val inBand = when (gapBelow) { null -> false; true -> down.position.y > size.height * (1 - PAGE_BAND); false -> down.position.y < size.height * PAGE_BAND }
                fun pick(p: Offset) {
                    picked = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    state.pick(card, fromDeck, fromDeck || ok, state.toOverlay(node[0], p))
                }
                try {
                    while (true) {
                        val ev = if (picked || aimed || inBand) awaitPointerEvent()
                                 else withTimeoutOrNull((hold - elapsed).coerceAtLeast(1)) { awaitPointerEvent() }
                        if (ev == null) { pick(down.position); continue }
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        elapsed = ch.uptimeMillis - down.uptimeMillis
                        val d = ch.position - down.position
                        if (!ch.pressed) {
                            if (moved) {
                                ch.consume(); done = true
                                val over = state.overDeck
                                when {
                                    fromDeck && !over        -> { state.clear(); drop() }
                                    !fromDeck && over && ok  -> { state.clear(); drop() }
                                    !fromDeck && !over && elapsed < FLICK_MS && d.x > 30.dp.toPx() && d.x > abs(d.y) * 1.3f
                                                             -> { state.clear(); pageBack() }
                                    else                     -> state.flyBack()
                                }
                            }
                            break
                        }
                        if (!moved && !aimed && d.getDistance() > viewConfiguration.touchSlop) {
                            if (fromDeck) {
                                // Svislý a pravý tah patří seznamu, z balíčku se bere jen jasným tahem vlevo (nebo podržením)
                                if (!picked && !(d.x < 0 && abs(d.x) > abs(d.y) * 1.3f)) break
                            } else {
                                // Pohyb zatím nikdo nespotřeboval → převezme ho stránkování
                                if (d.x < 0 && abs(d.x) > abs(d.y) * .7f) break
                                if (inBand && abs(d.x) > abs(d.y)) break
                            }
                            aimed = true
                        }
                        if (aimed && !moved) {
                            ch.consume()
                            if (d.getDistance() > LIFT_DIST.toPx()) { if (!picked) pick(ch.position); moved = true }
                        }
                        if (moved) { ch.consume(); state.move(state.toOverlay(node[0], ch.position)) }
                    }
                } finally { if (picked && !done) state.clear() }
            }
        }
}

/** Karta pod prstem: nad albem celá karta, nad balíčkem se promění v řádek seznamu. */
@Composable
internal fun DeckDragGhost(state: DeckDragState) {
    Box(Modifier.fillMaxSize().onGloballyPositioned { state.overlay = it }) {
        val card = state.card ?: return@Box
        val over = state.overDeck
        val asRow by animateFloatAsState(if (over && state.valid) 1f else 0f, tween(130), label = "ghost_row")
        // Náklon od pohybu se v klidu srovná
        LaunchedEffect(card) { while (true) withFrameNanos { if (abs(state.tilt) > .05f) state.tilt *= .9f } }
        Box(
            Modifier.requiredSize(0.dp).graphicsLayer { translationX = state.pos.x; translationY = state.pos.y; clip = false },
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.requiredSize(100.dp, 140.dp)
                    .graphicsLayer {
                        val k = 1.08f - .5f * asRow
                        scaleX = k; scaleY = k; rotationZ = state.tilt * (1 - asRow)
                        alpha = (1 - asRow) * (if (state.valid) 1f else .6f)
                        clip = false
                    }
                    .cardGlow(if (state.fromDeck) CardLight.Discard else CardLight.Playable) { if (state.valid) 1f - asRow else 0f }
            ) { CardPreview(card = card) }
            if (asRow > 0.01f) Box(
                Modifier.wrapContentSize(unbounded = true).requiredWidth(250.dp).graphicsLayer { alpha = asRow; val k = .8f + .22f * asRow; scaleX = k; scaleY = k }
            ) { DeckCardRow(card = card, count = 1, onClick = null) }
        }
    }
}
