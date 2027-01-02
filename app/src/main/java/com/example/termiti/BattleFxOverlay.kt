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
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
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
private val HEAL_LATE = setOf("048", "T48", "099", "100", "L01", "C44", "C45", "C47")

/** Jak dlouho po zahrání efekt začne (let karty do středu ~300 ms). */
private const val FX_LEAD_MS = 330L
/** Jak dlouho se po náběhu čeká na změnu životů (online přijde stav zvlášť). */
private const val FX_HP_WAIT_MS = 700L
/** Pojistka: déle životy nikdy nedržet (efekty trvají nejvýš ~4 s, Temný mág ~7 s). */
private const val FX_HOLD_MAX_MS = 8000L
/** Pojistka: nejdelší čekání na výběr v Rozhodnutí (tah + časová banka). */
private const val DECISION_MAX_MS = 180_000L
/** Pauza mezi animacemi mých vlastních karet. */
private const val MY_GAP_MS = 250L

internal class BattleFxHost(private val lowEnd: Boolean) {
    val fx = BattleFx()
    /** Efekty karet v ruce (hoření, zjevení) – kreslí se nad rukou, bojové efekty [fx] jsou pod ní. */
    val hi = BattleFx()
    var tick by mutableLongStateOf(0L)
    private var hpTick by mutableIntStateOf(0)
    var running by mutableStateOf(false)
    /** Úsporné efekty: slabé zařízení v režimu Automaticky, nebo ručně zvolená úsporná kvalita. */
    val low get() = when (GameSettings.fxQuality) { FX_QUALITY_LOW -> true; FX_QUALITY_FULL -> false; else -> lowEnd }
    /** Strop detailu (počet částic): úsporně polovina. */
    val qlMax get() = if (low) .5 else 1.0
    val enabled get() = GameSettings.cardEffects

    /** Vybírá hráč (true) / soupeř (false) právě Rozhodnutí? Animace takové karty začne až po výběru. */
    var deciding: (Boolean) -> Boolean = { false }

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
        bld(isPlayer, wall).shake.let { if (running && it > .2 && !GameSettings.reduceMotion) (kotlin.math.sin(fx.T * 90) * it * fx.scale).toFloat() else 0f }
    fun placeTile(i: Int, p: Offset, s: Size) { if (tilePos[i] == null || (fx.tiles[i]?.sh ?: 0.0) < .2) tilePos[i] = p to s }
    fun tileShake(i: Int): Float = (fx.tiles[i]?.sh ?: 0.0).let { if (running && it > .2 && !GameSettings.reduceMotion) (kotlin.math.sin(fx.T * 80) * it * fx.scale).toFloat() else 0f }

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
        hi.scale = fx.scale; hi.W = fx.W; hi.H = fx.H; hi.GY = fx.GY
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
    /**
     * Jedna karta s efektem. Dokud nedopadne, ukazuje bojiště životy bez její změny ([from] → [to]).
     * [to] se uzavře s další zahranou kartou, do té doby platí aktuální stav – efekty tak běží souběžně
     * a každý ubírá jen svoje.
     */
    /** Místo ve frontě mých animací: karta čeká, až skončí [prev]. */
    private class Ticket { var prev: Ticket? = null; val done = kotlinx.coroutines.CompletableDeferred<Unit>() }
    private var tail: Ticket? = null
    private fun enqueue(t: Ticket) { t.prev = tail?.takeIf { !it.done.isCompleted }; tail = t }
    /** true = muselo se čekat. */
    private suspend fun awaitTurn(t: Ticket): Boolean {
        val p = t.prev ?: return false
        t.prev = null
        if (p.done.isCompleted) return false
        kotlinx.coroutines.withTimeoutOrNull(12_000L) { p.done.await() }
        delay(MY_GAP_MS)
        return true
    }
    private class Hold(val cf: CardFx, val card: Card, val action: CardAction?, val byPlayer: Boolean, val from: IntArray, val avail: IntArray) {
        var to: IntArray? = null
        var frac = 0.0
        /** Oběť efektu: index jejího hradu v životech (0 hráč, 2 soupeř). */
        var victim = -1
        /** Karet v ruce hrajícího hned po zahrání, před dolíznutím (Archmág). */
        var handAtPlay = -1
        /** Podmíněná druhá rána do hradu (Odstřelovač); podmínka se měří se surovinami před zaplacením. */
        var twice = false
        /** Podíl zásahu pro životy [i]; dělené střely ubírají nejdřív hradbě, pak hradu. */
        fun fracOf(i: Int): Double {
            val w = run?.share ?: 0.0
            if (i / 2 * 2 != victim && run?.selfHit == true) return 1.0
            if (w <= 0.0 || i / 2 * 2 != victim) return frac
            return (if (i % 2 == 1) frac / w else (frac - w) / (1 - w)).coerceIn(0.0, 1.0)
        }
        /** Velikost ruky oběti před kartou (Zákeřný špeh čeká, až si hráč kartu vybere). */
        var victimCards = 0
        val healLate = cf.build || card.fxId in HEAL_LATE
        var healed = false
        var run: FxRun? = null
        val bomb = card.baseId in BOMBS
        /** Past a efekt zahození zvuk karty jinak nespouštějí – hraje jen s efektem. */
        val own = action != CardAction.PLAYED || bomb
        val clips = ArrayList<SoundManager.Clip>()
        val ticket = Ticket()
        /** Efekt začal (nebo se konat nebude) – čekají na něj suroviny téže karty. */
        val began = kotlinx.coroutines.CompletableDeferred<Unit>()
        var victimHand: () -> List<androidx.compose.ui.geometry.Rect> = { emptyList() }
        /** Stavba: už zavibrovala při dopadu efektu ([BattleFxHost.buildImpact]). */
        var buzzed = false
        /** Čas enginu ([BattleFx.T]) při startu efektu – otřes hned na začátku není dopad. */
        var startT = 0.0
        /** Ukradené suroviny, které se ukazují po koulích krádeže (surovina, počet). */
        var steal: List<Pair<Int, Int>>? = null
        /** Kámen mudrců: [z které suroviny, na kterou, kolik] – počítadla se mění po kusech animace. */
        var conv: IntArray? = null
    }
    /** Zahraná karta a ruce na obrazovce (kořen okna) – nastavuje bojiště. */
    var flight: FlightOverlayState? = null
    var myHand: () -> List<androidx.compose.ui.geometry.Rect> = { emptyList() }
    var oppHand: () -> List<androidx.compose.ui.geometry.Rect> = { emptyList() }
    /** Suroviny a stav z minulého složení (před právě zahranou kartou): hráč 0–3, soupeř 4–7. */
    private val resPrev = IntArray(8)
    /** Kolik kopií příští karty se zamíchá do balíčku (Chaotická replikace): hráč, soupeř. */
    private val clonePrev = IntArray(2)
    private val resQueue = ArrayList<ResChange>()
    private class ResChange(val byPlayer: Boolean, val delayMs: Long, val toMine: Int, val toOpp: Int, val gain: Pair<Boolean, List<Pair<Int, Int>>>?, val drainOpp: Pair<Boolean, List<Pair<Int, Int>>>?, val drainSelf: Pair<Boolean, List<Pair<Int, Int>>>?, val mines: List<Pair<Int, Int>>? = null) {
        /** Karta s vlastním efektem (suroviny až po něm); jinak vlastní místo ve frontě. */
        var hold: Hold? = null
        val ticket = Ticket()
    }
    private fun resIdx(t: ResourceType) = when (t) { ResourceType.MAGIC -> 0; ResourceType.ATTACK -> 1; ResourceType.STONES -> 2; ResourceType.CHAOS -> 3 }

    /** Suroviny, které karta dává a ničí (podmíněné jen při splněné podmínce; krádeže mají svůj efekt). */
    /** Účinky karty, které opravdu nastanou (podmíněné jen při splněné podmínce). */
    private fun activeEffects(card: Card, byPlayer: Boolean, discarded: Boolean): List<CardEffect> {
        val me = if (byPlayer) 0 else 4; val opp = 4 - me; val hpMe = if (byPlayer) 0 else 2
        fun map(o: Int) = ResourceType.entries.associateWith { resPrev[o + resIdx(it)] }
        return (if (discarded) card.discardEffects else card.fxSource().effects).flatMap { e ->
            if (e is CardEffect.ConditionalEffect) {
                val ok = cardConditionMet(card.copy(effects = listOf(e)), map(me), actual[hpMe + 1], actual[hpMe], map(opp), oppCursed = cursesSeen[if (byPlayer) 1 else 0]?.isNotEmpty() == true)
                if (ok == true) listOf(e.effect) else emptyList()
            } else listOf(e)
        }
    }
    /** Ukradené suroviny (surovina, počet) – jen tolik, kolik oběť měla. */
    private fun stealList(card: Card, byPlayer: Boolean): List<Pair<Int, Int>>? {
        val opp = if (byPlayer) 4 else 0; val n = IntArray(4)
        for (e in activeEffects(card, byPlayer, false)) if (e is CardEffect.StealResource) n[resIdx(e.type)] += e.amount
        return n.withIndex().map { it.index to minOf(it.value, resPrev[opp + it.index]) }.filter { it.second > 0 }.ifEmpty { null }
    }

    private fun resourceChange(card: Card, byPlayer: Boolean, cf: CardFx?, discarded: Boolean): ResChange? {
        if (card.fxId == "C31") return null                      // vlastní animace
        val me = if (byPlayer) 0 else 4; val opp = 4 - me
        val fxs = activeEffects(card, byPlayer, discarded)
        val mp = IntArray(4); val plus = IntArray(4); val minus = IntArray(4); val lost = IntArray(4)
        // Karty zamíchané do balíčku (můj = hrajícího); Chaotická replikace klonuje až tuhle kartu
        var mine = if (discarded) 0 else clonePrev[if (byPlayer) 0 else 1]; var his = 0
        if (!discarded) {
            val side = if (byPlayer) 0 else 1
            val act = (if (turnGains != null) gainPrev[side] else gainSeen[side]) + auraGainsPrev[side]
            for (g in act) if (g.cardType == null || g.cardType == card.type) plus[resIdx(g.type)] += g.amount
        }
        for (e in fxs) when (e) {
            is CardEffect.AddMine           -> mp[resIdx(e.type)] += e.amount
            is CardEffect.AddCardsToDeck    -> mine += e.count
            is CardEffect.AddToOpponentDeck -> his += e.count
            is CardEffect.AddResource   -> if (e.amount > 0) plus[resIdx(e.type)] += e.amount else lost[resIdx(e.type)] -= e.amount
            is CardEffect.XScaledDualResource -> { val n = resPrev[me + resIdx(card.costType)] / e.divisor; plus[resIdx(e.typeA)] += n; plus[resIdx(e.typeB)] += n }
            is CardEffect.DrainResource -> { val i = resIdx(e.type); minus[i] += minOf(e.amount, resPrev[opp + i]) }
            else -> {}
        }
        fun lst(a: IntArray) = a.withIndex().filter { it.value > 0 }.map { it.index to it.value }.ifEmpty { null }
        val g = lst(plus)?.let { byPlayer to it }; val d = lst(minus)?.let { !byPlayer to it }; val s = lst(lost)?.let { byPlayer to it }
        val mi = lst(mp)
        if (g == null && d == null && s == null && mi == null && mine + his == 0) return null
        // Přírůstek dolu se na políčku ukáže až s posledním seknutím
        mi?.forEach { (i, _) -> mineHold[me + i] = minePrev[me + i] }
        if (mi != null) mineTick++
        // Karta s vlastním efektem: suroviny až po úderu
        val extra = if (cf == null || discarded) 0L else if (cf.aim == FxAim.NONE) 900L else 1100L
        return ResChange(byPlayer, FX_LEAD_MS + extra, if (byPlayer) mine else his, if (byPlayer) his else mine, g, d, s, mi)
    }
    /** Čeká se na vybranou surovinu: [base] = moje suroviny po zaplacení, [options] = (surovina, počet). */
    private class Choice(val byPlayer: Boolean, val base: IntArray, val options: List<Pair<Int, Int>>, val drain: Boolean)
    private var choice: Choice? = null
    /**
     * „Toto kolo“: suroviny za každou další zahranou kartu (Válečné bubny, Archmág…): hráč, soupeř.
     * Offline přímo ze stavu před kartou; online ho server neposílá, tak se počítají ze zahraných karet.
     */
    var turnGains: List<List<CardEffect.GainResourcePerCardPlayed>>? = null
    private var gainPrev: List<List<CardEffect.GainResourcePerCardPlayed>> = listOf(emptyList(), emptyList())
    private val gainSeen = arrayOf(ArrayList<CardEffect.GainResourcePerCardPlayed>(), ArrayList())
    /** Zisky za kartu z aur (Válečné bubny, zápal, Magický proud) – hráč, soupeř; ze stavu, takže i online. */
    var auraGains: List<List<CardEffect.GainResourcePerCardPlayed>> = listOf(emptyList(), emptyList())
    private var auraGainsPrev: List<List<CardEffect.GainResourcePerCardPlayed>> = listOf(emptyList(), emptyList())
    /** Doly: minulý stav a hodnota, která se drží do konce ražby (−1 = nedrží se). Hráč 0–3, soupeř 4–7. */
    private val minePrev = IntArray(8)
    /** Počet karet v ruce: hráč, soupeř (minulé složení). */
    private val handPrev = IntArray(2)
    private val deckPrev = IntArray(2)
    private val mineHold = IntArray(8) { -1 }
    private var mineTick by mutableIntStateOf(0)
    private fun releaseMine(byPlayer: Boolean, i: Int) { val k = (if (byPlayer) 0 else 4) + i; if (mineHold[k] >= 0) { mineHold[k] = -1; mineTick++ } }
    /**
     * Suroviny, které ještě letí (+ zisk / − ztráta, hráč 0–3, soupeř 4–7) a kolik jejich žetonů
     * zbývá dopadnout: počítadlo se přičítá / odečítá po žetonech, jak dopadají (gain / drain).
     */
    private val resPending = IntArray(8)
    private val resTokens = IntArray(8)
    private var resTick by mutableIntStateOf(0)
    private fun holdRes(side: Boolean, list: List<Pair<Int, Int>>?, sign: Int) {
        list?.forEach { (i, n) -> val k = (if (side) 0 else 4) + i; resPending[k] += sign * n; resTokens[k] += minOf(n, 16) }
        if (list != null) resTick++
    }
    /** Dopadl jeden žeton suroviny [i] strany [side]. */
    private fun landRes(side: Boolean, i: Int) {
        val k = (if (side) 0 else 4) + i
        if (resTokens[k] <= 0) return
        val p = resPending[k]; val step = (kotlin.math.abs(p) + resTokens[k] - 1) / resTokens[k]
        resPending[k] = if (p > 0) p - step else p + step
        resTokens[k]--; resTick++
    }
    private fun releaseRes(side: Boolean, list: List<Pair<Int, Int>>?) {
        list?.forEach { (i, _) -> val k = (if (side) 0 else 4) + i; resPending[k] = 0; resTokens[k] = 0 }
        if (list != null) resTick++
    }
    /** Zásoba suroviny k zobrazení – bez žetonů, které ještě nedoletěly. */
    fun shownRes(isPlayer: Boolean, t: ResourceType, actual: Int): Int {
        resTick; val k = (if (isPlayer) 0 else 4) + resIdx(t)
        return (actual - resPending[k]).coerceAtLeast(0)
    }
    /** Přírůstek dolu k zobrazení. */
    fun shownMine(isPlayer: Boolean, t: ResourceType, actual: Int): Int { mineTick; val h = mineHold[(if (isPlayer) 0 else 4) + resIdx(t)]; return if (h in 0 until actual) h else actual }
    private fun watchChoice(card: Card, byPlayer: Boolean) {
        val e = card.fxSource().effects.filterIsInstance<CardEffect.DecisionChooseResource>().firstOrNull() ?: return
        val me = if (byPlayer == !e.drain) 0 else 4   // čí suroviny se změní
        val base = IntArray(4) { resPrev[me + it] }
        if (!card.isXCost && !e.drain) base[resIdx(card.costType)] -= card.effectiveCost
        choice = Choice(byPlayer, base, e.options.map { resIdx(it.type) to it.amount }, e.drain)
    }
    /** Válečná rada čeká na výběr: životy a útok hrajícího (po zaplacení) před výběrem. */
    private class War(val card: Card, val byPlayer: Boolean, val from: IntArray, val attackBase: Int, val avail: IntArray, val oppDeck: Int)
    private var war: War? = null
    private fun watchWar(card: Card, byPlayer: Boolean) {
        war = null   // nevyužitá nabídka (Krysař bez krys k odpálení) nesmí čekat na další kartu
        if (card.fxId != "164" && card.fxId != "201") return
        val me = if (byPlayer) 0 else 4
        val atk = resPrev[me + 1] - (if (!card.isXCost && card.costType == ResourceType.ATTACK) card.effectiveCost else 0)
        war = War(card, byPlayer, actual.copyOf(), atk, resPrev.copyOfRange(if (byPlayer) 4 else 0, if (byPlayer) 8 else 4), deckPrev[if (byPlayer) 1 else 0])
    }
    /** Podle změny po výběru pustí efekt zvolené možnosti: útok na soupeře, hradby, nebo surovina útoku; Krysař výbuch, nebo krysy. */
    private fun checkWar(res: IntArray) {
        val w = war ?: return
        val me = if (w.byPlayer) 0 else 2; val opp = 2 - me
        val piper = w.card.fxId == "201"
        val lost = w.from[opp] - actual[opp]
        val i = if (piper) when {
            res[if (w.byPlayer) 21 else 20] > w.oppDeck -> 1   // soupeři přibyly karty v balíčku
            lost > 0 && lost % 4 == 0                   -> 0   // výbuch krys (−4 hrad za každou), ne jiná ztráta
            else -> return
        } else when {
            w.from[opp] + w.from[opp + 1] > actual[opp] + actual[opp + 1] -> 0
            actual[me + 1] > w.from[me + 1]                                -> 1
            res[(if (w.byPlayer) 0 else 4) + 1] - w.attackBase >= 5        -> 2
            else -> return
        }
        war = null
        for (x in holds) if (x.to == null) x.to = w.from.copyOf()   // ztráta patří výběru, ne efektu zahrání (jinak by se počítala dvakrát)
        val h = Hold(if (piper) (if (i == 0) PIPER_BOOM_FX else PIPER_RATS_FX) else WAR_COUNCIL_FX[i], w.card, CardAction.PLAYED, w.byPlayer, w.from, w.avail)
        holds.add(h); fresh.add(h); seq++
        if (w.byPlayer) enqueue(h.ticket)
        BattleFxClock.busyFor(FX_LEAD_MS + FX_HP_WAIT_MS + 100)
    }
    /** Kámen mudrců čeká na výběr: zásoba hrajícího (po zaplacení) před přeměnou. */
    private class Convert(val hold: Hold, val byPlayer: Boolean, val base: IntArray)
    private var convert: Convert? = null
    private fun watchConvert(h: Hold) {
        val me = if (h.byPlayer) 0 else 4
        val base = resPrev.copyOfRange(me, me + 4)
        if (!h.card.isXCost) base[resIdx(h.card.costType)] -= h.card.effectiveCost
        convert = Convert(h, h.byPlayer, base)
    }
    /** Jedna surovina klesla a jiná o tolik stoupla → přeměna. Do té doby se [Convert.base] drží aktuální (zisky z aur). */
    private fun checkConvert(res: IntArray) {
        val c = convert ?: return
        if (c.hold !in holds) { convert = null; return }
        val me = if (c.byPlayer) 0 else 4
        val from = (0..3).maxByOrNull { c.base[it] - res[me + it] }!!; val n = c.base[from] - res[me + from]
        val to = (0..3).maxByOrNull { res[me + it] - c.base[it] }!!
        if (n <= 0 || res[me + to] - c.base[to] < n) { for (i in 0..3) c.base[i] = res[me + i]; return }
        convert = null
        c.hold.conv = intArrayOf(from, to, n)
        holdRes(c.byPlayer, listOf(from to n), -1); holdRes(c.byPlayer, listOf(to to n), 1)
    }
    private fun checkChoice(res: IntArray) {
        val c = choice ?: return
        if (c.drain) {
            val o = if (c.byPlayer) 4 else 0
            val lost = c.options.map { (i, n) -> i to minOf(n, c.base[i] - res[o + i]) }.maxByOrNull { it.second }?.takeIf { it.second > 0 } ?: return
            choice = null
            resQueue.add(ResChange(c.byPlayer, if (c.byPlayer) 60L else FX_LEAD_MS, 0, 0, null, !c.byPlayer to listOf(lost), null)); seq++
            return
        }
        val me = if (c.byPlayer) 0 else 4
        val got = c.options.filter { (i, n) -> res[me + i] - c.base[i] >= n }.maxByOrNull { (i, _) -> res[me + i] - c.base[i] } ?: return
        choice = null
        resQueue.add(ResChange(c.byPlayer, if (c.byPlayer) 60L else FX_LEAD_MS, 0, 0, c.byPlayer to listOf(got), null, null)); seq++
    }
    private suspend fun play(r: ResChange) {
        BattleFxClock.pending++
        try {
            val h = r.hold
            if (h != null) { kotlinx.coroutines.withTimeoutOrNull(DECISION_MAX_MS) { h.began.await() }; delay((r.delayMs - FX_LEAD_MS).coerceAtLeast(0L)) }
            else { delay(if (awaitTurn(r.ticket)) 0L else r.delayMs) }
            val run = start(r)
            if (run != null) { var w = 0L; while (fx.acting(run) && w < 3000L) { delay(40); w += 40 } }
        } finally {
            r.ticket.done.complete(Unit)
            // Pojistka: co nedopadlo (efekty vypnuté, přerušení), se ukáže hned
            r.gain?.let { releaseRes(it.first, it.second) }
            r.drainOpp?.let { releaseRes(it.first, it.second) }
            r.drainSelf?.let { releaseRes(it.first, it.second) }
            BattleFxClock.shortGap = r.mines != null
            BattleFxClock.pending--
            r.mines?.forEach { (i, _) -> releaseMine(r.byPlayer, i) }
        }
    }
    private fun start(r: ResChange): FxRun? {
        if (!enabled || fx.art == null || !sync()) return null
        val run = FxRun(fx.ec, 1)
        var minesLeft = r.mines?.size ?: 0
        fx.onSnd = { s, v -> SoundManager.playFx(s, v) }
        fx.slot = slotPos()
        fx.start(run) {
            for ((n, rc) in listOf(r.toMine to ArenaDecks.mine, r.toOpp to ArenaDecks.opponent)) if (n > 0 && rc != null)
                shuffleIn(n, back(rc === ArenaDecks.mine), (rc.center.x - origin.x).toDouble() / scale, (rc.center.y - origin.y).toDouble() / scale, (rc.height / scale).toDouble().coerceAtLeast(40.0))
            r.mines?.let { m -> val go = { mineGain(r.byPlayer, m) { i -> releaseMine(r.byPlayer, i); if (--minesLeft <= 0) run.tail = true } }; if (r.gain != null) at(.5, go) else go() }
            r.drainOpp?.let { d -> drain(d.first, d.second) { i -> landRes(d.first, i) } }
            r.drainSelf?.let { d -> drain(d.first, d.second) { i -> landRes(d.first, i) } }
            r.gain?.let { g -> val land = { i: Int -> landRes(g.first, i) }; if (r.drainOpp != null) at(.25) { gain(g.first, g.second, land) } else gain(g.first, g.second, land) }
        }
        BattleFxClock.acting = true
        running = true
        return run
    }
    private fun slotPos(): V? = flight?.target?.center?.let { V((it.x - origin.x).toDouble() / fx.scale, (it.y - origin.y).toDouble() / fx.scale) }

    private val holds = ArrayList<Hold>()
    private val fresh = ArrayList<Hold>()
    private var lastKey: String? = null
    private val actual = IntArray(4)
    /** Pořadí karty s efektem – spouští přehrání. */
    var seq = 0
        private set

    private fun change(h: Hold, i: Int) = (h.to ?: actual)[i] - h.from[i]
    private fun loss(h: Hold, i: Int) = (-change(h, i)).coerceAtLeast(0)

    /** Volá bojiště při každém složení: zachytí novou kartu a vrátí životy k zobrazení. */
    fun observe(values: IntArray, res: IntArray, card: Card?, action: CardAction?, isPlayer: Boolean): IntArray {
        hpTick
        val key = if (card == null) "-" else "${card.id}|$action|$isPlayer"
        val first = lastKey == null
        if (key != lastKey) {
            lastKey = key
            val cf = if (first || !enabled || card == null || fx.art == null) null else cardFx(card, action)
            // Další karta: změny životů odteď patří jí, ne předchozím (odhalení ztracených karet to nemění)
            if (cf != null || card == null || action == CardAction.PLAYED) for (h in holds) if (h.to == null) h.to = actual.copyOf()
            if (cf != null) {
                val h = Hold(cf, card!!, action, isPlayer, actual.copyOf(), resPrev.copyOfRange(if (isPlayer) 4 else 0, if (isPlayer) 8 else 4))
                // Lambda přes vlastnost, ne její hodnota: myHand/oppHand se mění s každým složením (líznuté karty)
                h.victimHand = if (isPlayer == (h.card.fxId !in OWN_HAND_FX)) { { oppHand() } } else { { myHand() } }
                h.victimCards = handPrev[if (isPlayer) 1 else 0]
                h.handAtPlay = res[if (isPlayer) 18 else 19]
                // Online přijdou nové ceny hned se zahranou kartou; offline je zadrží hra až po dolíznutí (handDraw)
                if (isPlayer && action == CardAction.PLAYED && h.card.fxId == "128" && BattleFxClock.handDraw == null)
                    h.card.fxSource().effects.firstNotNullOfOrNull { it as? CardEffect.ModifyHandCost }?.let { HandPrices.hold(it.delta) }
                h.twice = action == CardAction.PLAYED && activeEffects(card, isPlayer, false).count { it is CardEffect.AttackCastle } > 1
                holds.add(h); fresh.add(h); seq++
                if (isPlayer && !h.bomb) enqueue(h.ticket)
                BattleFxClock.busyFor(FX_LEAD_MS + FX_HP_WAIT_MS + 100)
            } else if (card == null) { holds.clear(); fresh.clear(); auraHolds.clear(); seq++; resPending.fill(0); resTokens.fill(0); resTick++ }
            if (card == null || action == CardAction.PLAYED) { choice = null; war = null; convert = null }
            if (card == null) gainSeen.forEach { it.clear() } else gainSeen[if (isPlayer) 1 else 0].clear()
            if (!first && enabled && fx.art != null && card != null && action == CardAction.PLAYED) { watchChoice(card, isPlayer); watchWar(card, isPlayer) }
            if (!first && enabled && fx.art != null && card != null && (action == CardAction.PLAYED || action == CardAction.DISCARDED)) resourceChange(card, isPlayer, cf, action == CardAction.DISCARDED)?.let { r ->
                r.hold = if (cf != null) holds.lastOrNull() else null
                r.gain?.let { holdRes(it.first, it.second, 1) }
                r.drainOpp?.let { holdRes(it.first, it.second, -1) }
                r.drainSelf?.let { holdRes(it.first, it.second, -1) }
                if (r.hold == null && isPlayer) enqueue(r.ticket)
                resQueue.add(r); seq++
            }
            // Krádež: oběti ubývá, jak koule vylétají, zloději přibývá, jak dopadají
            if (cf != null && action == CardAction.PLAYED) stealList(card!!, isPlayer)?.let { s ->
                holds.last().steal = s; holdRes(isPlayer, s, 1); holdRes(!isPlayer, s, -1)
            }
            if (cf != null && action == CardAction.PLAYED && card!!.fxSource().effects.any { it is CardEffect.DecisionConvertResource }) watchConvert(holds.last())
            if (card != null && action == CardAction.PLAYED) gainSeen[if (isPlayer) 0 else 1].addAll(card.fxSource().effects.filterIsInstance<CardEffect.GainResourcePerCardPlayed>())
        }
        // Tik aury: životy se změnily hned, na bojišti se ukážou až s dopadem animace
        if (auraHoldUntil > 0) {
            val until = auraHoldUntil; auraHoldUntil = 0
            if (lastKey != "-" && !values.contentEquals(actual)) {
                auraHolds.add(AuraHold(actual.copyOf(), values.copyOf(), until))
                mainHandler.postDelayed({ hpTick++ }, (until - android.os.SystemClock.uptimeMillis()).coerceAtLeast(0) + 16)
            }
        }
        auraHolds.removeAll { it.until <= android.os.SystemClock.uptimeMillis() }
        values.copyInto(actual)
        checkChoice(res)
        checkWar(res)
        checkConvert(res)
        turnGains?.let { gainPrev = it }
        auraGainsPrev = auraGains
        res.copyInto(resPrev, 0, 0, 8)
        clonePrev[0] = res[8]; clonePrev[1] = res[9]
        res.copyInto(minePrev, 0, 10, 18)
        res.copyInto(handPrev, 0, 18, 20)
        res.copyInto(deckPrev, 0, 20, 22)
        return IntArray(4) { i ->
            var v = actual[i].toDouble()
            for (a in auraHolds) v += a.from[i] - a.to[i]
            for (h in holds) {
                v += loss(h, i) * (1 - h.fracOf(i))
                if (h.healLate && !h.healed) v -= change(h, i).coerceAtLeast(0)
            }
            v.roundToInt()
        }
    }

    /** Efekty, které se mají spustit; prázdný slot (nová hra) všechno uklidí. */
    fun takeFresh(noCard: Boolean): List<suspend () -> Unit> {
        if (noCard) { tail = null; fx.clear(); hi.clear(); BattleFxClock.clear() }
        val new = fresh.toList()
        fresh.clear()
        val rs = if (noCard) emptyList() else resQueue.toList()
        resQueue.clear()
        return new.map { h -> suspend { play(h) } } + rs.map { r -> suspend { play(r) } }
    }

    private fun release(h: Hold) {
        holds.remove(h); h.frac = 1.0; h.healed = true; hpTick++
        h.steal?.let { releaseRes(h.byPlayer, it); releaseRes(!h.byPlayer, it); h.steal = null }
        h.conv?.let { c -> releaseRes(h.byPlayer, listOf(c[0] to c[2], c[1] to c[2])); h.conv = null }
        syncClock(0)
    }
    /** Soupeř čeká, dokud některý efekt ještě nedopadl. */
    private fun syncClock(after: Long) {
        BattleFxClock.clear()
        if (holds.any { it.frac < 1.0 }) BattleFxClock.busyFor(2500) else if (after > 0) BattleFxClock.busyFor(after)
    }

    /** Přehraje efekt jedné karty vedle už běžících. */
    private suspend fun play(h: Hold) {
        val cue = CARD_CUES[h.card.fxId]
        val res = h.card.soundResId
        var clip: SoundManager.Clip? = null
        var dir = if (h.byPlayer) 1 else -1
        var target = if (h.byPlayer) fx.ec else fx.pc
        BattleFxClock.pending++
        try {
            delay(30)
            if (cue != null) clip = if (h.own) res?.let { SoundManager.prepare(it) } else CardSoundSync.claim(h.card)
            // Moje karty jdou po sobě; karta, která čekala, je už dávno ve slotu – bez náběhu
            if (h.card.fxId == "C40" && h.victimCards > 0) {
                // Zákeřný špeh: krade se až po výběru karty. Mezitím na něj nikdo nečeká.
                val v = if (h.byPlayer) 1 else 0
                BattleFxClock.pending--
                val ok = try { kotlinx.coroutines.withTimeoutOrNull(60_000L) { while (handPrev[v] >= h.victimCards && h.to == null) delay(40); handPrev[v] < h.victimCards } ?: false }
                         finally { BattleFxClock.pending++ }
                if (!ok) return
                if (h.byPlayer) delay(150)
            }
            var waitedTurn = awaitTurn(h.ticket)
            if (waitedTurn && h !in holds) return
            // Rozhodnutí: životy drží a efekt začne, až když je vybráno. Mezitím na něj nikdo nečeká.
            if (h.card.fxId != "C40" && h.action == CardAction.PLAYED && h.card.fxSource().effects.any { it.isDecision }) {
                if (!waitedTurn) delay(FX_LEAD_MS - 30)
                if (deciding(h.byPlayer)) {
                    BattleFxClock.pending--
                    try { kotlinx.coroutines.withTimeoutOrNull(DECISION_MAX_MS) { while (deciding(h.byPlayer)) delay(40) } }
                    finally { BattleFxClock.pending++ }
                    if (h !in holds) return
                    if (h.byPlayer) delay(150)      // okno výběru se zavírá
                }
                waitedTurn = true
            }
            val early = ((cue?.start ?: 0.0) * 1000).toLong()
            if (waitedTurn) { if (early < 0) { if (!h.own) clip?.fire(); delay(-early) } }
            else if (early < 0) { delay((FX_LEAD_MS - 30 + early).coerceAtLeast(0)); if (!h.own) clip?.fire(); delay(-early) } else delay(FX_LEAD_MS - 30)
            if (h.cf.aim != FxAim.NONE) {
                var waited = 0L
                val limit = if (h.bomb) 240L else FX_HP_WAIT_MS
                while ((0..3).all { loss(h, it) == 0 } && h.to == null && waited < limit) { delay(30); waited += 30; if (waited >= 300 && !h.own) clip?.fire() }
                val me = loss(h, 0) + loss(h, 1); val opp = loss(h, 2) + loss(h, 3)
                // Bomba vybuchne vždy u toho, kdo ji lízl (online životy ubydou dřív, než se výbuch ukáže)
                if (me + opp == 0 && !h.bomb) return
                // Cíl = strana, která přišla o víc; při shodě soupeř hrajícího
                val hitOpp = if (h.bomb) !h.byPlayer else if (me == opp) h.byPlayer else opp > me
                val onWall = h.cf.aim == FxAim.WALL || (if (hitOpp) loss(h, 3) > loss(h, 2) else loss(h, 1) > loss(h, 0))
                sync()      // bez poloh není hradba „ready“ – první úder ve hře pak mířil na hrad
                target = bld(!hitOpp, onWall).takeIf { it.ready } ?: bld(!hitOpp, false)
                dir = if (hitOpp) 1 else -1
            }
            if (h.cf.build) {
                // Stavba: počkej, až životy přibudou; nesplněná podmínka = nic se nestaví
                val own = if (h.byPlayer) 0 else 2
                var waited = 0L
                while (change(h, own) <= 0 && change(h, own + 1) <= 0 && h.to == null && waited < FX_HP_WAIT_MS) { delay(30); waited += 30; if (waited >= 300 && !h.own) clip?.fire() }
                if (change(h, own) <= 0 && change(h, own + 1) <= 0 && h.card.fxSource().effects.any { it is CardEffect.ConditionalEffect }) return
            }
            if (!sync()) return
            if (holds.size > 10) holds.first().let { old -> if (old !== h) { old.run?.let { fx.kill(it) }; release(old) } }
            val run = FxRun(target, dir)
            h.victim = if (dir > 0) 2 else 0
            if (h.cf.aim == FxAim.HP) { run.lossCastle = loss(h, h.victim); run.lossWall = loss(h, h.victim + 1); run.castleB = bld(dir < 0, false); run.wallB = bld(dir < 0, true) }
            h.run = run
            run.bonus = activeEffects(h.card, h.byPlayer, false).count { it is CardEffect.AttackPlayer } > 1 || h.twice
            run.avail = h.avail
            if (h.steal != null) run.onSteal = { i, landed -> landRes(if (landed) h.byPlayer else !h.byPlayer, i) }
            if (convert?.hold === h) { var w = 0L; while (h.conv == null && w < FX_HP_WAIT_MS) { delay(30); w += 30 } }   // online: suroviny přijdou se stavem
            run.conv = h.conv; run.onConv = { i, _ -> landRes(h.byPlayer, i) }
            run.selfGain = change(h, if (dir > 0) 0 else 2)
            begin(h, run, clip, cue, res)
            h.began.complete(Unit)
            var waited = 0L
            while ((fx.acting(run) || hi.acting(run)) && waited < FX_HOLD_MAX_MS) {
                // Další moje karta nečeká na dohasínání (plamínky), jen na konec hlavního děje
                if (h.frac >= 1.0 && fx.custom.none { it.run === run } && hi.custom.none { it.run === run } && (h.cf.aim != FxAim.NONE || waited > 900)) h.ticket.done.complete(Unit)
                delay(40); waited += 40
            }
        } finally {
            // Efekt se nekonal: zvuk aspoň hned; odchod z bojiště: nic
            h.began.complete(Unit); h.ticket.done.complete(Unit)
            val alive = currentCoroutineContext().isActive
            if (!h.own && alive) clip?.fire() else clip?.release()
            h.clips.forEach { it.release() }
            release(h)
            BattleFxClock.shortGap = false
            BattleFxClock.pending--
        }
    }

    private fun begin(h: Hold, run: FxRun, clip: SoundManager.Clip?, cue: CardCue?, resId: Int?) {
        fx.onSnd = { s, v -> SoundManager.playFx(s, v) }
        syncClock(0)
        run.onHit = { f ->
            if (f > h.frac) {
                h.frac = f.coerceAtMost(1.0); hpTick++
                // Po plném dopadu už soupeř čekat nemusí, dohasínání mu nevadí
                if (f >= 1.0) syncClock(350)
            }
        }
        run.onHeal = { if (!h.healed) { h.healed = true; hpTick++ } }
        fx.slot = slotPos()
        fx.deckSrc = { mine -> (if (mine) ArenaDecks.mine else ArenaDecks.opponent)?.center?.let { V((it.x - origin.x).toDouble() / fx.scale, (it.y - origin.y).toDouble() / fx.scale) } }
        h.startT = fx.T
        // Kletba cen a Hromadná sleva míří na karty v ruce → kreslí se nad ní
        val eng = if (h.card.fxId in HAND_FX) hi else fx
        val handRects = { h.victimHand().map { r -> android.graphics.RectF((r.left - origin.x) / fx.scale, (r.top - origin.y) / fx.scale, (r.right - origin.x) / fx.scale, (r.bottom - origin.y) / fx.scale) } }
        if (eng === hi || h.card.fxId in HAND_TOO) {
            hi.onSnd = fx.onSnd; hi.slot = fx.slot
            hi.hexRects = handRects(); hi.hexSource = handRects
        }
        eng.start(run) {
            h.cf.run(this)
            if (h.card.fxId == "128") hi.start(run) { magicDiscount(1.25, h.handAtPlay + h.card.fxSource().effects.sumOf { (it as? CardEffect.DrawCard)?.count ?: 0 }, BattleFxClock.handDraw.takeIf { h.byPlayer }, h.byPlayer) }
            if (clip != null && cue != null) {
                at(cue.start) { clip.fire() }
                val more = if (h.card.fxId == "026" && run.bonus) listOf(SNIPE_GAP) else cue.more
                if (resId != null) more.forEach { d -> val c = SoundManager.prepare(resId); h.clips.add(c); at(cue.start + d) { c.fire() } }
            }
        }
        BattleFxClock.acting = true
        if (h.cf.aim == FxAim.NONE) { h.frac = 1.0; BattleFxClock.busyFor(1600) }
        running = true
    }

    /**
     * Do kdy (SystemClock.uptimeMillis) odložit vibraci: tik aury mění životy hned, ale zásah
     * v animaci dopadne až za chvíli ([AURA_HIT_S]). Nastavuje [auraTicks], čte [hitHaptics].
     */
    var hapticAt = 0L
    /** Do kdy nevibrovat za přírůstek stavby – vibrovalo už při dopadu jejího efektu. */
    var buildBuzzedUntil = 0L
    private var lastJolt = 0.0
    /**
     * Moje stavba: vibrace přesně v okamžiku, kdy efekt „dopadne“ (otřes obrazovky nebo mé stavby
     * vyskočí), síla podle přírůstku hradu + hradeb. Bez otřesu zůstává vibrace při ukázání přírůstku.
     */
    private fun buildImpact() {
        val j = maxOf(fx.shake, fx.pc.shake, fx.pw.shake)
        val jump = j > lastJolt + 2.0
        lastJolt = j
        if (!jump) return
        val h = holds.firstOrNull { it.cf.build && it.byPlayer && !it.buzzed && it.run != null && fx.T - it.startT > BUILD_JOLT_SKIP } ?: return
        h.buzzed = true
        val amount = change(h, 0).coerceAtLeast(0) + change(h, 1).coerceAtLeast(0)
        if (amount <= 0) return
        Haptics.impact(amount)
        buildBuzzedUntil = android.os.SystemClock.uptimeMillis() + 3000
    }
    /** Tik aury v tomto složení: do kdy podržet jeho změnu životů (0 = žádný nový tik). */
    private var auraHoldUntil = 0L
    /** Podržené změny životů z tiků aur: před tikem, po tiku, do kdy (uptime ms). */
    private class AuraHold(val from: IntArray, val to: IntArray, val until: Long)
    private val auraHolds = ArrayList<AuraHold>()
    private val mainHandler by lazy { android.os.Handler(android.os.Looper.getMainLooper()) }
    /** Online hra: vlastní tiky aur čekají na banner „Tvůj tah“ (viz [auraTicks]). */
    var onlineTurnLead = false
    /** Poslední viděné počítadlo tiků aur (hráč, soupeř); −1 = ještě nic. */
    private val tickSeen = IntArray(2) { -1 }
    /** Aury spuštěné na začátku tahu ([PlayerState.auraTickSeq] vzrostl) → krátká animace. */
    /**
     * @param watchAmount síla tiku Strážních věží na [isPlayer] (3, s Prokletou korunou sesílatele 6) a
     * @param attackMine důl útoku oběti – z nich odhad ztráty útoku, aby počítadlo ubývalo až s dopady šípů.
     * @param hp životy po tiku (hrad, hradby hráče, hrad, hradby soupeře); [actual] má ještě stav před ním.
     */
    fun auraTicks(isPlayer: Boolean, seq: Int, kinds: List<String>, hp: IntArray, watchAmount: Int = 0, attackMine: Int = 0) {
        val i = if (isPlayer) 0 else 1
        val prev = tickSeen[i]; tickSeen[i] = seq
        if (prev < 0 || seq <= prev || !enabled || fx.art == null || !sync()) return
        fx.onSnd = { s, v -> SoundManager.playFx(s, v) }
        val d = if (isPlayer) 1 else -1
        // Víc aur v jednom kroku (online: server pošle všechny tiky naráz) → postupně po 1 s, v pořadí vzniku.
        // Offline jde každý tik zvlášť (GameViewModel.runAuraTicksSeq), takže tu je vždy jen jedna.
        // Online: moje aury na začátku mého tahu navážou na banner „Tvůj tah“ (ten se ukáže
        // se stejným stavem); offline čeká na banner už GameViewModel, tady tedy bez odkladu.
        val lead = if (isPlayer && onlineTurnLead) (TURN_BANNER_MS + 80L) / 1000.0 else 0.0
        // Vibrace až s dopadem první aury (životy se mění hned, animace dopadne později)
        kinds.distinct().firstOrNull()?.let { k ->
            hapticAt = android.os.SystemClock.uptimeMillis() + ((lead + (AURA_HIT_S[k] ?: .3)) * 1000).toLong()
            auraHoldUntil = hapticAt
        }
        // Útočící aury (Polní tábor, Legie) míří na to, čemu tik opravdu ubral víc – hradbu, která ránu
        // pohltila, nebo hrad. Beze změny (Neprůrazná magie, útok 0) na hradbu, dokud stojí.
        val o = if (isPlayer) 2 else 0
        val lostCastle = actual[o] - hp[o]; val lostWall = actual[o + 1] - hp[o + 1]
        val onWall = if (lostCastle > 0 || lostWall > 0) lostWall >= lostCastle else actual[o + 1] > 0
        fun attacked() = bld(!isPlayer, onWall).takeIf { it.ready } ?: bld(!isPlayer, false)
        for ((i, k) in kinds.distinct().withIndex()) { val w = lead + i * 1.0; when (k) {
            AURA_MASONS     -> fx.start(FxRun(bld(!isPlayer, false), d)) { at(w) { masonsTick() } }
            AURA_CAMP       -> fx.start(FxRun(attacked(), d)) { at(w) { campTick() } }
            AURA_BLOOD_MOON -> fx.start(FxRun(bld(!isPlayer, false), d)) { at(w) { moonTick() } }
            AURA_PLAGUE     -> fx.start(FxRun(bld(isPlayer, false), -d)) { at(w) { plagueTick() } }
            AURA_BONFIRE    -> fx.start(FxRun(bld(!isPlayer, false), d)) { at(w) { bonfireTick() } }
            AURA_FORGE      -> fx.start(FxRun(bld(!isPlayer, false), d)) { at(w) { forgeTick() } }
            AURA_OBSERVATORY -> fx.start(FxRun(bld(!isPlayer, false), d)) { at(w) { observatoryTick() } }
            AURA_SINKHOLE   -> fx.start(FxRun(bld(isPlayer, true), -d)) { at(w) { sinkholeTick() } }
            AURA_CRIPPLE    -> fx.start(FxRun(bld(isPlayer, false), -d)) { at(w) { crippleTick() } }
            AURA_MUD        -> fx.start(FxRun(bld(isPlayer, false), -d)) { at(w) { crippleTick(0x8A5A2C, 0xE0B880) } }
            AURA_WEB        -> fx.start(FxRun(bld(isPlayer, false), -d)) { at(w) { webTick() } }
            AURA_LEECH      -> fx.start(FxRun(bld(isPlayer, false), -d)) { at(w) { leechTick() } }
            AURA_PRICE      -> fx.start(FxRun(bld(isPlayer, false), -d)) { at(w) { priceTick() } }
            AURA_HEX        -> fx.start(FxRun(bld(isPlayer, false), -d)) { at(w) { priceTick(0xB46EFF, 0xE0B4FF) } }
            AURA_LEGION     -> fx.start(FxRun(attacked(), d)) { at(w) { legionTick() } }
            AURA_SHRINE     -> fx.start(FxRun(bld(!isPlayer, false), d)) { at(w) { shrineTick() } }
            AURA_QUARRY     -> fx.start(FxRun(bld(!isPlayer, false), d)) { at(w) { quarryTick() } }
            AURA_ALTAR      -> fx.start(FxRun(bld(!isPlayer, false), d)) { at(w) { altarTick() } }
            AURA_FOREMAN    -> fx.start(FxRun(bld(!isPlayer, false), d)) { at(w) { priceTick(0xFFC83C, 0xFFF0A0) } }
            AURA_BLEED      -> fx.start(FxRun(bld(isPlayer, false), -d)) { at(w) { bleedTick() } }
            AURA_POISON     -> fx.start(FxRun(bld(isPlayer, false), -d)) { at(w) { plagueTick() } }
            AURA_WATCH      -> {
                // počítadlo útoku oběti drží původní hodnotu, každý zásah šípu ubere díl (landRes)
                val k = (if (isPlayer) 0 else 4) + 1
                val n = minOf(watchAmount, resPrev[k] + attackMine).coerceAtLeast(0)
                val loss = listOf(1 to n)
                if (n > 0) holdRes(isPlayer, loss, -1)
                fx.start(FxRun(bld(!isPlayer, true).takeIf { it.ready } ?: bld(!isPlayer, false), d)) { at(w) { watchTick(isPlayer, n) { landRes(isPlayer, 1) } }; if (n > 0) at(w + 2.5) { releaseRes(isPlayer, loss) } }
            }
        } }
        running = true
    }

    // ── Prokletá brána: kletba pro toho, kdo zaútočil ──
    /** Kletby viděné na hráči / soupeři (druh → kola) a zda jeho brána v tomto tahu už zasáhla. */
    private val cursesSeen = arrayOfNulls<Map<String, Int>>(2)
    private val gateSeen = BooleanArray(2)
    /** Nové kletby z brány, jejichž odznak se ukáže až s dopadem animace (hráč, soupeř) – čte [AuraBadges]. */
    private val gateHold = Array(2) { mutableStateOf(emptySet<String>()) }
    fun heldCurses(isPlayer: Boolean): Set<String> = gateHold[if (isPlayer) 0 else 1].value

    /**
     * Pozná, že kletbu seslala brána, a pustí [gateCurse]. Offline podle [PlayerState.gateFired]; server ho neposílá,
     * online tedy podle nové kletby na tom, kdo právě hrál kartu, zatímco druhý má bránu ([byPlayer] = čí je poslední karta).
     */
    fun gateCurses(player: PlayerState, ai: PlayerState, card: Card?, byPlayer: Boolean) {
        for (mine in listOf(true, false)) {
            val victim = if (mine) player else ai; val owner = if (mine) ai else player; val i = if (mine) 0 else 1
            val now = victim.auras.filter { it.kind in CURSE_AURAS }.associate { it.kind to it.turnsLeft }
            val prev = cursesSeen[i]; cursesSeen[i] = now
            val rise = owner.gateFired && !gateSeen[i]; gateSeen[i] = owner.gateFired
            if (card == null) { if (gateHold[i].value.isNotEmpty()) gateHold[i].value = emptySet(); continue }
            if (prev == null) continue
            val gained = now.filter { (k, n) -> n > (prev[k] ?: 0) }.keys
            val online = !owner.gateFired && byPlayer == mine && gained.isNotEmpty() && owner.auras.any { it.kind == AURA_CURSED_GATE && it.turnsLeft > 0 }
            if (!(rise || online) || !enabled || fx.art == null || !sync()) continue
            fx.onSnd = { s, v -> SoundManager.playFx(s, v) }
            // Útok nejdřív dopadne, brána odpoví až po něm
            val run = FxRun(bld(mine, false), if (mine) -1 else 1)
            run.onHit = { mainHandler.post { gateHold[i].value = emptySet() } }
            fx.start(run) { at(GATE_LEAD_S) { gateCurse() } }
            BattleFxClock.busyFor(((GATE_LEAD_S + 2.6) * 1000).toLong())
            running = true
            val fresh = gained.filter { it !in prev }.toSet()
            if (fresh.isNotEmpty()) {
                gateHold[i].value = fresh
                // Pojistka, kdyby efekt nedoběhl (obrazovka na pozadí)
                mainHandler.postDelayed({ gateHold[i].value = emptySet() }, 6000)
            }
        }
    }

    /** Karta hořící v ruce: plameny na hraně, která po ní postupuje odspodu ([rect] v souřadnicích kořene okna). */
    fun burnCard(rect: androidx.compose.ui.geometry.Rect, delayS: Double, dur: Double) {
        if (!enabled || fx.art == null || !sync()) return
        hi.onSnd = { s, v -> SoundManager.playFx(s, v) }
        val k = fx.scale.toDouble()
        val x0 = (rect.left - origin.x) / k; val w = rect.width / k; val y1 = (rect.bottom - origin.y) / k; val hh = rect.height / k
        hi.start(FxRun(hi.ec, 1)) { burn(x0, y1, w, hh, delayS, dur) }
        running = true
    }

    /**
     * Únava: [card] (kořen okna) se rozpadne na černý kouř a z něj meč probodne hrad toho, kdo ji lízl.
     * false = efekty nejsou k dispozici.
     */
    fun fatigue(mine: Boolean, amount: Int, fast: Boolean, card: androidx.compose.ui.geometry.Rect, burnS: Double): Boolean {
        if (!enabled || fx.art == null || !sync()) return false
        fx.onSnd = { s, v -> SoundManager.playFx(s, v) }
        val k = fx.scale.toDouble()
        val x = (card.center.x - origin.x) / k; val y = (card.center.y - origin.y) / k; val w = card.width / k; val h = card.height / k
        hi.start(FxRun(hi.ec, 1)) { cardSoot(x, y, w, h, burnS) }
        val run = FxRun(bld(mine, false), if (mine) -1 else 1)
        run.onHit = { BattleFxClock.fatigueFlying = false }
        BattleFxClock.fatigueFlying = true
        fx.start(run) { fatigueSword(x, y, amount, fast) }
        BattleFxClock.acting = true
        running = true
        return true
    }

    /** Vytvořená karta: světlo od zahrané karty ([from]) a zjevení na místě [to]. false = efekty nejsou k dispozici. */
    fun conjure(from: Offset?, to: () -> Offset?, size: Size, fly: Double, dur: Double, opp: Boolean): Boolean {
        if (!enabled || fx.art == null || !sync()) return false
        hi.onSnd = { s, v -> SoundManager.playFx(s, v) }
        val k = fx.scale.toDouble(); val f = from ?: to() ?: return false
        hi.start(FxRun(hi.ec, if (opp) -1 else 1)) {
            conjure((f.x - origin.x) / k, (f.y - origin.y) / k, { to()?.let { V((it.x - origin.x) / k, (it.y - origin.y) / k) } }, size.width / k, size.height / k, fly, dur)
        }
        running = true
        return true
    }

    private var slow = 0.016
    /** Smyčka po snímcích; běží jen, dokud se něco děje. */
    suspend fun loop() {
        var last = withFrameNanos { it }
        while (fx.busy || hi.busy) {
            val now = withFrameNanos { it }
            val raw = (now - last) / 1e9
            last = now
            // Pomalý telefon → méně částic, rychlý → zpět nahoru
            slow += (raw.coerceAtMost(.1) - slow) * .08
            if (slow > .024) fx.ql = (fx.ql - .012).coerceAtLeast(.35) else if (slow < .0185) fx.ql = (fx.ql + .004).coerceAtMost(qlMax)
            if (fx.ql > qlMax) fx.ql = qlMax
            sync()
            fx.step(raw.coerceIn(.001, .034))
            buildImpact()
            hi.ql = fx.ql; hi.step(raw.coerceIn(.001, .034))
            BattleFxClock.acting = fx.acting || hi.acting
            tick++
        }
        BattleFxClock.acting = false
        fx.clear(); hi.clear()
        running = false
        tick++
    }
}

/** Otřes v prvních desetinách sekundy stavebního efektu se za dopad nepočítá (některé efekty začínají zachvěním). */
internal const val BUILD_JOLT_SKIP = .12

/** Okamžik dopadu animace tiku aury od jejího začátku (s) – měří BattleFxTest.printAuraTickHits. */
private val AURA_HIT_S = mapOf(
    AURA_CAMP to .82, AURA_PLAGUE to .57, AURA_POISON to .57, AURA_LEECH to .05, AURA_PRICE to .2, AURA_HEX to .2, AURA_BLEED to .47,
    AURA_SINKHOLE to .37, AURA_LEGION to .70, AURA_MASONS to .23, AURA_WATCH to .5)

/** Prokletá brána: za jak dlouho po zahrání útoku brána odpoví (s) – útok mezitím dopadne. */
private const val GATE_LEAD_S = 1.4

/** Efekty mířící na karty v ruce (oběti / hrajícího). */
private val HAND_FX = setOf("121", "120")
/** Efekty, které kromě bojiště kreslí i nad ruku (Archmág: zlevnění karet). */
private val HAND_TOO = setOf("128")
/** Efekty mířící na ruku hrajícího (ne oběti). */
private val OWN_HAND_FX = setOf("120", "128")

/** Bomba a Explodovaná bomba: vybuchují při líznutí (nezahrávají se). */
private val BOMBS = setOf("C37", "C38")

/** Efekt karty: zahraná, zahozená s efektem zahození, nebo vybuchlá past (Bomba). */
private fun cardFx(card: Card, action: CardAction?): CardFx? = when {
    card.baseId in BOMBS                                               -> fxOf(card.baseId)
    action == CardAction.PLAYED                                        -> fxOf(card.fxId)
    action == CardAction.DISCARDED && card.discardEffects.isNotEmpty() -> DISCARD_FX[card.fxId] ?: fxOf(card.fxId)?.takeIf { it.aim != FxAim.NONE }
    else                                                               -> null
}

@Composable
internal fun rememberBattleFx(): BattleFxHost {
    val context = LocalContext.current
    val host = remember { BattleFxHost(isLowEndDevice(context)) }
    LaunchedEffect(host, host.enabled) {
        if (host.enabled && host.fx.art == null) {
            val low = host.low
            host.fx.art = withContext(Dispatchers.Default) { FxArt.load(context.resources, low) }
            host.fx.ql = host.qlMax
            host.hi.art = host.fx.art
        }
    }
    DisposableEffect(host, host.enabled) {
        if (host.enabled) SoundManager.loadFx()
        CardSoundSync.active = host.enabled
        onDispose { BattleFxClock.clear(); BattleFxClock.acting = false; BattleFxClock.fatigueFlying = false; BattleFxClock.pending = 0; CardSoundSync.active = false; CardSoundSync.drop() }
    }
    return host
}

/** Pořadí surovin v polích efektů. */
private val FX_RES = listOf(ResourceType.MAGIC, ResourceType.ATTACK, ResourceType.STONES, ResourceType.CHAOS)

/** Životy k zobrazení na bojišti (viz [BattleFxHost.observe]); bez hostitele rovnou skutečné. */
@Composable
internal fun battleFxHp(player: PlayerState, ai: PlayerState, card: Card?, action: CardAction?, byPlayer: Boolean, oppBack: Int): IntArray {
    val v = intArrayOf(player.castleHP, player.wallHP, ai.castleHP, ai.wallHP)
    val host = LocalBattleFx.current ?: return v.also { hitHaptics(it, card, null) }
    val flight = LocalFlightOverlay.current
    host.flight = flight
    val myBack = playerCardBackResId()
    val appRes = LocalContext.current.resources
    LaunchedEffect(host, myBack, oppBack) {
        val (a, b) = withContext(Dispatchers.Default) { FxArt.cardBack(appRes, myBack) to FxArt.cardBack(appRes, oppBack) }
        host.fx.cardBacks[0] = a; host.fx.cardBacks[1] = b
    }
    val hand = player.hand.map { it.id }
    host.myHand = { hand.mapNotNull { flight?.sources?.get(it) } }
    fun r(p: PlayerState, t: ResourceType) = p.resources[t] ?: 0
    val res = intArrayOf(r(player, ResourceType.MAGIC), r(player, ResourceType.ATTACK), r(player, ResourceType.STONES), r(player, ResourceType.CHAOS),
        r(ai, ResourceType.MAGIC), r(ai, ResourceType.ATTACK), r(ai, ResourceType.STONES), r(ai, ResourceType.CHAOS),
        player.cloneNextPlayed ?: 0, ai.cloneNextPlayed ?: 0,
        *IntArray(8) { k -> (if (k < 4) player else ai).mines[FX_RES[k % 4]] ?: 0 }, player.hand.size, ai.hand.size, player.deck.size, ai.deck.size)
    host.auraGains = listOf(player.auraCardGains(), ai.auraCardGains())
    host.turnGains = if (player.deck.any { it.id == "__dummy__" } || ai.deck.any { it.id == "__dummy__" }) null
                     else listOf(player.gainResourcePerCardPlayed.toList(), ai.gainResourcePerCardPlayed.toList())
    fun watchAmt(caster: PlayerState) = if (caster.auras.any { it.kind == AURA_CROWN }) 6 else 3
    host.auraTicks(true, player.auraTickSeq, player.lastAuraTick, v, watchAmt(ai), player.mines[ResourceType.ATTACK] ?: 0)
    host.auraTicks(false, ai.auraTickSeq, ai.lastAuraTick, v, watchAmt(player), ai.mines[ResourceType.ATTACK] ?: 0)
    host.gateCurses(player, ai, card, byPlayer)
    val shown = host.observe(v, res, card, action, byPlayer)
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(host, host.seq) { host.takeFresh(card == null).forEach { scope.launch { it() } } }
    hitHaptics(shown, card, host)
    return shown
}

/**
 * Vibrace, když na bojišti ubude hrad/hradba, nebo mi přibude aspoň [Haptics.BUILD_MIN] (stavba).
 * Zobrazené hodnoty → s efekty v okamžiku dopadu, bez nich hned; tik aury až s dopadem jeho animace
 * ([BattleFxHost.hapticAt]). Nová hra ([card] == null) jen srovná výchozí stav.
 */
@Composable
private fun hitHaptics(shown: IntArray, card: Card?, host: BattleFxHost?) {
    val prev = androidx.compose.runtime.remember { IntArray(4) { -1 } }
    val now = shown.copyOf()
    androidx.compose.runtime.SideEffect {
        if (card != null && prev[0] >= 0) {
            val me = (prev[0] - now[0]).coerceAtLeast(0) + (prev[1] - now[1]).coerceAtLeast(0)
            val opp = (prev[2] - now[2]).coerceAtLeast(0) + (prev[3] - now[3]).coerceAtLeast(0)
            val built = (now[0] - prev[0]).coerceAtLeast(0) + (now[1] - prev[1]).coerceAtLeast(0)
            val wait = ((host?.hapticAt ?: 0L) - android.os.SystemClock.uptimeMillis()).coerceAtLeast(0L)
            if (me > 0) Haptics.hit(me, mine = true, delayMs = wait)
            else if (opp > 0) Haptics.hit(opp, mine = false, delayMs = wait)
            else if (built > 0 && (host?.buildBuzzedUntil ?: 0L) < android.os.SystemClock.uptimeMillis()) Haptics.build(built, delayMs = wait)
        }
        now.copyInto(prev)
    }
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

/**
 * Vrstva nad bojištěm a panely, ale POD kartami v ruce (karty mají přednost). V klasickém rozložení
 * je ruka v pruhu dole – tam se efekty ořežou ([handBand]). Nesmí být ve vrstvě Offscreen (míchá se přičítáním).
 */
@Composable
internal fun BattleFxLayer(host: BattleFxHost, handBand: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp(0f)) {
    Canvas(Modifier.fillMaxSize().onGloballyPositioned { host.origin = it.positionInRoot(); host.size = it.size.toSize() }) {
        host.tick
        if (host.running) drawIntoCanvas { c ->
            val n = c.nativeCanvas
            n.save()
            if (handBand.value > 0f) n.clipRect(0f, 0f, size.width, size.height - handBand.toPx())
            host.fx.drawFront(n)
            n.restore()
        }
    }
}

/** Vrstva nad rukou: hoření a zjevení karet. Pohání i smyčku obou vrstev. */
@Composable
internal fun BattleFxTopLayer(host: BattleFxHost) {
    // Jeden trvalý běh, který čeká na [running]. LaunchedEffect(host.running) smyčku nerozjel, když další efekt
    // začal ve stejném snímku, kdy předchozí doběhl (true → false → true bez rekompozice), a animace pak stály.
    LaunchedEffect(host) {
        while (true) {
            androidx.compose.runtime.snapshotFlow { host.running }.first { it }
            host.loop()
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        host.tick
        if (host.running && host.hi.busy) drawIntoCanvas { host.hi.drawFront(it.nativeCanvas) }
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
