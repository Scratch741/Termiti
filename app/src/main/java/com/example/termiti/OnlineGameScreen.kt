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
        damageMalusTurn  = (-damageBonus).coerceAtLeast(0),
        uniqueDeckHint   = uniqueDeck,
        fatigueOn        = fatigueOn,
        fatigue          = fatigue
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
        val draw = r.winner == "DRAW" || r.winner == "DRAW_BOTH_DEAD"
        if (PlayerProfileManager.alreadyRewarded(r.gameId)) { vm.ackResult(r.gameId); return@LaunchedEffect }
        when {
            draw     -> Unit
            r.youWin -> SoundManager.playWin()
            else     -> SoundManager.playLose()
        }
        // Přátelský zápas: žádné odměny, statistiky ani úkoly – dva hráči by si je mohli navzájem nahrávat
        if (!r.friendly && vm.matchInfo.value?.friendly != true)
            PlayerProfileManager.recordGameResult(win = r.youWin, online = true, draw = draw, gameId = r.gameId,
                mode = if (vm.matchInfo.value?.mode == MODE_SUPER_RANDOM) MODE_SUPER_RANDOM else MODE_CONSTRUCTED)
        vm.ackResult(r.gameId)   // až po uložení odměny: do té doby server výsledek drží
    }

    val isReconnecting          by vm.isReconnecting
    val onlinePendingDecision   by vm.onlinePendingDecision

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
                onChoice         = { vm.resolveOnlineDecision(it) },
                onResourceChoice = { type, amount -> vm.resolveOnlineResourceDecision(type, amount) }
            )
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
                        .forgedPanel()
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
                    Text(LocalStrings.current.onlineReconnecting, style = obsLabelStyle(13.sp, ObsText))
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
    // … a stejně tak Únava, která ještě nedopadla
    val tired by vm.fatigueShown
    val myPs  = gs.myState.toPlayerState().also { it.castleHP += bombs.first * vm.bombDamage + fatigueOwed(tired.first, gs.myState.fatigue); it.fatigue = minOf(it.fatigue, tired.first) }
    CardPreview.resources = myPs.resources; CardPreview.discard = gs.myState.discardSize; CardPreview.wall = myPs.wallHP
    CardPreview.attacks = myPs.attackCardsThisTurn; CardPreview.dmgBonus = myPs.attackBonus - myPs.damageMalus
    CardPreview.boost = myPs.attackBoosts()
    // Moje karty: vše, co mi prošlo rukou (zahrané a zahozené Kostlivce ukazuje i odhazovací balíček posílené)
    val myCardIds = remember(matchInfo?.gameId) { HashSet<String>() }
    gs.myState.hand.forEach { myCardIds.add(it.id) }
    CardPreview.boostIds = myCardIds
    val oppPs = gs.oppState.toPlayerState(oppHandSize = gs.oppState.handSize).also { it.castleHP += bombs.second * vm.bombDamage + fatigueOwed(tired.second, gs.oppState.fatigue); it.fatigue = minOf(it.fatigue, tired.second) }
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
    // Karta musí být z tohoto kola: když soupeř tah přeskočí, je poslední karta pořád moje minulá.
    val handLocked by vm.handLocked
    // Smí hrát teď: na tahu, tah nekončí (mezistav po poslední kartě) a nečeká se na odpověď na kartu
    val endSent by vm.endTurnSent   // konec tahu odeslán: tlačítko i ruka zhasnou hned, i když ještě běží animace
    val canAct = gs.isMyTurn && !gs.turnEnding && !handLocked && !endSent
    // Ukončit tah jde i během čekání na odpověď na kartu – ta může stát ve frontě za animacemi
    val canEnd = gs.isMyTurn && !gs.turnEnding && !endSent
    val isComboTurn = canEnd && vm.myLastPlayTurn.value == gs.turnNumber
    val oppPlayedFromHand = !lastCardByMe &&
        (lastCardAction == CardAction.PLAYED || lastCardAction == CardAction.DISCARDED)

    var showLog        by remember { mutableStateOf(false) }
    var showEmotes     by remember { mutableStateOf(false) }
    var showLostCards  by remember { mutableStateOf(false) }
    /** Statistiky hráče z klepnutí na avatar: true = já, false = soupeř, null = zavřeno. */
    var statsForMe     by remember { mutableStateOf<Boolean?>(null) }
    var showMenu       by remember { mutableStateOf(false) }
    var showSettings   by remember { mutableStateOf(false) }
    var showOppHand by remember { mutableStateOf(false) }
    var cardPreview by remember { mutableStateOf<Card?>(null) }
    var pilePreview by remember { mutableStateOf<List<Card>?>(null) }
    // Systémové Zpět: zavře otevřený panel, jinak otevře menu zápasu – nikdy neukončí spojení
    androidx.activity.compose.BackHandler {
        when {
            showSettings        -> showSettings = false
            cardPreview != null -> cardPreview = null
            pilePreview != null -> pilePreview = null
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

    val (myClock, oppClock) = gs.clocks(nowMs)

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
    battleFx.deciding = { mine -> if (mine) vm.decisionOpen else vm.oppDeciding.value }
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

        val viewingOppHand = isGameOver && showOppHand
        val myTurn         = canAct && !isGameOver
        OnlineArena(
            gs = gs, myPs = myPs, oppPs = oppPs, flight = flight, battleFx = battleFx,
            displayHand = if (viewingOppHand) oppPs.hand else myPs.hand,
            handOwner   = if (viewingOppHand) oppPs else myPs,
            handOpp     = if (viewingOppHand) myPs else oppPs,
            viewingOppHand = viewingOppHand, myTurn = myTurn, canEnd = canEnd && !isGameOver, isGameOver = isGameOver,
            isComboTurn = isComboTurn && !isGameOver,
            opponentName = opponentName, opponentAvatar = matchInfo?.opponentAvatar ?: "enemy_icon_1",
            // Skutečný prapor soupeře ze serveru; bez něj (starší server) vylosovaný podle jména
            opponentBanner = remember(opponentName, matchInfo?.opponentBannerSkin) { matchInfo?.opponentBannerSkin ?: opponentBannerSkin(opponentName) },
            oppCardBack = cardBackSkinDrawable(matchInfo?.opponentCardBackSkin ?: "card_back_frame"),
            playerPassives = playerPassives, opponentPassives = opponentPassives,
            myClock = myClock, oppClock = oppClock, oppAway = vm.oppAway.value,
            showOppHand = showOppHand,
            onToggleHand = { showOppHand = !showOppHand },
            onMenu = { if (reviewMode) onShowResult() else showMenu = true },
            onLog  = { showLog = !showLog },
            onMyStats = { if (gs.emotesSupported && !isGameOver) showEmotes = true else statsForMe = true }, onOppStats = { statsForMe = false },
            onPlay = { vm.playCard(it.id) }, onDiscard = { vm.discardCard(it.id) }, onHold = { id, mode -> if (!isGameOver) vm.holdCard(id, mode) },
            onEndTurn = { SoundManager.playMenuTap(); if (gs.myState.deckSize == 0 && gs.oppState.deckSize == 0) vm.skipTurn() else vm.endTurn() },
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
                oppFocus              = if (isGameOver) null else vm.oppFocus.value,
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
                arena                 = true,
                onInspectPile         = { SoundManager.playMenuTap(); pilePreview = it }
            )
        }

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

        pilePreview?.let { PilePreviewOverlay(it, onDismiss = { pilePreview = null }) }

        // Letící karta (hráčova) – nad vším ostatním v Boxu
        FlightOverlayBox(flight)
        FatigueOverlay(vm.fatigueDraw.value, flight, cardBackSkinDrawable(matchInfo?.opponentCardBackSkin ?: "card_back_frame"))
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
                ObsButton(
                    text     = LocalStrings.current.settings.uppercase(),
                    modifier = Modifier.width(240.dp).height(38.dp),
                    fontSize = 13.sp,
                    onClick  = { showMenu = false; showSettings = true }
                )
                HorizontalDivider(color = TextMuted.copy(alpha = 0.2f))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ObsButton(
                        text      = LocalStrings.current.stay,
                        modifier  = Modifier.widthIn(min = 114.dp).height(36.dp),
                        primary   = true,
                        fontSize  = 13.sp,
                        paddingH  = 20.dp,
                        onClick   = { showMenu = false }
                    )
                    ObsButton(
                        text      = LocalStrings.current.surrender,
                        modifier  = Modifier.widthIn(min = 114.dp).height(36.dp),
                        textColor = HpRed,
                        fontSize  = 13.sp,
                        paddingH  = 20.dp,
                        onClick   = { showMenu = false; vm.forfeit() }
                    )
                }
            }
        }
    }

    // ── Zprávy v zápase ───────────────────────────────────────────────────────
    EmoteBubbles(vm)
    if (showEmotes && !isGameOver) EmotePanel(vm, onStats = { showEmotes = false; statsForMe = true }) { showEmotes = false }
    val chatTurn = gs.isMyTurn && !isGameOver
    DisposableEffect(chatTurn) { FriendsLink.myTurn = chatTurn; onDispose { FriendsLink.myTurn = false } }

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
                bannerSkin = playerBannerSkin(),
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
                bannerSkin = matchInfo?.opponentBannerSkin ?: opponentBannerSkin(opponentName),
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
            .run { val st = rememberScrollState(); scrollRail(st, 0.dp).verticalScroll(st) },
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
                result!!.away && result!!.youWin -> Triple(TitleGold, LocalStrings.current.onlineVictory, LocalStrings.current.lobbyOpponentLeftWin)
                result!!.away             -> Triple(TitleBlood, LocalStrings.current.onlineDefeat, LocalStrings.current.onlineAwayLoss)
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
                        fontFamily = ObsNum, fontSize = 12.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                    Text(
                        "($deltaStr)",
                        color    = deltaColor,
                        fontFamily = ObsNum, fontSize = 12.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            val s      = LocalStrings.current
            val code   = vm.matchInfo.value?.opponentCode ?: 0
            val friend = FriendsLink.friends.firstOrNull { it.code == code }
            if (vm.matchInfo.value?.friendly == true) {
                Text(s.frUnrated, color = ObsText.copy(alpha = 0.85f), fontSize = 12.sp, textAlign = TextAlign.Center)
                ObsButton(
                    text     = s.frRematch.uppercase(),
                    modifier = Modifier.fillMaxWidth(0.85f).height(38.dp),
                    primary  = true,
                    enabled  = friend?.status == FriendStatus.ONLINE,
                    fontSize = 14.sp,
                    onClick  = { friend?.let { FriendsLink.invite(it, wasSuperRandom) } }
                )
            } else ObsButton(
                text     = s.resultPlayAgain.uppercase(),
                modifier = Modifier.fillMaxWidth(0.85f).height(38.dp),
                primary  = true,
                fontSize = 14.sp,
                onClick  = {
                    vm.returnToLobby()
                    vm.joinQueue(superRandom = wasSuperRandom)
                }
            )
            if (code > 0 && friend == null && FriendsLink.connected) {
                var asked by remember { mutableStateOf(false) }
                ObsButton(
                    text     = (if (asked) s.frRequestSent else s.frAdd).uppercase(),
                    modifier = Modifier.fillMaxWidth(0.85f).height(38.dp),
                    enabled  = !asked,
                    fontSize = 13.sp,
                    onClick  = { asked = true; FriendsLink.act("add", code) }
                )
            }
            Spacer(Modifier.height(2.dp))
            ObsButton(
                text     = LocalStrings.current.onlineBackToLobby.uppercase(),
                modifier = Modifier.fillMaxWidth(0.85f).height(38.dp),
                fontSize = 13.sp,
                onClick  = { vm.returnToLobby() }
            )
            ObsButton(
                text     = LocalStrings.current.inspectGame.uppercase(),
                modifier = Modifier.fillMaxWidth(0.85f).height(38.dp),
                fontSize = 13.sp,
                onClick  = { onReview() }
            )
            ObsButton(
                text     = LocalStrings.current.leave.uppercase(),
                modifier = Modifier.fillMaxWidth(0.85f).height(38.dp),
                fontSize = 13.sp,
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
    viewingOppHand: Boolean, myTurn: Boolean, canEnd: Boolean, isGameOver: Boolean, isComboTurn: Boolean,
    opponentName: String, opponentAvatar: String, opponentBanner: String, oppCardBack: Int,
    playerPassives: List<PassiveAbility>, opponentPassives: List<PassiveAbility>,
    myClock: PlayerClock, oppClock: PlayerClock, oppAway: OppAway?,
    showOppHand: Boolean,
    onToggleHand: () -> Unit, onMenu: () -> Unit, onLog: () -> Unit,
    onMyStats: () -> Unit, onOppStats: () -> Unit,
    onPlay: (Card) -> Unit, onDiscard: (Card) -> Unit, onHold: (String?, String) -> Unit, onEndTurn: () -> Unit, onPreview: (Card) -> Unit,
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
        ArenaStoneEdge()
        // Při mulliganu ještě nepřišel stav hry (receivedAt = 0)
        val showClock = !isGameOver && gs.receivedAt > 0L
        val away = if (isGameOver) null else oppAway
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
        // Prsten a medailonky s časem na portrétu; klepnutí na portrét = statistiky hráče, na můj během hry i rychlé zprávy soupeři
        for (me in listOf(true, false)) {
            val at = if (me) Alignment.TopStart else Alignment.TopEnd
            Box(Modifier.align(at).padding(start = 5.dp, end = 5.dp, top = 10.dp), contentAlignment = Alignment.TopCenter) {
                if (!me && away != null) AwayMark()
                if (showClock) PortraitClock(if (me) myClock else oppClock, me)
                Box(
                    Modifier.size(76.dp).clickable(
                        remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null
                    ) { SoundManager.playMenuTap(); if (me) onMyStats() else onOppStats() }
                )
            }
        }
        if (away != null) AwayPlate(away, Modifier.align(Alignment.TopEnd).padding(end = 4.dp, top = 94.dp))
        ArenaMenuButtons(onMenu = onMenu, onLog = onLog, modifier = Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 8.dp))
        if (isGameOver) ArenaEndTurnButton(
            label = if (showOppHand) s.viewMyHand else s.viewOpponentHand, active = true, glow = OgGold,
            onClick = onToggleHand,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 4.dp)
        ) else {
            val ending = canEnd && gs.passEndsGame
            ArenaEndTurnButton(
                label = when {
                    ending      -> s.endGame
                    isComboTurn -> s.endCombo
                    canEnd      -> s.endTurn
                    LocalBattleFx.current?.deciding?.invoke(false) == true -> s.opponentDeciding
                    else        -> s.opponentTurn
                },
                active = canEnd,
                glow = if (isComboTurn) OgChaosOrange else OgGold, hint = noMoves,
                onClick = if (canEnd) onEndTurn else null,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 4.dp)
            )
        }
        ArenaTurnBanner(trigger = turnBanner, text = s.yourTurn, modifier = Modifier.align(Alignment.TopCenter).offset(y = 132.dp))
        BattleFxLayer(battleFx)
        ArenaHand(
            hand = displayHand, isPlayerTurn = myTurn, playerResources = handOwner.resources,
            onPlayCard = onPlay, onDiscardCard = onDiscard,
            playerWallHp = handOwner.wallHP, playerCastleHp = handOwner.castleHP, oppResources = handOpp.resources, oppWallHp = handOpp.wallHP, oppCursed = handOpp.cursed, uniqueDeck = handOwner.uniqueDeck,
            lastPlayedType = handOwner.lastPlayedType,
            onLongPressCard = onPreview,
            animateDraws = !isGameOver, deck = handOwner.deck,
            maxHand = if (viewingOppHand) gs.oppState.maxHandSize else gs.myState.maxHandSize,
            canDiscard = !gs.myState.discardUsed,
            zoomed = handZoom, focusKey = handFocus,
            onPressCard = { cardTouched = true; if (handZoom) handFocus = it },
            onTapCard = { if (!handZoom) { handZoom = true; handFocus = null } else handFocus = it },
            onHoldCard = onHold,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(ARENA_HAND_BOX)
        )
        ArenaDragHints(canDiscard = !gs.myState.discardUsed)
    }
}

/** Zhaslá koule přes portrét soupeře, kterému vypadlo spojení. */
@Composable
private fun AwayMark() {
    val pulse = rememberInfiniteTransition(label = "away").animateFloat(
        0.5f, 1f, infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "awayPulse"
    )
    Box(Modifier.padding(top = 4.5.dp).size(55.dp).background(Color(0xD00B090B), androidx.compose.foundation.shape.CircleShape), contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.icon_disconnect), contentDescription = null,
            modifier = Modifier.size(46.dp).graphicsLayer { alpha = pulse.value })
    }
}

/** Úzký štítek na praporu pod portrétem soupeře (vlevo vedle jsou jeho karty a aury): kolik tahů mu propadlo. */
@Composable
private fun AwayPlate(away: OppAway, modifier: Modifier = Modifier) {
    Column(modifier.width(98.dp).forgedPanel().padding(horizontal = 4.dp, vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(LocalStrings.current.onlineOppLeft, maxLines = 1, style = obsLabelStyle(10.sp, BronzeText, 0.2.sp))
        Text(LocalStrings.current.onlineAwayTurns.format(away.missed, away.max),
            textAlign = TextAlign.Center, style = obsLabelStyle(9.sp, if (away.missed >= away.max - 1) Color(0xFFE0604A) else ObsText))
    }
}
