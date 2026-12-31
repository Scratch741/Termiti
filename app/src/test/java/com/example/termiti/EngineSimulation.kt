package com.example.termiti

import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.Executors
import kotlin.random.Random

/**
 * Simulace AI vs AI nad SKUTEČNÝM herním enginem – protějšek simulátoru
 * v deckbuilder.html, který má pravidla i AI přepsané v JavaScriptu.
 *
 * Z herního kódu se bere: karty (cards.json přes CardRepository), efekty
 * (applyEffects), rozhodování AI (aiChooseAction), stav hráče a lízání
 * (PlayerState), vyhodnocení výhry (GameState), rozhodovací karty
 * (decisionOptions / scoreCardForSituation) a presety (presetDecks).
 *
 * Vlastní je jen orchestrace tahu: port AI větve GameViewModel.finishTurn bez UI,
 * zvuků, logu a pauz. Obě strany hrají jako AI. Při změně pravidel tahu
 * v GameViewModel (pořadí platby, combo, zahození, rozhodovací karty) je
 * potřeba [playTurn] srovnat.
 *
 * Start odpovídá hře s vlastním balíčkem (constructed): hrad 50, hradby 15 se stropem 40,
 * cíl 100 (CONSTRUCTED_* v PlayerState.kt), ruka 4, max. ruka 7, náhodně kdo začíná.
 * Náhodné módy (randomModeCards / randomModeRanking) hrají jako ve hře 30 / 70. BEZ pasivních schopností –
 * ve hře dostane AI 2 náhodné, tady by jen přidaly šum, který HTML simulátor nemá.
 *
 * Normálně se přeskakuje (trvá desítky sekund). Spuštění:
 *   ENGINE_SIM=1 ./gradlew testDebugUnitTest --tests "*EngineSimulation*"
 * Volitelně ENGINE_SIM_GAMES=<her na dvojici> (výchozí 400).
 * Výsledek: stdout testu + app/build/engine-sim.txt
 */
class EngineSimulation {

    // Pravidla hry – výchozí = constructed ve hře; přepsatelné pro what-if simulace
    /** Cíl výhry stavbou v constructed (ENGINE_SIM_WIN, výchozí CONSTRUCTED_WIN_TARGET). Hrad má strop MAX_CASTLE. */
    private val winTarget = System.getenv("ENGINE_SIM_WIN")?.toIntOrNull() ?: CONSTRUCTED_WIN_TARGET
    /** Strop hradeb v constructed (ENGINE_SIM_MAXWALL, výchozí CONSTRUCTED_MAX_WALL). Náhodné módy mají MAX_WALL. */
    private val maxWall   = System.getenv("ENGINE_SIM_MAXWALL")?.toIntOrNull() ?: CONSTRUCTED_MAX_WALL
    /** Start hradu v constructed (ENGINE_SIM_START, výchozí CONSTRUCTED_START_CASTLE). Náhodné módy mají vlastních 30 / 70. */
    private val startCastleConstructed = System.getenv("ENGINE_SIM_START")?.toIntOrNull() ?: CONSTRUCTED_START_CASTLE
    /** Start hradeb (ENGINE_SIM_STARTWALL, výchozí 15). */
    private val startWall = System.getenv("ENGINE_SIM_STARTWALL")?.toIntOrNull() ?: 15
    @Volatile private var maxHand   = 7
    @Volatile private var startHand = 4

    private val allCards: List<Card> by lazy {
        val f = listOf("src/main/assets/cards.json", "app/src/main/assets/cards.json")
            .map(::File).first { it.exists() }
        CardRepository.parseCardsJson(f.readText())
    }
    private val byId by lazy { allCards.associateBy { it.id } }

    /** Jak hra skončila, z pohledu balíčku A (GameState.playerState). */
    private class Outcome(val result: GameResult, val rounds: Int, val finisher: String?,
                          val track: Track = Track())

    /** Sledovaná karta v jedné hře: kolo prvního zahrání (0 = nezahrána) a počet zahození, [0] = A, [1] = B. */
    private class Track {
        val playedRound = IntArray(2)
        val discarded = IntArray(2)
        /** Hrad A, hrad B, hradby A, hradby B na konci každého dokončeného kola. */
        val castles = mutableListOf<IntArray>()
    }

    // ── Háčky pro varianty karet (viz cardVariants) – nastavují se před během, během hry jen čtou ──
    /** Náhrada karty podle id (jiná cena / efekty). Platí i pro karty vytvořené za hry (AddCardsToDeck…). */
    @Volatile private var overrides: Map<String, Card> = emptyMap()
        set(value) { field = value; effectivePool = if (value.isEmpty()) null else allCards.map { value[it.id] ?: it } }
    /** allCards s [overrides] – šablony pro efekty, které vytváří karty (jinak by vznikla původní verze). */
    @Volatile private var effectivePool: List<Card>? = null
    private val pool: List<Card> get() = effectivePool ?: allCards
    /**
     * Náhrada ConvertWallToCastle (Pohlcení hradeb). AI kartu boduje jako originál,
     * jen efekt při zahrání je jiný – převod s limitem se ze stávajících efektů
     * složit nedá (BuildWall(-N) by AI odradil a kartu by skoro nehrála).
     */
    @Volatile private var wallConvert: ((PlayerState) -> Unit)? = null
    /** Karta, jejíž zahrání/zahození se počítá (Outcome.track) – null = nesleduje se. */
    @Volatile private var trackId: String? = null
    /** Úprava balíčků před hrou (např. výměna karty za jinou ve všech presetech). */
    @Volatile private var deckEdit: (Map<String, Int>) -> Map<String, Int> = { it }

    /**
     * Presety ze hry + volitelně balíček navíc pro testování (ENGINE_SIM_EXTRA_DECK="Název=id:n,id:n,…").
     * Balíček navíc hraje round robin spolu s presety, ve hře se nemění nic.
     */
    private val presetDecks: List<Pair<String, Map<String, Int>>> by lazy {
        val extra = System.getenv("ENGINE_SIM_EXTRA_DECK")?.let { all ->
            // Víc balíčků naráz oddělí středník; stejný název jako preset = místo něj
            all.split(';').map { spec ->
                val (name, list) = spec.split('=', limit = 2)
                name.trim() to list.split(',').associate { it.trim().split(':').let { (id, k) -> id to k.toInt() } }
            }
        } ?: emptyList()
        PRESET_DECKS.filter { (name, _) -> extra.none { it.first == name } } + extra
    }

    /** Prázdná karta pro ablaci – AI ji nezahraje (nic nedělá), jen zabírá místo v balíčku. */
    private val blank = Card(id = "BLANK", name = "(prázdná)", description = "", cost = 0,
                             costType = ResourceType.MAGIC, effects = emptyList())

    private fun newSide(counts: Map<String, Int>, startCastle: Int = 35, wallCap: Int = maxWall) =
        PlayerState(castleHP = startCastle, wallHP = minOf(startWall, wallCap), maxWall = wallCap).also { s ->
        s.deck.addAll(deckEdit(counts).flatMap { (id, n) ->
            List(n) { if (id == "BLANK") blank else overrides[id] ?: byId.getValue(id) }
        }.withUniqueIds())
        s.deck.shuffle()
        s.drawCards(startHand)
    }

    private fun playGame(deckA: Map<String, Int>, deckB: Map<String, Int>,
                         startCastle: Int = startCastleConstructed, target: Int = winTarget,
                         wallCap: Int = maxWall): Outcome {
        val a = newSide(deckA, startCastle, wallCap)
        val b = newSide(deckB, startCastle, wallCap)
        return playStates(a, b, target)
    }

    /** Hra mezi připravenými stranami (balíček zamíchaný, ruka líznutá) – A = playerState. */
    private fun playStates(a: PlayerState, b: PlayerState, target: Int, targetB: Int = target,
                           onPlay: ((side: Int, card: Card, played: Boolean) -> Unit)? = null): Outcome {
        val gs = GameState(playerState = a, aiState = b, currentTurn = 1,
                           playerWinTarget = target, aiWinTarget = targetB)
        val aStarts = Random.nextBoolean()
        var aTurn = aStarts
        var first = true
        var waitedA = false
        var waitedB = false
        val track = Track()
        while (true) {
            val me  = if (aTurn) a else b
            val opp = if (aTurn) b else a

            // Začátek tahu: suroviny, líz (začínající hráč v 1. tahu nelíže)
            opp.expireAuras()   // konec soupeřova tahu
            val ticks = me.generateResources()
            applyAuraTicks(ticks, me, opp)
            gs.checkWinCondition()?.let { return Outcome(it, gs.currentTurn, "aura", track) }
            val drawN = (if (!first) 1 else 0) + auraExtraDraw(ticks)   // + Hvězdná observatoř
            if (drawN > 0 && me.deck.isNotEmpty()) {
                val dr = me.drawCards(drawN, maxHand)
                if (dr.traps.isNotEmpty()) gs.checkWinCondition()?.let { return Outcome(it, gs.currentTurn, "past", track) }
            }
            first = false

            val oppWaited = if (aTurn) waitedB else waitedA
            // Bez ruky i balíčku nejde nic dělat → automatický pas (jako auto-pass ve hře)
            val turn = if (me.hand.isEmpty() && me.deck.isEmpty()) TurnEnd(waited = true)
                       else playTurn(me, opp, gs, oppWaited) { card, played ->
                           val side = if (aTurn) 0 else 1
                           onPlay?.invoke(side, card, played)
                           if (card.baseId == trackId) {
                               if (played) { if (track.playedRound[side] == 0) track.playedRound[side] = gs.currentTurn }
                               else track.discarded[side]++
                           }
                       }
            turn.result?.let { return Outcome(it, gs.currentTurn, turn.finisher, track) }
            if (aTurn) waitedA = turn.waited else waitedB = turn.waited

            // Konec tahu: jednotahové efekty (ve hře se mažou na konci kola, platí jen
            // pro karty strany, která je nastavila – vychází to nastejno)
            me.drawCardOnPlay.clear()
            me.gainResourcePerCardPlayed.clear()
            me.gainCastlePerCardPlayed.clear()
            me.cloneNextPlayed = null
            me.attackCardsThisTurn = 0
            me.nextCardIsCombo = false

            // Kolo končí tahem druhého hráče
            if (aTurn != aStarts) { gs.currentTurn++; track.castles.add(intArrayOf(a.castleHP, b.castleHP, a.wallHP, b.wallHP)) }
            val cap = roundCap
            if (cap != null && gs.currentTurn > cap) {
                val sa = a.castleHP * 2 + a.wallHP; val sb = b.castleHP * 2 + b.wallHP
                return Outcome(when { sa > sb -> GameResult.PLAYER_HP_WINS_TURN_LIMIT; sb > sa -> GameResult.AI_HP_WINS_TURN_LIMIT; else -> GameResult.DRAW }, gs.currentTurn, null, track)
            }
            if (a.hand.isEmpty() && a.deck.isEmpty() && b.hand.isEmpty() && b.deck.isEmpty())
                return Outcome(gs.resolveByHp(), gs.currentTurn, null, track)
            gs.checkWinCondition()?.let { return Outcome(it, gs.currentTurn, null, track) }
            aTurn = !aTurn
        }
    }

    /**
     * Zahození, která AI něco stála (efekt při zahození ubral hrad, nebo hradby, které měla):
     * „karta | situace" → počet. Situace: plná ruka?, kolik karet šlo zahrát.
     */
    private val harmfulDiscards = java.util.concurrent.ConcurrentHashMap<String, Int>()
    private val allDiscards = java.util.concurrent.atomic.AtomicInteger()

    private fun recordHarmfulDiscard(card: Card, me: PlayerState) {
        allDiscards.incrementAndGet()
        val castleLoss = card.discardEffects.filterIsInstance<CardEffect.BuildCastle>().sumOf { (-it.amount).coerceAtLeast(0) }
        val wallLoss   = minOf(card.discardEffects.filterIsInstance<CardEffect.BuildWall>().sumOf { (-it.amount).coerceAtLeast(0) }, me.wallHP)
        if (castleLoss + wallLoss == 0) return
        val affordable = me.hand.count { it.id != card.id && (it.isXCost || (me.resources[it.costType] ?: 0) >= it.effectiveCost) }
        val key = "${card.name} | ruka ${me.hand.size}${if (me.hand.size >= 7) " (plná)" else ""} | zahratelných $affordable | hrad −$castleLoss, hradby −$wallLoss"
        harmfulDiscards.merge(key, 1, Int::plus)
    }

    /** Karty zkopírované Chaotickou replikací (CloneNextPlayed): jméno → [počet, součet kol]. */
    private val cloneStats = java.util.concurrent.ConcurrentHashMap<String, IntArray>()

    private class TurnEnd(val waited: Boolean = false, val result: GameResult? = null, val finisher: String? = null)

    /** Oslabená strana (měření skillu): s pravděpodobností [weakP] místo volby AI zahraje náhodnou zahratelnou kartu. */
    private val weakSide = ThreadLocal<PlayerState?>()
    @Volatile private var weakP = 0.0

    // ── Mistr za hráče (ENGINE_SIM_MISTR=1) ───────────────────────────────────
    /** Strana, za kterou v tomto vlákně hraje Mistr; druhá strana má běžnou AI jako soupeři kampaně ve hře. */
    private val masterSide = ThreadLocal<PlayerState?>()
    private val masterProcs = java.util.concurrent.ConcurrentLinkedQueue<Process>()
    private val masterProc = ThreadLocal.withInitial {
        val dir = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "tools/ai").isDirectory }
        ProcessBuilder("node", "tools/ai/mistr_radky.js").directory(dir).redirectError(ProcessBuilder.Redirect.INHERIT).start().also { masterProcs += it }
    }
    private val masterMoves = java.util.concurrent.atomic.AtomicInteger()
    private val masterFails = java.util.concurrent.atomic.AtomicInteger()
    private val masterError = java.util.concurrent.atomic.AtomicReference<String?>()

    /** Tah Mistra ze stejného balíku jako v telefonu; null = nepovedlo se, zahraje běžná AI. */
    private fun masterChoice(me: PlayerState, opp: PlayerState, gs: GameState, canDiscard: Boolean, oppWaited: Boolean): AiAction? {
        val g = if (me === gs.aiState) gs else gs.copy(playerWinTarget = gs.aiWinTarget, aiWinTarget = gs.playerWinTarget)
        val p = masterProc.get()
        p.outputStream.run { write((AiSearchCodec.position(me, opp, g, allCards, false, canDiscard, false, oppWaited, 0).toString() + "\n").toByteArray()); flush() }
        val line = StringBuilder()
        while (true) { val b = p.inputStream.read(); if (b < 0) error("Mistr skončil"); if (b == 10) break; line.append(b.toChar()) }
        val o = org.json.JSONObject(line.toString()); val id = o.optString("id")
        masterMoves.incrementAndGet()
        return when (o.optString("t")) {
            "E" -> AiAction.Wait
            "P" -> me.hand.firstOrNull { it.id == id && (it.isXCost || (me.resources[it.costType] ?: 0) >= it.effectiveCost) }?.let { AiAction.Play(it) }
            "D" -> if (canDiscard) me.hand.firstOrNull { it.id == id }?.let { AiAction.Discard(it) } else null
            else -> null
        }.also { if (it == null) { masterFails.incrementAndGet(); masterError.compareAndSet(null, line.toString()) } }
    }

    /** Odběr pozic před každou volbou AI (viz [aiPositions]). */
    private var positionDump: ((PlayerState, PlayerState, GameState, Boolean) -> Unit)? = null

    /**
     * Pozice pro kontrolu mostu k Mistrovi: AI_POSITIONS=<soubor> zapíše řádky JSON {p: pozice, h: co jde zahrát, ...},
     * `node tools/ai/zkus_most.js <soubor>` ověří, že pravidla serveru vidí totéž.
     */
    @Test
    fun aiPositions() {
        val path = System.getenv("AI_POSITIONS") ?: return
        val out = java.io.File(path).bufferedWriter()
        var n = 0
        positionDump = { me, opp, gs, canDiscard ->
            n++
            val g = if (me === gs.aiState) gs else gs.copy(playerWinTarget = gs.aiWinTarget, aiWinTarget = gs.playerWinTarget)
            val p = AiSearchCodec.position(me, opp, g, allCards, false, canDiscard, false, false, 0)
            val playable = me.hand.filter { it.isXCost || (me.resources[it.costType] ?: 0) >= it.effectiveCost }
            out.write(org.json.JSONObject().put("p", p).put("h", org.json.JSONArray(playable.map { it.id }))
                .put("ceny", org.json.JSONObject(me.hand.associate { it.id to it.effectiveCost }))
                .put("typy", org.json.JSONObject(me.hand.associate { it.id to it.type })).toString() + "\n")
        }
        val decks = PRESET_DECKS.map { it.second }
        repeat(150) { i -> playGame(decks[i % decks.size], decks.random()) }
        positionDump = null
        out.close()
        println("pozic $n")
    }

    private fun chooseAction(me: PlayerState, opp: PlayerState, gs: GameState, canDiscard: Boolean, oppWaited: Boolean): AiAction {
        // Cíle stavby se v kampani liší: první = můj, druhý = soupeřův
        val (mine, his) = if (me === gs.aiState) gs.aiWinTarget to gs.playerWinTarget else gs.playerWinTarget to gs.aiWinTarget
        positionDump?.invoke(me, opp, gs, canDiscard)
        if (masterSide.get() === me) masterChoice(me, opp, gs, canDiscard, oppWaited)?.let { return it }
        val c = aiChooseAction(me, opp, mine, his, canDiscard = canDiscard, playerWaited = oppWaited)
        if (c !is AiAction.Play || weakSide.get() !== me || Random.nextDouble() >= weakP) return c
        val playable = me.hand.filter { !it.isPlaceholder && (it.isXCost || (me.resources[it.costType] ?: 0) >= it.effectiveCost) }
        return if (playable.isEmpty()) c else AiAction.Play(playable.random())
    }

    /** Port AI tahu z GameViewModel.finishTurn (od transformShapeShifters po konec smyčky). */
    private fun playTurn(me: PlayerState, opp: PlayerState, gs: GameState, oppWaited: Boolean,
                         onAction: (card: Card, played: Boolean) -> Unit = { _, _ -> }): TurnEnd {
        transformShapeShifters(me.hand, allCards)
        updateMirrorCards(me.hand, opp.lastPlayedCard, allCards)
        updateCloneCards(me.hand, me.lastPlayedCard, allCards)

        var pending: AiAction? = null
        var discardUsed = false
        while (true) {
            transformShapeShifters(me.hand, allCards, onlyNew = true)
            val choice = pending ?: chooseAction(me, opp, gs, !discardUsed, oppWaited)
            pending = null
            when (choice) {
                is AiAction.Play -> {
                    val card = choice.card
                    onAction(card, true)
                    me.preCostResources = me.resources.toMap()
                    val xValue: Int
                    if (card.isXCost) {
                        xValue = me.resources[card.costType] ?: 0
                        me.resources[card.costType] = 0
                    } else {
                        xValue = 0
                        me.resources[card.costType] = (me.resources[card.costType] ?: 0) - card.effectiveCost
                    }
                    me.lastPlayedType = card.type
                    val comboBoost = me.nextCardIsCombo
                    if (comboBoost) me.nextCardIsCombo = false
                    me.brokeThrough = false
                    val cloneCount = me.cloneNextPlayed
                    if (cloneCount != null && cloneCount > 0) {
                        cloneStats.merge(card.name, intArrayOf(1, gs.currentTurn)) { a, b -> intArrayOf(a[0] + b[0], a[1] + b[1]) }
                        repeat(cloneCount) {
                            me.deck.add(card.copy(id = "${card.id}_clone_${java.util.UUID.randomUUID()}", isGenerated = true))
                        }
                        me.deck.shuffle()
                        me.cloneNextPlayed = null
                    }
                    repeat(me.drawCardOnPlay.count { it.isEmpty() || it == card.type }) { me.drawCards(1) }
                    for (grp in me.perCardGains()) {
                        if (grp.cardType == null || grp.cardType == card.type)
                            me.resources[grp.type] = ((me.resources[grp.type] ?: 0) + grp.amount).coerceAtMost(MAX_RESOURCE)
                    }
                    for (gcpp in me.gainCastlePerCardPlayed) {
                        if (gcpp.cardType == null || gcpp.cardType == card.type)
                            me.castleHP = (me.castleHP + gcpp.amount).coerceAtMost(100)
                    }
                    me.hand.remove(card)
                    me.discardPile.add(card)
                    val convert = wallConvert
                    if (convert != null && card.effects.any { it is CardEffect.ConvertWallToCastle }) convert(me)
                    else applyEffects(
                        card.playEffects(me), me, opp, pool, xValue = xValue,
                        onDrawCard = { state, count -> repeat(count) { state.drawCards(1, maxHand) } },
                        maxHandSize = maxHand,
                        opponentMaxHandSize = maxHand
                    )
                    resolveDecisions(card, me, opp, if (me === gs.aiState) gs.aiWinTarget else gs.playerWinTarget)
                    me.preCostResources = null
                    if (card.costType == ResourceType.ATTACK) me.attackCardsThisTurn++
                    val prevLast = me.lastPlayedCard
                    me.lastPlayedCard = card
                    if (card.effects.any { it is CardEffect.Mirror } && opp.lastPlayedCard != null) {
                        me.lastPlayedCard = opp.lastPlayedCard
                    } else if (card.effects.any { it is CardEffect.Clone } && prevLast != null) {
                        me.lastPlayedCard = prevLast
                    }
                    resetMirrorCloneInPile(me.discardPile, card, allCards)
                    updateCloneCards(me.hand, me.lastPlayedCard, allCards)
                    updateMirrorCards(opp.hand, me.lastPlayedCard, allCards)

                    gs.checkWinCondition()?.let { return TurnEnd(result = it, finisher = card.name) }
                    if ((card.isCombo || comboBoost || me.brokeThrough) && !me.webbedTurn) {
                        pending = chooseAction(me, opp, gs, !discardUsed, oppWaited)
                    } else {
                        return TurnEnd()
                    }
                }
                is AiAction.Wait -> {
                    if (oppWaited && me.deck.isEmpty() && opp.deck.isEmpty())
                        return TurnEnd(waited = true, result = gs.resolveByHp())
                    return TurnEnd(waited = true)
                }
                is AiAction.Discard -> {
                    val card = choice.card
                    onAction(card, false)
                    recordHarmfulDiscard(card, me)
                    me.hand.remove(card)
                    me.discardPile.add(card)
                    if (card.discardEffects.isNotEmpty()) {
                        applyEffects(card.discardEffects, me, opp, pool,
                                     maxHandSize = maxHand, opponentMaxHandSize = maxHand)
                        gs.checkWinCondition()?.let { return TurnEnd(result = it, finisher = card.name + " (zahození)") }
                    }
                    discardUsed = true
                }
            }
        }
    }

    /** AI volba u rozhodovacích karet – port stejného bloku z GameViewModel.finishTurn. */
    private fun resolveDecisions(card: Card, me: PlayerState, opp: PlayerState, target: Int) {
        fun isDecision(fx: CardEffect) =
            fx is CardEffect.DecisionBurnOpponent || fx is CardEffect.DecisionChooseType  ||
            fx is CardEffect.DecisionFromDiscard  || fx is CardEffect.DecisionFromDeck    ||
            fx is CardEffect.DecisionDrawFromDeck || fx is CardEffect.DecisionMine        ||
            fx is CardEffect.SmartJoker           || fx is CardEffect.PeekAndStealHand   ||
            fx is CardEffect.DecisionChooseResource || fx is CardEffect.DecisionConvertResource ||
            fx is CardEffect.DecisionDispelAura   || fx is CardEffect.DecisionChooseEffect   || fx is CardEffect.DecisionDiscardCopies || fx is CardEffect.DecisionCastAura || fx is CardEffect.DecisionStealAura
        val copied: List<CardEffect> = when {
            card.effects.any { it is CardEffect.Mirror } -> opp.lastPlayedCard?.effects?.filter(::isDecision) ?: emptyList()
            card.effects.any { it is CardEffect.Clone }  -> me.lastPlayedCard?.effects?.filter(::isDecision) ?: emptyList()
            else -> emptyList()
        }
        fun options(fx: CardEffect, excludeId: String? = null) =
            decisionOptions(fx, me, opp, allCards, excludeId, target) { _, _ -> error("DecisionChooseResource AI nevolá") }
        for (fx in card.effects + copied) when (fx) {
            is CardEffect.DecisionBurnOpponent -> options(fx).firstOrNull()?.let { opp.deck.remove(it); opp.discardPile.add(it) }
            is CardEffect.DecisionChooseType   -> options(fx).firstOrNull()?.let { chosen ->
                val c = chosen.copy(id = "${chosen.id}_${java.util.UUID.randomUUID()}", isGenerated = true,
                                    costModifier = -fx.costReduction)
                if (me.hand.size < maxHand) me.hand.add(c)
            }
            is CardEffect.DecisionFromDiscard  -> options(fx, excludeId = card.id).firstOrNull()?.let {
                me.discardPile.remove(it); if (me.hand.size < maxHand) me.hand.add(it)
            }
            is CardEffect.DecisionFromDeck     -> options(fx).firstOrNull()?.let {
                if (me.hand.size < maxHand) me.hand.add(it.copy(id = "${it.id}_${java.util.UUID.randomUUID()}", isGenerated = true))
            }
            is CardEffect.DecisionDrawFromDeck -> options(fx).firstOrNull()?.let {
                me.deck.removeAll { c -> c.id == it.id }; if (me.hand.size < maxHand) me.hand.add(it)
            }
            is CardEffect.DecisionMine -> options(fx).minByOrNull { c ->
                me.mines[c.firstMineType] ?: 0
            }?.let { if (me.hand.size < maxHand) me.hand.add(it.copy(id = "${it.id}_${java.util.UUID.randomUUID()}", isGenerated = true)) }
            is CardEffect.SmartJoker -> options(fx).maxByOrNull { scoreCardForSituation(it, me, opp, target) }?.let {
                if (me.hand.size < maxHand) me.hand.add(it.copy(id = "${it.id}_${java.util.UUID.randomUUID()}", isGenerated = true))
            }
            is CardEffect.PeekAndStealHand -> options(fx).maxByOrNull { scoreCardForSituation(it, me, opp, target) }?.let {
                opp.hand.remove(it)
                if (me.hand.size < maxHand) me.hand.add(it.copy(id = "${it.id}_stolen_${java.util.UUID.randomUUID()}", isGenerated = true))
            }
            is CardEffect.DecisionChooseResource -> if (fx.drain) bestDrain(fx, opp)?.let { drainResource(opp, it.type, it.amount) }
            else fx.options.minByOrNull { me.resources[it.type] ?: 0 }?.let {
                me.resources[it.type] = ((me.resources[it.type] ?: 0) + it.amount).coerceAtMost(MAX_RESOURCE)
            }
            is CardEffect.DecisionConvertResource -> bestConvert(me)?.let { (from, to) -> convertResource(me, from, to) }
            is CardEffect.DecisionDispelAura -> bestDispel(me, opp)?.let { dispelChosenAura(it, me, opp) }
            is CardEffect.DecisionStealAura -> bestSteal(me, opp)?.let { stealChosenAura(it, me, opp) }
            is CardEffect.DecisionChooseEffect -> fx.options.getOrNull(bestEffectOption(fx, me, opp))?.let { applyEffects(it, me, opp, allCards) }
            is CardEffect.DecisionCastAura -> bestCast(options(fx))?.let { applyEffects(it.effects, me, opp, allCards) }
            is CardEffect.DecisionDiscardCopies -> bestChronicle(me, card.id)?.let { shuffleCopiesIntoDeck(me, it, fx.copies) }
            else -> {}
        }
    }

    // ── Statistiky ───────────────────────────────────────────────────────────

    private class DeckStats {
        var games = 0; var points = 0.0; var wins = 0
        var winDestroy = 0; var winBuild = 0; var winHp = 0
        var roundsOfWins = 0
        /** Výhry do 10. / do 12. kola – jak často balíček soupeře „přejede". */
        var winsBy10 = 0; var winsBy12 = 0
        val finishers = mutableMapOf<String, Int>()
    }

    /** Jak hra skončila: hrad (zboření / dostavění), balíčky (oba vyčerpané → srovnání hradů), limit (kola). */
    private fun endKind(r: GameResult) = when (r) {
        GameResult.PLAYER_HP_WINS, GameResult.AI_HP_WINS, GameResult.DRAW -> "deck"
        GameResult.PLAYER_HP_WINS_TURN_LIMIT, GameResult.AI_HP_WINS_TURN_LIMIT -> "limit"
        else -> "castle"
    }

    /** Úpravy dalších karet pro náhodné módy: ENGINE_SIM_OVERRIDE="155=3:AP6,154=6:AP15:ZDECK.155.2" (zápis jako u ENGINE_SIM_RANDOM). */
    private fun globalOverrides(): Map<String, Card> = System.getenv("ENGINE_SIM_OVERRIDE")?.split(',')
        ?.map { it.trim() }?.filter { it.isNotEmpty() }
        ?.associate { spec -> spec.substringBefore('=').trim() to cardFromSpec(spec) } ?: emptyMap()

    /** Limit kol (ENGINE_SIM_ROUNDS): po N kolech rozhodne hrad + polovina hradeb – měří „tempo“ bez vlivu vyčerpání balíčků. */
    @Volatile private var roundCap: Int? = System.getenv("ENGINE_SIM_ROUNDS")?.toIntOrNull()
    /** Druhý sloupec v náhodných módech: tempo do N kol (ENGINE_SIM_TEMPO, výchozí 15, 0 = vypnout). */
    private val tempoRounds = System.getenv("ENGINE_SIM_TEMPO")?.toIntOrNull() ?: 15

    private fun isWinA(r: GameResult) = r == GameResult.AI_CASTLE_DESTROYED || r == GameResult.PLAYER_CASTLE_BUILT ||
        r == GameResult.PLAYER_HP_WINS || r == GameResult.PLAYER_HP_WINS_TURN_LIMIT
    private fun isWinB(r: GameResult) = r == GameResult.PLAYER_CASTLE_DESTROYED || r == GameResult.AI_CASTLE_BUILT ||
        r == GameResult.AI_HP_WINS || r == GameResult.AI_HP_WINS_TURN_LIMIT

    private fun record(st: DeckStats, o: Outcome, asA: Boolean) {
        st.games++
        val won  = if (asA) isWinA(o.result) else isWinB(o.result)
        val lost = if (asA) isWinB(o.result) else isWinA(o.result)
        st.points += if (won) 1.0 else if (lost) 0.0 else 0.5
        if (!won) return
        st.wins++; st.roundsOfWins += o.rounds
        if (o.rounds <= 10) st.winsBy10++
        if (o.rounds <= 12) st.winsBy12++
        when (o.result) {
            GameResult.AI_CASTLE_DESTROYED, GameResult.PLAYER_CASTLE_DESTROYED -> st.winDestroy++
            GameResult.PLAYER_CASTLE_BUILT, GameResult.AI_CASTLE_BUILT         -> st.winBuild++
            else                                                               -> st.winHp++
        }
        o.finisher?.let { st.finishers[it] = (st.finishers[it] ?: 0) + 1 }
    }

    /**
     * Ablace: skupina karet z balíčku [ENGINE_SIM_DECK] (výchozí AI Chaos) se nahradí
     * prázdnou kartou a měří se pokles průměrné úspěšnosti proti ostatním presetům.
     * Skupiny: ENGINE_SIM_ABLATION="název=id,id,id;název=id,…" (id lze opakovat).
     */
    @Test
    fun ablation() {
        val spec = System.getenv("ENGINE_SIM_ABLATION")
        assumeTrue("Ablace se spouští jen s ENGINE_SIM_ABLATION", spec != null)
        val n = System.getenv("ENGINE_SIM_GAMES")?.toIntOrNull() ?: 1000
        val deckName = System.getenv("ENGINE_SIM_DECK") ?: "🌀 AI Chaos"
        overrides = globalOverrides()   // ENGINE_SIM_OVERRIDE platí pro všechny balíčky
        val base = presetDecks.first { it.first == deckName }.second
        val others = presetDecks.filter { it.first != deckName }
        fun avg(deck: Map<String, Int>): Double = others.sumOf { (_, opp) ->
            var pts = 0.0
            repeat(n) {
                val o = playGame(deck, opp)
                pts += if (isWinA(o.result)) 1.0 else if (isWinB(o.result)) 0.0 else 0.5
            }
            100 * pts / n
        } / others.size

        val out = StringBuilder()
        val baseAvg = avg(base)
        out.appendLine("Ablace $deckName, $n her proti každému z ${others.size} presetů")
        out.appendLine(String.format("  %-34s %5.1f %%", "beze změny", baseAvg))
        for (group in spec!!.split(';').filter { it.isNotBlank() }) {
            val (label, ids) = group.split('=', limit = 2)
            val deck = base.toMutableMap()
            var removed = 0
            for (id in ids.split(',').map { it.trim() }) {
                val left = deck[id] ?: error("$id v balíčku $deckName není (nebo už je celý pryč)")
                if (left == 1) deck.remove(id) else deck[id] = left - 1
                deck["BLANK"] = (deck["BLANK"] ?: 0) + 1
                removed++
            }
            val a = avg(deck)
            out.appendLine(String.format("  %-34s %5.1f %%  (%+.1f, %d karet, %+.1f na kartu)",
                label, a, a - baseAvg, removed, (a - baseAvg) / removed))
        }
        println(out)
        File("build").takeIf { it.isDirectory }?.let { File(it, "engine-ablation.txt").writeText(out.toString()) }
    }

    /** Sledovaná karta za celý round robin, po balíčcích. */
    private class TrackStats { var games = 0; var played = 0; var roundSum = 0; var discarded = 0 }
    private var lastTrack: Map<String, TrackStats> = emptyMap()

    /** Průměrná úspěšnost každého presetu proti ostatním; dvojice běží paralelně. */
    private fun roundRobinAvg(n: Int): Map<String, Double> {
        val presets = presetDecks
        val pairs = presets.indices.flatMap { i -> (i + 1 until presets.size).map { j -> i to j } }
        val pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors())
        try {
            val tracks = presets.associate { it.first to TrackStats() }
            val scores = pairs.map { (i, j) ->
                pool.submit<Double> {
                    var pts = 0.0
                    val ti = TrackStats(); val tj = TrackStats()
                    repeat(n) {
                        val o = playGame(presets[i].second, presets[j].second)
                        pts += if (isWinA(o.result)) 1.0 else if (isWinB(o.result)) 0.0 else 0.5
                        for ((t, side) in listOf(ti to 0, tj to 1)) {
                            t.games++
                            val r = o.track.playedRound[side]
                            if (r > 0) { t.played++; t.roundSum += r }
                            t.discarded += o.track.discarded[side]
                        }
                    }
                    synchronized(tracks) {
                        for ((t, idx) in listOf(ti to i, tj to j)) tracks.getValue(presets[idx].first).apply {
                            games += t.games; played += t.played; roundSum += t.roundSum; discarded += t.discarded
                        }
                    }
                    pts / n
                }
            }.map { it.get() }
            lastTrack = tracks
            val tot = DoubleArray(presets.size)
            pairs.forEachIndexed { k, (i, j) -> tot[i] += scores[k]; tot[j] += 1 - scores[k] }
            return presets.indices.associate { presets[it].first to 100 * tot[it] / (presets.size - 1) }
        } finally { pool.shutdown() }
    }

    private class Variant(
        val name: String,
        val cards: List<Card> = emptyList(),
        val wall: ((PlayerState) -> Unit)? = null,
        val deck: ((Map<String, Int>) -> Map<String, Int>)? = null
    )

    private fun capConvert(cap: Int): (PlayerState) -> Unit = { s ->
        val m = minOf(s.wallHP, cap)
        s.castleHP = (s.castleHP + m).coerceAtMost(100)
        s.wallHP -= m
    }

    /**
     * Varianty Krvavého úderu (100), Daně z chaosu (C44) a Pohlcení hradeb (139) –
     * stejná sada jako v HTML simulátoru, round robin všech presetů pro každou.
     * Spuštění: ENGINE_SIM_VARIANTS=1 (volitelně ENGINE_SIM_GAMES, výchozí 1500).
     */
    @Test
    fun cardVariants() {
        assumeTrue("Varianty se spouští jen s ENGINE_SIM_VARIANTS=1", System.getenv("ENGINE_SIM_VARIANTS") != null)
        val n = System.getenv("ENGINE_SIM_GAMES")?.toIntOrNull() ?: 1500
        val k = byId.getValue("100"); val d = byId.getValue("C44"); val p = byId.getValue("139")
        val chaosLead = Condition.ResourceMoreThanOpponent(ResourceType.CHAOS)
        fun dan(dmg: Int, steal: Int) = d.copy(effects = listOf(
            CardEffect.AttackCastle(dmg), CardEffect.ConditionalEffect(chaosLead, CardEffect.StealCastle(steal))))
        fun krv(ap: Int, sc: Int) = k.copy(effects = listOf(CardEffect.AttackPlayer(ap), CardEffect.StealCastle(sc)))
        val variants = listOf(
            Variant("výchozí"),
            Variant("K: krádež 6→4",        listOf(krv(5, 4))),
            Variant("K: cena 6→7",          listOf(k.copy(cost = 7))),
            Variant("K: útok 8 + krádež 3", listOf(krv(8, 3))),
            Variant("K: útok 4 + krádež 4", listOf(krv(4, 4))),
            Variant("K → Dělostřelectvo", deck = { c ->
                val n100 = c["100"] ?: 0
                if (n100 == 0) c else (c - "100") + ("021" to (c["021"] ?: 0) + n100)
            }),
            Variant("D: poškození 7→6",     listOf(dan(6, 4))),
            Variant("D: krádež 4→2",        listOf(dan(7, 2))),
            Variant("D: cena 4→5",          listOf(d.copy(cost = 5))),
            Variant("P: max 20",            wall = capConvert(20)),
            Variant("P: max 25",            wall = capConvert(25)),
            Variant("P: polovina zdi",      wall = { s -> s.castleHP = (s.castleHP + (s.wallHP + 1) / 2).coerceAtMost(100); s.wallHP = 0 }),
            Variant("P: cena 8→11",         listOf(p.copy(cost = 11))),
            Variant("K krádež 4 + P max 25", listOf(krv(5, 4)), wall = capConvert(25)),
        )
        val results = LinkedHashMap<String, Map<String, Double>>()
        val t0 = System.currentTimeMillis()
        for (v in variants) {
            overrides = v.cards.associateBy { it.id }
            wallConvert = v.wall
            deckEdit = v.deck ?: { it }
            results[v.name] = roundRobinAvg(n)
            println("hotovo: ${v.name} (${(System.currentTimeMillis() - t0) / 1000} s)")
        }
        overrides = emptyMap(); wallConvert = null; deckEdit = { it }

        val decks = presetDecks.map { it.first }
        val base = results.getValue("výchozí")
        val out = StringBuilder()
        out.appendLine("Herní engine – varianty karet, round robin ${decks.size} presetů, $n her na dvojici " +
                       "(${(System.currentTimeMillis() - t0) / 1000} s). Hodnoty = průměrná úspěšnost v %, v závorce rozdíl proti výchozí.")
        out.appendLine()
        out.appendLine(String.format("%-24s", "varianta") + decks.joinToString("") { String.format("%16s", it.take(14)) })
        for ((name, r) in results) {
            out.appendLine(String.format("%-24s", name) + decks.joinToString("") { dk ->
                val v = r.getValue(dk)
                if (name == "výchozí") String.format("%16.1f", v) else String.format("%9.1f (%+5.1f)", v, v - base.getValue(dk))
            })
        }
        println(out)
        File("build").takeIf { it.isDirectory }?.let { File(it, "engine-variants.txt").writeText(out.toString()) }
    }

    /**
     * Pohlcení hradeb (139) za vyšší cenu: jak se změní úspěšnost balíčků a jak často ho
     * Obránce (hodně kamenných dolů) a AI Chaos (hybrid) stihnou zahrát.
     * Spuštění: ENGINE_SIM_POHLCENI=1 (volitelně ENGINE_SIM_GAMES, výchozí 2000).
     */
    @Test
    fun pohlceniCost() {
        assumeTrue("Spouští se jen s ENGINE_SIM_POHLCENI=1", System.getenv("ENGINE_SIM_POHLCENI") != null)
        val n = System.getenv("ENGINE_SIM_GAMES")?.toIntOrNull() ?: 2000
        val p = byId.getValue("139")
        val k4 = byId.getValue("100").copy(effects = listOf(CardEffect.AttackPlayer(5), CardEffect.StealCastle(4)))
        val runs = listOf(8, 11, 13, 15, 16).map { "cena $it" to listOf(p.copy(cost = it)) } +
                   listOf(15, 16).map { "cena $it + Krvavý úder krádež 4" to listOf(p.copy(cost = it), k4) }
        val decks = presetDecks.map { it.first }
        val users = presetDecks.filter { (it.second["139"] ?: 0) > 0 }.map { it.first }
        val t0 = System.currentTimeMillis()
        var base: Map<String, Double>? = null
        val rows = mutableListOf<String>()
        val trackRows = mutableListOf<String>()
        trackId = "139"
        for ((name, cards) in runs) {
            overrides = cards.associateBy { it.id }
            val r = roundRobinAvg(n)
            val b = base ?: r.also { base = it }
            rows += String.format("%-34s", name) + decks.joinToString("") { dk ->
                val v = r.getValue(dk)
                if (r === b) String.format("%16.1f", v) else String.format("%9.1f (%+5.1f)", v, v - b.getValue(dk))
            }
            trackRows += String.format("%-34s", name) + users.joinToString("") { dk ->
                val t = lastTrack.getValue(dk)
                String.format("   %-14s zahráno %5.1f %% her, v kole %4.1f, zahozeno %4.1f %% her",
                    dk.take(14), 100.0 * t.played / t.games, t.roundSum.toDouble() / t.played.coerceAtLeast(1),
                    100.0 * t.discarded / t.games)
            }
            println("hotovo: $name (${(System.currentTimeMillis() - t0) / 1000} s)")
        }
        overrides = emptyMap(); trackId = null
        val out = StringBuilder()
        out.appendLine("Herní engine – Pohlcení hradeb podle ceny, $n her na dvojici (${(System.currentTimeMillis() - t0) / 1000} s)")
        out.appendLine("Průměrná úspěšnost v %, v závorce rozdíl proti ceně 8:")
        out.appendLine(String.format("%-34s", "") + decks.joinToString("") { String.format("%16s", it.take(14)) })
        rows.forEach(out::appendLine)
        out.appendLine()
        out.appendLine("Jak balíčky s Pohlcením kartu využijí:")
        trackRows.forEach(out::appendLine)
        println(out)
        File("build").takeIf { it.isDirectory }?.let { File(it, "engine-pohlceni.txt").writeText(out.toString()) }
    }

    /**
     * Obecné varianty cen a jednoduchých efektů bez úprav kódu:
     *   ENGINE_SIM_COSTS="C35=3;C35=4"         – každá varianta zvlášť (proti výchozímu stavu)
     *   ENGINE_SIM_COSTS="C35=3,100=7"         – víc změn v jedné variantě
     *   ENGINE_SIM_COSTS="100=fx:AP7+SC4"      – nové efekty (cena zůstává)
     *   ENGINE_SIM_COSTS="100=6:AP7+SC4"       – cena i efekty
     *   ENGINE_SIM_COSTS="021=fx:AP15+BMS1"    – útok 15 + zablokuje soupeřův důl kamene na 1 kolo
     *   ENGINE_SIM_COSTS="C25=nocombo"          – bez combo (combo = naopak přidat)
     *   ENGINE_SIM_COSTS="C25>C26"              – výměna karty ve všech presetech (i s dalšími změnami)
     *   ENGINE_SIM_COSTS="C23=fx:DECK.C34.3"    – karty do balíčku (OPP.<id>.<n> = do soupeřova)
     * Kódy efektů viz [fxFromCode]. U karet z první varianty se sleduje, jak často je
     * balíčky zahrají. Volitelně ENGINE_SIM_GAMES (výchozí 2000).
     */
    /** Karta ze zápisu "id" nebo "id=cena:combo:efekty" (viz costVariants); "BLANK" = prázdná. */
    private fun cardFromSpec(spec: String): Card {
        if (spec == "BLANK") return blank
        val (id, value) = spec.split('=', limit = 2).let { it[0].trim() to it.getOrNull(1) }
        var card = byId.getValue(id)
        for (part in (value ?: "").split(':').map { it.trim() }.filter { it.isNotEmpty() && it != "fx" }) {
            card = when {
                part.toIntOrNull() != null -> card.copy(cost = part.toInt())
                part == "combo"            -> card.copy(isCombo = true)
                part == "nocombo"          -> card.copy(isCombo = false)
                // Z… = efekty při zahození ("Z" samotné = žádné), např. 154=6:AP15:ZDECK.155.2
                part.startsWith("Z")       -> card.copy(discardEffects = part.drop(1).split('+').filter { it.isNotEmpty() }.map(::fxFromCode))
                else                       -> card.copy(effects = part.split('+').map(::fxFromCode))
            }
        }
        return card
    }

    /**
     * Hodnota karty v NÁHODNÝCH módech (párové měření). Pro každou hru se vygeneruje
     * balíček daného módu a [copies] jeho karet se nahradí: hráč A dostane kartu X,
     * hráč B kartu Y, jinak mají oba stejný balíček (supernáhodný ho ve hře taky sdílí).
     * Výhry A − 50 % ≈ o kolik je X lepší než Y.
     *
     *   ENGINE_SIM_RANDOM="popis=X|Y;popis2=X|Y"   X, Y = "id", "id=cena:combo:efekty" nebo "BLANK"
     *   ENGINE_SIM_MODE=super (výchozí, 50 karet sdílených, hrad 30) | balanced (30 karet, každý vlastní, hrad 30)
     *   ENGINE_SIM_GAMES (výchozí 20000 her na řádek), ENGINE_SIM_COPIES (výchozí 2)
     */
    @Test
    fun randomModeCards() {
        val spec = System.getenv("ENGINE_SIM_RANDOM")
        assumeTrue("Spouští se jen s ENGINE_SIM_RANDOM", spec != null)
        val n      = System.getenv("ENGINE_SIM_GAMES")?.toIntOrNull() ?: 20000
        val copies = System.getenv("ENGINE_SIM_COPIES")?.toIntOrNull() ?: 2
        val mode   = System.getenv("ENGINE_SIM_MODE") ?: "super"
        val out = StringBuilder()
        out.appendLine("Herní engine – hodnota karty v módu '$mode', $n her na řádek, $copies kopie nahrazeny " +
                       "(hrad 30). Výhry hráče s kartou X proti hráči s kartou Y (− 50 %), jinak stejný balíček.")
        out.appendLine("  celá hra = do konce (často do vyčerpání balíčků – zvýhodní karty, které balíček prodlouží, a znevýhodní lízání);")
        out.appendLine("  tempo = konec po ${tempoRounds}. kole, vyhrává větší hrad ×2 + hradby. Úpravy cards.json se neprojeví (build ho přegeneruje z cards.js) – varianty zadávej v příkazu.")
        val t0 = System.currentTimeMillis()
        for (row in spec!!.split(';').filter { it.isNotBlank() }) {
            val (label, pair) = row.split('=', limit = 2)
            val (xs, ys) = pair.split('|').map { it.trim() }
            // Upravená karta dostane syntetické id, ať X a Y mohou být tatáž karta s jinými
            // efekty. Neupravená drží skutečné id – Shapeshifter se pozná podle "C34_".
            val xId = if ('=' in xs) "XSIM" else xs
            val yId = if ('=' in ys) "YSIM" else ys
            overrides = buildMap {
                putAll(globalOverrides())
                if (xId == "XSIM") put(xId, cardFromSpec(xs).copy(id = xId))
                if (yId == "YSIM") put(yId, cardFromSpec(ys).copy(id = yId))
            }
            val ends = java.util.concurrent.ConcurrentHashMap<String, Int>()
            val pct = pairedWinPct(xId, yId, n, mode, copies, ends)
            val se = 100 * Math.sqrt(0.25 / n)
            val deckOut = 100.0 * (ends["deck"] ?: 0) / n
            // Tempo: stejné měření, jen hra končí po N kolech (hrad ×2 + hradby) – bez vlivu vyčerpání balíčků
            val tempo = if (tempoRounds > 0 && roundCap == null) {
                roundCap = tempoRounds
                try { pairedWinPct(xId, yId, n, mode, copies) - 50 } finally { roundCap = null }
            } else null
            out.appendLine(String.format("  %-34s celá hra %+6.1f   tempo %s   ±%.1f   (hry do vyčerpání balíčků %4.1f %%)",
                label, pct - 50, tempo?.let { String.format("%+6.1f", it) } ?: "   –  ", 2 * se, deckOut))
            println("hotovo: $label (${(System.currentTimeMillis() - t0) / 1000} s)")
        }
        overrides = emptyMap()
        println(out)
        File("build").takeIf { it.isDirectory }?.let { File(it, "engine-random.txt").writeText(out.toString()) }
    }

    /**
     * Diagnostika párového měření: jak hry končí (zboření / dostavění / došly balíčky / limit kol),
     * kolik kol trvají a co AI se sledovanou kartou X dělá (zahraje / zahodí / nechá v ruce).
     *   ENGINE_SIM_DIAG="154" (+ ENGINE_SIM_MODE, ENGINE_SIM_GAMES)
     */
    @Test
    fun randomModeDiag() {
        val x = System.getenv("ENGINE_SIM_DIAG"); assumeTrue("Spouští se jen s ENGINE_SIM_DIAG", x != null)
        val n = System.getenv("ENGINE_SIM_GAMES")?.toIntOrNull() ?: 2000
        val mode = System.getenv("ENGINE_SIM_MODE") ?: "super"
        trackId = x; overrides = globalOverrides()
        val ends = java.util.concurrent.ConcurrentHashMap<String, Int>()
        val rounds = java.util.concurrent.atomic.AtomicLong(); val played = IntArray(2); val disc = IntArray(2); var wins = 0.0
        repeat(n) {
            val baseA = if (mode == "balanced") buildBalancedDeck(allCards) else buildSuperRandomDeck(allCards)
            val baseB = if (mode == "balanced") buildBalancedDeck(allCards) else baseA
            fun withX(d: Map<String, Int>, id: String): Map<String, Int> {
                val m = d.toMutableMap(); repeat(2) { val k = m.keys.random(); m[k] = m.getValue(k) - 1; if (m[k] == 0) m.remove(k) }
                m[id] = (m[id] ?: 0) + 2; return m
            }
            val o = playGame(withX(baseA, x!!), withX(baseB, "BLANK"), startCastle = 30, target = 70, wallCap = MAX_WALL)
            wins += if (isWinA(o.result)) 1.0 else if (isWinB(o.result)) 0.0 else 0.5
            ends.merge(o.result.name, 1, Int::plus); rounds.addAndGet(o.rounds.toLong())
            if (o.track.playedRound[0] > 0) played[0]++; disc[0] += o.track.discarded[0]
        }
        trackId = null; overrides = emptyMap()
        val out = StringBuilder()
        out.appendLine("Diagnostika '$mode': $x (A) proti BLANK (B), $n her. Výhry A ${"%.1f".format(100 * wins / n)} %, průměr ${"%.1f".format(rounds.get().toDouble() / n)} kol.")
        ends.entries.sortedByDescending { it.value }.forEach { (k, v) -> out.appendLine(String.format("  %-28s %5.1f %%", k, 100.0 * v / n)) }
        out.appendLine("  karta X zahrána aspoň jednou v ${"%.1f".format(100.0 * played[0] / n)} % her, zahozena ${"%.2f".format(disc[0].toDouble() / n)}× na hru")
        println(out)
        File("build").takeIf { it.isDirectory }?.let { File(it, "engine-diag.txt").writeText(out.toString()) }
    }

    /** Kolik her přesáhne daný počet kol (podklad pro limit kol). */
    private fun longGames(r: List<Int>) = "  přesáhne: " + listOf(40, 45, 50, 55, 60, 70, 99).joinToString(", ") { k ->
        "$k kol ${"%.2f".format(100.0 * r.count { it > k } / r.size)} %" } + ", nejdelší ${r.max()}"

    /**
     * Nastavení hradu v náhodném módu: pro každé nastavení „hrad/cíl/strop hradeb“ odehraje
     * [n] her se stejným generovaným balíčkem pro obě strany a vypíše délku her, jak končí
     * a které karty hru dokončí.
     *   ENGINE_SIM_SETTINGS="30/70/50;50/100/40" (+ ENGINE_SIM_MODE=super|balanced, ENGINE_SIM_GAMES)
     * Výsledek: app/build/engine-settings.txt
     */
    @Test
    fun randomModeSettings() {
        val spec = System.getenv("ENGINE_SIM_SETTINGS"); assumeTrue("Spouští se jen s ENGINE_SIM_SETTINGS", spec != null)
        val n = System.getenv("ENGINE_SIM_GAMES")?.toIntOrNull() ?: 4000
        val mode = System.getenv("ENGINE_SIM_MODE") ?: "super"
        val out = StringBuilder()
        out.appendLine("Nastavení hradu v módu '$mode', $n her na nastavení, hradby na startu $startWall")
        for (cfg in spec!!.split(';').filter { it.isNotBlank() }) {
            val (castle, target, wallCap) = cfg.trim().split('/').map { it.toInt() }
            val ends = java.util.concurrent.ConcurrentHashMap<String, Int>()
            val finishers = java.util.concurrent.ConcurrentHashMap<String, Int>()
            val rounds = java.util.concurrent.atomic.AtomicLong()
            val lengths = java.util.concurrent.ConcurrentLinkedQueue<Int>()
            val by10 = java.util.concurrent.atomic.AtomicInteger()
            val threads = Runtime.getRuntime().availableProcessors()
            val pool = Executors.newFixedThreadPool(threads)
            try {
                (0 until threads).map { t ->
                    pool.submit {
                        repeat(n / threads + if (t < n % threads) 1 else 0) {
                            val a = if (mode == "balanced") buildBalancedDeck(allCards) else buildSuperRandomDeck(allCards)
                            val b = if (mode == "balanced") buildBalancedDeck(allCards) else a
                            val o = playGame(a, b, startCastle = castle, target = target, wallCap = wallCap)
                            lengths += o.rounds
                            ends.merge(o.result.name.substringAfter('_'), 1, Int::plus)
                            rounds.addAndGet(o.rounds.toLong())
                            if (o.rounds <= 10) by10.incrementAndGet()
                            o.finisher?.let { finishers.merge(it, 1, Int::plus) }
                        }
                    }
                }.forEach { it.get() }
            } finally { pool.shutdown() }
            out.appendLine()
            out.appendLine("hrad $castle, cíl $target, strop hradeb $wallCap: průměr ${"%.1f".format(rounds.get().toDouble() / n)} kol, " +
                           "do 10. kola skončí ${"%.1f".format(100.0 * by10.get() / n)} %")
            ends.entries.sortedByDescending { it.value }.forEach { (k, v) -> out.appendLine(String.format("  %-24s %5.1f %%", k, 100.0 * v / n)) }
            out.appendLine(longGames(lengths.toList()))
            val fin = finishers.values.sum().coerceAtLeast(1)
            out.appendLine("  dokončí: " + finishers.entries.sortedByDescending { it.value }.take(10)
                .joinToString(", ") { "${it.key} ${"%.1f".format(100.0 * it.value / fin)} %" })
        }
        println(out)
        File("build").takeIf { it.isDirectory }?.let { File(it, "engine-settings.txt").writeText(out.toString()) }
    }

    /** Útočná karta = aspoň jeden efekt ničí hrad / hradby; obranná = staví hrad nebo hradby. */
    private fun isDamageCard(c: Card) = c.effects.any { it is CardEffect.AttackPlayer || it is CardEffect.AttackCastle ||
        it is CardEffect.AttackWall || it is CardEffect.StealCastle || it is CardEffect.AttackPerDiscard ||
        it is CardEffect.XScaledAttackPlayer || it is CardEffect.XScaledAttackCastle || it is CardEffect.MomentumAttack }
    private fun isBuildCard(c: Card) = c.effects.any { (it is CardEffect.BuildCastle && it.amount > 0) ||
        (it is CardEffect.BuildWall && it.amount > 0) || it is CardEffect.XScaledBuildCastle }

    /**
     * Složení supernáhodného balíčku: pro každou variantu odehraje [n] her plná AI proti plné
     * (délka, konce, comebacky) a [n] her plná AI proti AI s 30 % náhodných tahů (skill).
     *   ENGINE_SIM_DECKGEN="popis=C5,M15,A15,S15,w1;popis2=C5,M5,A20,S20,w0.4"
     *   (C/M/A/S = kvóta chaos/magie/útok/kámen, w = váha karet, které neútočí ani nestaví)
     *   ENGINE_SIM_SETUP="30/70/40" (hrad/cíl/strop hradeb), ENGINE_SIM_GAMES
     * Výsledek: app/build/engine-deckgen.txt
     */
    @Test
    fun superDeckVariants() {
        val spec = System.getenv("ENGINE_SIM_DECKGEN"); assumeTrue("Spouští se jen s ENGINE_SIM_DECKGEN", spec != null)
        val n = System.getenv("ENGINE_SIM_GAMES")?.toIntOrNull() ?: 4000
        val (castle, target, wallCap) = (System.getenv("ENGINE_SIM_SETUP") ?: "30/70/40").split('/').map { it.toInt() }
        fun <T> parallel(task: () -> T): List<T> {
            val threads = Runtime.getRuntime().availableProcessors()
            val pool = Executors.newFixedThreadPool(threads)
            try {
                return (0 until threads).map { t -> pool.submit<List<T>> {
                    List(n / threads + if (t < n % threads) 1 else 0) { task() } } }.flatMap { it.get() }
            } finally { pool.shutdown() }
        }
        val out = StringBuilder()
        out.appendLine("Složení supernáhodného balíčku, hrad $castle / cíl $target / strop hradeb $wallCap, $n her na měření (±${"%.1f".format(200 * Math.sqrt(0.25 / n))} pb)")
        for (v in spec!!.split(';').filter { it.isNotBlank() }) {
            val (label, params) = v.split('=', limit = 2)
            val quota = mutableMapOf<ResourceType, Int>(); var w = 1.0; var size = 50; var copies = 1; startHand = 4; maxHand = 7
            for (p in params.split(',').map { it.trim() }) when (p[0]) {
                'C' -> quota[ResourceType.CHAOS] = p.drop(1).toInt()
                'M' -> quota[ResourceType.MAGIC] = p.drop(1).toInt()
                'A' -> quota[ResourceType.ATTACK] = p.drop(1).toInt()
                'S' -> quota[ResourceType.STONES] = p.drop(1).toInt()
                'w' -> w = p.drop(1).toDouble()
                'N' -> size = p.drop(1).toInt()
                'K' -> copies = p.drop(1).toInt()
                'H' -> startHand = p.drop(1).toInt()
                'X' -> maxHand = p.drop(1).toInt()
            }
            // pořadí kvót jako ve hře: chaos první
            val q = linkedMapOf<ResourceType, Int>().apply {
                for (r in listOf(ResourceType.CHAOS, ResourceType.MAGIC, ResourceType.ATTACK, ResourceType.STONES)) quota[r]?.let { put(r, it) } }
            fun deck() = buildSuperRandomDeck(allCards, q, extraWeight = { c -> if (isDamageCard(c) || isBuildCard(c)) 1.0 else w }, total = size, copies = copies)
            // složení
            var dmg = 0; var bld = 0; var tot = 0
            repeat(300) { deck().forEach { (id, k) -> val c = byId.getValue(id); tot += k; if (isDamageCard(c)) dmg += k; if (isBuildCard(c)) bld += k } }
            // plná proti plné
            val games = parallel {
                val d = deck()
                val o = playGame(d, d, startCastle = castle, target = target, wallCap = wallCap)
                val c = o.track.castles.getOrNull(7)
                val behind = if (c == null || kotlin.math.abs(c[0] - c[1]) < 9) 0
                             else if ((c[0] < c[1] && isWinA(o.result)) || (c[0] > c[1] && isWinB(o.result))) 2 else 1
                Triple(o.result, o.rounds, behind)
            }
            weakP = 0.3
            val skill = parallel {
                val d = deck()
                val a = newSide(d, castle, wallCap); val b = newSide(d, castle, wallCap)
                weakSide.set(b)
                try { playStates(a, b, target).result.let { r -> if (isWinA(r)) 1.0 else if (isWinB(r)) 0.0 else 0.5 } }
                finally { weakSide.set(null) }
            }.sum()
            weakP = 0.0
            val ends = games.groupingBy { it.first.name.substringAfter('_') }.eachCount()
            val beh = games.count { it.third > 0 }
            out.appendLine()
            val uniq = List(100) { deck().size }.average()
            out.appendLine("$label  (ruka $startHand/$maxHand, různých karet ${"%.1f".format(uniq)}; útočných ${"%.1f".format(size.toDouble() * dmg / tot)}, stavebních ${"%.1f".format(size.toDouble() * bld / tot)} z $size)")
            out.appendLine("  průměr ${"%.1f".format(games.map { it.second }.average())} kol, do 15. kola ${"%.1f".format(100.0 * games.count { it.second <= 15 } / n)} %, do 20. ${"%.1f".format(100.0 * games.count { it.second <= 20 } / n)} %")
            out.appendLine("  " + listOf("CASTLE_DESTROYED" to "zboření", "CASTLE_BUILT" to "dostavění", "HP_WINS" to "vyšší hrad")
                .joinToString(", ") { (k, l) -> "$l ${"%.1f".format(100.0 * (ends[k] ?: 0) / n)} %" })
            out.appendLine("  po 8. kole prohrává o ≥ 9: ${"%.1f".format(100.0 * beh / n)} % her, z nich vyhraje ${"%.1f".format(100.0 * games.count { it.third == 2 } / beh.coerceAtLeast(1))} %")
            out.appendLine("  skill: plná AI proti 30 % náhodných tahů vyhrává ${"%.1f".format(100 * skill / n)} %")
        }
        println(out)
        File("build").takeIf { it.isDirectory }?.let { File(it, "engine-deckgen.txt").writeText(out.toString()) }
    }

    /**
     * Skill v náhodném módu: plná AI (A) proti oslabené AI (B), která s pravděpodobností p
     * zahraje náhodnou zahratelnou kartu. Čím víc vyhrává A, tím víc rozhoduje hra, ne náhoda.
     * Navíc ve hrách plná AI proti plné: jak často vyhraje strana, která po 8. kole prohrává
     * na hradu o ≥ 15, resp. o ≥ 30 % startovního hradu.
     *   ENGINE_SIM_SKILL="30/70/40;50/100/40", ENGINE_SIM_SKILL_P="0.15,0.3" (+ MODE, GAMES)
     * Výsledek: app/build/engine-skill.txt
     */
    @Test
    fun randomModeSkill() {
        val spec = System.getenv("ENGINE_SIM_SKILL"); assumeTrue("Spouští se jen s ENGINE_SIM_SKILL", spec != null)
        val n = System.getenv("ENGINE_SIM_GAMES")?.toIntOrNull() ?: 4000
        val mode = System.getenv("ENGINE_SIM_MODE") ?: "super"
        val ps = (System.getenv("ENGINE_SIM_SKILL_P") ?: "0.15,0.3").split(',').map { it.trim().toDouble() }
        // constructed = dva různé náhodné presety, mirror = stejný preset na obou stranách
        fun decks(): Pair<Map<String, Int>, Map<String, Int>> = when (mode) {
            "constructed" -> presetDecks.shuffled().take(2).let { it[0].second to it[1].second }
            "mirror"      -> presetDecks.random().second.let { it to it }
            "balanced"    -> buildBalancedDeck(allCards) to buildBalancedDeck(allCards)
            else          -> buildSuperRandomDeck(allCards).let { it to it }
        }
        fun <T> parallel(task: () -> T): List<T> {
            val threads = Runtime.getRuntime().availableProcessors()
            val pool = Executors.newFixedThreadPool(threads)
            try {
                return (0 until threads).map { t -> pool.submit<List<T>> {
                    List(n / threads + if (t < n % threads) 1 else 0) { task() } } }.flatMap { it.get() }
            } finally { pool.shutdown() }
        }
        val out = StringBuilder()
        out.appendLine("Skill v módu '$mode', $n her na řádek (±${"%.1f".format(100 * Math.sqrt(0.25 / n) * 2)} pb, 95 %)")
        for (cfg in spec!!.split(';').filter { it.isNotBlank() }) {
            val (castle, target, wallCap) = cfg.trim().split('/').map { it.toInt() }
            out.appendLine()
            out.appendLine("hrad $castle, cíl $target, strop hradeb $wallCap:")
            for (p in ps) {
                weakP = p
                val pts = parallel {
                    val (da, db) = decks()
                    val a = newSide(da, castle, wallCap); val b = newSide(db, castle, wallCap)
                    weakSide.set(b)
                    try { playStates(a, b, target).result.let { r -> if (isWinA(r)) 1.0 else if (isWinB(r)) 0.0 else 0.5 } }
                    finally { weakSide.set(null) }
                }.sum()
                out.appendLine(String.format("  plná AI proti AI s %2.0f %% náhodných tahů: výhry plné AI %5.1f %%", p * 100, 100 * pts / n))
            }
            weakP = 0.0
            // Comeback ve hrách plná AI proti plné
            val rows = parallel {
                val (da, db) = decks()
                val o = playGame(da, db, startCastle = castle, target = target, wallCap = wallCap)
                val c = o.track.castles.getOrNull(7)
                if (c == null) null else {
                    val diff = c[0] - c[1]   // > 0 = A vede
                    val winA = isWinA(o.result); val winB = isWinB(o.result)
                    intArrayOf(kotlin.math.abs(diff), if ((diff < 0 && winA) || (diff > 0 && winB)) 1 else 0)
                }
            }.filterNotNull()
            for ((label, thr) in listOf("≥ 15" to 15, "≥ 30 % startu (${castle * 3 / 10})" to castle * 3 / 10)) {
                val sel = rows.filter { it[0] >= thr }
                out.appendLine(String.format("  po 8. kole prohrává o %-18s %5.1f %% her, z nich vyhraje %5.1f %%",
                    label, 100.0 * sel.size / n, if (sel.isEmpty()) 0.0 else 100.0 * sel.count { it[1] == 1 } / sel.size))
            }
        }
        println(out)
        File("build").takeIf { it.isDirectory }?.let { File(it, "engine-skill.txt").writeText(out.toString()) }
    }

    /**
     * Párové měření v náhodném módu: v každé hře se vygeneruje balíček módu a [copies]
     * náhodných karet se nahradí – hráč A dostane [xId], hráč B [yId], jinak stejný balíček
     * (super = sdílený, balanced = každý vlastní). Vrátí výhry A v %. Paralelně.
     */
    private fun pairedWinPct(xId: String, yId: String, n: Int, mode: String, copies: Int,
                             ends: MutableMap<String, Int>? = null): Double {
        fun replace(deck: Map<String, Int>, slots: List<String>, with: String): Map<String, Int> {
            val d = deck.toMutableMap()
            for (id in slots) { val k = d.getValue(id); if (k == 1) d.remove(id) else d[id] = k - 1 }
            d[with] = (d[with] ?: 0) + copies
            return d
        }
        val threads = Runtime.getRuntime().availableProcessors()
        val pool = Executors.newFixedThreadPool(threads)
        val pts = try {
            (0 until threads).map { t ->
                pool.submit<Double> {
                    var p = 0.0
                    repeat(n / threads + if (t < n % threads) 1 else 0) {
                        val baseA = if (mode == "balanced") buildBalancedDeck(allCards) else buildSuperRandomDeck(allCards)
                        val baseB = if (mode == "balanced") buildBalancedDeck(allCards) else baseA
                        // Nahrazuje se náhodná instance karty (vážená počtem kopií)
                        fun slots(d: Map<String, Int>) = d.flatMap { (id, k) -> List(k) { id } }.shuffled().take(copies)
                        val o = playGame(replace(baseA, slots(baseA), xId), replace(baseB, slots(baseB), yId), startCastle = 30, target = 70, wallCap = MAX_WALL)
                        p += if (isWinA(o.result)) 1.0 else if (isWinB(o.result)) 0.0 else 0.5
                        ends?.merge(endKind(o.result), 1, Int::plus)
                    }
                    p
                }
            }.sumOf { it.get() }
        } finally { pool.shutdown() }
        return 100 * pts / n
    }

    /**
     * Žebříček všech karet v náhodném módu: každá karta (2 kopie) proti prázdné kartě,
     * párově jako [randomModeCards]. Průměrná karta (Shapeshifter) vychází kolem +8.
     *   ENGINE_SIM_RANK=1, ENGINE_SIM_MODE=super|balanced, ENGINE_SIM_GAMES (výchozí 4000 na kartu)
     * Výsledek: app/build/engine-rank-<mode>.txt (seřazeno) a .csv
     */
    @Test
    fun randomModeRanking() {
        assumeTrue("Spouští se jen s ENGINE_SIM_RANK=1", System.getenv("ENGINE_SIM_RANK") != null)
        val n    = System.getenv("ENGINE_SIM_GAMES")?.toIntOrNull() ?: 4000
        val mode = System.getenv("ENGINE_SIM_MODE") ?: "super"
        val cards = allCards.filter { !it.isPlaceholder && !it.id.startsWith("T") }
        val ci = 2 * 100 * Math.sqrt(0.25 / n)
        val t0 = System.currentTimeMillis()
        val rows = cards.mapIndexed { i, c ->
            val v = pairedWinPct(c.id, "BLANK", n, mode, 2) - 50
            if (i % 10 == 9) println("hotovo ${i + 1}/${cards.size} (${(System.currentTimeMillis() - t0) / 1000} s)")
            c to v
        }.sortedByDescending { it.second }
        val out = StringBuilder()
        out.appendLine("Herní engine – žebříček karet v módu '$mode': 2 kopie karty proti 2 prázdným, $n her na kartu, " +
                       "±${"%.1f".format(ci)} (95 %). ${(System.currentTimeMillis() - t0) / 1000} s.")
        rows.forEachIndexed { i, (c, v) ->
            out.appendLine(String.format("%3d. %-4s %-24s %-6s %2d %-9s %+6.1f", i + 1, c.id, c.name,
                c.costType.name.take(6), c.cost, c.rarity.name, v))
        }
        println(out)
        File("build").takeIf { it.isDirectory }?.let { dir ->
            File(dir, "engine-rank-$mode.txt").writeText(out.toString())
            File(dir, "engine-rank-$mode.csv").writeText("id;name;costType;cost;rarity;value\n" +
                rows.joinToString("\n") { (c, v) -> "${c.id};${c.name};${c.costType};${c.cost};${c.rarity};${"%.2f".format(v)}" })
        }
    }

    /** Krátké kódy efektů pro ENGINE_SIM_COSTS (stejné zkratky jako v deckbuilder.html). */
    private fun fxFromCode(code: String): CardEffect {
        // Karty do balíčku: DECK.<id>.<počet> (vlastní), OPP.<id>.<počet> (soupeřův)
        if (code.startsWith("DECK.") || code.startsWith("OPP.")) {
            val (kind, id, n) = code.split('.')
            require(id in byId) { "Karta $id neexistuje" }
            return if (kind == "DECK") CardEffect.AddCardsToDeck(id, n.toInt())
                   else CardEffect.AddToOpponentDeck(id, n.toInt())
        }
        // Libovolná aura: AU.<druh>.<kola>.<síla>[.O] (O = kletba na soupeře), např. AU.LEECH.3.4.O
        if (code.startsWith("AU.")) {
            val p = code.split('.')
            return CardEffect.AddAura(p[1], p[2].toInt(), p[3].toInt(), onOpponent = p.getOrNull(4) == "O")
        }
        // RCU = sešle náhodnou kletbu, RCC.<n> = zamíchá n karet s kletbou do balíčku
        // Rozhodnutí o auře: CASTC = vyber kletbu, CASTA = vyber auru
        if (code.startsWith("CAST")) return CardEffect.DecisionCastAura(curse = code == "CASTC")
        if (code == "RCU") return CardEffect.RandomCurse
        if (code.startsWith("RCC.")) return CardEffect.RandomCurseCards(code.substringAfter('.').toInt())
        val t = code.takeWhile { it.isLetter() }
        val a = code.drop(t.length).toInt()
        return when (t) {
            "AP" -> CardEffect.AttackPlayer(a)
            "AC" -> CardEffect.AttackCastle(a)
            "AW" -> CardEffect.AttackWall(a)
            "SC" -> CardEffect.StealCastle(a)
            "BC" -> CardEffect.BuildCastle(a)
            "BW" -> CardEffect.BuildWall(a)
            // +N suroviny: ARM magie, ARA útok, ARS kámen, ARC chaos
            "ARM" -> CardEffect.AddResource(ResourceType.MAGIC, a)
            "ARA" -> CardEffect.AddResource(ResourceType.ATTACK, a)
            "ARS" -> CardEffect.AddResource(ResourceType.STONES, a)
            "ARC" -> CardEffect.AddResource(ResourceType.CHAOS, a)
            // +N suroviny až na začátku příštího tahu: ADM magie, ADA útok, ADS kámen, ADC chaos
            "ADM" -> CardEffect.AddResourceDelayed(ResourceType.MAGIC, a)
            "ADA" -> CardEffect.AddResourceDelayed(ResourceType.ATTACK, a)
            "ADS" -> CardEffect.AddResourceDelayed(ResourceType.STONES, a)
            "ADC" -> CardEffect.AddResourceDelayed(ResourceType.CHAOS, a)
            // Kletba (a) na soupeřův důl: BMM magie, BMA útok, BMS kámen (druhy kleteb Sabotáže, Zákeřnosti, Ničení kamenolomu)
            "BMM" -> CardEffect.AddAura(AURA_SABOTAGE, a, 0, onOpponent = true)
            "BMA" -> CardEffect.AddAura(AURA_TREACHERY, a, 0, onOpponent = true)
            "BMS" -> CardEffect.AddAura(AURA_QUARRY_WRECK, a, 0, onOpponent = true)
            "DC"  -> CardEffect.DrawCard(a)                       // lízni a karet
            "WS"  -> CardEffect.WallStrike                        // WS0: útok za vlastní hradby
            "APD" -> CardEffect.AttackPerDiscard(a)               // útok a × odhazovací balíček
            "WRD" -> CardEffect.Ward(a)                           // Neprůrazná magie na a kol
            "DCV" -> CardEffect.DecisionConvertResource           // DCV0: Kámen mudrců
            "RPS" -> CardEffect.ResourcePerWall(ResourceType.STONES, a)   // kámen +1 za každých a hradeb
            "SCA" -> CardEffect.StealCastle(a)
            // Aury: MAS Cech (hradby a/kolo, 3 kola), CMP Polní tábor (útok a/kolo, 2 kola), BMN Krvavý měsíc (+a k útokům, 2), PLG Mor (hrad −a/kolo soupeři, 3)
            "MAS" -> CardEffect.AddAura(AURA_MASONS, 3, a)
            "CMP" -> CardEffect.AddAura(AURA_CAMP, 2, a)
            "BMN" -> CardEffect.AddAura(AURA_BLOOD_MOON, 2, a)
            "PLG" -> CardEffect.AddAura(AURA_PLAGUE, 3, a, onOpponent = true)
            // BNF Strážní oheň (hrad a/kolo, 2), FRG Kovárna (útok a/kolo, 3), OBS Observatoř (líz a/kolo, 3),
            // SNK Propadlina (soupeřovy hradby −a/kolo, 3), CRP Ochromení (soupeřovy útoky −a, 2)
            "BNF" -> CardEffect.AddAura(AURA_BONFIRE, 2, a)
            "FRG" -> CardEffect.AddAura(AURA_FORGE, 3, a)
            "OBS" -> CardEffect.AddAura(AURA_OBSERVATORY, 3, a)
            "SNK" -> CardEffect.AddAura(AURA_SINKHOLE, 3, a, onOpponent = true)
            "CRP" -> CardEffect.AddAura(AURA_CRIPPLE, 2, a, onOpponent = true)
            else -> error("Neznámý kód efektu '$code' (AP, AC, AW, SC, BC, BW, ARM/ARA/ARS/ARC, ADM/ADA/ADS/ADC, BMM/BMA/BMS/BMC, DC, WS, APD, WRD, DCV, RPS)")
        }
    }

    @Test
    fun costVariants() {
        val spec = System.getenv("ENGINE_SIM_COSTS")
        assumeTrue("Spouští se jen s ENGINE_SIM_COSTS", spec != null)
        val n = System.getenv("ENGINE_SIM_GAMES")?.toIntOrNull() ?: 2000
        // Výměny "A>B" (všechny kopie A v presetech nahradí B) – odděleně od změn karet
        fun swapsOf(v: String) = v.split(',').map { it.trim() }.filter { '>' in it }
            .map { it.split('>').let { (from, to) -> from.trim() to to.trim() } }
        val variants = spec!!.split(';').filter { it.isNotBlank() }.map { v ->
            v.trim() to v.split(',').map { it.trim() }.filter { '>' !in it }.map { it.split('=', limit = 2) }.map { (id, value) ->
                // Části oddělené ':' v libovolném pořadí: číslo = cena, combo/nocombo,
                // "fx" jen jako značka, ostatní = efekty spojené '+'.
                var card = byId.getValue(id)
                for (part in value.split(':').map { it.trim() }.filter { it.isNotEmpty() && it != "fx" }) {
                    card = when {
                        part.toIntOrNull() != null -> card.copy(cost = part.toInt())
                        part == "combo"            -> card.copy(isCombo = true)
                        part == "nocombo"          -> card.copy(isCombo = false)
                        else                       -> card.copy(effects = part.split('+').map(::fxFromCode))
                    }
                }
                card
            }
        }
        val tracked = (variants.first().second.map { it.id } + swapsOf(variants.first().first).map { it.second }).distinct()
        val decks = presetDecks.map { it.first }
        // ENGINE_SIM_TRACK (např. krok rituálu, který v žádném balíčku není) → sleduj jen balíček navíc
        val users = if (System.getenv("ENGINE_SIM_TRACK") != null) presetDecks.drop(PRESET_DECKS.size).map { it.first }
        else presetDecks.filter { d ->
            tracked.any { (d.second[it] ?: 0) > 0 } ||
                swapsOf(variants.first().first).any { (from, _) -> (d.second[from] ?: 0) > 0 }
        }.map { it.first }
        val t0 = System.currentTimeMillis()
        val rows = mutableListOf<String>()
        val trackRows = mutableListOf<String>()
        var base: Map<String, Double>? = null
        for ((name, cards) in listOf("výchozí" to emptyList<Card>()) + variants) {
            overrides = cards.associateBy { it.id }
            val swaps = swapsOf(name)
            deckEdit = { counts ->
                swaps.fold(counts) { c, (from, to) ->
                    val n = c[from] ?: 0
                    if (n == 0) c else (c - from) + (to to (c[to] ?: 0) + n)
                }
            }
            trackId = System.getenv("ENGINE_SIM_TRACK") ?: tracked.singleOrNull()
            val r = roundRobinAvg(n)
            val b = base ?: r.also { base = it }
            rows += String.format("%-22s", name) + decks.joinToString("") { dk ->
                val v = r.getValue(dk)
                if (r === b) String.format("%16.1f", v) else String.format("%9.1f (%+5.1f)", v, v - b.getValue(dk))
            }
            if (trackId != null) trackRows += String.format("%-22s", name) + users.joinToString("") { dk ->
                val t = lastTrack.getValue(dk)
                String.format("   %-14s zahráno %5.1f %% her, v kole %4.1f", dk.take(14),
                    100.0 * t.played / t.games, t.roundSum.toDouble() / t.played.coerceAtLeast(1))
            }
            println("hotovo: $name (${(System.currentTimeMillis() - t0) / 1000} s)")
        }
        overrides = emptyMap(); trackId = null; deckEdit = { it }
        val out = StringBuilder()
        out.appendLine("Herní engine – varianty cen, $n her na dvojici (${(System.currentTimeMillis() - t0) / 1000} s)")
        out.appendLine("Průměrná úspěšnost v %, v závorce rozdíl proti výchozímu stavu:")
        out.appendLine(String.format("%-22s", "") + decks.joinToString("") { String.format("%16s", it.take(14)) })
        rows.forEach(out::appendLine)
        if (trackRows.isNotEmpty()) {
            out.appendLine()
            out.appendLine("Jak často balíčky kartu ${System.getenv("ENGINE_SIM_TRACK") ?: tracked.single()} zahrají:")
            trackRows.forEach(out::appendLine)
        }
        println(out)
        File("build").takeIf { it.isDirectory }?.let { File(it, "engine-costs.txt").writeText(out.toString()) }
    }

    /**
     * Tempo hry: jak rychle a jak „najednou" se hry rozhodují. Round robin presetů s aktuálními
     * pravidly (ENGINE_SIM_WIN / MAXWALL / START / STARTWALL). Spuštění: ENGINE_SIM_PACING=1.
     *  - délka: kola, podíl her do 12. kola
     *  - přejetí: kolik vítězi chybělo k výhře 2 kola před koncem (min(cíl − jeho hrad, hrad soupeře));
     *    velká hodnota = rozhodl jeden nápor
     *  - obraty: hry, kde po 8. kole jeden vede o ≥ 15 (rozdíl vzdáleností k výhře) – jak často vyhraje druhý
     */
    @Test
    fun pacing() {
        assumeTrue("Spouští se jen s ENGINE_SIM_PACING=1", System.getenv("ENGINE_SIM_PACING") != null)
        val n = System.getenv("ENGINE_SIM_GAMES")?.toIntOrNull() ?: 1000
        val presets = presetDecks
        val pairs = presets.indices.flatMap { i -> (i + 1 until presets.size).map { j -> i to j } }
        class Acc {
            val rounds = mutableListOf<Int>()
            var decided = 0; var burstSum = 0.0; var burst25 = 0; var burstN = 0
            var lead = 0; var comeback = 0
            var destroy = 0; var build = 0; var hp = 0
            // Stavy (hráč na konci kola od 15. kola): kolik z nich přežije útok za 100 (hrad + hradby > 100)
            var late = 0; var survive100 = 0; var survive60 = 0
            val deckPts = DoubleArray(presets.size)
        }
        fun dist(own: Int, other: Int) = minOf(winTarget - own, other).coerceAtLeast(0)
        val pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors())
        val t0 = System.currentTimeMillis()
        val parts = try {
            pairs.map { (i, j) ->
                pool.submit<Acc> {
                    val acc = Acc()
                    repeat(n) {
                        val o = playGame(presets[i].second, presets[j].second)
                        val aWon = isWinA(o.result); val bWon = isWinB(o.result)
                        acc.deckPts[i] += if (aWon) 1.0 else if (bWon) 0.0 else 0.5
                        acc.deckPts[j] += if (bWon) 1.0 else if (aWon) 0.0 else 0.5
                        val h = o.track.castles
                        for (k in 14 until h.size) for (side in 0..1) {
                            val hp = h[k][side] + h[k][2 + side]
                            acc.late++
                            if (hp > 100) acc.survive100++
                            if (hp > 60) acc.survive60++
                        }
                        acc.rounds += h.size + 1
                        when (o.result) {
                            GameResult.AI_CASTLE_DESTROYED, GameResult.PLAYER_CASTLE_DESTROYED -> acc.destroy++
                            GameResult.PLAYER_CASTLE_BUILT, GameResult.AI_CASTLE_BUILT         -> acc.build++
                            else -> if (aWon || bWon) acc.hp++
                        }
                        val decisive = o.result in setOf(GameResult.AI_CASTLE_DESTROYED, GameResult.PLAYER_CASTLE_DESTROYED,
                                                         GameResult.PLAYER_CASTLE_BUILT, GameResult.AI_CASTLE_BUILT)
                        if (decisive) {
                            acc.decided++
                            // 2 kola před koncem: poslední záznam je konec předposledního dokončeného kola
                            val k = h.size - 2
                            val (cw, cl) = when {
                                k < 0 -> 35 to 35  // hra skončila do 2. kola – vzdálenost ze startu
                                aWon  -> h[k][0] to h[k][1]
                                else  -> h[k][1] to h[k][0]
                            }
                            val d = if (k < 0) dist(startCastleConstructed, startCastleConstructed) else dist(cw, cl)
                            acc.burstSum += d; acc.burstN++
                            if (d >= 25) acc.burst25++
                        }
                        if (h.size >= 8 && (aWon || bWon)) {
                            val (ca, cb) = h[7][0] to h[7][1]
                            val da = dist(ca, cb); val db = dist(cb, ca)
                            if (kotlin.math.abs(da - db) >= 15) {
                                acc.lead++
                                val aLeads = da < db
                                if ((aLeads && bWon) || (!aLeads && aWon)) acc.comeback++
                            }
                        }
                    }
                    acc
                }
            }.map { it.get() }
        } finally { pool.shutdown() }
        val all = Acc()
        for (a in parts) {
            all.rounds += a.rounds; all.decided += a.decided; all.burstSum += a.burstSum; all.burst25 += a.burst25
            all.burstN += a.burstN; all.lead += a.lead; all.comeback += a.comeback
            all.destroy += a.destroy; all.build += a.build; all.hp += a.hp
            all.late += a.late; all.survive100 += a.survive100; all.survive60 += a.survive60
            for (k in presets.indices) all.deckPts[k] += a.deckPts[k]
        }
        val r = all.rounds.sorted()
        val games = r.size
        val winRates = presets.indices.map { 100 * all.deckPts[it] / (n * (presets.size - 1)) }
        val mean = winRates.average()
        val sd = Math.sqrt(winRates.sumOf { (it - mean) * (it - mean) } / winRates.size)
        val wins = (all.destroy + all.build + all.hp).coerceAtLeast(1)
        val out = StringBuilder()
        out.appendLine("Tempo hry – cíl $winTarget, strop hradeb $maxWall, start hradu $startCastleConstructed, " +
                       "hradby $startWall; $n her na dvojici, ${(System.currentTimeMillis() - t0) / 1000} s")
        out.appendLine(String.format("  délka: průměr %.1f kola, medián %d, 10 %% her do %d. kola, do 12. kola %.1f %% her",
            r.average(), r[games / 2], r[games / 10], 100.0 * r.count { it <= 12 } / games))
        out.appendLine(longGames(r))
        out.appendLine(String.format("  přejetí: vítězi 2 kola před koncem chybělo v průměru %.1f, ≥ 25 v %.1f %% rozhodnutých her",
            all.burstSum / all.burstN.coerceAtLeast(1), 100.0 * all.burst25 / all.burstN.coerceAtLeast(1)))
        out.appendLine(String.format("  obraty: po 8. kole vede jeden o ≥ 15 v %.1f %% her, z nich vyhraje ten druhý %.1f %%",
            100.0 * all.lead / games, 100.0 * all.comeback / all.lead.coerceAtLeast(1)))
        out.appendLine(String.format("  od 15. kola: hrad + hradby > 100 v %.1f %% stavů hráče, > 60 v %.1f %% (%d stavů)",
            100.0 * all.survive100 / all.late.coerceAtLeast(1), 100.0 * all.survive60 / all.late.coerceAtLeast(1), all.late))
        out.appendLine(String.format("  výhry: boření %.1f %%, stavba %.1f %%, výška hradu %.1f %%",
            100.0 * all.destroy / wins, 100.0 * all.build / wins, 100.0 * all.hp / wins))
        out.appendLine(String.format("  balance: rozptyl úspěšnosti presetů SD %.1f (min %.1f, max %.1f)",
            sd, winRates.min(), winRates.max()))
        out.appendLine("  presety: " + presets.indices.joinToString(", ") {
            "${presets[it].first.substringAfter(' ')} ${"%.1f".format(winRates[it])}" })
        println(out)
        File("build").takeIf { it.isDirectory }?.let { File(it, "engine-pacing.txt").writeText(out.toString()) }
    }

    /**
     * Hledání balíčku horolezením: start = preset, jehož název obsahuje ENGINE_SIM_SEARCH,
     * krok = výměna jedné kopie karty za jinou, kritérium = průměr výher proti všem presetům.
     * Krok se přijme, jen když vyjde lépe i v opakovaném měření (šum simulace).
     *
     * Balíček zůstává „stavitelský": žádné karty za útok ani s útočným efektem a aspoň
     * ENGINE_SIM_SEARCH_STONES (výchozí 15) karet za kámen.
     * Volitelně ENGINE_SIM_SEARCH_SECONDS (výchozí 300), ENGINE_SIM_GAMES (her na soupeře, výchozí 300).
     *
     * Úprava existující šablony (bez stavitelského omezení): ENGINE_SIM_SEARCH_TYPES="ATTACK,MAGIC" = suroviny nových karet,
     * ENGINE_SIM_SEARCH_MAXDIFF=5 = nejvýš tolik vyměněných kopií proti startu, ENGINE_SIM_SEARCH_KEEP="id,id" = karty, které zůstanou,
     * ENGINE_SIM_SEARCH_FROM="id:n,id:n" = vlastní start (nový balíček), ENGINE_SIM_SEARCH_OUT = přípona výstupu.
     * Výsledek: stdout testu + app/build/engine-search<přípona>.txt
     */
    @Test
    fun deckSearch() {
        val seedName = System.getenv("ENGINE_SIM_SEARCH")
        assumeTrue("Spouští se jen s ENGINE_SIM_SEARCH", seedName != null)
        val seconds   = System.getenv("ENGINE_SIM_SEARCH_SECONDS")?.toIntOrNull() ?: 300
        val n         = System.getenv("ENGINE_SIM_GAMES")?.toIntOrNull() ?: 300
        val minStones = System.getenv("ENGINE_SIM_SEARCH_STONES")?.toIntOrNull() ?: 15
        val opponents = PRESET_DECKS
        val seed = System.getenv("ENGINE_SIM_SEARCH_FROM")?.split(',')?.associate { it.trim().split(':').let { (id, k) -> id to k.toInt() } }
            ?: PRESET_DECKS.first { it.first.contains(seedName!!) }.second
        val types   = System.getenv("ENGINE_SIM_SEARCH_TYPES")?.split(',')?.map { ResourceType.valueOf(it.trim()) }?.toSet()
        val maxDiff = System.getenv("ENGINE_SIM_SEARCH_MAXDIFF")?.toIntOrNull() ?: Int.MAX_VALUE
        val keep    = System.getenv("ENGINE_SIM_SEARCH_KEEP")?.split(',')?.map { it.trim() }?.toSet() ?: emptySet()

        fun attacks(fx: CardEffect): Boolean = when (fx) {
            is CardEffect.AttackPlayer, is CardEffect.AttackCastle, is CardEffect.AttackWall,
            is CardEffect.MomentumAttack, is CardEffect.XScaledAttackPlayer,
            is CardEffect.XScaledAttackCastle -> true
            is CardEffect.ConditionalEffect   -> attacks(fx.effect)
            else -> false
        }
        val candidates = allCards.filter { c ->
            !c.isPlaceholder && c.effects.none { it is CardEffect.TrapOnDraw } &&
                if (types != null) c.costType in types else c.costType != ResourceType.ATTACK && c.effects.none { attacks(it) }
        }
        fun stones(d: Map<String, Int>) =
            d.entries.sumOf { (id, k) -> if (byId.getValue(id).costType == ResourceType.STONES) k else 0 }

        val pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors())
        fun eval(deck: Map<String, Int>, games: Int): Double =
            opponents.map { (_, opp) ->
                pool.submit<Double> {
                    var pts = 0.0
                    repeat(games) {
                        val o = playGame(deck, opp)
                        pts += if (isWinA(o.result)) 1.0 else if (isWinB(o.result)) 0.0 else 0.5
                    }
                    100 * pts / games
                }
            }.map { it.get() }.average()

        val out = StringBuilder()
        try {
            var cur = seed
            var curScore = eval(cur, n * 2)
            out.appendLine("Hledání balíčku ze „$seedName“: $seconds s, $n her na soupeře, ≥ $minStones karet za kámen, " +
                           "${candidates.size} kandidátů; start ${"%.1f".format(curScore)} %")
            val deadline = System.currentTimeMillis() + seconds * 1000L
            var steps = 0
            var accepted = 0
            while (System.currentTimeMillis() < deadline) {
                val outId = cur.keys.filter { it !in keep }.random()
                val inCard = candidates.filter { it.id != outId && (cur[it.id] ?: 0) < it.rarity.maxCopies }.random()
                val next = cur.toMutableMap()
                if (next.getValue(outId) == 1) next.remove(outId) else next[outId] = next.getValue(outId) - 1
                next[inCard.id] = (next[inCard.id] ?: 0) + 1
                if (types == null && stones(next) < minStones) continue
                if (next.entries.sumOf { (id, k) -> (k - (seed[id] ?: 0)).coerceAtLeast(0) } > maxDiff) continue
                steps++
                if (eval(next, n) <= curScore + 1.0) continue
                // Kandidát vypadá lépe → změř oba znovu, ať nepřijmeme šum
                val nextScore = eval(next, n * 2)
                val curAgain  = eval(cur, n * 2)
                if (nextScore > curAgain + 0.5) {
                    out.appendLine(String.format("  %4d  %-22s → %-22s %5.1f → %5.1f %%", steps,
                        byId.getValue(outId).name, inCard.name, curAgain, nextScore))
                    cur = next; curScore = nextScore; accepted++
                } else curScore = (curScore + curAgain) / 2
            }
            val fin = System.getenv("ENGINE_SIM_SEARCH_FINAL")?.toIntOrNull() ?: 2000
            val finalScore = eval(cur, fin)
            val seedScore  = eval(seed, fin)
            out.appendLine()
            out.appendLine(String.format("Kroků %d, přijato %d. Výsledek %.1f %% (start %.1f %%), $fin her na soupeře.",
                steps, accepted, finalScore, seedScore))
            out.appendLine("Proti jednotlivým presetům (nový / start):")
            for ((name, opp) in opponents) {
                fun vs(d: Map<String, Int>) = pool.submit<Double> {
                    var pts = 0.0
                    repeat(fin) { val o = playGame(d, opp); pts += if (isWinA(o.result)) 1.0 else if (isWinB(o.result)) 0.0 else 0.5 }
                    100 * pts / fin
                }
                val a = vs(cur); val b = vs(seed)
                out.appendLine(String.format("  %-16s %5.1f %%  / %5.1f %%", name, a.get(), b.get()))
            }
            out.appendLine()
            val sorted = cur.entries.sortedWith(compareBy({ byId.getValue(it.key).costType.ordinal }, { byId.getValue(it.key).cost }))
            for ((id, k) in sorted) {
                val c = byId.getValue(id)
                out.appendLine(String.format("  %-4s ×%d  %-6s %2d  %s", id, k, c.costType, c.cost, c.name))
            }
            out.appendLine()
            out.appendLine(sorted.joinToString(",") { "${it.key}:${it.value}" })
        } finally { pool.shutdown() }
        println(out)
        File("build").takeIf { it.isDirectory }?.let { File(it, "engine-search${System.getenv("ENGINE_SIM_SEARCH_OUT") ?: ""}.txt").writeText(out.toString()) }
    }

    @Test
    fun roundRobinOfPresets() {
        assumeTrue("Simulace se spouští jen s ENGINE_SIM=1", System.getenv("ENGINE_SIM") != null)
        val n = System.getenv("ENGINE_SIM_GAMES")?.toIntOrNull() ?: 400
        val presets = presetDecks
        cloneStats.clear()
        harmfulDiscards.clear(); allDiscards.set(0)
        val stats = presets.associate { it.first to DeckStats() }
        val pair = Array(presets.size) { DoubleArray(presets.size) }
        val t0 = System.currentTimeMillis()
        for (i in presets.indices) for (j in i + 1 until presets.size) {
            var pts = 0.0
            repeat(n) {
                val o = playGame(presets[i].second, presets[j].second)
                record(stats.getValue(presets[i].first), o, asA = true)
                record(stats.getValue(presets[j].first), o, asA = false)
                pts += if (isWinA(o.result)) 1.0 else if (isWinB(o.result)) 0.0 else 0.5
            }
            pair[i][j] = 100 * pts / n
            pair[j][i] = 100 - pair[i][j]
        }
        val ms = System.currentTimeMillis() - t0

        val out = StringBuilder()
        out.appendLine("Herní engine, round robin ${presets.size} presetů, $n her na dvojici (${ms / 1000} s), " +
                       "cíl $winTarget, strop hradeb $maxWall, start hradu $startCastleConstructed")
        out.appendLine()
        out.appendLine(String.format("%-16s %6s  %8s %8s %6s  %6s  %7s %7s", "balíček", "výhry", "boření", "stavba", "hrad", "kola", "≤10. k.", "≤12. k."))
        for ((name, _) in presets.sortedByDescending { stats.getValue(it.first).points }) {
            val s = stats.getValue(name)
            val w = s.wins.coerceAtLeast(1)
            out.appendLine(String.format("%-16s %5.1f %%  %7.1f%% %7.1f%% %5.1f%%  %6.1f  %6.1f%% %6.1f%%",
                name, 100 * s.points / s.games, 100.0 * s.winDestroy / w, 100.0 * s.winBuild / w,
                100.0 * s.winHp / w, s.roundsOfWins.toDouble() / w,
                100.0 * s.winsBy10 / s.games, 100.0 * s.winsBy12 / s.games))
        }
        out.appendLine()
        out.appendLine("Dvojice (řádek proti sloupci, % výher řádku):")
        out.appendLine(String.format("%-16s", "") + presets.indices.joinToString("") { String.format("%6d", it + 1) })
        for (i in presets.indices) {
            out.appendLine(String.format("%2d %-13s", i + 1, presets[i].first.take(13)) +
                presets.indices.joinToString("") { j -> if (i == j) "     -" else String.format("%6.1f", pair[i][j]) })
        }
        out.appendLine()
        out.appendLine("Karta, která hru dokončila (podíl z výher balíčku):")
        for ((name, _) in presets) {
            val s = stats.getValue(name)
            val top = s.finishers.entries.sortedByDescending { it.value }.take(6)
                .joinToString(", ") { "${it.key} ${"%.0f".format(100.0 * it.value / s.wins.coerceAtLeast(1))} %" }
            out.appendLine("  $name: $top")
        }
        if (cloneStats.isNotEmpty()) {
            val total = cloneStats.values.sumOf { it[0] }
            out.appendLine()
            out.appendLine("Chaotická replikace – co AI zkopírovala ($total× celkem; podíl, průměrné kolo):")
            cloneStats.entries.sortedByDescending { it.value[0] }.take(40).forEach { (name, v) ->
                out.appendLine(String.format("  %-24s %5.1f %%  kolo %4.1f", name, 100.0 * v[0] / total, v[1].toDouble() / v[0]))
            }
        }
        if (harmfulDiscards.isNotEmpty()) {
            out.appendLine()
            out.appendLine("Zahození, která AI stála hrad nebo hradby (${harmfulDiscards.values.sum()} z ${allDiscards.get()} zahození):")
            harmfulDiscards.entries.sortedByDescending { it.value }.take(25).forEach { out.appendLine("  ${it.value}×  ${it.key}") }
        }
        println(out)
        File("build").takeIf { it.isDirectory }?.let { File(it, "engine-sim.txt").writeText(out.toString()) }
    }

    // ── Kampaň: obtížnost soupeřů ─────────────────────────────────────────────
    /** Hráč proti soupeři kampaně – stejné sestavení jako GameViewModel.createCampaignState (bez pasivních schopností). */
    private fun campaignGame(deck: Map<String, Int>, o: CampaignOpponent,
                             onPlay: ((Int, Card, Boolean) -> Unit)? = null): Outcome {
        fun cards(m: Map<String, Int>) = m.flatMap { (id, n) -> List(n) { byId.getValue(id) } }.withUniqueIds().shuffled()
        val h = o.playerHandicap
        val player = PlayerState(castleHP = (30 + h.extraCastle).coerceAtLeast(5), wallHP = (15 + h.extraWall).coerceAtLeast(0)).also {
            it.resources[ResourceType.MAGIC]  = h.extraMagic.coerceAtLeast(0)
            it.resources[ResourceType.ATTACK] = h.extraAttack.coerceAtLeast(0)
            it.resources[ResourceType.STONES] = h.extraStones.coerceAtLeast(0)
            for ((t, d) in h.extraMines) it.mines[t] = ((it.mines[t] ?: 0) + d).coerceAtLeast(0)
            it.deck.addAll(cards(deck)); it.drawCards(o.playerStartHandSize.coerceIn(1, 7))
        }
        val ai = PlayerState(castleHP = o.aiCastle, wallHP = o.aiWall, maxWall = o.aiMaxWall).also {
            for ((t, d) in o.aiExtraMines) it.mines[t] = ((it.mines[t] ?: 0) + d).coerceAtLeast(0)
            it.resources[ResourceType.MAGIC] = o.aiStartMagic
            it.resources[ResourceType.ATTACK] = o.aiStartAttack
            it.resources[ResourceType.STONES] = o.aiStartStones
            it.nextPhase = o.phase2
            it.deck.addAll(cards(o.deckCardCounts)); it.drawCards(o.aiStartHandSize.coerceIn(1, 10))
        }
        if (System.getenv("ENGINE_SIM_MISTR") != null) masterSide.set(player)
        return try { playStates(player, ai, o.winTarget, o.aiWinTarget, onPlay) } finally { masterSide.set(null) }
    }

    /**
     * Křivka obtížnosti kampaně: každý soupeř proti všem presetům (hráče hraje AI – člověk hraje líp,
     * čísla jsou pro POROVNÁNÍ soupeřů mezi sebou). Vypíše výhry hráče (průměr, 3 nejlepší šablony,
     * nejhorší), délku hry a jak hry končí.
     *   ENGINE_SIM_CAMPAIGN="loc_citadel" (začátek id lokace nebo soupeře, "all" = vše, víc přes čárku),
     *   ENGINE_SIM_GAMES (her na šablonu, výchozí 200), ENGINE_SIM_CARDS=1 = i využití karet soupeře,
     *   ENGINE_SIM_MISTR=1 = za hráče hraje Mistr (od 2026-12-30 výchozí způsob měření), soupeř má běžnou AI jako ve hře.
     * Výsledek: app/build/engine-campaign.txt
     */
    @Test
    fun campaignCurve() {
        val want = System.getenv("ENGINE_SIM_CAMPAIGN")
        assumeTrue("Spouští se jen s ENGINE_SIM_CAMPAIGN", want != null)
        val n = System.getenv("ENGINE_SIM_GAMES")?.toIntOrNull() ?: 200
        val keys = want!!.split(',').map { it.trim() }
        val showCards = System.getenv("ENGINE_SIM_CARDS") != null
        // ENGINE_SIM_STARTER=1 = hráč má jen startovní balíček (8 stejných dílů kvůli vláknům)
        val decks = if (System.getenv("ENGINE_SIM_STARTER") != null) List(8) { "x Začátečník" to STARTER_DECK } else presetDecks
        val out = StringBuilder()
        out.appendLine("Kampaň – výhry hráče (hraje ${if (System.getenv("ENGINE_SIM_MISTR") != null) "Mistr" else "běžná AI"}) proti soupeři, ${decks.size} šablon × $n her")
        out.appendLine(String.format("%-22s %6s %6s %6s %5s | %6s %6s | %6s %6s %6s", "soupeř", "průměr", "top 3", "nejhor", "kola", "H boří", "H staví", "S boří", "S staví", "hrad"))
        val threads = Runtime.getRuntime().availableProcessors()
        val pool = Executors.newFixedThreadPool(threads)
        try {
            for (loc in CampaignData.locations) {
                val opps = loc.opponents.filter { o -> keys.any { it == "all" || loc.id.startsWith(it) || o.id.startsWith(it) } }
                if (opps.isEmpty()) continue
                out.appendLine("── ${loc.name}")
                // ENGINE_SIM_PHASES="48/0/0;36/30/10" = varianty druhé fáze (hrad / hrad po vstání / hradby po vstání, 0 = bez ní)
                val variants = System.getenv("ENGINE_SIM_PHASES")?.split(';')?.map { v -> v.split('/').map { it.trim().toInt() } }
                for (o in if (variants == null) opps else opps.flatMap { o -> variants.map { (c, c2, w2) ->
                    o.copy(name = "$c/$c2/$w2", aiCastle = c, phase2 = if (c2 == 0) null else BossPhase(c2, w2, o.phase2?.mines ?: emptyMap())) } }) {
                    val plays = java.util.concurrent.ConcurrentHashMap<String, java.util.concurrent.atomic.AtomicIntegerArray>()
                    val perDeck = decks.map { (name, d) ->
                        name to pool.submit<DoubleArray> {
                            val r = DoubleArray(7)   // výhry, kola, H boří, H staví, S boří, S staví, na HP
                            repeat(n) {
                                val res = campaignGame(d, o) { side, card, played ->
                                    if (showCards && side == 1) plays.computeIfAbsent(card.baseId) { java.util.concurrent.atomic.AtomicIntegerArray(2) }.incrementAndGet(if (played) 0 else 1)
                                }
                                if (isWinA(res.result)) r[0] += 1.0 else if (!isWinB(res.result)) r[0] += 0.5
                                r[1] += res.rounds.toDouble()
                                when (res.result) {
                                    GameResult.AI_CASTLE_DESTROYED     -> r[2]++
                                    GameResult.PLAYER_CASTLE_BUILT     -> r[3]++
                                    GameResult.PLAYER_CASTLE_DESTROYED -> r[4]++
                                    GameResult.AI_CASTLE_BUILT         -> r[5]++
                                    else                               -> r[6]++
                                }
                            }
                            r
                        }
                    }.map { (name, f) -> name to f.get() }
                    val win = perDeck.map { it.first to 100 * it.second[0] / n }.sortedByDescending { it.second }
                    fun avg(i: Int) = perDeck.sumOf { it.second[i] } / (decks.size * n)
                    out.appendLine(String.format("%-22s %5.1f%% %5.1f%% %5.1f%% %5.1f | %5.0f%% %5.0f%% | %5.0f%% %5.0f%% %5.0f%%   %s",
                        o.name, win.map { it.second }.average(), win.take(3).map { it.second }.average(), win.last().second, avg(1),
                        100 * avg(2), 100 * avg(3), 100 * avg(4), 100 * avg(5), 100 * avg(6),
                        "top: " + win.take(3).joinToString { it.first.substringAfter(' ') } + " | dno: " + win.last().first.substringAfter(' ')))
                    if (showCards) out.appendLine("      " + o.deckCardCounts.keys.joinToString(", ") { id ->
                        val a = plays[id]; val g = (decks.size * n).toDouble()
                        "${byId.getValue(id).name} ${"%.2f".format((a?.get(0) ?: 0) / g)}/${"%.2f".format((a?.get(1) ?: 0) / g)}"
                    })
                }
            }
        } finally { pool.shutdown()
            masterProcs.forEach { it.destroy() } }
        if (masterMoves.get() > 0) out.appendLine("Mistr: ${masterMoves.get()} tahů, ${masterFails.get()} nepovedených ${masterError.get() ?: ""}")
        println(out)
        File("build").takeIf { it.isDirectory }?.let { File(it, "engine-campaign.txt").writeText(out.toString()) }
    }

    /** Čím se soupeř oslabuje a které karty mu zůstanou (tools/kampan_motivy.json) – karty musí sedět k postavě. */
    private val motifs by lazy { org.json.JSONObject(File("../tools/kampan_motivy.json").readText()) }

    /**
     * Zlehčený soupeř. Stupeň [lv] = desítky: kolik dolů navíc ztratí (9 = všechny), jednotky 0–5: o kolik má míň
     * hradu a hradeb (po 9 %) a kolik nejsilnějších karet vymění za slabší ze svého motivu. 0 = beze změny.
     */
    private fun eased(o: CampaignOpponent, lv: Int): CampaignOpponent {
        if (lv == 0) return o
        val step = lv % 10; val fewerMines = lv / 10
        val m = motifs.optJSONObject(o.id) ?: return o   // bez motivu = nezlehčuje se
        fun ids(k: String) = m.getJSONArray(k).let { a -> List(a.length()) { a.getString(it) } }
        val filler = ids("vypln"); val keep = ids("nech").toSet() + listOfNotNull(BOSS_CARDS[o.id])
        val deck = LinkedHashMap(o.deckCardCounts)
        repeat(step * 5 / 2) {
            val worst = deck.filter { (id, k) -> k > 0 && id !in filler && byId.getValue(id).rarity != Rarity.COMMON && !(id in keep && k == 1) }.keys
                .maxByOrNull { id -> byId.getValue(id).let { it.rarity.ordinal * 100 + it.cost * 10 + deck.getValue(id) } } ?: return@repeat
            val type = byId.getValue(worst).costType
            val f = filler.filter { (deck[it] ?: 0) < 4 }.minByOrNull { (deck[it] ?: 0) * 10 + (if (byId.getValue(it).costType == type) 0 else 15) } ?: return@repeat
            deck[worst] = deck.getValue(worst) - 1
            deck[f] = (deck[f] ?: 0) + 1
        }
        val k = 1 - 0.09 * step
        val mines = o.aiExtraMines.flatMap { (t, n) -> List(n) { t } }.let { it.drop(minOf(fewerMines, it.size)) }.groupingBy { it }.eachCount()
        return o.copy(aiCastle = maxOf(20, (o.aiCastle * k).toInt()), aiWall = (o.aiWall * k).toInt(),
            aiStartMagic = if (step >= 2) 0 else o.aiStartMagic, aiStartAttack = if (step >= 2) 0 else o.aiStartAttack,
            aiExtraMines = mines, deckCardCounts = deck.filterValues { it > 0 })
    }

    /**
     * Ladění obtížnosti: soupeři z ENGINE_SIM_CAMPAIGN ve stupních ENGINE_SIM_LEVELS („0,2,4“) proti šablonám,
     * s ENGINE_SIM_STARTER=1 proti Začátečníkovi.
     * Řádek „id:stupeň:výhry %:kola:hrad:hradby:doly:balíček“, výsledek app/build/engine-ease.txt.
     */
    @Test
    fun campaignEase() {
        val levels = System.getenv("ENGINE_SIM_LEVELS")
        assumeTrue("Spouští se jen s ENGINE_SIM_LEVELS", levels != null)
        val n = System.getenv("ENGINE_SIM_GAMES")?.toIntOrNull() ?: 160
        val starter = System.getenv("ENGINE_SIM_STARTER") != null   // jinak se střídají všechny šablony
        val keys = System.getenv("ENGINE_SIM_CAMPAIGN")!!.split(',')
        val pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors())
        try {
            val jobs = CampaignData.locations.flatMap { l -> l.opponents.filter { o -> keys.any { l.id.startsWith(it) || o.id.startsWith(it) } } }
                .flatMap { o -> levels!!.split(',').map { it.trim().toInt() }.map { lv ->
                    pool.submit<String> {
                        val e = eased(o, lv); var w = 0.0; var r = 0
                        repeat(n) { val g = campaignGame(if (starter) STARTER_DECK else presetDecks[it % presetDecks.size].second, e); r += g.rounds; if (isWinA(g.result)) w += 1.0 else if (!isWinB(g.result)) w += 0.5 }
                        "${o.id}:$lv:${(100 * w / n).toInt()}:${r / n}:${e.aiCastle}:${e.aiWall}:${e.aiExtraMines.entries.joinToString("+") { "${it.key}=${it.value}" }}:${e.deckCardCounts.entries.joinToString(",") { "${it.key}=${it.value}" }}"
                    } } }
            File("build/engine-ease.txt").writeText(jobs.joinToString("\n") { it.get() })
        } finally { pool.shutdown() }
    }

    // ── Roguelike: celé runy proti generovaným soupeřům ─────────────────────────
    /**
     * Celé roguelike runy (12 bitev) na každé obtížnosti + dřívější generátor soupeřů
     * (náhodný vyvážený balíček podle aktu) se staty Rytíře pro srovnání.
     *
     * Hráče hraje AI s balíčkem 20 karet: 20 náhodných kopií z jedné šablony, zlevněných
     * do rozpočtu (4 vzácné, 4 epické, 2 legendární = 20 bodů). Po výhře si vezme 2 (po bossovi 3)
     * karty z nabídky 4 vzácných a lepších – vzácnější a hlavně se surovinou, které má balíček
     * nejvíc; po bossovi +6 max hradu.
     * Hrad se přenáší jako ve hře, léčení podle obtížnosti. AI hraje hůř než člověk,
     * takže čísla jsou hlavně pro POROVNÁNÍ obtížností mezi sebou.
     *
     * Spuštění: ENGINE_SIM=1 --tests "*EngineSimulation.rogueRuns" (ENGINE_SIM_GAMES = runů na obtížnost, výchozí 300).
     * Výsledek: app/build/engine-rogue.txt
     */
    @Test
    fun rogueRuns() {
        assumeTrue("Simulace se spouští jen s ENGINE_SIM=1", System.getenv("ENGINE_SIM") != null)
        val n = System.getenv("ENGINE_SIM_GAMES")?.toIntOrNull() ?: 300
        val modes: List<Pair<String, RogueDifficulty?>> =
            listOf("Dřív" to null) + RogueDifficulty.entries.map { it.name to it }
        val pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors())
        val t0 = System.currentTimeMillis()
        val results = modes.associate { (name, d) ->
            name to (1..n).map { pool.submit<Int> { simulateRogueRun(d) } }
        }.mapValues { (_, fs) -> fs.map { it.get() } }
        pool.shutdown()
        val ms = System.currentTimeMillis() - t0

        val total = RogueConfig.TOTAL_BATTLES
        val out = StringBuilder()
        out.appendLine("Roguelike runy: $n runů na obtížnost (${ms / 1000} s). Hráč = AI s balíčkem ze šablony (20 bodů rozpočtu).")
        out.appendLine()
        out.appendLine(String.format("%-14s %9s %8s %8s %8s   %s", "obtížnost", "dokončeno", "bitev ø", "boss 1", "boss 2",
            "výhra v bitvě 1…12 (podmíněně, %)"))
        for ((name, wins) in results) {
            val reached = IntArray(total + 1) { k -> wins.count { it >= k } }
            val perBattle = (0 until total).joinToString(" ") { b ->
                if (reached[b] == 0) "  -" else String.format("%3.0f", 100.0 * reached[b + 1] / reached[b])
            }
            out.appendLine(String.format("%-14s %8.1f%% %8.2f %7.1f%% %7.1f%%   %s",
                name, 100.0 * reached[total] / n, wins.average(),
                100.0 * reached[RogueConfig.BATTLES_PER_ACT] / n, 100.0 * reached[2 * RogueConfig.BATTLES_PER_ACT] / n,
                perBattle))
        }
        // Archetypy zvlášť: startovní balíček hráče (hrad 30, hradby 15) proti archetypu při dané kvalitě,
        // staty soupeře Rytíře v bitvě se stejným číslem jako kvalita (max. 12. bitva)
        val qs = listOf(0, 3, 6, 9, 12)
        out.appendLine()
        out.appendLine("Výhry hráče proti archetypu (%; startovní balíček, Rytíř), kvalita " + qs.joinToString(" / "))
        val pool2 = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors())
        val rows = RogueArchetype.entries.associateWith { arch ->
            qs.map { q -> (1..n).map { pool2.submit<Boolean> {
                val start = PRESET_DECKS.random().second
                    .flatMap { (id, k) -> List(k) { id } }.shuffled().take(RogueConfig.DECK_SIZE).groupingBy { it }.eachCount()
                val deck = RogueEnemyGen.buildDeck(start, RogueEnemyGen.RarityCaps(4, 4, 2), allCards)
                val st = RogueEnemyGen.stats(q.coerceAtMost(RogueConfig.TOTAL_BATTLES - 1), RogueDifficulty.KNIGHT)
                isWinA(playStates(rogueSide(deck, RogueConfig.START_MAX_CASTLE, RogueConfig.START_WALL, 4, null),
                                  rogueSide(RogueEnemyGen.buildDeck(arch, q, allCards), st.castle, st.wall, st.handSize, st),
                                  RogueEnemyGen.winTarget(RogueConfig.START_MAX_CASTLE)).result)
            } } }
        }.mapValues { (_, l) -> l.map { fs -> 100.0 * fs.count { it.get() } / n } }
        pool2.shutdown()
        rows.forEach { (arch, v) -> out.appendLine(String.format("  %-10s %s", arch.name, v.joinToString("  ") { String.format("%5.1f", it) })) }

        println(out)
        File("build").takeIf { it.isDirectory }?.let { File(it, "engine-rogue.txt").writeText(out.toString()) }
    }

    /** Strana roguelike bitvy: balíček zamíchaný, ruka líznutá; [st] = staty soupeře (null = hráč). */
    private fun rogueSide(deck: Map<String, Int>, castle: Int, wall: Int, hand: Int, st: RogueEnemyStats?) =
        PlayerState(castleHP = castle, wallHP = wall).also { s ->
            if (st != null) {
                for ((t, k) in st.extraMines) s.mines[t] = (s.mines[t] ?: 0) + k
                if (st.startMagic  > 0) s.resources[ResourceType.MAGIC]  = st.startMagic
                if (st.startAttack > 0) s.resources[ResourceType.ATTACK] = st.startAttack
                if (st.startStones > 0) s.resources[ResourceType.STONES] = st.startStones
            }
            s.deck.addAll(deck.flatMap { (id, k) -> List(k) { byId.getValue(id) } }.withUniqueIds())
            s.deck.shuffle(); s.drawCards(hand)
        }

    /** Jeden run; vrací počet vyhraných bitev (12 = dokončený). [diff] null = dřívější generátor, staty Rytíře. */
    private fun simulateRogueRun(diff: RogueDifficulty?): Int {
        val d = diff ?: RogueDifficulty.KNIGHT
        val templates = PRESET_DECKS
        val start = templates.random().second
            .flatMap { (id, k) -> List(k) { id } }.shuffled().take(RogueConfig.DECK_SIZE)
            .groupingBy { it }.eachCount()
        val deck = RogueEnemyGen.buildDeck(start, RogueEnemyGen.RarityCaps(4, 4, 2), allCards).toMutableMap()
        val rewardPool = allCards.filter { RogueEnemyGen.usable(it) && it.rarity >= Rarity.RARE }

        var maxCastle = RogueConfig.START_MAX_CASTLE
        var hp = maxCastle
        var lastArch: RogueArchetype? = null
        for (b in 0 until RogueConfig.TOTAL_BATTLES) {
            val act    = b / RogueConfig.BATTLES_PER_ACT
            val isBoss = b % RogueConfig.BATTLES_PER_ACT == RogueConfig.BATTLES_PER_ACT - 1
            // Dřívější pravidla: hrad a hradby soupeře bez násobku, léčení +5 (Rytíř bez obtížností)
            val st = if (diff != null) RogueEnemyGen.stats(b, d) else RogueEnemyGen.stats(b, d).copy(
                castle = 16 + b * 2 + (if (isBoss) 4 else 0), wall = 6 + b + (if (isBoss) 2 else 0))
            val enemyDeck = if (diff == null) oldRogueEnemyDeck(act) else {
                val q = RogueEnemyGen.quality(b, isBoss, d)
                val arch = RogueEnemyGen.pickArchetype(q, lastArch)
                lastArch = arch
                RogueEnemyGen.buildDeck(arch, q, allCards, size = RogueEnemyGen.deckSize(deck.values.sum()))
            }
            val me = rogueSide(deck, hp, RogueConfig.START_WALL, 4, null)
            val en = rogueSide(enemyDeck, st.castle, st.wall, st.handSize, st)
            val o = playStates(me, en, RogueEnemyGen.winTarget(maxCastle))
            if (!isWinA(o.result)) return b
            hp = (minOf(maxCastle, me.castleHP) + (if (diff == null) 5 else d.healOnWin)).coerceIn(1, maxCastle)
            if (b == RogueConfig.TOTAL_BATTLES - 1) return RogueConfig.TOTAL_BATTLES
            repeat(if (isBoss) RogueConfig.REWARD_CARD_PICKS_BOSS else RogueConfig.REWARD_CARD_PICKS) {
                val offers = rewardPool.filter { (deck[it.id] ?: 0) < it.rarity.maxCopies }.shuffled()
                    .take(RogueConfig.REWARD_CARD_OFFERS)
                // Jako rozumný hráč: vzácnější karta, ale hlavně ta, která sedí k surovinám balíčku
                val size = deck.values.sum().toDouble()
                fun share(t: ResourceType) = deck.entries.sumOf { (id, k) -> if (byId.getValue(id).costType == t) k else 0 } / size
                offers.maxByOrNull { it.rarity.ordinal + 4 * share(it.costType) + Random.nextDouble() }
                    ?.let { deck[it.id] = (deck[it.id] ?: 0) + 1 }
            }
            if (isBoss) { maxCastle += RogueConfig.REWARD_MAX_CASTLE; hp += RogueConfig.REWARD_MAX_CASTLE }
        }
        return RogueConfig.TOTAL_BATTLES
    }

    /** Dřívější generátor balíčku soupeře: vyvážený náhodný balíček, vzácnosti podle aktu, bez zakázaných karet. */
    private fun oldRogueEnemyDeck(act: Int): Map<String, Int> {
        val p = when (act) {
            0    -> allCards.filter { it.rarity <= Rarity.RARE }
            1    -> allCards.filter { it.rarity != Rarity.LEGENDARY }
            else -> allCards
        }
        return buildBalancedDeck(p).flatMap { (id, k) -> List(k) { id } }
            .filter { it !in RogueConfig.ENEMY_DECK_BANLIST }.groupingBy { it }.eachCount()
    }
}
