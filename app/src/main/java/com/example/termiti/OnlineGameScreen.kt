package com.example.termiti

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.paint
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// ─── Palette (mirrors GameScreen private palette) ────────────────────────────
private val OgBgDeep      = Color(0xFF0D0A0E)
private val OgGold        = Color(0xFFD4A843)
private val OgTextPrimary = Color(0xFFEDE0C4)
private val OgTextMuted   = Color(0xFF7A6E5F)
private val OgTealLight   = Color(0xFF3DBFAD)
private val OgCrimson     = Color(0xFFBF2D2D)
private val OgChaosOrange = Color(0xFFE67E22)

// ─── Converter: OnlinePlayerState → PlayerState ───────────────────────────────

/**
 * Konvertuje OnlinePlayerState (String klíče) na PlayerState (ResourceType klíče)
 * tak, aby bylo možné znovupoužít existující composables (NewBattlefield, NewResourcePanel, …).
 *
 * @param oppHandSize  Pokud je >= 0, plní hand N prázdnými karty (zobrazení rubů soupeře).
 */
private fun OnlinePlayerState.toPlayerState(oppHandSize: Int = -1): PlayerState {
    val resMap = mutableMapOf(
        ResourceType.MAGIC  to (resources["MAGIC"]  ?: 0),
        ResourceType.ATTACK to (resources["ATTACK"] ?: 0),
        ResourceType.STONES to (resources["STONES"] ?: 0),
        ResourceType.CHAOS  to (resources["CHAOS"]  ?: 0)
    )
    val mineMap = mutableMapOf(
        ResourceType.MAGIC  to (mines["MAGIC"]  ?: 0),
        ResourceType.ATTACK to (mines["ATTACK"] ?: 0),
        ResourceType.STONES to (mines["STONES"] ?: 0)
    )
    // CHAOS důl přidáme jen pokud existuje – výchozí hodnota je 0 (nezobrazovat),
    // ale jakmile ho hráč postaví, server ho posílá a musíme ho mapovat.
    mines["CHAOS"]?.let { if (it > 0) mineMap[ResourceType.CHAOS] = it }
    val pendingList = pendingResources.mapNotNull { p ->
        val rt = runCatching { ResourceType.valueOf(p.type) }.getOrNull() ?: return@mapNotNull null
        PendingResource(rt, p.amount, p.turnsLeft)
    }.toMutableList()

    val handList: MutableList<Card> = when {
        // Server odhalil skutečné karty soupeře (konec hry – review mód)
        hand.isNotEmpty()  -> hand.toMutableList()
        // Soupeřova ruka – skrytá: použijeme dummy karty (jen počet → zobrazí se jako ruby)
        oppHandSize >= 0   -> MutableList(oppHandSize) { dummyCard }
        else               -> hand.toMutableList()
    }

    return PlayerState(
        castleHP         = castleHP,
        wallHP           = wallHP,
        maxWall          = maxWall,
        resources        = resMap,
        mines            = mineMap,
        pendingResources = pendingList,
        deck             = MutableList(deckSize) { dummyCard },
        hand             = handList,
        discardPile      = MutableList(discardSize) { dummyCard },
        auras            = auras.map { it.copy() }.toMutableList(),
        auraTickSeq      = auraTickSeq,
        lastAuraTick     = lastAuraTick,
        cardAttackBoost  = cardAttackBoost.toMutableMap(),
        attackCardsThisTurn = attackCardsThisTurn,
        attackBonusTurn  = damageBonus.coerceAtLeast(0),
        damageMalusTurn  = (-damageBonus).coerceAtLeast(0)
    )
}

/** Prázdná karta jako placeholder pro skryté soupeřovy karty. */
private val dummyCard = Card(
    id          = DUMMY_CARD_ID,
    name        = "?",
    description = "",
    cost        = 0,
    costType    = ResourceType.MAGIC,
    effects     = emptyList(),
    rarity      = Rarity.COMMON,
    isCombo     = false,
    artResId    = null
)

// ─── Online herní obrazovka ───────────────────────────────────────────────────

@Composable
fun OnlineGameScreen(
    vm: OnlineLobbyViewModel,
    onBack: () -> Unit
) {
    val phase      by vm.phase
    val gameResult by vm.gameResult

    // Review mód: hráč si prohlíží zamrzlou hru po jejím skončení
    // Zpět v mulliganu ani na výsledku nesmí odpojit (bojiště má vlastní BackHandler níž)
    androidx.activity.compose.BackHandler {}
    var reviewMode by remember { mutableStateOf(false) }
    // Reset review módu při přechodu z GAME_OVER do jiné fáze
    LaunchedEffect(phase) { if (phase != OnlinePhase.GAME_OVER) reviewMode = false }

    // Zvuk + odměna – spustí se JEDNOU při příchodu výsledku, bez ohledu na reviewMode.
    // Záměrně hoisted sem (mimo OnlineGameOverOverlay), aby se nepouštělo znovu
    // pokaždé, když overlay vstoupí/opustí kompozici při přepínání review módu.
    LaunchedEffect(gameResult) {
        val r = gameResult ?: return@LaunchedEffect
        when {
            r.winner == "DRAW" || r.winner == "DRAW_BOTH_DEAD" -> Unit
            r.youWin -> SoundManager.playWin()
            else     -> SoundManager.playLose()
        }
        PlayerProfileManager.recordGameResult(win = r.youWin, online = true)
    }

    val opponentDisconnected    by vm.opponentDisconnected
    val opponentDisconnectSec   by vm.opponentDisconnectSec
    val isReconnecting          by vm.isReconnecting
    val onlinePendingDecision   by vm.onlinePendingDecision
    val onlineDecisionSecondsLeft by vm.onlineDecisionSecondsLeft

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OgBgDeep)
    ) {
        // VS intro (tabulka hráč vs soupeř) se kreslí NAD mulliganem a trvá ~4 s.
        // Stav je tady nahoře schválně: mulligan se pod ním nesmí composnout,
        // jinak by se karty rozdaly „poslepu" za intrem a hráč by po jeho
        // zmizení našel ruku už hotovou (animace by proběhla naprázdno).
        var showVsIntro by remember { mutableStateOf(phase == OnlinePhase.GAME_MULLIGAN) }

        // Mulligan overlay musí PŘEŽÍT přechod do GAME_PLAYING. Server pošle
        // GAME_STATE hned, jak potvrdí oba hráči – kdo potvrdí jako druhý, tomu
        // by se overlay zabil uprostřed lízání a karty by se do ruky nikdy
        // nepředaly (žádný plynulý přechod). Overlay se proto zavře až sám,
        // po doběhnutí animace (onFinished).
        var mulliganVisible by remember { mutableStateOf(false) }
        LaunchedEffect(phase) {
            if (phase == OnlinePhase.GAME_MULLIGAN) mulliganVisible = true
        }
        // Pojistka pro případ, že by animace uvázla – overlay nesmí zůstat viset
        // přes rozehranou hru. Musí být s rezervou DELŠÍ než celé dorozdání:
        // DRAW_STAGGER_MS (500) × (karet−1) + DRAW_FLIGHT_MS (450) + handoff (460),
        // tj. u plné ruky ~3,9 s. Kratší timeout by animaci sám uřízl.
        LaunchedEffect(phase, mulliganVisible) {
            if (mulliganVisible && phase != OnlinePhase.GAME_MULLIGAN) {
                delay(6_000L)
                mulliganVisible = false
            }
        }

        // Hrací plocha je JEDNA instance pro hru i pro „Prohlédnout hru" po ní. Dřív ji
        // konec hry (GAME_PLAYING → GAME_OVER) poskládal znovu v jiné větvi `when` a plocha
        // přišla o svůj stav – mimo jiné o historii odhazovacího balíčku, takže v prohlížení
        // nešlo roztáhnout karty pod vrchní kartou.
        if (phase == OnlinePhase.GAME_MULLIGAN || phase == OnlinePhase.GAME_PLAYING || phase == OnlinePhase.GAME_OVER) {
            OnlineGameplay(
                vm           = vm,
                onBack       = onBack,
                reviewMode   = reviewMode,
                onShowResult = { reviewMode = false }
            )
            if (phase != OnlinePhase.GAME_OVER) {
                // Rozdávání startuje až po dojetí VS intra (viz showVsIntro výš)
                if (mulliganVisible && !showVsIntro) {
                    OnlineMulliganLayer(
                        vm           = vm,
                        // Server rozjel hru → dorozdej a předej karty do ruky
                        startHandoff = phase != OnlinePhase.GAME_MULLIGAN,
                        onFinished   = { mulliganVisible = false }
                    )
                }
            } else if (!reviewMode) {
                OnlineGameOverOverlay(
                    vm       = vm,
                    onBack   = onBack,
                    onReview = { reviewMode = true }
                )
            }
        }

        // ── Overlay: Rozhodnutí ───────────────────────────────────────────────
        onlinePendingDecision?.let { decision ->
            DecisionOverlay(
                decision         = decision,
                secondsLeft      = onlineDecisionSecondsLeft,
                onChoice         = { vm.resolveOnlineDecision(it) },
                onResourceChoice = { type, amount -> vm.resolveOnlineResourceDecision(type, amount) }
            )
        }

        // ── Overlay: soupeř se odpojil, čekáme na reconnect ──────────────────
        if (opponentDisconnected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                // Obsidiánová deska s bronzovou hranou (styl obsidián a bronz): zhaslá věštecká
                // koule (malovaná ikona, ComfyUI), nadpis Cinzelem a odpočet v bronzovém medailonu.
                Column(
                    Modifier
                        .widthIn(min = 300.dp)
                        .obsidianPanel(10.dp)
                        .padding(horizontal = 28.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val pulse by rememberInfiniteTransition(label = "dc").animateFloat(
                        0.55f, 1f, infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "dcPulse"
                    )
                    Image(
                        painterResource(R.drawable.icon_disconnect), contentDescription = null,
                        modifier = Modifier.size(84.dp).drawBehind {
                            drawCircle(Brush.radialGradient(listOf(Color(0xFF3DBFAD).copy(alpha = 0.28f * pulse), Color.Transparent)),
                                radius = size.minDimension * 0.62f, center = center.copy(y = size.height * 0.42f))
                        }
                    )
                    Text(LocalStrings.current.onlineOppLeft.uppercase(), style = obsLabelStyle(17.sp, BronzeText, 1.sp))
                    BronzeDivider(Modifier.width(200.dp))
                    Text(LocalStrings.current.onlineWaitReconnect, color = ObsText, fontSize = 13.sp)
                    Box(Modifier.padding(top = 2.dp), contentAlignment = Alignment.Center) {
                        BronzeMedallion("", size = 54.dp)
                        Text(
                            "$opponentDisconnectSec",
                            style = obsLabelStyle(20.sp, if (opponentDisconnectSec <= 10) Color(0xFFE0604A) else ObsText)
                        )
                    }
                }
            }
        }

        // ── Overlay: vlastní auto-reconnect ──────────────────────────────────
        if (isReconnecting) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.75f)),
                contentAlignment = Alignment.Center
            ) {
                // Stejná deska jako u odpojeného soupeře: rozlomený runový amulet (ComfyUI),
                // jehož tyrkysová nit pulzuje, dokud se spojení neobnoví.
                Column(
                    Modifier
                        .widthIn(min = 300.dp)
                        .obsidianPanel(10.dp)
                        .padding(horizontal = 28.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val pulse by rememberInfiniteTransition(label = "cl").animateFloat(
                        0.55f, 1f, infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "clPulse"
                    )
                    Image(
                        painterResource(R.drawable.icon_conn_lost), contentDescription = null,
                        modifier = Modifier.size(84.dp).drawBehind {
                            drawCircle(Brush.radialGradient(listOf(Color(0xFF3DBFAD).copy(alpha = 0.28f * pulse), Color.Transparent)),
                                radius = size.minDimension * 0.62f)
                        }
                    )
                    Text(LocalStrings.current.onlineConnLost.uppercase(), style = obsLabelStyle(17.sp, BronzeText, 1.sp))
                    BronzeDivider(Modifier.width(200.dp))
                    Text(LocalStrings.current.onlineReconnecting, color = ObsText, fontSize = 13.sp)
                }
            }
        }

        // ── VS intro (jako Hearthstone): pár vteřin před mulliganem ──────────
        // Zobrazí se jen při vstupu do hry přes mulligan (ne při reconnectu
        // do rozehrané hry). Kreslí se NAD mulligan overlayem; stav je
        // deklarovaný nahoře, protože na něj čeká i rozdávání mulliganu.
        if (showVsIntro && phase == OnlinePhase.GAME_MULLIGAN) {
            OnlineVersusIntro(vm, onDone = { showVsIntro = false })
        }
    }
}

// VS intro (hráč proti soupeři před mulliganem) je v OnlineVersusIntro.kt

// ─── Herní plátno ─────────────────────────────────────────────────────────────

@Composable
private fun OnlineGameplay(
    vm: OnlineLobbyViewModel,
    onBack: () -> Unit,
    reviewMode: Boolean = false,
    onShowResult: () -> Unit = {}
) {
    val gs             by vm.gameState
    val matchInfo      by vm.matchInfo
    val lastCard       by vm.lastPlayedCard
    val lastCardByMe   by vm.lastPlayedByMe
    val lastCardAction by vm.lastPlayedAction
    // Bomby, které ještě nevybuchly na obrazovce, zatím hrad neubírají
    val bombs by vm.bombShown
    val myPs  = gs.myState.toPlayerState().also { it.castleHP += bombs.first * vm.bombDamage }
    CardPreview.discard = gs.myState.discardSize; CardPreview.wall = myPs.wallHP
    CardPreview.attacks = myPs.attackCardsThisTurn; CardPreview.dmgBonus = myPs.attackBonus - myPs.damageMalus
    CardPreview.boost = myPs.attackBoosts()
    // Moje karty: vše, co mi prošlo rukou (zahrané a zahozené Kostlivce ukazuje i odhazovací balíček posílené)
    val myCardIds = remember(matchInfo?.gameId) { HashSet<String>() }
    gs.myState.hand.forEach { myCardIds.add(it.id) }
    CardPreview.boostIds = myCardIds
    val oppPs = gs.oppState.toPlayerState(oppHandSize = gs.oppState.handSize).also { it.castleHP += bombs.second * vm.bombDamage }
    // Soupeřovy karty, které jsem viděl (zahraná karta, záznamy v logu): jeho Lich posiluje jeho
    // Kostlivce – dřív jsem je u něj (slot, odhazovací balíček, log) viděl s útokem za 4.
    val oppCardIds = remember(matchInfo?.gameId) { HashSet<String>() }
    if (!lastCardByMe) lastCard?.let { oppCardIds.add(it.id) }
    vm.gameLog.value.forEach { e -> if (e is LogEntry.CardEvent && !e.isMe) oppCardIds.add(e.card.id) }
    CardPreview.oppBoost = oppPs.attackBoosts(); CardPreview.oppBoostIds = oppCardIds
    // Server nechává tah aktivní (isMyTurn zůstane true po MÉM zahrání) jen pro
    // combo karty / NextCardIsCombo boost - nekombo karta vždy rovnou ukončí tah
    // (viz GameSession.js _advanceTurn). Takže pokud jsem po svém zahrání pořád
    // na tahu, jde vždy o combo řetěz – ekvivalent offline isPlayerComboTurn.
    val handLocked by vm.handLocked
    // Smí hrát teď: na tahu, tah nekončí (mezistav po poslední kartě) a nečeká se na odpověď na kartu
    val canAct = gs.isMyTurn && !gs.turnEnding && !handLocked
    val isComboTurn = gs.isMyTurn && !gs.turnEnding && lastCardByMe
    val oppPlayedFromHand = !lastCardByMe &&
        (lastCardAction == CardAction.PLAYED || lastCardAction == CardAction.DISCARDED)

    var showLog        by remember { mutableStateOf(false) }
    var showLostCards  by remember { mutableStateOf(false) }
    /** Statistiky hráče z klepnutí na avatar: true = já, false = soupeř, null = zavřeno. */
    var statsForMe     by remember { mutableStateOf<Boolean?>(null) }
    var showMenu       by remember { mutableStateOf(false) }
    var showSettings   by remember { mutableStateOf(false) }
    var showOppHand by remember { mutableStateOf(false) }
    var cardPreview by remember { mutableStateOf<Card?>(null) }
    // Systémové Zpět: zavře otevřený panel, jinak otevře menu zápasu – nikdy neukončí spojení
    androidx.activity.compose.BackHandler {
        when {
            showSettings        -> showSettings = false
            cardPreview != null -> cardPreview = null
            statsForMe != null  -> statsForMe = null
            showLostCards       -> showLostCards = false
            showLog             -> showLog = false
            reviewMode          -> onShowResult()
            vm.phase.value == OnlinePhase.GAME_OVER -> {}
            else                -> showMenu = !showMenu
        }
    }
    val playerPassives = remember {
        PlayerProfileManager.profile?.activeAbilities
            ?.mapNotNull { PassiveAbility.fromId(it) }
            ?: emptyList()
    }
    val opponentPassives = remember(matchInfo?.opponentAbilities) {
        matchInfo?.opponentAbilities
            ?.mapNotNull { PassiveAbility.fromId(it) }
            ?: emptyList()
    }
    val gameLog        by vm.gameLog
    val lostToOpponent by vm.lostToOpponent
    val oppHandLoss    by vm.opponentHandLoss
    val phase       by vm.phase
    val isGameOver  = phase == OnlinePhase.GAME_OVER
    // Resetuj pohled na soupeřovu ruku při zavření review módu
    LaunchedEffect(reviewMode) { if (!reviewMode) showOppHand = false }

    val opponentName = matchInfo?.opponentName ?: LocalStrings.current.opponentDefault

    // ── Timer výpočet ─────────────────────────────────────────────────────────
    // Server posílá relativní časy (zbývající ms v čase odeslání).
    // Klient ukládá receivedAt a odpočítává od přijetí – bez závislosti
    // na synchronizaci hodin mezi zařízeními.
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(gs.receivedAt, isGameOver) {
        if (isGameOver) return@LaunchedEffect   // hra skončila → zastav tikání
        while (true) { delay(500L); nowMs = System.currentTimeMillis() }
    }

    // Kolik ms uplynulo od přijetí zprávy
    // Odpočet stojí (nový tah čeká na doběhnutí animací – TURN_READY) → čas se neodečítá
    val elapsedAfterReceiveMs = if (gs.turnPaused) 0L else (nowMs - gs.receivedAt).coerceAtLeast(0L)

    // Zbývající čas tahu a timebanku pro aktivního hráče
    val turnLeftMs  = (gs.turnRemainingMs  - elapsedAfterReceiveMs).coerceAtLeast(0L)
    val myBankLeftMs  = (gs.timebankMeMs  - (if (gs.isMyTurn  && turnLeftMs == 0L) elapsedAfterReceiveMs - gs.turnRemainingMs else 0L)).coerceAtLeast(0L)
    val oppBankLeftMs = (gs.timebankOppMs - (if (!gs.isMyTurn && turnLeftMs == 0L) elapsedAfterReceiveMs - gs.turnRemainingMs else 0L)).coerceAtLeast(0L)

    fun timerText(isMe: Boolean): String {
        return if (gs.isMyTurn == isMe) {
            if (turnLeftMs > 0L) "${(turnLeftMs / 1000L)}s"
            else {
                val bankLeft = if (isMe) myBankLeftMs else oppBankLeftMs
                "${(bankLeft / 1000L)}s"
            }
        } else {
            val bankMs = if (isMe) gs.timebankMeMs else gs.timebankOppMs
            "${(bankMs / 1000L)}s"
        }
    }

    fun timerColor(isMe: Boolean): Color {
        if (gs.isMyTurn != isMe) return OgTextMuted
        val frac = if (turnLeftMs > 0L) {
            turnLeftMs.toFloat() / gs.turnRemainingMs.coerceAtLeast(1L)
        } else {
            val bankLeft = if (isMe) myBankLeftMs else oppBankLeftMs
            val bankTotal = if (isMe) gs.timebankMeMs else gs.timebankOppMs
            bankLeft.toFloat() / bankTotal.coerceAtLeast(1L)
        }
        return when {
            frac > 0.5f -> Color(0xFF4CAF50)
            frac > 0.2f -> Color(0xFFFFB300)
            else        -> Color(0xFFE53935)
        }
    }

    // ── Zvuk: zahraná/zahozená karta ─────────────────────────────────────────
    LaunchedEffect(lastCard?.id, lastCardByMe, lastCardAction) {
        val c = lastCard ?: return@LaunchedEffect
        when (lastCardAction) {
            CardAction.PLAYED    -> playSoundForCardGlobal(c)
            CardAction.DISCARDED -> SoundManager.playDiscard()
            CardAction.BURNED    -> if (!(CardSoundSync.active && (c.baseId == "C37" || c.baseId == "C38"))) SoundManager.playAttack()   // soupeř spálil naši kartu
            CardAction.STOLEN    -> SoundManager.playAttack()
            null                 -> Unit
        }
    }

    // Zvuk začátku tahu: dřívější playCardDraw() při přepnutí tahu nahradila
    // animace příletu líznuté karty (HandPanel), která hraje zvuk per karta.

    // ── Flight overlay state (animace "karta letí z ruky do discardu") ──────
    val flight = remember { FlightOverlayState() }
    LaunchedEffect(lastCard?.id, lastCardByMe) {
        val c = lastCard ?: return@LaunchedEffect
        if (!lastCardByMe) return@LaunchedEffect
        val from = flight.sources[c.id]
        val to   = flight.target
        // Zahození tažením dolů → bez letu, karta se v slotu objeví rovnou (teleport)
        val draggedDiscard = lastCardAction == CardAction.DISCARDED && c.id in flight.pinnedSources
        if (from == null || to == null || draggedDiscard) {
            flight.landedPlayerCardId = c.id
            return@LaunchedEffect
        }
        flight.flying = FlightJob(c, from, to, flight.nextId())
    }

    // ── Ghost efekt: moje karty spálené/ukradené soupeřem se rozplynou v ruce ──
    // (pozice z flight.sources – jen karty, které byly vidět v ruce, ne z balíčku)
    // Zpracovávají se VŠECHNY nové záznamy najednou – více ztrát v jednom framu
    // (Spálená knihovna = 2 spálení) by jinak ukázalo jen poslední ghost.
    var lossSeenCount by remember { mutableStateOf(lostToOpponent.size) }
    LaunchedEffect(lostToOpponent) {
        if (lostToOpponent.size < lossSeenCount) {
            // Nová hra vyprázdnila seznam → resetuj počítadlo
            lossSeenCount = lostToOpponent.size
            return@LaunchedEffect
        }
        val newEntries = lostToOpponent.take(lostToOpponent.size - lossSeenCount)
        lossSeenCount = lostToOpponent.size
        // Nejstarší první, ať ghosty naskočí ve stejném pořadí jako ztráty
        for (entry in newEntries.asReversed()) {
            if (entry.action == CardAction.BURNED || entry.action == CardAction.STOLEN) {
                flight.sources[entry.card.id]?.let { rect ->
                    flight.spawnLoss(entry.card, null, entry.action, rect)
                }
            }
        }
    }

    // ── Likvidace: karta shoří u balíčku, ze kterého byla spálena ──
    val deckBurns by vm.deckBurns
    BurnFromDeck(deckBurns, flight)

    val battleFx = rememberBattleFx()
    battleFx?.onlineTurnLead = true
    CompositionLocalProvider(LocalFlightOverlay provides flight, LocalBattleFx provides battleFx) {
    Box(modifier = Modifier.fillMaxSize()) {

        // ── Pozadí – stejné jako offline hra ─────────────────────────────────
        Image(
            painter            = rememberNativePainter(R.drawable.bg_game),
            contentDescription = null,
            modifier           = Modifier.fillMaxSize(),
            contentScale       = ContentScale.Crop
        )
        Box(Modifier.fillMaxSize().background(Color(0x88000000)))

        // Rozložení „Aréna“ (Nastavení → Bojiště) – stejné jako offline, navíc odpočty u portrétů
        val arenaUi = GameSettings.arenaLayout
        if (arenaUi) {
            val viewingOppHand = isGameOver && showOppHand
            val myTurn         = canAct && !isGameOver
            OnlineArena(
                gs = gs, myPs = myPs, oppPs = oppPs, flight = flight, battleFx = battleFx,
                displayHand = if (viewingOppHand) oppPs.hand else myPs.hand,
                handOwner   = if (viewingOppHand) oppPs else myPs,
                handOpp     = if (viewingOppHand) myPs else oppPs,
                viewingOppHand = viewingOppHand, myTurn = myTurn, isGameOver = isGameOver,
                isComboTurn = isComboTurn && !isGameOver,
                opponentName = opponentName, opponentAvatar = matchInfo?.opponentAvatar ?: "enemy_icon_1",
                // Skutečný prapor soupeře ze serveru; bez něj (starší server) vylosovaný podle jména
                opponentBanner = remember(opponentName, matchInfo?.opponentBannerSkin) { matchInfo?.opponentBannerSkin ?: opponentBannerSkin(opponentName) },
                oppCardBack = cardBackSkinDrawable(matchInfo?.opponentCardBackSkin ?: "card_back_frame"),
                playerPassives = playerPassives, opponentPassives = opponentPassives,
                myTimer = timerText(isMe = true) to timerColor(isMe = true), oppTimer = timerText(isMe = false) to timerColor(isMe = false),
                showOppHand = showOppHand,
                onToggleHand = { showOppHand = !showOppHand },
                onMenu = { if (reviewMode) onShowResult() else showMenu = true },
                onLog  = { showLog = !showLog },
                onMyStats = { statsForMe = true }, onOppStats = { statsForMe = false },
                onPlay = { vm.playCard(it.id) }, onDiscard = { vm.discardCard(it.id) },
                onEndTurn = { if (gs.myState.deckSize == 0 && gs.oppState.deckSize == 0) vm.skipTurn() else vm.endTurn() },
                onPreview = { card -> if (card.id != "__dummy__") cardPreview = card }
            ) {
                NewBattlefield(
                    opponentBanner        = matchInfo?.opponentBannerSkin ?: opponentBannerSkin(opponentName),
                    animateDraws          = !isGameOver,
                    playerState           = myPs,
                    aiState               = oppPs,
                    lastCard              = lastCard,
                    lastCardAction        = lastCardAction,
                    lastCardIsPlayer      = lastCardByMe,
                    modifier              = Modifier.fillMaxSize(),
                    revealedAiCard        = if (oppPlayedFromHand) lastCard else null,
                    revealedAiCardIdx     = if (oppPlayedFromHand) gs.oppState.lastPlayedIdx else null,
                    oppLossQueue          = oppHandLoss,
                    playerWinTarget       = gs.myWinTarget,
                    aiWinTarget           = gs.oppWinTarget,
                    playerMaxHand         = gs.myState.maxHandSize,
                    aiMaxHand             = gs.oppState.maxHandSize,
                    opponentCardBackResId = cardBackSkinDrawable(matchInfo?.opponentCardBackSkin ?: "card_back_frame"),
                    playerCastleResId     = playerCastleSet().castleRes,
                    opponentCastleResId   = castleSetOf(matchInfo?.opponentCastleSkin).castleRes,
                    playerWallResId       = playerCastleSet().wallRes,
                    opponentWallResId     = castleSetOf(matchInfo?.opponentCastleSkin).wallRes,
                    backgroundResId       = vm.battleBackgroundResId.value,
                    arena                 = true
                )
            }
        } else
        Column(modifier = Modifier.fillMaxSize()) {

            // ── Separátor – horní okraj obrazovky (oddělení od letterbox pruhu) ──
            Image(
                painter            = painterResource(R.drawable.bg_separator),
                contentDescription = null,
                modifier           = Modifier.fillMaxWidth().zIndex(1f),
                contentScale       = ContentScale.FillWidth
            )

            // ── Top bar ───────────────────────────────────────────────────────
            NewTopBar(
                playerDeckSize   = myPs.deck.size,
                aiDeckSize       = oppPs.deck.size,
                opponentCardBackResId = cardBackSkinDrawable(matchInfo?.opponentCardBackSkin ?: "card_back_frame"),
                isPlayerTurn     = gs.isMyTurn,
                isComboTurn      = isComboTurn,
                currentTurn      = gs.turnNumber,
                playerLabel      = PlayerProfileManager.profile?.name   ?: LocalStrings.current.lbPlayer,
                playerAvatar     = PlayerProfileManager.profile?.avatar ?: "player_icon_1",
                playerLevel      = PlayerProfileManager.profile?.level  ?: -1,
                opponentLabel    = opponentName,
                opponentAvatar   = matchInfo?.opponentAvatar ?: "enemy_icon_1",
                opponentLevel    = matchInfo?.opponentLevel  ?: -1,
                onMenu           = { if (reviewMode) onShowResult() else showMenu = true },
                playerTimerText  = timerText(isMe = true),
                playerTimerColor = timerColor(isMe = true),
                oppTimerText     = timerText(isMe = false),
                oppTimerColor    = timerColor(isMe = false),
                playerPassives   = playerPassives,
                aiPassives       = opponentPassives,
                playerAuras      = myPs.auras.toList(),
                aiAuras          = oppPs.auras.toList(),
                onPlayerAvatarClick   = { statsForMe = true },
                onOpponentAvatarClick = { statsForMe = false }
            )

            // ── Separátor – dolní okraj top baru ─────────────────────────────
            Image(
                painter            = painterResource(R.drawable.bg_separator),
                contentDescription = null,
                modifier           = Modifier.fillMaxWidth().zIndex(1f),
                contentScale       = ContentScale.FillWidth
            )

            // ── Hlavní řada: zdroje + bojiště ────────────────────────────────
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {

                // ── Levý panel: moje zdroje ──────────────────────────────────
                NewResourcePanel(
                    playerState = myPs,
                    isAi        = false,
                    modifier    = Modifier.fillMaxHeight().width(135.dp),
                    bottomSlot  = {
                        NewPanelButton(
                            label   = "Log",
                            color   = OgGold,
                            active  = true,
                            onClick = { SoundManager.playMenuTap(); showLog = !showLog }
                        )
                    }
                )

                // ── Bojiště ───────────────────────────────────────────────────
                NewBattlefield(
                    opponentBanner        = matchInfo?.opponentBannerSkin ?: opponentBannerSkin(opponentName),
                    animateDraws          = !isGameOver,
                    playerState           = myPs,
                    aiState               = oppPs,
                    lastCard              = lastCard,
                    lastCardAction        = lastCardAction,
                    lastCardIsPlayer      = lastCardByMe,
                    modifier              = Modifier.fillMaxHeight().weight(1f),
                    // V soupeřově ruce se odkrývá jen karta, kterou ON zahrál nebo zahodil.
                    // Moje karta, kterou mi spálil/ukradl (Spálená knihovna…), má také
                    // lastCardByMe = false, ale z jeho ruky nevyšla – dřív se odkryla na místě
                    // jeho zahrané karty, jako by ji zahrál on.
                    revealedAiCard        = if (oppPlayedFromHand) lastCard else null,
                    revealedAiCardIdx     = if (oppPlayedFromHand) gs.oppState.lastPlayedIdx else null,
                    oppLossQueue          = oppHandLoss,
                    playerWinTarget       = gs.myWinTarget,
                    aiWinTarget           = gs.oppWinTarget,
                    playerMaxHand         = gs.myState.maxHandSize,
                    aiMaxHand             = gs.oppState.maxHandSize,
                    opponentCardBackResId = cardBackSkinDrawable(
                        matchInfo?.opponentCardBackSkin ?: "card_back_frame"
                    ),
                    playerCastleResId     = playerCastleSet().castleRes,
                    opponentCastleResId   = castleSetOf(matchInfo?.opponentCastleSkin).castleRes,
                    playerWallResId       = playerCastleSet().wallRes,
                    // Hradba patří k hradu (set) – starší klient může poslat jinou kombinaci
                    opponentWallResId     = castleSetOf(matchInfo?.opponentCastleSkin).wallRes,
                    backgroundResId       = vm.battleBackgroundResId.value
                )

                // ── Pravý panel: zdroje soupeře ───────────────────────────────
                NewResourcePanel(
                    playerState = oppPs,
                    isAi        = true,
                    modifier    = Modifier.fillMaxHeight().width(135.dp),
                    bottomSlot  = {
                        if (isGameOver) {
                            // Review mód: toggle soupeřovy ruky
                            NewPanelButton(
                                label   = if (showOppHand) LocalStrings.current.viewMyHand else LocalStrings.current.viewOpponentHand,
                                color   = if (showOppHand) OgTealLight else OgGold,
                                active  = true,
                                onClick = { SoundManager.playMenuTap(); showOppHand = !showOppHand }
                            )
                        } else {
                            val s = LocalStrings.current
                            val isGameEnding = gs.isMyTurn
                                && gs.myState.deckSize == 0 && gs.oppState.deckSize == 0
                            val btnColor = when {
                                isGameEnding -> OgChaosOrange
                                gs.isMyTurn  -> OgTealLight
                                else         -> OgTextMuted.copy(alpha = 0.35f)
                            }
                            val btnGlow = when {
                                !gs.isMyTurn -> null
                                isGameEnding -> Crimson
                                else         -> TealLight   // stejná barva jako popisek tlačítka a „Váš tah"
                            }
                            NewPanelButton(
                                label     = when {
                                    isGameEnding -> s.endGame
                                    isComboTurn  -> s.endCombo
                                    gs.isMyTurn  -> s.endTurn
                                    else         -> s.waitingTurn
                                },
                                color     = btnColor,
                                active    = canAct,
                                glowColor = btnGlow,
                                onClick   = if (canAct) {
                                    {
                                        SoundManager.playMenuTap()
                                        if (gs.myState.deckSize == 0 && gs.oppState.deckSize == 0)
                                            vm.skipTurn()
                                        else
                                            vm.endTurn()
                                    }
                                } else null
                            )
                        }
                    }
                )
            }

            // ── Separátor – horní okraj prostoru karet ───────────────────────
            Image(
                painter            = painterResource(R.drawable.bg_separator),
                contentDescription = null,
                modifier           = Modifier.fillMaxWidth().zIndex(1f),
                contentScale       = ContentScale.FillWidth
            )

            // ── Ruka ──────────────────────────────────────────────────────────
            // V review módu: zobraz soupeřovu ruku (skryté karty – dummy); jinak moji
            val viewingOppHand = isGameOver && showOppHand
            val displayHand = if (viewingOppHand) oppPs.hand else myPs.hand
            // Review soupeřovy ruky: podmínky (✓/✗), dostupnost i X-náhled se musí
            // vyhodnocovat z pohledu VLASTNÍKA ruky (soupeře), ne hráče
            val handOwner = if (viewingOppHand) oppPs else myPs
            val handOpp   = if (viewingOppHand) myPs else oppPs
            HandPanel(
                hand             = displayHand,
                isPlayerTurn     = canAct && !isGameOver,
                isComboTurn      = isComboTurn && !isGameOver,
                playerResources  = handOwner.resources,
                onPlayCard       = { card -> vm.playCard(card.id) },
                onDiscardCard    = { card -> vm.discardCard(card.id) },
                onWait           = { /* noop */ },
                onEndTurn        = { vm.endTurn() },
                showHeader       = false,
                playerWallHp     = handOwner.wallHP,
                playerCastleHp   = handOwner.castleHP,
                oppResources     = handOpp.resources,
                oppWallHp        = handOpp.wallHP,
                onLongPressCard  = { card -> if (card.id != "__dummy__") cardPreview = card },
                deck             = handOwner.deck,
                animateDraws     = !isGameOver,   // review mód: přepínání rukou bez příletu
                canDiscard       = !gs.myState.discardUsed,   // zahození jen 1× za kolo (server autoritativní)
                // Pevná výška ruky – zabrání posunu lišty, když je ruka prázdná
                modifier         = Modifier.fillMaxWidth().height(152.dp)
                                           .paint(
                                               painterResource(R.drawable.hand_background),
                                               contentScale = ContentScale.Crop
                                           )
            )
        }

        // Efekty karet nad bojištěm a panely, pruh ruky dole zůstává volný
        if (!arenaUi) BattleFxLayer(battleFx, handBand = 152.dp)
        BattleFxTopLayer(battleFx)

        // ── Game-end delay (1s): blokuje veškerý vstup hráče ─────────────────
        val gameEndPending by vm.gameEndPending
        if (gameEndPending) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                    .changes.forEach { it.consume() }
                            }
                        }
                    }
            )
        }

        // Náhled karty (long press) – kreslí se nad hrou, ale pod letem
        cardPreview?.let { card ->
            CardFullPreviewOverlay(
                card      = card,
                onDismiss = { cardPreview = null },
                xPreview  = cardPreviewInput(card, myPs.resources)
            )
        }

        // Letící karta (hráčova) – nad vším ostatním v Boxu
        FlightOverlayBox(flight)
    }

    // ── Menu dialog ───────────────────────────────────────────────────────────
    if (showMenu) {
        GameDialog(onDismissRequest = { showMenu = false }) {
            DialogPanel(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogTitle("Menu", fontSize = 22.sp)
                Spacer(Modifier.height(2.dp))
                Text(
                    LocalStrings.current.onlineSurrenderMsg,
                    color = DialogTextMuted, fontSize = 13.sp, textAlign = TextAlign.Center
                )
                HorizontalDivider(color = TextMuted.copy(alpha = 0.3f))
                ForgedButton(
                    text     = LocalStrings.current.settings.uppercase(),
                    modifier = Modifier.width(240.dp).height(40.dp),
                    fontSize = 15.sp,
                    iron     = true,
                    onClick  = { showMenu = false; showSettings = true }
                )
                HorizontalDivider(color = TextMuted.copy(alpha = 0.2f))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PlainButton(
                        text      = LocalStrings.current.stay,
                        buttonRes = R.drawable.button_bronze,
                        textColor = BronzeButtonText,
                        fontSize  = 13.sp,
                        paddingH  = 20.dp,
                        paddingV  = 8.dp,
                        onClick   = { SoundManager.playMenuTap(); showMenu = false }
                    )
                    PlainButton(
                        text      = LocalStrings.current.surrender,
                        buttonRes = R.drawable.button_iron,
                        textColor = HpRed,
                        fontSize  = 13.sp,
                        paddingH  = 20.dp,
                        paddingV  = 8.dp,
                        onClick   = { SoundManager.playMenuTap(); showMenu = false; vm.forfeit() }
                    )
                }
            }
        }
    }

    // ── Log overlay ───────────────────────────────────────────────────────────
    if (showLog) {
        LogOverlay(
            log             = gameLog,
            onDismiss       = { showLog = false },
            lostCards       = lostToOpponent,
            onShowLostCards = { showLostCards = true }
        )
    }

    // ── Spálené & ukradené karty ──────────────────────────────────────────────
    if (showLostCards) {
        LostCardsOverlay(
            lostCards = lostToOpponent,
            onDismiss = { showLostCards = false }
        )
    }

    // ── Statistiky hráče (klepnutí na avatar v horní liště) ───────────────────
    statsForMe?.let { me ->
        val s = LocalStrings.current
        val modeLabel = if (matchInfo?.mode == "super_random") s.mpSuperRandom else s.mpQuickMatch
        if (me) {
            OnlinePlayerStatsOverlay(
                name      = PlayerProfileManager.profile?.name ?: s.lbPlayer,
                avatar    = PlayerProfileManager.profile?.avatar ?: "player_icon_1",
                level     = PlayerProfileManager.profile?.level ?: -1,
                isMe      = true,
                modeLabel = modeLabel,
                rating    = vm.myRating.value,
                stats     = matchInfo?.myStats,
                abilities = playerPassives,
                onDismiss = { statsForMe = null }
            )
        } else {
            OnlinePlayerStatsOverlay(
                name      = opponentName,
                avatar    = matchInfo?.opponentAvatar ?: "enemy_icon_1",
                level     = matchInfo?.opponentLevel ?: -1,
                isMe      = false,
                modeLabel = modeLabel,
                rating    = vm.opponentRating.value,
                stats     = matchInfo?.opponentStats,
                abilities = opponentPassives,
                onDismiss = { statsForMe = null }
            )
        }
    }

    // ── Nastavení overlay ─────────────────────────────────────────────────────
    if (showSettings) {
        SettingsScreen(onBack = { showSettings = false })
    }
    } // CompositionLocalProvider
}

// ─── Mulligan vrstva ──────────────────────────────────────────────────────────

@Composable
private fun OnlineMulliganLayer(
    vm: OnlineLobbyViewModel,
    startHandoff: Boolean = false,
    onFinished: () -> Unit = {}
) {
    val hand         by vm.mulliganHand
    val selected     by vm.mulliganSelected
    val submitted    by vm.mulliganSubmitted
    val oppDone      by vm.opponentMulliganDone
    val matchInfo    by vm.matchInfo
    val secondsLeft  by vm.mulliganSecondsLeft

    // goesFirst = true pokud jsme strana A (první hráč)
    val goesFirst: Boolean? = when {
        !submitted                              -> null     // ještě jsme neodeslali
        submitted && oppDone                    -> matchInfo?.side == "A"
        else                                    -> null
    }

    // Po odeslání běží stejný odpočet dál – oba klienti ho startují ze stejného
    // serverového deadlinu, takže zbývající sekundy = čas, který má soupeř na
    // rozhodnutí. Jakmile soupeř potvrdí, čeká se už jen na GAME_STATE → skryj.
    val waitingSecondsLeft = secondsLeft.takeIf { submitted && !oppDone }

    MulliganOverlay(
        hand        = hand,
        selectedIds = selected,
        submitted   = submitted,
        goesFirst   = goesFirst,
        secondsLeft = secondsLeft,
        waitingSecondsLeft = waitingSecondsLeft,
        onToggle    = { if (!submitted) { SoundManager.playDeckSelect(); vm.toggleMulligan(it) } },
        onConfirm   = { SoundManager.playMenuTap(); vm.confirmMulligan() },
        onSkip      = { SoundManager.playMenuTap(); vm.skipMulligan() },
        onFinished  = onFinished,
        startHandoff = startHandoff
    )
}

// ─── Game Over overlay ────────────────────────────────────────────────────────

@Composable
private fun OnlineGameOverOverlay(
    vm: OnlineLobbyViewModel,
    onBack: () -> Unit,
    onReview: () -> Unit = {}
) {
    val result       by vm.gameResult
    val ratingChange by vm.ratingChange
    val newRating    by vm.newRating
    val wasSuperRandom = vm.isSuperRandom.value

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.75f))
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        DialogPanel(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .padding(horizontal = 24.dp, vertical = 6.dp),
            bottomPadding = 18.dp,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Nadpis výsledku stejně jako v kampani (Cinzel + přechod), bez ikon
            val (gradient, headline, subline) = when {
                result == null            -> Triple(TitleSilver, LocalStrings.current.onlineGameOver, "")
                result!!.winner == "DRAW_BOTH_DEAD" -> Triple(TitleSilver, LocalStrings.current.onlineDraw, LocalStrings.current.resultBothDead)
                result!!.winner == "DRAW" -> Triple(TitleSilver, LocalStrings.current.onlineDraw, LocalStrings.current.onlineDrawEqual)
                result!!.youWin           -> Triple(TitleGold, LocalStrings.current.onlineVictory, LocalStrings.current.onlineYouBeat.format(vm.matchInfo.value?.opponentName ?: LocalStrings.current.opponentAcc))
                else                      -> Triple(TitleBlood, LocalStrings.current.onlineDefeat, LocalStrings.current.onlineWinnerWon.format(result!!.winnerName ?: LocalStrings.current.opponentDefault))
            }
            DialogTitle(headline, fontSize = 24.sp, gradient = gradient)
            if (subline.isNotEmpty()) {
                // Světlý text se stínem – šedý (OgTextMuted) na tmavé desce skoro nebyl vidět
                Text(
                    text       = subline,
                    color      = ObsText,
                    fontSize   = 13.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    textAlign  = TextAlign.Center,
                    style      = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, androidx.compose.ui.geometry.Offset(0f, 1.5f), 4f))
                )
            }

            // Rating změna
            if (ratingChange != null && newRating != null) {
                val deltaStr = if (ratingChange!! >= 0) "+$ratingChange" else "$ratingChange"
                val deltaColor = when {
                    ratingChange!! > 0 -> Color(0xFF4CAF50)
                    ratingChange!! < 0 -> Color(0xFFCF4A4A)
                    else               -> Color(0xFF7A6E5F)
                }
                androidx.compose.foundation.layout.Row(
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
                    verticalAlignment     = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Image(painterResource(R.drawable.star_icon), contentDescription = null, modifier = androidx.compose.ui.Modifier.size(14.dp))
                    Text(
                        "Rating: $newRating",
                        color    = OgGold,
                        fontSize = 12.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                    Text(
                        "($deltaStr)",
                        color    = deltaColor,
                        fontSize = 12.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            ForgedButton(
                text     = LocalStrings.current.resultPlayAgain.uppercase(),
                modifier = Modifier.fillMaxWidth(0.85f).height(40.dp),
                fontSize = 16.sp,
                glow     = true,
                onClick  = {
                    vm.returnToLobby()
                    vm.joinQueue(superRandom = wasSuperRandom)
                }
            )
            Spacer(Modifier.height(2.dp))
            ForgedButton(
                text     = LocalStrings.current.onlineBackToLobby.uppercase(),
                modifier = Modifier.fillMaxWidth(0.85f).height(40.dp),
                fontSize = 14.sp,
                iron     = true,
                onClick  = { vm.returnToLobby() }
            )
            ForgedButton(
                text     = LocalStrings.current.inspectGame.uppercase(),
                modifier = Modifier.fillMaxWidth(0.85f).height(40.dp),
                fontSize = 14.sp,
                iron     = true,
                onClick  = { onReview() }
            )
            ForgedButton(
                text     = LocalStrings.current.leave.uppercase(),
                modifier = Modifier.fillMaxWidth(0.85f).height(40.dp),
                fontSize = 14.sp,
                iron     = true,
                onClick  = { vm.disconnect(); onBack() }
            )
        }
    }
}

// ─── Rozložení „Aréna“ online ─────────────────────────────────────────────────

/** Bojiště v rozložení Aréna (viz GameScreen). [field] = NewBattlefield přes celou obrazovku. */
@Composable
private fun OnlineArena(
    gs: OnlineGameState, myPs: PlayerState, oppPs: PlayerState, flight: FlightOverlayState, battleFx: BattleFxHost,
    displayHand: List<Card>, handOwner: PlayerState, handOpp: PlayerState,
    viewingOppHand: Boolean, myTurn: Boolean, isGameOver: Boolean, isComboTurn: Boolean,
    opponentName: String, opponentAvatar: String, opponentBanner: String, oppCardBack: Int,
    playerPassives: List<PassiveAbility>, opponentPassives: List<PassiveAbility>,
    myTimer: Pair<String, Color>, oppTimer: Pair<String, Color>,
    showOppHand: Boolean,
    onToggleHand: () -> Unit, onMenu: () -> Unit, onLog: () -> Unit,
    onMyStats: () -> Unit, onOppStats: () -> Unit,
    onPlay: (Card) -> Unit, onDiscard: (Card) -> Unit, onEndTurn: () -> Unit, onPreview: (Card) -> Unit,
    field: @Composable () -> Unit
) {
    val s = LocalStrings.current
    var handZoom by remember { mutableStateOf(false) }
    var handFocus by remember { mutableStateOf<String?>(null) }
    var cardTouched by remember { mutableStateOf(false) }
    val dragging by remember(flight) { androidx.compose.runtime.derivedStateOf { flight.dragGhost != null } }
    val dragCard by remember(flight) { androidx.compose.runtime.derivedStateOf { flight.dragGhost?.card } }
    LaunchedEffect(dragging) { if (dragging) { handZoom = false; handFocus = null } }
    // „Váš tah“ jednou za kolo
    var turnBanner by remember { mutableStateOf(0) }
    var bannerTurn by remember { mutableStateOf(-1) }
    LaunchedEffect(myTurn, gs.turnNumber) {
        if (myTurn && gs.turnNumber != bannerTurn) { bannerTurn = gs.turnNumber; turnBanner++ }
    }
    val noMoves = myTurn && myPs.hand.none { c -> c.isXCost || (myPs.resources[c.costType] ?: 0) >= c.effectiveCost }
    Box(
        Modifier
            .fillMaxSize()
            // Klepnutí mimo ruku = oddálit (jen sleduje, nic nekonzumuje – viz GameScreen)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        var ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        val down = ev.changes.firstOrNull { it.pressed && !it.previousPressed } ?: continue
                        cardTouched = false
                        var moved = false
                        while (true) {
                            ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if ((ch.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                            if (!ch.pressed) {
                                if (!moved && !cardTouched && ch.uptimeMillis - down.uptimeMillis < 350) { handZoom = false; handFocus = null }
                                break
                            }
                        }
                    }
                }
            }
    ) {
        field()
        Box(
            Modifier.fillMaxSize().background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.5f), 0.24f to Color.Transparent,
                    0.66f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f)
                )
            )
        )
        Image(
            painter            = painterResource(R.drawable.arena_stone_edge),
            contentDescription = null,
            modifier           = Modifier.align(Alignment.BottomCenter).fillMaxWidth().offset(y = 14.dp),
            contentScale       = ContentScale.FillWidth
        )
        ArenaPlayerCorner(
            state = myPs,
            avatar = PlayerProfileManager.profile?.avatar ?: "player_icon_1",
            name = PlayerProfileManager.profile?.name ?: s.lbPlayer,
            active = myTurn,
            deckSize = myPs.deck.size, maxHand = gs.myState.maxHandSize, passives = playerPassives,
            inspected = if (viewingOppHand) null
                        else dragCard ?: handFocus?.takeIf { handZoom }?.let { k -> displayHand.firstOrNull { it.id == k.substringBefore("#dup") } },
            modifier = Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 10.dp)
        )
        ArenaOpponentCorner(
            state = oppPs, avatar = opponentAvatar, name = opponentName,
            active = !isGameOver && !gs.isMyTurn,
            deckSize = oppPs.deck.size, maxHand = gs.oppState.maxHandSize, cardBackResId = oppCardBack,
            passives = opponentPassives, bannerSkin = opponentBanner,
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 10.dp, top = 10.dp)
        )
        // Klepnutí na portrét = statistiky hráče; pod jménem odpočet
        for (me in listOf(true, false)) {
            val at = if (me) Alignment.TopStart else Alignment.TopEnd
            val timer = if (me) myTimer else oppTimer
            Column(
                Modifier.align(at).padding(top = 8.dp).width(94.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier.size(76.dp).clickable(
                        remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null
                    ) { SoundManager.playMenuTap(); if (me) onMyStats() else onOppStats() }
                )
                if (!isGameOver) Text(
                    timer.first,
                    style = androidx.compose.ui.text.TextStyle(
                        color = timer.second, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum",
                        shadow = androidx.compose.ui.graphics.Shadow(Color.Black, androidx.compose.ui.geometry.Offset(0f, 2f), 6f)
                    ),
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.62f), androidx.compose.foundation.shape.RoundedCornerShape(5.dp))
                        .padding(horizontal = 8.dp, vertical = 1.dp)
                )
            }
        }
        ArenaMenuButtons(onMenu = onMenu, onLog = onLog, modifier = Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 14.dp))
        if (isGameOver) ArenaEndTurnButton(
            label = if (showOppHand) s.viewMyHand else s.viewOpponentHand, round = null, active = true, glow = OgGold,
            onClick = onToggleHand,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 4.dp)
        ) else {
            val ending = myTurn && gs.myState.deckSize == 0 && gs.oppState.deckSize == 0
            ArenaEndTurnButton(
                label = when {
                    ending      -> s.endGame
                    isComboTurn -> s.endCombo
                    myTurn      -> s.endTurn
                    else        -> s.opponentTurn
                },
                round = "${s.round} ${gs.turnNumber}", active = myTurn,
                glow = if (isComboTurn) OgChaosOrange else OgGold, hint = noMoves,
                onClick = if (myTurn) onEndTurn else null,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 4.dp)
            )
        }
        ArenaTurnBanner(trigger = turnBanner, text = s.yourTurn, modifier = Modifier.align(Alignment.TopCenter).offset(y = 132.dp))
        BattleFxLayer(battleFx)
        ArenaHand(
            hand = displayHand, isPlayerTurn = myTurn, playerResources = handOwner.resources,
            onPlayCard = onPlay, onDiscardCard = onDiscard,
            playerWallHp = handOwner.wallHP, playerCastleHp = handOwner.castleHP, oppResources = handOpp.resources, oppWallHp = handOpp.wallHP,
            lastPlayedType = handOwner.lastPlayedType,
            onLongPressCard = onPreview,
            animateDraws = !isGameOver, deck = handOwner.deck,
            canDiscard = !gs.myState.discardUsed,
            zoomed = handZoom, focusKey = handFocus,
            onPressCard = { cardTouched = true; if (handZoom) handFocus = it },
            onTapCard = { if (!handZoom) { handZoom = true; handFocus = null } else handFocus = it },
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(ARENA_HAND_BOX)
        )
        ArenaDragHints(canDiscard = !gs.myState.discardUsed)
    }
}
