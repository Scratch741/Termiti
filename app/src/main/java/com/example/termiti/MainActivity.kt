package com.example.termiti

import android.content.pm.ActivityInfo
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.getValue
import com.example.termiti.ui.theme.TermitiTheme

private enum class Screen {
    PROFILE_SETUP,
    MENU, PLAY_MENU, MODE_CONSTRUCTED, MODE_SUPER, MODE_ROGUELIKE, GAME, DECK_BUILDER, ROGUELIKE, ONLINE_MP, SETTINGS, PROFILE,
    CAMPAIGN_MAP, CAMPAIGN_LOCATION, CAMPAIGN_GAME, CAMPAIGN_RESULT, CAMPAIGN_REVIEW,
    SHOP, LEADERBOARD, FRIENDS;

    /** Stránka menu (bez běžící hry): při přechodu může chvíli zůstat vykreslená pod novou. */
    val isPage: Boolean get() = when (this) {
        MENU, PLAY_MENU, DECK_BUILDER, ONLINE_MP, SETTINGS, PROFILE, SHOP, LEADERBOARD, FRIENDS, CAMPAIGN_MAP, CAMPAIGN_LOCATION -> true
        else -> false
    }
}

private const val PAGE_FADE_MS = 170

/**
 * Krátký přechod mezi obrazovkami. Stránky menu se prolnou: stará zůstane pod novou, dokud se nová
 * neobjeví (společné pozadí se tak ani nehne). Totéž při startu hry z menu: první snímek bojiště trvá
 * dlouho a bez stránky pod ním hra problikla černě. Odchod ze hry a z výsledku se jen rozsvítí z černé –
 * stará obrazovka mizí hned, protože její stav (zápas, soupeř) už při odchodu neplatí. Stejně tak online:
 * odchod ho odpojí a pod novou stránkou by probliklo „Připojování“ – menu se tam jen krátce rozjasní.
 */
@Composable
private fun ScreenFade(screen: Screen, content: @Composable (Screen) -> Unit) {
    val track = remember { arrayOf<Screen?>(null, null) }   // [0] = aktuální, [1] = předchozí
    if (track[0] != screen) { track[1] = track[0]; track[0] = screen }
    val from  = track[1]
    val alpha = remember(screen) { Animatable(when (from) { null -> 1f; Screen.ONLINE_MP -> 0.5f; else -> 0f }) }
    var done by remember(screen) { mutableStateOf(from == null) }
    LaunchedEffect(screen) {
        if (done) return@LaunchedEffect
        withFrameNanos { }   // první snímek nové obrazovky bývá dlouhý – z přechodu by ukousl půlku
        alpha.animateTo(1f, tween(PAGE_FADE_MS, easing = LinearOutSlowInEasing))
        done = true
    }
    val under = from?.takeIf { !done && it.isPage && it != Screen.ONLINE_MP }
    for (s in listOfNotNull(under, screen)) key(s) {
        Box(Modifier.fillMaxSize().graphicsLayer { this.alpha = if (s == screen) alpha.value else 1f }) { content(s) }
    }
}

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()
    private val onlineLobbyVm: OnlineLobbyViewModel by viewModels {
        OnlineLobbyViewModel.Factory(allCards = viewModel.allCards, context = applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        CrashReporter.init(this)
        SoundManager.initSounds(this)
        GameSettings.init(this)
        SoundManager.startBackgroundMusic(this)
        CardRepository.init(this)
        PlayerProfileManager.init(this)
        CampaignManager.init(this)
        PlayerProfileManager.dropLockedLooks()
        QuestManager.init(this)
        LanguageManager.init(this)
        RogueSaveManager.init(this)
        MatchSaveManager.init(this)
        // Proces zabitý na pozadí: systém vrací uložený stav → hra se obnoví sama. Bez něj
        // (studený start) se v menu nabídne pokračování.
        val restored = savedInstanceState != null
        // Měření rychlosti AI v telefonu, jen testovací build: adb shell am start -n …/.MainActivity --ei aiBench 60
        val bench = intent.getIntExtra("aiBench", 0)
        if (bench > 0 && BuildConfig.APPLICATION_ID.endsWith(".debug"))
            lifecycleScope.launch { AiSearch.bench(applicationContext, bench) }

        val cloudDemo = if (BuildConfig.APPLICATION_ID.endsWith(".debug")) intent.getIntExtra("cloudDemo", 0) else 0
        if (BuildConfig.APPLICATION_ID.endsWith(".debug")) intent.getStringExtra("server")?.let { lobbyWsUrl = it }
        // adb shell am start -n …/.MainActivity --ez zaklad true
        if (BuildConfig.APPLICATION_ID.endsWith(".debug") && intent.getBooleanExtra("zaklad", false)) viewModel.addStarterDeck()
        val friendsDemo = if (BuildConfig.APPLICATION_ID.endsWith(".debug")) intent.getIntExtra("friendsDemo", 0) else 0

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        enableEdgeToEdge()
        hideSystemUI()

        setContent {
            TermitiTheme {
                // ── Language provider ─────────────────────────────────────────
                val langPack by LanguageManager.currentPackState
                val strings  = langPack?.strings ?: LanguageManager.currentStrings

                androidx.compose.runtime.CompositionLocalProvider(LocalStrings provides strings) {
                Surface(modifier = Modifier.fillMaxSize()) {
                  DesignFrame {
                    val initialScreen = if (PlayerProfileManager.isFirstLaunch())
                        Screen.PROFILE_SETUP else Screen.MENU
                    var screen      by rememberSaveable { mutableStateOf(initialScreen) }
                    var gameRandom  by rememberSaveable { mutableStateOf(false) }
                    var gameSuperRandom by rememberSaveable { mutableStateOf(false) }
                    val roguePhase by viewModel.roguePhase

                    // Hlášení o změně limitů kopií se zobrazuje až v deck builderu
                    // (viz GameViewModel.cardLimitReport a CardChangesOverlay) —
                    // hráč ho uvidí přesně tam, kde s kartami pracuje.

                    // ── Kampaň ────────────────────────────────────────────────
                    var campaignLocationId by rememberSaveable { mutableStateOf<String?>(null) }
                    val campaignLocation = campaignLocationId?.let { id -> CampaignData.locations.firstOrNull { it.id == id } }
                    val campaignOpponent by viewModel.activeCampaignOpponent
                    var campaignPlayerWon by remember { mutableStateOf(false) }
                    // Odměna se vyplácí JEDNOU tady, ne v CampaignResultScreen: z výsledku
                    // se dá odejít do náhledu a zpět, což by tamní remember spustil znovu.
                    var campaignRewardClaimed by remember { mutableStateOf(false) }
                    var campaignReview by remember { mutableStateOf(true) }   // je co prohlížet (po DEBUG výhře bez boje ne)
                    // DEBUG výhra: ukončí případný boj a ukáže výsledek jako po výhře – i s odměnou a příběhem, ale bez statistik a questů.
                    val debugWin: (CampaignOpponent) -> Unit = { opp ->
                        viewModel.restartGame(); viewModel.endMatch()
                        viewModel.activeCampaignOpponent.value = opp
                        CampaignManager.markDefeated(opp.id)
                        campaignRewardClaimed = CampaignManager.claimReward(opp)
                        campaignPlayerWon = true; campaignReview = false
                        screen = Screen.CAMPAIGN_RESULT
                    }

                    // Hra s vlastním balíčkem (rychlá hra, kampaň) potřebuje celý balíček 30/30.
                    // Neúplný se dřív potichu doplnil (rychlá hra) nebo nahradil náhodným (kampaň) –
                    // hráč pak hrál s něčím jiným, než si postavil. Teď se hra nespustí a ukáže hlášku.
                    var incompleteDeck by remember { mutableStateOf<Deck?>(null) }
                    fun withFullDeck(start: () -> Unit) {
                        viewModel.trimAllDecksToOwned()   // rozebrané karty ven, pak teprve kontrola 30/30
                        val deck = viewModel.decks[viewModel.activeDeckIndex.value]
                        if (deck.isValid) start() else incompleteDeck = deck
                    }

                    // Stránka Constructed: ukázaný balíček (může být i rozdělaný, aktivní je vždy jen hotový)
                    var modeDeck by rememberSaveable { mutableStateOf(0) }
                    // Kam se vrátí Tvorba balíčku a co otevře (null = aktivní balíček)
                    var builderBack by rememberSaveable { mutableStateOf(Screen.MENU) }
                    var builderDeck by rememberSaveable { mutableStateOf<Int?>(null) }
                    var builderActive by rememberSaveable { mutableStateOf(0) }   // aktivní balíček při otevření
                    fun openBuilder(from: Screen = Screen.MENU, deck: Int? = null) {
                        builderBack = from; builderDeck = deck; builderActive = viewModel.activeDeckIndex.value; screen = Screen.DECK_BUILDER
                    }
                    fun showModeDeck(i: Int) {
                        modeDeck = i
                        if (viewModel.decks[i].isValid) viewModel.setActiveDeck(i)
                    }

                    // ── Obnova po zabití procesu ─────────────────────────────
                    /** Otevře hru obnovenou z disku; false = není co obnovit. */
                    fun resumeMatch(): Boolean {
                        val mode = viewModel.restoreMatch() ?: return false
                        gameRandom      = mode == MatchMode.GAME_RANDOM
                        gameSuperRandom = mode == MatchMode.GAME_SUPER
                        if (mode == MatchMode.CAMPAIGN) campaignLocationId = viewModel.activeCampaignLocation()?.id
                        screen = when (mode) {
                            MatchMode.CAMPAIGN -> Screen.CAMPAIGN_GAME
                            else               -> Screen.GAME
                        }
                        return true
                    }
                    // Musí proběhnout před prvním vykreslením obrazovky – ta by jinak kreslila prázdnou hru
                    var offerResume by remember { mutableStateOf(false) }
                    remember {
                        when (screen) {
                            Screen.GAME, Screen.CAMPAIGN_GAME, Screen.CAMPAIGN_RESULT, Screen.CAMPAIGN_REVIEW ->
                                if (!viewModel.matchInMemory && !resumeMatch()) screen = Screen.MENU
                            Screen.ROGUELIKE -> if (viewModel.roguePhase.value == null) {
                                if (viewModel.hasRogueSave()) viewModel.resumeRoguelike() else screen = Screen.MENU
                            }
                            else -> {}
                        }
                        if (!restored && !viewModel.matchInMemory && screen == Screen.MENU) offerResume = viewModel.canRestoreMatch()
                        true
                    }

                    // Systémové Zpět: o úroveň výš. Obrazovky s vlastním BackHandlerem (hra, obchod,
                    // profil, nastavení) mají přednost. V menu platí systémové chování (odchod z aplikace).
                    androidx.activity.compose.BackHandler(enabled = screen != Screen.MENU && screen != Screen.PROFILE_SETUP) {
                        screen = when (screen) {
                            Screen.CAMPAIGN_MAP, Screen.MODE_CONSTRUCTED, Screen.MODE_SUPER, Screen.MODE_ROGUELIKE -> Screen.PLAY_MENU
                            Screen.CAMPAIGN_LOCATION -> Screen.CAMPAIGN_MAP
                            Screen.CAMPAIGN_RESULT   -> Screen.CAMPAIGN_LOCATION
                            // běžící run se tlačítkem Zpět nezahodí
                            Screen.ROGUELIKE -> when (roguePhase) {
                                RoguePhase.REWARD -> Screen.MODE_ROGUELIKE
                                RoguePhase.BATTLE -> Screen.ROGUELIKE
                                else -> { viewModel.exitRoguelike(); Screen.MODE_ROGUELIKE }
                            }
                            else -> Screen.MENU
                        }
                    }

                    // Arty aktivního balíčku, pozadí a výřezy rámů se načtou předem na pozadí
                    PrewarmMenuImages(remember {
                        val ids = viewModel.decks[viewModel.activeDeckIndex.value].cardCounts.keys
                        viewModel.allCards.filter { it.id in ids }.map { it.effectiveArtResId() }.distinct()
                    })

                    // Sleduj aktuální obrazovku pro crash reporting
                    CrashReporter.lastScreen = screen.name
                    LaunchedEffect(screen) { if (screen == Screen.MENU) syncInMenu() }

                    // První spuštění v telefonu: nejdřív účet Google (pak jde hrát i offline)
                    var signInGate by remember { mutableStateOf(!CloudSave.registered || cloudDemo == 4) }
                    if (signInGate) SignInGate { signInGate = false }
                    else ScreenFade(screen) { shown -> when (shown) {

                        // ── Profil ────────────────────────────────────────────
                        Screen.PROFILE_SETUP -> ProfileSetupScreen(
                            onDone = { viewModel.grantStarterDeck(); screen = Screen.MENU }
                        )

                        // ── Hlavní menu ───────────────────────────────────────
                        Screen.MENU -> MenuScreen(
                            onPlay        = { screen = Screen.PLAY_MENU },
                            onBuildDeck   = { openBuilder() },
                            onMultiplayer = { screen = Screen.ONLINE_MP },
                            onProfile     = { screen = Screen.PROFILE },
                            onShop        = { screen = Screen.SHOP },
                            onFriends     = { screen = Screen.FRIENDS },
                            onSettings    = { screen = Screen.SETTINGS }
                        )

                        Screen.PROFILE -> ProfileScreen(
                            onBack = { screen = Screen.MENU },
                            onStartTutorial = {
                                // Lokace je potřeba pro návrat ze hry a výsledkovou obrazovku kampaně
                                campaignLocationId = CampaignData.locations.first().id
                                viewModel.startTutorial()
                                screen = Screen.CAMPAIGN_GAME
                            }
                        )

                        // ── Výběr herního módu ────────────────────────────────
                        Screen.PLAY_MENU -> PlayMenuScreen(
                            onOwnDeck     = { viewModel.trimAllDecksToOwned(); modeDeck = viewModel.activeDeckIndex.value; screen = Screen.MODE_CONSTRUCTED },
                            onSuperRandom = { screen = Screen.MODE_SUPER },
                            onRoguelike   = { screen = Screen.MODE_ROGUELIKE },
                            onCampaign    = { screen = Screen.CAMPAIGN_MAP },
                            onBack        = { screen = Screen.MENU }
                        )

                        // ── Stránky módů ──────────────────────────────────────
                        Screen.MODE_CONSTRUCTED -> ConstructedModeScreen(
                            decks     = viewModel.decks,
                            allCards  = viewModel.allCards,
                            deckIdx   = modeDeck,
                            activeIdx = viewModel.activeDeckIndex.value,
                            onDeck    = { showModeDeck(it) },
                            onEdit    = { openBuilder(Screen.MODE_CONSTRUCTED, modeDeck) },
                            onPlay    = {
                                val deck = viewModel.decks[modeDeck]
                                if (deck.isValid) {
                                    viewModel.setActiveDeck(modeDeck)
                                    gameRandom = false; gameSuperRandom = false; viewModel.restartGame(randomDeck = false); screen = Screen.GAME
                                } else incompleteDeck = deck
                            },
                            onBack    = { screen = Screen.PLAY_MENU }
                        )

                        Screen.MODE_SUPER -> SuperRandomModeScreen(
                            onPlay = { gameRandom = false; gameSuperRandom = true;  viewModel.restartGame(randomDeck = false, superRandom = true); screen = Screen.GAME },
                            onBack = { screen = Screen.PLAY_MENU }
                        )

                        Screen.MODE_ROGUELIKE -> RogueModeScreen(
                            viewModel  = viewModel,
                            onContinue = {
                                // V paměti → jen zobraz; jinak přežil zabití procesu
                                if (viewModel.roguePhase.value == null) viewModel.resumeRoguelike()
                                screen = Screen.ROGUELIKE
                            },
                            onNew      = { viewModel.startRoguelike(); screen = Screen.ROGUELIKE },
                            onBack     = { screen = Screen.PLAY_MENU }
                        )

                        Screen.SHOP -> ShopScreen(
                            allCards = viewModel.allCards,
                            onBack   = { screen = Screen.MENU }
                        )

                        Screen.SETTINGS -> SettingsScreen(
                            onBack = { screen = Screen.MENU }
                        )

                        // ── Offline hra ───────────────────────────────────────
                        Screen.GAME -> GameScreen(
                            viewModel    = viewModel,
                            onBackToMenu = { viewModel.endMatch(); screen = Screen.MENU },
                            onGameEnd    = { win ->
                                PlayerProfileManager.recordGameResult(win = win, online = false, draw = viewModel.gameOver.value.isDraw, mode = if (gameSuperRandom) MODE_SUPER_RANDOM else MODE_CONSTRUCTED)
                            },
                            randomDeck   = gameRandom,
                            superRandom  = gameSuperRandom
                        )

                        // ── Deck builder ──────────────────────────────────────
                        Screen.DECK_BUILDER -> DeckBuilderScreen(
                            viewModel = viewModel,
                            startDeck = builderDeck,
                            onBack    = {
                                // dostavěný nebo přepnutý balíček se stal aktivním → ukaž ho i na stránce módu
                                if (viewModel.activeDeckIndex.value != builderActive) modeDeck = viewModel.activeDeckIndex.value
                                screen = builderBack
                            }
                        )

                        // ── Multiplayer ───────────────────────────────────────
                        Screen.ONLINE_MP -> OnlineMpScreen(
                            vm            = onlineLobbyVm,
                            decks         = viewModel.decks,
                            allCards      = viewModel.allCards,
                            activeDeckIndex = viewModel.activeDeckIndex.value,
                            onBack        = { screen = Screen.MENU }
                        )

                        Screen.FRIENDS -> if (CloudSave.onlineAllowed) FriendsScreen(onBack = { screen = Screen.MENU })
                                          else SignInPanel(onBack = { screen = Screen.MENU })

                        Screen.LEADERBOARD -> LeaderboardScreen(
                            onBack = { screen = Screen.ONLINE_MP }
                        )

                        // ── Kampaň ───────────────────────────────────────────
                        Screen.CAMPAIGN_MAP -> CampaignMapScreen(
                            onLocationSelected = { loc ->
                                campaignLocationId = loc.id
                                screen = Screen.CAMPAIGN_LOCATION
                            },
                            onBack = { screen = Screen.PLAY_MENU }
                        )

                        Screen.CAMPAIGN_LOCATION -> {
                            val loc = campaignLocation
                            if (loc == null) { screen = Screen.CAMPAIGN_MAP } else {
                                CampaignLocationScreen(
                                    location = loc,
                                    onOpponentSelected = { opp ->
                                        withFullDeck {
                                            viewModel.startCampaignBattle(opp)
                                            screen = Screen.CAMPAIGN_GAME
                                        }
                                    },
                                    onBack = { screen = Screen.CAMPAIGN_MAP },
                                    onNextLocation = { campaignLocationId = it.id },
                                    onDebugWin = debugWin
                                )
                            }
                        }

                        Screen.CAMPAIGN_GAME -> GameScreen(
                            viewModel    = viewModel,
                            onBackToMenu = { viewModel.endMatch(); screen = Screen.CAMPAIGN_LOCATION },
                            onGameEnd    = { win ->
                                // campaign = true → žádná obecná herní odměna, jen statistiky + questy
                                PlayerProfileManager.recordGameResult(win = win, online = false, campaign = true)
                                if (win) QuestManager.onCampaignWin()
                                campaignPlayerWon = win; campaignReview = true
                                campaignRewardClaimed = if (win) {
                                    val opp = viewModel.activeCampaignOpponent.value
                                    if (opp != null) {
                                        CampaignManager.markDefeated(opp.id)
                                        CampaignManager.claimReward(opp)
                                    } else false
                                } else false
                                screen = Screen.CAMPAIGN_RESULT
                            },
                            onDebugWin = { viewModel.activeCampaignOpponent.value?.let(debugWin) }
                        )

                        Screen.CAMPAIGN_RESULT -> {
                            val opp = campaignOpponent
                            if (opp == null) { screen = Screen.CAMPAIGN_MAP } else {
                                val loc = campaignLocation
                                val nextOpp = loc?.opponents?.let { list ->
                                    val idx = list.indexOf(opp)
                                    if (idx in 0 until list.size - 1) list[idx + 1] else null
                                }
                                // Stav hry se při další bitvě přepíše, proto se konec té dohrané zapamatuje
                                val end = remember(opp.id) {
                                    viewModel.gameOver.value?.takeIf { campaignReview }?.let { BattleEnd(it, viewModel.gameState.value) }
                                }
                                androidx.compose.runtime.key(opp.id) { CampaignResultScreen(
                                    battleEnd       = end,
                                    opponent        = opp,
                                    playerWon       = campaignPlayerWon,
                                    onRetry         = {
                                        withFullDeck {
                                            viewModel.startCampaignBattle(opp)
                                            screen = Screen.CAMPAIGN_GAME
                                        }
                                    },
                                    onBackToLocation = { screen = Screen.CAMPAIGN_LOCATION },
                                    onBackToMap      = { screen = Screen.CAMPAIGN_MAP },
                                    onNextLocation   = { campaignLocationId = it.id; screen = Screen.CAMPAIGN_LOCATION },
                                    rewardClaimed    = campaignRewardClaimed,
                                    onReviewGame     = if (campaignReview) ({ screen = Screen.CAMPAIGN_REVIEW }) else null,
                                    onDebugWinNext   = nextOpp?.let { n -> { debugWin(n) } },
                                    nextOpponent     = nextOpp,
                                    onNextOpponent   = nextOpp?.let { next ->
                                        {
                                            withFullDeck {
                                                viewModel.startCampaignBattle(next)
                                                screen = Screen.CAMPAIGN_GAME
                                            }
                                        }
                                    }
                                ) }
                            }
                        }

                        // Náhled právě dohrané bitvy v kampani. Stav hry drží stejný
                        // GameViewModel, takže stačí znovu vykreslit GameScreen v náhledu;
                        // onGameEnd je null, aby se výsledek nezapsal podruhé.
                        Screen.CAMPAIGN_REVIEW -> GameScreen(
                            viewModel     = viewModel,
                            onBackToMenu  = { screen = Screen.CAMPAIGN_RESULT },
                            startInReview = true,
                            onExitReview  = { screen = Screen.CAMPAIGN_RESULT }
                        )

                        // ── Roguelike ─────────────────────────────────────────
                        Screen.ROGUELIKE -> when (roguePhase) {
                            RoguePhase.DRAFT -> RogueDraftScreen(
                                viewModel = viewModel,
                                onBack    = { viewModel.exitRoguelike(); screen = Screen.MODE_ROGUELIKE }
                            )
                            RoguePhase.BATTLE -> GameScreen(
                                viewModel    = viewModel,
                                onBackToMenu = { viewModel.endMatch(); viewModel.exitRoguelike(); screen = Screen.MODE_ROGUELIKE },
                                onGameEnd    = { win ->
                                    PlayerProfileManager.recordGameResult(win = win, online = false, draw = viewModel.gameOver.value.isDraw)
                                    if (win) QuestManager.onRogueWin()
                                    viewModel.onRogueBattleEnd(win)
                                }
                            )
                            RoguePhase.REWARD -> RogueRewardScreen(
                                viewModel = viewModel,
                                onExit    = { viewModel.exitRoguelike(); screen = Screen.MODE_ROGUELIKE },
                                // Menu = jen odejít, run zůstává rozehraný (v paměti + na disku
                                // díky auto-save) – "Vzdát se" ho oproti tomu natvrdo zahodí.
                                onMenu    = { screen = Screen.MODE_ROGUELIKE }
                            )
                            RoguePhase.ENDED -> RogueEndScreen(
                                viewModel = viewModel,
                                onBack    = { viewModel.exitRoguelike(); screen = Screen.MODE_ROGUELIKE }
                            )
                            null -> { screen = Screen.MODE_ROGUELIKE }
                        }
                    } }
                    // Hláška o neúplném balíčku – nad obrazovkou, ze které se hra spouštěla
                    incompleteDeck?.let { deck ->
                        val s = LocalStrings.current
                        ChoiceOverlay(
                            title     = s.dbIncompleteTitle,
                            message   = s.deckIncompletePlayMsg.format(deckTitle(deck.name), deck.totalCards),
                            onDismiss = { incompleteDeck = null },
                            choices   = listOf(
                                Choice(s.close) { incompleteDeck = null },
                                Choice(s.deckIncompleteEdit, primary = true) { incompleteDeck = null; if (screen == Screen.MODE_CONSTRUCTED) openBuilder(screen, modeDeck) else openBuilder() }
                            )
                        )
                    }
                    // Záloha v účtu Google se liší od postupu v telefonu – vybírá hráč, nikdy ne hra sama
                    var demo by remember { mutableStateOf(if (cloudDemo in 1..2) demoCloudChoice(both = cloudDemo == 2) else null) }
                    demo?.let { CloudChoiceOverlay(it, onCloud = { demo = null }, onPhone = { demo = null }) }
                    if (cloudDemo == 3) SignInPanel {}
                    val cloudChoice = CloudSave.choice
                    if (cloudChoice != null && (screen == Screen.MENU || screen == Screen.PROFILE_SETUP)) {
                        CloudChoiceOverlay(cloudChoice, onCloud = { CloudSave.useCloud(this@MainActivity) }, onPhone = { CloudSave.keepPhone(this@MainActivity) })
                    } else if (offerResume && screen == Screen.MENU && !signInGate) {
                        val s = LocalStrings.current
                        ChoiceOverlay(
                            title     = s.matchResumeTitle,
                            message   = s.matchResumeMsg,
                            onDismiss = {},   // ťuknutí vedle nabídku nezavře – hráč by přišel o možnost pokračovat
                            choices   = listOf(
                                Choice(s.matchResumeNo) { offerResume = false; MatchSaveManager.clear() },
                                Choice(s.matchResumeYes, primary = true) { offerResume = false; resumeMatch() }
                            )
                        )
                    }
                    // Přátelé: spojení drží, dokud je hra na obrazovce; výzva se ukáže kdekoli mimo zápas
                    LaunchedEffect(screen, CloudSave.playerName) {
                        if (friendsDemo > 0) return@LaunchedEffect
                        FriendsLink.setPlaying(screen == Screen.GAME || screen == Screen.CAMPAIGN_GAME || screen == Screen.ROGUELIKE, screen == Screen.ONLINE_MP)
                        FriendsLink.refresh()
                    }
                    LaunchedEffect(FriendsLink.room) { if (FriendsLink.room != null) screen = Screen.ONLINE_MP }
                    if (friendsDemo > 0) {
                        remember { FriendsLink.demo(withInvite = friendsDemo == 2, withBubbles = friendsDemo == 4, withChat = friendsDemo == 5); true }
                        if (friendsDemo < 3) FriendsScreen {}   // 3 = jen odznaky v menu, 4 = bubliny se zprávami
                    }
                    // Balíček jde změnit přímo ve výzvě; v Multiplayeru platí ten, který je vybraný v síni
                    val decks = viewModel.decks
                    val inHall = screen == Screen.ONLINE_MP && onlineLobbyVm.selectedDeckIndex.value >= 0
                    val deckIdx = (if (inHall) onlineLobbyVm.selectedDeckIndex.value else viewModel.activeDeckIndex.value)
                        .takeIf { decks.getOrNull(it)?.isValid == true } ?: decks.indexOfFirst { it.isValid }
                    FriendsOverlay(DeckChoice(decks, viewModel.allCards, deckIdx) { i ->
                        viewModel.setActiveDeck(i)
                        if (inHall) onlineLobbyVm.setDeckChoice(i, decks[i].cardIdList())
                    })
                    // Toast overlay – musí být poslední, aby byl nad vším ostatním
                    RewardToastOverlay()
                  } // konec DesignFrame
                }
                } // konec CompositionLocalProvider
            }
        }
    }

    // Návrat do menu po hře: postup se zálohuje hned, ne až při zavření
    private var lastMenuSync = 0L
    private fun syncInMenu() {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastMenuSync > 60_000L) { lastMenuSync = now; CloudSave.sync(this) }
    }

    override fun onStart()   { super.onStart();   FriendsLink.setVisible(this, true) }
    override fun onStop()    { super.onStop();    FriendsLink.setVisible(this, false) }
    override fun onResume()  { super.onResume();  SoundManager.resumeBackgroundMusic(); CloudSave.sync(this) }
    override fun onPause()   { super.onPause();   viewModel.snapshotOnPause(); SoundManager.pauseBackgroundMusic(); CloudSave.sync(this) }
    override fun onDestroy() { super.onDestroy(); SoundManager.stopBackgroundMusic(); SoundManager.releaseSounds() }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUI()
    }

    private fun hideSystemUI() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}

// ── Designový rám ─────────────────────────────────────────────────────────────
// Celé UI je laděné na telefon na šířku (Samsung S23 = 2340×1080, 19,5:9).
// Rám dělá dvě věci:
//
// 1. POMĚR STRAN – obsah drží referenční poměr 19,5:9; na zařízeních s jiným
//    poměrem (tablety ~16:10) se vycentruje s pruhy → rozložení je identické.
//
// 2. MĚŘÍTKO (virtuální rozlišení) – uvnitř rámu se přepíše LocalDensity tak,
//    aby výška rámu byla vždy DESIGN_HEIGHT_DP (výška S23 na šířku v dp).
//    Bez toho by na tabletu byl rám v dp jednotkách větší (nižší density
//    vůči fyzické velikosti) a všechny prvky s pevnou dp velikostí (karty,
//    hrad, mulligan dialog, texty v sp) by vypadaly zmenšené. Takto se každý
//    dp/sp prvek škáluje přesně úměrně = hra vypadá na tabletu jako zvětšený
//    telefon. Na S23 vychází škála 1:1 (žádná změna).
/** Celá obrazovka v herních dp, i s pruhy kolem rámu (mapa kampaně je vyplní). */
internal val LocalScreenSize = androidx.compose.runtime.staticCompositionLocalOf<DpSize?> { null }

@Composable
private fun DesignFrame(content: @Composable () -> Unit) {
    val designAR = 2340f / 1080f   // referenční poměr stran (S23 na šířku)
    val designHeightDp = 411.4f    // 1080 px / density 2.625 = výška S23 v dp
    val known = remember { arrayOfNulls<DpSize>(1) }   // poslední nenulová velikost okna
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        // Při startu nebo zamčení změří Android okno i jako 0×0: poměr by vyšel NaN a hra spadla.
        // Drží se proto poslední známá velikost (obsah i jeho stav zůstanou), před první se nekreslí nic.
        val empty = maxWidth <= 0.dp || maxHeight <= 0.dp
        if (!empty) known[0] = DpSize(maxWidth, maxHeight)
        val win = known[0] ?: return@BoxWithConstraints
        val screenAR = win.width / win.height
        val frameMod =
            if (empty) Modifier.requiredSize(win)
            else if (screenAR > designAR) Modifier.fillMaxHeight().aspectRatio(designAR)
            else                     Modifier.fillMaxWidth().aspectRatio(designAR)
        val density = LocalDensity.current
        val frameHeightPx = with(density) {
            (if (screenAR > designAR) win.height else win.width / designAR).toPx()
        }
        // fontScale = 1f: zamkne i velikost písma. Systémové nastavení "větší písmo"
        // by jinak zvětšilo sp texty vůči dp kartám → texty přetečou (na kartách se
        // 4 řádky popisu vejdou jen při referenčním měřítku písma).
        val scaledDensity = Density(
            density   = frameHeightPx / designHeightDp,
            fontScale = 1f
        )
        // LocalGameDensity: dialogy (vlastní okna) si LocalDensity resetují na
        // systémovou → GameDialog si z něj herní škálování obnoví.
        CompositionLocalProvider(
            LocalDensity     provides scaledDensity,
            LocalGameDensity provides scaledDensity,
            LocalScreenSize  provides with(density) { DpSize((win.width.toPx() / scaledDensity.density).dp, (win.height.toPx() / scaledDensity.density).dp) }
        ) {
            Box(modifier = frameMod) { content() }
        }
    }
}
