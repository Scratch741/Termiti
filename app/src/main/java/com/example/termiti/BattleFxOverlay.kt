package com.example.termiti

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

// ============================================================
// BattleFxOverlay.kt – napojení efektů karet na bojiště
//
// [BattleFxHost] drží engine, polohy staveb a políček a „podržené“ životy: při zahrání karty
// s efektem bojiště ukazuje životy z doby před kartou a zásah se projeví až při dopadu.
// Herní logika o tom neví (jen AI počká na [BattleFxClock]). Přehrávač hostitele nemá → bez efektů.
// ============================================================

internal val LocalBattleFx = staticCompositionLocalOf<BattleFxHost?> { null }

/** Karty, jejichž léčení útočníka se ukáže až s koncem efektu ([BattleFx.onHeal]). */
private val HEAL_LATE = setOf("048", "T48", "099", "100", "L01", "C44", "C45")

/** Jak dlouho po zahrání efekt začne (let karty do středu ~300 ms). */
private const val FX_LEAD_MS = 330L
/** Jak dlouho se po náběhu čeká na změnu životů (online přijde stav zvlášť). */
private const val FX_HP_WAIT_MS = 700L
/** Pojistka: déle životy nikdy nedržet (efekty trvají nejvýš ~4 s). */
private const val FX_HOLD_MAX_MS = 4500L

internal class BattleFxHost(private val lowEnd: Boolean) {
    val fx = BattleFx()
    var tick by mutableLongStateOf(0L)
    private var hpTick by mutableIntStateOf(0)
    var running by mutableStateOf(false)
    val enabled get() = GameSettings.cardEffects && !lowEnd

    // ── Polohy (souřadnice kořene okna) ──
    var origin = Offset.Zero
    var size = Size.Zero
    private val pos = arrayOfNulls<Pair<Offset, Float>>(4)
    private val tilePos = arrayOfNulls<Pair<Offset, Size>>(8)
    private fun bld(isPlayer: Boolean, wall: Boolean) = if (isPlayer) { if (wall) fx.pw else fx.pc } else { if (wall) fx.ew else fx.ec }
    private fun idx(isPlayer: Boolean, wall: Boolean) = (if (isPlayer) 0 else 2) + (if (wall) 1 else 0)
    fun setBuilding(isPlayer: Boolean, wall: Boolean, f: CastleFx?, old: CastleFx? = null) {
        val b = bld(isPlayer, wall)
        if (f != null || b.fx === old) b.fx = f
    }
    fun placeBuilding(isPlayer: Boolean, wall: Boolean, p: Offset, w: Float) {
        // Během otřesu je poloha posunutá – drž klidovou
        if (pos[idx(isPlayer, wall)] != null && (fx.shake > .2 || bld(isPlayer, wall).shake > .2)) return
        pos[idx(isPlayer, wall)] = p to w
    }
    fun buildingShake(isPlayer: Boolean, wall: Boolean): Float =
        bld(isPlayer, wall).shake.let { if (running && it > .2) (kotlin.math.sin(fx.T * 90) * it * fx.scale).toFloat() else 0f }
    fun placeTile(i: Int, p: Offset, s: Size) { if (tilePos[i] == null || (fx.tiles[i]?.sh ?: 0.0) < .2) tilePos[i] = p to s }
    fun tileShake(i: Int): Float = (fx.tiles[i]?.sh ?: 0.0).let { if (running && it > .2) (kotlin.math.sin(fx.T * 80) * it * fx.scale).toFloat() else 0f }

    /** Přepočet poloh do jednotek efektů. false = bojiště ještě není rozložené. */
    private fun sync(): Boolean {
        for (me in listOf(true, false)) for (w in listOf(false, true)) {
            val (p, wd) = pos[idx(me, w)] ?: continue
            bld(me, w).apply { left = p.x - origin.x; top = p.y - origin.y; width = wd }
        }
        val c = fx.pc
        if (!c.ready || !fx.ec.ready || size.width <= 0f) return false
        fx.scale = c.width / 319f
        fx.W = size.width.toDouble() / fx.scale; fx.H = size.height.toDouble() / fx.scale
        fx.GY = (c.top + c.fx!!.groundY).toDouble() / fx.scale
        tilePos.forEachIndexed { i, t ->
            val (p, s) = t ?: return@forEachIndexed
            val x = (p.x - origin.x).toDouble() / fx.scale; val y = (p.y - origin.y).toDouble() / fx.scale
            val old = fx.tiles[i]
            if (old == null || abs(old.x - x) > 1 || abs(old.y - y) > 1)
                fx.tiles[i] = FxTile(x, y, s.width.toDouble() / fx.scale, s.height.toDouble() / fx.scale)
        }
        return true
    }

    // ── Podržené životy: [hrad hráče, hradba hráče, hrad soupeře, hradba soupeře] ──
    private var lastKey: String? = null
    private val actual = IntArray(4)
    private val shown = IntArray(4)
    private val from = IntArray(4)
    private var held = false
    private var heldFx: CardFx? = null
    private var healLate = false
    private var frac = 0.0
    private var healed = false
    /** Pořadí karty s efektem – spouští přehrání. Odhalení ztracených karet ho nemění. */
    var seq = 0
        private set
    private var byPlayer = true

    /** Volá bojiště při každém složení: zachytí novou kartu a vrátí životy k zobrazení. */
    fun observe(values: IntArray, card: Card?, action: CardAction?, isPlayer: Boolean): IntArray {
        hpTick
        val key = if (card == null) "-" else "${card.id}|$action|$isPlayer"
        val first = lastKey == null
        if (key != lastKey) {
            lastKey = key
            if (card == null || action == CardAction.PLAYED) { fx.onHit = {}; fx.onHeal = {} }   // dobíhající efekt už nesmí hýbat s životy
            val cf = if (first || !enabled || card == null || fx.art == null) null else cardFx(card, action)
            if (cf != null) {
                actual.copyInto(from); held = true; heldFx = cf; frac = 0.0; healed = false
                healLate = card!!.baseId in HEAL_LATE; byPlayer = isPlayer
                seq++
                BattleFxClock.busyFor(FX_LEAD_MS + FX_HP_WAIT_MS + 100)
            } else if (card == null || action == CardAction.PLAYED) { held = false; heldFx = null; seq++ }
        }
        values.copyInto(actual)
        for (i in 0..3) shown[i] = when {
            !held                                      -> actual[i]
            actual[i] < from[i]                        -> (from[i] + (actual[i] - from[i]) * frac).roundToInt()
            healLate && !healed && actual[i] > from[i] -> from[i]
            else                                       -> actual[i]
        }
        return shown.copyOf()
    }

    private fun release() { held = false; heldFx = null; BattleFxClock.clear(); hpTick++ }

    /** Přehraje efekt poslední karty; každá nová karta (změna [seq]) předchozí běh zruší. */
    suspend fun play(noCard: Boolean) {
        val mine = seq
        if (noCard) { fx.clear(); BattleFxClock.clear(); return }
        val cf = heldFx ?: run { fx.abort(); return }
        try {
            delay(FX_LEAD_MS)
            if (cf.aim == FxAim.NONE) {
                if (!sync()) return
                fx.abort(); fx.dir = if (byPlayer) 1 else -1
            } else {
                var waited = 0L
                while (loss(0) + loss(1) + loss(2) + loss(3) == 0 && waited < FX_HP_WAIT_MS) { delay(30); waited += 30 }
                val me = loss(0) + loss(1); val opp = loss(2) + loss(3)
                if (me + opp == 0 || !sync()) return
                // Cíl = strana, která přišla o víc; při shodě soupeř hrajícího
                val hitOpp = if (me == opp) byPlayer else opp > me
                val onWall = cf.aim == FxAim.WALL || (if (hitOpp) loss(3) > loss(2) else loss(1) > loss(0))
                val t = bld(!hitOpp, onWall).takeIf { it.ready } ?: bld(!hitOpp, false)
                fx.abort(); fx.dir = if (hitOpp) 1 else -1; fx.target = t
            }
            begin(cf)
            var waited = 0L
            while (fx.acting && waited < FX_HOLD_MAX_MS) { delay(40); waited += 40 }
        } finally { if (seq == mine) release() }
    }
    private fun loss(i: Int) = (from[i] - actual[i]).coerceAtLeast(0)

    private fun begin(cf: CardFx) {
        BattleFxClock.busyFor(3000)
        fx.onHit = { f ->
            if (f > frac) { frac = f.coerceAtMost(1.0); hpTick++ }
            // Po plném dopadu už soupeř čekat nemusí, dohasínání mu nevadí
            if (f >= 1.0) { BattleFxClock.clear(); BattleFxClock.busyFor(350) }
        }
        fx.onHeal = { if (!healed) { healed = true; hpTick++ } }
        cf.run(fx)
        if (cf.aim == FxAim.NONE) BattleFxClock.busyFor(1600)
        running = true
    }

    private var slow = 0.016
    /** Smyčka po snímcích; běží jen, dokud se něco děje. */
    suspend fun loop() {
        var last = withFrameNanos { it }
        while (fx.busy) {
            val now = withFrameNanos { it }
            val raw = (now - last) / 1e9
            last = now
            // Pomalý telefon → méně částic, rychlý → zpět nahoru
            slow += (raw.coerceAtMost(.1) - slow) * .08
            if (slow > .024) fx.ql = (fx.ql - .012).coerceAtLeast(.35) else if (slow < .0185) fx.ql = (fx.ql + .004).coerceAtMost(1.0)
            sync()
            fx.step(raw.coerceIn(.001, .034))
            tick++
        }
        fx.clear()
        running = false
        tick++
    }
}

/** Efekt karty: zahraná, zahozená s efektem zahození, nebo vybuchlá past (Bomba). */
private fun cardFx(card: Card, action: CardAction?): CardFx? = when {
    card.baseId == "C37"                                               -> fxOf("C37")
    action == CardAction.PLAYED                                        -> fxOf(card.baseId)
    action == CardAction.DISCARDED && card.discardEffects.isNotEmpty() -> fxOf(card.baseId)
    else                                                               -> null
}

@Composable
internal fun rememberBattleFx(): BattleFxHost {
    val context = LocalContext.current
    val host = remember { BattleFxHost(isLowEndDevice(context)) }
    LaunchedEffect(host, host.enabled) {
        if (host.enabled && host.fx.art == null) host.fx.art = withContext(Dispatchers.Default) { FxArt.load(context.resources) }
    }
    DisposableEffect(host) { onDispose { BattleFxClock.clear() } }
    return host
}

/** Životy k zobrazení na bojišti (viz [BattleFxHost.observe]); bez hostitele rovnou skutečné. */
@Composable
internal fun battleFxHp(player: PlayerState, ai: PlayerState, card: Card?, action: CardAction?, byPlayer: Boolean): IntArray {
    val v = intArrayOf(player.castleHP, player.wallHP, ai.castleHP, ai.wallHP)
    val host = LocalBattleFx.current ?: return v
    val shown = host.observe(v, card, action, byPlayer)
    LaunchedEffect(host, host.seq) { host.play(card == null) }
    return shown
}

/** Vrstva za stavbami (ztmavení, světlo na zemi) – do bojiště před hrady. */
@Composable
internal fun BattleFxBack(modifier: Modifier = Modifier) {
    val host = LocalBattleFx.current ?: return
    val at = remember { arrayOf(Offset.Zero) }
    Canvas(modifier.onGloballyPositioned { if (!host.running || host.fx.shake < .2) at[0] = it.positionInRoot() }) {
        host.tick
        if (host.running) drawIntoCanvas { c ->
            val n = c.nativeCanvas
            n.save(); n.translate(host.origin.x - at[0].x, host.origin.y - at[0].y)
            host.fx.drawBack(n)
            n.restore()
        }
    }
}

/** Vrstva nad bojištěm, panely a rukou. Nesmí být ve vrstvě Offscreen (míchá se přičítáním). */
@Composable
internal fun BattleFxLayer(host: BattleFxHost) {
    LaunchedEffect(host.running) { if (host.running) host.loop() }
    Canvas(Modifier.fillMaxSize().onGloballyPositioned { host.origin = it.positionInRoot(); host.size = it.size.toSize() }) {
        host.tick
        if (host.running) drawIntoCanvas { host.fx.drawFront(it.nativeCanvas) }
    }
}

/** Otřes celého bojiště (jen při kreslení, nic se nepřeskládá). */
internal fun Modifier.battleFxShake(): Modifier = composed {
    val host = LocalBattleFx.current ?: return@composed this
    graphicsLayer {
        host.tick
        val on = host.running && host.fx.shake > .2
        translationX = if (on) (host.fx.shakeX * host.fx.scale).toFloat() else 0f
        translationY = if (on) (host.fx.shakeY * host.fx.scale).toFloat() else 0f
    }
}

/** Políčko suroviny: hlásí svou polohu a otřásá se při krádeži a sabotáži. */
internal fun Modifier.battleFxTile(isPlayer: Boolean, type: ResourceType): Modifier = composed {
    val host = LocalBattleFx.current ?: return@composed this
    val i = (if (isPlayer) 0 else 4) + when (type) { ResourceType.MAGIC -> 0; ResourceType.ATTACK -> 1; ResourceType.STONES -> 2; ResourceType.CHAOS -> 3 }
    onGloballyPositioned { host.placeTile(i, it.positionInRoot(), it.size.toSize()) }
        .graphicsLayer { host.tick; translationX = host.tileShake(i) }
}

/** Stavba: hlásí polohu a třese se při zásahu. */
internal fun Modifier.battleFxBuilding(isPlayer: Boolean, wall: Boolean): Modifier = composed {
    val host = LocalBattleFx.current ?: return@composed this
    onGloballyPositioned { host.placeBuilding(isPlayer, wall, it.positionInRoot(), it.size.width.toFloat()) }
        .graphicsLayer { host.tick; translationX = host.buildingShake(isPlayer, wall) }
}
