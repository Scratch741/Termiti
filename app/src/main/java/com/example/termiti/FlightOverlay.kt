// ============================================================
// FlightOverlay.kt
// Animace "karta letí z ruky hráče do discard slotu uprostřed"
// ============================================================
package com.example.termiti

import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.Spacer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

// ─── Stav ────────────────────────────────────────────────────────────────────

/** Běžící let konkrétní karty. id slouží jako klíč pro LaunchedEffect. */
data class FlightJob(
    val card    : Card,
    val fromRect: Rect,   // zdrojová pozice (karta v ruce, okenní souřadnice)
    val toRect  : Rect,   // cílová pozice (discard slot v bojišti)
    val id      : Long
)

/**
 * Ghost efekt karty mizící z ruky – spálená (oranžová) / ukradená (fialová).
 * Karta se na své pozici rozplyne s barevným nádechem, aby bylo vidět,
 * CO se stalo a KTERÉ karty se to týkalo.
 */
data class LossGhost(
    val card      : Card?,        // karta (moje ruka); null = rub (soupeřova ruka)
    val backResId : Int?,         // skin rubu pro card == null
    val action    : CardAction,   // BURNED | STOLEN → barva efektu
    val rect      : Rect,         // poslední známá pozice karty (okenní souřadnice)
    val id        : Long
)

/**
 * Karta, kterou hráč právě táhne z ruky (režim „Tažením“, [GameSettings.dragToPlay]).
 * Kreslí se ve vrstvě letu, aby ji neořízla ruka (clipToBounds, LazyRow).
 * [rect] = aktuální pozice v okenních souřadnicích, [zone] = kam by puštění vedlo.
 */
data class DragGhost(val card: Card, val rect: Rect, val zone: DragZone, val playable: Boolean = true, val rot0: Float = 0f,
    /** Místo držení (podíl šířky a výšky karty) – kolem něj se karta naklání. */
    val grab: Offset = Offset(0.5f, 0.35f),
    /** Splněná podmínka (fajfka / křížek) a hodnota X – stejně jako na kartě v ruce. */
    val conditionMet: Boolean? = null, val xPreview: Int? = null,
    /** Návrat do ruky: 0 = drží ji prst, 1 = leží přesně na své kartě v ruce ([landScale], [landRot]). */
    val land: Float = 0f, val landScale: Float = 1f, val landRot: Float = 0f,
    /** Prolnutí na konci návratu: 1 → 0, pod kopií už je vidět karta v ruce. */
    val fade: Float = 1f)

enum class DragZone { NONE, PLAY, DISCARD }

class FlightOverlayState {
    /** Rozevřený vějíř zahraných karet: kreslí se v této vrstvě, nad rohovými panely (viz NewBattlefield). */
    var pileOpen: Boolean by mutableStateOf(false)
    var pileContent: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? by mutableStateOf(null)
    var pileSize: androidx.compose.ui.unit.DpSize = androidx.compose.ui.unit.DpSize.Zero

    /** Tažená karta (null = nic se netáhne). */
    var dragGhost: DragGhost? by mutableStateOf(null)
    /**
     * Karty, jejichž [sources] nastavilo puštění tažené karty: let zahrání má začít tam,
     * kde hráč kartu pustil, a [trackFlightSource] ho nesmí přepsat pozicí v ruce.
     */
    val pinnedSources: SnapshotStateMap<String, Boolean> = mutableStateMapOf()

    /** Karty, které čekají na dolíznutí (GameViewModel.playQueue): leží na bojišti tam, kde je hráč pustil. */
    var waiting: List<Card> by mutableStateOf(emptyList())

    /** Klepnutá (netažená) karta se do čekání zvedne z ruky, ať je vidět, že je zahraná. */
    fun holdFromHand(cardId: String, density: Float) {
        if (cardId in pinnedSources) return
        val c = sources[cardId]?.center ?: return
        val w = 100f * density; val h = 140f * density
        pinnedSources[cardId] = true
        sources[cardId] = Rect(Offset(c.x - w / 2, c.y - h / 2 - 110f * density), androidx.compose.ui.geometry.Size(w, h))
    }

    /** Poslední známý bounds každé karty v ruce (okenní souřadnice). */
    val sources: SnapshotStateMap<String, Rect> = mutableStateMapOf()
    /** Bounds cíle (slot poslední zahrané karty uprostřed bojiště). */
    var target: Rect? by mutableStateOf(null)
    /** Právě běžící let (null = žádná animace). */
    var flying: FlightJob? by mutableStateOf(null)
    /**
     * Id poslední karty, která „dopadla" (dokončila let nebo let přeskočila).
     * Statická karta v bojišti se ukáže jen pro tuto kartu.
     */
    var landedPlayerCardId: String? by mutableStateOf(null)
    /**
     * Průběh aktuální letové animace (0..1).
     * GameScreen ho čte k postupnému rozplynutí staré karty v discard slotu,
     * takže letící karta přilétí do prázdného slotu – žádné prolnutí.
     */
    var flightProgress: Float by mutableFloatStateOf(0f)

    /**
     * Levý horní roh vrstvy, ve které se let kreslí, v souřadnicích kořene okna.
     * Pozice karet ([sources], [target], LossGhost.rect) jsou měřené vůči kořeni, ale herní
     * rám (DesignFrame) nemusí začínat v jeho rohu: na displeji s jiným poměrem stran
     * (tablet) je vystředěný mezi černými pruhy. Bez odečtení tohoto posunu letěla karta
     * o výšku pruhu níž – vylétala zpod ruky, od spodku displeje.
     */
    var origin: Offset by mutableStateOf(Offset.Zero)

    /** Běžící ghost efekty ztracených karet (spálení / krádež). */
    val lossGhosts: SnapshotStateList<LossGhost> = mutableStateListOf()

    private var _counter: Long = 0L
    fun nextId(): Long = ++_counter

    /** True, pokud pro tuto kartu právě běží letová animace. */
    fun isFlying(cardId: String): Boolean = flying?.card?.id == cardId

    /** Spustí ghost efekt na dané pozici. [card] = líc (moje ruka), null = rub soupeře. */
    fun spawnLoss(card: Card?, backResId: Int?, action: CardAction, rect: Rect) {
        lossGhosts.add(LossGhost(card, backResId, action, rect, nextId()))
    }
}

val LocalFlightOverlay = compositionLocalOf<FlightOverlayState?> { null }

// ─── Modifiery pro sledování pozic ───────────────────────────────────────────

/** Sleduje pozici karty v ruce – registruje její bounds do FlightOverlayState. */
fun Modifier.trackFlightSource(cardId: String): Modifier = composed {
    val flight = LocalFlightOverlay.current ?: return@composed this
    // Karta (znovu) přišla do ruky, např. Vzpomínkou z odhazovacího balíčku. Připíchnutí z jejího
    // minulého zahrání tažením tu mohlo zůstat (časovač v cardDragToPlay končí s odchodem karty
    // z ruky) a karta by zůstala neviditelná.
    DisposableEffect(flight, cardId) {
        flight.pinnedSources.remove(cardId)
        onDispose { }
    }
    this.onGloballyPositioned { coords ->
        if (cardId !in flight.pinnedSources) flight.sources[cardId] = coords.boundsInRoot()
    }
}

/** Sleduje pozici discard slotu v bojišti. */
fun Modifier.trackFlightTarget(): Modifier = composed {
    val flight = LocalFlightOverlay.current ?: return@composed this
    this.onGloballyPositioned { coords ->
        flight.target = coords.boundsInRoot()
    }
}

// ─── Overlay – renderuje letící kartu ────────────────────────────────────────

@Composable
fun FlightOverlayBox(flight: FlightOverlayState) {
    // Kde tahle vrstva leží v okně – viz FlightOverlayState.origin
    Spacer(Modifier.onGloballyPositioned { flight.origin = it.positionInRoot() })
    val pile = if (flight.pileOpen) flight.pileContent else null
    val pileAt = flight.target
    if (pile != null && pileAt != null) Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .offset { IntOffset((pileAt.left - flight.origin.x).roundToInt(), (pileAt.top - flight.origin.y).roundToInt()) }
                .requiredSize(flight.pileSize),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) { pile() }
    }
    // Ghost efekty ztracených karet (spálení / krádež) – nezávislé na letu
    flight.lossGhosts.forEach { ghost ->
        key(ghost.id) { LossGhostView(flight, ghost) }
    }
    // Čekající karty: leží tam, odkud pak poletí do slotu
    flight.waiting.forEach { card ->
        key(card.id) {
            val at = flight.sources[card.id]
            if (at != null && card.id in flight.pinnedSources) Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .offset { IntOffset((at.left - flight.origin.x).roundToInt(), (at.top - flight.origin.y).roundToInt()) }
                        .requiredSize(100.dp, 140.dp)
                ) { CardView(card = card, canPlay = true, discardMode = false, showFade = false, onClick = {}) }
            }
        }
    }
    flight.dragGhost?.let { DragGhostView(flight, it) }
    // Odmítnuté zahrání → karta zůstala v ruce: po chvíli ji znovu ukaž. Časovač musí být tady, ne
    // u karty: ta o tažení přijde, jakmile hráč zahraje další kartu, a zůstala by neviditelná napořád.
    flight.pinnedSources.keys.toList().forEach { id ->
        key(id) {
            val waits = flight.waiting.any { it.id == id }
            LaunchedEffect(id, waits) {
                if (waits) return@LaunchedEffect
                kotlinx.coroutines.delay(1500)
                flight.pinnedSources.remove(id)
            }
        }
    }
    val job = flight.flying ?: return
    val progress = remember(job.id) { Animatable(0f) }

    // Jediná plynulá animace 0 → 1, žádné mezipauzy.
    LaunchedEffect(job.id) {
        progress.animateTo(
            targetValue   = 1f,
            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
        )
        // Atomicky: přepni statický slot na novou kartu + uvolni overlay.
        // Statická karta v tento okamžik už má alpha = 0 (rozplynula se dříve
        // prostřednictvím flightProgress), takže nedochází k vizuálnímu překrytí.
        Snapshot.withMutableSnapshot {
            flight.flightProgress = 0f
            flight.landedPlayerCardId = job.card.id
            if (flight.flying?.id == job.id) flight.flying = null
        }
    }

    val p = progress.value
    // Průběh zpřístupníme GameScreen přes SideEffect (synchronně po každé kompozici).
    SideEffect { flight.flightProgress = p }

    val density = LocalDensity.current
    val natW = with(density) { 100.dp.toPx() }
    val natH = with(density) { 140.dp.toPx() }

    // Aktuální střed (lerp from → to)
    val curCx = job.fromRect.center.x + (job.toRect.center.x - job.fromRect.center.x) * p
    val curCy = job.fromRect.center.y + (job.toRect.center.y - job.fromRect.center.y) * p
    // Škála odpovídá relativní velikosti targetu oproti přirozené (100×140 dp)
    val startScale = (job.fromRect.width / natW).coerceAtLeast(0.1f)
    val endScale   = (job.toRect.width   / natW).coerceAtLeast(0.1f)
    val curScale   = startScale + (endScale - startScale) * p

    // Levý horní roh letící karty (karta je přirozeně 100×140 dp, škálováno ze středu)
    val topLeftX = curCx - natW / 2f
    val topLeftY = curCy - natH / 2f

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .offset {
                    IntOffset(
                        x = (topLeftX - flight.origin.x).roundToInt(),
                        y = (topLeftY - flight.origin.y).roundToInt()
                    )
                }
                .requiredSize(100.dp, 140.dp)
                .graphicsLayer {
                    scaleX = curScale
                    scaleY = curScale
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                }
        ) {
            CardView(card = job.card, canPlay = false, discardMode = false, onClick = {})
        }
    }
}

// ─── Tažená karta (režim „Tažením“) ──────────────────────────────────────────

/** true = původní náklon (do strany + v rovině + překlápění, se zhoupnutím);
 *  false = jen otočení do strany bez houpání. Hráč obě porovnává (2026-11-24). */
private const val DRAG_TILT_FULL = true

@Composable
private fun DragGhostView(flight: FlightOverlayState, ghost: DragGhost) {
    // Nad bojištěm dostane karta zlatý okraj (zahraje se), dole zčervená (zahodí se).
    // Velikost se nemění – skokové zvětšení na hraně ruky působilo rušivě (hráč, 2026-11-23).
    //
    // Náklon za pohybem (jako v Hearthstone): z rychlosti prstu se počítá cílový náklon –
    // do strany (rotationZ + rotationY) a při tahu nahoru/dolů překlopení (rotationX).
    // Úhly za cílem dobíhají jako tlumená pružina, takže se karta po zastavení lehce zhoupne.
    val density = LocalDensity.current.density
    val rect by androidx.compose.runtime.rememberUpdatedState(ghost.rect)
    // Karta z vějíře (Aréna) začne natočená jako v ruce a pružina ji narovná
    var tiltZ by remember { mutableFloatStateOf(ghost.rot0) }
    var tiltX by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var prev  = rect
        var prevT = 0L
        var vZ = 0f; var vX = 0f        // úhlové rychlosti pružin
        var smVx = 0f; var smVy = 0f    // vyhlazená rychlost prstu (dp/s)
        while (true) {
            androidx.compose.runtime.withFrameNanos { t ->
                val dt = if (prevT == 0L) 0.016f else ((t - prevT) / 1e9f).coerceIn(0.001f, 0.05f)
                prevT = t
                val r = rect
                val vx = (r.left - prev.left) / dt / density
                val vy = (r.top  - prev.top)  / dt / density
                prev = r
                val targetZ: Float; val targetX: Float; val k: Float; val c: Float
                if (DRAG_TILT_FULL) {
                    // Původní varianta: rychlé vyhlazení, náklon i překlápění, pružina se zhoupne
                    val a = 1f - kotlin.math.exp(-dt * 18f)
                    smVx += (vx - smVx) * a
                    smVy += (vy - smVy) * a
                    targetZ = (smVx * 0.018f).coerceIn(-13f, 13f)
                    targetX = (-smVy * 0.012f).coerceIn(-10f, 10f)
                    k = 170f; c = 14f      // ~0,55 kritického tlumení → jedno mírné zhoupnutí
                } else {
                    // Jen do strany: silné vyhlazení, mrtvá zóna, kritické tlumení (bez houpání)
                    val a = 1f - kotlin.math.exp(-dt * 9f)
                    smVx += (vx - smVx) * a
                    smVy += (vy - smVy) * a
                    val sx = if (kotlin.math.abs(smVx) < 60f) 0f else smVx - kotlin.math.sign(smVx) * 60f
                    targetZ = (sx * 0.02f).coerceIn(-13f, 13f)
                    targetX = 0f
                    k = 170f; c = 26f
                }
                vZ += (k * (targetZ - tiltZ) - c * vZ) * dt; tiltZ += vZ * dt
                vX += (k * (targetX - tiltX) - c * vX) * dt; tiltX += vX * dt
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .offset {
                    IntOffset(
                        x = (ghost.rect.left - flight.origin.x).roundToInt(),
                        y = (ghost.rect.top  - flight.origin.y).roundToInt()
                    )
                }
                .requiredSize(100.dp, 140.dp)
                // Návrat do ruky: kolem středu karty doroste do velikosti a natočení, jaké má ve vějíři
                .graphicsLayer {
                    val k = 1f + (ghost.landScale - 1f) * ghost.land
                    scaleX = k; scaleY = k
                    rotationZ = ghost.landRot * ghost.land
                    alpha = ghost.fade
                }
                .graphicsLayer {
                    val free = (1f - ghost.land).coerceIn(0f, 1f)     // náklon za pohybem při dosednutí odezní
                    if (DRAG_TILT_FULL) {
                        rotationZ = tiltZ * free
                        rotationY = tiltZ * 0.8f * free
                        rotationX = tiltX * free
                        transformOrigin = TransformOrigin(ghost.grab.x, ghost.grab.y)   // otáčí se kolem prstu
                    } else {
                        rotationY = tiltZ * 1.4f * free                          // jen otočení kolem svislé osy
                    }
                    cameraDistance = 10f * density
                }
        ) {
            CardView(
                card        = ghost.card,
                canPlay     = ghost.zone == DragZone.PLAY && ghost.playable,
                discardMode = ghost.zone == DragZone.DISCARD,
                showFade    = false,
                showGlow    = false,
                conditionMet = ghost.conditionMet,
                xPreview    = ghost.xPreview,
                onClick     = {}
            )
        }
    }
}

// ─── Spálená karta: shoří na svém místě ──────────────────────────────────────

/** Hoření karty: nepravidelná hrana postupuje odspodu nahoru, za ní zůstává zuhelnatělý a žhavý okraj. */
internal class BurnMask(private val magic: Boolean = false) {
    private val w = 50; private val h = 70
    private val thr = FloatArray(w * h)
    private val cut = IntArray(w * h)
    private val hot = IntArray(w * h)
    private val cutB = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    private val hotB = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    val cutI = cutB.asImageBitmap(); val hotI = hotB.asImageBitmap()
    init {
        // Měkký šum: součet několika náhodných vln, aby hrana nebyla rovná
        val r = kotlin.random.Random
        val waves = List(7) { floatArrayOf(r.nextFloat() * 0.5f - 0.25f, r.nextFloat() * 0.4f - 0.2f, r.nextFloat() * 6.28f) }
        for (y in 0 until h) for (x in 0 until w) {
            var n = 0f
            for (v in waves) n += kotlin.math.sin(x * v[0] * 2f + y * v[1] * 2f + v[2])
            thr[y * w + x] = 0.78f * (1f - y / (h - 1f)) + 0.22f * (n / 14f + 0.5f) + r.nextFloat() * 0.035f
        }
    }
    /** [p] 0 = celá karta, 1 = shořela. */
    fun set(p: Float) {
        val e = p * 1.2f - 0.1f
        for (i in thr.indices) {
            val d = thr[i] - e                                    // > 0 ještě neshořelo
            cut[i] = ((d / 0.02f).coerceIn(0f, 1f) * 255).toInt() shl 24
            val glow = (1f - kotlin.math.abs(d - 0.012f) / 0.03f).coerceIn(0f, 1f)
            val char = ((0.16f - d) / 0.14f).coerceIn(0f, 1f) * (if (d > 0f) 1f else 0f)
            hot[i] = if (magic) {
                val m = ((0.2f - d) / 0.2f).coerceIn(0f, 1f) * (if (d > 0f) 1f else 0f)
                if (glow > 0.05f) ((255 * glow).toInt() shl 24) or ((150 + 100 * glow * glow).toInt() shl 16) or ((190 + 60 * glow).toInt() shl 8) or 0xFF
                else ((m * 150).toInt() shl 24) or 0x7A6CFF
            } else if (glow > 0.05f) {
                val a = (255 * glow).toInt(); val g = (90 + 150 * glow * glow).toInt(); val b = (20 + 130 * glow * glow * glow).toInt()
                (a shl 24) or (0xFF shl 16) or (g shl 8) or b
            } else ((char * 215).toInt() shl 24) or 0x140803
        }
        cutB.setPixels(cut, 0, w, 0, 0, w, h)
        hotB.setPixels(hot, 0, w, 0, 0, w, h)
    }
}

/** Nové záznamy [log] (karty spálené v balíčku) nechá shořet u balíčku jejich majitele. */
@Composable
internal fun BurnFromDeck(log: List<CardHistoryEntry>, flight: FlightOverlayState) {
    var seen by remember { mutableStateOf(log.size) }
    LaunchedEffect(log) {
        val new = if (log.size > seen) log.subList(seen, log.size) else emptyList()
        seen = log.size
        for (e in new) (if (e.isMine) ArenaDecks.mine else ArenaDecks.opponent)?.let { flight.spawnLoss(e.card, null, CardAction.BURNED, it) }
    }
}

// ─── Vytvořená karta (nelízla se z balíčku) ──────────────────────────────────

/**
 * Které z nových karet ([newIds]) nepřišly z balíčku: vytvořené, vzaté z odhozených, ukradené.
 * Offline se pozná podle obsahu balíčku před změnou; online je znám jen jeho počet – karet navíc
 * oproti tomu, o kolik se zmenšil, je tolik vytvořených.
 */
@Composable
internal fun conjuredIds(hand: List<Card>, newIds: List<String>, deck: List<Card>?): Set<String> {
    val before = remember { arrayOfNulls<Any>(3) }      // [množina id, počet, byla ruka prázdná na začátku hry]
    val out: Set<String> = if (deck == null || newIds.isEmpty() || before[0] == null || (newIds.size == hand.size && before[2] == true)) emptySet() else {   // úvodní ruka
        @Suppress("UNCHECKED_CAST") val ids = before[0] as Set<String>
        if ("__dummy__" !in ids && deck.none { it.id == "__dummy__" }) newIds.filter { it !in ids }.toSet()
        else {
            val drawn = ((before[1] as Int) - deck.size).coerceAtLeast(0)
            hand.filter { it.id in newIds && it.isGenerated }.map { it.id }.takeLast((newIds.size - drawn).coerceAtLeast(0)).toSet()
        }
    }
    val sig = hand.map { it.id }
    LaunchedEffect(sig, deck?.size) { if (deck != null) { before[0] = deck.map { it.id }.toSet(); before[1] = deck.size; before[2] = deck.isEmpty() } }
    return out
}

/** Časy zjevení: let zahrané karty do středu, let světla na místo, zhmotnění. */
private const val CONJURE_LEAD_MS = 320L
private const val CONJURE_FLY_MS  = 380L
private const val CONJURE_MS      = 650

/**
 * Průběh zjevení karty: 1 = ještě tu není, 0 = hotová. [center] = střed místa karty (kořen okna),
 * světlo k němu letí od zahrané karty uprostřed.
 */
@Composable
internal fun conjureProgress(key: Any, active: Boolean, order: Int, size: androidx.compose.ui.geometry.Size, fromOpp: Boolean = false, center: () -> Offset): Animatable<Float, androidx.compose.animation.core.AnimationVector1D> {
    val p = remember(key) { Animatable(if (active) 1f else 0f) }
    val fx = LocalBattleFx.current
    val flight = LocalFlightOverlay.current
    // Karta se smí v ruce posunout (další líznutí) i odejít – světlo a kruh se drží jejího místa
    val here = remember(key) { booleanArrayOf(true) }
    val at by androidx.compose.runtime.rememberUpdatedState(center)
    if (active) DisposableEffect(key) { here[0] = true; onDispose { here[0] = false } }
    if (active) LaunchedEffect(key) {
        kotlinx.coroutines.delay(CONJURE_LEAD_MS + 260L * order)
        if (fx?.conjure(flight?.target?.center, { if (here[0]) at() else null }, size, CONJURE_FLY_MS / 1000.0, CONJURE_MS / 1000.0, fromOpp) != true) SoundManager.playCardDraw()
        kotlinx.coroutines.delay(CONJURE_FLY_MS)
        p.animateTo(0f, tween(CONJURE_MS, easing = androidx.compose.animation.core.LinearEasing))
    }
    return p
}

/** Kreslí kartu podle [p] z [conjureProgress]; hotová karta nemá žádnou vrstvu navíc. */
internal fun Modifier.conjured(p: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>, mask: BurnMask): Modifier =
    this.graphicsLayer {
        compositingStrategy = if (p.value > 0f) androidx.compose.ui.graphics.CompositingStrategy.Offscreen else androidx.compose.ui.graphics.CompositingStrategy.Auto
        alpha = if (p.value > 0.99f) 0f else 1f
        val s = 1f + 0.06f * kotlin.math.sin(p.value * Math.PI).toFloat()
        scaleX = s; scaleY = s
    }.drawWithContent {
        drawContent()
        val v = p.value
        if (v > 0f) {
            mask.set(v)
            val dst = androidx.compose.ui.unit.IntSize(size.width.roundToInt(), size.height.roundToInt())
            drawImage(mask.cutI, dstSize = dst, blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
            drawImage(mask.hotI, dstSize = dst, blendMode = androidx.compose.ui.graphics.BlendMode.SrcAtop)
        }
    }

private const val BURN_HOLD_MS = 650
private const val BURN_MS = 1500

@Composable
private fun BurningCard(flight: FlightOverlayState, ghost: LossGhost) {
    val card = ghost.card ?: return
    val fx = LocalBattleFx.current
    val p = remember(ghost.id) { Animatable(0f) }
    val pop = remember(ghost.id) { Animatable(0f) }
    val mask = remember(ghost.id) { BurnMask().also { it.set(0f) } }
    val density = LocalDensity.current
    val natW = with(density) { 100.dp.toPx() }
    val natH = with(density) { 140.dp.toPx() }
    val base = (ghost.rect.width / natW).coerceAtLeast(0.1f)
    // Karta soupeře je ve vějíři malá – povyskočí, aby šlo přečíst, která hoří
    val grow = if (base < 0.6f) 0.72f / base - 1f else 0.08f
    val s = base * (1f + grow * pop.value)
    val down = if (base < 0.6f) with(density) { 34.dp.toPx() } else 0f
    LaunchedEffect(ghost.id) {
        val w = natW * base * (1f + grow); val h = natH * base * (1f + grow)
        val c = ghost.rect.center
        fx?.burnCard(
            Rect(c.x - w / 2f, c.y + down - h / 2f, c.x + w / 2f, c.y + down + h / 2f),
            BURN_HOLD_MS / 1000.0, BURN_MS / 1000.0
        )
        pop.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
        kotlinx.coroutines.delay((BURN_HOLD_MS - 220).toLong())
        p.animateTo(1f, tween(BURN_MS, easing = androidx.compose.animation.core.LinearEasing))
        flight.lossGhosts.remove(ghost)
    }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .offset {
                    IntOffset(
                        x = (ghost.rect.center.x - natW / 2f - flight.origin.x).roundToInt(),
                        y = (ghost.rect.center.y + down * pop.value - natH / 2f - flight.origin.y).roundToInt()
                    )
                }
                .requiredSize(100.dp, 140.dp)
                .graphicsLayer {
                    scaleX = s; scaleY = s
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    val v = p.value
                    if (v > 0f) {
                        mask.set(v)
                        val dst = androidx.compose.ui.unit.IntSize(size.width.roundToInt(), size.height.roundToInt())
                        drawImage(mask.cutI, dstSize = dst, blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
                        drawImage(mask.hotI, dstSize = dst, blendMode = androidx.compose.ui.graphics.BlendMode.SrcAtop)
                    }
                }
        ) { CardView(card = card, canPlay = false, discardMode = false, showFade = false, showGlow = false, onClick = {}) }
        // Jazyky ohně na hraně (nad kartou, proto tady a ne ve vrstvě efektů)
        val art = fx?.fx?.art
        if (art != null) {
            val g = remember { G() }
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val v = p.value
                if (v <= 0f || v >= 1f) return@Canvas
                val w = natW * s; val h = natH * s
                val cx = ghost.rect.center.x - flight.origin.x
                val top = ghost.rect.center.y + down - h / 2f - flight.origin.y
                val burnt = ((v * 1.2f - 0.21f) / 0.78f).coerceIn(0f, 1f)
                val y = top + h * (1f - burnt)
                val t = v * BURN_MS / 1000.0
                val k = minOf(1f, v * 8f, (1f - v) * 6f).toDouble()
                drawIntoCanvas { c ->
                    g.c = c.nativeCanvas
                    for (i in 0 until 13) {
                        val u = (i + 0.5) / 13 - 0.5
                        val f = 0.65 + 0.35 * kotlin.math.sin(t * 17 + i * 2.3) * kotlin.math.cos(t * 11 + i * 1.1)
                        val z = w * (0.34 + 0.16 * kotlin.math.sin(i * 4.1)) * f
                        val fx0 = cx + u * w * 0.96 + kotlin.math.sin(t * 9 + i) * w * 0.02
                        val fy = y + kotlin.math.sin(i * 2.7) * h * 0.03 - z * 0.35
                        g.plus = i % 3 == 0
                        g.alpha = k * 0.95
                        g.blit(art.tongue[(i + (t * 12).toInt()) % 4], fx0, fy, z, z * 1.5, 0.12 * kotlin.math.sin(t * 8 + i))
                    }
                    g.plus = true
                    g.alpha = 0.35 * k
                    g.blit(art.glow(0xFF8228), cx, y, w * 1.7, h * 0.5)
                    g.plus = false; g.alpha = 1.0
                }
            }
        }
    }
}

// ─── Ghost efekt ztracené karty (spálená / ukradená) ─────────────────────────

@Composable
private fun LossGhostView(flight: FlightOverlayState, ghost: LossGhost) {
    val stolen = ghost.action == CardAction.STOLEN
    // Explicitní fáze místo jedné easing křivky – jediný způsob, jak zaručit
    // skutečný "hold" čas s plnou viditelností. Spálení i krádež mají STEJNÉ
    // časování (dřív spálení bledlo mnohem rychleji – 450/650 ms – takže
    // nešlo v klidu přečíst, KTERÁ karta shořela):
    //   pop  (200 ms)  – rychlé zvětšení + barevné zvýraznění
    //   hold (1600 ms) – karta drží plně viditelná, jde v klidu přečíst
    //   fade (900 ms)  – stoupá a rozplývá se
    val popAnim  = remember(ghost.id) { Animatable(0f) }
    val fadeAnim = remember(ghost.id) { Animatable(0f) }
    if (!stolen && ghost.card != null) { BurningCard(flight, ghost); return }
    LaunchedEffect(ghost.id) {
        popAnim.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
        kotlinx.coroutines.delay(1600L)
        fadeAnim.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        flight.lossGhosts.remove(ghost)
    }
    val pop  = popAnim.value
    val fade = fadeAnim.value
    val tint = if (stolen) Color(0xFF9B59B6)   // fialová = ukradeno
               else        Color(0xFFE07B39)   // oranžová = spáleno

    val density = LocalDensity.current
    val risePx  = with(density) { 56.dp.toPx() }

    Box(Modifier.fillMaxSize()) {
        if (ghost.card != null) {
            // ── Moje karta: líc na pozici v ruce, podrží se, pak stoupá a mizí ──
            val natW = with(density) { 100.dp.toPx() }
            val natH = with(density) { 140.dp.toPx() }
            val baseScale = (ghost.rect.width / natW).coerceAtLeast(0.1f)
            Box(
                Modifier
                    .offset {
                        IntOffset(
                            x = (ghost.rect.center.x - natW / 2f - flight.origin.x).roundToInt(),
                            y = (ghost.rect.center.y - natH / 2f - risePx * fade - flight.origin.y).roundToInt()
                        )
                    }
                    .requiredSize(100.dp, 140.dp)
                    .graphicsLayer {
                        // Jemné zvětšení (+5 %) – jen naznačí, že se s kartou něco děje
                        val s = baseScale * (1f + 0.05f * pop)
                        scaleX = s; scaleY = s
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }
                    // Barevné světlo zpod karty – hlavní vodítko, co se s ní stalo. Mizení (alpha) je až
                    // ve vnitřní vrstvě: průhledná vrstva by světlo ořízla na rozměr karty
                    .cardGlow(tint) { pop * (1f - fade) }
            ) {
              Box(Modifier.matchParentSize().graphicsLayer { alpha = 1f - fade }) {
                CardView(card = ghost.card, canPlay = false, discardMode = false, onClick = {})
                // Barevný nádech: nastoupí s popem, slábne s rozpouštěním
                Box(
                    Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(6.dp))
                        .background(tint.copy(alpha = 0.40f * pop * (1f - 0.5f * fade)))
                        .cardRim(tint, 6.dp) { pop }
                )
              }
            }
        } else if (ghost.backResId != null) {
            // ── Soupeřův rub: podrží se na pozici ve stripu, pak mizí ──
            val w = with(density) { ghost.rect.width.toDp() }
            val h = with(density) { ghost.rect.height.toDp() }
            Box(
                Modifier
                    .offset {
                        IntOffset(
                            x = (ghost.rect.left - flight.origin.x).roundToInt(),
                            y = (ghost.rect.top - risePx * 0.6f * fade - flight.origin.y).roundToInt()
                        )
                    }
                    .requiredSize(w, h)
                    .graphicsLayer {
                        val s = 1f + 0.05f * pop
                        scaleX = s; scaleY = s
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }
                    .cardGlow(tint) { pop * (1f - fade) }
            ) {
              Box(Modifier.matchParentSize().graphicsLayer { alpha = 1f - fade }) {
                Image(
                    painter            = painterResource(ghost.backResId),
                    contentDescription = null,
                    modifier           = Modifier.matchParentSize(),
                    contentScale       = ContentScale.Fit
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(3.dp))
                        .background(tint.copy(alpha = 0.50f * pop * (1f - 0.5f * fade)))
                        .cardRim(tint, 3.dp) { pop }
                )
              }
            }
        }
    }
}
