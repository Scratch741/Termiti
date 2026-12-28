package com.example.termiti

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Kam karta se středem [c] patří. Kraje obrazovky jsou zahození po celé výšce, i když už hráč v tomhle kole
 * zahodil (karta se pak vrátí do ruky) – jinak by ji pokus o druhé zahození nechtěně zahrál.
 */
internal fun dragZone(c: Offset, hand: Rect, sideColumn: Float, anyDirection: Boolean): DragZone = when {
    anyDirection && c.y < hand.top && abs(c.x - hand.center.x) > sideColumn -> DragZone.DISCARD
    c.y < hand.top -> DragZone.PLAY
    // Vedle vějíře (jen Aréna – posuvná ruka má vodorovný tah pro posun)
    anyDirection && (c.x < hand.left || c.x > hand.right) -> DragZone.DISCARD
    else -> DragZone.NONE
}

/**
 * Hraní tažením: kartu z ruky hráč přetáhne nad bojiště
 * a pustí (= zahraje), nebo ji odtáhne ke kraji obrazovky, v kterékoli výšce (= zahodí). Puštění jinde,
 * i dole pod rukou, kartu vrátí do ruky (dolů vede prst při vracení karty a u okraje překáží kryt telefonu).
 *
 * Tažená karta se kreslí ve vrstvě letu ([FlightOverlayState.dragGhost]); karta v ruce se
 * mezitím skryje (viz [isHiddenByDrag]). Při zahrání/zahození se puštěná pozice zapíše
 * do [FlightOverlayState.sources] a připíchne ([FlightOverlayState.pinnedSources]), takže
 * let do slotu uprostřed začne tam, kde hráč kartu pustil.
 *
 * Gesto začne jen převážně svislým pohybem – vodorovný tah dál posouvá ruku (LazyRow).
 *
 * @param handBounds  okraje panelu ruky (okenní souřadnice): střed karty nad horní hranou
 *                    = zahrát; s [anyDirection] vlevo a vpravo od okrajů = zahodit
 */
internal fun Modifier.cardDragToPlay(
    card: Card,
    canPlay: Boolean,
    canDiscard: Boolean,
    handBounds: () -> Rect?,
    onPlay: () -> Unit,
    onDiscard: () -> Unit,
    /** Vzdálenost od středu ruky (px), za kterou se karta zahodí i nad rukou – pruh u kraje po celé výšce. */
    sideColumn: () -> Float = { Float.MAX_VALUE },
    /** true = gesto začne pohybem libovolným směrem (ruka, která nejde posouvat – Aréna). */
    anyDirection: Boolean = false,
    /** Posun prstu na obrazovce, po kterém se karta utrhne (jen [anyDirection]); null = systémový. */
    slopDp: androidx.compose.ui.unit.Dp? = null,
    /** Natočení karty v ruce (vějíř Arény) – tažená kopie se z něj narovná. */
    rotation: () -> Float = { 0f },
    /** Zvětšení karty v ruce (vějíř Arény je menší) – na tuhle velikost se vracející se karta usadí. */
    handScale: () -> Float = { 1f },
    /** Fajfka / křížek podmínky a hodnota X na tažené kopii. */
    conditionMet: Boolean? = null,
    xPreview: Int? = null
): Modifier = composed {
    val flight = LocalFlightOverlay.current ?: return@composed this
    val density = androidx.compose.ui.platform.LocalDensity.current
    // Tažená karta má vždy přirozenou velikost (100 × 140 dp) se středem tam, kde je karta
    // v ruce – i když je ruka zmenšená nebo přiblížená. Let zahrání pak začíná ve stejné velikosti.
    val natW = with(density) { 100.dp.toPx() }
    val natH = with(density) { 140.dp.toPx() }
    val scope  = rememberCoroutineScope()
    // Běžící návrat do ruky – nové uchopení karty ho zruší
    val back   = remember { arrayOfNulls<kotlinx.coroutines.Job>(1) }
    val rotNow   by rememberUpdatedState(rotation)
    val scaleNow by rememberUpdatedState(handScale)
    val play     by rememberUpdatedState(onPlay)
    val discard  by rememberUpdatedState(onDiscard)
    val cond     by rememberUpdatedState(conditionMet)
    val xVal     by rememberUpdatedState(xPreview)
    val playOk   by rememberUpdatedState(canPlay)
    val discOk   by rememberUpdatedState(canDiscard)
    // Konec tahu, konec hry nebo odchod z obrazovky uprostřed tažení zruší gesto –
    // tažená kopie nesmí zůstat viset a karta v ruce skrytá.
    DisposableEffect(card.id) {
        onDispose { if (flight.dragGhost?.card?.id == card.id) flight.dragGhost = null }
    }

    fun zoneOf(r: Rect): DragZone = handBounds()?.let { dragZone(r.center, it, sideColumn(), anyDirection) } ?: DragZone.NONE

    /** Puštěná karta odchází (zahrání/zahození): let začne z [rect], karta v ruce zůstane skrytá. */
    fun release(rect: Rect, action: () -> Unit) {
        flight.pinnedSources[card.id] = true
        flight.sources[card.id] = rect
        flight.dragGhost = null
        action()
        // Odmítnuté zahrání (online server, tutoriál): kartu znovu ukáže časovač ve FlightOverlayBox
    }

    // Prst se počítá v souřadnicích kořene, ne karty: karta v ruce je natočená a zmenšená (vějíř
    // Arény), její místní posun měl jiný směr i délku a tažená karta prstu ujížděla.
    val node = remember { arrayOfNulls<LayoutCoordinates>(1) }

    this.onGloballyPositioned { node[0] = it }.pointerInput(card.id) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val slop = if (anyDirection && slopDp != null) {
                // Vzdálenost v kořeni – karta se pod prstem zvedá a její místní souřadnice ujíždějí
                val start = node[0]?.takeIf { it.isAttached }?.localToRoot(down.position) ?: return@awaitEachGesture
                var hit: androidx.compose.ui.input.pointer.PointerInputChange? = null
                while (hit == null) {
                    val ch = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                    if (!ch.pressed || ch.isConsumed) return@awaitEachGesture
                    val at = node[0]?.takeIf { it.isAttached }?.localToRoot(ch.position) ?: return@awaitEachGesture
                    if ((at - start).getDistance() > slopDp.toPx()) { ch.consume(); hit = ch }
                }
                hit
            } else awaitTouchSlopOrCancellation(down.id) { change, over ->
                if (anyDirection || abs(over.y) > abs(over.x)) change.consume()
            } ?: return@awaitEachGesture
            back[0]?.cancel()
            val src  = flight.sources[card.id] ?: return@awaitEachGesture
            val base = Rect(src.center.x - natW / 2f, src.center.y - natH / 2f, src.center.x + natW / 2f, src.center.y + natH / 2f)

            fun root(p: Offset): Offset? = node[0]?.takeIf { it.isAttached }?.localToRoot(p)
            // Místo na kartě, za které ji prst drží (podíl šířky a výšky) – pod prstem zůstane celé tažení
            val grab = Offset(
                (slop.position.x / size.width).coerceIn(0f, 1f),
                (slop.position.y / size.height).coerceIn(0f, 1f)
            )
            val rot0 = rotation()
            var rect = base
            fun follow(p: Offset) {
                val f = root(p) ?: return
                rect = Rect(Offset(f.x - grab.x * natW, f.y - grab.y * natH), Size(natW, natH))
                flight.dragGhost = DragGhost(card, rect, zoneOf(rect), playOk, rot0, grab, cond, xVal)
            }
            follow(slop.position)
            // Vlastní smyčka místo drag(): počítá i polohu, kde se prst zvedl. Při rychlém švihu (nebo zaseknutém
            // snímku) je poslední pohyb až v ní a karta by se jinak vrátila do ruky, i když ji hráč dotáhl.
            var finished = false
            while (true) {
                val ch = awaitPointerEvent().changes.firstOrNull { it.id == slop.id } ?: break
                if (ch.isConsumed) break
                follow(ch.position)
                if (!ch.pressed) { finished = true; ch.consume(); break }
                ch.consume()
            }

            val off  = rect.topLeft - base.topLeft
            val zone = if (finished) zoneOf(rect) else DragZone.NONE
            when {
                zone == DragZone.PLAY && playOk -> release(rect) { play() }
                zone == DragZone.DISCARD && discOk -> scope.launch {
                    // Karta dojede za okraj na té straně, kam ji hráč táhl, pak se zahodí
                    val hb  = handBounds()
                    val out = Offset(rect.width * if (hb != null && rect.center.x < hb.left) -1.4f else 1.4f, rect.height * 0.3f)
                    val a = Animatable(off, Offset.VectorConverter)
                    a.animateTo(off + out, tween(140, easing = FastOutSlowInEasing)) {
                        flight.dragGhost = DragGhost(card, base.translate(value), DragZone.DISCARD, rot0 = rot0, grab = grab, conditionMet = cond, xPreview = xVal)
                    }
                    release(base.translate(a.value)) { discard() }
                }
                else -> back[0] = scope.launch {
                    // Návrat do ruky; nejde zahrát (suroviny) nebo už zahodit → vibrace „ne“
                    if (zone != DragZone.NONE) Haptics.deny()
                    // Cíl se čte každý snímek z karty v ruce (vějíř se po puštění ještě rovná). Karta se cestou
                    // zmenší a natočí přesně do své polohy a nakonec se s kartou v ruce prolne – bez skoku.
                    fun mine() = flight.dragGhost.let { it == null || it.card.id == card.id }
                    fun show(p: Float, fade: Float) {
                        if (!mine()) return                                   // hráč mezitím chytil jinou kartu
                        val to = flight.sources[card.id]?.center ?: base.center
                        val c  = rect.center + (to - rect.center) * p
                        flight.dragGhost = DragGhost(card, Rect(Offset(c.x - natW / 2f, c.y - natH / 2f), Size(natW, natH)),
                            DragZone.NONE, playOk, rot0, grab, cond, xVal, land = p, landScale = scaleNow(), landRot = rotNow(), fade = fade)
                    }
                    Animatable(0f).animateTo(1f, tween(260, easing = FastOutSlowInEasing)) { show(value, 1f) }
                    Animatable(1f).animateTo(0f, tween(90)) { show(1f, value) }
                    if (flight.dragGhost?.card?.id == card.id) flight.dragGhost = null
                }
            }
        }
    }
}

/** True, když kartu z ruky právě nahrazuje tažená kopie nebo už odešla (čeká na let). */
internal fun FlightOverlayState.isHiddenByDrag(cardId: String): Boolean =
    dragGhost?.let { it.card.id == cardId && it.fade >= 1f } == true || pinnedSources.containsKey(cardId)
