package com.example.termiti

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.paint
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Paleta barev + DiscardRed / rarityColor / resourceColor / resourceIcon → GameColors.kt

// ─── Root ─────────────────────────────────────────────────────────────────────
@Composable
fun GameScreen(
    viewModel: GameViewModel = viewModel(),
    onBackToMenu: () -> Unit = {},
    onGameEnd: ((win: Boolean) -> Unit)? = null,
    randomDeck: Boolean = false,
    superRandom: Boolean = false,
    /** Otevřít rovnou v náhledu dohrané hry (kampaň: "Prohlédnout hru" z výsledku). */
    startInReview: Boolean = false,
    /** Odchod z náhledu. Null = chová se jako dřív (zavře náhled a ukáže dialog výsledku). */
    onExitReview: (() -> Unit)? = null
) {
    val state            by viewModel.gameState
    val log              by viewModel.log
    val gameOver         by viewModel.gameOver
    val lastCard         by viewModel.lastCard
    val lastCardAction   by viewModel.lastCardAction
    val lastCardIsPlayer by viewModel.lastCardIsPlayer
    val revealedAiCard    by viewModel.revealedAiCard
    val revealedAiCardIdx by viewModel.revealedAiCardIdx
    val aiHandLossLog     by viewModel.aiHandLossLog
    val lostToOpponent   by viewModel.lostToOpponent
    val isMulligan           by viewModel.isMulligan
    // Po zavření mulliganu se karty do ruky NErozdávají znovu: do ruky je právě
    // přenesl overlay svou animací. Bez tohohle by HandPanel viděl ruku poprvé
    // (během mulliganu byla prázdná), považoval všechny karty za nově líznuté
    // a rozdal je podruhé – karta by se zdánlivě vrátila do balíčku a lízla znovu.
    var skipHandDeal by remember { mutableStateOf(false) }
    LaunchedEffect(skipHandDeal) {
        if (skipHandDeal) { kotlinx.coroutines.delay(400L); skipHandDeal = false }
    }
    val mulliganSelected     by viewModel.mulliganSelected
    val isComboTurn          by viewModel.isPlayerComboTurn
    PrewarmCardLayers()   // zmenšené rámy karet se připraví na pozadí už během mulliganu
    val campaignOpponent     by viewModel.activeCampaignOpponent
    // Tutoriál: aktuální krok skriptu, co má svítit a která karta v ruce je na řadě
    val tutorialActive       by viewModel.tutorialActive
    val tutorialStepIndex    by viewModel.tutorialStep
    val tutorialStep         = if (tutorialActive) TUTORIAL_STEPS.getOrNull(tutorialStepIndex) else null
    val tutorialTargets      = tutorialStep?.targets ?: emptySet()
    val aiPassives           by viewModel.aiPassiveAbilities
    val playerPassives = remember {
        PlayerProfileManager.profile?.activeAbilities
            ?.mapNotNull { PassiveAbility.fromId(it) }
            ?: emptyList()
    }

    var showMenuConfirm  by remember { mutableStateOf(false) }
    var showLostCards    by remember { mutableStateOf(false) }
    var showLog          by remember { mutableStateOf(false) }
    var showSettings     by remember { mutableStateOf(false) }
    var reviewMode       by remember { mutableStateOf(startInReview) }
    var showOppHand      by remember { mutableStateOf(false) }
    var cardPreview      by remember { mutableStateOf<Card?>(null) }
    // Resetuj pohled na soupeřovu ruku při zavření review módu
    LaunchedEffect(reviewMode) { if (!reviewMode) showOppHand = false }

    // Systémové Zpět nikdy nezavře rozehranou hru: zavře otevřený panel, jinak otevře dialog odchodu
    androidx.activity.compose.BackHandler {
        when {
            showSettings                       -> showSettings = false
            cardPreview != null                -> cardPreview = null
            showLostCards                      -> showLostCards = false
            showLog                            -> showLog = false
            reviewMode && onExitReview != null -> onExitReview()
            reviewMode                         -> reviewMode = false
            gameOver != null                   -> {}
            else                               -> showMenuConfirm = !showMenuConfirm
        }
    }

    // ── Flight overlay: animace "karta letí z ruky hráče do discard slotu" ───
    val flight = remember { FlightOverlayState() }
    // Karty zahrané během dolízávání: čekají na bojišti, ruka zůstává barevná a počítá s jejich cenou
    val playQueue     by viewModel.playQueue
    val drawingInTurn by viewModel.drawingInTurn
    val cardDensity   = LocalDensity.current.density
    val inTurn        = state.activePlayer == ActivePlayer.PLAYER || drawingInTurn
    val handOpen      = inTurn && gameOver == null && PlayQueue.open(playQueue)
    val canDiscardNow = !viewModel.playerDiscardUsed.value && state.activePlayer == ActivePlayer.PLAYER && playQueue.isEmpty()
    fun playFromHand(card: Card) {
        viewModel.playFromHand(card)
        if (viewModel.playQueue.value.any { it.id == card.id }) {
            flight.waiting = viewModel.playQueue.value
            flight.holdFromHand(card.id, cardDensity)
        }
    }
    LaunchedEffect(playQueue) {
        // Vrácená karta (nezbylo na ni) se v ruce ukáže hned, zahraná už v ruce není
        val gone = flight.waiting.filter { w -> playQueue.none { it.id == w.id } }
        flight.waiting = playQueue
        gone.filter { g -> viewModel.gameState.value.playerState.hand.any { it.id == g.id } }.forEach { flight.pinnedSources.remove(it.id) }
    }
    // Spusť let, když hráč zahraje kartu (nová lastCard, isPlayer, máme source i target)
    LaunchedEffect(lastCard?.id, lastCardIsPlayer) {
        val c = lastCard ?: return@LaunchedEffect
        if (!lastCardIsPlayer) return@LaunchedEffect
        val from = flight.sources[c.id]
        val to   = flight.target
        // Zahození tažením dolů: karta „odešla“ dolů z ruky, let zpět nahoru do slotu by
        // působil divně → objeví se v odhazovacím slotu rovnou (teleport)
        val draggedDiscard = lastCardAction == CardAction.DISCARDED && c.id in flight.pinnedSources
        if (from == null || to == null || draggedDiscard) {
            // Let nelze odstartovat → rovnou "dopadni" (ukaž statiku hned)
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
    val deckBurns by viewModel.deckBurnLog
    BurnFromDeck(deckBurns, flight)

    val battleFx = rememberBattleFx()
    battleFx.deciding = { mine -> mine && viewModel.decisionOpen }
    CardPreview.discard = state.playerState.discardPile.size; CardPreview.wall = state.playerState.wallHP
    CardPreview.attacks = state.playerState.attackCardsThisTurn; CardPreview.dmgBonus = state.playerState.attackBonus - state.playerState.damageMalus
    CardPreview.boost = state.playerState.attackBoosts(); CardPreview.boostIds = state.playerState.let { p -> (p.hand.asSequence() + p.deck + p.discardPile).mapTo(HashSet()) { it.id } }
    CardPreview.oppBoost = state.aiState.attackBoosts(); CardPreview.oppBoostIds = state.aiState.let { p -> (p.hand.asSequence() + p.deck + p.discardPile).mapTo(HashSet()) { it.id } }
    CompositionLocalProvider(LocalFlightOverlay provides flight, LocalBattleFx provides battleFx) {
    Box(modifier = Modifier.fillMaxSize()) {

        // ── Pozadí ───────────────────────────────────────────────────────────
        Image(
            painter = rememberNativePainter(R.drawable.bg_game),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(Modifier.fillMaxSize().background(Color(0x88000000)))

        // TEST rozložení „Aréna“ (Nastavení → Bojiště (test)); tutoriál zůstává klasický
        val arenaUi = GameSettings.arenaLayout
        if (arenaUi) {
            val isPlayerActive = state.activePlayer == ActivePlayer.PLAYER && gameOver == null
            val active         = isPlayerActive || isComboTurn
            val viewingOppHand = gameOver != null && showOppHand
            val displayHand = when {
                isMulligan     -> emptyList()
                viewingOppHand -> state.aiState.hand
                else           -> state.playerState.hand
            }
            val handOwner = if (viewingOppHand) state.aiState else state.playerState
            val handOpp   = if (viewingOppHand) state.playerState else state.aiState
            val oppCardBack = campaignOpponent?.let { cardBackSkinDrawable(it.aiCardBackSkin) } ?: viewModel.opponentCardBackResId.value
            val bannerSeed = with(viewModel) { "${randomOpponentAvatar.value}${battleBackgroundResId.value}${opponentCastleResId.value}${opponentWallResId.value}${opponentCardBackResId.value}" }
            val oppBanner = remember(campaignOpponent, bannerSeed) { campaignOpponent?.aiBannerSkin ?: opponentBannerSkin(bannerSeed) }
            // Přiblížení ruky jako v HS: klepnutí na kartu ruku rozprostře a zvětší a klepnutou
            // kartu zaměří (vyjede, narovná se, zvětší se – jde přečíst celý popis). Dotyk jiné
            // karty přepne zaměření, klepnutí jinam ruku vrátí, tažení karty ji vrátí hned.
            var handZoom by remember { mutableStateOf(false) }
            var handFocus by remember { mutableStateOf<String?>(null) }
            var cardTouched by remember { mutableStateOf(false) }
            // dragGhost se při tažení mění každý snímek (nová poloha) – přímé čtení by celou
            // obrazovku překomponovalo při každém pohybu prstu. derivedStateOf propustí jen změnu
            // „táhne se / netáhne“ a tažené karty.
            val dragging by remember(flight) { derivedStateOf { flight.dragGhost != null } }
            val dragCard by remember(flight) { derivedStateOf { flight.dragGhost?.card } }
            LaunchedEffect(dragging) { if (dragging) { handZoom = false; handFocus = null } }
            val s = LocalStrings.current
            // „Váš tah“ přes střed na začátku mého tahu (ne při mulliganu a po konci hry)
            // Jen jednou za kolo: během lízání po [Combo] (a u rozhodovacích karet) se activePlayer
            // dočasně přepne na AI a zpět – to není nový tah, banner se nesmí opakovat.
            var turnBanner by remember { mutableIntStateOf(0) }
            var bannerShownForTurn by remember { mutableIntStateOf(-1) }
            // Banner už ukázaný předem (před tiky aur, viz GameViewModel.playerTurnBanner)
            var bannerEarly by remember { mutableStateOf(false) }
            val earlySignal = viewModel.playerTurnBanner.intValue
            LaunchedEffect(earlySignal) {
                if (earlySignal > 0 && gameOver == null) { bannerEarly = true; turnBanner++ }
            }
            LaunchedEffect(state.activePlayer, state.currentTurn, isMulligan) {
                if (state.activePlayer == ActivePlayer.PLAYER && gameOver == null && !isMulligan &&
                    state.currentTurn != bannerShownForTurn) {
                    bannerShownForTurn = state.currentTurn
                    if (bannerEarly) bannerEarly = false else turnBanner++
                }
            }
            // Nemám co zahrát → Konec tahu výrazněji pulzuje
            val noMoves = active && state.playerState.hand.none { c ->
                c.isXCost || (state.playerState.resources[c.costType] ?: 0) >= c.effectiveCost
            }
            Box(
                Modifier
                    .fillMaxSize()
                    // Klepnutí mimo ruku = oddálit. Jen sleduje (Initial, nic nekonzumuje); klepnutí
                    // na kartu ruku hned zase přiblíží (karta je potomek → dostane událost až po nás).
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial
                            )
                            // Karta v ruce si dotyk zaznamená (onPressCard) až po nás – při puštění
                            // tak víme, jestli šlo o kartu. Na kartu nikdy neoddalovat: zaměřená karta
                            // se pod prstem posune, karta pak klepnutí nepozná a ruka by se zavřela.
                            cardTouched = false
                            var moved = false
                            while (true) {
                                val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if ((ch.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                                if (!ch.pressed) {
                                    if (!moved && !cardTouched && ch.uptimeMillis - down.uptimeMillis < 350) { handZoom = false; handFocus = null }
                                    break
                                }
                            }
                        }
                    }
            ) {
                // Bojiště přes celou obrazovku: malba, ruka soupeře, hrady, zahraná karta
                NewBattlefield(
                    opponentBanner    = oppBanner,
                    playerState       = state.playerState,
                    aiState           = state.aiState,
                    lastCard          = lastCard,
                    lastCardAction    = lastCardAction,
                    lastCardIsPlayer  = lastCardIsPlayer,
                    animateDraws      = gameOver == null,
                    revealedAiCard    = revealedAiCard,
                    revealedAiCardIdx = revealedAiCardIdx,
                    oppLossQueue      = aiHandLossLog,
                    modifier          = Modifier.fillMaxSize(),
                    playerWinTarget   = state.playerWinTarget,
                    aiWinTarget       = state.aiWinTarget,
                    playerMaxHand     = state.playerMaxHand,
                    aiMaxHand         = state.aiMaxHand,
                    playerCastleResId = playerCastleSet().castleRes,
                    playerWallResId   = playerCastleSet().wallRes,
                    opponentCastleResId = campaignOpponent?.let { castleSkinDrawable(it.aiCastleSkin) } ?: viewModel.opponentCastleResId.value,
                    opponentWallResId   = campaignOpponent?.let { wallSkinDrawable(it.aiWallSkin) } ?: viewModel.opponentWallResId.value,
                    opponentCardBackResId = oppCardBack,
                    backgroundResId   = viewModel.battleBackgroundResId.value,
                    arena             = true,
                    tutorialTargets   = tutorialTargets
                )
                // Ztmavení okrajů: nahoře pod rohovými panely, dole pod rukou – střed zůstává světlý
                Box(
                    Modifier.fillMaxSize().background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.5f), 0.24f to Color.Transparent,
                            0.66f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f)
                        )
                    )
                )
                // Kamenná zeď (parapet) přes celou šířku dole – ruka na ní „leží“ (bez ní karty
                // visely ve vzduchu nad krajinou). Výška podle šířky (~75 dp na 800 dp).
                ArenaStoneEdge()
                ArenaPlayerCorner(
                    state    = state.playerState,
                    avatar   = PlayerProfileManager.profile?.avatar ?: "player_icon_1",
                    name     = PlayerProfileManager.profile?.name ?: s.logActorPlayer,
                    active   = active,
                    deckSize = state.playerState.deck.size,
                    maxHand  = state.playerMaxHand,
                    passives = playerPassives,
                    // Zaměřená nebo tažená karta → v panelu se rozsvítí surovina, kterou stojí
                    inspected = if (viewingOppHand) null
                                else dragCard
                                    ?: handFocus?.takeIf { handZoom }?.let { k -> displayHand.firstOrNull { it.id == k.substringBefore("#dup") } },
                    tutorialTargets = tutorialTargets,
                    modifier = Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 10.dp)
                )
                ArenaOpponentCorner(
                    state    = state.aiState,
                    avatar   = campaignOpponent?.portrait ?: viewModel.randomOpponentAvatar.value,
                    name     = campaignOpponent?.displayName ?: s.enemy,
                    active   = gameOver == null && state.activePlayer != ActivePlayer.PLAYER,
                    deckSize = state.aiState.deck.size,
                    maxHand  = state.aiMaxHand,
                    cardBackResId = oppCardBack,
                    passives = if (campaignOpponent == null) aiPassives else emptyList(),
                    bannerSkin = oppBanner,
                    modifier = Modifier.align(Alignment.TopEnd).padding(end = 10.dp, top = 10.dp)
                )
                ArenaMenuButtons(
                    onMenu = {
                        when {
                            reviewMode && onExitReview != null -> onExitReview()
                            reviewMode                         -> reviewMode = false
                            else                               -> showMenuConfirm = true
                        }
                    },
                    onLog    = { showLog = true },
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 8.dp)
                )
                // Konec tahu / v review přepínač rukou – vpravo dole, nad ním kolo
                if (gameOver != null) {
                    ArenaEndTurnButton(
                        label    = if (showOppHand) s.viewMyHand else s.viewOpponentHand,
                        round    = null,
                        active   = true,
                        glow     = Gold,
                        onClick  = { showOppHand = !showOppHand },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 0.dp)
                    )
                } else {
                    val isGameEnding = active && state.playerState.hand.isEmpty() &&
                                       state.playerState.deck.isEmpty() && state.aiState.deck.isEmpty()
                    ArenaEndTurnButton(
                        label    = when {
                            isComboTurn  -> s.endCombo
                            isGameEnding -> s.endGame
                            active       -> s.endTurn
                            else         -> s.opponentTurn
                        },
                        round    = "${s.round} ${state.currentTurn}",
                        active   = active,
                        glow     = if (isComboTurn) ChaosOrange else Gold,
                        hint     = noMoves,
                        onClick  = if (active) { { if (isComboTurn) viewModel.endPlayerTurn() else viewModel.waitTurn() } } else null,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 0.dp)
                    )
                }
                // „Váš tah“ – pod rukou, aby nepřekryl přiblížené karty
                ArenaTurnBanner(
                    trigger  = turnBanner,
                    text     = s.yourTurn,
                    modifier = Modifier.align(Alignment.TopCenter).offset(y = 132.dp)
                )
                // Efekty karet: nad bojištěm a panely, pod mou rukou
                BattleFxLayer(battleFx)
                // Moje ruka: vějíř dole uprostřed, zmenšený/přiblížený od spodní hrany
                ArenaHand(
                    hand            = displayHand,
                    isPlayerTurn    = handOpen,
                    playerResources = if (viewingOppHand) handOwner.resources else PlayQueue.left(handOwner.resources, playQueue),
                    onPlayCard      = { playFromHand(it) },
                    onDiscardCard   = { viewModel.discardCard(it) },
                    playerWallHp    = handOwner.wallHP,
                    playerCastleHp  = handOwner.castleHP,
                    oppResources    = handOpp.resources,
                    oppWallHp       = handOpp.wallHP,
                    lastPlayedType  = handOwner.lastPlayedType,
                    onLongPressCard = { cardPreview = it },
                    animateDraws    = gameOver == null && !skipHandDeal,
                    deck            = handOwner.deck,
                    canDiscard      = canDiscardNow,
                    zoomed          = handZoom,
                    focusKey        = handFocus,
                    onPressCard     = { cardTouched = true; if (handZoom) handFocus = it },
                    // První klepnutí ruku jen přiblíží (bez vybrané karty); kartu vybírá až další
                    onTapCard       = { if (!handZoom) { handZoom = true; handFocus = null } else handFocus = it },
                    tutorialCardBaseId = if (tutorialStep == null || isMulligan || gameOver != null) null
                                         else tutorialStep.handCardId ?: "",
                    modifier        = Modifier.align(Alignment.BottomCenter)
                                              .fillMaxWidth()
                                              .height(ARENA_HAND_BOX)
                )
                // Kam taženou kartu pustit (nad rukou, bez gest)
                ArenaDragHints(canDiscard = canDiscardNow)
            }
        } else
        Column(modifier = Modifier.fillMaxSize()) {

            // ── Separátor – horní okraj obrazovky (oddělení od letterbox pruhu) ──
            Image(
                painter = painterResource(R.drawable.bg_separator),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().zIndex(1f),
                contentScale = ContentScale.FillWidth
            )

            // ── Top bar ───────────────────────────────────────────────────────
            NewTopBar(
                playerDeckSize = state.playerState.deck.size,
                aiDeckSize     = state.aiState.deck.size,
                opponentCardBackResId = campaignOpponent?.let { cardBackSkinDrawable(it.aiCardBackSkin) } ?: viewModel.opponentCardBackResId.value,
                isPlayerTurn   = state.activePlayer == ActivePlayer.PLAYER,
                isComboTurn    = isComboTurn,
                currentTurn    = state.currentTurn,
                playerLabel    = PlayerProfileManager.profile?.name   ?: LocalStrings.current.logActorPlayer,
                playerAvatar   = PlayerProfileManager.profile?.avatar ?: "player_icon_1",
                playerLevel    = PlayerProfileManager.profile?.level  ?: -1,
                opponentLabel  = campaignOpponent?.displayName ?: LocalStrings.current.enemy,
                opponentAvatar = campaignOpponent?.portrait ?: viewModel.randomOpponentAvatar.value,
                onMenu         = {
                    when {
                        reviewMode && onExitReview != null -> onExitReview()
                        reviewMode                         -> reviewMode = false
                        else                               -> showMenuConfirm = true
                    }
                },
                playerPassives = playerPassives,
                aiPassives     = if (campaignOpponent == null) aiPassives else emptyList(),
                playerAuras    = state.playerState.auras.toList(),
                glowPlayerAuras = TutTarget.AURAS in tutorialTargets,
                aiAuras        = state.aiState.auras.toList()
            )

            // ── Separátor – dolní okraj top baru ─────────────────────────────
            Image(
                painter = painterResource(R.drawable.bg_separator),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().zIndex(1f),
                contentScale = ContentScale.FillWidth
            )

            // ── Hlavní řada ───────────────────────────────────────────────────
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {

                val isPlayerActive = state.activePlayer == ActivePlayer.PLAYER && gameOver == null
                val active         = isPlayerActive || isComboTurn

                // ── Levý panel: zdroje hráče ──────────────────────────────────
                NewResourcePanel(
                    playerState = state.playerState,
                    isAi        = false,
                    modifier    = Modifier.fillMaxHeight().width(135.dp),
                    glowMines   = TutTarget.RES_MINES in tutorialTargets,
                    glowAmounts = TutTarget.RES_AMOUNTS in tutorialTargets,
                    bottomSlot  = {
                        NewPanelButton(
                            label   = "Log",
                            color   = Gold,
                            active  = true,
                            onClick = { showLog = true }
                        )
                    }
                )

                // ── Střed: bojiště ────────────────────────────────────────────
                NewBattlefield(
                    opponentBanner    = campaignOpponent?.aiBannerSkin ?: opponentBannerSkin(with(viewModel) { "${randomOpponentAvatar.value}${battleBackgroundResId.value}${opponentCastleResId.value}${opponentWallResId.value}${opponentCardBackResId.value}" }),
                    playerState       = state.playerState,
                    aiState           = state.aiState,
                    lastCard          = lastCard,
                    lastCardAction    = lastCardAction,
                    lastCardIsPlayer  = lastCardIsPlayer,
                    animateDraws      = gameOver == null,
                    revealedAiCard    = revealedAiCard,
                    revealedAiCardIdx = revealedAiCardIdx,
                    oppLossQueue      = aiHandLossLog,
                    modifier          = Modifier.fillMaxHeight().weight(1f),
                    playerWinTarget   = state.playerWinTarget,
                    aiWinTarget       = state.aiWinTarget,
                    playerMaxHand     = state.playerMaxHand,
                    aiMaxHand         = state.aiMaxHand,
                    playerCastleResId = playerCastleSet().castleRes,
                    playerWallResId = playerCastleSet().wallRes,
                    // Kampaň: AI dostane vzhled hradu/hradby dané lokace (viz
                    // CampaignOpponent.aiCastleSkin/aiWallSkin); mimo kampaň náhodný skin
                    // vybraný jednou při startu hry (viewModel.opponentCastleResId/WallResId).
                    opponentCastleResId = campaignOpponent?.let { castleSkinDrawable(it.aiCastleSkin) }
                        ?: viewModel.opponentCastleResId.value,
                    opponentWallResId = campaignOpponent?.let { wallSkinDrawable(it.aiWallSkin) }
                        ?: viewModel.opponentWallResId.value,
                    // Rub karet soupeře podle lokace kampaně (roguelike základní); mimo kampaň náhodný
                    // vybraný jednou při startu hry (viewModel.opponentCardBackResId)
                    opponentCardBackResId = campaignOpponent?.let { cardBackSkinDrawable(it.aiCardBackSkin) } ?: viewModel.opponentCardBackResId.value,
                    tutorialTargets = tutorialTargets,
                    backgroundResId = viewModel.battleBackgroundResId.value
                )

                // ── Pravý panel: zdroje AI ────────────────────────────────────
                NewResourcePanel(
                    playerState = state.aiState,
                    isAi        = true,
                    modifier    = Modifier.fillMaxHeight().width(135.dp),
                    bottomSlot  = {
                        if (gameOver != null) {
                            // Review mód: toggle soupeřovy ruky
                            NewPanelButton(
                                label   = if (showOppHand) LocalStrings.current.viewMyHand else LocalStrings.current.viewOpponentHand,
                                color   = if (showOppHand) TealLight else Gold,
                                active  = true,
                                onClick = { showOppHand = !showOppHand }
                            )
                        } else {
                            val s = LocalStrings.current
                            val isGameEnding = active
                                && state.playerState.hand.isEmpty() && state.playerState.deck.isEmpty()
                                && state.aiState.deck.isEmpty()
                            val btnLabel = when {
                                isComboTurn  -> s.endCombo
                                isGameEnding -> s.endGame
                                else         -> s.endTurn
                            }
                            val btnColor = when {
                                isComboTurn  -> Gold
                                isGameEnding -> ChaosOrange
                                active       -> TealLight
                                else         -> TextMuted.copy(alpha = 0.35f)
                            }
                            val btnGlow = when {
                                !active      -> null
                                isComboTurn  -> ChaosOrange
                                isGameEnding -> Crimson
                                else         -> TealLight   // stejná barva jako popisek tlačítka a „Váš tah"
                            }
                            NewPanelButton(
                                label     = btnLabel,
                                color     = btnColor,
                                active    = active,
                                glowColor = btnGlow,
                                onClick   = if (active) {
                                    { if (isComboTurn) viewModel.endPlayerTurn() else viewModel.waitTurn() }
                                } else null
                            )
                        }
                    }
                )
            }

            // ── Separátor – horní okraj prostoru karet ───────────────
            Image(
                painter = painterResource(R.drawable.bg_separator),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().zIndex(1f),
                contentScale = ContentScale.FillWidth
            )

            // ── Ruka hráče – přes celou šířku dole ───────────────────
            val viewingOppHand = gameOver != null && showOppHand
            // Během mulliganu je ruka dole PRÁZDNÁ – karty jsou zatím jen
            // v mulligan overlayi a do ruky doletí jeho vlastní animací (HANDOFF).
            val displayHand = when {
                isMulligan     -> emptyList()
                viewingOppHand -> state.aiState.hand
                else           -> state.playerState.hand
            }
            // Review soupeřovy ruky: podmínky (✓/✗), dostupnost i X-náhled se musí
            // vyhodnocovat z pohledu VLASTNÍKA ruky (soupeře), ne hráče
            val handOwner = if (viewingOppHand) state.aiState else state.playerState
            val handOpp   = if (viewingOppHand) state.playerState else state.aiState
            HandPanel(
                hand             = displayHand,
                isPlayerTurn     = handOpen,
                isComboTurn      = if (gameOver != null) false else isComboTurn,
                playerResources  = if (viewingOppHand) handOwner.resources else PlayQueue.left(handOwner.resources, playQueue),
                onPlayCard       = { playFromHand(it) },
                onDiscardCard    = { viewModel.discardCard(it) },
                onWait           = { viewModel.waitTurn() },
                onEndTurn        = { viewModel.endPlayerTurn() },
                showHeader       = false,
                playerWallHp     = handOwner.wallHP,
                playerCastleHp   = handOwner.castleHP,
                oppResources     = handOpp.resources,
                oppWallHp        = handOpp.wallHP,
                lastPlayedType   = handOwner.lastPlayedType,
                onLongPressCard  = { cardPreview = it },
                // review mód: přepínání rukou bez příletu; skipHandDeal: karty právě
                // doletěly z mulliganu, nesmí se rozdat podruhé
                animateDraws     = gameOver == null && !skipHandDeal,
                deck             = handOwner.deck,
                canDiscard       = canDiscardNow,
                // "" = krok tutoriálu žádnou kartu nečeká → žádná nevypadá hratelně
                tutorialCardBaseId = if (tutorialStep == null || isMulligan || gameOver != null) null
                                     else tutorialStep.handCardId ?: "",
                modifier         = Modifier.fillMaxWidth().height(152.dp)
                                           .paint(
                                               painterResource(R.drawable.hand_background),
                                               contentScale = ContentScale.Crop
                                           )
            )
        }

        // Klasické rozložení: efekty nad bojištěm a panely, pruh ruky dole zůstává volný
        if (!arenaUi) BattleFxLayer(battleFx, handBand = 152.dp)
        BattleFxTopLayer(battleFx)

        // ── Dialogy a overlay ─────────────────────────────────────────────────
        gameOver?.let { result ->
            val isPlayerWin = result.isPlayerWin()
            LaunchedEffect(result) { onGameEnd?.invoke(isPlayerWin) }
            // V kampani dialog nezobrazujeme – onGameEnd naviguje na CampaignResultScreen
            if (!reviewMode && campaignOpponent == null) {
                GameOverDialog(
                    result    = result,
                    onRestart = { viewModel.restartGame(randomDeck = randomDeck, superRandom = superRandom) },
                    onMenu    = { viewModel.restartGame(); onBackToMenu() },
                    onReview  = { reviewMode = true }
                )
            }
        }

        if (showMenuConfirm) {
            GameDialog(onDismissRequest = { showMenuConfirm = false }) {
                DialogPanel(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DialogTitle(LocalStrings.current.leaveGameQ, fontSize = 17.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(LocalStrings.current.leaveGameMsg, color = DialogTextMuted, fontSize = 13.sp, textAlign = TextAlign.Center)
                    ObsButton(
                        text     = LocalStrings.current.settings.uppercase(),
                        modifier = Modifier.width(240.dp).height(38.dp),
                        fontSize = 13.sp,
                        onClick  = { showMenuConfirm = false; showSettings = true }
                    )
                    HorizontalDivider(color = TextMuted.copy(alpha = 0.2f))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ObsButton(
                            text      = LocalStrings.current.stay,
                            modifier  = Modifier.widthIn(min = 114.dp).height(36.dp),
                            primary   = true,
                            fontSize  = 13.sp,
                            paddingH  = 20.dp,
                            onClick   = { showMenuConfirm = false }
                        )
                        ObsButton(
                            text      = LocalStrings.current.leave,
                            modifier  = Modifier.widthIn(min = 114.dp).height(36.dp),
                            textColor = HpRed,
                            fontSize  = 13.sp,
                            paddingH  = 20.dp,
                            onClick   = { viewModel.restartGame(); onBackToMenu() }
                        )
                    }
                }
            }
        }

        // ── Tutoriál: text kroku úplně nahoře uprostřed (při mulliganu je text v jeho okně).
        //    Překrývá „Kolo" a „Váš tah" v horní liště – ty hráč v tutoriálu nepotřebuje –
        //    a nechává volný střed bojiště, kde se ukazují zahrané karty. ──
        if (tutorialStep != null && !isMulligan && gameOver == null && !reviewMode) {
            TutorialOverlay(
                state     = state,
                stepIndex = tutorialStepIndex,
                modifier  = Modifier.align(Alignment.TopCenter).padding(top = 2.dp),
                onNext    = { viewModel.tutorialNext() },
                onFinish  = { viewModel.endTutorial() }
            )
        }

        if (isMulligan) {
            MulliganOverlay(
                hand             = state.playerState.hand,
                selectedIds      = mulliganSelected,
                onToggle         = { viewModel.toggleMulliganCard(it) },
                onConfirm        = { viewModel.confirmMulligan() },
                onSkip           = { viewModel.skipMulligan() },
                onFinished       = {
                    skipHandDeal = true          // musí platit dřív, než se ruka objeví
                    viewModel.finishMulligan()
                },
                tutorialHint     = tutorialStep?.takeIf { it.expect is TutExpect.Mulligan }?.text?.invoke(LocalStrings.current, state),
                forcedCardBaseId = (tutorialStep?.expect as? TutExpect.Mulligan)?.baseId
            )
        }

        val pendingDecision  by viewModel.pendingDecision
        val decisionSeconds  by viewModel.decisionSecondsLeft
        pendingDecision?.let { decision ->
            DecisionOverlay(
                decision         = decision,
                secondsLeft      = decisionSeconds,
                onChoice         = { viewModel.resolveDecision(it) },
                onResourceChoice = { type, amount -> viewModel.resolveResourceDecision(type, amount) }
            )
        }

        if (showLostCards) {
            LostCardsOverlay(
                lostCards = lostToOpponent,
                onDismiss = { showLostCards = false }
            )
        }

        if (showLog) {
            LogOverlay(
                log            = log,
                onDismiss      = { showLog = false },
                lostCards      = lostToOpponent,
                onShowLostCards = { showLostCards = true }
            )
        }

        if (showSettings) {
            SettingsScreen(onBack = { showSettings = false })
        }

        // ── Game-end delay (1s): blokuje veškerý vstup hráče ─────────────────
        val gameEndPending by viewModel.gameEndPending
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
                xPreview  = cardPreviewInput(card, state.playerState.resources)
            )
        }

        // Letící karta – kreslí se jako poslední, aby byla nad vším
        FlightOverlayBox(flight)
    }
    } // CompositionLocalProvider
}
