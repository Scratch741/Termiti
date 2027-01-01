package com.example.termiti

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Calendar
import java.util.UUID
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Singleton spravující denní questy.
 * Inicializuj přes [init] v MainActivity (stejně jako PlayerProfileManager).
 *
 * Anti-cheat strategie pro reset questů:
 *  1. Priorita: GET /time ze serveru → autoritativní čas, nejde podvést lokálně.
 *  2. Fallback (offline): hybrid wall clock + SystemClock.elapsedRealtime().
 *     – elapsedRealtime() plyne od rebootu a nejde změnit nastavením data v telefonu.
 *     – Minimální interval mezi resety je MIN_RESET_INTERVAL_MS (21 hodin).
 *     – Pokud wall clock jde dozadu (manipulace), reset se zablokuje.
 */
object QuestManager {

    private const val PREFS_NAME     = "termiti_quests"
    private const val KEY_DATE       = "quest_date"
    private const val KEY_QUESTS     = "quests_json"
    private const val KEY_REROLLED   = "rerolled_today"
    // Anti-cheat klíče
    private const val KEY_RESET_WALL_MS    = "quest_reset_wall_ms"
    private const val KEY_RESET_ELAPSED_MS = "quest_reset_elapsed_ms"

    /** Minimální interval mezi resety questů: 21 hodin v ms. */
    private const val MIN_RESET_INTERVAL_MS = 21 * 60 * 60 * 1000L

    private const val SERVER_TIME_URL = "https://darkmage-game.duckdns.org/time"
    private const val SERVER_TIMEOUT_MS = 4_000L   // max 4 s čekání na server

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(SERVER_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .readTimeout(SERVER_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .build()

    private var prefs: SharedPreferences? = null
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    /** Compose stav – obrazovka se překreslí sama, i když úkoly přibydou po ověření data na serveru. */
    var quests: List<DailyQuest> by mutableStateOf(emptyList())
        private set
    var rerolledToday: Boolean by mutableStateOf(false)
        private set

    // ── Init ─────────────────────────────────────────────────────────────────

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        // Okamžitě načti uložená data, aby UI mělo co zobrazit.
        load()
        refresh()
    }

    @Volatile private var checking = false

    /** Zkontroluje, jestli nezačal nový den (při startu a při otevření profilu). */
    fun refresh() {
        if (checking) return
        checking = true
        // Anti-cheat kontrola na background threadu (může jít na server).
        // Výsledné změny questů se aplikují zpět na main thread přes Handler.
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
        Thread { try { checkAndResetOnBackground(mainHandler) } finally { checking = false } }.start()
    }

    // ── Denní reset ───────────────────────────────────────────────────────────

    /**
     * Vrátí string dnešního data dle daného Unix timestamp v ms (nebo systémového času).
     */
    private fun dateStringOf(ms: Long): String {
        val c = Calendar.getInstance().also { it.timeInMillis = ms }
        return "${c.get(Calendar.YEAR)}-${c.get(Calendar.MONTH) + 1}-${c.get(Calendar.DAY_OF_MONTH)}"
    }

    /**
     * Pokusí se získat autoritativní čas ze serveru.
     * Vrátí Unix timestamp v ms nebo null při chybě/timeoutu.
     */
    private fun fetchServerTimeMs(): Long? = runCatching {
        val request  = Request.Builder().url(SERVER_TIME_URL).build()
        val body     = httpClient.newCall(request).execute().use { it.body?.string() } ?: return null
        val jsonObj  = org.json.JSONObject(body)
        jsonObj.getLong("serverTimeMs")
    }.getOrNull()

    /**
     * Běží na background threadu. Určí, jestli je třeba resetovat questy.
     * Pokud ano, zavolá reset na main threadu přes [mainHandler].
     */
    private fun checkAndResetOnBackground(mainHandler: android.os.Handler) {
        val nowWall    = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()

        val storedDate    = prefs?.getString(KEY_DATE,            "")  ?: ""
        val storedWall    = prefs?.getLong(KEY_RESET_WALL_MS,     0L)  ?: 0L
        val storedElapsed = prefs?.getLong(KEY_RESET_ELAPSED_MS,  0L)  ?: 0L

        // ── 1. Priorita: server čas ───────────────────────────────────────────
        val serverMs = fetchServerTimeMs()
        if (serverMs != null) {
            val serverDate = dateStringOf(serverMs)
            if (storedDate != serverDate) {
                // Server říká jiný den → legitimní reset
                mainHandler.post {
                    startNewDay()
                    saveWithTime(serverMs, nowElapsed)
                }
            }
            // Pokud datum souhlasí, questy jsou už načteny přes load() v init – nic nedělej.
            return
        }

        // ── 2. Fallback: hybrid offline anti-cheat ────────────────────────────
        // a) Wall clock šel dozadu → nejspíš manipulace, neresettuj
        if (nowWall < storedWall) return

        // b) Zjisti čas uplynulý od posledního resetu.
        //    Pokud jsme ve stejné boot session (elapsed nešel dozadu), použij elapsed
        //    (nejde podvést změnou data). Po rebootu fallback na wall clock.
        val msSinceReset = if (nowElapsed >= storedElapsed) {
            nowElapsed - storedElapsed      // stejná boot session – spolehlivý
        } else {
            nowWall - storedWall            // reboot – wall clock (méně bezpečný)
        }

        // c) Datum se shoduje nebo neuplynulo dost času → stávající questy platí
        if (storedDate == dateStringOf(nowWall) || msSinceReset < MIN_RESET_INTERVAL_MS) return

        // d) Všechny kontroly prošly → legitimní nový den, resetuj na main threadu
        mainHandler.post {
            startNewDay()
            saveWithTime(nowWall, nowElapsed)
        }
    }

    // ── Generování questů ─────────────────────────────────────────────────────

    /** Nový den: splněné a nevyzvednuté úkoly se vyplatí samy, pak přijde nová trojice. */
    private fun startNewDay() {
        quests.filter { it.canClaim }.forEach { claimQuest(it.id) }
        rerolledToday = false
        generateQuests()
    }

    private fun generateQuests() {
        quests = rollDailyQuests().map { it.copy(id = UUID.randomUUID().toString()) }
    }

    // ── Reroll ────────────────────────────────────────────────────────────────

    /** Vymění jeden nedokončený úkol za jiný druh ze stejné skupiny. Max 1× za den. Vrátí true při úspěchu. */
    fun reroll(questId: String): Boolean {
        if (rerolledToday) return false
        val old = quests.find { it.id == questId && !it.completed } ?: return false
        // Uložené úkoly ze starší verze mohly mít dva ze stejné skupiny – nový se nesmí shodovat ani s nimi
        val others = quests.filter { it !== old }.map { it.type }
        val new = generateSequence { rollQuest(old.type.group, not = old.type) }.take(50).firstOrNull { it.type !in others } ?: return false
        quests = quests.map { if (it === old) new.copy(id = UUID.randomUUID().toString()) else it }
        rerolledToday = true
        save()
        return true
    }

    // ── Progress ──────────────────────────────────────────────────────────────

    /** Volej po každém dohraném zápase, i prohraném. */
    fun onGameEnd(win: Boolean, online: Boolean) {
        progress(QuestType.PLAY_GAMES to 1, QuestType.WIN_GAMES to if (win) 1 else 0, QuestType.WIN_ONLINE to if (win && online) 1 else 0)
    }

    /** Volej po každé výhře v kampani. */
    fun onCampaignWin() = progress(QuestType.WIN_CAMPAIGN to 1)

    /** Volej po každém vyhraném souboji v roguelike. */
    fun onRogueWin() = progress(QuestType.WIN_ROGUE to 1)

    /** Volej, když hráč zahraje kartu (offline i online). [cardType] = typ karty z dat („Útok“, „Magie“…). */
    fun onCardPlayed(cardType: String, combo: Boolean) {
        val byType = when (cardType) {
            "Útok"   -> QuestType.PLAY_ATTACK
            "Stavba" -> QuestType.PLAY_BUILD
            "Magie"  -> QuestType.PLAY_MAGIC
            "Chaos"  -> QuestType.PLAY_CHAOS
            "Důl"    -> QuestType.PLAY_MINE
            else     -> null
        }
        progress(QuestType.PLAY_CARDS to 1, byType to 1, QuestType.PLAY_COMBO to if (combo) 1 else 0)
    }

    /** Co hráčova karta udělala: [damage] = ubrala soupeřovu hradu, [built] = přidala vlastnímu hradu a hradbě. */
    fun onCardResult(damage: Int, built: Int) = progress(QuestType.DEAL_DAMAGE to damage, QuestType.BUILD_UP to built)

    // ── Claim odměny ─────────────────────────────────────────────────────────

    /** Vyplatí odměnu za dokončený quest. Vrátí quest při úspěchu, null jinak. */
    fun claimQuest(questId: String): DailyQuest? {
        val quest = quests.find { it.id == questId && it.canClaim } ?: return null
        quests = quests.map { if (it === quest) quest.copy(claimed = true) else it }
        PlayerProfileManager.addRewards(
            xp   = quest.rewardXp,
            gold = quest.rewardGold,
            gems = quest.rewardGems
        )
        RewardNotifier.emit(RewardNotifier.RewardEvent(
            xp     = quest.rewardXp,
            gold   = quest.rewardGold,
            gems   = quest.rewardGems,
            source = quest.label(),
            iconRes = R.drawable.scroll_icon
        ))
        save()
        return quest
    }

    // ── Interní ───────────────────────────────────────────────────────────────

    private fun progress(vararg gains: Pair<QuestType?, Int>) {
        var changed = false
        val updated = quests.map { q ->
            val gain = gains.sumOf { (type, n) -> if (type == q.type) n.coerceAtLeast(0) else 0 }
            if (gain == 0 || q.completed) return@map q
            changed = true
            q.copy(progress = (q.progress + gain).coerceAtMost(q.target)).also {
                if (it.completed) RewardNotifier.emit(RewardNotifier.RewardEvent(
                    source  = LanguageManager.currentStrings.questCompletedNotif,
                    iconRes = R.drawable.scroll_icon,
                    note    = LanguageManager.currentStrings.questCompletedHint
                ))
            }
        }
        if (changed) { quests = updated; save() }
    }

    // ── Debug (záložka Debug v profilu) ──────────────────────────────────────

    fun debugFinishAll() = progress(*quests.map { it.type to it.target }.toTypedArray())

    fun debugNewDay() { startNewDay(); save() }

    // ── Persistence (kotlinx.serialization) ─────────────────────────────────

    private val listSerializer = ListSerializer(DailyQuest.serializer())

    /** Uloží questy + anti-cheat timestamp. */
    private fun saveWithTime(wallMs: Long, elapsedMs: Long) {
        prefs?.edit()
            ?.putString(KEY_DATE,             dateStringOf(wallMs))
            ?.putLong(KEY_RESET_WALL_MS,      wallMs)
            ?.putLong(KEY_RESET_ELAPSED_MS,   elapsedMs)
            ?.putString(KEY_QUESTS,           json.encodeToString(listSerializer, quests))
            ?.putBoolean(KEY_REROLLED,        rerolledToday)
            ?.apply()
    }

    /** Uloží při průběžném update (progress, claim, reroll) bez změny reset timestampu. */
    private fun save() {
        prefs?.edit()
            ?.putString(KEY_QUESTS,    json.encodeToString(listSerializer, quests))
            ?.putBoolean(KEY_REROLLED, rerolledToday)
            ?.apply()
    }

    private fun load() {
        rerolledToday = prefs?.getBoolean(KEY_REROLLED, false) ?: false
        val raw = prefs?.getString(KEY_QUESTS, null) ?: run { generateQuests(); return }
        runCatching { quests = json.decodeFromString(listSerializer, raw).map { it.withCurrentReward() } }.onFailure { generateQuests() }
    }
}
