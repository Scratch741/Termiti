package com.example.termiti

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

// ─── Adresa lobby serveru ─────────────────────────────────────────────────────
/** Adresa herního serveru; testovací sestavení ji umí přepnout na server v PC (--es server ws://…). */
internal var lobbyWsUrl = "wss://darkmage-game.duckdns.org/lobby"

private fun Throwable.czMessage(): String {
    val s = LanguageManager.currentStrings
    val m = message ?: return s.errUnknown
    return when {
        m.contains("Software caused connection abort", ignoreCase = true) -> s.errNetAbort
        m.contains("Connection refused",               ignoreCase = true) -> s.errRefused
        m.contains("Unable to resolve host",           ignoreCase = true) -> s.errNoHost
        m.contains("No address associated",            ignoreCase = true) -> s.errNotFound
        m.contains("timed out",                        ignoreCase = true) -> s.errTimeout
        m.contains("ECONNRESET",                       ignoreCase = true) -> s.errReset
        m.contains("Network is unreachable",           ignoreCase = true) -> s.errUnreachable
        m.contains("ECONNREFUSED",                     ignoreCase = true) -> s.errRejected
        else                                                               -> s.errUnknownConn
    }
}

/**
 * Verze síťového protokolu klient↔server. Posílá se v JOIN; server odmítne
 * připojení při neshodě (→ VERSION_MISMATCH = "aktualizuj aplikaci").
 *
 * BUMP při KAŽDÉ změně, která rozbije kompatibilitu klient/server:
 *  – změna formátu zpráv (nová povinná pole, přejmenování typů)
 *  – změny v kartách/efektech, které server i klient musí znát stejně
 * Nezávislé na verzi aplikace (versionName) – mění se jen při breaking změnách.
 * Musí odpovídat PROTOCOL_VERSION v server/server.js.
 */
const val PROTOCOL_VERSION = 1

/** Jak dlouho drží jedna ztracená karta střed bojiště, než smí nastoupit další. */
private const val CARD_LOST_HOLD_MS = 700L

/** Pauza mezi animacemi soupeřových karet a před předáním tahu. */
private const val ANIM_GAP_MS = 500L
/** Zprávy, které musí počkat na animace a zachovat pořadí. */
/** Jak dlouho se appka sama vrací do hry (stejně jako lhůta na serveru) a do lobby. */
private const val RECONNECT_WINDOW_MS = 180_000L
private const val LOBBY_RETRY_MS = 20_000L

private val GAME_MESSAGES = setOf("GAME_STATE", "CARD_LOST", "DECISION_REQUEST", "GAME_OVER")

/**
 * Jak dlouho je vidět ZAHRANÁ karta, než ji ve slotu vystřídá karta, kterou
 * spálila/ukradla. Server posílá CARD_LOST dřív než GAME_STATE se zahranou
 * kartou, takže bez tohoto náběhu by se pořadí obrátilo.
 */
private const val PLAYED_BEFORE_LOSS_MS = 1_000L

/**
 * Kartu, kterou zahrál HRÁČ, ukáže discard slot až po doletu animace z ruky
 * (viz FlightOverlay – 300 ms). U vlastních zahrání se proto náběh ztráty
 * o tuhle dobu prodlužuje, jinak by spálená karta stihla slot přebít dřív,
 * než se v něm zahraná karta vůbec objeví (typicky když spálení ukončí kolo).
 */
private const val PLAYED_FLIGHT_MS = 300L

/**
 * Ztráta z karty, kterou právě zahrál soupeř: vzal mi ji z ruky, nebo se jeho kartou někdo přelízl
 * (Studna vědomostí). Server ji posílá PŘED stavem s tou kartou, ukázat se má až po ní.
 */
internal fun lossFromOppCard(ownCard: Boolean, causedByMe: Boolean, causedBySelf: Boolean, fromHand: Boolean, fromOverdraw: Boolean): Boolean =
    causedBySelf || (if (ownCard) causedByMe else !causedByMe && (fromHand || fromOverdraw))

// ─── Fáze aplikace ────────────────────────────────────────────────────────────
enum class OnlinePhase {
    NAME_INPUT,       // zadání přezdívky
    CONNECTING,       // připojování k serveru
    LOBBY,            // připojeno – čekám na akci
    QUEUING,          // v matchmakingové frontě
    MATCH_FOUND,      // nalezen soupeř (přechod do hry) – mezikrok
    GAME_MULLIGAN,    // mulligan fáze
    GAME_PLAYING,     // hra probíhá
    GAME_OVER,        // hra skončila
    ERROR             // chyba připojení
}

// ─── Info o nalezeném zápase ──────────────────────────────────────────────────
data class OnlineMatchInfo(
    val gameId                : String,
    val opponentName          : String,
    val opponentAvatar        : String       = "enemy_icon_1",
    val opponentCardBackSkin  : String       = "card_back_frame",
    val opponentCastleSkin    : String       = "castle_player",
    val opponentWallSkin      : String       = "wall_player",
    /** Prapor soupeře ze serveru; null = starší server → klient ho vylosuje podle jména. */
    val opponentBannerSkin    : String?      = null,
    val opponentLevel         : Int          = -1,
    val opponentAbilities     : List<String> = emptyList(),
    val side                  : String,  // "A" nebo "B"
    val mode                  : String   = "normal",
    val myStats               : OnlineModeStats? = null,   // skóre v daném módu (VS intro)
    val opponentStats         : OnlineModeStats? = null,
    /** Kód soupeře pro přidání do přátel; 0 = server ho neposlal. */
    val opponentCode          : Int      = 0,
    /** Výzva mezi přáteli: bez ratingu, odměna jako za hru proti AI. */
    val friendly              : Boolean  = false
)

// ─── Odložená surovina přijatá ze serveru ────────────────────────────────────
data class OnlinePendingResource(
    val type     : String = "",
    val amount   : Int    = 0,
    val turnsLeft: Int    = 0
)

// ─── Stav hráče přijatý ze serveru ───────────────────────────────────────────
data class OnlinePlayerState(
    val castleHP         : Int                       = 30,
    val wallHP           : Int                       = 15,   // musí sedět se serverem (engine.js)
    val maxWall          : Int                       = MAX_WALL,      // strop hradeb (constructed 40); starý server ho neposílá
    val resources        : Map<String, Int>          = emptyMap(),
    val mines            : Map<String, Int>          = emptyMap(),
    val pendingResources : List<OnlinePendingResource> = emptyList(), // jen myState
    val hand             : List<Card>                = emptyList(),   // jen myState
    val handSize         : Int                       = 0,             // jen oppState
    val deckSize         : Int                       = 0,
    val discardSize      : Int                       = 0,
    val maxHandSize      : Int                       = 7,             // max velikost ruky (7 nebo 8 s extra_hand_card)
    val lastPlayedIdx    : Int?                      = null,          // jen oppState: index zahrané karty
    val discardUsed      : Boolean                   = false,         // jen myState: zahození už použito v tomto kole (1× za kolo)
    val auras            : List<Aura>                = emptyList(),   // trvající efekty (Neprůrazná magie…)
    val auraTickSeq      : Int                       = 0,             // počítadlo spuštěných aur (animace tiku)
    val lastAuraTick     : List<String>              = emptyList(),
    val cardAttackBoost  : Map<String, Int>          = emptyMap(),     // Lich: trvalé posílení útoku karet (baseId → +N)
    val attackCardsThisTurn: Int                     = 0,             // jen myState: útočné karty v tomto tahu (Momentum)
    val uniqueDeck       : Boolean                   = false,         // jen myState: v lízacím balíčku nejsou dvojice
    val damageBonus      : Int                       = 0,             // jen myState: bonus − malus poškození (Krvavý měsíc, Ochromení)
    val fatigueOn        : Boolean                   = false,         // server hraje s Únavou (starší ji neposílá)
    val fatigue          : Int                       = 0              // poslední rána Únavy
)

/** Kde soupeř drží kartu: povytažená v ruce, u odhazovací hromádky (chce ji zahrát), vedle ruky (chce ji zahodit). */
enum class OppHold { LOOK, PLAY, DISCARD }
/** [idx] = pořadí v jeho ruce, [seq] odliší dva stejné dotyky po sobě. */
/** Odpojený soupeř: [missed] z [max] tahů mu už propadlo, pak prohrává. */
data class OppAway(val missed: Int, val max: Int)

data class OppFocus(val idx: Int, val hold: OppHold, val seq: Int = 0)

/** Stav bojiště před prvním GAME_STATE; [start] = null u staršího serveru (hodnoty podle módu). */
internal fun startState(start: JSONObject?, mode: String?): OnlineGameState {
    val constructed = mode != "super_random"
    val hp = if (constructed) CONSTRUCTED_START_CASTLE else 30
    val target = if (constructed) CONSTRUCTED_WIN_TARGET else 70
    return OnlineGameState(
        myState      = OnlinePlayerState(castleHP = start?.optInt("myCastle", hp) ?: hp, wallHP = start?.optInt("myWall", 15) ?: 15),
        oppState     = OnlinePlayerState(castleHP = start?.optInt("oppCastle", hp) ?: hp, wallHP = start?.optInt("oppWall", 15) ?: 15),
        myWinTarget  = start?.optInt("myTarget", target) ?: target,
        oppWinTarget = start?.optInt("oppTarget", target) ?: target
    )
}

// ─── Herní stav (pro GAME_STATE zprávy) ──────────────────────────────────────
data class OnlineGameState(
    val activeSide       : String            = "A",
    val isMyTurn         : Boolean           = false,
    /** Mezistav po kartě, která ukončila tah: ještě „na tahu“, ale hrát už nejde (server turnEnding). */
    val turnEnding       : Boolean           = false,
    /** Předání tahu teď ukončí hru (soupeř už přeskočil s prázdnými balíčky, nebo je poslední tah). Starší server neposílá → false. */
    val passEndsGame     : Boolean           = false,
    val turnNumber       : Int               = 1,
    val myState          : OnlinePlayerState = OnlinePlayerState(),
    val oppState         : OnlinePlayerState = OnlinePlayerState(),
    val myWinTarget      : Int               = 60,  // 60 nebo 65 s extra_castle
    val oppWinTarget     : Int               = 60,  // win target soupeře
    val log              : List<String>      = emptyList(),
    // ── Timer (relativní, bez závislosti na sync hodin) ──────────────────────
    val turnRemainingMs  : Long              = 45_000L, // zbývající ms ve fázi tahu
    val timebankMeMs     : Long              = 60_000L, // zbývající ms v mém timebanku
    val timebankOppMs    : Long              = 60_000L, // zbývající ms v soupeřově timebanku
    val receivedAt       : Long              = 0L,       // System.currentTimeMillis() při přijetí
    /** Odpočet stojí: nový tah čeká, až hráč na tahu doběhne animace (TURN_READY). */
    val turnPaused       : Boolean           = false,
    /** Server umí TURN_READY (posílá turnPaused) – starý server ne. */
    val readySupported   : Boolean           = false,
    /** Kdy přišel stav dalšího tahu, který ještě čeká ve frontě (0 = tah běží). */
    val clockStopAt      : Long              = 0L,
    /** Server přeposílá dotyk karty v ruce (HAND_FOCUS) – starý server ne. */
    val focusSupported   : Boolean           = false,
    /** Server umí zprávy v zápase (EMOTE). */
    val emotesSupported  : Boolean           = false
)

// ─── Statistiky pro jeden herní mód ──────────────────────────────────────────
data class OnlineModeStats(
    val rating : Int = 1000,
    val wins   : Int = 0,
    val losses : Int = 0,
    val draws  : Int = 0,
    val games  : Int = 0
) {
    val winRate: Int get() = if (games > 0) wins * 100 / games else 0
}

/** Skóre v módu ze zprávy serveru (MATCH_FOUND, GAME_OVER); chybí = null. Rating posílá jen GAME_OVER. */
private fun JSONObject.parseModeStats(key: String): OnlineModeStats? =
    optJSONObject(key)?.let { s ->
        OnlineModeStats(
            rating = s.optInt("rating", 1000),
            wins   = s.optInt("wins",   0),
            losses = s.optInt("losses", 0),
            draws  = s.optInt("draws",  0),
            games  = s.optInt("games",  0)
        )
    }

// ─── Výsledek hry ─────────────────────────────────────────────────────────────
data class OnlineGameResult(
    val winner    : String,   // "A" | "B" | "DRAW"
    val winnerName: String?,
    val youWin    : Boolean,
    /** Poražený se po výpadku spojení nevrátil. */
    val away      : Boolean = false,
    /** Číslo hry; starší server ho neposílá (null) – pak se výsledek nepotvrzuje. */
    val gameId    : String? = null,
    val friendly  : Boolean = false
)

// ─── ViewModel ────────────────────────────────────────────────────────────────
class OnlineLobbyViewModel(
    private val allCards: List<Card>,
    private val deviceId: String
) : ViewModel() {

    // ── Lobby stav ────────────────────────────────────────────────────────────
    var phase        = mutableStateOf(OnlinePhase.NAME_INPUT); private set
    var playerName   = mutableStateOf(PlayerProfileManager.profile?.name ?: ""); private set
    var onlineCount  = mutableStateOf(0);  private set
    var queueSize    = mutableStateOf(0);  private set
    var statusMsg    = mutableStateOf(""); private set
    /** Naplánovaná údržba serveru (místní čas, ms; 0 = žádná) a kdy se zavře fronta – zpráva MAINTENANCE. */
    var maintenanceAt      = mutableStateOf(0L); private set
    var maintenanceCloseAt = mutableStateOf(0L); private set
    var maintenanceNote    = mutableStateOf(""); private set
    var errorMsg     = mutableStateOf(""); private set
    var matchInfo    = mutableStateOf<OnlineMatchInfo?>(null); private set
    /** Pozadí bojiště pro tenhle zápas – vybráno JEDNOU při MATCH_FOUND, online hra nikdy není kampaň. */
    var battleBackgroundResId = mutableStateOf(R.drawable.castle_background); private set

    // ── Rating / MMR ──────────────────────────────────────────────────────────
    /** Aktuální rating hráče v módu normal (z WELCOME nebo GAME_OVER) */
    var myRating        = mutableStateOf<Int?>(null); private set
    /** Statistiky hráče pro všechny herní módy (z WELCOME) */
    var allModeStats    = mutableStateOf<Map<String, OnlineModeStats>>(emptyMap()); private set
    /** Rating soupeře v aktuálním zápase (z MATCH_FOUND) */
    var opponentRating  = mutableStateOf<Int?>(null); private set
    /** Změna ratingu po posledním zápase (+25 / -15 / 0) */
    var ratingChange    = mutableStateOf<Int?>(null); private set
    /** Nový rating po posledním zápase */
    var newRating       = mutableStateOf<Int?>(null); private set

    /** -1 = náhodný balíček, 0..2 = index uloženého balíčku */
    var selectedDeckIndex = mutableStateOf(-1); private set

    /** True = hráč čeká v super-náhodné frontě */
    var isSuperRandom = mutableStateOf(false); private set

    /** Předem sestavené IDs z vybraného balíčku; null = náhodný */
    private var _pendingDeckIds: List<String>? = null

    /**
     * Nastav vybraný balíček. Deck IDs se předají hned, aby joinQueue() nemusel
     * řešit lambda capture ani snapshot timing.
     * @param index   -1 = náhodný, 0..2 = uložený balíček
     * @param deckIds 30 base ID karet, nebo null pro náhodný
     */
    fun setDeckChoice(index: Int, deckIds: List<String>? = null) {
        selectedDeckIndex.value = index
        _pendingDeckIds = deckIds
        android.util.Log.d("DECK", "setDeckChoice: index=$index, deckIds=${deckIds?.size ?: "null"}")
        // Ukáže v lobby UI kolik karet bude posláno (předvýběr běží i během připojování / ve hře)
        if (phase.value == OnlinePhase.LOBBY) statusMsg.value = if (deckIds != null) LanguageManager.currentStrings.lobbyDeckReady.format(deckIds.size) else LanguageManager.currentStrings.lobbyDeckRandom
    }

    // ── Herní stav ────────────────────────────────────────────────────────────
    var mulliganHand         = mutableStateOf<List<Card>>(emptyList()); private set
    var mulliganSelected     = mutableStateOf<Set<String>>(emptySet()); private set
    var mulliganSubmitted    = mutableStateOf(false); private set
    var opponentMulliganDone = mutableStateOf(false); private set
    /**
     * Zbývající sekundy mulligan odpočtu; null = timer neběží.
     * Běží dál i po vlastním odeslání – oba klienti ho startují ze stejného
     * serverového deadlinu, takže je to zároveň zbývající čas SOUPEŘE na
     * rozhodnutí (zobrazuje ho „Čekám na soupeře… (N s)").
     */
    var mulliganSecondsLeft  = mutableStateOf<Int?>(null); private set
    private var mulliganTimerJob: Job? = null

    var gameState        = mutableStateOf(OnlineGameState()); private set
    var gameResult       = mutableStateOf<OnlineGameResult?>(null); private set
    /** true po dobu 1s po rozhodující kartě – blokuje vstup, aby bylo vidět co rozhodlo */
    var gameEndPending   = mutableStateOf(false); private set
    var gameLog          = mutableStateOf<List<LogEntry>>(emptyList()); private set
    var lostToOpponent   = mutableStateOf<List<CardHistoryEntry>>(emptyList()); private set
    /**
     * FIFO fronta karet, o které přišel SOUPEŘ ze své RUKY mým přičiněním
     * (BurnCard / StealCard / Zákeřný špeh). Online obdoba offline
     * [GameViewModel.aiHandLossLog] – bojiště ji konzumuje kurzorem, jednu
     * položku na jeden zmizelý rub v soupeřově stripu, a ukáže ghost efekt
     * s lícem ztracené karty.
     *
     * Bez fronty se dřív spoléhalo na singulární lastPlayedCard, jenže
     * GAME_STATE dorazí až PO CARD_LOST a přepíše ho právě zahranou kartou –
     * v okamžiku, kdy se ruka soupeře zmenší, už je akce PLAYED a ghost se
     * nevykreslí vůbec. Fronta na pořadí zpráv nezávisí.
     *
     * Plní se jen z CARD_LOST s `fromHand` = ztráty z BALÍČKU
     * (DecisionBurnOpponent) sem nesmí, jinak by kurzor ujel o položku.
     */
    /** Karty spálené přímo v balíčku (Likvidace); isMine = z mého. */
    var deckBurns = mutableStateOf<List<CardHistoryEntry>>(emptyList()); private set
    /**
     * Výbuchy bomb, které se teprve ukážou: životy přijdou se stavem hned a za všechny naráz, proto se
     * ve zobrazení zatím vrací a ubydou až se svým výbuchem. [bombShown] = kolik jich už je ve stavu
     * započteno (já, soupeř), [bombQueued] = oznámené, stav ještě nepřišel.
     */
    var bombShown = mutableStateOf(0 to 0); private set
    private var bombQueued = 0 to 0
    val bombDamage: Int by lazy { (allCards.find { it.id == "C37" }?.effects?.filterIsInstance<CardEffect.TrapOnDraw>()?.firstOrNull()?.effect as? CardEffect.AttackCastle)?.amount ?: 5 }
    private fun bombAnnounced(mine: Boolean) { bombQueued = if (mine) bombQueued.first + 1 to bombQueued.second else bombQueued.first to bombQueued.second + 1 }
    private fun bombExploded(mine: Boolean) {
        val (m, o) = bombShown.value; val (qm, qo) = bombQueued
        if (mine) { if (m > 0) bombShown.value = m - 1 to o else bombQueued = (qm - 1).coerceAtLeast(0) to qo }
        else      { if (o > 0) bombShown.value = m to o - 1 else bombQueued = qm to (qo - 1).coerceAtLeast(0) }
    }
    /**
     * Únava: server pošle jen poslední ránu (2, 4, 6…), každá nová se tu ukáže zvlášť. [fatigueShown] = poslední
     * ukázaná (já, soupeř); dokud zbývají další, bojiště jejich životy k hradu přičítá ([fatigueOwed]).
     */
    val fatigueShown = mutableStateOf(0 to 0)
    val fatigueDraw  = mutableStateOf<FatigueDraw?>(null)
    private var fatigueJob: Job? = null
    /** Do kdy je přes bojiště nápis „Tvůj tah“ – další Únava počká, i když už běží. */
    private var bannerUntil = 0L

    /** Volá se po každém novém stavu; [turnStart] = právě začal můj tah (nejdřív nápis „Tvůj tah“). */
    private fun playFatigue(turnStart: Boolean) {
        fun owed(): Pair<Int, Int> { val g = gameState.value; val (m, o) = fatigueShown.value; return fatigueOwed(m, g.myState.fatigue) to fatigueOwed(o, g.oppState.fatigue) }
        if (turnStart) bannerUntil = System.currentTimeMillis() + TURN_BANNER_MS + 150L
        if (owed() == 0 to 0 || fatigueJob?.isActive == true) return
        fatigueJob = viewModelScope.launch {
            delay(150L)
            BattleFxClock.awaitIdle(9_000L)
            while (true) {
                (bannerUntil - System.currentTimeMillis()).let { if (it > 0) delay(it) }
                val (m, o) = owed()
                if (m == 0 && o == 0) break
                val mine = m > 0
                val g = gameState.value
                val last = if (mine) fatigueShown.value.first else fatigueShown.value.second
                val amount = last + FATIGUE_STEP
                val castle = if (mine) g.myState.castleHP + m else g.oppState.castleHP + o
                val fast = (if (mine) m else o) > amount
                fun hit() { fatigueShown.value = if (mine) amount to fatigueShown.value.second else fatigueShown.value.first to amount }
                if (castle <= 0) { hit(); continue }   // hrad už padl, další karta by jen zdržovala
                fatigueDraw.value = FatigueDraw(amount, mine, (fatigueDraw.value?.id ?: 0L) + 1L, fast)
                SoundManager.playCardDraw()
                delay(fatigueHitMs(fast))
                BattleFxClock.awaitFatigue()
                hit()
                val ls = LanguageManager.currentStrings
                val who = if (mine) playerName.value else matchInfo.value?.opponentName ?: ls.opponentDefault
                gameLog.value = (gameLog.value + LogEntry.SystemEvent("$who: ${ls.fatigueName}! ${ls.logTrapCastle} −$amount")).takeLast(50)
                delay(fatigueAfterMs(fast))
            }
        }
    }
    var opponentHandLoss = mutableStateOf<List<CardHistoryEntry>>(emptyList()); private set
    var lastPlayedCard   = mutableStateOf<Card?>(null); private set
    var lastPlayedByMe   = mutableStateOf(false); private set
    /** Kolo, ve kterém jsem naposledy zahrál kartu (0 = zatím žádná) – pozná combo od karty z minulého tahu. */
    var myLastPlayTurn   = mutableStateOf(0); private set
    var lastPlayedAction = mutableStateOf<CardAction?>(null); private set
    /**
     * Unikátní id (instance) poslední KARTY ZAHRÁNÍ, kterou jsme už zalogovali do
     * gameLog. Server u některých Decision typů (DecisionBurnOpponent, PeekAndStealHand)
     * záměrně posílá stejné lastPlayedCard ve VÍCE GAME_STATE zprávách po sobě, aby
     * opravil zobrazený "poslední zahraná karta" slot poté, co ho dočasně přepsal
     * CARD_LOST se ztracenou soupeřovou kartou (jinak by slot zůstal navždy ukazovat
     * tu ztracenou kartu). Bez dedup by se stejná karta zalogovala do gameLog 2×.
     */
    private var lastLoggedPlayedCardId: String? = null
    /** Zahrání, které už slot ukázal (karta, kolo, akce) – opakované poslání ho nesmí vrátit přes ztrátu. */
    private var shownPlay: String? = null

    // ── Online Rozhodnutí ─────────────────────────────────────────────────────
    /** Čekající výběr karty (Rozhodnutí); null = žádné */
    var onlinePendingDecision     = mutableStateOf<DecisionState?>(null); private set
    private var onlineDecisionTimerJob: Job? = null
    /** Kámen mudrců: po 1. kroku server pošle ještě druhý výběr. */
    private var nextDecisionStep = false
    /** Můj výběr je otevřený – animace karty počká ([BattleFxHost.deciding]). */
    val decisionOpen: Boolean get() = onlinePendingDecision.value != null || nextDecisionStep
    /** Soupeř vybírá v Rozhodnutí (server OPPONENT_DECIDING); končí dalším stavem hry. */
    var oppDeciding = mutableStateOf(false); private set

    // ── Stav odpojení soupeře ─────────────────────────────────────────────────
    /** Soupeři vypadlo spojení (null = je tu) a kolik tahů mu už propadlo. */
    var oppAway = mutableStateOf<OppAway?>(null); private set

    // ── Sekvenční odhalování ztracených karet ─────────────────────────────────
    /**
     * Zřetězuje zobrazení CARD_LOST eventů ve středu bojiště. Bez toho by se při
     * více ztrátách naráz (Spálená knihovna pálí 2, Prázdná mysl 3, Studna
     * vědomostí může přelíznout obě strany) stihla ukázat jen ta poslední —
     * útočník by nevěděl, co soupeři vlastně shořelo.
     *
     * Každá položka po zobrazení podrží slot [CARD_LOST_HOLD_MS], teprve pak
     * smí nastoupit další. První ztráta v řetězu má náběh [PLAYED_BEFORE_LOSS_MS],
     * aby byla nejdřív vidět karta, která ztrátu způsobila.
     */
    private var cardLostRevealJob: Job? = null
    /**
     * Ztráty z karty, kterou právě zahrál soupeř: server je posílá PŘED stavem s tou kartou. Čekají, až se
     * karta ukáže, a fronta na ně nečeká ([shownLosses]) – jinak by moje karty shořely dřív, než je vidět proč.
     */
    private var lossGate: kotlinx.coroutines.CompletableDeferred<Unit>? = null
    private var lossBeforeGate: Job? = null
    private fun shownLosses(): Job? = if (lossGate != null) lossBeforeGate else cardLostRevealJob
    private fun openLossGate() { lossGate?.complete(Unit); lossGate = null; lossBeforeGate = null }

    // ── Mulligan watchdog ─────────────────────────────────────────────────────
    /**
     * Spustí se když oba hráči potvrdili mulligan.
     * Pokud GAME_STATE nedorazí do 6s (packet loss), force-reconnect.
     */
    private var mulliganWatchdogJob: Job? = null

    // ── Vlastní auto-reconnect ────────────────────────────────────────────────
    /** True = probíhá pokus o znovupřipojení po výpadku */
    var isReconnecting            = mutableStateOf(false);  private set
    private var reconnectAttempts = 0
    /** Do kdy se zkouší návrat: server drží hru nejvýš 60 s (RECONNECT_TIMEOUT_SEC). */
    private var reconnectUntil = 0L
    /** Výpadek v lobby nebo ve frontě: tichý pokus o nové připojení; true/false = znovu do fronty (Super náhodný / Constructed). */
    private var lobbyRetry = false
    /** Spojení spadlo uprostřed hry a od té doby se nepodařilo přihlásit. */
    private var lostInGame = false
    private var requeue: Boolean? = null

    // ── WebSocket ─────────────────────────────────────────────────────────────
    private var ws: WebSocket? = null
    /**
     * Čítač generací spojení – inkrementuje se při každém novém connect().
     * GameListener drží gen z doby svého vzniku; pokud se liší, je považován za zastaralý.
     */
    private var connectionGeneration = 0
    private val httpClient = OkHttpClient.Builder()
        .pingInterval(10, TimeUnit.SECONDS)   // mrtvé spojení se pozná do 10–20 s
        .connectTimeout(6, TimeUnit.SECONDS)
        .build()

    // ── Lobby akce ────────────────────────────────────────────────────────────

    fun setName(name: String) {
        // Odstraň řídicí znaky, ponech jen tisknutelné; max 20 znaků
        playerName.value = name.filter { it >= ' ' && it != '\u007F' }.take(20)
    }

    fun connect() { lobbyRetry = false; requeue = null; open() }

    private fun open() {
        val name = playerName.value.trim()
        if (name.isBlank()) { errorMsg.value = LanguageManager.currentStrings.lobbyEnterNick; return }

        // Zruš předchozí spojení a invaliduj staré listenery novou generací
        ws?.cancel()
        ws = null
        connectionGeneration++
        isReconnecting.value = false
        reconnectAttempts    = 0

        phase.value     = OnlinePhase.CONNECTING
        statusMsg.value = LanguageManager.currentStrings.mpConnecting
        errorMsg.value  = ""

        dial()
    }

    /** Prokázání účtu pro právě otevírané spojení (viz [ServerAuth]). */
    @Volatile private var auth: Map<String, String> = emptyMap()
    /** Místnost z přijaté výzvy, do které čekáme na přítele; null = běžná fronta. */
    private var friendRoom: String? = null

    /** Otevře spojení; bez propustky si nejdřív řekne Googlu o kód. */
    private fun dial() {
        val gen = connectionGeneration
        viewModelScope.launch {
            val fields = ServerAuth.fields()
            if (gen != connectionGeneration) return@launch
            auth = fields
            ws = httpClient.newWebSocket(Request.Builder().url(lobbyWsUrl).build(), GameListener(gen))
        }
    }

    /**
     * Znovu se připoj po chybě – zruší staré WS, resetuje stav a zavolá connect().
     * Používá se z ErrorPanel tlačítka "Zkusit znovu".
     */
    fun retryConnect() {
        errorMsg.value = ""
        connect()
    }

    /** Brána zvolená v síni soubojů (true = Super náhodný); drží se i po zápase. */
    val lobbySuperRandom = mutableStateOf(false)

    /** Vejde do zápasu z přijaté výzvy; soupeř tam přijde stejně. */
    fun joinRoom(room: FriendRoom) {
        lobbySuperRandom.value = room.superRandom
        joinQueue(room.superRandom, room.id)
    }

    fun joinQueue(superRandom: Boolean = false, room: String? = null) {
        errorMsg.value = ""
        friendRoom = room
        if (superRandom) {
            // Super náhodný mód: žádný vlastní balíček, speciální fronta
            val json = JSONObject().apply {
                put("type", "QUEUE_JOIN")
                put("mode", "super_random")
                room?.let { put("room", it) }
            }
            ws?.send(json.toString())
            isSuperRandom.value = true
            phase.value     = OnlinePhase.QUEUING
            statusMsg.value = LanguageManager.currentStrings.lobbySearchingSuperRandom
            return
        }

        val deckIds = _pendingDeckIds
        android.util.Log.d("DECK", "joinQueue: selectedDeckIndex=${selectedDeckIndex.value}, deckIds=${deckIds?.size ?: "null"}")
        // Pokud je vybrán konkrétní balíček ale nemá platná IDs, zablokuj
        if (selectedDeckIndex.value >= 0 && deckIds == null) {
            errorMsg.value = LanguageManager.currentStrings.lobbyDeckNot30
            return
        }
        val json = JSONObject().apply {
            put("type", "QUEUE_JOIN")
            room?.let { put("room", it) }
            if (deckIds != null) {
                val arr = JSONArray()
                deckIds.forEach { arr.put(it) }
                put("deckIds", arr)
            }
        }
        val jsonStr = json.toString()
        android.util.Log.d("DECK", "QUEUE_JOIN payload length=${jsonStr.length}, hasDeckIds=${jsonStr.contains("deckIds")}")
        ws?.send(jsonStr)
        isSuperRandom.value = false
        phase.value     = OnlinePhase.QUEUING
        statusMsg.value = LanguageManager.currentStrings.mpSearching
    }

    fun leaveQueue() {
        send("type" to "QUEUE_LEAVE")
        isSuperRandom.value = false
        phase.value     = OnlinePhase.LOBBY
        statusMsg.value = ""
    }

    /** Konec hry → zůstat připojený, vrátit se do lobby (připraven na nový zápas). */
    fun returnToLobby() {
        resetGameState()
        // Výběr balíčku zůstává: „Hrát znovu" volá returnToLobby() a hned joinQueue() –
        // vynulovaný výběr dřív poslal frontě zápas bez balíčku a server přidělil náhodný.
        isSuperRandom.value     = false
        opponentRating.value    = null
        ratingChange.value      = null
        newRating.value         = null
        phase.value     = OnlinePhase.LOBBY
        statusMsg.value = ""
    }

    /**
     * Kód 1000 server bere jako vzdání. Rozehranou hru proto opouštíme jako výpadek – hráč má minutu na návrat
     * (appka zavřená ze seznamu, systém ji zabil…). Vzdání z nabídky posílá FORFEIT zvlášť.
     */
    private fun closeSocket() {
        val inGame = phase.value == OnlinePhase.GAME_PLAYING || phase.value == OnlinePhase.GAME_MULLIGAN
        if (inGame && forfeitedGame == null && !gameEndPending.value) ws?.close(4001, "away") else ws?.close(1000, "bye")
    }

    fun disconnect() {
        closeSocket()
        lobbyRetry = false; requeue = null; lostInGame = false
        ws = null
        // Zruš i naplánovaný reconnect – jinak by se appka z menu sama připojila zpátky
        connectionGeneration++
        isReconnecting.value = false
        reconnectAttempts    = 0
        forfeitedGame = null; forfeitResent = false
        resetGameState()
        // Po odchodu z multiplayeru se balíček mohl změnit (Tvorba balíčku) → při příštím
        // vstupu do lobby se znovu předvybere aktivní balíček s aktuálními kartami.
        _pendingDeckIds         = null
        selectedDeckIndex.value = -1
        phase.value     = OnlinePhase.NAME_INPUT
        statusMsg.value = ""
        errorMsg.value  = ""
        onlineCount.value = 0
        queueSize.value   = 0
    }


    // ── Mulligan akce ─────────────────────────────────────────────────────────

    fun toggleMulligan(cardId: String) {
        if (mulliganSubmitted.value) return
        val cur = mulliganSelected.value
        mulliganSelected.value =
            if (cardId in cur) cur - cardId else cur + cardId
    }

    fun confirmMulligan() {
        if (mulliganSubmitted.value) return
        // Odpočet po odeslání NERUŠ – běží dál jako zbývající čas soupeře.
        // Zbytečný je jen tehdy, když soupeř už potvrdil.
        if (opponentMulliganDone.value) cancelMulliganTimer()
        mulliganSubmitted.value = true
        val returnIds = mulliganSelected.value.toList()
        sendMulliganDone(returnIds)
        // Pokud soupeř už potvrdil, spusť watchdog – oba potvrdili, čekáme na GAME_STATE
        if (opponentMulliganDone.value) startMulliganWatchdog()
    }

    fun skipMulligan() {
        if (mulliganSubmitted.value) return
        if (opponentMulliganDone.value) cancelMulliganTimer()
        mulliganSubmitted.value = true
        sendMulliganDone(emptyList())
        if (opponentMulliganDone.value) startMulliganWatchdog()
    }

    /** Spustí odpočet [seconds] sekund; po vypršení odešle označené karty (nebo prázdno = žádná výměna). */
    private fun startMulliganTimer(seconds: Int) {
        cancelMulliganTimer()
        mulliganSecondsLeft.value = seconds
        mulliganTimerJob = viewModelScope.launch {
            for (remaining in seconds - 1 downTo 0) {
                delay(1_000)
                mulliganSecondsLeft.value = remaining
            }
            // Timeout – odešli aktuálně označené karty (pokud žádné, chová se jako skip)
            confirmMulligan()
        }
    }

    private fun cancelMulliganTimer() {
        mulliganTimerJob?.cancel()
        mulliganTimerJob = null
        mulliganSecondsLeft.value = null
    }

    private fun startMulliganWatchdog() {
        mulliganWatchdogJob?.cancel()
        mulliganWatchdogJob = viewModelScope.launch {
            delay(6_000L)
            if (phase.value == OnlinePhase.GAME_MULLIGAN && mulliganSubmitted.value) {
                android.util.Log.w("MULLIGAN", "Watchdog: oba potvrdili ale GAME_STATE nedorazil → force reconnect")
                ws?.cancel()   // onFailure → scheduleReconnect → server pošle GAME_STATE znovu
            }
        }
    }

    private fun cancelMulliganWatchdog() {
        mulliganWatchdogJob?.cancel()
        mulliganWatchdogJob = null
    }

    // ── Online Rozhodnutí ─────────────────────────────────────────────────────

    /** Hráč vybral kartu z Decision nabídky – pošleme id serveru. */
    fun resolveOnlineDecision(card: Card) {
        cancelOnlineDecisionTimer()
        nextDecisionStep = onlinePendingDecision.value?.subtitle == LanguageManager.currentStrings.decisionConvertFrom
        onlinePendingDecision.value = null
        // Resource placeholder karty mají ID "__res_MAGIC" apod. — server očekává resType jako chosenId
        val chosenId = if (card.id.startsWith("__res_")) card.id.removePrefix("__res_") else card.id
        sendAction("DECISION_RESPONSE", JSONObject().apply { put("chosenId", chosenId) })
    }

    /** Hráč vybral surovinu v DecisionChooseResource – pošleme resType jako chosenId. */
    fun resolveOnlineResourceDecision(type: ResourceType, amount: Int) {
        cancelOnlineDecisionTimer()
        nextDecisionStep = onlinePendingDecision.value?.subtitle == LanguageManager.currentStrings.decisionConvertFrom
        onlinePendingDecision.value = null
        sendAction("DECISION_RESPONSE", JSONObject().apply { put("chosenId", type.name) })
    }

    private fun startOnlineDecisionTimer(seconds: Int) {
        cancelOnlineDecisionTimer()
        onlineDecisionTimerJob = viewModelScope.launch {
            delay(seconds * 1_000L)
            // Timeout – zavři overlay; server auto-vybere sám
            onlinePendingDecision.value = null
        }
    }

    private fun cancelOnlineDecisionTimer() {
        onlineDecisionTimerJob?.cancel()
        onlineDecisionTimerJob = null
    }

    private fun sendMulliganDone(returnIds: List<String>) {
        val gameId = matchInfo.value?.gameId
        if (gameId == null) {
            android.util.Log.w("MULLIGAN", "sendMulliganDone: matchInfo.gameId je null – posílám bez gameId (server použije player.gameId)")
        }
        val json = JSONObject().apply {
            put("type", "MULLIGAN_DONE")
            if (gameId != null) put("gameId", gameId)
            put("returnIds", JSONArray(returnIds))
        }
        val sent = ws?.send(json.toString())
        android.util.Log.d("MULLIGAN", "sendMulliganDone: gameId=$gameId returnIds=$returnIds ws=${ws != null} sent=$sent")
    }

    // ── Herní akce ────────────────────────────────────────────────────────────

    /**
     * Ruka zamčená od odeslání karty do odpovědi serveru (další GAME_STATE / GAME_ERROR): bez toho šlo
     * na pomalejším zařízení během animace poslat další kartu, kterou server odmítl. Pojistka 6 s.
     */
    var handLocked = mutableStateOf(false); private set
    private var handLockJob: Job? = null
    private fun lockHand() {
        handLocked.value = true
        handLockJob?.cancel()
        handLockJob = viewModelScope.launch { delay(6_000L); handLocked.value = false }
    }
    private fun unlockHand() { handLockJob?.cancel(); handLockJob = null; handLocked.value = false }

    fun playCard(cardId: String) {
        if (handLocked.value || endTurnSent.value || gameState.value.turnEnding) return
        lockHand(); cardAnswered = false
        sendAction("PLAY_CARD", JSONObject().apply { put("cardId", cardId) })
    }

    fun discardCard(cardId: String) {
        if (handLocked.value || endTurnSent.value || gameState.value.turnEnding) return
        lockHand(); cardAnswered = false
        sendAction("DISCARD_CARD", JSONObject().apply { put("cardId", cardId) })
    }

    /**
     * Konec tahu už odešel na server. Stav nového tahu se ukáže, až doběhnou animace mých karet
     * (waitRunningAnimations) – bez tohoto příznaku tlačítko do té doby vypadalo, že na klepnutí nereaguje.
     * Zhasne se stavem, ve kterém už nejsem na tahu, nebo když server konec tahu odmítl / neodpověděl.
     */
    var endTurnSent = mutableStateOf(false); private set
    private var endTurnJob: Job? = null
    /** Podle zpráv hned při přijetí (ne až po frontě s animacemi): server odpověděl na kartu / tah jde ukončit. */
    @Volatile private var cardAnswered = true
    @Volatile private var serverMayEnd = true
    private fun clearEndTurnSent() { endTurnJob?.cancel(); endTurnJob = null; endTurnSent.value = false }
    private fun sendEndTurn(action: String) {
        if (endTurnSent.value) return
        endTurnSent.value = true
        val turn = receivedTurn
        endTurnJob?.cancel()
        endTurnJob = viewModelScope.launch {
            // Právě zahraná karta: konec tahu odejde, až na ni server odpoví (tah mohla ukončit sama)
            var left = 6_000L
            if (!cardAnswered) { while (!cardAnswered && left > 0) { delay(20L); left -= 20L }; delay(80L) }   // Rozhodnutí chodí hned po stavu
            if (!serverMayEnd) { endTurnSent.value = false; return@launch }
            sendAction(action, JSONObject())
            delay(6_000L)
            if (receivedTurn == turn) endTurnSent.value = false
        }
    }

    fun endTurn() = sendEndTurn("END_TURN")

    fun skipTurn() = sendEndTurn("SKIP_TURN")

    /** Hra, kterou jsem vzdal a server konec ještě nepotvrdil (null = žádná). */
    @Volatile private var forfeitedGame: String? = null
    /** Spojení se mezitím obnovilo a vzdání šlo znovu. */
    @Volatile private var forfeitResent = false

    /**
     * Na serveru žádná moje hra neběží (WELCOME inGame=false): herní zpráva, která pak přijde, je výsledek hry
     * skončené během výpadku. Ukáže se rovnou – bez návratu na bojiště a bez čekání na animace.
     */
    @Volatile private var noLiveGame = false
    @Volatile private var lateGameId: String? = null

    /** Výsledek je zpracovaný a odměna uložená → server ho může zahodit. */
    fun ackResult(gameId: String?) {
        if (!gameId.isNullOrEmpty()) send("type" to "RESULT_ACK", "gameId" to gameId)
    }

    /** Zpráva o hře skončené během výpadku. true = už zpracovaná hra, zahodit. */
    private fun lateMessage(json: JSONObject): Boolean {
        val type = json.optString("type")
        if (!noLiveGame || type != "GAME_RESUME" && type != "GAME_STATE" && type != "GAME_OVER") return false
        json.optString("gameId").takeIf { it.isNotEmpty() }?.let { lateGameId = it }
        if (PlayerProfileManager.alreadyRewarded(lateGameId)) {
            if (type == "GAME_OVER") ackResult(lateGameId)
            return true
        }
        json.put("_late", true)
        if (type == "GAME_STATE") json.remove("lastPlayedCard")   // poslední karta se už znovu nepřehrává
        return false
    }

    /** Vzdání hry – okamžitě registruje prohru a přejde do GAME_OVER bez čekání. */
    fun forfeit() {
        // Pošli serveru – ten ukončí hru a pošle GAME_OVER oběma hráčům
        sendAction("FORFEIT", JSONObject())
        forfeitedGame = matchInfo.value?.gameId; forfeitResent = false
        // Nastav výsledek lokálně ihned pro okamžitou odezvu UI;
        // server přepíše gameResult svou GAME_OVER zprávou (stejná hodnota)
        gameResult.value = OnlineGameResult(
            winner     = "OPP",
            winnerName = matchInfo.value?.opponentName ?: LanguageManager.currentStrings.opponentDefault,
            youWin     = false,
            gameId     = matchInfo.value?.gameId
        )
        phase.value = OnlinePhase.GAME_OVER
        // WebSocket zůstane otevřený → hráč se normálně vrátí do lobby přes overlay
    }

    // ── Zprávy v zápase (číslo do EMOTES); limity hlídá server, tady jen zašednou tlačítka ──
    val myEmote  = mutableStateOf<Emote?>(null)
    val oppEmote = mutableStateOf<Emote?>(null)
    private var emoteSeq = 0
    private var emotesSent by mutableStateOf(emptyList<Long>())
    private var mutedGame by mutableStateOf<String?>(null)
    /** Ztlumení platí jen pro tenhle zápas; soupeř se o něm nedozví. */
    val emotesMuted: Boolean get() = mutedGame != null && mutedGame == matchInfo.value?.gameId
    fun toggleEmotesMuted() { mutedGame = if (emotesMuted) null else matchInfo.value?.gameId; if (emotesMuted) oppEmote.value = null }

    /** Za kolik ms půjde poslat další zpráva (0 = hned). */
    fun emoteWait(now: Long = android.os.SystemClock.elapsedRealtime()): Long {
        val recent = emotesSent.filter { now - it < 60_000L }
        val gap = recent.lastOrNull()?.let { it + 5_000L - now } ?: 0L
        val cap = if (recent.size >= 3) recent[recent.size - 3] + 60_000L - now else 0L
        return maxOf(gap, cap, 0L)
    }

    fun sendEmote(id: Int) {
        if (emoteWait() > 0L || !gameState.value.emotesSupported || phase.value != OnlinePhase.GAME_PLAYING) return
        emotesSent = (emotesSent + android.os.SystemClock.elapsedRealtime()).takeLast(3)
        showEmote(myEmote, id)
        sendAction("EMOTE", JSONObject().put("id", id))
    }

    private fun showEmote(target: androidx.compose.runtime.MutableState<Emote?>, id: Int) {
        if (id !in 0 until EMOTE_COUNT) return   // novější server může znát víc zpráv
        val e = Emote(id, ++emoteSeq)
        target.value = e
        viewModelScope.launch { delay(3500L); if (target.value == e) target.value = null }
    }

    /** Karta v ruce soupeře, které se právě dotýká (pořadí v ruce), null = žádná. */
    var oppFocus = mutableStateOf<OppFocus?>(null); private set
    private var oppFocusSeq = 0
    private var oppFocusJob: Job? = null
    private var focusSent: Pair<String?, String> = null to "look"
    private var focusJob: Job? = null

    private fun onOpponentFocus(idx: Int, mode: String) {
        oppFocusJob?.cancel()
        if (idx >= 0) {
            oppFocus.value = OppFocus(idx, OppHold.entries.firstOrNull { it.name.equals(mode, true) } ?: OppHold.LOOK, ++oppFocusSeq)
        } else if (mode == "play" || mode == "discard") {
            // Kartu opravdu zahrál/zahodil: rub počká tam, kde ho drží, než přijde stav a odletí na hromádku
            oppFocusJob = viewModelScope.launch { delay(2500L); oppFocus.value = null }
        } else oppFocus.value = null
    }

    /**
     * Karta, kterou hráč drží nebo má zvětšenou ([cardId], null = žádnou) → soupeř uvidí vysunutý rub. Bez identity
     * karty, nanejvýš 10× za sekundu. [mode]: look = povytažená, play / discard = puštění by ji zahrálo / zahodilo.
     */
    fun holdCard(cardId: String?, mode: String = "look") {
        focusJob?.cancel()
        focusJob = viewModelScope.launch {
            delay(100L)
            if (cardId to mode == focusSent || !gameState.value.focusSupported || phase.value != OnlinePhase.GAME_PLAYING) return@launch
            focusSent = cardId to mode
            sendAction("HAND_FOCUS", JSONObject().put("cardId", cardId ?: "").put("mode", mode))
        }
    }

    private fun sendAction(action: String, data: JSONObject) {
        if (action != "HAND_FOCUS") CrashReporter.lastAction = action
        val gameId = matchInfo.value?.gameId ?: return
        val json = JSONObject().apply {
            put("type", "GAME_ACTION")
            put("gameId", gameId)
            put("action", action)
            put("data", data)
        }
        ws?.send(json.toString())
    }

    // ── WebSocket listener ────────────────────────────────────────────────────

    /**
     * @param gen Generace spojení v době vzniku listeneru.
     * Pokud se [connectionGeneration] změní (nové connect()), tento listener je zastaralý
     * a tiše ignoruje všechny callbacky – zabraňuje přepsání stavu novějšího spojení.
     */
    private inner class GameListener(private val gen: Int) : WebSocketListener() {

        private fun isStale() = gen != connectionGeneration

        override fun onOpen(webSocket: WebSocket, response: Response) {
            if (isStale()) { webSocket.cancel(); return }
            val abilitiesArr = JSONArray().apply {
                PlayerProfileManager.profile?.activeAbilities?.forEach { put(it) }
            }
            webSocket.send(JSONObject().apply {
                put("type",             "JOIN")
                put("protocolVersion",  PROTOCOL_VERSION)
                put("resultAck",        true)   // umím potvrdit výsledek (RESULT_ACK)
                put("name",             playerName.value.trim())
                put("avatar",           PlayerProfileManager.profile?.avatar ?: "player_icon_1")
                put("cardBackSkin",     PlayerProfileManager.profile?.cardBackSkin  ?: "card_back_frame")
                put("castleSkin",       playerCastleSet().castle)
                put("wallSkin",         playerCastleSet().wall)
                put("bannerSkin",       playerBannerSkin())
                put("level",            PlayerProfileManager.profile?.level  ?: 1)
                put("activeAbilities",  abilitiesArr)
                put("deviceId",         deviceId)
                auth.forEach { (k, v) -> put(k, v) }
            }.toString())
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            if (isStale()) return
            handleMessage(text)
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            if (isStale()) return
            viewModelScope.launch {
                if (isStale()) return@launch
                if (!retryAfterLoss()) {
                    phase.value    = OnlinePhase.ERROR
                    errorMsg.value = LanguageManager.currentStrings.lobbyConnectFailed.format(t.czMessage())
                    isReconnecting.value = false
                }
            }
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            if (isStale()) return
            if (code != 1000) {
                viewModelScope.launch {
                    if (isStale()) return@launch
                    if (!retryAfterLoss()) {
                        phase.value    = OnlinePhase.ERROR
                        errorMsg.value = LanguageManager.currentStrings.lobbyConnectionLost.format(code.toString())
                        isReconnecting.value = false
                    }
                }
            }
        }
    }

    /** Spojení spadlo: ve hře i v lobby se zkus vrátit sám. false = nemá smysl, ukaž chybu. */
    private fun retryAfterLoss(): Boolean {
        val now = System.currentTimeMillis()
        when (phase.value) {
            OnlinePhase.GAME_PLAYING, OnlinePhase.GAME_MULLIGAN -> {
                lostInGame = true
                if (!isReconnecting.value) reconnectUntil = now + RECONNECT_WINDOW_MS
                if (now >= reconnectUntil) return false
                scheduleReconnect()
            }
            OnlinePhase.LOBBY, OnlinePhase.QUEUING -> {
                requeue = if (phase.value == OnlinePhase.QUEUING && friendRoom == null) isSuperRandom.value else null
                reconnectUntil = now + LOBBY_RETRY_MS
                reopenLobby(300L)
            }
            OnlinePhase.CONNECTING -> {
                if (!lobbyRetry || now >= reconnectUntil) { lobbyRetry = false; requeue = null; return false }
                reopenLobby(2000L)
            }
            else -> return false
        }
        return true
    }

    private fun reopenLobby(wait: Long) {
        lobbyRetry = true
        phase.value = OnlinePhase.CONNECTING
        val gen = connectionGeneration
        viewModelScope.launch {
            delay(wait)
            if (lobbyRetry && gen == connectionGeneration && phase.value == OnlinePhase.CONNECTING) open()
        }
    }

    /** Naplánuje pokus o znovupřipojení: první skoro hned, další nejvýš po 3 s (lhůta na serveru běží). */
    private fun scheduleReconnect() {
        isReconnecting.value = true
        reconnectAttempts++
        val delayMs  = (reconnectAttempts * 1000L - 500L).coerceAtMost(3_000L)
        val snapGen  = connectionGeneration          // zapamatuj si generaci v době naplánování
        viewModelScope.launch {
            delay(delayMs)
            // Přeruš pokud mezitím přišlo nové manuální connect()
            if (!isReconnecting.value || snapGen != connectionGeneration) return@launch
            connectionGeneration++
            dial()
        }
    }

    // ── Zpracování zpráv ──────────────────────────────────────────────────────

    /**
     * Herní zprávy se zpracovávají po jedné: karta soupeře se ukáže, až doběhne animace té předchozí
     * a uplyne [ANIM_GAP_MS]; tah se předá až po poslední. Ostatní zprávy jdou rovnou.
     */
    private val gameQueue = kotlinx.coroutines.channels.Channel<JSONObject>(kotlinx.coroutines.channels.Channel.UNLIMITED)
    private val queued = java.util.concurrent.atomic.AtomicInteger(0)
    /** Poslední zpracovaná karta byla soupeřova – další zpráva počká na její animaci. */
    private var holdForOpp = false
    @Volatile private var queueGen = 0
    private var lastGateCardId: String? = null
    /** Plný stav s předáním tahu mně; do konce animací se ukazuje stav bez něj. */
    private var handover: OnlineGameState? = null

    private fun clearGameQueue() {
        while (gameQueue.tryReceive().isSuccess) queued.decrementAndGet()
        holdForOpp = false; lastGateCardId = null; handover = null; openLossGate()
    }

    /** Konec animací + pauza; při nahromaděné frontě se zkracuje, ať hra nezůstane pozadu. */
    private suspend fun waitAnimations() {
        val behind = queued.get() > 4
        shownLosses()?.takeIf { it.isActive }?.let { kotlinx.coroutines.withTimeoutOrNull(4000L) { it.join() } }
        val any = BattleFxClock.awaitIdle(if (behind) 1500L else 9000L)
        delay(if (behind) 200L else if (any && BattleFxClock.shortGap) BattleFxClock.SHORT_GAP_MS else ANIM_GAP_MS)
    }

    /** Jako [waitAnimations], ale pauza jen tehdy, když nějaká animace opravdu běžela. */
    private suspend fun waitRunningAnimations() {
        val behind = queued.get() > 4
        shownLosses()?.takeIf { it.isActive }?.let { kotlinx.coroutines.withTimeoutOrNull(4000L) { it.join() } }
        if (BattleFxClock.awaitIdle(if (behind) 1500L else 9000L) && !behind) delay(BattleFxClock.SHORT_GAP_MS)
    }

    private suspend fun processGameMessage(json: JSONObject) {
        if (json.optBoolean("_late")) { dispatch(json).join(); return }
        val gen = queueGen
        val isState = json.optString("type") == "GAME_STATE"
        val lpc  = if (isState) json.optJSONObject("lastPlayedCard")?.optString("id") else null
        val new  = lpc != null && lpc != lastGateCardId
        val mine = json.optBoolean("lastPlayedByMe", false)
        val oppCard = new && !mine
        // Předání tahu bez nové karty (server posílá kartu, která tah ukončila, zvlášť a hned
        // po ní začátek dalšího tahu): lízání, suroviny a tiky aur až po doběhnutí animací,
        // i mé vlastní karty. Když nic neběží, nečeká se.
        val turnChange = isState && !new && json.optBoolean("isMyTurn", false) != gameState.value.isMyTurn
        // Moje vlastní další karta nikdy nečeká
        // První stav po návratu do hry (nebo restartu appky): na obrazovce nic není, není na co čekat ani co podržet
        val fresh = isState && gameState.value.receivedAt == 0L
        if (fresh) Unit
        else if (holdForOpp && !(new && mine) || oppCard) waitAnimations()
        else if (turnChange) waitRunningAnimations()
        if (gen != queueGen) return
        holdForOpp = false
        if (new) lastGateCardId = lpc
        val wasMine = gameState.value.isMyTurn
        json.put("_hold", isState && !fresh && oppCard && !wasMine && json.optBoolean("isMyTurn", false))
        dispatch(json).join()
        if (json.optString("type") != "CARD_LOST") openLossGate()
        if (oppCard) holdForOpp = true
        if (handover != null) {
            waitAnimations()
            // Mezitím mohl přijít TURN_TIMER a stav nahradit kopií s rozběhnutým časem – vezmi ten aktuální.
            // (Porovnání s původním objektem tu nechalo hráče bez karet a odpočtu do konce tahu.)
            handover?.let { full -> handover = null; gameState.value = applyLateTimer(full); maybeSendReady(); playFatigue(turnStart = true) }
            holdForOpp = false
        }
    }
    private val gameQueueJob = viewModelScope.launch {
        for (m in gameQueue) {
            queued.decrementAndGet()
            try { processGameMessage(m) } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        }
    }

    private fun handleMessage(raw: String) {
        val json = try { JSONObject(raw) } catch (e: Exception) { return }
        json.put("_at", System.currentTimeMillis())
        // Server posílá stav nového tahu vždy před jeho TURN_TIMER (starší server v něm stranu neuvádí)
        when (json.optString("type")) {
            "DECISION_REQUEST" -> serverMayEnd = false
            "GAME_ERROR"       -> cardAnswered = true
            "GAME_STATE" -> {
                serverMayEnd = json.optBoolean("isMyTurn", false) && !json.optBoolean("turnEnding", false)
                cardAnswered = true
                lastActiveSide = json.optString("activeSide").ifEmpty { null }
                val key = json.optInt("turnNumber", 1) to json.optString("activeSide", "A")
                val old = receivedTurn
                receivedTurn = key
                if (old != null && old != key) {
                    endedTurn = EndedTurn(old.first, old.second, json.optLong("_at"))
                    // Jsme na síťovém vlákně, stav se smí měnit jen na hlavním
                    viewModelScope.launch { gameState.value = stopEndedClock(gameState.value) }
                }
            }
            "TURN_TIMER" -> json.put("_side", lastActiveSide ?: "")
        }
        // Hned při příjmu, ne až ve frontě: fronta čeká na animaci a ta na konec výběru
        if (json.optString("type") == "GAME_STATE" || json.optString("type") == "GAME_OVER") { oppDeciding.value = false; nextDecisionStep = false }
        if (json.optString("type") == "WELCOME") {
            noLiveGame = json.has("inGame") && !json.optBoolean("inGame"); lateGameId = null
            if (forfeitedGame != null) forfeitResent = true
            queueGen++   // rozdělaná zpráva z doby před výpadkem se už nesmí ukázat
            if (isReconnecting.value || json.optBoolean("inGame")) while (gameQueue.tryReceive().isSuccess) queued.decrementAndGet()
        }
        // Vzdaná hra je pro mě u konce (výsledek i odměna už proběhly) – její zprávy po návratu nečti
        if (forfeitResent && json.optString("type").let { it in GAME_MESSAGES || it == "GAME_MULLIGAN" || it == "GAME_RESUME" }) {
            if (json.optString("type") == "GAME_OVER") { forfeitedGame = null; forfeitResent = false; ackResult(json.optString("gameId")) }
            return
        }
        if (json.optString("type") == "MATCH_FOUND") { forfeitResent = false; noLiveGame = false }
        if (lateMessage(json)) return
        if (json.optString("type") in GAME_MESSAGES) { queued.incrementAndGet(); gameQueue.trySend(json) }
        else dispatch(json)
    }

    private fun dispatch(json: JSONObject): Job {
        return viewModelScope.launch {
            when (json.optString("type")) {

                "WELCOME" -> {
                    ServerAuth.remember(json)
                    val code = json.optInt("code", 0)
                    PlayerProfileManager.profile?.let { if (code > 0 && it.code != code) PlayerProfileManager.save(it.copy(code = code)) }
                    maintenanceAt.value = 0L   // platný plán server pošle hned po WELCOME (MAINTENANCE)
                    onlineCount.value    = json.optInt("online", 0)
                    queueSize.value      = json.optInt("queue",  0)
                    // Načti statistiky ze všech módů (ratings = { normal: {...}, super_random: {...} })
                    val ratingsObj = json.optJSONObject("ratings")
                    if (ratingsObj != null) {
                        val parsed = mutableMapOf<String, OnlineModeStats>()
                        for (mode in ratingsObj.keys()) {
                            val m = ratingsObj.optJSONObject(mode) ?: continue
                            parsed[mode] = OnlineModeStats(
                                rating = m.optInt("rating", 1000),
                                wins   = m.optInt("wins",   0),
                                losses = m.optInt("losses", 0),
                                draws  = m.optInt("draws",  0),
                                games  = m.optInt("games",  0)
                            )
                        }
                        allModeStats.value = parsed
                        myRating.value = parsed["normal"]?.rating
                    }
                    val forfeited = forfeitedGame
                    if (forfeited != null) {
                        // Vzdání se při výpadku nemuselo doručit: pošli ho znovu a do hry se nevracej
                        send("type" to "GAME_ACTION", "gameId" to forfeited, "action" to "FORFEIT")
                        if (phase.value != OnlinePhase.GAME_OVER) { phase.value = OnlinePhase.LOBBY; statusMsg.value = LanguageManager.currentStrings.lobbyConnected }
                    } else if (json.optBoolean("inGame")) {
                        // Hra běží (výpadek, ruční nový pokus i appka spuštěná znovu): začni na čistém stole,
                        // server hned pošle GAME_RESUME a stav. Bez resetu by se nový stav porovnával se starým.
                        resetGameState(preserveMatchInfo = true, keepQueue = true)
                        phase.value     = OnlinePhase.CONNECTING
                        statusMsg.value = LanguageManager.currentStrings.onlineResuming
                        errorMsg.value  = ""
                    } else if (json.has("inGame") && (isReconnecting.value || lostInGame)) {
                        // Server hru už nemá (skončila, nebo se restartoval) → lobby s vysvětlením;
                        // výsledek hry, pokud ho server schoval, přijde hned za tím a přepne na konec hry
                        resetGameState(preserveMatchInfo = true, keepQueue = true)
                        phase.value     = OnlinePhase.LOBBY
                        statusMsg.value = ""
                        errorMsg.value  = LanguageManager.currentStrings.onlineGameGone
                    } else if (isReconnecting.value) {
                        // Auto-reconnect proběhl – přejdi do lobby a čekej, zda server
                        // pošle GAME_MULLIGAN / GAME_STATE pro obnovení hry.
                        // Pokud server hru nezná (restart bez persistence), klient
                        // správně zůstane v lobby místo aby uvízl v herní fázi.
                        // preserveMatchInfo = true: matchInfo (gameId, side …) zůstane,
                        // aby sendAction() mohlo odeslat akci po příchodu GAME_STATE.
                        // Zprávy po WELCOME už můžou čekat ve frontě; starší zahodil handleMessage při jeho příjmu
                        resetGameState(preserveMatchInfo = true, keepQueue = true)
                        phase.value     = OnlinePhase.LOBBY
                        statusMsg.value = "Reconnect ✓"
                        errorMsg.value  = ""
                    } else {
                        val inGame = phase.value == OnlinePhase.GAME_MULLIGAN ||
                                     phase.value == OnlinePhase.GAME_PLAYING
                        if (!inGame) {
                            phase.value      = OnlinePhase.LOBBY
                            statusMsg.value  = LanguageManager.currentStrings.lobbyConnected
                        }
                    }
                    android.util.Log.d("WELCOME", "WELCOME: isReconnecting=${isReconnecting.value} phase→${phase.value}")
                    isReconnecting.value = false
                    reconnectAttempts    = 0
                    // Výpadek ve frontě: po návratu do lobby pokračuj v hledání
                    lostInGame = false
                    val again = requeue
                    lobbyRetry = false; requeue = null
                    if (again != null && phase.value == OnlinePhase.LOBBY) joinQueue(again)
                }

                "COUNT" -> {
                    onlineCount.value = json.optInt("online", 0)
                    queueSize.value   = json.optInt("queue",  0)
                }

                // Plán údržby (at = 0 → zrušeno); časy převedené na místní hodiny podle serverTimeMs
                "MAINTENANCE" -> {
                    val at = json.optLong("at", 0L)
                    val shift = System.currentTimeMillis() - json.optLong("serverTimeMs", System.currentTimeMillis())
                    maintenanceAt.value      = if (at > 0) at + shift else 0L
                    maintenanceCloseAt.value = if (at > 0) json.optLong("closeAt", at) + shift else 0L
                    maintenanceNote.value    = json.optString("msg", "")
                }

                "QUEUE_OK" -> {
                    phase.value     = OnlinePhase.QUEUING
                    statusMsg.value = LanguageManager.currentStrings.lobbyInQueue
                }

                "MATCH_FOUND", "GAME_RESUME" -> {
                    val resume = json.optString("type") == "GAME_RESUME"
                    if (!resume) { forfeitedGame = null; clearGameQueue() }
                    val sameGame = resume && matchInfo.value?.gameId == json.optString("gameId", "")
                    val oppAbilitiesArr = json.optJSONArray("opponentActiveAbilities")
                    val oppAbilities = buildList {
                        if (oppAbilitiesArr != null) {
                            for (i in 0 until oppAbilitiesArr.length()) {
                                val a = oppAbilitiesArr.optString(i)
                                if (a.isNotEmpty()) add(a)
                            }
                        }
                    }
                    // Skóre v daném módu (výhry/prohry) posílá server pro VS intro – viz parseModeStats
                    // Pozadí vybírá server (jednou za zápas), aby ho oba hráči viděli stejné –
                    // klient si ho už nesmí losovat sám (viz battleBackgroundDrawable).
                    battleBackgroundResId.value = battleBackgroundDrawable(json.optString("background", "castle_background"))
                    matchInfo.value = OnlineMatchInfo(
                        gameId               = json.optString("gameId", ""),
                        opponentName         = json.optString("opponentName", LanguageManager.currentStrings.opponentDefault),
                        opponentAvatar       = json.optString("opponentAvatar", "enemy_icon_1"),
                        opponentCardBackSkin = json.optString("opponentCardBackSkin", "card_back_frame"),
                        opponentCastleSkin   = json.optString("opponentCastleSkin",   "castle_player"),
                        opponentWallSkin     = json.optString("opponentWallSkin",     "wall_player"),
                        opponentBannerSkin   = json.optString("opponentBannerSkin", "").takeIf { it.isNotEmpty() },
                        opponentLevel        = json.optInt("opponentLevel", -1),
                        opponentAbilities    = oppAbilities,
                        side                 = json.optString("side", "A"),
                        mode                 = json.optString("mode", "normal"),
                        myStats              = json.parseModeStats("myStats"),
                        opponentStats        = json.parseModeStats("opponentStats"),
                        opponentCode         = json.optInt("opponentCode"),
                        friendly             = json.optBoolean("friendly")
                    )
                    // Log nového zápasu začíná pasivními schopnostmi obou stran – stejně jako
                    // offline (GameViewModel.logStartAbilities): ikona, název a popis každé z nich.
                    if (!sameGame || gameLog.value.isEmpty()) matchInfo.value?.let { info ->
                        val mine = PlayerProfileManager.profile?.activeAbilities
                            ?.mapNotNull { PassiveAbility.fromId(it) } ?: emptyList()
                        val myAvatar = PlayerProfileManager.profile?.avatar ?: "player_icon_1"
                        gameLog.value =
                            info.opponentAbilities.mapNotNull { PassiveAbility.fromId(it) }.map {
                                LogEntry.AbilityEvent(it, actorName = info.opponentName, isMe = false, ownerAvatar = info.opponentAvatar)
                            } + mine.map {
                                LogEntry.AbilityEvent(it, actorName = "Hráč", isMe = true, ownerAvatar = myAvatar)
                            }
                    }
                    // Načti rating hráče i soupeře z MATCH_FOUND
                    if (!json.isNull("myRating"))       myRating.value       = json.optInt("myRating", 1000)
                    if (!json.isNull("opponentRating")) opponentRating.value = json.optInt("opponentRating", 1000)
                    ratingChange.value = null  // vyresetuj změnu z předchozího zápasu
                    // Nepřecházíme do GAME_MULLIGAN hned – čekáme na GAME_MULLIGAN ze serveru
                    if (!resume) statusMsg.value = LanguageManager.currentStrings.lobbyOpponentFoundPreparing
                }

                "GAME_MULLIGAN" -> {
                    val handJson   = json.optJSONArray("hand")
                    val timeoutMs  = json.optInt("timeoutMs", 30_000)
                    mulliganHand.value         = parseCardArray(handJson)
                    mulliganSelected.value     = emptySet()
                    // done = po návratu do hry: mulligan už proběhl, jen čekáme na soupeře
                    // (server druhou výměnu nedovolí). Odpočet pak jen ukazuje soupeřův čas.
                    mulliganSubmitted.value    = json.optBoolean("done", false)
                    opponentMulliganDone.value = false
                    lastPlayedCard.value       = null   // čistý stav pro novou hru
                    lastPlayedByMe.value       = false
                    myLastPlayTurn.value       = 0
                    lastLoggedPlayedCardId     = null
                    shownPlay                  = null; clearEndTurnSent()
                    cancelMulliganWatchdog()            // reset při reconnectu / novém mulliganu
                    // Bojiště je vidět už pod výměnou karet: hrady musí mít startovní výšku hned, jinak by
                    // s prvním stavem ze serveru „dorostly“ (Constructed začíná na 50, výchozí stav má 30).
                    if (gameState.value.receivedAt == 0L) gameState.value = startState(json.optJSONObject("start"), matchInfo.value?.mode)
                    phase.value = OnlinePhase.GAME_MULLIGAN
                    // Klient dostane timer o 2s kratší než serverový deadline → stihne
                    // poslat MULLIGAN_DONE dřív, než server auto-confirmuje s prázdným polem
                    startMulliganTimer(((timeoutMs / 1_000) - 2).coerceAtLeast(3))
                    android.util.Log.d("MULLIGAN", "GAME_MULLIGAN přijato: hand=${mulliganHand.value.size} karet, timeout=${timeoutMs}ms")
                }

                "MULLIGAN_OK" -> {
                    // Server potvrdil mulligan, updatuj ruku
                    val handJson = json.optJSONArray("hand")
                    mulliganHand.value = parseCardArray(handJson)
                }

                "OPPONENT_MULLIGAN_DONE" -> {
                    opponentMulliganDone.value = true
                    // Pokud jsme také potvrdili, spusť watchdog – oba potvrdili, čekáme na GAME_STATE.
                    // Odpočet už nemá co měřit (soupeř rozhodl) → zruš, ať zmizí ze zprávy o čekání.
                    if (mulliganSubmitted.value) {
                        cancelMulliganTimer()
                        startMulliganWatchdog()
                    }
                }

                "GAME_STATE" -> {
                    unlockHand()
                    if (bombQueued != 0 to 0) {
                        bombShown.value = (bombShown.value.first + bombQueued.first) to (bombShown.value.second + bombQueued.second)
                        bombQueued = 0 to 0
                    }
                    val parsed = parseGameState(json)
                    // Stav před zahranou kartou – kolik ubrala nebo postavila (denní úkoly). Po restartu appky ho neznáme.
                    val questBefore = if (matchInfo.value != null) gameState.value else null
                    val wasMyTurn = gameState.value.isMyTurn
                    // První stav hry nebo návrat do ní: dřívější Únava se znovu nepřehrává
                    if (gameState.value.receivedAt == 0L) fatigueShown.value = parsed.myState.fatigue to parsed.oppState.fatigue
                    if (!parsed.isMyTurn) clearEndTurnSent()
                    if (json.optBoolean("_hold")) {
                        // Soupeř kartou ukončil tah: nejdřív ať doběhne její animace – bez mého tahu a nově líznutých karet
                        val before = gameState.value.myState
                        val known = before.hand.map { it.id }.toSet()
                        val rest = parsed.myState.hand.filter { it.id in known }
                        handover = parsed
                        // Tiky mých aur až s mým tahem (po banneru „Tvůj tah“), ne už během dohrávání soupeřovy karty.
                        // Čas: soupeřův tah skončil – ukazuje se zastavený, můj odpočet ještě neběží.
                        val prev = gameState.value
                        val prevLeft = prev.clocks(System.currentTimeMillis()).second.turnMs
                        gameState.value = parsed.copy(
                            isMyTurn = false,
                            myState = parsed.myState.copy(hand = rest, deckSize = if (rest.size < parsed.myState.hand.size) before.deckSize else parsed.myState.deckSize,
                                auraTickSeq = before.auraTickSeq, lastAuraTick = before.lastAuraTick,
                                // moje Únava z líznutí na začátku tahu taky až s ním
                                fatigue = before.fatigue, castleHP = parsed.myState.castleHP + fatigueOwed(before.fatigue, parsed.myState.fatigue)),
                            turnRemainingMs = prevLeft,   // rezervy už má parsed po odečtení ze serveru
                            turnPaused = true, readySupported = false
                        )
                    } else { handover = null; gameState.value = parsed; if (!json.optBoolean("_late")) maybeSendReady() }
                    playFatigue(turnStart = gameState.value.isMyTurn && !wasMyTurn)
                    // Nepřepisuj fázi pokud hra právě končí nebo skončila –
                    // zabrání zaseknutí způsobenému GAME_STATE dorazivším po GAME_OVER
                    if (!gameEndPending.value && gameResult.value == null && !json.optBoolean("_late")) {
                        cancelMulliganWatchdog()   // GAME_STATE dorazil → mulligan recovery není potřeba
                        phase.value = OnlinePhase.GAME_PLAYING
                    }

                    // Pokud matchInfo chybí (appka byla restartována během hry),
                    // rekonstruuj ho ze základních polí v GAME_STATE.
                    // gameId a mySide jsou povinné pro sendAction; ostatní pole dostanou výchozí hodnoty.
                    if (matchInfo.value == null) {
                        val recoveredGameId = json.optString("gameId", "")
                        val recoveredSide   = json.optString("mySide", "A")
                        if (recoveredGameId.isNotEmpty()) {
                            // Server trackuje soupeřův hrad/hradbu i pozadí po celou dobu zápasu
                            // (GameSession.js), ne jen v MATCH_FOUND - takže i po restartu appky
                            // (matchInfo ztraceno) je GAME_STATE dodá znovu, místo hardcoded defaultů.
                            val oppState = json.optJSONObject("oppState")
                            battleBackgroundResId.value = battleBackgroundDrawable(json.optString("background", "castle_background"))
                            matchInfo.value = OnlineMatchInfo(
                                gameId               = recoveredGameId,
                                opponentName         = LanguageManager.currentStrings.opponentDefault,
                                opponentAvatar       = "enemy_icon_1",
                                opponentCardBackSkin = "card_back_frame",
                                opponentCastleSkin   = oppState?.optString("castleSkin", "castle_player") ?: "castle_player",
                                opponentWallSkin     = oppState?.optString("wallSkin", "wall_player") ?: "wall_player",
                                opponentBannerSkin   = oppState?.optString("bannerSkin", "")?.takeIf { it.isNotEmpty() },
                                opponentLevel        = -1,
                                side                 = recoveredSide
                            )
                            android.util.Log.d("RECONNECT", "matchInfo rekonstruován z GAME_STATE: gameId=$recoveredGameId side=$recoveredSide")
                        }
                    }

                    // Serverové textové logy (spálené karty, oznámení tahu, atd.)
                    // Server posílá jen nové záznamy od posledního stavu (lastLog se čistí po každém push).
                    val serverLogs = gameState.value.log
                    if (serverLogs.isNotEmpty()) {
                        gameLog.value = (gameLog.value + serverLogs.map { LogEntry.SystemEvent(it) }).takeLast(50)
                    }

                    // Zahraná karta pro animaci + log záznam
                    val lpc = json.optJSONObject("lastPlayedCard")
                    if (lpc != null) {
                        val baseId      = lpc.optString("baseId", "")
                        // displayBaseId: kopírovaná karta (Shapeshifter/Zrcadlo/Klon) – pro art + popis + typ
                        val displayBaseId = lpc.optString("displayBaseId", "").takeIf { it.isNotEmpty() }
                        // Neznámá karta (novější server) → zástupná místo zmizení ze slotu i logu
                        val realTemplate  = allCards.find { it.id == baseId } ?: unknownCard(lpc, lpc.optString("id", baseId))
                        // Vizuální template: kopírovaná karta (art, popis, typ, rarita), jinak vlastní
                        val visTemplate   = displayBaseId?.let { did -> allCards.find { it.id == did } } ?: realTemplate
                        if (realTemplate != null && visTemplate != null) {
                            val lpcCostTypeStr = lpc.optString("costType", "")
                        val lpcCostType = ResourceType.entries.find { it.name == lpcCostTypeStr }
                        // Pre-resolve texty: jméno = skutečná karta, popis = kopírovaná karta.
                        // localizationId = "__morph__" (neexistuje v lang packu) → fallback
                        // na pole name/description, které jsou již přeložena.
                        val resolvedName = LanguageManager.cardName(baseId, realTemplate.name)
                        val resolvedDesc = LanguageManager.cardDesc(
                            displayBaseId ?: baseId, visTemplate.description)
                        val card = visTemplate.copy(
                                id             = lpc.optString("id", baseId),
                                isGenerated    = lpc.optBoolean("isGenerated",  false),
                                cost           = lpc.optInt("cost", realTemplate.cost),
                                costModifier   = lpc.optInt("costModifier", 0),
                                costType       = lpcCostType ?: realTemplate.costType,
                                isCombo        = lpc.optBoolean("isCombo", realTemplate.isCombo),
                                // Pre-resolved texty (lang pack se nepoužije pro display)
                                name           = resolvedName,
                                description    = resolvedDesc,
                                // "__morph__" zmrazí texty na parse-time hodnotách – nutné jen pro
                                // morph karty (jméno z reálné karty + popis z kopírované = dva různé
                                // klíče, jeden localizationId je nepokryje). Normální karty se musí
                                // překládat živě při vykreslení (stejně jako karty v ruce), jinak se
                                // text ve slotu rozjede s textem v ruce, když se mezi parsováním
                                // a vykreslením změní stav jazykového packu.
                                localizationId = if (displayBaseId != null) "__morph__" else null
                            ).let { c ->
                                // Hodnota, se kterou se karta zahrála („(24)“ u Nekromanta) – pošle ji server
                                if (lpc.has("pv")) c.copy(playedValue = xPreviewSuffix(c, lpc.optInt("pv"), lpc.optInt("pvBonus", 0)).ifEmpty { null }) else c
                            }
                            val isMe = json.optBoolean("lastPlayedByMe", false)
                            val action = when (json.optString("lastPlayedAction", "PLAYED")) {
                                "DISCARDED" -> CardAction.DISCARDED
                                "BURNED"    -> CardAction.BURNED
                                "STOLEN"    -> CardAction.STOLEN
                                else        -> CardAction.PLAYED
                            }
                            // Zahranou kartu ukaž IHNED. Ztráty, které způsobila, se
                            // zobrazí AŽ PO NÍ (CARD_LOST má náběh PLAYED_BEFORE_LOSS_MS),
                            // takže pořadí ve slotu je "zahraná karta → co spálila/ukradla"
                            // a končí u ztráty.
                            //
                            // Dřív to bylo obráceně (ztráta hned, zahraná karta až po
                            // doběhnutí jejího revealu) → hráč viděl zahranou kartu
                            // DVAKRÁT: před ztrátou i po ní (Telekineze → ukradená →
                            // Telekineze).
                            //
                            // Server posílá poslední zahranou kartu i v dalších stavech (začátek nového
                            // tahu, po Rozhodnutí). Když ji ve slotu mezitím vystřídala ztráta (výbuch
                            // bomby, karta spálená Likvidací), nesmí se tam vrátit podruhé.
                            val shown = "${card.id}#${lpc.optInt("playedAtTurn", 0)}#$action"
                            if (shown != shownPlay || lastPlayedCard.value?.id == card.id) {
                                shownPlay = shown
                                lastPlayedCard.value   = card
                                lastPlayedByMe.value   = isMe
                                lastPlayedAction.value = action
                            }
                            if (isMe) myLastPlayTurn.value = lpc.optInt("playedAtTurn", 0)
                            // Log dedup podle instance id: server u DecisionBurnOpponent/
                            // PeekAndStealHand posílá STEJNOU kartu vícekrát (viz komentář
                            // u lastLoggedPlayedCardId) – do logu jde jen jednou.
                            if (card.id != lastLoggedPlayedCardId) {
                                lastLoggedPlayedCardId = card.id
                                if (isMe && action == CardAction.PLAYED && matchInfo.value?.friendly != true) {
                                    QuestManager.onCardPlayed(card.type, combo = card.isCombo)
                                    if (questBefore != null) QuestManager.onCardResult(
                                        damage = questBefore.oppState.castleHP - parsed.oppState.castleHP,
                                        built  = (parsed.myState.castleHP - questBefore.myState.castleHP).coerceAtLeast(0) +
                                                 (parsed.myState.wallHP - questBefore.myState.wallHP).coerceAtLeast(0)
                                    )
                                }
                                val actorName = if (isMe) playerName.value
                                                else (matchInfo.value?.opponentName ?: LanguageManager.currentStrings.opponentDefault)
                                val turn = gameState.value.turnNumber
                                gameLog.value = (gameLog.value + LogEntry.CardEvent(actorName, card, action, isMe, turn, note = serverPlayNote(lpc, card))).takeLast(50)
                            }
                        }
                    }
                    // lpc == null → necháme předchozí kartu (mizí až po nahrazení novou)
                }

                "CARD_LOST" -> {
                    val action = when (json.optString("action", "")) {
                        "BURNED" -> CardAction.BURNED
                        "STOLEN" -> CardAction.STOLEN
                        else     -> null
                    } ?: return@launch
                    val cardId      = json.optString("cardId", "")
                    val baseId      = json.optString("baseId", cardId.substringBefore('_'))
                    val isGenerated = json.optBoolean("isGenerated", false)
                    val causedByMe  = json.optBoolean("causedByMe", false)
                    // ownCard + causedByMe = soupeř přišel o VLASTNÍ kartu svým zahráním (Studna, Velký zmatek)
                    val ownFlag     = json.optBoolean("ownCard", false)
                    val ownCard     = ownFlag && !causedByMe
                    val causedBySelf = json.optBoolean("causedBySelf", false) || (ownFlag && causedByMe)
                    val fromHand     = json.optBoolean("fromHand", false)
                    // Přelíznutí: karta shořela tomu, komu přetekla ruka – on je v logu aktérem,
                    // i když líznutí vyvolala karta druhého hráče (Studna vědomostí apod.).
                    val fromOverdraw = json.optBoolean("fromOverdraw", false)
                    val template    = allCards.find { it.id == baseId } ?: unknownCard(json, cardId)
                    val card        = template.copy(id = cardId, isGenerated = isGenerated)
                    val turn        = gameState.value.turnNumber
                    val myName      = playerName.value
                    val oppName     = matchInfo.value?.opponentName ?: LanguageManager.currentStrings.opponentDefault

                    val isBomb = baseId == "C37" || baseId == "C38"
                    // Komu bomba vybuchla. Vlastní líz má ownCard; po Studni vědomostí chodí oběti zpráva jen
                    // s fromHand a útočníkovi s causedByMe; vlastní past druhého hráče má obojí.
                    val bombMine = if (ownFlag) !causedByMe else !causedByMe && json.has("fromHand")
                    if (isBomb) bombAnnounced(bombMine)
                    // V logu „přelíznul" místo „spálil". Nový server posílá fromOverdraw u všech
                    // ztrát; starší ho u vlastní karty neposílal – tam se přelíznutí pozná podle
                    // toho, že vlastní karta shořela a není to výbuch pasti.
                    val overdraw = if (json.has("fromOverdraw")) fromOverdraw
                                   else causedBySelf || (ownCard && action == CardAction.BURNED && !isBomb)
                    val applyCardLost: suspend () -> Unit = {
                        // Přelíznutí: karta shoří u balíčku stejně jako po Likvidaci (miniatura hoří u balíčku).
                        // Čí balíček: vlastní karta (ownCard) nebo moje přelíznutí způsobené soupeřem (else) = můj.
                        if (overdraw && action == CardAction.BURNED && !isBomb) {
                            val myDeck = ownCard || (!causedBySelf && !causedByMe)
                            deckBurns.value = deckBurns.value + CardHistoryEntry(card, action, isMine = myDeck)
                        }
                        when {
                            isBomb -> {
                                bombExploded(bombMine)
                                lastPlayedCard.value   = card
                                lastPlayedAction.value = action
                                lastPlayedByMe.value   = bombMine
                                gameLog.value = (gameLog.value + LogEntry.CardEvent(if (bombMine) myName else oppName, card, action, isMe = bombMine, turn)).takeLast(50)
                            }
                            ownCard -> {
                                // Moje karta shořela kvůli plné ruce / DrawPerCardPlayed / past
                                lastPlayedCard.value   = card
                                lastPlayedAction.value = action
                                lastPlayedByMe.value   = true
                                gameLog.value = (gameLog.value + LogEntry.CardEvent(myName, card, action, isMe = true, turn, overdraw = overdraw)).takeLast(50)
                            }
                            causedBySelf -> {
                                // Soupeř si sám spálil kartu přetažením (overdraw) – jen log, není moje ztráta
                                lastPlayedCard.value   = card
                                lastPlayedAction.value = action
                                lastPlayedByMe.value   = false
                                gameLog.value = (gameLog.value + LogEntry.CardEvent(oppName, card, action, isMe = false, turn, overdraw = overdraw)).takeLast(50)
                            }
                            causedByMe -> {
                                // Já jsem způsobil ztrátu soupeřovy karty (BurnCard / StealCard / Decision).
                                // Jen ztráta z RUKY zmenší soupeřův strip → jen ta patří do fronty.
                                if (fromHand) {
                                    opponentHandLoss.value =
                                        opponentHandLoss.value + CardHistoryEntry(card, action, isMine = false)
                                } else if (action == CardAction.BURNED && !fromOverdraw) {
                                    deckBurns.value = deckBurns.value + CardHistoryEntry(card, action, isMine = false)
                                }
                                lastPlayedCard.value   = card
                                lastPlayedAction.value = action
                                lastPlayedByMe.value   = false
                                gameLog.value = (gameLog.value +
                                    (if (fromOverdraw) LogEntry.CardEvent(oppName, card, action, isMe = false, turn, overdraw = true)
                                     else              LogEntry.CardEvent(myName,  card, action, isMe = true,  turn))).takeLast(50)
                            }
                            else -> {
                                // Soupeřova karta ztracena (včetně bomby explodující soupeři)
                                // Bomby C37/C38 = explodovaly v soupeřově balíčku → vždy zobraz v centru
                                lastPlayedCard.value   = card
                                lastPlayedAction.value = action
                                lastPlayedByMe.value   = false  // soupeřova karta
                                // Bomby nejsou "moje ztracené karty" – nepřidávat do lostToOpponent
                                if (action == CardAction.BURNED && !json.has("fromHand")) deckBurns.value = deckBurns.value + CardHistoryEntry(card, action, isMine = true)
                                if (!isBomb) {
                                    lostToOpponent.value = listOf(CardHistoryEntry(card, action, isMine = true)) + lostToOpponent.value
                                }
                                gameLog.value = (gameLog.value +
                                    (if (fromOverdraw) LogEntry.CardEvent(myName,  card, action, isMe = true,  turn, overdraw = true)
                                     else              LogEntry.CardEvent(oppName, card, action, isMe = false, turn))).takeLast(50)
                            }
                        }
                    }

                    // Každou ztracenou kartu ukaž zvlášť: počkej na předchozí,
                    // zobraz, a pak slot chvíli podrž, aby ji stihl další CARD_LOST
                    // přebít až po přečtení.
                    //
                    // PRVNÍ ztráta v řetězu má náběh PLAYED_BEFORE_LOSS_MS: server
                    // posílá CARD_LOST dřív než GAME_STATE se zahranou kartou, ale
                    // zobrazit se má nejdřív ta ZAHRANÁ (co ztrátu způsobila) a
                    // teprve pak ztráta samotná. Bomby (C37/C38) mají vlastní náběh —
                    // exploze v balíčku má působit jako událost, ne jako blik.
                    val prev    = cardLostRevealJob
                    val byOppPlay = !isBomb && lossFromOppCard(ownFlag, causedByMe, causedBySelf, fromHand, fromOverdraw)
                    val firstOfOpp = byOppPlay && lossGate == null
                    if (firstOfOpp) { lossBeforeGate = prev; lossGate = kotlinx.coroutines.CompletableDeferred() }
                    val gate = if (byOppPlay) lossGate else null
                    val chained = prev?.isActive == true && !firstOfOpp
                    // Ztrátu způsobila MOJE zahraná karta (spálil/ukradl jsem soupeři
                    // kartu, nebo si moje karta sama vytáhla past) → slot ji ukáže až
                    // po doletu z ruky, náběh proto musí být o let delší.
                    val byMyPlay = !causedBySelf && (causedByMe || ownCard)
                    cardLostRevealJob = viewModelScope.launch {
                        prev?.join()
                        if (gate != null) kotlinx.coroutines.withTimeoutOrNull(12_000L) { gate.await() }
                        val firstLeadIn = PLAYED_BEFORE_LOSS_MS + if (byMyPlay) PLAYED_FLIGHT_MS else 0L
                        val leadIn = if (chained) (if (isBomb) 900L else 0L)   // i s podržením 1,6 s mezi výbuchy
                                    
                                     else maxOf(firstLeadIn, if (isBomb) 800L else 0L)
                        if (leadIn > 0L) delay(leadIn)
                        applyCardLost()
                        delay(CARD_LOST_HOLD_MS)
                    }
                }

                "TURN_TIMER" -> {
                    // Server rozběhl odpočet nového tahu (hráč na tahu doběhl animace)
                    lateTimer = TurnTimer(
                        turn = json.optInt("turnNumber", -1),
                        side = json.optString("activeSide").ifEmpty { json.optString("_side") }.ifEmpty { null },
                        turnMs = json.optLong("turnRemainingMs", 45_000L),
                        bankMeMs = json.optLong("timebankMeMs", 60_000L), bankOppMs = json.optLong("timebankOppMs", 60_000L),
                        at = json.optLong("_at", System.currentTimeMillis())
                    )
                    handover?.let { h -> handover = applyLateTimer(h) }
                    if (handover == null) gameState.value = applyLateTimer(gameState.value)
                }

                "GAME_OVER" -> {
                    oppAway.value = null
                    forfeitedGame = null
                    val result = OnlineGameResult(
                        winner     = json.optString("winner", "DRAW"),
                        winnerName = json.optString("winnerName").takeIf { it.isNotEmpty() },
                        youWin     = json.optBoolean("youWin", false),
                        away       = json.optString("reason") == "AWAY",
                        gameId     = json.optString("gameId").takeIf { it.isNotEmpty() },
                        friendly   = json.optBoolean("friendly")
                    )
                    // Rating změna: server posílá ratingChange (+25/-15/0) a newRating
                    if (!json.isNull("ratingChange")) ratingChange.value = json.optInt("ratingChange", 0)
                    if (!json.isNull("newRating")) {
                        val nr = json.optInt("newRating", 1000)
                        newRating.value = nr
                        myRating.value  = nr
                        // Aktualizuj allModeStats pro správný mód
                        val mode = json.optString("mode", "normal")
                        val old  = allModeStats.value[mode] ?: OnlineModeStats()
                        val delta = ratingChange.value ?: 0
                        // Po návratu už WELCOME přinesl skóre i s touto hrou
                        val updatedStats = if (json.optBoolean("_late")) old else old.copy(
                            rating = nr,
                            wins   = if (delta > 0) old.wins + 1   else old.wins,
                            losses = if (delta < 0) old.losses + 1 else old.losses,
                            draws  = if (delta == 0) old.draws + 1 else old.draws,
                            games  = old.games + 1
                        )
                        allModeStats.value = allModeStats.value + (mode to updatedStats)
                    }
                    // Skóre obou hráčů už s touto hrou – okno statistik po klepnutí na portrét.
                    // Starší server je neposílá, pak zůstane skóre ze začátku zápasu.
                    val myAfter  = json.parseModeStats("myStats")
                    val oppAfter = json.parseModeStats("opponentStats")
                    matchInfo.value = matchInfo.value?.let {
                        it.copy(myStats = myAfter ?: it.myStats, opponentStats = oppAfter ?: it.opponentStats)
                    }
                    if (oppAfter != null) opponentRating.value = oppAfter.rating
                    // Pokud forfeit() již výsledek nastavil (winner="OPP"), nepřepisuj ho –
                    // jinak by se LaunchedEffect(gameResult) spustil podruhé a hráč
                    // by dostal dvojitou odměnu. Fázi ani gameEndPending nenastavujeme –
                    // forfeit() už přepnul do GAME_OVER okamžitě.
                    if (gameResult.value != null) {
                        // Vzdaná hra: odměna už je uložená, zbývá výsledek potvrdit
                        if (PlayerProfileManager.alreadyRewarded(result.gameId)) ackResult(result.gameId)
                        return@launch
                    }
                    if (json.optBoolean("_late")) {
                        errorMsg.value = ""; gameResult.value = result; phase.value = OnlinePhase.GAME_OVER
                        return@launch
                    }

                    gameEndPending.value = true
                    viewModelScope.launch {
                        kotlinx.coroutines.delay(1750L)
                        BattleFxClock.awaitEnd()   // výsledek až po dopadu poslední karty
                        fatigueJob?.join()
                        if (!gameEndPending.value) return@launch   // mezitím výpadek a návrat: výsledek už ukázala _late zpráva
                        gameResult.value = result
                        phase.value = OnlinePhase.GAME_OVER
                        gameEndPending.value = false
                    }
                }

                "OPPONENT_LEFT" -> {
                    oppAway.value = null
                    gameResult.value = OnlineGameResult(
                        winner     = matchInfo.value?.side ?: "A",
                        winnerName = playerName.value,
                        youWin     = true,
                        gameId     = matchInfo.value?.gameId   // GAME_OVER téže hry přijde taky – odměna jen jednou
                    )
                    errorMsg.value = LanguageManager.currentStrings.lobbyOpponentLeftWin
                    phase.value    = OnlinePhase.GAME_OVER
                }

                "OPPONENT_AWAY" -> {
                    // Soupeři vypadlo spojení: hra běží dál, jeho tahy propadají (GameSession._turnTimedOut)
                    oppFocus.value = null
                    oppAway.value = OppAway(json.optInt("missed", 0), json.optInt("maxMissed", 4))
                }

                "OPPONENT_RECONNECTED" -> oppAway.value = null

                "OPPONENT_DECIDING" -> oppDeciding.value = true

                "OPPONENT_EMOTE" -> if (!emotesMuted) showEmote(oppEmote, json.optInt("id", -1))

                "OPPONENT_FOCUS" -> onOpponentFocus(json.optInt("idx", -1), json.optString("mode"))

                "DECISION_REQUEST" -> {
                    nextDecisionStep = false
                    val effectType = json.optString("effectType", "")
                    val timeoutSec = json.optInt("timeoutMs", 30_000) / 1_000
                    val optArr     = json.optJSONArray("options")
                    val options    = parseCardArray(optArr)

                    val ls = LanguageManager.currentStrings
                    fun resLabel(t: ResourceType) = when (t) {
                        ResourceType.MAGIC  -> ls.resMagic
                        ResourceType.ATTACK -> ls.resAttack
                        ResourceType.STONES -> ls.resStone
                        ResourceType.CHAOS  -> ls.resChaos
                    }
                    val (title, subtitle) = when (effectType) {
                        "DecisionBurnOpponent"   -> ls.decisionTitle to ls.decisionBurnOpponent
                        "DecisionChooseType"     -> ls.decisionTitle to ls.decisionChooseType.format(chooseTypeLabel(json.optString("cardType", ""), ls))
                        "DecisionFromDiscard"    -> ls.decisionTitle to ls.decisionFromDiscard
                        "DecisionFromDeck"       -> ls.decisionTitle to ls.decisionFromDeck
                        "DecisionDrawFromDeck"   -> ls.decisionTitle to ls.decisionDrawFromDeck
                        "DecisionMine"           -> ls.decisionTitle to ls.decisionMine
                        "DecisionDispelAura"     -> ls.decisionDispelTitle to ls.decisionDispel
                        "DecisionStealAura"      -> ls.decisionTitle to ls.decisionSteal
                        "DecisionCastAura"       -> ls.decisionTitle to (if (json.optBoolean("curse", false)) ls.decisionCastCurse else ls.decisionCastAura)
                        "DecisionChooseEffect"   -> effectOptionTitle(allCards.find { it.id == (optArr?.optJSONObject(0)?.optString("baseId") ?: "") }, ls) to ls.decisionWar
                        "DecisionDiscardCopies"  -> ls.decisionTitle to ls.decisionChronicle.format(json.optInt("copies", 2).takeIf { it > 0 } ?: 2)
                        "DecisionConvertResource" -> if (json.optInt("convertStep", 1) == 2) {
                                                        val from = runCatching { ResourceType.valueOf(json.optString("convertFrom")) }.getOrNull()
                                                        val n = json.optJSONArray("resourceOptions")?.optJSONObject(0)?.optInt("amount", 0) ?: 0
                                                        ls.decisionConvertTitle to ls.decisionConvertTo.format(n, from?.let { resLabel(it) } ?: "")
                                                    } else ls.decisionConvertTitle to ls.decisionConvertFrom
                        "DecisionChooseResource" -> if (json.optBoolean("drain", false)) ls.decisionDrainTitle to ls.decisionDrainSubtitle
                                                    else ls.decisionAlchemyTitle to ls.decisionAlchemySubtitle
                        "SmartJoker"             -> ls.decisionTitle to ls.decisionSmartJoker
                        "PeekAndStealHand"       -> ls.decisionPeekTitle to ls.decisionPeekSubtitle
                        else                     -> ls.decisionTitle to ls.decisionWar   // „Vyber jednu možnost“
                    }

                    // DecisionChooseResource: sestavíme placeholder karty ze serveru
                    val convertStep = if (effectType == "DecisionConvertResource") json.optInt("convertStep", 1) else 0
                    val resolvedOptions = if (effectType == "DecisionChooseResource" || convertStep > 0) {
                        val resArr = json.optJSONArray("resourceOptions")
                        val drain  = json.optBoolean("drain", false)   // Sabotér: surovinu ztratí soupeř
                        if (resArr != null) {
                            (0 until resArr.length()).mapNotNull { i ->
                                runCatching {
                                    val o      = resArr.getJSONObject(i)
                                    val type   = ResourceType.valueOf(o.getString("resType"))
                                    val amount = o.getInt("amount")
                                    val artRes = when (type) {
                                        ResourceType.MAGIC  -> R.drawable.art_placeholder_magie
                                        ResourceType.ATTACK -> R.drawable.art_placeholder_utok
                                        ResourceType.STONES -> R.drawable.art_placeholder_kamen
                                        ResourceType.CHAOS  -> R.drawable.art_placeholder_chaos
                                    }
                                    val label = resLabel(type)
                                    Card(
                                        id            = "__res_${type.name}",
                                        name          = if (drain) "−$amount $label" else if (convertStep == 1) "$amount $label" else "+$amount $label",
                                        description   = when (convertStep) {
                                            1    -> ls.decisionConvertFromDesc.format(amount)
                                            2    -> ls.decisionConvertToDesc.format(amount, label)
                                            else -> (if (drain) ls.decisionDrainCardDesc else ls.decisionResourceCardDesc).format(amount, label)
                                        },
                                        cost          = 0,
                                        costType      = type,
                                        effects       = listOf(if (drain) CardEffect.DrainResource(type, amount) else CardEffect.AddResource(type, amount)),
                                        isPlaceholder = true,
                                        type          = label,
                                        artResId      = artRes,
                                        artScale      = 0.80f,
                                        artBiasY      = -0.5f
                                    )
                                }.getOrNull()
                            }
                        } else emptyList()
                    } else if (effectType == "DecisionChooseEffect") {
                        // Válečná rada: volby (id __eff_N, baseId = karta) – texty a arty si sestavíme sami
                        val baseId = optArr?.optJSONObject(0)?.optString("baseId") ?: ""
                        val fx = allCards.find { it.id == baseId }?.effects?.filterIsInstance<CardEffect.DecisionChooseEffect>()?.firstOrNull()
                        if (fx != null) effectOptionCards(fx, allCards, ls) { ex ->
                            fx.options.indexOfFirst { ex in it }.let { optArr?.optJSONObject(it)?.optInt("explodes", 0) } ?: 0
                        } else options
                    } else if (effectType == "DecisionDispelAura" || effectType == "DecisionStealAura") {
                        // Očista / Zloděj run: volby = aury (id __aura_me_KIND / __aura_opp_KIND, baseId = karta aury)
                        options.mapIndexed { i, c ->
                            val o = optArr?.optJSONObject(i)
                            val tmpl = allCards.find { it.id == (o?.optString("baseId") ?: "") } ?: c
                            val id = o?.optString("id") ?: c.id
                            auraOptionCard(tmpl, id.removePrefix("__aura_me_").removePrefix("__aura_opp_"), id.startsWith("__aura_me_"), o?.optInt("auraTurns", 0) ?: 0, ls)
                        }
                    } else if (effectType == "DecisionCastAura") {
                        // Volby = aury / kletby (id __cast_KIND, baseId = karta, ze které jsou)
                        val curse = json.optBoolean("curse", false)
                        options.mapIndexed { i, c ->
                            val o = optArr?.optJSONObject(i)
                            val tmpl = allCards.find { it.id == (o?.optString("baseId") ?: "") } ?: c
                            castOptionCard(tmpl, CardEffect.AddAura((o?.optString("id") ?: c.id).removePrefix("__cast_"),
                                o?.optInt("auraTurns", 1) ?: 1, o?.optInt("auraAmount", 0) ?: 0, onOpponent = curse))
                        }
                    } else options

                    onlinePendingDecision.value = DecisionState(title, subtitle, resolvedOptions)
                    startOnlineDecisionTimer(timeoutSec)
                }

                "GAME_ERROR" -> {
                    // Dočasná chyba hry (špatná akce) – zobraz jako zprávu, nepřeruš hru
                    unlockHand(); clearEndTurnSent()
                    val msg = json.optString("msg", "Chyba")
                    if (json.optString("code") == "GAME_GONE") {
                        // Hra na serveru už není → zpět do lobby, jinak by hráč zůstal v mrtvé hře
                        if (gameResult.value == null && !gameEndPending.value && (phase.value == OnlinePhase.GAME_PLAYING || phase.value == OnlinePhase.GAME_MULLIGAN)) {
                            resetGameState()
                            phase.value    = OnlinePhase.LOBBY
                            errorMsg.value = LanguageManager.currentStrings.onlineGameGone
                        }
                        return@launch
                    }
                    gameLog.appendLog(msg)
                }

                "VERSION_MISMATCH" -> {
                    // Klient/server mají nekompatibilní protokol → hráč musí aktualizovat.
                    // Server spojení nezavírá, takže nehrozí reconnect smyčka – jen ukážeme chybu.
                    isReconnecting.value = false
                    // Text serveru je vždy česky – význam zprávy je jednoznačný, použij lokální překlad.
                    errorMsg.value = LanguageManager.currentStrings.lobbyOutdated
                    phase.value = OnlinePhase.ERROR
                }

                "ERROR" -> {
                    if (json.optString("code") == "REPLACED") {
                        // Stejný účet na jiném zařízení: sám se zpátky nepřipojuj, jinak by se telefony vyhazovaly dokola
                        connectionGeneration++
                        ws?.cancel(); ws = null
                        lobbyRetry = false; requeue = null; lostInGame = false
                        isReconnecting.value = false
                        resetGameState()
                        errorMsg.value = LanguageManager.currentStrings.mpReplaced
                        phase.value    = OnlinePhase.ERROR
                        return@launch
                    }
                    val msg = if (json.optString("code") == "NAME_NOT_ALLOWED") LanguageManager.currentStrings.mpNameNotAllowed
                              else if (json.optString("code") == "ROOM_GONE") LanguageManager.currentStrings.frRoomGone
                              else json.optString("msg", "Chyba serveru")
                    if (json.optString("code").startsWith("AUTH_")) ServerAuth.forget()   // „Zkusit znovu“ si řekne o nový kód
                    errorMsg.value = msg
                    lobbyRetry = false; requeue = null
                    if (isReconnecting.value) {
                        // Server odmítl návrat (plno, limit…): v lobby bychom nebyli přihlášeni → chyba s novým pokusem
                        isReconnecting.value = false
                        phase.value = OnlinePhase.ERROR
                    } else when (phase.value) {
                        OnlinePhase.CONNECTING,
                        OnlinePhase.LOBBY -> {
                            phase.value = OnlinePhase.ERROR
                        }
                        // Server odmítl vstup do fronty (např. neplatný balíček) → zpět do lobby s důvodem
                        OnlinePhase.QUEUING -> {
                            isSuperRandom.value = false
                            phase.value     = OnlinePhase.LOBBY   // důvod ukáže lobby (errorMsg)
                        }
                        OnlinePhase.GAME_MULLIGAN,
                        OnlinePhase.GAME_PLAYING -> {
                            // Server nás vyhodil z herní fáze (např. po restartu hra neexistuje).
                            // Vrátíme do lobby – jsme stále připojeni, hráč může hrát znovu.
                            resetGameState()   // zahrnuje cancelMulliganTimer()
                            phase.value     = OnlinePhase.LOBBY
                            statusMsg.value = msg
                            errorMsg.value  = ""   // zprávu zobrazí statusMsg, ne errorMsg
                        }
                        else -> { /* ostatní fáze neřešíme */ }
                    }
                }
            }
        }
    }

    // ── Parsování JSON → datové třídy ─────────────────────────────────────────

    /**
     * Zástupná karta pro ID, které klient nezná (starší verze aplikace než server).
     * Jméno, cenu, surovinu a raritu bere z toho, co poslal server; popis vyzve
     * k aktualizaci. Efekty nemá – hrát ji jde, efekt vyhodnotí server.
     * localizationId "__unknown__" v jazykovém balíčku není → zobrazí se name/description.
     */
    private fun unknownCard(obj: JSONObject, instanceId: String): Card {
        val baseId = obj.optString("realBaseId", obj.optString("baseId", instanceId.substringBefore('_')))
        return Card(
            id             = instanceId.ifEmpty { baseId },
            name           = obj.optString("name", "").ifBlank { "? $baseId" },
            description    = LanguageManager.currentStrings.onlineUnknownCardDesc,
            cost           = obj.optInt("cost", 0),
            costType       = ResourceType.entries.find { it.name == obj.optString("costType") } ?: ResourceType.MAGIC,
            rarity         = Rarity.entries.find { it.name == obj.optString("rarity") } ?: Rarity.COMMON,
            effects        = emptyList(),
            isCombo        = obj.optBoolean("isCombo", false),
            isGenerated    = obj.optBoolean("isGenerated", false),
            costModifier   = obj.optInt("costModifier", 0),
            localizationId = "__unknown__"
        )
    }

    private fun parseCardArray(arr: JSONArray?): List<Card> {
        if (arr == null) return emptyList()
        val result = mutableListOf<Card>()
        for (i in 0 until arr.length()) {
            val obj        = arr.getJSONObject(i)
            val instanceId = obj.optString("id", "")
            val displayId  = obj.optString("baseId", instanceId.substringBefore('_'))
            val realId     = obj.optString("realBaseId", displayId)
            val morph      = obj.optString("morphKind", "")
            val isGenerated  = obj.optBoolean("isGenerated",  false)
            val costModifier = obj.optInt("costModifier", 0)

            // displayTemplate = co se vykresluje (art/popis/typ); pro Shapeshifter/Mirror/Klon
            // je to transformovaná/kopírovaná karta, jinak normální karta.
            // Kartu, kterou tahle verze nezná (server je novější), dřív klient potichu
            // vynechal – hráč ji neviděl, ale server ji v ruce měl. Teď ukáže zástupnou.
            val displayTemplate = allCards.find { it.id == displayId }
                ?: allCards.find { it.id == realId }
                ?: run { result.add(unknownCard(obj, instanceId)); continue }
            val realTemplate    = allCards.find { it.id == realId } ?: displayTemplate
            val noSource        = displayId == realId  // morph bez zdroje → vykresli normální kartu

            val rawCard = when {
                // ── Mirror / Klon se zdrojem: art+popis+typ z kopírované karty, jméno zůstává ──
                (morph == "mirror" || morph == "clone") && !noSource -> {
                    val resolvedName = LanguageManager.cardName(realId, realTemplate.name)   // Zrcadlo / Klon
                    val resolvedDesc = LanguageManager.cardDesc(displayId, displayTemplate.description)
                    val cloneSourceCost = obj.optInt("cloneSourceCost", -1)
                    displayTemplate.copy(
                        id             = instanceId,
                        name           = resolvedName,
                        description    = resolvedDesc,
                        effects        = realTemplate.effects,   // zachová Mirror/Clone → fialový glow
                        localizationId = if (morph == "clone") "__clone__" else "__mirror__",
                        // Klon: zohledni effectiveCost původní karty (sleva!) +1; Mirror: vlastní cena
                        cost           = if (morph == "clone") {
                            if (cloneSourceCost >= 0) cloneSourceCost else displayTemplate.cost
                        } else realTemplate.cost,
                        costType       = if (morph == "clone") displayTemplate.costType else realTemplate.costType,
                        // costModifier ze serveru = Kletba cen/slevy (ModifyHandCost) na kartě
                        // v ruce; server podle něj účtuje. Klon má navíc +1 přirážku za kopii.
                        // Zahodit modifier ("0"/"1" natvrdo) = vizuál nesedí se skutečnou cenou.
                        costModifier   = if (morph == "clone") 1 + costModifier else costModifier,
                        // Combo ikona: Zrcadlo/Klon jsou combo karty – berme z realTemplate, ne z kopírované karty
                        isCombo        = realTemplate.isCombo,
                        isGenerated    = isGenerated,
                        // Zvuk kopírované karty: effects výše jsou [Mirror]/[Clone] → auto-detekce
                        // by dala generický zvuk; zapeč zvuk displayTemplate explicitně
                        sound          = displayTemplate.sound ?: detectCardSound(displayTemplate)
                    )
                }
                // ── Shapeshifter: art+popis z transformované karty, ale jméno zůstává "Shapeshifter" ──
                morph == "shape" -> {
                    val resolvedName = LanguageManager.cardName(realId, realTemplate.name)  // "Shapeshifter"
                    val resolvedDesc = LanguageManager.cardDesc(displayId, displayTemplate.description)
                    displayTemplate.copy(
                        id             = instanceId,
                        isGenerated    = isGenerated,
                        costModifier   = costModifier,
                        name           = resolvedName,
                        description    = resolvedDesc,
                        localizationId = "__shapeshifter__"
                    )
                }
                // ── Normální karta (i Mirror/Klon bez zdroje) ──
                else -> realTemplate.copy(
                    id           = instanceId,
                    isGenerated  = isGenerated,
                    costModifier = costModifier
                )
            }
            // Defenzivní pojistka: morph karta musí vždy nést svůj efekt → fialový glow.
            // Chrání před případem, kdy realTemplate lookup selže (fallback = displayTemplate),
            // nebo kdy server nepošle morphKind a efekty se ztratí.
            val card = when {
                morph == "mirror" && rawCard.effects.none { it is CardEffect.Mirror } ->
                    rawCard.copy(effects = rawCard.effects + CardEffect.Mirror)
                morph == "clone"  && rawCard.effects.none { it is CardEffect.Clone } ->
                    rawCard.copy(effects = rawCard.effects + CardEffect.Clone)
                else -> rawCard
            }
            result.add(card)
        }
        return result
    }

    private fun parsePlayerState(obj: JSONObject?, isMe: Boolean): OnlinePlayerState {
        if (obj == null) return OnlinePlayerState()

        val resources        = mutableMapOf<String, Int>()
        val mines            = mutableMapOf<String, Int>()
        obj.optJSONObject("resources")?.let { r ->
            for (key in r.keys()) resources[key] = r.optInt(key, 0)
        }
        obj.optJSONObject("mines")?.let { m ->
            for (key in m.keys()) mines[key] = m.optInt(key, 0)
        }

        val pendingResources: List<OnlinePendingResource> = if (isMe) {
            val arr = obj.optJSONArray("pendingResources")
            buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val p = arr.optJSONObject(i) ?: continue
                        add(OnlinePendingResource(
                            type      = p.optString("type", ""),
                            amount    = p.optInt("amount", 0),
                            turnsLeft = p.optInt("turnsLeft", 0)
                        ))
                    }
                }
            }
        } else emptyList()

        val hand: List<Card> = if (isMe) {
            parseCardArray(obj.optJSONArray("hand"))
        } else {
            // Normálně skrytá; server odhalí skutečné karty v posledním GAME_STATE (game over)
            val revealedArr = obj.optJSONArray("hand")
            if (revealedArr != null) parseCardArray(revealedArr) else emptyList()
        }

        val lastPlayedIdx = if (!isMe && !obj.isNull("lastPlayedIdx"))
            obj.optInt("lastPlayedIdx", -1).takeIf { it >= 0 }
        else null

        return OnlinePlayerState(
            castleHP         = obj.optInt("castleHP",   30),
            wallHP           = obj.optInt("wallHP",      10),
            maxWall          = obj.optInt("maxWall",     MAX_WALL),
            resources        = resources,
            mines            = mines,
            pendingResources = pendingResources,
            auras            = obj.optJSONArray("auras")?.let { arr ->
                (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { Aura(it.optString("kind"), it.optInt("turnsLeft", 0), it.optInt("amount", 0)) } }
            } ?: emptyList(),
            auraTickSeq      = obj.optInt("auraTickSeq", 0),
            lastAuraTick     = obj.optJSONArray("lastAuraTick")?.let { arr -> (0 until arr.length()).map { arr.optString(it) } } ?: emptyList(),
            cardAttackBoost  = obj.optJSONObject("cardAttackBoost")?.let { b -> b.keys().asSequence().associateWith { b.optInt(it, 0) } } ?: emptyMap(),
            attackCardsThisTurn = obj.optInt("attackCardsThisTurn", 0),
            damageBonus      = obj.optInt("damageBonus", 0),
            uniqueDeck       = obj.optBoolean("uniqueDeck", false),
            fatigueOn        = obj.optBoolean("fatigueOn", false),
            fatigue          = obj.optInt("fatigue", 0),
            hand             = hand,
            handSize         = if (isMe) hand.size else obj.optInt("handSize", 0),
            deckSize         = obj.optInt("deckSize",    0),
            discardSize      = obj.optInt("discardSize", 0),
            maxHandSize      = obj.optInt("maxHandSize", 7),
            lastPlayedIdx    = lastPlayedIdx,
            discardUsed      = if (isMe) obj.optBoolean("discardUsed", false) else false
        )
    }

    private fun parseGameState(json: JSONObject): OnlineGameState {
        val logArr   = json.optJSONArray("log")
        val logList  = mutableListOf<String>()
        if (logArr != null) {
            for (i in 0 until logArr.length()) logList.add(logArr.optString(i, ""))
        }
        val myParsed  = parsePlayerState(json.optJSONObject("myState"),  true)
        val oppParsed = parsePlayerState(json.optJSONObject("oppState"), false)
        android.util.Log.d("DECK", "GAME_STATE parsed: myDeck=${myParsed.deckSize} oppDeck=${oppParsed.deckSize} isMyTurn=${json.optBoolean("isMyTurn")} turn=${json.optInt("turnNumber")}")
        return OnlineGameState(
            activeSide      = json.optString("activeSide", "A"),
            isMyTurn        = json.optBoolean("isMyTurn", false),
            turnEnding      = json.optBoolean("turnEnding", false),
            passEndsGame    = json.optBoolean("passEndsGame", false),
            turnNumber      = json.optInt("turnNumber", 1),
            myState         = myParsed,
            oppState        = oppParsed,
            myWinTarget     = json.optInt("myWinTarget",  60),
            oppWinTarget    = json.optInt("oppWinTarget", 60),
            log             = logList,
            turnRemainingMs = json.optLong("turnRemainingMs", 45_000L),
            timebankMeMs    = json.optLong("timebankMeMs",    60_000L),
            timebankOppMs   = json.optLong("timebankOppMs",   60_000L),
            receivedAt      = json.optLong("_at", System.currentTimeMillis()),
            turnPaused      = json.optBoolean("turnPaused", false),
            readySupported  = json.has("turnPaused"),
            focusSupported  = json.optBoolean("handFocus", false),
            emotesSupported = json.optBoolean("emotes", false)
        ).let { stopEndedClock(applyLateTimer(it)) }
    }

    /** Poslední TURN_TIMER – může dojít dřív, než se ve frontě zpracuje stav téhož tahu. */
    private var lateTimer: TurnTimer? = null
    /** Kdo je na tahu podle posledního PŘIJATÉHO stavu (i když ještě čeká ve frontě). Píše síťové vlákno, proto se v resetu nemaže. */
    @Volatile private var lastActiveSide: String? = null
    /** Tah (kolo, strana) posledního přijatého stavu a naposledy skončený tah s časem konce. */
    private var receivedTurn: Pair<Int, String>? = null
    private class EndedTurn(val turn: Int, val side: String, val at: Long)
    @Volatile private var endedTurn: EndedTurn? = null

    /** Tah, který už na serveru skončil a na obrazovce ještě dobíhá: hodiny stojí na čase konce. */
    private fun stopEndedClock(g: OnlineGameState): OnlineGameState {
        val e = endedTurn ?: return g
        return if (g.receivedAt > 0L && e.turn == g.turnNumber && e.side == g.activeSide) g.copy(clockStopAt = e.at) else g
    }

    /** Tah, pro který už odešlo TURN_READY. */
    private var readySentTurn = -1
    private var readyJob: Job? = null

    /** Stav tahu, na který už server rozběhl odpočet: převezmi čas z TURN_TIMER. */
    private fun applyLateTimer(g: OnlineGameState): OnlineGameState = g.withTurnTimer(lateTimer)

    /**
     * Můj nový tah je na obrazovce: až doběhnou animace (soupeřovy karty, banner „Tvůj tah“, tiky aur),
     * řekni serveru, ať rozběhne odpočet. Animace se tak do času tahu nepočítají.
     */
    private fun maybeSendReady() {
        val g = gameState.value
        if (!g.isMyTurn || !g.turnPaused || !g.readySupported || readySentTurn == g.turnNumber || handover != null) return
        readySentTurn = g.turnNumber
        val turn = g.turnNumber
        readyJob?.cancel()
        readyJob = viewModelScope.launch {
            val start = System.currentTimeMillis()
            delay(150L)
            BattleFxClock.awaitIdle(9_000L)
            val left = TURN_BANNER_MS + 150L - (System.currentTimeMillis() - start)
            if (left > 0) delay(left)
            fatigueJob?.join()
            if (gameState.value.turnNumber == turn) sendAction("TURN_READY", JSONObject().put("turn", turn))
        }
    }

    // ── Pomocné ───────────────────────────────────────────────────────────────

    /**
     * Vyresetuje herní stav.
     * @param preserveMatchInfo  true při reconnectu – zachová matchInfo (gameId, side, jméno soupeře),
     *                           protože akce (PLAY_CARD, END_TURN …) bez gameId tiše selžou.
     *                           false při normálním odchodu ze hry – kompletní reset.
     */
    private fun resetGameState(preserveMatchInfo: Boolean = false, keepQueue: Boolean = false) {
        if (keepQueue) { holdForOpp = false; lastGateCardId = null; handover = null } else clearGameQueue()
        oppAway.value = null
        lateTimer = null; readySentTurn = -1; readyJob?.cancel()
        cancelMulliganTimer()
        cancelMulliganWatchdog()
        cancelOnlineDecisionTimer()
        onlinePendingDecision.value = null
        oppDeciding.value = false; nextDecisionStep = false
        gameEndPending.value       = false
        mulliganHand.value         = emptyList()
        mulliganSelected.value     = emptySet()
        mulliganSubmitted.value    = false
        opponentMulliganDone.value = false
        gameState.value            = OnlineGameState()
        gameResult.value           = null
        if (!preserveMatchInfo) gameLog.value = emptyList()   // po návratu do hry log pokračuje
        lostToOpponent.value       = emptyList()
        opponentHandLoss.value     = emptyList()
        oppFocus.value             = null; focusSent = null to "look"
        deckBurns.value            = emptyList()
        bombShown.value            = 0 to 0
        fatigueJob?.cancel(); fatigueShown.value = 0 to 0; fatigueDraw.value = null; BattleFxClock.fatigueFlying = false
        bombQueued                 = 0 to 0
        lastPlayedCard.value       = null
        lastPlayedByMe.value       = false
        myLastPlayTurn.value       = 0
        lastPlayedAction.value     = null
        if (!preserveMatchInfo) lastLoggedPlayedCardId = null
        shownPlay                  = null; clearEndTurnSent(); unlockHand()
        if (!preserveMatchInfo) matchInfo.value = null
    }

    private fun send(vararg pairs: Pair<String, Any>) {
        val json = JSONObject()
        pairs.forEach { (k, v) -> json.put(k, v) }
        ws?.send(json.toString())
    }

    override fun onCleared() {
        super.onCleared()
        closeSocket()
        httpClient.dispatcher.executorService.shutdown()
    }

    // ── Factory ───────────────────────────────────────────────────────────────

    class Factory(
        private val allCards: List<Card>,
        private val context: android.content.Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OnlineLobbyViewModel(allCards, onlineDeviceId(context)) as T
        }
    }
}

/** Poznámka v logu podle toho, co o zahrané kartě poslal server (tajné věci posílá jen tomu, komu patří). */
private fun serverPlayNote(lpc: org.json.JSONObject, card: Card): String? {
    val ls = LanguageManager.currentStrings
    fun list(k: String) = lpc.optJSONArray(k)?.let { a -> List(a.length()) { a.getString(it) } } ?: emptyList()
    val necro = card.fxSource().effects.firstNotNullOfOrNull { it as? CardEffect.AttackPerDiscard }
        ?.takeIf { lpc.has("pv") }?.let { ls.logNoteDamage.format((it.damage(lpc.optInt("pv")) + lpc.optInt("pvBonus", 0)).coerceAtLeast(0)) }
    val cleansed = if (!lpc.has("cleansed")) null else list("cleansed").mapNotNull { k -> AURA_SOURCE[k]?.let { LanguageManager.cardName(it, it) } }
        .let { if (it.isEmpty()) ls.logNoteNoCurse else ls.logNoteCleanse.format(it.joinToString(", ")) }
    return listOfNotNull(necro, cleansed, playNotes(ls, list("casts"), list("gate"), list("auras"), list("got"))).joinToString("\n").ifEmpty { null }
}
