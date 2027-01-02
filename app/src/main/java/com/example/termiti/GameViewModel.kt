package com.example.termiti

import androidx.compose.runtime.mutableStateOf
import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Výsledek migrace limitů karet (zobrazí se hráči po prvním spuštění nové verze). */
/**
 * Jedna karta dotčená změnou limitu kopií (rarita karty se posunula, nebo se
 * změnila tabulka [Rarity.maxCopies]).
 */
data class CardLimitChange(
    val cardId        : String,
    /** Kopií rozebráno z kolekce na prach. */
    val fromCollection: Int,
    /** Kopií odebráno z uložených balíčků. */
    val fromDecks     : Int,
    val dustGained    : Int
)

/**
 * Souhrn poslední srovnávací akce limitů kopií. Přežívá restart appky
 * (ukládá se do prefs) a čeká, až ho hráč uvidí v deck builderu — jinak by o
 * rozebrané karty přišel bez jediného slova.
 */
data class CardLimitReport(val changes: List<CardLimitChange>) {
    val dustGained            : Int get() = changes.sumOf { it.dustGained }
    val deckCardsRemoved      : Int get() = changes.sumOf { it.fromDecks }
}

// ── Rozhodnutí ────────────────────────────────────────────────────────────────
/** Jednorázová volba suroviny v DecisionChooseResource (zobrazí se jako tlačítko, ne jako karta). */
data class ResourceChoice(val type: ResourceType, val amount: Int)

data class DecisionState(
    val title           : String,
    val subtitle        : String,
    val options         : List<Card>,
    val resourceChoices : List<ResourceChoice> = emptyList()
)

// Konstanty mimo třídu: vlastnost deklarovaná za init{} by v něm byla ještě null.
private const val LIMITS_FINGERPRINT_KEY = "card_limits_fingerprint"
private const val LIMITS_REPORT_KEY      = "card_limits_report"

class GameViewModel(app: Application) : AndroidViewModel(app) {

    /** Zachytí výjimky z viewModelScope.launch, které by jinak zmizely tiše. */
    private val crashHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("TERMITI_CRASH", "Nezachycená výjimka v korutině!", throwable)
        // Zobrazit v logu celý stack trace – čitelné v Logcat filtrem "TERMITI_CRASH"
        throwable.printStackTrace()
    }

    /**
     * Korutiny JEDNÉ rozehrané hry: tah AI, postupné lízání, časovač rozhodnutí, odhalování
     * ztrát, konec hry. Při nové hře nebo odchodu do menu se celý scope zruší ([cancelGameJobs]).
     * Dřív běžely ve viewModelScope a stará hra po odchodu dohrála na pozadí – AI zahrála kartu
     * se zvukem v menu a mohla přepsat stav právě rozjeté nové hry.
     */
    private var gameScope = newGameScope()
    private fun newGameScope() = kotlinx.coroutines.CoroutineScope(
        viewModelScope.coroutineContext + kotlinx.coroutines.SupervisorJob(viewModelScope.coroutineContext[Job])
    )

    /** Zastaví vše, co dosud rozehraná hra naplánovala. Volat před novou hrou a při odchodu. */
    private fun cancelGameJobs() {
        clearQueue()
        gameScope.coroutineContext[Job]?.cancel()
        gameScope = newGameScope()
        gestures.clear()
        bossRise.value = BossRiseStep.NONE; riseShown = false
    }

    // ── Druhá fáze bosse ─────────────────────────────────────────────────────
    enum class BossRiseStep { NONE, COMING, SHOWN }
    /** Boss právě vstává: COMING = dobíhají animace (vstup je zamčený), SHOWN = obraz přes bojiště. Tah soupeře čeká. */
    val bossRise = androidx.compose.runtime.mutableStateOf(BossRiseStep.NONE)
    private var riseShown = false

    /** Volá bojiště, jakmile boss vstal; obraz se ukáže jen jednou za bitvu. */
    fun startBossRise() {
        if (riseShown) return
        riseShown = true
        bossRise.value = BossRiseStep.COMING
        gameScope.launch(crashHandler) {
            BattleFxClock.awaitEnd(); delay(500L)
            bossRise.value = BossRiseStep.SHOWN
        }
    }
    fun finishBossRise() { bossRise.value = BossRiseStep.NONE }

    /** Vstal boss? Počkej, až hráč obraz zavře. */
    private suspend fun awaitBossRise() {
        if (gameState.value.aiState.risen) startBossRise()
        androidx.compose.runtime.snapshotFlow { bossRise.value }.first { it == BossRiseStep.NONE }
    }

    private val prefs get() = getApplication<Application>()
        .getSharedPreferences("termiti_decks", Context.MODE_PRIVATE)

    // Útočné karty  → platí ATTACK
    // Stavební karty → platí STONES
    // Ostatní (zdroje, doly) → platí MAGIC
    // Katalog všech dostupných karet
    val allCards get() = CardRepository.allCards

    // ── Lokalizace log hlášek ──────────────────────────────────────────────────
    /** Aktivní jazykový balíček – zkratka pro stavbu lokalizovaných log hlášek. */
    private val ls get() = LanguageManager.currentStrings

    /** Lokalizovaný název zdroje pro log hlášky. */
    private fun resLabel(t: ResourceType): String = when (t) {
        ResourceType.MAGIC  -> ls.resMagic
        ResourceType.ATTACK -> ls.resAttack
        ResourceType.STONES -> ls.resStone
        ResourceType.CHAOS  -> ls.resChaos
    }

    // ── Deck sloty ────────────────────────────────────────────────────────────
    val decks = androidx.compose.runtime.mutableStateListOf(
        Deck(0, "Balíček 1"),
        Deck(1, "Balíček 2"),
        Deck(2, "Balíček 3"),
        Deck(3, "Balíček 4"),
        Deck(4, "Balíček 5"),
        Deck(5, "Balíček 6")
    )
    var activeDeckIndex = androidx.compose.runtime.mutableStateOf(0)
        private set

    // ── Uložené roguelike balíčky (šablony, obdoba decks[] z konstruovaného módu) ──
    // Musí být deklarováno PŘED init{} – ten volá loadRoguePresets(), a Kotlin
    // inicializuje vlastnosti v pořadí výskytu v souboru. Kdyby byl tento seznam
    // deklarovaný níž (jako předtím), byl by v okamžiku init{} ještě null → NPE.
    /** Roguelike balíček vybraný v Tvorbě balíčku – s ním se zahajuje běh.
     *  Také PŘED init{}: loadRoguePresets() do něj zapisuje. */
    val rogueSlot = androidx.compose.runtime.mutableStateOf(0)
    val roguePresets = androidx.compose.runtime.mutableStateListOf(
        RoguePreset("Balíček 1"), RoguePreset("Balíček 2"), RoguePreset("Balíček 3"),
        RoguePreset("Balíček 4"), RoguePreset("Balíček 5"), RoguePreset("Balíček 6")
    )

    /**
     * Nezobrazené hlášení o srovnání limitů kopií – null = není co hlásit.
     * Čte ho deck builder ([DeckBuilderScreen]) a po odkliknutí zavolá
     * [dismissCardChanges].
     */
    val cardLimitReport = androidx.compose.runtime.mutableStateOf<CardLimitReport?>(null)

    /** Karty změněné od verze, kterou hráč naposledy viděl (rarita, cena, účinek). */
    val cardDiffs = androidx.compose.runtime.mutableStateOf<List<CardDiff>>(emptyList())

    init {
        loadDecks()
        loadRoguePresets()
        migrateLimitKeys()
        loadCardLimitReport()
        loadCardDiffs()          // před srovnáním limitů – to zapíše otisk, podle kterého se pozná čerstvá instalace
        reconcileCardLimits()
    }

    // ── Změny karet od posledně ──────────────────────────────────────────────
    //
    // V souborech aplikace leží cards.json, který hráč naposledy viděl. Rozdíl proti
    // aktuálnímu katalogu ukáže deck builder; po odkliknutí se soubor přepíše.
    // Víc aktualizací mezi dvěma návštěvami se tak sečte samo.

    private val seenCardsFile get() = java.io.File(getApplication<Application>().filesDir, "cards_seen.json")

    private fun loadCardDiffs() {
        val now = CardRepository.rawJson
        if (now.isEmpty()) return
        runCatching {
            val seen = when {
                seenCardsFile.exists() -> seenCardsFile.readText()
                // Hráč z verze, která si katalog ještě neukládala: počítá se od 0.11.0
                prefs.contains(LIMITS_FINGERPRINT_KEY) ->
                    getApplication<Application>().assets.open("cards_0_11_0.json").bufferedReader().use { it.readText() }
                else -> now
            }
            if (seen != now) cardDiffs.value = CardChanges.diff(seen, now)
            if (cardDiffs.value.isEmpty() && (seen != now || !seenCardsFile.exists())) seenCardsFile.writeText(now)
        }.onFailure {
            Log.e("GameViewModel", "Porovnání karet selhalo", it)
            seenCardsFile.delete()
        }
    }

    // ── Srovnání limitů kopií ────────────────────────────────────────────────
    //
    // Limit kopií karty = Rarity.maxCopies. Když se posune (karta změní raritu,
    // nebo se přepíše tabulka v Rarity.kt), může hráč držet víc kopií, než je
    // nově povoleno — v kolekci i v uložených balíčcích.
    //
    // Dřív to řešil jednorázový příznak v prefs ("rarity_migration_v2"), který
    // se musel při KAŽDÉ další změně limitů ručně zvednout. Na to se dá snadno
    // zapomenout a hráči by zůstal nelegální balíček. Místo toho se drží otisk
    // (fingerprint) všech aktuálních limitů: jakmile se katalog v tomhle ohledu
    // liší od uloženého stavu, srovnání proběhne samo.

    /**
     * Do 0.11.1 byly klíče vlastnosti třídy deklarované až za init{}, takže v něm byly ještě null
     * a otisk i hlášení se ukládaly pod stejný prázdný klíč. Hodnotu přesune tam, kam patří.
     */
    private fun migrateLimitKeys() {
        val old = prefs.getString(null, null) ?: return
        val edit = prefs.edit().remove(null)
        if (':' in old) edit.putString(LIMITS_REPORT_KEY, old).putString(LIMITS_FINGERPRINT_KEY, "")
        else edit.putString(LIMITS_FINGERPRINT_KEY, old)
        edit.apply()
    }

    /**
     * Stabilní otisk limitů celého katalogu (id → maxCopies).
     * FNV-1a 64bit — na rozdíl od [String.hashCode] nezávisí na verzi JVM.
     */
    private fun currentLimitsFingerprint(): String {
        var hash = -3750763034362895579L          // FNV offset basis
        allCards.sortedBy { it.id }.forEach { card ->
            "${card.id}:${card.rarity.maxCopies};".forEach { ch ->
                hash = (hash xor ch.code.toLong()) * 1099511628211L
            }
        }
        return java.lang.Long.toHexString(hash)
    }

    /**
     * Porovná uložený otisk limitů s aktuálním a při rozdílu srovná kolekci
     * i balíčky. Výsledek se uloží pro pozdější zobrazení v deck builderu.
     *
     * Na čerstvé instalaci (a při prvním spuštění buildu s touhle kontrolou)
     * se jen zapíše výchozí otisk — hráč o nic nepřišel, není co hlásit.
     */
    private fun reconcileCardLimits() {
        if (allCards.isEmpty()) return            // katalog se nenačetl → nic neřež
        val fingerprint = currentLimitsFingerprint()
        val stored      = prefs.getString(LIMITS_FINGERPRINT_KEY, null)
        if (stored == fingerprint) return
        if (stored == null) {
            prefs.edit().putString(LIMITS_FINGERPRINT_KEY, fingerprint).apply()
            return
        }
        val changes = applyCardLimits()
        prefs.edit().putString(LIMITS_FINGERPRINT_KEY, fingerprint).apply()
        if (changes.isNotEmpty()) saveCardLimitReport(changes)
    }

    /**
     * Ořízne kolekci i balíčky na aktuální limity.
     *
     * Pořadí je podstatné: nejdřív kolekce (přebytek → prach), teprve pak
     * balíčky — ty se ořezávají na [CardCollectionManager.usableCopies], takže
     * odrážejí kolekci PO srovnání, ne před ním.
     */
    private fun applyCardLimits(): List<CardLimitChange> {
        val cardMap        = allCards.associateBy { it.id }
        val fromCollection = mutableMapOf<String, Int>()
        val dustPerCard    = mutableMapOf<String, Int>()

        // ── 1. Kolekce ───────────────────────────────────────────────────────
        PlayerProfileManager.profile?.let { profile ->
            var dustTotal = 0
            val newCollection = profile.cardCollection.mapValues { (id, count) ->
                val card   = cardMap[id] ?: return@mapValues count
                val limit  = card.rarity.maxCopies
                val excess = (count - limit).coerceAtLeast(0)
                // Základní karty se rozebrat nedají (jsou zdarma v plném počtu),
                // takže se uložený počet jen srovná — hráč nic neztrácí a do
                // hlášení nepatří.
                if (excess > 0 && !CardCollectionManager.isBasicCard(card)) {
                    fromCollection[id] = excess
                    val dust = excess * card.rarity.dustValue
                    dustPerCard[id] = dust
                    dustTotal += dust
                }
                count.coerceAtMost(limit)
            }.filter { it.value > 0 }

            if (newCollection != profile.cardCollection || dustTotal > 0) {
                PlayerProfileManager.save(
                    profile.copy(
                        cardCollection = newCollection,
                        dust           = profile.dust + dustTotal
                    )
                )
            }
        }

        // ── 2. Balíčky ───────────────────────────────────────────────────────
        // Bez profilu vrací usableCopies() 0 pro všechno → oříznout na skutečně
        // vlastněné kopie by vymazalo celý balíček. V tom případě drž jen tvrdý
        // limit rarity.
        val hasProfile = PlayerProfileManager.profile != null
        val fromDecks  = mutableMapOf<String, Int>()
        decks.forEachIndexed { i, deck ->
            val newCounts = deck.cardCounts.mapValues { (id, count) ->
                val card    = cardMap[id] ?: return@mapValues 0   // karta zmizela z katalogu
                val limit   = if (hasProfile) CardCollectionManager.usableCopies(card)
                              else card.rarity.maxCopies
                val clamped = count.coerceAtMost(limit)
                if (clamped < count) fromDecks[id] = (fromDecks[id] ?: 0) + (count - clamped)
                clamped
            }.filter { it.value > 0 }
            if (newCounts != deck.cardCounts) {
                decks[i] = deck.copy(cardCounts = newCounts)
                saveDeck(i)
            }
        }
        // Roguelike balíčky stejně (do hlášení se nepočítají – hlášení mluví o constructed balíčcích)
        if (hasProfile) roguePresets.indices.forEach { i ->
            roguePresets[i].cardCounts.forEach { (id, n) ->
                val card = cardMap[id] ?: return@forEach
                val allowed = CardCollectionManager.usableCopies(card)
                if (n > allowed) setRogueCardCount(i, id, allowed)
            }
        }

        return (fromCollection.keys + fromDecks.keys).sorted().map { id ->
            CardLimitChange(
                cardId         = id,
                fromCollection = fromCollection[id] ?: 0,
                fromDecks      = fromDecks[id]      ?: 0,
                dustGained     = dustPerCard[id]    ?: 0
            )
        }
    }

    // ── Hlášení pro deck builder ─────────────────────────────────────────────
    // Formát v prefs: "id:kolekce:balicky:prach|id:kolekce:balicky:prach"

    /** Uloží hlášení; pokud nějaké čeká nezobrazené, sloučí je (nic se neztratí). */
    private fun saveCardLimitReport(changes: List<CardLimitChange>) {
        val merged = LinkedHashMap<String, CardLimitChange>()
        (cardLimitReport.value?.changes.orEmpty() + changes).forEach { c ->
            val prev = merged[c.cardId]
            merged[c.cardId] = if (prev == null) c else CardLimitChange(
                cardId         = c.cardId,
                fromCollection = prev.fromCollection + c.fromCollection,
                fromDecks      = prev.fromDecks      + c.fromDecks,
                dustGained     = prev.dustGained     + c.dustGained
            )
        }
        val report = CardLimitReport(merged.values.toList())
        cardLimitReport.value = report
        prefs.edit().putString(
            LIMITS_REPORT_KEY,
            report.changes.joinToString("|") {
                "${it.cardId}:${it.fromCollection}:${it.fromDecks}:${it.dustGained}"
            }
        ).apply()
    }

    private fun loadCardLimitReport() {
        val raw = prefs.getString(LIMITS_REPORT_KEY, "").orEmpty()
        if (raw.isBlank()) return
        val changes = raw.split("|").mapNotNull { entry ->
            val p = entry.split(":")
            if (p.size != 4) return@mapNotNull null
            CardLimitChange(
                cardId         = p[0],
                fromCollection = p[1].toIntOrNull() ?: 0,
                fromDecks      = p[2].toIntOrNull() ?: 0,
                dustGained     = p[3].toIntOrNull() ?: 0
            )
        }
        if (changes.isNotEmpty()) cardLimitReport.value = CardLimitReport(changes)
    }

    /** Hráč okno změn odklikl v deck builderu — zahoď hlášení a zapamatuj si aktuální karty. */
    fun dismissCardChanges() {
        cardLimitReport.value = null
        prefs.edit().remove(LIMITS_REPORT_KEY).apply()
        if (cardDiffs.value.isNotEmpty()) {
            cardDiffs.value = emptyList()
            runCatching { seenCardsFile.writeText(CardRepository.rawJson) }
        }
    }

    private fun saveDeck(index: Int) {
        val value = decks[index].cardCounts.entries
            .joinToString(";") { "${it.key}:${it.value}" }
        prefs.edit().putString("deck_$index", value).apply()
    }

    private fun loadDecks() {
        decks.forEachIndexed { i, deck ->
            val name = withoutPresetEmoji(prefs.getString("deck_name_$i", deck.name) ?: deck.name)
            val str  = prefs.getString("deck_$i", "") ?: ""
            val cardCounts = if (str.isNotEmpty()) {
                str.split(";").mapNotNull { entry ->
                    val parts = entry.split(":")
                    if (parts.size == 2) parts[0] to (parts[1].toIntOrNull() ?: return@mapNotNull null)
                    else null
                }.toMap()
            } else emptyMap()
            // Neupravený startovní balíček dostane nové složení
            decks[i] = deck.copy(name = name, cardCounts = if (cardCounts in OLD_STARTER_DECKS) STARTER_DECK else cardCounts)
        }
        activeDeckIndex.value = prefs.getInt("active_deck", 0)
    }

    /** Nastaví balíček 0 jako předpřipravený startovní balíček pro nováčka. */
    fun grantStarterDeck() {
        val deckName = "Začátečník"
        decks[0] = decks[0].copy(name = deckName, cardCounts = STARTER_DECK)
        prefs.edit()
            .putString("deck_name_0", deckName)
            .putString("deck_0", STARTER_DECK.entries.joinToString(";") { "${it.key}:${it.value}" })
            .apply()
    }

    /** Zkušební build: startovní balíček do prvního volného místa (nic nepřepíše) a zvolit ho. */
    fun addStarterDeck() {
        val have = decks.indexOfFirst { it.cardCounts == STARTER_DECK }
        val i = if (have >= 0) have else decks.indexOfFirst { it.cardCounts.isEmpty() }
        if (i < 0) return
        if (have < 0) { decks[i] = decks[i].copy(cardCounts = STARTER_DECK); saveDeck(i); renameDeck(i, "Začátečník") }
        activeDeckIndex.value = i
        prefs.edit().putInt("active_deck", i).apply()
    }

    fun renameDeck(index: Int, name: String) {
        val trimmed = name.trim().take(20).ifEmpty { "Balíček ${index + 1}" }
        decks[index] = decks[index].copy(name = trimmed)
        prefs.edit().putString("deck_name_$index", trimmed).apply()
    }

    fun setActiveDeck(index: Int) {
        activeDeckIndex.value = index
        prefs.edit().putInt("active_deck", index).apply()
    }

    /**
     * Smaže balíček: místo zůstane prázdné s původním názvem. Vrací místo, které se má dál upravovat –
     * když zmizel aktivní balíček, stane se aktivním první jiný hotový.
     */
    fun deleteDeck(index: Int, rogue: Boolean, editing: Int): Int {
        val name = "Balíček ${index + 1}"
        if (rogue) {
            roguePresets[index] = RoguePreset(name)
            prefs.edit().remove("rogue_preset_$index").remove("rogue_preset_name_$index").apply()
            if (index == rogueSlot.value) syncRogueDraft()
        } else {
            decks[index] = decks[index].copy(name = name, cardCounts = emptyMap())
            prefs.edit().remove("deck_$index").remove("deck_name_$index").apply()
            if (index == activeDeckIndex.value) decks.indexOfFirst { it.isValid }.takeIf { it >= 0 }?.let { setActiveDeck(it) }
        }
        if (index != editing) return editing
        return if (rogue) roguePresets.indexOfFirst { it.cardCounts.isNotEmpty() }.coerceAtLeast(0) else activeDeckIndex.value
    }

    fun setCardCount(deckIndex: Int, cardId: String, count: Int) {
        val deck = decks[deckIndex]
        val maxCopies = allCards.find { it.id == cardId }?.rarity?.maxCopies ?: 1
        val newCounts = deck.cardCounts.toMutableMap()
        if (count <= 0) newCounts.remove(cardId) else newCounts[cardId] = count.coerceAtMost(maxCopies)
        decks[deckIndex] = deck.copy(cardCounts = newCounts)
        saveDeck(deckIndex)
    }

    /**
     * Po rozebrání karty: ve VŠECH balíčcích srovná počet kopií [cardId] na to, co hráč
     * ještě vlastní. Bez toho rozebraná karta v balíčku zůstala a dalo se s ní dál hrát.
     * Balíček tím může klesnout pod 30 – hra s ním se pak nespustí (MainActivity.withFullDeck).
     */
    fun trimDecksToOwned(cardId: String) {
        val card    = allCards.find { it.id == cardId } ?: return
        val allowed = CardCollectionManager.usableCopies(card)
        decks.indices.forEach { i ->
            if ((decks[i].cardCounts[cardId] ?: 0) > allowed) setCardCount(i, cardId, allowed)
        }
        roguePresets.indices.forEach { i ->
            if ((roguePresets[i].cardCounts[cardId] ?: 0) > allowed) setRogueCardCount(i, cardId, allowed)
        }
    }

    /**
     * Srovná VŠECHNY balíčky (constructed i roguelike) na karty, které hráč opravdu vlastní.
     * Zachytí i karty rozebrané dřív, než rozebrání balíčky ořezávalo (před 6. 10. 2026),
     * a balíčky postavené se zapnutým „odemknout vše", když se přepínač zase vypne.
     * Bezpečné: šablony i startovní balíček obsahují jen vlastněné / základní karty.
     * Bez profilu nic nedělá – usableCopies by vrátilo 0 a balíčky by se vymazaly.
     */
    fun trimAllDecksToOwned() {
        if (PlayerProfileManager.profile == null || allCards.isEmpty()) return
        val byId = allCards.associateBy { it.id }
        decks.indices.forEach { i ->
            decks[i].cardCounts.forEach { (id, n) ->
                val c = byId[id] ?: return@forEach
                val allowed = CardCollectionManager.usableCopies(c)
                if (n > allowed) setCardCount(i, id, allowed)
            }
        }
        roguePresets.indices.forEach { i ->
            roguePresets[i].cardCounts.forEach { (id, n) ->
                val c = byId[id] ?: return@forEach
                val allowed = CardCollectionManager.usableCopies(c)
                if (n > allowed) setRogueCardCount(i, id, allowed)
            }
        }
    }

    /** Doplní rozdělaný balíček na 30 karet z těch, které hráč vlastní – viz [completeDeck]. */
    fun autoCompleteDeck(deckIndex: Int) {
        val filled = completeDeck(decks[deckIndex].cardCounts, allCards) { CardCollectionManager.usableCopies(it) }
        decks[deckIndex] = decks[deckIndex].copy(cardCounts = filled)
        saveDeck(deckIndex)
    }


    // ── Předpřipravené šablony (každá přesně 30 karet) ───────────────────────
    /** Předdefinované balíčky – viz [PRESET_DECKS] (PresetDecks.kt). */
    val presetTemplates: List<Pair<String, Map<String, Int>>> = PRESET_DECKS

    /** Nahraje do balíčku [index] karty z kódu ([DeckCode.import] už je srovnal na vlastněné); název mění volající. */
    fun loadDeckCode(index: Int, counts: Map<String, Int>, rogue: Boolean) {
        if (!rogue) {
            decks[index] = decks[index].copy(cardCounts = counts)
            saveDeck(index)
            return
        }
        roguePresets[index] = roguePresets[index].copy(cardCounts = counts)
        prefs.edit()
            .putString("rogue_preset_$index", counts.entries.joinToString(";") { "${it.key}:${it.value}" })
            .apply()
        if (index == rogueSlot.value) syncRogueDraft()
    }

    /** Nahraje šablonu do slotu [deckIndex] a balíček po ní pojmenuje. */
    fun loadPreset(deckIndex: Int, presetIndex: Int) {
        val (presetName, template) = presetTemplates[presetIndex]
        // Filtruj šablonu podle skutečně vlastněných karet
        val filtered = template.mapNotNull { (cardId, wantedCount) ->
            val card    = allCards.find { it.id == cardId } ?: return@mapNotNull null
            val allowed = CardCollectionManager.usableCopies(card)
            if (allowed <= 0) null else cardId to minOf(wantedCount, allowed)
        }.toMap()
        decks[deckIndex] = decks[deckIndex].copy(cardCounts = filtered)
        saveDeck(deckIndex)
        // Název se ukládá česky, localizedDeckName ho podle něj přeloží.
        renameDeck(deckIndex, presetName)
    }


    /** Pasivní schopnosti, které AI dostala na začátku aktuální (offline) hry.
     *  Musí být inicializováno PŘED gameState, protože createInitialState() do něj zapisuje. */
    var aiPassiveAbilities = androidx.compose.runtime.mutableStateOf<List<PassiveAbility>>(emptyList())
        private set

    /** Avatar soupeře bez kampaňové identity (rychlá hra, aréna) – losuje se jednou za hru.
     *  Top bar i log ho čtou odsud, aby ukazovaly stejnou ikonu. */
    var randomOpponentAvatar = androidx.compose.runtime.mutableStateOf(randomEnemyAvatar())
        private set

    var gameState = androidx.compose.runtime.mutableStateOf(createInitialState())
        private set

    /** Quick draw: extra karta dolíznutá jen jednou na prvním tahu hráče. */
    private var quickDrawUsed = false
    var log = androidx.compose.runtime.mutableStateOf<List<LogEntry>>(emptyList())
        private set
    var gameOver = androidx.compose.runtime.mutableStateOf<GameResult?>(null)
        private set
    /** true po dobu 1s po rozhodující kartě – blokuje vstup, aby bylo vidět co rozhodlo */
    var gameEndPending = androidx.compose.runtime.mutableStateOf(false)
        private set
    private var gameEndJob: kotlinx.coroutines.Job? = null
    var lastCard           = androidx.compose.runtime.mutableStateOf<Card?>(null);          private set
    var lastCardAction     = androidx.compose.runtime.mutableStateOf(CardAction.PLAYED);   private set
    var lastCardIsPlayer   = androidx.compose.runtime.mutableStateOf(true);                private set
    /** Karta zahrána AI – zobrazena v řadě AI ruky, maže se při konci hráčova tahu. */
    var revealedAiCard     = androidx.compose.runtime.mutableStateOf<Card?>(null);         private set
    var revealedAiCardIdx  = androidx.compose.runtime.mutableStateOf<Int?>(null);          private set
    var cardHistory        = androidx.compose.runtime.mutableStateOf<List<CardHistoryEntry>>(emptyList()); private set
    /** Karty ztracené hráčem kvůli BurnCard / StealCard AI (celá hra). */
    var lostToOpponent     = androidx.compose.runtime.mutableStateOf<List<CardHistoryEntry>>(emptyList()); private set
    /**
     * Ordered log karet, které AI ztratila ze své ruky (spálené/ukradené hráčovou kartou –
     * BurnCard, StealCard, RandomizeHands, SwapHands…). Konzumuje NewBattlefield pro ghost
     * efekt v AI stripu. Bez fronty by více ztrát v JEDNÉ akci (např. Spálená knihovna,
     * BurnCard(2)) ukázalo tutéž (poslední) kartu 2× – ghost mechanika dřív četla jen
     * jedinou proměnnou `lastCard`, kterou dvě synchronní volání přepsaly dřív, než proběhla
     * rekompozice mezi nimi.
     */
    /** Karty spálené přímo v balíčku (Likvidace) – bojiště je nechá shořet u balíčku; isMine = z mého. */
    var deckBurnLog        = androidx.compose.runtime.mutableStateOf<List<CardHistoryEntry>>(emptyList()); private set
    /** Právě líznutá Únava – GameScreen ji nechá přiletět z prázdného balíčku. */
    val fatigueDraw        = androidx.compose.runtime.mutableStateOf<FatigueDraw?>(null)
    var aiHandLossLog      = androidx.compose.runtime.mutableStateOf<List<CardHistoryEntry>>(emptyList()); private set
    /** Snímky pro replay aktuální hry. */
    private val replayFrames = mutableListOf<ReplayFrame>()
    // Combo: hráč zahrál combo kartu – kolo nepokračuje automaticky
    var isPlayerComboTurn = androidx.compose.runtime.mutableStateOf(false)
        private set
    /** AI v posledním tahu nic neudělala a oba balíčky byly prázdné: přeskočí-li teď i hráč, hra končí (stejně jako online). */
    private val aiPassedEmpty = androidx.compose.runtime.mutableStateOf(false)
    /** Ukončí hru, když hráč teď přeskočí tah? AI bez karet v ruce i balíčku přeskočí vždy. */
    fun waitEndsGame(st: GameState): Boolean = !st.playerState.fatigueOn &&
        st.playerState.deck.isEmpty() && st.aiState.deck.isEmpty() &&
            (st.aiState.hand.isEmpty() || (aiPassedEmpty.value && !playerDiscardUsed.value))
    // Zahození karty NEukončuje tah, ale je povolené jen 1× za kolo
    var playerDiscardUsed = androidx.compose.runtime.mutableStateOf(false)
        private set

    // ── Kampaň ───────────────────────────────────────────────────────────────
    /** Aktuálně hraný soupeř v kampani (null = normální hra / aréna). */
    var activeCampaignOpponent = androidx.compose.runtime.mutableStateOf<CampaignOpponent?>(null)
        private set

    /**
     * Pozadí aktuálního bojiště – vybráno JEDNOU při startu hry (restartGame/
     * startCampaignBattle/startRoguelike), ne odvozeno reaktivně
     * v Composable, aby se neměnilo při každé rekompozici. Náhodné mimo kampaň,
     * u kampaně dané lokací (jinak default).
     */
    var battleBackgroundResId = androidx.compose.runtime.mutableStateOf(R.drawable.castle_background)
        private set

    /**
     * Vzhled soupeřova hradu/hradby MIMO kampaň – kampaň má vlastní skin daný lokací
     * (CampaignOpponent.aiCastleSkin/aiWallSkin, viz GameScreen.kt). Vybráno JEDNOU
     * při startu hry (stejný vzor jako [battleBackgroundResId]); default (castle_player/
     * wall_player) v normálním módu, náhodné ve vlastním balíčku / super-random módu.
     */
    var opponentCastleResId = androidx.compose.runtime.mutableStateOf(R.drawable.castle_player)
        private set
    var opponentWallResId = androidx.compose.runtime.mutableStateOf(R.drawable.wall_player2)
        private set
    /**
     * Rub karet AI soupeře MIMO kampaň/roguelike (ty mají aiCardBackSkin). Náhodný
     * v supernáhodném a vlastním balíčku (restartGame), jinak základní; vybráno JEDNOU při startu.
     */
    var opponentCardBackResId = androidx.compose.runtime.mutableStateOf(R.drawable.card_back_frame)
        private set

    // ── Mulligan ──────────────────────────────────────────────────────────────
    var isMulligan = androidx.compose.runtime.mutableStateOf(true)
        private set
    var mulliganSelected = androidx.compose.runtime.mutableStateOf<Set<String>>(emptySet())
        private set

    // ── Rozhodnutí ────────────────────────────────────────────────────────────
    var pendingDecision    = androidx.compose.runtime.mutableStateOf<DecisionState?>(null)
        private set
    private var decisionPlayer       : PlayerState? = null
    private var decisionAi           : PlayerState? = null
    private var decisionOld          : GameState?   = null
    private var decisionIsCombo      : Boolean      = false
    private var decisionEffect       : CardEffect?  = null
    private var decisionPendingDraws : Int          = 0
    /** Kámen mudrců: surovina vybraná v 1. kroku (null = teprve se vybírá). */
    private var convertFrom          : ResourceType? = null
    // Příznak: karta s Rozhodnutím je ve vzduchu (animace letu), overlay se teprve zobrazí.
    // Blokuje playCard, aby hráč nemohl zahrát další kartu v tomto 330ms okně.
    private var awaitingDecisionOverlay : Boolean   = false
    /** Hráč právě vybírá (nebo se výběr hned otevře) – animace karty počká ([BattleFxHost.deciding]). */
    val decisionOpen: Boolean get() = awaitingDecisionOverlay || pendingDecision.value != null

    fun toggleMulliganCard(cardId: String) {
        // Tutoriál: vybrat jde jen karta, kterou skript chce vyměnit
        (tutorialExpect as? TutExpect.Mulligan)?.let { m ->
            val card = gameState.value.playerState.hand.firstOrNull { it.id == cardId }
            if (card?.baseId != m.baseId) return
        }
        val cur = mulliganSelected.value
        mulliganSelected.value = if (cardId in cur) cur - cardId else cur + cardId
    }

    /**
      * Provede výměnu vybraných karet, ale mulligan NEZAVÍRÁ.
      *
      * Overlay ([MulliganOverlay]) si po této změně dolíznuté karty sám rozdá
      * animací a teprve pak zavolá [finishMulligan]. Kdyby se mulligan zavřel
      * tady, karty by se objevily v ruce bez toho, aby si je hráč prohlédl.
      */
    fun confirmMulligan() {
        val ids = mulliganSelected.value
        if (ids.isEmpty()) return
        val old    = gameState.value
        val player = old.playerState.deepCopy()

        // Které sloty se výměnou uvolní. Náhrady půjdou PŘESNĚ do nich, aby
        // ponechané karty zůstaly, kde jsou. Kdyby se jen odebraly a náhrady
        // připojily na konec (jak to bylo dřív), ponechaná karta by se
        // teleportovala doleva – při výměně 1.–3. karty skočila čtvrtá na první
        // místo dřív, než se stihly dolíznout náhrady.
        val freedSlots = player.hand.withIndex()
            .filter { it.value.id in ids }
            .map { it.index }
        val returned = player.hand.filter { it.id in ids }
        player.hand.removeAll { it.id in ids }

        // Lízni náhrady DŘÍV, než vrácené karty zamícháš zpět do balíčku
        // → hráč nemůže dolíznout tytéž karty, které právě vyměnil
        // (stejné pravidlo jako online server v handleMulligan)
        val keptCount = player.hand.size
        player.drawCards(returned.size)
        val kept  = player.hand.take(keptCount)
        val drawn = player.hand.drop(keptCount)

        // Slož ruku zpět: uvolněné sloty dostanou nové karty, zbytek zůstává
        player.hand.clear()
        var ki = 0
        var di = 0
        repeat(kept.size + drawn.size) { i ->
            when {
                i in freedSlots && di < drawn.size -> player.hand.add(drawn[di++])
                ki < kept.size                     -> player.hand.add(kept[ki++])
                di < drawn.size                    -> player.hand.add(drawn[di++])
            }
        }

        player.deck.addAll(returned)
        // Tutoriál: vrácená karta jde dospod a balíček se nemíchá (pořadí je dané skriptem)
        if (!tutorialActive.value) player.deck.shuffle()

        gameState.value        = old.copy(playerState = player)
        mulliganSelected.value = emptySet()
        // Roguelike: výměna proběhla → po vypnutí a zapnutí už se nesmí měnit znovu
        snapshotRogueBattle("MULLIGAN_DONE")
    }

    /** „Hrát bez výměny" – jen zruš výběr; zavření řeší [finishMulligan]. */
    fun skipMulligan() {
        mulliganSelected.value = emptySet()
        snapshotRogueBattle("MULLIGAN_DONE")
    }

    /**
     * Zavře mulligan a rozjede první tah. Volá overlay, až karty „odejdou
     * do ruky" – do té doby je ruka dole prázdná a hráč kouká na mulligan.
     */
    fun finishMulligan() {
        if (!isMulligan.value) return
        isMulligan.value       = false
        mulliganSelected.value = emptySet()
        if (tutorialExpect is TutExpect.Mulligan) tutorialNext()
        // Karty do ruky přenesl overlay (HANDOFF) a HandPanel je znovu nerozdává,
        // takže stačí krátký nádech, ne čekání na animaci celého lízání.
        afterMulligan(startDelayMs = 300L)
    }

    /**
     * Po hráčově výměně vymění karty i soupeř (jen rychlá hra; obtížnost kampaně a roguelike je vyladěná bez výměny).
     * Je to vidět: ruby odletí do jeho balíčku a přiletí nové. Hráč je mezitím zamčený (activePlayer = AI).
     */
    private fun afterMulligan(startDelayMs: Long) {
        val old  = gameState.value
        val swap = if (matchMode == null || matchMode == MatchMode.CAMPAIGN) emptyList()
                   else AiMulligan.choose(getApplication<Application>(), old.aiState, superRandom = matchMode != MatchMode.GAME,
                                         first = old.activePlayer == ActivePlayer.AI)
        if (swap.isEmpty()) { maybeStartAiFirstTurn(startDelayMs); return }
        gameState.value = old.copy(activePlayer = ActivePlayer.AI)
        gameScope.launch(crashHandler) {
            delay(maxOf(startDelayMs, 250L))
            gestures.returnCards(old.aiState.hand.size, swap.map { c -> old.aiState.hand.indexOfFirst { it.id == c.id } })
            val ai = old.aiState.deepCopy()
            AiMulligan.exchange(ai, swap, old.aiMaxHand)
            SoundManager.playCardDraw()
            gameState.value = old.copy(aiState = ai, activePlayer = ActivePlayer.AI)
            gestures.clear()   // hned: po překreslení obrazovky by jinak do balíčku odletěly už nové karty
            delay(AI_DRAW_MS + 200L * (swap.size - 1))
            gameState.value = old.copy(aiState = ai)
            maybeStartAiFirstTurn()
        }
    }

    // ── Rozhodnutí – helpery ──────────────────────────────────────────────────

    private fun buildDecisionOptions(
        fx: CardEffect,
        self: PlayerState,
        opponent: PlayerState,
        excludeId: String? = null,   // vyloučí právě zahranou kartu z nabídky (Vzpomínka)
        selfWinTarget: Int = gameState.value.playerWinTarget
    ): List<Card> = if (fx is CardEffect.DecisionConvertResource) convertFromCards(self)
                    else if (fx is CardEffect.DecisionDispelAura) auraOptionCards(self, opponent, allCards)
                    else decisionOptions(fx, self, opponent, allCards, excludeId, selfWinTarget, ::resourcePlaceholderCard)

    /** Kámen mudrců, 1. krok: suroviny, které hráč má (co dá). */
    private fun convertFromCards(self: PlayerState): List<Card> =
        ResourceType.entries.filter { (self.resources[it] ?: 0) > 0 }.map { t ->
            val n = self.resources[t] ?: 0
            resourcePlaceholderCard(t, n).copy(id = "__conv_${t.name}", name = "$n ${resLabel(t)}",
                description = ls.decisionConvertFromDesc.format(n), effects = emptyList())
        }

    /** Kámen mudrců, 2. krok: na co se [n] kusů suroviny [from] přemění. */
    private fun convertToCards(from: ResourceType, n: Int): List<Card> =
        ResourceType.entries.filter { it != from }.map { t ->
            resourcePlaceholderCard(t, n).copy(id = "__conv_${t.name}", description = ls.decisionConvertToDesc.format(n, resLabel(t)), effects = emptyList())
        }

    /** Vytvoří placeholder kartu reprezentující volbu suroviny v [CardEffect.DecisionChooseResource]. */
    private fun resourcePlaceholderCard(type: ResourceType, amount: Int): Card {
        val artRes = when (type) {
            ResourceType.MAGIC  -> R.drawable.art_placeholder_magie
            ResourceType.ATTACK -> R.drawable.art_placeholder_utok
            ResourceType.STONES -> R.drawable.art_placeholder_kamen
            ResourceType.CHAOS  -> R.drawable.art_placeholder_chaos
        }
        val label = resLabel(type)
        val drain = amount < 0
        return Card(
            id            = "__res_${type.name}",
            name          = if (drain) "−${-amount} $label" else "+$amount $label",
            description   = if (drain) ls.decisionDrainCardDesc.format(-amount, label) else ls.decisionResourceCardDesc.format(amount, label),
            cost          = 0,
            costType      = type,
            effects       = listOf(if (drain) CardEffect.DrainResource(type, -amount) else CardEffect.AddResource(type, amount)),
            isPlaceholder = true,
            type          = label,
            artResId      = artRes,
            artScale      = 0.80f,
            artBiasY      = -0.5f
        )
    }

    private fun buildDecisionState(fx: CardEffect, options: List<Card>): DecisionState = when (fx) {
        is CardEffect.DecisionBurnOpponent   -> DecisionState(ls.decisionTitle, ls.decisionBurnOpponent, options)
        is CardEffect.DecisionChooseType     -> DecisionState(ls.decisionTitle, ls.decisionChooseType.format(chooseTypeLabel(fx.cardType, ls)), options)
        is CardEffect.DecisionFromDiscard    -> DecisionState(ls.decisionTitle, ls.decisionFromDiscard, options)
        is CardEffect.DecisionFromDeck       -> DecisionState(ls.decisionTitle, ls.decisionFromDeck, options)
        is CardEffect.DecisionDrawFromDeck   -> DecisionState(ls.decisionTitle, ls.decisionDrawFromDeck, options)
        is CardEffect.DecisionMine           -> DecisionState(ls.decisionTitle, ls.decisionMine, options)
        is CardEffect.SmartJoker             -> DecisionState(ls.decisionTitle, ls.decisionSmartJoker, options)
        is CardEffect.PeekAndStealHand       -> DecisionState(ls.decisionPeekTitle, ls.decisionPeekSubtitle, options)
        is CardEffect.DecisionConvertResource -> DecisionState(ls.decisionConvertTitle, ls.decisionConvertFrom, options)
        is CardEffect.DecisionDispelAura     -> DecisionState(ls.decisionDispelTitle, ls.decisionDispel, options)
        is CardEffect.DecisionStealAura      -> DecisionState(ls.decisionTitle, ls.decisionSteal, options)
        is CardEffect.DecisionCastAura       -> DecisionState(ls.decisionTitle, if (fx.curse) ls.decisionCastCurse else ls.decisionCastAura, options)
        is CardEffect.DecisionChooseEffect   -> DecisionState(effectOptionTitle(allCards.firstOrNull { fx in it.effects }, ls), ls.decisionWar, options)
        is CardEffect.DecisionDiscardCopies  -> DecisionState(ls.decisionTitle, ls.decisionChronicle.format(fx.copies), options)
        is CardEffect.DecisionChooseResource -> if (fx.drain) DecisionState(ls.decisionDrainTitle, ls.decisionDrainSubtitle, options)
                                                else DecisionState(ls.decisionAlchemyTitle, ls.decisionAlchemySubtitle, options)
        else -> DecisionState("", "", emptyList())
    }


    /** Hráč si vybral [chosen] v overlay Rozhodnutí — aplikuje efekt a pokračuje v tahu. */
    fun resolveDecision(chosen: Card) {
        val player     = decisionPlayer  ?: return
        // Kopie: se stejným objektem by Compose soupeřův panel nepřekreslil (ztráta surovin – Sabotér)
        val ai         = decisionAi?.deepCopy() ?: return
        val old        = decisionOld     ?: return
        val isComboCard = decisionIsCombo
        val effect     = decisionEffect  ?: return


        if (effect is CardEffect.DecisionConvertResource && convertFrom == null) {
            // 1. krok: zapamatuj surovinu a nabídni, na co se přemění (kontext rozhodnutí zůstává)
            val from = chosen.costType
            convertFrom = from
            val n = player.resources[from] ?: 0
            pendingDecision.value = DecisionState(ls.decisionConvertTitle,
                ls.decisionConvertTo.format(n, resLabel(from)), convertToCards(from, n))
            return
        }

        when (effect) {
            is CardEffect.DecisionDispelAura -> dispelChosenAura(chosen.id, player, ai)?.let { noteLastPlay(true, ls.logNoteDispel.format(it)) }
            is CardEffect.DecisionStealAura -> stealChosenAura(chosen.id, player, ai)?.let { noteLastPlay(true, ls.logNoteSteal.format(it)) }
            is CardEffect.DecisionChooseEffect -> chosen.id.removePrefix("__eff_").toIntOrNull()?.let { effect.options.getOrNull(it) }?.let { effs ->
                val text = effectOptionText(effs, ls) { it.count(ai) }
                applyEffects(effs, player, ai, allCards)
                log.appendLog("${allCards.firstOrNull { effect in it.effects }?.displayName.orEmpty()}: $text")
            }
            is CardEffect.DecisionCastAura -> {
                applyEffects(chosen.effects, player, ai, allCards)
                log.appendLog((if (effect.curse) ls.logCastCurse else ls.logCastAura).format(chosen.displayName))
            }
            is CardEffect.DecisionDiscardCopies -> {
                shuffleCopiesIntoDeck(player, chosen, effect.copies)
                log.appendLog(ls.logChronicle.format(effect.copies, chosen.displayName))
            }
            is CardEffect.DecisionConvertResource -> {
                val from = convertFrom ?: chosen.costType
                val n = player.resources[from] ?: 0
                convertResource(player, from, chosen.costType)
                convertFrom = null
                log.appendLog(ls.logConvert.format(n, resLabel(from), resLabel(chosen.costType)))
            }
            is CardEffect.DecisionBurnOpponent -> {
                ai.deck.remove(chosen)
                ai.discardPile.add(chosen)
                log.appendLog(ls.logBurnedFromOppDeck.format(chosen.displayName))
                // Ukaž spálenou kartu v prostředním slotu a zapiš ji do logu jako
                // KARTU (s artem), ne jen textovou hlášku – hráč jinak neví, co
                // vlastně zničil. Do fronty ghostů v AI stripu ale NEpatří: karta
                // šla z balíčku, ruka se nezmenšila, položka by se nespotřebovala
                // a rozjela by kurzor pro všechny další ztráty.
                cardHistory.appendHistory(chosen, CardAction.BURNED, isMine = false)
                addCardLog("Hráč", chosen, CardAction.BURNED, isMe = false)
                deckBurnLog.value = deckBurnLog.value + CardHistoryEntry(chosen, CardAction.BURNED, isMine = false)
                revealOpponentLosses(listOf(chosen to CardAction.BURNED))
            }
            is CardEffect.DecisionChooseType -> {
                val newCard = chosen.copy(
                    id           = "${chosen.id}_${java.util.UUID.randomUUID()}",
                    isGenerated  = true,
                    costModifier = -effect.costReduction   // záporná = sleva; 0 = beze změny
                )
                player.takeCard(newCard, old.playerMaxHand)
                val discountMsg = if (effect.costReduction > 0) " (−${effect.costReduction} ${resLabel(chosen.costType)})" else ""
                log.appendLog(ls.logChose.format(chosen.displayName) + discountMsg)
            }
            is CardEffect.DecisionFromDiscard -> {
                player.discardPile.remove(chosen)
                val retrieved = chosen.copy(isGenerated = true)
                player.takeCard(retrieved, old.playerMaxHand)
                log.appendLog(ls.logTookFromDiscard.format(chosen.displayName))
            }
            is CardEffect.DecisionFromDeck -> {
                // Kopie – originál zůstane v balíčku, do ruky jde kopie s novým ID
                val copy = chosen.copy(id = "${chosen.id}_${java.util.UUID.randomUUID()}", isGenerated = true)
                player.takeCard(copy, old.playerMaxHand)
                log.appendLog(ls.logCopiedFromDeck.format(chosen.displayName))
            }
            is CardEffect.DecisionDrawFromDeck -> {
                // Pravý draw – karta se odstraní z balíčku a přijde do ruky (podle id: nabídka může mít slevu)
                player.deck.removeAll { it.id == chosen.id }
                player.takeCard(chosen, old.playerMaxHand)
                log.appendLog(ls.logDrewFromDeck.format(chosen.displayName))
            }
            is CardEffect.DecisionMine -> {
                val newCard = chosen.copy(
                    id          = "${chosen.id}_${java.util.UUID.randomUUID()}",
                    isGenerated = true
                )
                player.takeCard(newCard, old.playerMaxHand)
                log.appendLog(ls.logChoseMine.format(chosen.displayName))
            }
            is CardEffect.SmartJoker -> {
                val newCard = chosen.copy(
                    id          = "${chosen.id}_${java.util.UUID.randomUUID()}",
                    isGenerated = true
                )
                player.takeCard(newCard, old.playerMaxHand)
                log.appendLog(ls.logJoker.format(chosen.displayName))
            }
            is CardEffect.PeekAndStealHand -> {
                ai.hand.remove(chosen)
                val stolen = chosen.copy(id = "${chosen.id}_stolen_${java.util.UUID.randomUUID()}", isGenerated = true)
                player.takeCard(stolen, old.playerMaxHand)
                log.appendLog(ls.logStoleFromHand.format(chosen.displayName))
                cardHistory.appendHistory(chosen, CardAction.STOLEN, isMine = false)
                addCardLog("Hráč", chosen, CardAction.STOLEN, isMe = false)
            }
            is CardEffect.DecisionChooseResource -> {
                // Vybraná karta je resource placeholder — obsahuje AddResource efekt
                val addRes = chosen.effects.filterIsInstance<CardEffect.AddResource>().firstOrNull()
                if (addRes != null) {
                    player.resources[addRes.type] = ((player.resources[addRes.type] ?: 0) + addRes.amount).coerceAtMost(MAX_RESOURCE)
                    log.appendLog(ls.logChoseResource.format(addRes.amount, resLabel(addRes.type)))
                }
                chosen.effects.filterIsInstance<CardEffect.DrainResource>().firstOrNull()?.let {
                    drainResource(ai, it.type, it.amount)
                    log.appendLog(ls.logChoseDrain.format(it.amount, resLabel(it.type)))
                }
            }
            else -> {}
        }

        // Aktualizuj Klon/Zrcadlo karty v ruce po přidání nové karty přes Decision
        // (updateCloneCards se volá při playCard, ale Klon může přijít do ruky až teď)
        // Transformuj Shapeshifter, pokud byl přidán do ruky přes Decision efekt
        transformShapeShifters(player.hand, allCards, onlyNew = true)
        updateCloneCards(player.hand, player.lastPlayedCard, allCards)
        updateMirrorCards(player.hand, ai.lastPlayedCard, allCards)

        // Vyčisti stav
        val pendingDrawCount     = decisionPendingDraws
        pendingDecision.value    = null
        decisionPlayer           = null
        decisionAi               = null
        decisionOld              = null
        decisionEffect           = null
        decisionIsCombo          = false
        decisionPendingDraws     = 0

        val s1 = old.copy(playerState = player, aiState = ai)
        addReplayFrame(s1, chosen, isPlayer = true, action = CardAction.PLAYED)
        s1.checkWinCondition()?.let { result ->
            isPlayerComboTurn.value = false
            scheduleGameEnd(result, s1); return
        }

        if (pendingDrawCount > 0) {
            // DrawPerCardPlayed / DrawCard efekty, které vznikly při zahraní Decision karty —
            // provedeme je teď, po výběru hráče (stejná logika jako v playCard).
            drawingInTurn.value = isComboCard
            gameScope.launch(crashHandler) {
                gameState.value = s1.copy(activePlayer = ActivePlayer.AI)
                repeat(pendingDrawCount) {
                    // Odstup mezi líznutími; zvuk hraje animace příletu karty (HandPanel)
                    delay(500L)
                    val drawResult = player.drawCards(1, old.playerMaxHand)
                    transformShapeShifters(player.hand, allCards, onlyNew = true)
                    drawResult.burned.forEach { b ->
                        cardHistory.appendHistory(b, CardAction.BURNED, isMine = true)
                        addCardLog("Hráč", b, CardAction.BURNED, isMe = true, overdraw = true)
                        recordCard(b, CardAction.BURNED, isPlayer = true)
                    }
                    if (drawResult.traps.isNotEmpty()) revealTraps(drawResult.traps.map { it to true }, player, ai, old)
                    else gameState.value = old.copy(
                        playerState  = player.deepCopy(),
                        aiState      = ai,
                        activePlayer = ActivePlayer.AI
                    )
                }
                // Pauza: Compose musí stihnout rekomponovat s deepCopy stavem (líznutá karta
                // je vidět) DŘÍVE, než finishTurn přepíše gameState mutable player referencí.
                // Bez delay Compose batchuje obě změny a líznutá karta se zobrazí až při
                // prvním deepCopy v finishTurn – tj. při lízání karty na začátku kola.
                delay(350L)
                drawingInTurn.value = false
                if (endIfDecided(old, player, ai)) return@launch
                if (isComboCard) {
                    isPlayerComboTurn.value = true
                    gameState.value = old.copy(
                        playerState  = player.deepCopy(),
                        aiState      = ai,
                        activePlayer = ActivePlayer.PLAYER
                    )
                } else {
                    isPlayerComboTurn.value = false
                    finishTurn(old, player, ai)
                }
            }
            return
        }

        if (isComboCard) {
            isPlayerComboTurn.value = true
            // PlayerState je mutable class s referenční rovností. Pokud bychom použili
            // stejnou referenci player, gameState.value = s1 by Compose vyhodnotil jako
            // beze změny (s1 == stávající gameState.value) a ruka by se nepřekreslila.
            // deepCopy() vytvoří nový objekt → Compose detekuje změnu a ruka se aktualizuje.
            gameState.value = s1.copy(playerState = player.deepCopy())
        } else {
            isPlayerComboTurn.value = false
            finishTurn(old, player, ai)
        }
    }


    /** Hráč si vybral zdroj v overlay DecisionChooseResource — aplikuje efekt a pokračuje. */
    fun resolveResourceDecision(type: ResourceType, amount: Int) {
        val player      = decisionPlayer  ?: return
        val ai          = decisionAi      ?: return
        val old         = decisionOld     ?: return
        val isComboCard = decisionIsCombo


        player.resources[type] = ((player.resources[type] ?: 0) + amount).coerceAtMost(MAX_RESOURCE)
        log.appendLog(ls.logChoseResource.format(amount, resLabel(type)))

        val pendingDrawCount  = decisionPendingDraws
        pendingDecision.value = null
        decisionPlayer        = null
        decisionAi            = null
        decisionOld           = null
        decisionEffect        = null
        decisionIsCombo       = false
        decisionPendingDraws  = 0

        val s1 = old.copy(playerState = player, aiState = ai)
        s1.checkWinCondition()?.let { result ->
            isPlayerComboTurn.value = false
            scheduleGameEnd(result, s1); return
        }

        if (pendingDrawCount > 0) {
            drawingInTurn.value = isComboCard
            gameScope.launch(crashHandler) {
                gameState.value = s1.copy(activePlayer = ActivePlayer.AI)
                repeat(pendingDrawCount) {
                    // Odstup mezi líznutími; zvuk hraje animace příletu karty (HandPanel)
                    delay(500L)
                    val drawResR = player.drawCards(1, old.playerMaxHand)
                    transformShapeShifters(player.hand, allCards, onlyNew = true)
                    drawResR.burned.forEach { b ->
                        cardHistory.appendHistory(b, CardAction.BURNED, isMine = true)
                        addCardLog("Hráč", b, CardAction.BURNED, isMe = true, overdraw = true)
                        recordCard(b, CardAction.BURNED, isPlayer = true)
                    }
                    if (drawResR.traps.isNotEmpty()) revealTraps(drawResR.traps.map { it to true }, player, ai, old)
                    else gameState.value = old.copy(playerState = player.deepCopy(), aiState = ai, activePlayer = ActivePlayer.AI)
                }
                delay(350L)
                drawingInTurn.value = false
                if (endIfDecided(old, player, ai)) return@launch
                if (isComboCard) {
                    isPlayerComboTurn.value = true
                    gameState.value = old.copy(playerState = player.deepCopy(), aiState = ai, activePlayer = ActivePlayer.PLAYER)
                } else {
                    isPlayerComboTurn.value = false
                    finishTurn(old, player, ai)
                }
            }
            return
        }

        if (isComboCard) {
            isPlayerComboTurn.value = true
            gameState.value = s1.copy(playerState = player.deepCopy())
        } else {
            isPlayerComboTurn.value = false
            finishTurn(old, player, ai)
        }
    }

    /**
     * Pokud AI začíná jako první hráč, spustí její tah automaticky po mulliganu.
     * Počáteční hráč (AI) nelíže první kartu – pravidlo stejné jako u hráče.
     * Hráč (druhý hráč) taktéž nelíže bonusovou kartu – oba začínají se 5 z mulliganu.
     *
     * [startDelayMs] > 0 odloží tah AI (hráč je mezitím zablokovaný, activePlayer = AI)
     * – používá se po mulligan výměně, aby se lízání prvního kola nepralo s animací
     * dolízávání. Větev "hráč první" běží vždy synchronně (hráč hraje hned, potřebuje zdroje).
     */
    private fun maybeStartAiFirstTurn(startDelayMs: Long = 0L) {
        val old = gameState.value
        if (old.activePlayer != ActivePlayer.AI) {
            // Hráč začíná jako první → vygeneruj mu zdroje pro první tah
            val player = old.playerState.deepCopy()
            player.generateResources()
            // Quick draw: extra karta na prvním tahu
            if (!quickDrawUsed) {
                val actives = PlayerProfileManager.profile
                    ?.activeAbilities?.mapNotNull { PassiveAbility.fromId(it) } ?: emptyList()
                if (!tutorialActive.value && PassiveAbility.QUICK_DRAW in actives && player.deck.isNotEmpty()) {
                    quickDrawUsed = true
                    val qdr1 = player.drawCards(1, old.playerMaxHand)
                    qdr1.burned.forEach { b ->
                        cardHistory.appendHistory(b, CardAction.BURNED, isMine = true)
                        addCardLog("Hráč", b, CardAction.BURNED, isMe = true, overdraw = true)
                        recordCard(b, CardAction.BURNED, isPlayer = true)
                    }
                }
            }
            gameState.value = old.copy(playerState = player)
            log.appendLog(ls.logPlayerFirst)
            snapshotRogueBattle("PLAYER_IDLE")   // první hráčův tah po mulliganu
            return
        }

        log.appendLog(ls.logAiFirst)

        // AI je počáteční hráč → nesmí lízat první kartu (aiDrawsAtStart = false)
        // Hráč jako druhý hráč si lízne 1 kartu před svým prvním tahem (playerDrawsAtEnd = true)
        if (startDelayMs > 0) {
            gameScope.launch(crashHandler) {
                delay(startDelayMs)
                // Hráč mohl mezitím hru restartovat / opustit → stará reference by
                // přepsala nový stav (stejná třída bugů jako stale Decision overlay)
                if (gameState.value !== old || isMulligan.value) return@launch
                finishTurn(old, old.playerState.deepCopy(), old.aiState.deepCopy(),
                           aiDrawsAtStart = false, playerDrawsAtEnd = true)
            }
        } else {
            finishTurn(old, old.playerState.deepCopy(), old.aiState.deepCopy(),
                       aiDrawsAtStart = false, playerDrawsAtEnd = true)
        }
    }

    // ── Vyvážený náhodný balíček 30 karet (9/9/9/3, respektuje rarity) ─────────
    private fun balancedDeck(): List<Card> =
        buildBalancedDeck(allCards)
            .flatMap { (id, count) ->
                val card = allCards.find { it.id == id } ?: return@flatMap emptyList()
                List(count) { card }
            }

    private fun superRandomDeck(): List<Card> =
        buildSuperRandomDeck(allCards)
            .flatMap { (id, count) ->
                val card = allCards.find { it.id == id } ?: return@flatMap emptyList()
                List(count) { card }
            }

    /** Náhodně vybraný předdefinovaný balíček (stejné presety jako v DeckBuilderu). */
    private fun presetDeck(): List<Card> =
        presetTemplates.random().second
            .flatMap { (id, count) ->
                val card = allCards.find { it.id == id } ?: return@flatMap emptyList()
                List(count) { card }
            }

    private fun createInitialState(randomDeck: Boolean = false, superRandom: Boolean = false): GameState {
        val activeDeck  = decks[activeDeckIndex.value]
        // Super náhodný mód: oba hráči sdílí stejný balíček (jen jinak zamíchaný)
        val sharedSuperDeck: List<Card>? = if (superRandom) superRandomDeck() else null

        val playerCards = when {
            superRandom  -> sharedSuperDeck!!
            randomDeck   -> balancedDeck()
            else         -> {
                // Nedokončený balíček se doplní na 30 stejně jako tlačítkem „Doplnit" v Tvorbě
                // balíčku (completeDeck: drží poměr surovin, jen vlastněné karty). Uložený
                // balíček se tím nemění – doplnění platí jen pro tuto hru.
                if (activeDeck.isValid) activeDeck.toCardList(allCards)
                else activeDeck.copy(
                    cardCounts = completeDeck(activeDeck.cardCounts, allCards) { CardCollectionManager.usableCopies(it) }
                ).toCardList(allCards)
            }
        }.withUniqueIds()   // ještě NEZAMÍCHÁNO – shuffle se provede uvnitř also{} níže

        // ── Pasivní schopnosti hráče ──────────────────────────────────────────
        val actives = PlayerProfileManager.profile
            ?.activeAbilities
            ?.mapNotNull { PassiveAbility.fromId(it) }
            ?: emptyList()

        // Constructed (vlastní balíček): start hradu 50 a cíl 100 – k výhře je to 50
        // bořením i stavbou a hra po slabším dobírání neskončí za 2 kola.
        // Náhodné módy zůstávají na 30 / 70 (kvótované balíčky, ověřená balance).
        val constructed      = !randomDeck && !superRandom
        val baseCastle       = if (constructed) CONSTRUCTED_START_CASTLE else 30
        val baseWinTarget    = if (constructed) CONSTRUCTED_WIN_TARGET else 70
        val baseMaxWall      = if (constructed) CONSTRUCTED_MAX_WALL else MAX_WALL
        val startCastle      = baseCastle + if (PassiveAbility.EXTRA_CASTLE in actives) 5 else 0
        val startWall        = 15 + if (PassiveAbility.EXTRA_WALL       in actives) 5 else 0
        val extraMagic       =       if (PassiveAbility.EXTRA_MAGIC      in actives) 1 else 0
        val extraAttack      =       if (PassiveAbility.EXTRA_ATTACK     in actives) 1 else 0
        val extraStones      =       if (PassiveAbility.EXTRA_STONES     in actives) 1 else 0
        val extraChaos       =       if (PassiveAbility.EXTRA_CHAOS      in actives) 1 else 0
        val playerWinTarget  = baseWinTarget + if (PassiveAbility.EXTRA_CASTLE in actives) 5 else 0
        val playerMaxHand    =   7 + if (PassiveAbility.EXTRA_HAND_CARD  in actives) 1 else 0

        // ── Pasivní schopnosti AI (2 náhodné, mimo IRON_BASTION který je jen pro hráče) ──
        val aiPassives = PassiveAbility.entries
            .filter { it != PassiveAbility.IRON_BASTION }
            .shuffled()
            .take(2)
        aiPassiveAbilities.value = aiPassives

        val aiStartCastle    = baseCastle + if (PassiveAbility.EXTRA_CASTLE in aiPassives) 5 else 0
        val aiStartWall      = 15 + if (PassiveAbility.EXTRA_WALL       in aiPassives) 5 else 0
        val aiExtraMagic     =       if (PassiveAbility.EXTRA_MAGIC      in aiPassives) 1 else 0
        val aiExtraAttack    =       if (PassiveAbility.EXTRA_ATTACK     in aiPassives) 1 else 0
        val aiExtraStones    =       if (PassiveAbility.EXTRA_STONES     in aiPassives) 1 else 0
        val aiExtraChaos     =       if (PassiveAbility.EXTRA_CHAOS      in aiPassives) 1 else 0
        val aiMaxHand        =   7 + if (PassiveAbility.EXTRA_HAND_CARD  in aiPassives) 1 else 0
        // aiWinTarget: EXTRA_CASTLE AI zvýší její cíl o 5 (stejný tradeoff jako u hráče),
        //              IRON_BASTION hráče přidá dalších +5 na cíl AI.
        val aiWinTarget      = (baseWinTarget + if (PassiveAbility.EXTRA_CASTLE in aiPassives) 5 else 0) +
                                    (if (PassiveAbility.IRON_BASTION  in actives)    5 else 0)

        // Posila balíčku z hráčových pasivních schopností
        val playerBoostCards = buildList {
            fun pick(f: (Card) -> Boolean, n: Int) = allCards.filter { f(it) && !it.isPlaceholder }.shuffled().take(n)
            if (PassiveAbility.BOOST_ATTACK in actives) addAll(pick({ it.type == "Útok"   }, 2))
            if (PassiveAbility.BOOST_BUILD  in actives) addAll(pick({ it.type == "Stavba" }, 2))
            if (PassiveAbility.BOOST_MAGIC  in actives) addAll(pick({ it.type == "Magie"  }, 2))
            if (PassiveAbility.BOOST_CHAOS  in actives) addAll(pick({ it.type == "Chaos"  }, 2))
            if (PassiveAbility.BOOST_RANDOM in actives) addAll(pick({ it.type != "Důl"    }, 3))
        }.map { it.copy(isGenerated = true) }.withUniqueIds()

        val playerState = PlayerState(
            castleHP  = startCastle,
            wallHP    = startWall,
            maxWall   = baseMaxWall
        ).also {
            if (extraMagic  > 0) it.resources[ResourceType.MAGIC]  = extraMagic
            if (extraAttack > 0) it.resources[ResourceType.ATTACK] = extraAttack
            if (extraStones > 0) it.resources[ResourceType.STONES] = extraStones
            if (extraChaos  > 0) it.resources[ResourceType.CHAOS]  = extraChaos
            it.fatigueOn = true
            it.deck.addAll(playerCards + playerBoostCards)
            it.deck.shuffle()   // 1. míchání – provede se na MutableList přímo
            it.drawCards(4)
        }

        val aiState = PlayerState(
            castleHP = aiStartCastle,
            wallHP   = aiStartWall,
            maxWall  = baseMaxWall
        ).also {
            if (aiExtraMagic  > 0) it.resources[ResourceType.MAGIC]  = aiExtraMagic
            if (aiExtraAttack > 0) it.resources[ResourceType.ATTACK] = aiExtraAttack
            if (aiExtraStones > 0) it.resources[ResourceType.STONES] = aiExtraStones
            if (aiExtraChaos  > 0) it.resources[ResourceType.CHAOS]  = aiExtraChaos
            it.fatigueOn = true
            val aiBaseCards = when {
                superRandom  -> sharedSuperDeck!!.withUniqueIds()
                // Constructed: soupeř má vždy šablonu, i když hráčův balíček není hotový
                // (dřív dostal při nedokončeném balíčku náhodný vyvážený balíček).
                !randomDeck  -> presetDeck().withUniqueIds()
                else         -> balancedDeck().withUniqueIds()
            }
            // Posila balíčku z AI pasivních schopností
            val aiBoostCards = buildList {
                fun pick(f: (Card) -> Boolean, n: Int) = allCards.filter { f(it) && !it.isPlaceholder }.shuffled().take(n)
                if (PassiveAbility.BOOST_ATTACK in aiPassives) addAll(pick({ it.type == "Útok"  }, 2))
                if (PassiveAbility.BOOST_BUILD  in aiPassives) addAll(pick({ it.type == "Stavba" }, 2))
                if (PassiveAbility.BOOST_MAGIC  in aiPassives) addAll(pick({ it.type == "Magie" }, 2))
                if (PassiveAbility.BOOST_CHAOS  in aiPassives) addAll(pick({ it.type == "Chaos" }, 2))
                if (PassiveAbility.BOOST_RANDOM in aiPassives) addAll(pick({ it.type != "Důl"   }, 3))
            }.map { it.copy(isGenerated = true) }.withUniqueIds()
            it.deck.addAll(aiBaseCards + aiBoostCards)
            it.deck.shuffle()   // 2. míchání – oddělené volání, zaručeně jiný stav Random
            // QUICK_DRAW: AI lízne 1 kartu navíc na začátku první tahu
            val initDraw = 4 + if (PassiveAbility.QUICK_DRAW in aiPassives) 1 else 0
            it.drawCards(initDraw, aiMaxHand)
        }

        val firstPlayer = if (Random.nextBoolean()) ActivePlayer.PLAYER else ActivePlayer.AI
        // Pokud AI začíná jako první, finishTurn přičte +1 před hráčovým prvním tahem.
        // Začneme na 0, aby se hráčovo první kolo správně zobrazilo jako T1.
        val startTurn = if (firstPlayer == ActivePlayer.AI) 0 else 1
        return GameState(
            playerState     = playerState,
            aiState         = aiState,
            activePlayer    = firstPlayer,
            currentTurn     = startTurn,
            playerWinTarget = playerWinTarget,
            aiWinTarget     = aiWinTarget,
            playerMaxHand   = playerMaxHand,
            aiMaxHand       = aiMaxHand
        )
    }

    /** Hráč dolízává po combo kartě: tah mu pokračuje, takže další karty si může připravit do [playQueue]. */
    val drawingInTurn = mutableStateOf(false)
    /** Karty čekající na dolíznutí, v pořadí zahrání. V pravidlech jsou pořád v ruce. */
    val playQueue = mutableStateOf<List<Card>>(emptyList())
    private var queueJob: Job? = null
    /** Hráč ukončil tah, ještě když dolízával nebo čekaly připravené karty: tah skončí hned po nich. */
    val endQueued = mutableStateOf(false)
    private var endJob: Job? = null
    /** true = konec tahu si počká (animace lízání / připravené karty), volající má skončit. */
    private fun queueEnd(end: () -> Unit): Boolean {
        if (endQueued.value) return true
        if (!drawingInTurn.value && playQueue.value.isEmpty()) return false
        if (tutorialExpect != null || gameOver.value != null || gameEndPending.value) return true
        endQueued.value = true
        endJob = gameScope.launch(crashHandler) {
            try {
                while (drawingInTurn.value || playQueue.value.isNotEmpty() || decisionOpen) delay(40L)
            } finally { endQueued.value = false }
            // Poslední připravená karta mohla tah ukončit sama
            if (gameOver.value == null && !gameEndPending.value && gameState.value.activePlayer == ActivePlayer.PLAYER) end()
        }
        return true
    }

    /** Zahrání z ruky: během dolízávání (nebo za čekající kartu) se karta zařadí, jinak se zahraje hned. */
    fun playFromHand(card: Card) {
        if (endQueued.value) return
        val queued = playQueue.value
        if (!drawingInTurn.value && queued.isEmpty()) { playCard(card); return }
        if (tutorialExpect != null || gameOver.value != null || gameEndPending.value) return
        if (!PlayQueue.accepts(card, gameState.value.playerState.resources, queued)) return
        playQueue.value = queued + card
        if (queueJob?.isActive != true) queueJob = gameScope.launch(crashHandler) { runQueue() }
    }

    private suspend fun runQueue() {
        while (playQueue.value.isNotEmpty()) {
            val busy = drawingInTurn.value || decisionOpen
            if (gameOver.value != null || gameEndPending.value ||
                (!busy && gameState.value.activePlayer != ActivePlayer.PLAYER)) { playQueue.value = emptyList(); return }
            if (busy) { delay(40L); continue }
            val next = playQueue.value.first()
            // Karta se bere z ruky znovu: mezitím mohla zlevnit (Archmág) nebo o ni hráč přišel.
            // Když na ni nezbylo, playCard ji odmítne a zůstane v ruce.
            val inHand = gameState.value.playerState.hand.firstOrNull { it.id == next.id }
            if (inHand != null) playCard(inHand)
            playQueue.value = playQueue.value.drop(1)
            delay(420L)   // let karty do slotu, ať se dvě po sobě nepřekryjí
        }
    }

    private fun clearQueue() {
        queueJob?.cancel(); queueJob = null
        endJob?.cancel(); endJob = null; endQueued.value = false
        playQueue.value = emptyList()
        drawingInTurn.value = false
    }

    fun playCard(card: Card) {
        val old = gameState.value
        if (old.activePlayer != ActivePlayer.PLAYER) return
        if (awaitingDecisionOverlay) return
        val player = old.playerState.deepCopy()
        val ai     = old.aiState.deepCopy()

        // Affordability check (X-kost karty jsou vždy zahratelné)
        if (!card.isXCost && (player.resources[card.costType] ?: 0) < card.effectiveCost) {
            log.appendLog(ls.logNotEnough.format(resLabel(card.costType), card.displayName))
            return
        }

        // Tutoriál: zahrát jde jen karta, kterou skript právě čeká
        if (tutorialBlocks(TutExpect.Play(card.baseId))) return
        tutorialDid(TutExpect.Play(card.baseId))

        // 1. Zaplatit a přesunout kartu z ruky PŘED aplikací efektů
        // (aby karta "lízni kartu" nejdřív zmizela z ruky, pak se líže nová)
        // Snapshot zdrojů PŘED zaplacením – ConditionalEffect (ResourceAbove) se
        // vyhodnocuje proti tomuto stavu, aby karta mohla splnit vlastní podmínku.
        player.preCostResources = player.resources.toMap()
        val xValue: Int
        if (card.isXCost) {
            xValue = player.resources[card.costType] ?: 0
            player.resources[card.costType] = 0
        } else {
            xValue = 0
            player.resources[card.costType] = (player.resources[card.costType] ?: 0) - card.effectiveCost
        }
        player.hand.remove(card)
        player.discardPile.add(card)
        val shownCard = card.withPlayedValue(player, xValue)
        val snapshot  = PlaySnapshot(player, ai)
        recordCard(shownCard, CardAction.PLAYED, isPlayer = true)
        // nextCardIsCombo se vynuluje až níž – tady ještě říká, jestli karta jde jako combo
        addCardLog("Hráč", shownCard, CardAction.PLAYED, isMe = true,
            paidCost = if (card.isXCost) xValue else card.effectiveCost,
            asCombo  = (card.isCombo || player.nextCardIsCombo) && !player.webbedTurn,
            note     = necroNote(card, player) ?: cleanseNote(card, player))
        playSoundForCard(card)

        // 2. Efekty (vč. podmínek) se vyhodnotí AŽ PO odebrání karty z ruky
        // Nastav typ právě hrané karty – podmínka LastPlayedType to přečte uvnitř applyEffects
        player.lastPlayedType  = card.type
        // lastPlayedCard se nastavuje AŽ PO applyEffects (níže), aby Klon nečetl sám sebe
        // Před aplikací: zaznamenej nesplněné podmínky pro hráče
        card.effects.filterIsInstance<CardEffect.ConditionalEffect>().forEach { ce ->
            if (!checkCondition(ce.condition, player, ai)) {
                log.appendLog(ls.logConditionNotMet.format(card.displayName))
            }
        }
        // Denní úkoly: zahraná karta (výsledek karty se počítá až po efektech)
        QuestManager.onCardPlayed(card.type, combo = (card.isCombo || player.nextCardIsCombo) && !player.webbedTurn)
        val castleBefore = player.castleHP
        val wallBefore   = player.wallHP

        // DrawCard efekty se zpracují samostatně (postupný líz s animací a zvukem)
        var pendingDrawCount = 0
        var lateHandCost = 0   // zlevnění ruky až po dolíznutí (Archmág)
        fun applyLateHandCost() {
            if (lateHandCost == 0) return
            player.hand.indices.forEach { i -> player.hand[i] = player.hand[i].let { it.copy(costModifier = it.costModifier + lateHandCost) } }
            lateHandCost = 0
        }
        // NextCardIsCombo: flag nastaven předchozí kartou → tato karta se chová jako combo (neukončí tah).
        val boostedCombo = player.nextCardIsCombo
        if (boostedCombo) player.nextCardIsCombo = false
        player.brokeThrough = false
        // CloneNextPlayed: flag nastaven předchozí kartou → naklonuj tuto kartu do balíčku.
        // Klony se přidají hned (hráč vidí nárůst balíčku), UUID zaručuje unikátní ID každé kopie.
        val cloneCount = player.cloneNextPlayed.takeUnless { card.isReplication }
        if (cloneCount != null && cloneCount > 0) {
            repeat(cloneCount) {
                player.deck.add(card.copy(id = "${card.id}_clone_${java.util.UUID.randomUUID()}", isGenerated = true))
            }
            player.deck.shuffle()
            player.cloneNextPlayed = null
            log.appendLog(ls.logReplication.format(cloneCount, card.displayName))
        }
        // DrawPerCardPlayed: efekty nastavené předchozími kartami → líz 1 za každý odpovídající filtr
        pendingDrawCount += player.drawCardOnPlay.count { it.isEmpty() || it == card.type }
        // GainResourcePerCardPlayed: přidej zdroje nastavené předchozí kartou (s filtrem typu)
        for (grp in player.perCardGains()) {   // + aury Válečné bubny / zápal / Magický proud
            if (grp.cardType == null || grp.cardType == card.type) {
                player.resources[grp.type] = ((player.resources[grp.type] ?: 0) + grp.amount).coerceAtMost(MAX_RESOURCE)
            }
        }
        // GainCastlePerCardPlayed: přidej HP hradu nastavené předchozí kartou (s filtrem typu)
        for (gcpp in player.gainCastlePerCardPlayed) {
            if (gcpp.cardType == null || gcpp.cardType == card.type) {
                player.castleHP = (player.castleHP + gcpp.amount).coerceAtMost(MAX_CASTLE)
            }
        }
        val aiCastleHpBefore = ai.castleHP
        // Ztráty soupeře se sbírají a vyhodnocují až PO applyEffects: zobrazení
        // musí být sekvenční (víc karet naráz) a ghost ve stripu se smí pustit
        // jen u skutečné ztráty z ruky, což se pozná až podle overdrawIds.
        val oppLosses   = mutableListOf<Pair<Card, CardAction>>()
        val overdrawIds = mutableSetOf<String>()
        val traps       = mutableListOf<Pair<Card, Boolean>>()
        applyEffects(card.playEffects(player), player, ai, allCards, xValue = xValue,
            onOpponentCardLost = { lostCard, action ->
                cardHistory.appendHistory(lostCard, action, isMine = false)
                oppLosses.add(lostCard to action)   // do logu až po applyEffects – viz níž
            },
            onDrawCard = { _, count -> pendingDrawCount += count },
            maxHandSize = old.playerMaxHand,
            onSelfCardLost = { lostCard, action ->
                // Hráčovy vlastní zahozené karty (např. Velký zmatek)
                cardHistory.appendHistory(lostCard, action, isMine = true)
                addCardLog("Hráč", lostCard, action, isMe = true)
            },
            opponentMaxHandSize = old.aiMaxHand,
            // Hráčova karta se ve slotu zobrazila UŽ PŘED applyEffects
            // (recordCard výše), takže přelíznutí ho může rovnou přebít.
            onOverdrawBurn = { burned, isSelf ->
                if (isSelf) showOverdrawBurn(burned, isPlayer = true)
                else        overdrawIds.add(burned.id)   // zobrazí revealOpponentLosses
            },
            onTrap = { trap, isSelf -> traps.add(trap to isSelf) },
            onHandCostAfterDraw = { lateHandCost += it })
        // Průlom: zásah hradu dělá z karty combo
        playNotes(ls, snapshot.casts(card, ai), snapshot.gate(player), snapshot.auras(card, player), snapshot.got(card, player))
            ?.let { noteLastPlay(true, it) }
        val nextComboBoost = boostedCombo || player.brokeThrough
        player.brokeThrough = false
        // Log: kartu, kterou soupeř PŘELÍZL (plná ruka při Studni vědomostí apod.), si spálil
        // on sám – i když se to stalo v mém tahu. Skutečné spálení/krádež je moje akce.
        // (Přelíznutí se pozná až teď: onOverdrawBurn chodí až po onOpponentCardLost.)
        oppLosses.forEach { (lostCard, action) ->
            addCardLog(if (lostCard.id in overdrawIds) "AI" else "Hráč", lostCard, action, isMe = false, overdraw = lostCard.id in overdrawIds)
        }
        // Ghost v AI stripu jen u SKUTEČNÉ ztráty z ruky. Přelíznutí jde z balíčku
        // rovnou do odhazovacího, ruka se nezmenší → položka ve frontě by se nikdy
        // nespotřebovala a rozjela by kurzor pro všechny další ztráty.
        oppLosses.forEach { (lostCard, action) ->
            if (lostCard.id !in overdrawIds) recordAiHandLoss(lostCard, action)
        }
        revealOpponentLosses(oppLosses)
        // Denní úkoly: poškození hradu a stavění
        QuestManager.onCardResult(
            damage = aiCastleHpBefore - ai.castleHP,
            built  = (player.castleHP - castleBefore).coerceAtLeast(0) + (player.wallHP - wallBefore).coerceAtLeast(0)
        )
        // Snapshot už není potřeba – vyčistit, aby neovlivnil další vyhodnocení
        player.preCostResources = null

        // ── Rozhodnutí: pauza tahu pro výběr hráče ──────────────────────────
        // Momentum: aktualizuj počítadlo za útočné karty (PŘED decision pausou, ale PO applyEffects)
        if (card.costType == ResourceType.ATTACK) player.attackCardsThisTurn++
        // lastPlayedCard PO applyEffects – Klon nečte sám sebe; Mirror ji čte jen pro soupeře
        val prevPlayerLastPlayed = player.lastPlayedCard   // uložit před přepisem pro Klon+Decision
        player.lastPlayedCard = card
        // Mirror/Klon: aktualizuj lastPlayedCard na efektivně kopírovanou kartu,
        // aby příští Klon v ruce zkopíroval správnou kartu (např. Intuici), ne [Mirror]/[Clone] efekt.
        if (card.effects.any { it is CardEffect.Mirror } && ai.lastPlayedCard != null) {
            player.lastPlayedCard = ai.lastPlayedCard
        } else if (card.effects.any { it is CardEffect.Clone } && prevPlayerLastPlayed != null) {
            player.lastPlayedCard = prevPlayerLastPlayed
        }
        // Reset Mirror/Clone v discardPile → originální art, jinak by karta přes deck/Vzpomínku
        // ukazovala cizí art místo art_zrcadlo / art_klon
        resetMirrorCloneInPile(player.discardPile, card, allCards)
        updateCloneCards(player.hand, player.lastPlayedCard, allCards)

        fun isDecisionFx(fx: CardEffect) = fx.isDecision

        var decisionFx: CardEffect? = card.effects.firstOrNull { isDecisionFx(it) }

        // Mirror/Klon: pokud kopírovaná karta obsahuje Decision efekt, propaguj ho sem.
        // Bez toho by zůstal no-op a hráč by nikdy nedostal výběrový overlay.
        if (decisionFx == null) {
            if (card.effects.any { it is CardEffect.Mirror }) {
                decisionFx = ai.lastPlayedCard?.effects?.firstOrNull { isDecisionFx(it) }
            }
            if (decisionFx == null && card.effects.any { it is CardEffect.Clone }) {
                decisionFx = prevPlayerLastPlayed?.effects?.firstOrNull { isDecisionFx(it) }
            }
        }
        if (decisionFx != null) {
            val options = buildDecisionOptions(decisionFx, player, ai, excludeId = card.id)
            if (options.isNotEmpty() || decisionFx is CardEffect.DecisionChooseResource) {
                traps.forEach { (t, mine) -> reportTrap(t, if (mine) player else ai, mine) }
                decisionPlayer       = player
                decisionAi           = ai
                decisionOld          = old
                decisionIsCombo      = (card.isCombo || nextComboBoost) && !player.webbedTurn
                decisionEffect       = decisionFx
                convertFrom          = null   // volba z nedohraného výběru se nesmí použít znovu
                // Uložíme pending lízy (DrawPerCardPlayed, DrawCard efekty) –
                // provedeme je v resolveDecision po výběru karty hráčem.
                decisionPendingDraws = pendingDrawCount
                applyLateHandCost()
                val decisionState = buildDecisionState(decisionFx, options)
                gameState.value = old.copy(playerState = player, aiState = ai)
                // Overlay zobrazíme až po dokončení animace letu karty (300ms).
                // Synchronní nastavení by způsobilo, že Compose musí recomposit
                // celý herní screen + vyrenderovat DecisionOverlay se 4+ kartami
                // ve stejném framu → animace sekala, lag ~1 s.
                awaitingDecisionOverlay = true
                gameScope.launch(crashHandler) {
                    try {
                        delay(330L)
                        pendingDecision.value = decisionState
                    } finally {
                        awaitingDecisionOverlay = false
                    }
                }
                // Timer jen pro online (offline = bez limitu)
                return
            }
        }

        val s1 = old.copy(playerState = player, aiState = ai)
        addReplayFrame(s1, card, isPlayer = true, action = CardAction.PLAYED)
        if (traps.isEmpty()) s1.checkWinCondition()?.let { result ->
            isPlayerComboTurn.value = false
            scheduleGameEnd(result, s1); return
        }

        if (pendingDrawCount > 0 || traps.isNotEmpty()) {
            // Postupný líz: každá karta dolízne zvlášť se zvukem + animací
            val isComboCard = (card.isCombo || nextComboBoost) && !player.webbedTurn
            // Předchozí karta ještě čeká na animaci / hraje → líz až za frontou animací (i této karty)
            val fxQueued = BattleFxClock.pending > 0
            drawingInTurn.value = isComboCard && traps.isEmpty()
            // Archmág: animace zlevnění čeká na líznuté karty, líznutí proto nesmí čekat na její konec
            val handDraw = if (lateHandCost != 0) HandDraw() else null
            BattleFxClock.handDraw = handDraw
            gameScope.launch(crashHandler) {
                // Zamkni hráče během lízání
                if (traps.isEmpty()) gameState.value = s1.copy(activePlayer = ActivePlayer.AI)
                else {
                    // Soupeř si po mé kartě lízl past: nejdřív ať je vidět karta, pak výbuchy
                    revealTraps(traps, player, ai, old, lead = 900L)
                    val s = old.copy(playerState = player, aiState = ai)
                    s.checkWinCondition()?.let { result -> isPlayerComboTurn.value = false; scheduleGameEnd(result, s); return@launch }
                }
                if (fxQueued && pendingDrawCount > 0) BattleFxClock.awaitIdle(draw = handDraw)
                repeat(pendingDrawCount) {
                    // Odstup mezi líznutími; zvuk hraje animace příletu karty (HandPanel)
                    delay(500L)
                    val drawResult = player.drawCards(1, old.playerMaxHand)
                    transformShapeShifters(player.hand, allCards, onlyNew = true)
                    drawResult.burned.forEach { b ->
                        cardHistory.appendHistory(b, CardAction.BURNED, isMine = true)
                        addCardLog("Hráč", b, CardAction.BURNED, isMe = true, overdraw = true)
                        recordCard(b, CardAction.BURNED, isPlayer = true)
                    }
                    if (drawResult.traps.isNotEmpty()) revealTraps(drawResult.traps.map { it to true }, player, ai, old)
                    else gameState.value = old.copy(
                        playerState  = player.deepCopy(),
                        aiState      = ai,
                        activePlayer = ActivePlayer.AI
                    )
                }
                // Pauza: Compose musí stihnout rekomponovat s deepCopy stavem (líznutá karta
                // je vidět) DŘÍVE, než finishTurn přepíše gameState mutable player referencí.
                // Bez delay Compose batchuje obě změny a líznutá karta se zobrazí až při
                // prvním deepCopy v finishTurn – tj. při lízání karty na začátku kola.
                // Animace zlevnění běží → ceny v ruce se změní až se zásahem blesku
                if (handDraw?.wanted == true) HandPrices.hold(lateHandCost)
                applyLateHandCost()
                // Nové ceny hned do stavu, ať sedí s tím, co HandPrices zadržuje
                if (handDraw != null) gameState.value = old.copy(playerState = player.deepCopy(), aiState = ai, activePlayer = ActivePlayer.AI)
                handDraw?.done = true
                delay(350L)
                drawingInTurn.value = false
                if (endIfDecided(old, player, ai)) return@launch
                if (isComboCard) {
                    isPlayerComboTurn.value = true
                    gameState.value = old.copy(
                        playerState  = player.deepCopy(),
                        aiState      = ai,
                        activePlayer = ActivePlayer.PLAYER
                    )
                } else {
                    isPlayerComboTurn.value = false
                    finishTurn(old, player, ai)
                }
            }.invokeOnCompletion {   // i po zrušení nebo konci hry, ať animace nečeká dál
                handDraw?.done = true
                if (BattleFxClock.handDraw === handDraw) BattleFxClock.handDraw = null
            }
            return
        }

        if ((card.isCombo || nextComboBoost) && !player.webbedTurn) {
            // Combo: neukončuj kolo, hráč může hrát dál
            isPlayerComboTurn.value = true
            gameState.value = s1
        } else {
            isPlayerComboTurn.value = false
            finishTurn(old, player, ai)
        }
    }

    /** Pauza soupeře: po konci hráčova tahu a mezi jeho kartami. */
    private val AI_PAUSE_MS = 1500L
    /** Soupeř přemýšlí: prohlíží karty, zkouší je zahrát a zahodit (viz [AiGestures]). */
    val gestures = AiGestures()
    /** Nejvýš tři nejlepší tahy podle běžné AI (od nejlepšího) – co soupeř při přemýšlení bere do ruky. */
    private fun aiOptions(ai: PlayerState, player: PlayerState, g: GameState, canDiscard: Boolean, playerWaited: Boolean): List<AiOption> {
        val rest = ai.deepCopy(); val out = mutableListOf<AiOption>()
        while (out.size < 3) {
            val a = aiChooseAction(rest, player, g.aiWinTarget, g.playerWinTarget, canDiscard = canDiscard && out.none { it.discard }, playerWaited = playerWaited)
            val card = when (a) { is AiAction.Play -> a.card; is AiAction.Discard -> a.card; else -> return out }
            out.add(AiOption(ai.hand.indexOfFirst { it.id == card.id }, discard = a is AiAction.Discard))
            if (!rest.hand.removeAll { it.id == card.id }) return out
        }
        return out
    }
    /** Po konci poslední animace: než soupeř zahraje další kartu / než předá tah. */
    private val AI_AFTER_FX_MS = 1000L
    /** Let líznuté karty do ruky soupeře (400 ms) a krátká chvíle na rozmyšlenou. */
    private val AI_DRAW_MS = 750L
    private val HANDOVER_MS = 500L
    /** Banner „Tvůj tah“ (příchod 0,2 s + držení 0,9 s): aury začnou, jak se banner rozplývá. */
    private val TURN_BANNER_LEAD_MS = TURN_BANNER_MS + 80L
    /** Počká na konec všech animací a pak [pause]; když žádná neběžela, aspoň [min] od teď. */
    private suspend fun afterEffects(pause: Long, min: Long) {
        val t0 = System.currentTimeMillis()
        val any = BattleFxClock.awaitIdle()
        val rest = min - (System.currentTimeMillis() - t0)
        val gap = if (BattleFxClock.shortGap) BattleFxClock.SHORT_GAP_MS else pause   // po získaném dolu jen krátce
        delay((if (any) maxOf(gap, rest) else rest).coerceAtLeast(0L))
        awaitBossRise()
    }

    /** Aury na začátku tahu (Cech stavitelů, Polní tábor, Mor) – provede je a zapíše do logu. */
    /**
     * Tiky aur na začátku tahu postupně, v pořadí, v jakém aury vznikly: každý tik má vlastní krok
     * (auraTickSeq + jedna aura v lastAuraTick → jedna animace), stav se zveřejní a chvíli se počká.
     * Bonusy k útokům (Krvavý měsíc, Ochromení) se započtou hned v 1. kroku. Vrací konec hry, nastal-li.
     */
    /**
     * Signál pro banner „Tvůj tah“ ještě před tiky aur (GameScreen ho ukáže hned a pak ho
     * při přepnutí activePlayer na hráče už neopakuje). Aury začnou po [TURN_BANNER_LEAD_MS].
     */
    val playerTurnBanner = androidx.compose.runtime.mutableIntStateOf(0)

    /**
     * [before] = aury před [PlayerState.generateResources] (odečet kol). Odznak aury, na kterou tik
     * ještě nedošel, drží v zobrazeném stavu předchozí podobu – kolo ubude / odznak zmizí až
     * se začátkem její animace, ne všem naráz v 1. kroku.
     */
    private suspend fun runAuraTicksSeq(fired0: List<Aura>, self: PlayerState, opp: PlayerState, isPlayer: Boolean,
                                        before: List<Aura> = emptyList(),
                                        snapshot: () -> GameState): Pair<GameResult, GameState>? {
        val fired = fired0.map { cursePower(it, opp) }   // Prokletá koruna soupeře zesílí kletby na mně (i dřív seslané)
        applyAuraBonuses(fired, self)
        // Odznak aury ukazuje původní počet kol, dokud její animace nedoběhne: ve snímku tiku i
        // čekají aury i, i+1, …; kolo ubude (nebo odznak zmizí) až se snímkem dalšího tiku / na konci.
        fun publish(waiting: Set<String>): GameState {
            val real = self.auras.toList()
            val override = waiting.isNotEmpty() && before.isNotEmpty()
            if (override) {   // jen do zveřejněného snímku, skutečný stav se hned vrátí
                val shown = before.mapNotNull { b -> if (b.kind in waiting) b.copy() else real.find { it.kind == b.kind } } +
                    real.filter { r -> before.none { it.kind == r.kind } }
                self.auras.clear(); self.auras.addAll(shown)
            }
            val st = snapshot()
            if (override) { self.auras.clear(); self.auras.addAll(real) }
            gameState.value = st
            return st
        }
        for ((i, a) in fired.withIndex()) {
            self.auraTickSeq++; self.lastAuraTick = listOf(a.kind)
            applyAuraTick(a, self, opp)
            logAuraTicks(listOf(a), self, isPlayer)
            val st = publish(fired.drop(i).map { it.kind }.toSet())
            st.checkWinCondition()?.let { return it to st }
            delay(if (i < fired.lastIndex) 1000L else 900L)
        }
        publish(emptySet())   // poslední aura dohrála → její kolo ubude
        delay(250L)
        awaitBossRise()
        return null
    }

    /** Zápis tiků aur do logu. */
    private fun logAuraTicks(fired: List<Aura>, self: PlayerState, isPlayer: Boolean) {
        val who = if (isPlayer) ls.logActorPlayer else ls.logActorAi
        for (a in fired) {
            val src = AURA_SOURCE[a.kind] ?: continue
            val name = LanguageManager.cardName(src, src)
            log.appendLog(when (a.kind) {
                AURA_MASONS -> ls.logAuraWall.format(name, who, a.amount)
                AURA_CAMP   -> ls.logAuraAttack.format(name, who, (a.amount + self.attackBonus - self.damageMalus).coerceAtLeast(0))
                AURA_PLAGUE -> ls.logAuraPlague.format(name, who, a.amount)
                AURA_BONFIRE -> ls.logAuraCastle.format(name, who, a.amount)
                AURA_FORGE   -> ls.logAuraForge.format(name, who, a.amount)
                AURA_OBSERVATORY -> ls.logAuraDraw.format(name, who, a.amount)
                AURA_SINKHOLE -> ls.logAuraSink.format(name, who, a.amount)
                AURA_LEECH    -> ls.logAuraLeech.format(name, who, a.amount, a.amount)
                AURA_PRICE    -> ls.logAuraPrice.format(name, who, a.amount)
                AURA_HEX      -> ls.logAuraHex.format(name, who, a.amount, a.amount)
                AURA_BLEED    -> ls.logAuraPlague.format(name, who, a.amount)
                AURA_POISON   -> ls.logAuraPlague.format(name, who, a.amount)
                AURA_WATCH    -> ls.logAuraWatch.format(name, who, a.amount)
                AURA_FOREMAN  -> ls.logAuraForeman.format(name, who, a.amount)
                AURA_CRIPPLE, AURA_MUD -> ls.logAuraCripple.format(name, who, a.amount)
                AURA_WEB      -> ls.logAuraWeb.format(name, who)
                AURA_SHRINE   -> ls.logAuraMagic.format(name, who, a.amount)
                AURA_QUARRY   -> ls.logAuraStone.format(name, who, a.amount)
                AURA_LEGION   -> ls.logAuraLegion.format(name, who, (a.amount + self.attackBonus - self.damageMalus).coerceAtLeast(0))
                AURA_ALTAR    -> ls.logAuraAltar.format(name, who, a.amount, a.amount)
                else        -> ls.logAuraMoon.format(name, who, a.amount)
            })
        }
    }

    /** Hráč explicitně ukončí tah (po sehrání combo karet). */
    fun endPlayerTurn() {
        if (queueEnd { endPlayerTurn() }) return
        val old = gameState.value
        if (old.activePlayer != ActivePlayer.PLAYER || playQueue.value.isNotEmpty()) return
        if (tutorialExpect != null) return   // skript tutoriálu ukončení tahu nikde nečeká
        val player = old.playerState.deepCopy()
        val ai     = old.aiState.deepCopy()
        isPlayerComboTurn.value = false
        log.appendLog(ls.logPlayerEndTurn)
        finishTurn(old, player, ai)
    }

    fun waitTurn() {
        if (queueEnd { waitTurn() }) return
        val old = gameState.value
        if (old.activePlayer != ActivePlayer.PLAYER || gameOver.value != null || playQueue.value.isNotEmpty()) return
        if (tutorialExpect != null) return   // skript tutoriálu ukončení tahu nikde nečeká
        val player = old.playerState.deepCopy()
        val ai     = old.aiState.deepCopy()

        // Čekat = přeskočit tah bez akce.
        // Karta se líže automaticky na začátku DALŠÍHO kola (v finishTurn).
        log.appendLog(ls.logPlayerSkip)
        isPlayerComboTurn.value = false
        // AI přeskočila už ve svém tahu → oba přeskočili, rozhodne hrad
        if (!player.fatigueOn && aiPassedEmpty.value && !playerDiscardUsed.value && player.deck.isEmpty() && ai.deck.isEmpty()) {
            val finalState = old.copy(playerState = player, aiState = ai, activePlayer = ActivePlayer.AI)
            log.appendLog(ls.logBothPassedEmpty)
            scheduleGameEnd(finalState.resolveByHp(), finalState)
            return
        }
        finishTurn(old, player, ai, playerWaited = true)
    }

    fun discardCard(card: Card) {
        val old = gameState.value
        if (old.activePlayer != ActivePlayer.PLAYER) return
        if (playQueue.value.isNotEmpty()) return
        if (playerDiscardUsed.value) return   // zahození jen 1× za kolo
        // Tutoriál: zahodit jde jen karta, kterou skript právě čeká
        if (tutorialBlocks(TutExpect.Discard(card.baseId))) return
        tutorialDid(TutExpect.Discard(card.baseId))
        val player = old.playerState.deepCopy()
        val ai     = old.aiState.deepCopy()

        player.hand.remove(card)
        player.discardPile.add(card)
        recordCard(card, CardAction.DISCARDED, isPlayer = true)
        addCardLog("Hráč", card, CardAction.DISCARDED, isMe = true)
        SoundManager.playDiscard()

        playerDiscardUsed.value = true
        addReplayFrame(old.copy(playerState = player, aiState = ai), card, isPlayer = true, action = CardAction.DISCARDED)

        // ── Mechanika "Zahození": alternativní efekty MÍSTO normálního zahrání ────
        // Karta má tyto efekty jen když je ZAHOZENA (ne zahrána) – card.effects se
        // v tomto případě vůbec neaplikují.
        val dTraps = mutableListOf<Pair<Card, Boolean>>()
        if (card.discardEffects.isNotEmpty()) {
            log.appendLog(ls.logDiscardEffectTriggered.format(card.displayName))
            // Stejný postup jako u zahrání karty – sbírej, vyhodnoť po applyEffects
            val dOppLosses   = mutableListOf<Pair<Card, CardAction>>()
            val dOverdrawIds = mutableSetOf<String>()
            applyEffects(card.discardEffects, player, ai, allCards,
                onOpponentCardLost = { lostCard, action ->
                    cardHistory.appendHistory(lostCard, action, isMine = false)
                    dOppLosses.add(lostCard to action)
                },
                maxHandSize = old.playerMaxHand,
                onSelfCardLost = { lostCard, action ->
                    cardHistory.appendHistory(lostCard, action, isMine = true)
                    addCardLog("Hráč", lostCard, action, isMe = true)
                },
                opponentMaxHandSize = old.aiMaxHand,
                onOverdrawBurn = { burned, isSelf ->
                    if (isSelf) showOverdrawBurn(burned, isPlayer = true)
                    else        dOverdrawIds.add(burned.id)
                },
                onTrap = { trap, isSelf -> dTraps.add(trap to isSelf) })
            dOppLosses.forEach { (lostCard, action) ->
                // přelíznutou kartu si soupeř spálil sám (stejně jako u zahrání karty výše)
                addCardLog(if (lostCard.id in dOverdrawIds) "AI" else "Hráč", lostCard, action, isMe = false, overdraw = lostCard.id in dOverdrawIds)
                if (lostCard.id !in dOverdrawIds) recordAiHandLoss(lostCard, action)
            }
            revealOpponentLosses(dOppLosses)
            val s1 = old.copy(playerState = player, aiState = ai)
            if (dTraps.isNotEmpty()) {
                // Zahození líznulo Bombu: nejdřív je vidět zahozená karta, pak výbuch; hráč zatím nehraje
                val combo = isPlayerComboTurn.value
                gameState.value = s1.copy(activePlayer = ActivePlayer.AI)
                gameScope.launch(crashHandler) {
                    revealTraps(dTraps, player, ai, old, lead = 900L)
                    if (endIfDecided(old, player, ai)) return@launch
                    isPlayerComboTurn.value = combo
                    gameState.value = old.copy(playerState = player.deepCopy(), aiState = ai.deepCopy(), activePlayer = ActivePlayer.PLAYER)
                }
                return
            }
            s1.checkWinCondition()?.let { result ->
                scheduleGameEnd(result, s1); return
            }
        }

        // Zahození NEukončuje tah (1× za kolo) – hráč pokračuje; combo stav se nemění
        gameState.value = old.copy(playerState = player, aiState = ai)
    }

    /** Hrad na nule (nebo dostavěný) po líznuté Bombě ukončí hru hned, i uprostřed tahu po combo kartě – jako server. */
    private fun endIfDecided(old: GameState, player: PlayerState, ai: PlayerState): Boolean {
        val s = old.copy(playerState = player.deepCopy(), aiState = ai.deepCopy())
        val result = s.checkWinCondition() ?: return false
        drawingInTurn.value = false
        isPlayerComboTurn.value = false
        scheduleGameEnd(result, s)
        return true
    }

    /** Hraje proti hráči Mistr? Jen rychlá hra (vlastní balíček, super náhodný); kampaň a roguelike mají svou obtížnost. */
    private val masterAiPlays: Boolean
        get() = GameSettings.masterAi && (matchMode == MatchMode.GAME || matchMode == MatchMode.GAME_SUPER)

    /** Tah Mistra, nebo null = zahraje běžná AI. Počítá se z kopií, během výpočtu běží animace. */
    private suspend fun masterAiChoice(
        ai: PlayerState, player: PlayerState, g: GameState, canDiscard: Boolean, playedThisTurn: Boolean, playerWaited: Boolean
    ): AiAction? = if (!masterAiPlays) null else AiSearch.choose(
        getApplication<Application>(), ai, player, g, allCards, matchMode == MatchMode.GAME_SUPER, canDiscard, playedThisTurn, playerWaited)

    private fun finishTurn(
        old: GameState, player: PlayerState, ai: PlayerState,
        aiDrawsAtStart: Boolean = true,
        playerDrawsAtEnd: Boolean = true,
        playerWaited: Boolean = false
    ) {
        // Konec tahu hráče → smaž odhalení AI karty z ruky (ne discard slot uprostřed)
        revealedAiCard.value    = null
        revealedAiCardIdx.value = null
        // Nové kolo = zahození opět k dispozici
        playerDiscardUsed.value = false
        aiPassedEmpty.value     = false

        // Zablokuj hráče – AI je na tahu. Kopie: player/ai se během tahu AI mění na místě
        // (odpočet kol aur v generateResources) a UI nesmí držet živé objekty.
        gameState.value = old.copy(
            playerState  = player.deepCopy(),
            aiState      = ai.deepCopy(),
            activePlayer = ActivePlayer.AI
        )
        // Roguelike snapshot: čistý bod „po hráčově akci, začátek tahu AI".
        // Quit teď → obnova rozehraje tah AI znovu (nedá se zopakovat hráčův tah).
        snapshotRogueBattle("AI_TURN", aiDrawsAtStart, playerDrawsAtEnd, playerWaited)

        gameScope.launch(crashHandler) {
            // Nech doběhnout odhalování karet, o které soupeř právě přišel
            // (StealCard/BurnCard). Bez toho AI zahraje dřív, než hráč uvidí,
            // co ukradl – a její karta odhalení okamžitě přebije.
            oppLossRevealJob?.join()
            afterEffects(AI_AFTER_FX_MS, AI_PAUSE_MS)

            // ── Tah AI ────────────────────────────────────────────────────────
            // AI dostane zdroje a líže 1 kartu na ZAČÁTKU svého tahu
            player.expireAuras()   // konec hráčova tahu: aury „0“ (Krvavý měsíc, Ochromení) dosloužily
            val aiAurasBefore = ai.auras.map { it.copy() }
            val aiTicks = ai.generateResources()
            if (aiTicks.isNotEmpty()) {
                runAuraTicksSeq(aiTicks, ai, player, isPlayer = false, before = aiAurasBefore) {
                    old.copy(playerState = player.deepCopy(), aiState = ai.deepCopy(), activePlayer = ActivePlayer.AI)
                }?.let { (result, st) -> scheduleGameEnd(result, st); return@launch }
            }
            val aiDrawN = (if (aiDrawsAtStart) 1 else 0) + auraExtraDraw(aiTicks)   // + Hvězdná observatoř
            val aiHandBefore = ai.hand.size
            if (aiDrawN > 0 && (ai.deck.isNotEmpty() || ai.fatigueOn)) {
                SoundManager.playCardDraw()
                val drawResult = ai.drawCards(aiDrawN, old.aiMaxHand)
                drawResult.burned.forEach { b ->
                    cardHistory.appendHistory(b, CardAction.BURNED, isMine = false)
                    addCardLog("AI", b, CardAction.BURNED, isMe = false, overdraw = true)
                    // Overdraw: ukaž spálenou kartu v discard slotu (oranžový prstenec)
                    // a dej hráči 0,75 s na zaregistrování, že AI přetáhla
                    recordCard(b, CardAction.BURNED, isPlayer = false)
                    gameState.value = old.copy(playerState = player.deepCopy(), aiState = ai.deepCopy(), activePlayer = ActivePlayer.AI)
                    delay(750L)
                }
                if (drawResult.traps.isNotEmpty()) revealTraps(drawResult.traps.map { it to false }, player, ai, old)
                // Zkontroluj výhru ihned po výbuchu — AI mohla zemřít před prvním tahem
                if (drawResult.traps.isNotEmpty()) {
                    val afterTrap = old.copy(playerState = player.deepCopy(), aiState = ai.deepCopy(), activePlayer = ActivePlayer.AI)
                    afterTrap.checkWinCondition()?.let { result ->
                        scheduleGameEnd(result, afterTrap); return@launch
                    }
                }
            }
            transformShapeShifters(ai.hand, allCards)
            // Vizuální update Mirror karet v AI ruce – stejná logika jako u hráče.
            // Bez toho AI ruka vždy ukazuje plain Mirror art místo hráčovy poslední karty.
            updateMirrorCards(ai.hand, player.lastPlayedCard, allCards)
            updateCloneCards(ai.hand, ai.lastPlayedCard, allCards)
            // Líznutá karta nejdřív doletí do ruky, teprve pak soupeř zahraje
            if (aiDrawN > 0 && ai.hand.size > aiHandBefore) {
                gameState.value = old.copy(playerState = player.deepCopy(), aiState = ai.deepCopy(), activePlayer = ActivePlayer.AI)
                delay(AI_DRAW_MS + 200L * (aiDrawN - 1))
            }

            // AI hraje v cyklu (podporuje combo karty)
            var aiContinues = true
            val aiDrawnNow = aiDrawN > 0 && ai.hand.size > aiHandBefore
            // Combo karta dopředu "nakouknutá" (viz níže) – použije se místo nového
            // aiChooseAction() volání, aby se predikce z peeku a skutečná akce nerozešly
            // (aiChooseAction má náhodný šum ve skóre, dvě volání by mohla dát jiný výsledek).
            var pendingAiChoice: AiAction? = null
            // Zahození je 1× za kolo a tah NEukončuje – stejně jako u hráče (discardCard).
            var aiDiscardUsed = false
            // Zahrála AI v tomto tahu už nějakou kartu? Pak její „čekat" jen ukončuje tah
            // (konec comba), NENÍ to přeskočení kola – viz větev AiAction.Wait níže.
            var aiPlayedThisTurn = false
            while (aiContinues) {
                // Nech dopadnout efekt předchozí karty (hráčovy nebo vlastního comba)
                BattleFxClock.await()
                // Transformuj Shapeshiftery líznuté uprostřed tahu (DrawCard, Decision apod.)
                // onlyNew = true → nemění formu již transformovaných instancí
                transformShapeShifters(ai.hand, allCards, onlyNew = true)
                val aiChoice = pendingAiChoice
                    ?: tutorialAiChoice(ai)
                    ?: gestures.think(ai.hand.size, drawn = if (aiDrawnNow && !aiDiscardUsed) ai.hand.lastIndex else -1,
                                      aiOptions(ai, player, old, !aiDiscardUsed, playerWaited && !aiPlayedThisTurn), next = false) {
                        masterAiChoice(ai, player, old, !aiDiscardUsed, aiPlayedThisTurn, playerWaited)
                            ?: aiChooseAction(ai, player, old.aiWinTarget, old.playerWinTarget,
                                              canDiscard = !aiDiscardUsed, playerWaited = playerWaited && !aiPlayedThisTurn)
                    }
                pendingAiChoice = null
                if (!tutorialActive.value) when (aiChoice) {
                    is AiAction.Play    -> gestures.commit(ai.hand, aiChoice.card, discard = false)
                    is AiAction.Discard -> gestures.commit(ai.hand, aiChoice.card, discard = true)
                    is AiAction.Wait    -> gestures.clear()
                }
                when (aiChoice) {
                    is AiAction.Play -> {
                        aiPlayedThisTurn = true
                        val aiCard = aiChoice.card
                        // Snapshot zdrojů PŘED zaplacením – viz hráčův playCard.
                        ai.preCostResources = ai.resources.toMap()
                        val aiXValue: Int
                        if (aiCard.isXCost) {
                            aiXValue = ai.resources[aiCard.costType] ?: 0
                            ai.resources[aiCard.costType] = 0
                        } else {
                            aiXValue = 0
                            ai.resources[aiCard.costType] = (ai.resources[aiCard.costType] ?: 0) - aiCard.effectiveCost
                        }
                        ai.lastPlayedType = aiCard.type
                        // lastPlayedCard se nastavuje AŽ PO applyEffects AI (viz níže)
                        // NextCardIsCombo: flag nastaven předchozí kartou AI
                        val aiBoostedCombo = ai.nextCardIsCombo
                        if (aiBoostedCombo) ai.nextCardIsCombo = false
                        ai.brokeThrough = false
                        // CloneNextPlayed: flag nastaven předchozí kartou AI → naklonuj tuto kartu do balíčku.
                        val aiCloneCount = ai.cloneNextPlayed.takeUnless { aiCard.isReplication }
                        if (aiCloneCount != null && aiCloneCount > 0) {
                            repeat(aiCloneCount) {
                                ai.deck.add(aiCard.copy(id = "${aiCard.id}_clone_${java.util.UUID.randomUUID()}", isGenerated = true))
                            }
                            ai.deck.shuffle()
                            ai.cloneNextPlayed = null
                        }
                        // Líznuté pasti: vybuchnou až po zobrazení zahrané karty (revealTraps)
                        val aiTraps = mutableListOf<Pair<Card, Boolean>>()
                        // DrawPerCardPlayed: efekty nastavené předchozími kartami AI → líz 1 za každý odpovídající filtr
                        repeat(ai.drawCardOnPlay.count { it.isEmpty() || it == aiCard.type }) { 
                            val r = ai.drawCards(1, old.aiMaxHand); SoundManager.playCardDraw()
                            r.traps.forEach { aiTraps.add(it to false) }
                            r.burned.forEach { b -> cardHistory.appendHistory(b, CardAction.BURNED, isMine = false); addCardLog("AI", b, CardAction.BURNED, isMe = false, overdraw = true) }
                        }
                        // GainResourcePerCardPlayed: přidej zdroje nastavené předchozí kartou AI (s filtrem typu)
                        for (grp in ai.perCardGains()) {
                            if (grp.cardType == null || grp.cardType == aiCard.type) {
                                ai.resources[grp.type] = ((ai.resources[grp.type] ?: 0) + grp.amount).coerceAtMost(MAX_RESOURCE)
                            }
                        }
                        // GainCastlePerCardPlayed: přidej HP hradu nastavené předchozí kartou AI (s filtrem typu)
                        for (gcpp in ai.gainCastlePerCardPlayed) {
                            if (gcpp.cardType == null || gcpp.cardType == aiCard.type) {
                                ai.castleHP = (ai.castleHP + gcpp.amount).coerceAtMost(MAX_CASTLE)
                            }
                        }
                        // Odeber kartu z ruky PŘED efekty – stejně jako hráčův playCard.
                        // Bez tohoto pořadí by SwapHands viděl zahrávanou kartu v ruce AI
                        // a předal ji hráči místo do discardu.
                        val aiCardHandIdx = ai.hand.indexOf(aiCard)
                        ai.hand.remove(aiCard)
                        ai.discardPile.add(aiCard)
                        val aiShownCard = aiCard.withPlayedValue(ai, aiXValue)
                        val aiSnapshot  = PlaySnapshot(ai, player)
                        // AI se do logu zapisuje až po efektech – poznámky se sbírají tady (karty do ruky AI jsou tajné)
                        var aiNote = necroNote(aiCard, ai) ?: cleanseNote(aiCard, ai)
                        fun addAiNote(n: String?) { if (n != null) aiNote = listOfNotNull(aiNote, n).joinToString("\n") }
                        // Karty, které se mají ukázat AŽ PO zahrané kartě AI
                        // (přelíznutí, spálení z balíčku Likvidací). Slot ve středu
                        // si nejdřív musí vzít zahraná karta (recordCard níž), jinak
                        // by ji odhalení okamžitě přebilo a hráč by nevěděl, CO ho
                        // to stálo. Boolean = karta patřila hráči.
                        val aiPendingReveals = mutableListOf<Pair<Card, Boolean>>()
                        val aiDeckBurns = mutableSetOf<String>()   // z nich ty spálené v balíčku (Likvidace)
                        // Karty, o které hráč přišel při této AI kartě; zapíšou se až po
                        // applyEffects, kdy je jasné, které z nich si hráč přelízl sám.
                        val aiCausedLosses = mutableListOf<Pair<Card, CardAction>>()
                        applyEffects(
                            aiCard.playEffects(ai), ai, player, allCards, xValue = aiXValue,
                            onOpponentCardLost = { card, action -> aiCausedLosses.add(card to action) },
                            onDrawCard = { state, count ->
                                repeat(count) {
                                    val r = state.drawCards(1, old.aiMaxHand)
                                    SoundManager.playCardDraw()
                                    r.burned.forEach { b ->
                                        cardHistory.appendHistory(b, CardAction.BURNED, isMine = false)
                                        addCardLog("AI", b, CardAction.BURNED, isMe = false, overdraw = true)
                                    }
                                    r.traps.forEach { trap -> aiTraps.add(trap to (state === player)) }
                                }
                            },
                            maxHandSize = old.aiMaxHand,
                            onSelfCardLost = { lostCard, action ->
                                // AI vlastní zahozené karty (např. Velký zmatek zahrané AI)
                                cardHistory.appendHistory(lostCard, action, isMine = false)
                                addCardLog("AI", lostCard, action, isMe = false)
                            },
                            opponentMaxHandSize = old.playerMaxHand,
                            // isSelf = true → přeteklo AI; false → přeteklo hráči
                            onOverdrawBurn = { burned, isSelf ->
                                aiPendingReveals.add(burned to !isSelf)
                            },
                            onTrap = { trap, isSelf -> aiTraps.add(trap to !isSelf) }
                        )
                        // Průlom: zásah hradu dělá z karty combo
                        addAiNote(playNotes(ls, aiSnapshot.casts(aiCard, player), aiSnapshot.gate(ai), aiSnapshot.auras(aiCard, ai)))
                        val aiNextComboBoost = aiBoostedCombo || ai.brokeThrough
                        ai.brokeThrough = false
                        aiCausedLosses.forEach { (card, action) ->
                            recordOpponentLoss(card, action,
                                selfInflicted = aiPendingReveals.any { it.second && it.first.id == card.id })
                        }
                        // AI auto-pick pro Decision efekty.
                        // Mirror/Clone: Decision efekty kopírované karty nejsou v aiCard.effects
                        // a applyEffects je záměrně přeskakuje (/* řeší ViewModel */). Musíme je
                        // přidat ručně, jinak AI nikdy nespustí ukradení karty / výběr z balíčku.
                        val aiDecisionSrcEffects: List<CardEffect> = when {
                            aiCard.effects.any { it is CardEffect.Mirror } ->
                                player.lastPlayedCard?.effects
                                    ?.filter { it is CardEffect.DecisionBurnOpponent || it is CardEffect.DecisionChooseType  ||
                                               it is CardEffect.DecisionFromDiscard  || it is CardEffect.DecisionFromDeck    ||
                                               it is CardEffect.DecisionDrawFromDeck || it is CardEffect.DecisionMine        ||
                                               it is CardEffect.SmartJoker           || it is CardEffect.PeekAndStealHand   ||
                                               it is CardEffect.DecisionChooseResource || it is CardEffect.DecisionConvertResource ||
                                               it is CardEffect.DecisionDispelAura || it is CardEffect.DecisionChooseEffect ||
                                               it is CardEffect.DecisionDiscardCopies || it is CardEffect.DecisionCastAura ||
                                               it is CardEffect.DecisionStealAura }
                                    ?: emptyList()
                            aiCard.effects.any { it is CardEffect.Clone } ->
                                ai.lastPlayedCard?.effects
                                    ?.filter { it is CardEffect.DecisionBurnOpponent || it is CardEffect.DecisionChooseType  ||
                                               it is CardEffect.DecisionFromDiscard  || it is CardEffect.DecisionFromDeck    ||
                                               it is CardEffect.DecisionDrawFromDeck || it is CardEffect.DecisionMine        ||
                                               it is CardEffect.SmartJoker           || it is CardEffect.PeekAndStealHand   ||
                                               it is CardEffect.DecisionChooseResource || it is CardEffect.DecisionConvertResource ||
                                               it is CardEffect.DecisionDispelAura || it is CardEffect.DecisionChooseEffect ||
                                               it is CardEffect.DecisionDiscardCopies || it is CardEffect.DecisionCastAura ||
                                               it is CardEffect.DecisionStealAura }
                                    ?: emptyList()
                            else -> emptyList()
                        }
                        for (fx in aiCard.effects + aiDecisionSrcEffects) {
                            when (fx) {
                                is CardEffect.DecisionBurnOpponent -> {
                                    val opts = buildDecisionOptions(fx, ai, player)
                                    opts.firstOrNull()?.let { chosen ->
                                        player.deck.remove(chosen)
                                        player.discardPile.add(chosen)
                                        log.appendLog(ls.logAiDiscardFromDeck.format(chosen.displayName))
                                        // Zapiš i jako kartu do logu a ukaž ji ve středu –
                                        // ale až po zahrané kartě AI (viz aiPendingReveals).
                                        cardHistory.appendHistory(chosen, CardAction.BURNED, isMine = true)
                                        addCardLog("AI", chosen, CardAction.BURNED, isMe = false)
                                        aiPendingReveals.add(chosen to true)
                                        aiDeckBurns.add(chosen.id)
                                    }
                                }
                                is CardEffect.DecisionChooseType -> {
                                    buildDecisionOptions(fx, ai, player).firstOrNull()?.let { chosen ->
                                        val newCard = chosen.copy(
                                            id           = "${chosen.id}_${java.util.UUID.randomUUID()}",
                                            isGenerated  = true,
                                            costModifier = -fx.costReduction
                                        )
                                        ai.takeCard(newCard, old.aiMaxHand)
                                    }
                                }
                                is CardEffect.DecisionFromDiscard -> {
                                    val opts = buildDecisionOptions(fx, ai, player, excludeId = aiCard.id)
                                    opts.firstOrNull()?.let { chosen ->
                                        if (ai.hand.size < old.aiMaxHand) { ai.discardPile.remove(chosen); ai.hand.add(chosen) }
                                    }
                                }
                                is CardEffect.DecisionFromDeck -> {
                                    // Kopie – originál zůstane v balíčku
                                    val opts = buildDecisionOptions(fx, ai, player)
                                    opts.firstOrNull()?.let { chosen ->
                                        val copy = chosen.copy(id = "${chosen.id}_${java.util.UUID.randomUUID()}", isGenerated = true)
                                        ai.takeCard(copy, old.aiMaxHand)
                                    }
                                }
                                is CardEffect.DecisionDrawFromDeck -> {
                                    // Pravý draw – karta opustí balíček
                                    val opts = buildDecisionOptions(fx, ai, player)
                                    opts.firstOrNull()?.let { chosen ->
                                        ai.deck.removeAll { it.id == chosen.id }
                                        ai.takeCard(chosen, old.aiMaxHand)
                                    }
                                }
                                is CardEffect.DecisionMine -> {
                                    // AI si vybere důl, který mu nejvíce chybí
                                    val opts = buildDecisionOptions(fx, ai, player)
                                    val best = opts.minByOrNull { card -> ai.mines[card.firstMineType] ?: 0 }
                                    best?.let { chosen ->
                                        val newCard = chosen.copy(
                                            id          = "${chosen.id}_${java.util.UUID.randomUUID()}",
                                            isGenerated = true
                                        )
                                        ai.takeCard(newCard, old.aiMaxHand)
                                    }
                                }
                                is CardEffect.SmartJoker -> {
                                    // AI si vybere nejvhodnější kartu ze 4 nabídnutých
                                    val opts = buildDecisionOptions(fx, ai, player, selfWinTarget = old.aiWinTarget)
                                    opts.maxByOrNull { scoreCardForSituation(it, ai, player, old.aiWinTarget) }
                                        ?.let { chosen ->
                                            val newCard = chosen.copy(
                                                id          = "${chosen.id}_${java.util.UUID.randomUUID()}",
                                                isGenerated = true
                                            )
                                            ai.takeCard(newCard, old.aiMaxHand)
                                            log.appendLog(ls.logAiJoker.format(chosen.displayName))
                                        }
                                }
                                is CardEffect.PeekAndStealHand -> {
                                    // AI ukradne kartu s nejvyšší hodnotou z ruky hráče
                                    val opts = buildDecisionOptions(fx, ai, player)
                                    opts.maxByOrNull { scoreCardForSituation(it, ai, player, old.aiWinTarget) }
                                        ?.let { chosen ->
                                            player.hand.remove(chosen)
                                            val stolen = chosen.copy(id = "${chosen.id}_stolen_${java.util.UUID.randomUUID()}", isGenerated = true)
                                            ai.takeCard(stolen, old.aiMaxHand)
                                            log.appendLog(ls.logAiStoleFromHand.format(chosen.displayName))
                                            recordOpponentLoss(chosen, CardAction.STOLEN)
                                        }
                                }
                                is CardEffect.DecisionChooseResource -> if (fx.drain) {
                                    bestDrain(fx, player)?.let {
                                        drainResource(player, it.type, it.amount)
                                        log.appendLog(ls.logAiChoseDrain.format(it.amount, resLabel(it.type)))
                                    }
                                } else {
                                    // AI si vybere surovinu, které má nejméně
                                    val best = fx.options.minByOrNull { ai.resources[it.type] ?: 0 }
                                    if (best != null) {
                                        ai.resources[best.type] = ((ai.resources[best.type] ?: 0) + best.amount).coerceAtMost(MAX_RESOURCE)
                                        log.appendLog(ls.logAiChoseResource.format(best.amount, resLabel(best.type)))
                                    }
                                }
                                is CardEffect.DecisionDispelAura -> bestDispel(ai, player)?.let { id ->
                                    dispelChosenAura(id, ai, player)?.let { addAiNote(ls.logNoteDispel.format(it)) }
                                }
                                is CardEffect.DecisionStealAura -> bestSteal(ai, player)?.let { id ->
                                    stealChosenAura(id, ai, player)?.let { addAiNote(ls.logNoteSteal.format(it)) }
                                }
                                is CardEffect.DecisionChooseEffect -> fx.options.getOrNull(bestEffectOption(fx, ai, player))?.let { effs ->
                                    val text = effectOptionText(effs, ls) { it.count(player) }
                                    applyEffects(effs, ai, player, allCards)
                                    log.appendLog(ls.logAiWar.format(text))
                                }
                                is CardEffect.DecisionCastAura -> bestCast(buildDecisionOptions(fx, ai, player))?.let { c ->
                                    applyEffects(c.effects, ai, player, allCards)
                                    log.appendLog((if (fx.curse) ls.logAiCastCurse else ls.logAiCastAura).format(c.displayName))
                                }
                                is CardEffect.DecisionDiscardCopies -> bestChronicle(ai, aiCard.id)?.let { c ->
                                    shuffleCopiesIntoDeck(ai, c, fx.copies)
                                    log.appendLog(ls.logAiChronicle.format(fx.copies, c.displayName))
                                }
                                is CardEffect.DecisionConvertResource -> bestConvert(ai)?.let { (from, to) ->
                                    val n = ai.resources[from] ?: 0
                                    convertResource(ai, from, to)
                                    log.appendLog(ls.logAiConvert.format(n, resLabel(from), resLabel(to)))
                                }
                                else -> {}
                            }
                        }
                        ai.preCostResources = null
                        // lastPlayedCard PO applyEffects – Klon nečte sám sebe
                        if (aiCard.costType == ResourceType.ATTACK) ai.attackCardsThisTurn++
                        val prevAiLastPlayed = ai.lastPlayedCard
                        ai.lastPlayedCard = aiCard
                        // Mirror/Klon: aktualizuj na efektivně kopírovanou kartu (stejná logika jako u hráče)
                        if (aiCard.effects.any { it is CardEffect.Mirror } && player.lastPlayedCard != null) {
                            ai.lastPlayedCard = player.lastPlayedCard
                        } else if (aiCard.effects.any { it is CardEffect.Clone } && prevAiLastPlayed != null) {
                            ai.lastPlayedCard = prevAiLastPlayed
                        }
                        resetMirrorCloneInPile(ai.discardPile, aiCard, allCards)
                        updateCloneCards(ai.hand, ai.lastPlayedCard, allCards)
                        // Zrcadlo, které AI dostala do ruky AŽ během tahu (Chaotický mudrc, Rekrut,
                        // líz po kombu), minulo obnovu na začátku tahu a zahrálo by se s holým
                        // artem a popisem „bez efektu", i když hráčovu kartu ve skutečnosti kopíruje.
                        updateMirrorCards(ai.hand, player.lastPlayedCard, allCards)
                        updateMirrorCards(player.hand, ai.lastPlayedCard, allCards)
                        addReplayFrame(old.copy(playerState = player, aiState = ai), aiCard, isPlayer = false, action = CardAction.PLAYED)
                        recordCard(aiShownCard, CardAction.PLAYED, isPlayer = false)
                        addCardLog("AI", aiShownCard, CardAction.PLAYED, isMe = false,
                            paidCost = if (aiCard.isXCost) aiXValue else aiCard.effectiveCost,
                            asCombo  = (aiCard.isCombo || aiNextComboBoost) && !ai.webbedTurn,
                            note     = aiNote)
                        revealedAiCard.value    = aiShownCard
                        revealedAiCardIdx.value = aiCardHandIdx.takeIf { it >= 0 }
                        playSoundForCard(aiCard)

                        // Až teď ukaž přelíznutí — hráč nejdřív uvidí, CO soupeř
                        // zahrál (Studna vědomostí), pak teprve kartu, která mu
                        // kvůli plné ruce shořela.
                        for ((lost, isPlayerCard) in aiPendingReveals) {
                            delay(650L)
                            showLostCard(lost, CardAction.BURNED, isPlayer = isPlayerCard)
                            if (lost.id in aiDeckBurns) deckBurnLog.value = deckBurnLog.value + CardHistoryEntry(lost, CardAction.BURNED, isMine = true)
                            else SoundManager.playCardDraw()
                        }
                        if (aiTraps.isNotEmpty()) revealTraps(aiTraps, player, ai, old, lead = 1000L)

                        if ((aiCard.isCombo || aiNextComboBoost) && !ai.webbedTurn) {
                            // Combo: pauza + mezistate + pokračuj.
                            // activePlayer musí zůstat AI, aby hráč nemohl kliknout
                            // v okně delay a nespustil druhou souběžnou finishTurn coroutinu.
                            // deepCopy zajistí, že Compose detekuje změny (AddToOpponentDeck, atd.)
                            val mid = old.copy(
                                playerState  = player.deepCopy(),
                                aiState      = ai.deepCopy(),
                                activePlayer = ActivePlayer.AI
                            )
                            mid.checkWinCondition()?.let { result ->
                                scheduleGameEnd(result, mid); return@launch
                            }
                            gameState.value = mid   // vizuální mezistav
                            gestures.clear()
                            // Nakoukni, jestli combo pokračuje další kartou, nebo tahle byla
                            // poslední (AI teď skončí kolo) – použije se místo nového
                            // aiChooseAction() volání na začátku příští iterace (viz pendingAiChoice výš).
                            val nextChoice = tutorialAiChoice(ai)
                                ?: gestures.think(ai.hand.size, drawn = -1, aiOptions(ai, player, old, !aiDiscardUsed, false), next = true) {
                                    masterAiChoice(ai, player, old, !aiDiscardUsed, playedThisTurn = true, playerWaited = false)
                                        ?: aiChooseAction(ai, player, old.aiWinTarget, old.playerWinTarget,
                                                          canDiscard = !aiDiscardUsed, playerWaited = false)
                                }
                            gestures.focus.value = null
                            pendingAiChoice = nextChoice
                            // Další karta comba přijde → 1,5 s, aby ji hráč stihl přečíst.
                            // Tahle byla poslední → jen 0,5s, není na co čekat.
                            if (nextChoice is AiAction.Play) afterEffects(AI_AFTER_FX_MS, AI_PAUSE_MS) else delay(500L)
                        } else {
                            aiContinues = false     // normální karta → konec tahu AI
                        }
                    }
                    is AiAction.Wait -> {
                        // AI čeká = přeskočí tah
                        log.appendLog(ls.logAiWaited)
                        aiContinues = false
                        // Oba přeskočili kolo a oba mají prázdný balíček → rozhodne hrad.
                        // Stačí prázdné BALÍČKY – hráč mohl projít s kartami v ruce a zvolit čekat.
                        // AI ale kolo NEpřeskočila, pokud už v něm zahrála kartu (např. combo
                        // Chaotická šipka a pak „čekat") – dřív to hru ukončilo porovnáním hradů,
                        // které si AI tou kartou právě otočila ve svůj prospěch.
                        if (!ai.fatigueOn && playerWaited && !aiPlayedThisTurn && player.deck.isEmpty() && ai.deck.isEmpty())
                        {
                            val finalState = old.copy(playerState = player, aiState = ai)
                            val result = finalState.resolveByHp()
                            log.appendLog(ls.logBothPassedEmpty)
                            scheduleGameEnd(result, finalState)
                            return@launch
                        }
                        aiPassedEmpty.value = !ai.fatigueOn && !aiPlayedThisTurn && !aiDiscardUsed && player.deck.isEmpty() && ai.deck.isEmpty()
                    }
                    is AiAction.Discard -> {
                        val toDiscard = aiChoice.card
                        val discardIdx = ai.hand.indexOf(toDiscard)
                        ai.hand.remove(toDiscard)
                        ai.discardPile.add(toDiscard)
                        addReplayFrame(old.copy(playerState = player, aiState = ai), toDiscard, isPlayer = false, action = CardAction.DISCARDED)
                        recordCard(toDiscard, CardAction.DISCARDED, isPlayer = false)
                        addCardLog("AI", toDiscard, CardAction.DISCARDED, isMe = false)
                        revealedAiCard.value    = toDiscard
                        revealedAiCardIdx.value = discardIdx.takeIf { it >= 0 }

                        // ── Mechanika "Zahození": efekty spuštěné zahozením AI kartou ──
                        if (toDiscard.discardEffects.isNotEmpty()) {
                            log.appendLog(ls.logDiscardEffectTriggered.format(toDiscard.displayName))
                            val dAiLosses       = mutableListOf<Pair<Card, CardAction>>()
                            val dPlayerOverdraw = mutableSetOf<String>()
                            val dAiTraps        = mutableListOf<Pair<Card, Boolean>>()
                            applyEffects(toDiscard.discardEffects, ai, player, allCards,
                                onTrap = { trap, isSelf -> dAiTraps.add(trap to !isSelf) },
                                onOpponentCardLost = { card, action -> dAiLosses.add(card to action) },
                                maxHandSize = old.aiMaxHand,
                                opponentMaxHandSize = old.playerMaxHand,
                                onOverdrawBurn = { burned, isSelf ->
                                    if (!isSelf) dPlayerOverdraw.add(burned.id)
                                    showOverdrawBurn(burned, isPlayer = !isSelf)
                                },
                                onSelfCardLost = { lostCard, action ->
                                    cardHistory.appendHistory(lostCard, action, isMine = false)
                                    addCardLog("AI", lostCard, action, isMe = false)
                                })
                            dAiLosses.forEach { (card, action) ->
                                recordOpponentLoss(card, action, selfInflicted = card.id in dPlayerOverdraw)
                            }
                            if (dAiTraps.isNotEmpty()) revealTraps(dAiTraps, player, ai, old, lead = 900L)
                            val midDiscard = old.copy(playerState = player.deepCopy(), aiState = ai.deepCopy(), activePlayer = ActivePlayer.AI)
                            midDiscard.checkWinCondition()?.let { result ->
                                scheduleGameEnd(result, midDiscard); return@launch
                            }
                        }
                        // Tah pokračuje (jako u hráče) – další zahození už tento tah ne.
                        // Vizuální mezistav + pauza, ať hráč zahozenou kartu stihne vidět.
                        aiDiscardUsed = true
                        gameState.value = old.copy(
                            playerState  = player.deepCopy(),
                            aiState      = ai.deepCopy(),
                            activePlayer = ActivePlayer.AI
                        )
                        gestures.clear()
                        afterEffects(AI_AFTER_FX_MS, AI_PAUSE_MS)
                    }
                }
            }

            // ── Kontrola výhry po tahu AI ─────────────────────────────────────
            // activePlayer = AI i v mezistavu, aby hráč nemohl kliknout v okně delay
            // a nespustil druhou souběžnou finishTurn coroutinu (primární příčina pádu).
            // deepCopy zajistí, že Compose vždy detekuje změnu (reference equality pro PlayerState).
            // Bez deepCopy by se stav nezobrazil správně pokud AI mutovala player/ai in-place
            // (např. AddToOpponentDeck – player.deck se změní, ale reference zůstane stejná).
            gestures.focus.value = null
            val playerSnap = player.deepCopy()
            val aiSnap     = ai.deepCopy()
            val s2 = old.copy(
                playerState  = playerSnap,
                aiState      = aiSnap,
                activePlayer = ActivePlayer.AI
            )
            s2.checkWinCondition()?.let { result ->
                scheduleGameEnd(result, s2); return@launch
            }

            // ── Mezistav: hráč chvíli vidí AI s méně kartami (po sehrání, před lízem) ──
            gameState.value = s2
            afterEffects(HANDOVER_MS, 350L)   // předání tahu až po poslední animaci

            // ── Konec kola: příprava hráčova tahu ────────────────────────────
            ai.expireAuras()       // konec tahu AI: aury „0“ dosloužily
            val playerAurasBefore = player.auras.map { it.copy() }
            val playerTicks = player.generateResources()
            if (playerTicks.isNotEmpty()) {
                // Nejdřív banner „Tvůj tah“, aury na něj plynule navážou, jak dozní
                playerTurnBanner.intValue++
                delay(TURN_BANNER_LEAD_MS)
                runAuraTicksSeq(playerTicks, player, ai, isPlayer = true, before = playerAurasBefore) {
                    s2.copy(playerState = player.deepCopy(), aiState = ai.deepCopy())
                }?.let { (result, st) -> scheduleGameEnd(result, st); return@launch }
            }
            val playerDrawN = (if (playerDrawsAtEnd) 1 else 0) + auraExtraDraw(playerTicks)   // + Hvězdná observatoř
            if (playerDrawN > 0 && (player.deck.isNotEmpty() || player.fatigueOn)) {
                // zvuk líznutí hraje animace příletu karty (HandPanel)
                val drawResult = player.drawCards(playerDrawN, old.playerMaxHand)
                drawResult.burned.forEach { b ->
                    cardHistory.appendHistory(b, CardAction.BURNED, isMine = true)
                    addCardLog("Hráč", b, CardAction.BURNED, isMe = true, overdraw = true)
                    // Overdraw: ukaž spálenou kartu v discard slotu (oranžový prstenec)
                    recordCard(b, CardAction.BURNED, isPlayer = true)
                }
                // activePlayer = AI (viz revealTraps): `old` je stav z HRÁČOVA tahu, jinak by se na tu
                // chvíli odemklo ovládání a hráč by zahrál kartu do stavu, který se vzápětí přepíše.
                if (drawResult.traps.isNotEmpty()) revealTraps(drawResult.traps.map { it to true }, player, ai, old)
            }
            // Quick draw: extra karta na hráčově prvním tahu (pokud AI šla první)
            if (!quickDrawUsed) {
                val actives = PlayerProfileManager.profile
                    ?.activeAbilities?.mapNotNull { PassiveAbility.fromId(it) } ?: emptyList()
                if (!tutorialActive.value && PassiveAbility.QUICK_DRAW in actives && player.deck.isNotEmpty()) {
                    quickDrawUsed = true
                    val qdr2 = player.drawCards(1, old.playerMaxHand)
                    qdr2.burned.forEach { b ->
                        cardHistory.appendHistory(b, CardAction.BURNED, isMine = true)
                        addCardLog("Hráč", b, CardAction.BURNED, isMe = true, overdraw = true)
                        recordCard(b, CardAction.BURNED, isPlayer = true)
                    }
                    // zvuk líznutí hraje animace příletu karty (HandPanel)
                }
            }

            transformShapeShifters(player.hand, allCards)
            // Zrcadlo + Klon: refresh vizuálu na začátku každého hráčova tahu
            updateMirrorCards(player.hand, ai.lastPlayedCard, allCards)
            updateCloneCards(player.hand, player.lastPlayedCard, allCards)

            // Speciální případ: obě strany nemají vůbec nic (ruka + balíček prázdné).
            // Stává se, když hráč zahodí poslední kartu a AI nemá nic.
            // Bez tohoto hlídání dostane hráč tah s prázdnou rukou a hrou nejde hnout.
            if (!player.fatigueOn && player.hand.isEmpty() && player.deck.isEmpty()
                && ai.hand.isEmpty()  && ai.deck.isEmpty())
            {
                val finalState = old.copy(
                    playerState  = player.deepCopy(),
                    aiState      = ai.deepCopy(),
                    currentTurn  = old.currentTurn + 1,
                    activePlayer = ActivePlayer.PLAYER
                )
                val result = finalState.resolveByHp()
                log.appendLog(ls.logBothNoCards)
                scheduleGameEnd(result, finalState)
                return@launch
            }

            // Reset per-card-played efektů – platí jen pro toto kolo
            player.drawCardOnPlay.clear();              ai.drawCardOnPlay.clear()
            player.gainResourcePerCardPlayed.clear();   ai.gainResourcePerCardPlayed.clear()
            player.gainCastlePerCardPlayed.clear();     ai.gainCastlePerCardPlayed.clear()
            player.cloneNextPlayed = null;              ai.cloneNextPlayed = null
            player.attackCardsThisTurn = 0;  ai.attackCardsThisTurn = 0
            player.nextCardIsCombo = false;  ai.nextCardIsCombo = false

            // Kontrola po lízu: balíčky mohly dojít právě teď
            val s3 = old.copy(
                playerState  = player.deepCopy(),
                aiState      = ai.deepCopy(),
                currentTurn  = old.currentTurn + 1,
                activePlayer = ActivePlayer.PLAYER
            )
            s3.checkWinCondition()?.let { result ->
                scheduleGameEnd(result, s3); return@launch
            }

            // Auto-pass: hráč nemá žádné karty (ruka + balíček prázdné) a nemůže nic dělat.
            // Po krátké pauze (aby hráč viděl stav) automaticky přeskočíme jeho tah.
            if (player.hand.isEmpty() && player.deck.isEmpty()) {
                // KRITICKÉ: nastav activePlayer = AI HNED, ne PLAYER jako v normální větvi níže.
                // endPlayerTurn()/waitTurn()/discardCard()/playCard() všechny kontrolují jen
                // "old.activePlayer == PLAYER" jako guard. Kdyby tu zůstal PLAYER (jak dřív),
                // hráč má ~1,3s okno (delay níže), kde může kliknout Wait/Ukončit tah a odpálit
                // DRUHOU souběžnou finishTurn korutinu vedle téhle čekající. Dvě souběžné AI
                // kola pak hrají "přes sebe" (nezávislé kopie stavu) – vypadá to jako AI hraje
                // opakovaně stejné karty a může to nezávisle 2× vyhodnotit konec hry různým
                // výsledkem (proto "prohra" zvuk, který se pak přepíše na finální "výhru").
                gameState.value = s3.copy(activePlayer = ActivePlayer.AI)
                delay(700L)
                log.appendLog(ls.logPlayerSkip)
                // Dokud hráč nemá ruku ani balíček, tento blok se volá znovu na konci
                // KAŽDÉHO dalšího AI kola (finishTurn → tenhle stejný auto-pass) – bez
                // pauzy tu na sebe kola nabalují prakticky bez přestávky a AI hraní
                // (často opakovaně stejné karty ze zbytku ruky) vypadá jako trhaný glitch.
                delay(600L)
                val autoPlayer = s3.playerState.deepCopy()
                val autoAi     = s3.aiState.deepCopy()
                finishTurn(s3, autoPlayer, autoAi, playerWaited = true)
            } else {
                gameState.value = s3
                // Roguelike snapshot: čistý bod „začátek hráčova tahu" (idle).
                snapshotRogueBattle("PLAYER_IDLE")
            }
        }
    }

    /**
     * Nastaví finální stav hry; až doběhne poslední animace, přehraje zvuk a odhalí game-over overlay.
     * Během prodlevy je [gameEndPending] = true → UI blokuje veškerý vstup.
     */
    private fun scheduleGameEnd(result: GameResult, snapshot: GameState) {
        // Dohráno, není co obnovovat. Výhra počká na připsání odměny: kdyby systém appku teď zabil,
        // hráč se vrátí před poslední tah místo toho, aby o výhru přišel.
        val saved = matchMode != null
        if (saved && !result.isPlayerWin()) MatchSaveManager.clear()
        matchMode = null
        // Ulož replay před koncem hry
        val profile = PlayerProfileManager.profile
        val opp     = activeCampaignOpponent.value
        ReplayManager.lastReplay = GameReplay(
            frames          = replayFrames.toList(),
            playerName      = profile?.name   ?: ls.logActorPlayer,
            playerAvatar    = profile?.avatar ?: "player_icon_1",
            opponentName    = opp?.name       ?: ls.enemy,
            opponentAvatar  = opp?.portrait   ?: randomEnemyAvatar(),
            result          = result,
            playerWinTarget = snapshot.playerWinTarget,
            aiWinTarget     = snapshot.aiWinTarget
        )
        gameState.value = snapshot
        gameEndPending.value = true
        gameEndJob?.cancel()
        gameEndJob = gameScope.launch(crashHandler) {
            kotlinx.coroutines.delay(1750L)
            BattleFxClock.awaitEnd()   // výsledek až po dopadu poslední karty
            if (result.isPlayerWin() && !LanguageManager.campaignStory(opp?.id.orEmpty())?.lines.isNullOrEmpty()) delay(BOSS_LAST_WORDS_MS)   // poslední slova bosse
            if (result.isPlayerWin()) SoundManager.playWin() else SoundManager.playLose()
            gameOver.value = result
            gameEndPending.value = false
            if (saved) { delay(600L); if (matchMode == null) MatchSaveManager.clear() }
        }
    }

    /** Karta ztracena hráčem kvůli efektu AI (BurnCard / StealCard). */
    /**
     * @param selfInflicted hráč si kartu přelízl sám (plná ruka při líznutí, které vyvolala
     *   soupeřova karta) – v logu je pak aktérem hráč, ne soupeř. Do „Spálené a ukradené"
     *   patří dál: přišel o ni kvůli soupeřově kartě.
     */
    private fun recordOpponentLoss(card: Card, action: CardAction, selfInflicted: Boolean = false) {
        cardHistory.appendHistory(card, action, isMine = true)
        val list = lostToOpponent.value.toMutableList()
        list.add(0, CardHistoryEntry(card, action, isMine = true))
        lostToOpponent.value = list
        if (selfInflicted) addCardLog("Hráč", card, action, isMe = true, overdraw = true)
        else               addCardLog("AI", card, action, isMe = false)
    }

    // addLog → log.appendLog() z GameLogManager.kt
    // addToHistory → cardHistory.appendHistory() z GameLogManager.kt

    /**
     * Po explozi pasti přidá do odkladiště [state] jednu kopii "Explodovaná bomba" (C38).
     * Vrátí instanci karty pro případné zalogování do card history, nebo null pokud C38 neexistuje.
     */
    /**
     * Lízla se past (TrapOnDraw) — efekt už proběhl v [PlayerState.drawCards].
     *
     * Navenek se hlásí POUZE exploze ("Explodovaná bomba", C38). Samotná
     * "Bomba" (C37) je jen placeholder v balíčku, aby ji šlo cíleně odstranit
     * (Likvidace) — jako událost se neukazuje. Dřív se logovaly obě, takže
     * jedno líznutí vypadalo jako dvě spálené karty.
     *
     * Skutečnou příčinu i dopad vysvětlí systémová hláška [trapLogMsg], která
     * pastí pojmenuje ("Lízl jsi Bombu — hrad −5").
     */
    /**
     * Odpálí líznuté pasti JEDNU PO DRUHÉ. [PlayerState.drawCards] ubere životy za všechny naráz,
     * proto se ve zobrazeném stavu zatím přičítají zpět a ubydou až s výbuchem té své.
     * Boolean u pasti = lízl ji hráč.
     */
    private suspend fun revealTraps(traps: List<Pair<Card, Boolean>>, player: PlayerState, ai: PlayerState, old: GameState, lead: Long = 0L) {
        fun dmg(t: Card) = (t.effects.filterIsInstance<CardEffect.TrapOnDraw>().firstOrNull()?.effect as? CardEffect.AttackCastle)?.amount ?: 0
        var mine = traps.filter { it.second }.sumOf { dmg(it.first) }
        var his  = traps.filter { !it.second }.sumOf { dmg(it.first) }
        fun emit() {
            gameState.value = old.copy(
                playerState  = player.deepCopy().also { it.castleHP += mine },
                aiState      = ai.deepCopy().also { it.castleHP += his },
                activePlayer = ActivePlayer.AI
            )
        }
        emit()
        if (lead > 0L) delay(lead)
        val fast = traps.count { it.first.isFatigue } > 1
        for ((trap, isPlayer) in traps) {
            if (trap.isFatigue) {
                // Hrad už padl dřívější Únavou z téhož lízání – další karta by jen zdržovala
                val shown = if (isPlayer) player.castleHP + mine else ai.castleHP + his
                if (shown > 0) {
                    fatigueDraw.value = FatigueDraw(dmg(trap), isPlayer, (fatigueDraw.value?.id ?: 0L) + 1L, fast)
                    SoundManager.playCardDraw()
                    delay(fatigueHitMs(fast))
                    BattleFxClock.awaitFatigue()
                }
                if (isPlayer) mine -= dmg(trap) else his -= dmg(trap)
                if (shown <= 0) continue
                log.appendLog(trapLogMsg(trap, isPlayer = isPlayer))
                emit()
                delay(fatigueAfterMs(fast))
                continue
            }
            if (isPlayer) mine -= dmg(trap) else his -= dmg(trap)
            reportTrap(trap, if (isPlayer) player else ai, isPlayer)
            emit()
            delay(TRAP_GAP_MS)
        }
    }
    /** Rozestup výbuchů – každý má svou animaci i číslo. */
    private val TRAP_GAP_MS = 1600L

    private fun reportTrap(trap: Card, state: PlayerState, isPlayer: Boolean) {
        val explosion = injectExplosionPlaceholder(state)
        if (explosion != null) {
            // recordCard = střed bojiště + zápis do historie
            recordCard(explosion, CardAction.BURNED, isPlayer = isPlayer)
            addCardLog(if (isPlayer) "Hráč" else "AI", explosion, CardAction.BURNED, isMe = isPlayer)
        }
        log.appendLog(trapLogMsg(trap, isPlayer = isPlayer))
    }

    private fun injectExplosionPlaceholder(state: PlayerState): Card? {
        val template = allCards.find { it.id == "C38" } ?: return null
        val instance = template.copy(id = "C38_${java.util.UUID.randomUUID()}", isGenerated = true)
        state.discardPile.add(instance)
        return instance
    }

    /** Sestaví log zprávu pro explozi pasti (TrapOnDraw). */
    private fun trapLogMsg(card: Card, isPlayer: Boolean): String {
        val who = if (isPlayer) ls.logTrapDrewYou else ls.logTrapDrewAi
        // 4. pád (akuzativ) jen pro češtinu; jinak lokalizovaný název karty
        val cardName = if (card.isFatigue) ls.fatigueAcc else if (ls.languageCode == "cs") (card.nameAccusative ?: card.displayName) else card.displayName
        val trap = card.effects.filterIsInstance<CardEffect.TrapOnDraw>().firstOrNull()
        val dmgDesc = when (val e = trap?.effect) {
            is CardEffect.AttackCastle -> "${ls.logTrapCastle} −${e.amount}"
            is CardEffect.AttackWall   -> "${ls.logTrapWall} −${e.amount}"
            is CardEffect.AttackPlayer -> "−${e.amount} ${ls.logTrapHp}"
            is CardEffect.BuildCastle  -> "${ls.logTrapCastle} +${e.amount}"
            else                       -> ls.logTrapTriggered
        }
        return "$who $cardName! $dmgDesc"
    }

    private fun addCardLog(
        actorName: String, card: Card, action: CardAction, isMe: Boolean,
        paidCost: Int? = null, asCombo: Boolean = false, overdraw: Boolean = false, note: String? = null
    ) {
        val turn = gameState.value.currentTurn
        log.value = (log.value + LogEntry.CardEvent(actorName, card, action, isMe, turn, paidCost, asCombo, overdraw, note)).takeLast(50)
        // Přelíznutí: miniatura shoří u balíčku jako po Likvidaci. U přelíznutí je isMe = majitel karty.
        if (overdraw && action == CardAction.BURNED)
            deckBurnLog.value = deckBurnLog.value + CardHistoryEntry(card, CardAction.BURNED, isMine = isMe)
    }

    /** Doplní výsledek k poslední zahrané kartě dané strany (Očista: kterou auru zrušila). */
    private fun noteLastPlay(isMe: Boolean, note: String) {
        val i = log.value.indexOfLast { it is LogEntry.CardEvent && it.action == CardAction.PLAYED && it.isMe == isMe }
        if (i < 0) return
        log.value = log.value.toMutableList().also { val e = it[i] as LogEntry.CardEvent; it[i] = e.copy(note = listOfNotNull(e.note, note).joinToString("\n")) }
    }

    /** Očista: které kletby na hrajícím zruší (před vyhodnocením karty). */
    private fun cleanseNote(card: Card, p: PlayerState): String? {
        if (card.fxSource().effects.none { it is CardEffect.CleanseCurses }) return null
        val names = p.auras.filter { it.kind in CURSE_AURAS }.mapNotNull { a -> AURA_SOURCE[a.kind]?.let { id -> LanguageManager.cardName(id, id) } }
        return if (names.isEmpty()) ls.logNoteNoCurse else ls.logNoteCleanse.format(names.joinToString(", "))
    }

    /** Nekromant: poškození podle odhazovacího balíčku (karta v něm už leží) – stejný vzorec jako GameLogic. */
    private fun necroNote(card: Card, p: PlayerState): String? {
        // Zrcadlo / Klon / Shapeshifter: efekty kopírované karty
        val fx = card.fxSource().effects.filterIsInstance<CardEffect.AttackPerDiscard>().firstOrNull() ?: return null
        return ls.logNoteDamage.format((fx.damage(p.discardPile.size) + p.attackBonus - p.damageMalus).coerceAtLeast(0))
    }

    /**
     * Ukáže ztracenou kartu uprostřed bojiště (prstenec + ikona podle akce).
     *
     * Na rozdíl od [recordCard] NEzapisuje do historie — tu už naplnily
     * onSelfCardLost / onOpponentCardLost v applyEffects, jinak by tam karta
     * byla dvakrát. Tohle je čistě zobrazení.
     */
    private fun showLostCard(card: Card, action: CardAction, isPlayer: Boolean) {
        lastCard.value         = card
        lastCardAction.value   = action
        lastCardIsPlayer.value = isPlayer
    }

    /** Přelíznutá karta ve středu bojiště s plamenem. */
    private fun showOverdrawBurn(card: Card, isPlayer: Boolean) =
        showLostCard(card, CardAction.BURNED, isPlayer)

    /** Postupné odhalování karet, o které soupeř přišel mým přičiněním. */
    private var oppLossRevealJob: Job? = null

    /** Rozestup mezi odhalovanými ztrátami soupeře i doba, po kterou drží ta poslední. */
    private val OPP_LOSS_REVEAL_MS = 700L

    /**
     * Náběh, než se ukáže první ztracená karta. Hráčova právě zahraná karta ještě
     * letí do slotu (FlightOverlay, ~300 ms) a musí být chvíli vidět – jinak ji
     * odhalení přebije dřív, než vůbec dopadne, a hráč nevidí, co zahrál.
     */
    private val OPP_LOSS_LEAD_IN_MS = 500L

    /**
     * Ukáže VŠECHNY karty, o které soupeř právě přišel — jednu po druhé.
     * Spálená knihovna pálí 2 karty, Prázdná mysl 3; kdyby se nastavovaly
     * v cyklu hned, hráč by uviděl jen tu poslední a nevěděl by, co soupeři
     * vlastně zničil.
     */
    private fun revealOpponentLosses(losses: List<Pair<Card, CardAction>>) {
        oppLossRevealJob?.cancel()
        if (losses.isEmpty()) return
        oppLossRevealJob = gameScope.launch(crashHandler) {
            delay(OPP_LOSS_LEAD_IN_MS)
            losses.forEachIndexed { i, (card, action) ->
                if (i > 0) delay(OPP_LOSS_REVEAL_MS)
                showLostCard(card, action, isPlayer = false)
            }
            // Podrž i tu poslední. Tah AI na tenhle job čeká (viz finishTurn),
            // jinak by zahraná karta AI přebila odhalení dřív, než ho hráč
            // stihne přečíst – u Krádeže osudu (2 karty naráz) to vypadalo,
            // že obě ukradené karty jen probliknou.
            delay(OPP_LOSS_REVEAL_MS)
        }
    }

    private fun recordCard(card: Card, action: CardAction, isPlayer: Boolean) {
        lastCard.value         = card
        lastCardAction.value   = action
        lastCardIsPlayer.value = isPlayer
        cardHistory.appendHistory(card, action, isMine = isPlayer)
    }

    /** Zaznamená kartu ztracenou z AI ruky – viz [aiHandLossLog]. */
    private fun recordAiHandLoss(card: Card, action: CardAction) {
        aiHandLossLog.value = aiHandLossLog.value + CardHistoryEntry(card, action, isMine = false)
    }

    /** Přidá snímek do replay záznamu aktuální hry. */
    private fun addReplayFrame(state: GameState, card: Card?, isPlayer: Boolean, action: CardAction) {
        replayFrames.add(ReplayFrame(
            state      = state.snapshot(),
            card       = card,
            isPlayer   = isPlayer,
            action     = action,
            turnNumber = state.currentTurn
        ))
    }

    fun restartGame(randomDeck: Boolean = false, superRandom: Boolean = false) {
        cancelGameJobs()   // i odchod do menu volá restartGame – stará hra nesmí dohrát na pozadí
        clearTutorial()
        matchMode = when { superRandom -> MatchMode.GAME_SUPER; randomDeck -> MatchMode.GAME_RANDOM; else -> MatchMode.GAME }
        matchInMemory = true
        if (masterAiPlays) viewModelScope.launch { AiSearch.warmUp(getApplication<Application>()) }
        gameEndJob?.cancel()
        gameEndPending.value    = false
        activeCampaignOpponent.value = null
        randomOpponentAvatar.value   = randomEnemyAvatar()
        battleBackgroundResId.value  = randomBattleBackground()
        // Náhodný vzhled soupeřova hradu/hradby – "Vlastní balíček" i "Super-random"
        // volají restartGame() (nikoli campaign), takže sem spadá vždy mimo kampaň.
        val castleSet = randomCastleSet()
        opponentCastleResId.value = castleSet.castleRes
        opponentWallResId.value   = castleSet.wallRes
        opponentCardBackResId.value = randomOpponentCardBackResId()
        gameOver.value          = null
        log.value               = emptyList()
        lastCard.value          = null
        lastCardAction.value    = CardAction.PLAYED
        lastCardIsPlayer.value  = true
        revealedAiCard.value    = null
        revealedAiCardIdx.value = null
        cardHistory.value       = emptyList()
        lostToOpponent.value    = emptyList()
        aiHandLossLog.value     = emptyList()
        isPlayerComboTurn.value = false
        playerDiscardUsed.value = false
        aiPassedEmpty.value     = false
        awaitingDecisionOverlay = false
        quickDrawUsed           = false
        // Zruš případně čekající Decision overlay ze staré hry (např. telefon se uspal
        // uprostřed výběru karty, uživatel spustil novou hru a stará Decision přežila).
        pendingDecision.value   = null
        decisionPlayer          = null
        decisionAi              = null
        decisionOld             = null
        decisionEffect          = null
        decisionIsCombo         = false
        decisionPendingDraws    = 0
        replayFrames.clear()
        gameState.value         = createInitialState(randomDeck, superRandom)
        isMulligan.value        = true
        mulliganSelected.value  = emptySet()
        logStartAbilities()
        snapshotRogueBattle("MULLIGAN")
    }

    /**
     * Na začátek logu vypíše pasivní schopnosti obou stran – každou zvlášť i s popisem,
     * aby bylo jasné, co dělají (dřív tu byly jen názvy AI schopností).
     */
    private fun logStartAbilities() {
        val profile = PlayerProfileManager.profile
        val playerAbilities = profile?.activeAbilities?.mapNotNull { PassiveAbility.fromId(it) } ?: emptyList()
        // V kampani portrét soupeře – jeho avatar bývá jen emoji; jinak ikona z top baru.
        val opponentAvatar = activeCampaignOpponent.value?.portrait
            ?: randomOpponentAvatar.value
        val playerAvatar = profile?.avatar ?: "player_icon_1"
        val entries = aiPassiveAbilities.value.map {
            LogEntry.AbilityEvent(it, actorName = "AI", isMe = false, ownerAvatar = opponentAvatar)
        } + playerAbilities.map {
            LogEntry.AbilityEvent(it, actorName = "Hráč", isMe = true, ownerAvatar = playerAvatar)
        }
        if (entries.isNotEmpty()) log.value = log.value + entries
    }

    /** Běží skriptovaný tutoriál (TutorialOverlay) – bitva proti prvnímu soupeři kampaně. */
    val tutorialActive = androidx.compose.runtime.mutableStateOf(false)

    /** Aktuální krok skriptu – index do [TUTORIAL_STEPS]. */
    val tutorialStep = androidx.compose.runtime.mutableStateOf(0)

    /** Karty, které má soupeř v tutoriálu zahrát, v pořadí (viz [tutorialAiChoice]). */
    private val tutorialAiQueue = ArrayDeque<String>()

    /** Co skript právě čeká; null = tutoriál neběží nebo už skončil → hra není omezená. */
    internal val tutorialExpect: TutExpect?
        get() = if (tutorialActive.value) TUTORIAL_STEPS.getOrNull(tutorialStep.value)?.expect else null

    /** Posun na další krok; po posledním kroku tutoriál končí. */
    fun tutorialNext() {
        if (!tutorialActive.value) return
        tutorialStep.value++
        if (tutorialStep.value >= TUTORIAL_STEPS.size) tutorialActive.value = false
    }

    /** True = skript čeká něco jiného než [action] a akci je třeba ignorovat. */
    private fun tutorialBlocks(action: TutExpect): Boolean {
        val expected = tutorialExpect ?: return false
        return expected != action
    }

    /** Hráč provedl [action]; pokud ji skript čekal, jde se na další krok. */
    private fun tutorialDid(action: TutExpect) {
        if (tutorialExpect == action) tutorialNext()
    }

    /**
     * Tah soupeře podle skriptu: další karta z fronty, pokud ji má v ruce a zaplatí ji.
     * null = skript už nic nechce (nebo tutoriál neběží) → rozhodne běžná AI.
     */
    private fun tutorialAiChoice(ai: PlayerState): AiAction? {
        if (!tutorialActive.value) return null
        val id   = tutorialAiQueue.firstOrNull() ?: return null
        val card = ai.hand.firstOrNull {
            it.baseId == id && (ai.resources[it.costType] ?: 0) >= it.effectiveCost
        } ?: return null
        tutorialAiQueue.removeFirst()
        return AiAction.Play(card)
    }

    /** Spustí tutoriál: první soupeř kampaně, pevný balíček [TUTORIAL_DECK], nápověda ve hře. */
    fun startTutorial() =
        startCampaignBattle(CampaignData.locations.first().opponents.first(), tutorial = true)

    fun endTutorial() { tutorialActive.value = false }

    /** Opuštěný tutoriál nesmí přetéct do běžné hry (nápověda a zámky kroků). */
    private fun clearTutorial() {
        tutorialActive.value = false
        tutorialStep.value   = 0
        tutorialAiQueue.clear()
    }

    /** Spustí bitvu v kampani proti danému soupeři. */
    fun startCampaignBattle(opponent: CampaignOpponent, tutorial: Boolean = false) {
        cancelGameJobs()
        matchMode = if (tutorial) null else MatchMode.CAMPAIGN   // tutoriál se neukládá (běží podle skriptu)
        matchInMemory = true
        tutorialActive.value = tutorial   // běžná bitva (i „Zkusit znovu") tutoriál vypne
        tutorialStep.value   = 0
        tutorialAiQueue.clear()
        if (tutorial) tutorialAiQueue.addAll(TUTORIAL_AI_ORDER)
        gameEndJob?.cancel()
        gameEndPending.value    = false
        activeCampaignOpponent.value = opponent
        opponentCardBackResId.value = R.drawable.card_back_frame
        battleBackgroundResId.value = campaignBattlefield(opponent.id)
        aiPassiveAbilities.value = emptyList()   // kampaňský soupeř má vlastní stats, ne náhodné pasivky
        gameOver.value          = null
        log.value               = emptyList()
        lastCard.value          = null
        lastCardAction.value    = CardAction.PLAYED
        lastCardIsPlayer.value  = true
        revealedAiCard.value    = null
        revealedAiCardIdx.value = null
        cardHistory.value       = emptyList()
        lostToOpponent.value    = emptyList()
        aiHandLossLog.value     = emptyList()
        isPlayerComboTurn.value = false
        playerDiscardUsed.value = false
        aiPassedEmpty.value     = false
        awaitingDecisionOverlay = false
        quickDrawUsed           = false
        pendingDecision.value   = null
        decisionPlayer          = null
        decisionAi              = null
        decisionOld             = null
        decisionEffect          = null
        decisionIsCombo         = false
        decisionPendingDraws    = 0
        replayFrames.clear()
        gameState.value         = createCampaignState(opponent)
        isMulligan.value        = true
        mulliganSelected.value  = emptySet()
        logStartAbilities()
        snapshotRogueBattle("MULLIGAN")
    }

    /** Sestaví GameState pro kampaňovou bitvu s konkrétním soupeřem. */
    private fun createCampaignState(opponent: CampaignOpponent): GameState {
        val activeDeck  = decks[activeDeckIndex.value]
        val playerCards = when {
            // Tutoriál nezávisí na hráčově balíčku – vždy stejné karty v pevném pořadí
            tutorialActive.value -> tutorialPlayerDeck(allCards)
            activeDeck.isValid   -> activeDeck.toCardList(allCards)
            else                 -> balancedDeck()
        }

        // ── Pasivní schopnosti hráče ──────────────────────────────────────────
        // V tutoriálu se neuplatní: skript počítá s přesnými surovinami a kartami.
        val actives = if (tutorialActive.value) emptyList() else PlayerProfileManager.profile
            ?.activeAbilities
            ?.mapNotNull { PassiveAbility.fromId(it) }
            ?: emptyList()

        val h = opponent.playerHandicap

        // ── Hráčův startovní stav ────────────────────────────────────────────
        val startCastle = 30 + (if (PassiveAbility.EXTRA_CASTLE in actives) 5 else 0) + h.extraCastle
        val startWall   = 15 + (if (PassiveAbility.EXTRA_WALL   in actives) 5 else 0) + h.extraWall
        val extraMagic  =      (if (PassiveAbility.EXTRA_MAGIC  in actives) 1 else 0) + h.extraMagic
        val extraAttack =      (if (PassiveAbility.EXTRA_ATTACK in actives) 1 else 0) + h.extraAttack
        val extraStones =      (if (PassiveAbility.EXTRA_STONES in actives) 1 else 0) + h.extraStones
        val extraChaos  =       if (PassiveAbility.EXTRA_CHAOS  in actives) 1 else 0

        // playerWinTarget: extra_castle pasiv přidá +5, pak se aplikuje nastavení ze soupeře
        val passiveCastleBonus = if (PassiveAbility.EXTRA_CASTLE    in actives) 5 else 0
        val playerWinTarget    = (opponent.winTarget + passiveCastleBonus).coerceAtMost(999)
        // aiWinTarget: iron_bastion pasiv přidá +5 na soupeřův cíl
        val aiWinTarget        = (opponent.aiWinTarget + if (PassiveAbility.IRON_BASTION in actives) 5 else 0).coerceAtMost(999)
        // playerMaxHand: extra_hand_card pasiv zvýší max. ruku na 8
        val playerMaxHand      = 7 + if (PassiveAbility.EXTRA_HAND_CARD in actives) 1 else 0

        val playerState = PlayerState(
            castleHP = startCastle.coerceAtLeast(5),
            wallHP   = startWall.coerceAtLeast(0)
        ).also {
            val finalMagic  = extraMagic.coerceAtLeast(0)
            val finalAttack = extraAttack.coerceAtLeast(0)
            // Tutoriál: +1 kámen na začátku, ať si hráč ve 2. kole dovolí Strážní oheň (aura) – viz TUTORIAL_EXTRA_STONES
            val finalStones = extraStones.coerceAtLeast(0) + if (tutorialActive.value) TUTORIAL_EXTRA_STONES else 0
            if (finalMagic  > 0) it.resources[ResourceType.MAGIC]  = finalMagic
            if (finalAttack > 0) it.resources[ResourceType.ATTACK] = finalAttack
            if (finalStones > 0) it.resources[ResourceType.STONES] = finalStones
            if (extraChaos  > 0) it.resources[ResourceType.CHAOS]  = extraChaos
            it.fatigueOn = true
            // Hráčovy extra/malus doly z handicapu
            // ?: 0, ne ?: 1 – mines mapa NEobsahuje CHAOS (nikdo s chaosovým dolem
            // nezačíná), takže fallback 1 by z "CHAOS to 1" udělal dva doly.
            for ((resType, delta) in h.extraMines) {
                it.mines[resType] = ((it.mines[resType] ?: 0) + delta).coerceAtLeast(0)
            }
            // Posila balíčku z pasivních schopností
            fun boostCards(filter: (Card) -> Boolean, count: Int): List<Card> =
                allCards.filter { filter(it) && !it.isPlaceholder }.shuffled().take(count)

            val deckBoost = buildList {
                if (PassiveAbility.BOOST_ATTACK in actives)
                    addAll(boostCards({ it.type == "Útok" }, 2))
                if (PassiveAbility.BOOST_BUILD  in actives)
                    addAll(boostCards({ it.type == "Stavba" }, 2))
                if (PassiveAbility.BOOST_MAGIC  in actives)
                    addAll(boostCards({ it.type == "Magie" }, 2))
                if (PassiveAbility.BOOST_CHAOS  in actives)
                    addAll(boostCards({ it.type == "Chaos" }, 2))
                if (PassiveAbility.BOOST_RANDOM in actives)
                    addAll(boostCards({ it.type != "Důl" }, 3))
            }

            val deckCards = (playerCards + deckBoost.map { c -> c.copy(isGenerated = true) }).withUniqueIds()
            // Tutoriál: balíček se nemíchá, skript ví, co hráč lízne
            it.deck.addAll(if (tutorialActive.value) deckCards else deckCards.shuffled())
            it.drawCards(opponent.playerStartHandSize.coerceIn(1, 7))
        }

        // ── AI stav ───────────────────────────────────────────────────────────
        val aiCards = opponent.deckCardCounts
            .flatMap { (id, count) ->
                val card = allCards.find { it.id == id } ?: return@flatMap emptyList()
                List(count) { card }
            }
            .withUniqueIds()
            .shuffled()
            .let { shuffled ->
                // Tutoriál: karty podle skriptu jdou navrch (= do úvodní ruky), zbytek zamíchaný
                if (!tutorialActive.value) shuffled
                else {
                    val scripted = TUTORIAL_AI_ORDER.mapNotNull { id -> allCards.find { it.id == id } }.withUniqueIds()
                    scripted + shuffled
                }
            }

        val aiState = PlayerState(
            castleHP = opponent.aiCastle,
            wallHP   = opponent.aiWall,
            maxWall  = opponent.aiMaxWall
        ).also {
            // ?: 0 – viz poznámka u handicapu hráče; CHAOS v mapě dolů chybí.
            for ((resType, bonus) in opponent.aiExtraMines) {
                it.mines[resType] = ((it.mines[resType] ?: 0) + bonus).coerceAtLeast(0)
            }
            if (opponent.aiStartMagic  > 0) it.resources[ResourceType.MAGIC]  = opponent.aiStartMagic
            if (opponent.aiStartAttack > 0) it.resources[ResourceType.ATTACK] = opponent.aiStartAttack
            if (opponent.aiStartStones > 0) it.resources[ResourceType.STONES] = opponent.aiStartStones
            it.nextPhase = opponent.phase2
            it.fatigueOn = true
            it.deck.addAll(aiCards)
            it.drawCards(opponent.aiStartHandSize.coerceIn(1, 10))
        }

        // Tutoriál: začíná vždy hráč. Když začíná AI, kola se počítají od 0 (viz createInitialState).
        val first = if (tutorialActive.value || Random.nextBoolean()) ActivePlayer.PLAYER else ActivePlayer.AI
        return GameState(
            playerState     = playerState,
            aiState         = aiState,
            activePlayer    = first,
            currentTurn     = if (first == ActivePlayer.AI) 0 else 1,
            playerWinTarget = playerWinTarget,
            aiWinTarget     = aiWinTarget,
            playerMaxHand   = playerMaxHand
        )
    }

    // ── Roguelike ───────────────────────────────────────────────────────────────
    var roguePhase   = androidx.compose.runtime.mutableStateOf<RoguePhase?>(null); private set
    var rogueRun     = androidx.compose.runtime.mutableStateOf<RogueRun?>(null);   private set
    var rogueVictory = androidx.compose.runtime.mutableStateOf(false);             private set
    /** Souhrn odměn skončeného runu pro obrazovku konce (null = run ještě neskončil). */
    var rogueEndReward = androidx.compose.runtime.mutableStateOf<RogueEndReward?>(null); private set
    /** Naposledy zvolená obtížnost – výchozí výběr v nabídce obtížností. */
    val rogueLastDifficulty: RogueDifficulty
        get() = RogueDifficulty.fromName(prefs.getString("rogue_difficulty", null))
            .takeIf { it.isUnlocked(PlayerProfileManager.rogueCleared()) } ?: RogueDifficulty.KNIGHT
    // Draft stav
    /** Sestavovaný roguelike balíček (deckbuilder). Compose ho pozoruje. */
    val rogueDraft = androidx.compose.runtime.mutableStateListOf<Card>()

    private fun loadRoguePresets() {
        roguePresets.forEachIndexed { i, preset ->
            val str = prefs.getString("rogue_preset_$i", "") ?: ""
            val counts = if (str.isNotEmpty()) {
                str.split(";").mapNotNull { entry ->
                    val parts = entry.split(":")
                    if (parts.size == 2) parts[0] to (parts[1].toIntOrNull() ?: return@mapNotNull null)
                    else null
                }.toMap()
            } else emptyMap()
            val name = withoutPresetEmoji(prefs.getString("rogue_preset_name_$i", preset.name) ?: preset.name)
            roguePresets[i] = preset.copy(name = name, cardCounts = counts)
        }
        rogueSlot.value = prefs.getInt("rogue_slot", 0).coerceIn(0, roguePresets.lastIndex)
    }

    /** Vybere roguelike balíček a postaví z něj [rogueDraft] (ten čte startRogueRun). */
    fun setRogueSlot(index: Int) {
        if (rogueSlot.value != index) prefs.edit().putInt("rogue_slot", index).apply()
        rogueSlot.value = index
        syncRogueDraft()
    }

    private fun syncRogueDraft() {
        rogueDraft.clear()
        roguePresets[rogueSlot.value].cardCounts.forEach { (baseId, count) ->
            val card = allCards.find { it.id == baseId } ?: return@forEach
            repeat(count) { rogueDraft.add(card) }
        }
    }

    /** Nastaví počet kopií karty v roguelike balíčku [slot] a hned ho uloží (jako setCardCount). */
    fun setRogueCardCount(slot: Int, cardId: String, count: Int) {
        val maxCopies = allCards.find { it.id == cardId }?.rarity?.maxCopies ?: 1
        val counts = roguePresets[slot].cardCounts.toMutableMap()
        if (count <= 0) counts.remove(cardId) else counts[cardId] = count.coerceAtMost(maxCopies)
        roguePresets[slot] = roguePresets[slot].copy(cardCounts = counts)
        prefs.edit()
            .putString("rogue_preset_$slot", counts.entries.joinToString(";") { "${it.key}:${it.value}" })
            .apply()
        if (slot == rogueSlot.value) syncRogueDraft()
    }

    fun renameRoguePreset(index: Int, name: String) {
        val trimmed = name.trim().take(20).ifEmpty { "Balíček ${index + 1}" }
        roguePresets[index] = roguePresets[index].copy(name = trimmed)
        prefs.edit().putString("rogue_preset_name_$index", trimmed).apply()
    }


    fun startRoguelike() {
        trimAllDecksToOwned()   // uložené roguelike balíčky bez rozebraných karet
        rogueDraft.clear()
        rogueRun.value     = null
        rogueVictory.value = false
        rogueEndReward.value = null
        roguePhase.value   = RoguePhase.DRAFT
    }

    /** Aktuálně utracené body rozpočtu (součet cen rarit v balíčku). */
    fun rogueBudgetSpent(): Int = rogueDraft.sumOf { RogueConfig.rarityBudgetCost(it.rarity) }


    /**
     * Spustí run z hotového balíčku (přesně DECK_SIZE karet, v rozpočtu, jen vlastněné kopie)
     * na obtížnosti [difficulty] – jen odemčené (zamčená se ignoruje).
     */
    fun startRogueRun(difficulty: RogueDifficulty) {
        if (!difficulty.isUnlocked(PlayerProfileManager.rogueCleared())) return
        val owned = rogueDraft.groupingBy { it.baseId }.eachCount().all { (id, n) ->
            val card = allCards.find { it.id == id } ?: return@all false
            n <= CardCollectionManager.usableCopies(card)
        }
        if (rogueDraft.size == RogueConfig.DECK_SIZE && rogueBudgetSpent() <= RogueConfig.BUDGET && owned) beginRogueRun(difficulty)
    }

    private fun beginRogueRun(difficulty: RogueDifficulty) {
        prefs.edit().putString("rogue_difficulty", difficulty.name).apply()
        rogueEndReward.value = null
        rogueRun.value = RogueRun(
            deck        = rogueDraft.toList(),
            maxCastle   = RogueConfig.START_MAX_CASTLE,
            hp          = RogueConfig.START_MAX_CASTLE,
            wall        = RogueConfig.START_WALL,
            battleIndex = 0,
            rerollsLeft = difficulty.rerolls,
            difficulty  = difficulty
        )
        startRogueBattle()
    }

    /** Připraví a spustí bitvu proti generovanému soupeři pro aktuální battleIndex. */
    private fun startRogueBattle() {
        cancelGameJobs()
        clearTutorial()
        matchMode = null
        val run   = rogueRun.value ?: return
        val (enemy, archetype) = generateRogueEnemy(run)
        rogueRun.value   = run.copy(enemy = enemy, lastArchetype = archetype)
        roguePhase.value = RoguePhase.BATTLE
        RogueSaveManager.clearBattle()   // čerstvá bitva → zahoď starý snapshot (nový vznikne po mulliganu)

        // Reset bojového stavu (zrcadlí startCampaignBattle)
        gameEndJob?.cancel()
        gameEndPending.value    = false
        activeCampaignOpponent.value = enemy       // → top bar ukáže jméno/avatar, potlačí obecný dialog
        // Roguelike soupeři jsou procedurální, ne vázaní na konkrétní kampaňovou lokaci → náhodné pozadí.
        battleBackgroundResId.value = randomBattleBackground()
        opponentCardBackResId.value = R.drawable.card_back_frame
        aiPassiveAbilities.value = emptyList()
        gameOver.value          = null
        log.value               = emptyList()
        lastCard.value          = null
        lastCardAction.value    = CardAction.PLAYED
        lastCardIsPlayer.value  = true
        revealedAiCard.value    = null
        revealedAiCardIdx.value = null
        cardHistory.value       = emptyList()
        lostToOpponent.value    = emptyList()
        aiHandLossLog.value     = emptyList()
        isPlayerComboTurn.value = false
        playerDiscardUsed.value = false
        aiPassedEmpty.value     = false
        awaitingDecisionOverlay = false
        quickDrawUsed           = false
        pendingDecision.value   = null
        decisionPlayer          = null
        decisionAi              = null
        decisionOld             = null
        decisionEffect          = null
        decisionIsCombo         = false
        decisionPendingDraws    = 0
        replayFrames.clear()
        gameState.value         = createRogueState(run, enemy)
        isMulligan.value        = true
        mulliganSelected.value  = emptySet()
        persistRogue()
        // Rozdanou ruku ulož hned: dřív vznikl první snapshot až po mulliganu, takže
        // vypnutí hry během mulliganu bitvu po zapnutí rozdalo znovu (nová ruka = zdarma
        // nový mulligan).
        snapshotRogueBattle("MULLIGAN")
    }

    /** Uloží aktuální stav runu na disk (přežije zabití procesu). */
    private fun persistRogue() {
        val run   = rogueRun.value   ?: return
        val phase = roguePhase.value ?: return
        RogueSaveManager.save(run, phase)
    }

    fun hasRogueSave(): Boolean = RogueSaveManager.hasSave()

    /** Rozehraný run (v paměti, jinak uložený na disku) pro stránku módu; null = žádný neběží. */
    fun ongoingRogueRun(): RogueRun? = when (roguePhase.value) {
        null                                  -> RogueSaveManager.load(allCards)?.run
        RoguePhase.BATTLE, RoguePhase.REWARD  -> rogueRun.value
        RoguePhase.DRAFT, RoguePhase.ENDED    -> null
    }

    /** Obnoví uložený run. REWARD → odměna; BATTLE → přesně obnovená bitva (fér). */
    fun resumeRoguelike() {
        cancelGameJobs()
        val saved = RogueSaveManager.load(allCards) ?: return
        rogueDraft.clear()
        rogueRun.value     = saved.run
        rogueVictory.value = false
        rogueEndReward.value = null
        if (saved.phase == RoguePhase.REWARD) {
            if (saved.run.rewardCards.isEmpty() && saved.run.rewardCardPicksLeft > 0) {
                val offers = RogueConfig.REWARD_CARD_OFFERS
                rogueRun.value = saved.run.copy(rewardCards = generateRogueRewardCards(saved.run, offers))
            }
            roguePhase.value = RoguePhase.REWARD
            return
        }
        // BATTLE: obnov přesný stav bitvy; jen když snapshot chybí NEBO je nekonzistentní
        // (např. hrad ≤ 0 – bitva už měla skončit dřív, než byl snapshot pořízen),
        // restartuj aktuální bitvu znovu (postup runu zůstává zachován).
        val battle = RogueSaveManager.loadBattle(allCards)
        val valid  = battle != null &&
            battle.game.playerState.castleHP > 0 &&
            battle.game.aiState.castleHP > 0
        if (valid) restoreRogueBattle(battle!!) else {
            RogueSaveManager.clearBattle()
            startRogueBattle()
        }
    }

    /** Uloží přesný stav rozehrané bitvy (jen ve fázi BATTLE, v čistém bodě tahu). */
    private fun snapshotRogueBattle(turnPhase: String, aiDraws: Boolean = true, playerDraws: Boolean = true, playerWaited: Boolean = false) {
        val rogue = roguePhase.value == RoguePhase.BATTLE
        if (!rogue && matchMode == null) return
        val enemy = if (rogue) rogueRun.value?.enemy else null
        val save = RogueBattleSave(
            turnPhase        = turnPhase,
            game             = gameState.value,
            quickDrawUsed    = quickDrawUsed,
            aiDrawsAtStart   = aiDraws,
            playerDrawsAtEnd = playerDraws,
            playerWaited     = playerWaited,
            lastCard         = lastCard.value,
            lastCardAction   = lastCardAction.value,
            lastCardByPlayer = lastCardIsPlayer.value,
            enemyName        = enemy?.name   ?: "Soupeř",
            enemyAvatar      = enemy?.avatar ?: "enemy_icon_1",
            comboTurn        = isPlayerComboTurn.value,
            discardUsed      = playerDiscardUsed.value
        )
        val json = RogueBattleCodec.toJson(save)
        if (rogue) RogueSaveManager.saveBattle(json) else saveMatch(json)
    }

    // ── Rozehraná offline hra (přežije zabití procesu) ─────────────────────────
    /** Co se právě hraje mimo roguelike; null = nic, tutoriál nebo dohráno. */
    private var matchMode: MatchMode? = null
    /** Je v paměti rozehraná nebo dohraná hra, kterou má GameScreen ukazovat? */
    var matchInMemory = false
        private set

    private fun resName(id: Int) = runCatching { getApplication<Application>().resources.getResourceEntryName(id) }.getOrDefault("")
    @android.annotation.SuppressLint("DiscouragedApi")
    private fun resId(name: String, fallback: Int): Int {
        if (name.isEmpty()) return fallback
        val app = getApplication<Application>()
        return app.resources.getIdentifier(name, "drawable", app.packageName).takeIf { it != 0 } ?: fallback
    }

    private fun saveMatch(battle: String) {
        val mode = matchMode ?: return
        MatchSaveManager.save(MatchSave(
            mode       = mode,
            battle     = battle,
            opponentId = if (mode == MatchMode.CAMPAIGN) activeCampaignOpponent.value?.id else null,
            avatar     = randomOpponentAvatar.value,
            passives   = aiPassiveAbilities.value.map { it.id },
            background = resName(battleBackgroundResId.value),
            castle     = resName(opponentCastleResId.value),
            wall       = resName(opponentWallResId.value),
            cardBack   = resName(opponentCardBackResId.value)
        ))
    }

    /** Hráč hru opustil (menu) – nic k obnově. */
    fun endMatch() {
        matchMode = null
        matchInMemory = false
        MatchSaveManager.clear()
    }

    /**
     * Uspání / odchod z aplikace uprostřed mého tahu: ulož i to, co jsem v tahu už zahrál.
     * Jen v klidu (žádné rozhodnutí, lízání ani konec hry) – jinak platí poslední čistý bod.
     */
    fun snapshotOnPause() {
        if (matchMode == null && roguePhase.value != RoguePhase.BATTLE) return
        val g = gameState.value
        val idle = g.activePlayer == ActivePlayer.PLAYER && !isMulligan.value &&
            pendingDecision.value == null && !awaitingDecisionOverlay && playQueue.value.isEmpty() &&
            gameOver.value == null && !gameEndPending.value &&
            g.playerState.castleHP > 0 && g.aiState.castleHP > 0
        if (idle) snapshotRogueBattle("PLAYER_IDLE")
    }

    private class LoadedMatch(val save: MatchSave, val battle: RogueBattleSave, val opponent: CampaignOpponent?)

    /** Uložená hra připravená k obnově; poškozenou zahodí (důvod zapíše do logu) a vrátí null. */
    private fun loadMatch(): LoadedMatch? {
        if (!MatchSaveManager.hasSave()) return null
        val m   = MatchSaveManager.load()
        val b   = m?.let { RogueBattleCodec.fromJson(it.battle, allCards) }
        val opp = m?.opponentId?.let { id -> CampaignData.locations.flatMap { it.opponents }.firstOrNull { it.id == id } }
        val problem = when {
            m == null                                     -> "nečitelný záznam"
            b == null                                     -> "nečitelná bitva (${m.mode})"
            b.game.playerState.castleHP <= 0 ||
                b.game.aiState.castleHP <= 0              -> "hrad na nule (${m.mode}, ${b.turnPhase})"
            m.mode == MatchMode.CAMPAIGN && opp == null   -> "neznámý soupeř ${m.opponentId}"
            else                                          -> return LoadedMatch(m, b, opp)
        }
        Log.w("MatchSave", "Rozehraná hra nejde obnovit: $problem")
        MatchSaveManager.clear()
        return null
    }

    /** Má smysl nabízet pokračování? Nabídka, která by pak nic neobnovila, se vůbec neukáže. */
    fun canRestoreMatch(): Boolean = loadMatch() != null

    /** Obnoví hru z disku. Vrací její druh, nebo null, když není co obnovit. */
    fun restoreMatch(): MatchMode? {
        val loaded = loadMatch() ?: return null
        val m = loaded.save; val b = loaded.battle; val opp = loaded.opponent
        cancelGameJobs()
        tutorialActive.value = false
        matchMode     = m.mode
        matchInMemory = true
        activeCampaignOpponent.value = opp
        randomOpponentAvatar.value   = m.avatar
        battleBackgroundResId.value  = resId(m.background, R.drawable.castle_background)
        opponentCastleResId.value    = resId(m.castle, R.drawable.castle_player)
        opponentWallResId.value      = resId(m.wall, R.drawable.wall_player2)
        opponentCardBackResId.value  = resId(m.cardBack, R.drawable.card_back_frame)
        aiPassiveAbilities.value     = m.passives.mapNotNull { PassiveAbility.fromId(it) }
        applyBattleSave(b)
        return m.mode
    }

    /** Lokace kampaně, do které patří právě hraný soupeř (návrat z obnovené bitvy). */
    fun activeCampaignLocation(): CampaignLocation? =
        activeCampaignOpponent.value?.let { o -> CampaignData.locations.firstOrNull { l -> l.opponents.any { it.id == o.id } } }

    /** Obnoví bitvu ze snapshotu – přesně tam, kde skončila. */
    private fun restoreRogueBattle(b: RogueBattleSave) {
        val run = rogueRun.value ?: return
        // Soupeř jen pro top bar + budoucí snapshoty (jméno/avatar ze snapshotu;
        // skutečný herní stav – deck/staty – je v b.game.aiState, ne tady).
        // Uloženo i zpět do rogueRun.enemy, aby další snapshotRogueBattle() v tomto
        // běhu (další hráčova akce) mělo odkud vzít jméno/avatar – jinak by po
        // obnově druhý snapshot spadl na fallback "Soupeř".
        val enemyShell = generateRogueEnemy(run).first.copy(
            name = b.enemyName, avatar = b.enemyAvatar, description = run.lastArchetype?.enemyDescription().orEmpty()
        )
        activeCampaignOpponent.value = enemyShell
        rogueRun.value   = run.copy(enemy = enemyShell)
        aiPassiveAbilities.value = emptyList()
        roguePhase.value = RoguePhase.BATTLE
        applyBattleSave(b)
    }

    /** Nastaví herní stav ze snapshotu a pokračuje tam, kde skončil (roguelike i běžná hra). */
    private fun applyBattleSave(b: RogueBattleSave) {
        gameEndJob?.cancel(); gameEndPending.value = false
        gameOver.value          = null
        isMulligan.value        = false
        mulliganSelected.value  = emptySet()
        isPlayerComboTurn.value = b.comboTurn
        playerDiscardUsed.value = b.discardUsed
        aiPassedEmpty.value     = false
        awaitingDecisionOverlay = false
        quickDrawUsed           = b.quickDrawUsed
        pendingDecision.value   = null
        decisionPlayer = null; decisionAi = null; decisionOld = null
        decisionEffect = null; decisionIsCombo = false; decisionPendingDraws = 0
        revealedAiCard.value = null; revealedAiCardIdx.value = null
        cardHistory.value = emptyList(); lostToOpponent.value = emptyList(); aiHandLossLog.value = emptyList()
        log.value = emptyList(); replayFrames.clear()
        lastCard.value         = b.lastCard
        lastCardAction.value   = b.lastCardAction
        lastCardIsPlayer.value = b.lastCardByPlayer

        // Obnov morph vzhled (Zrcadlo/Klon/Shapeshifter) z lastPlayedCard
        val g = b.game
        transformShapeShifters(g.playerState.hand, allCards)
        updateMirrorCards(g.playerState.hand, g.aiState.lastPlayedCard, allCards)
        updateCloneCards(g.playerState.hand, g.playerState.lastPlayedCard, allCards)
        transformShapeShifters(g.aiState.hand, allCards)
        updateMirrorCards(g.aiState.hand, g.playerState.lastPlayedCard, allCards)
        updateCloneCards(g.aiState.hand, g.aiState.lastPlayedCard, allCards)

        riseShown = g.aiState.risen
        gameState.value = g

        if (b.turnPhase == "MULLIGAN") {
            // Rozdaná ruka čeká na mulligan → stejný mulligan znovu, ne nové rozdání
            isMulligan.value = true
            return
        }
        if (b.turnPhase == "MULLIGAN_DONE") {
            // Mulligan už proběhl (výměna nebo bez výměny) → rovnou první tah, jako finishMulligan()
            afterMulligan(startDelayMs = 0L)
            return
        }
        if (b.turnPhase == "AI_TURN") {
            // Pokračuj tahem AI (znovu se rozehraje – reziduum "AI re-roll")
            finishTurn(g, g.playerState.deepCopy(), g.aiState.deepCopy(),
                       aiDrawsAtStart = b.aiDrawsAtStart, playerDrawsAtEnd = b.playerDrawsAtEnd, playerWaited = b.playerWaited)
        }
        // PLAYER_IDLE → čeká na vstup hráče
    }

    /** GameState pro roguelike bitvu: hráč startuje s aktuálním run HP + run balíčkem. */
    private fun createRogueState(run: RogueRun, enemy: CampaignOpponent): GameState {
        val playerCards = run.deck.withUniqueIds().shuffled()
        val playerState = PlayerState(
            castleHP = run.hp.coerceAtLeast(1),
            wallHP   = run.wall.coerceAtLeast(0)     // hradby = run stat (reset každou bitvu)
        ).also {
            for ((t, d) in run.bonusMines) it.mines[t] = ((it.mines[t] ?: 0) + d).coerceAtLeast(0)
            it.fatigueOn = true
            it.deck.addAll(playerCards)
            it.drawCards(4)
        }

        val aiCards = enemy.deckCardCounts.flatMap { (id, count) ->
            val c = allCards.find { it.id == id } ?: return@flatMap emptyList()
            List(count) { c }
        }.withUniqueIds().shuffled()

        val aiState = PlayerState(castleHP = enemy.aiCastle, wallHP = enemy.aiWall).also {
            it.fatigueOn = true
            for ((t, b) in enemy.aiExtraMines) it.mines[t] = ((it.mines[t] ?: 0) + b).coerceAtLeast(0)
            if (enemy.aiStartMagic  > 0) it.resources[ResourceType.MAGIC]  = enemy.aiStartMagic
            if (enemy.aiStartAttack > 0) it.resources[ResourceType.ATTACK] = enemy.aiStartAttack
            if (enemy.aiStartStones > 0) it.resources[ResourceType.STONES] = enemy.aiStartStones
            it.deck.addAll(aiCards)
            it.drawCards(enemy.aiStartHandSize.coerceIn(1, 10))
        }

        val first = if (Random.nextBoolean()) ActivePlayer.PLAYER else ActivePlayer.AI
        return GameState(
            playerState     = playerState,
            aiState         = aiState,
            activePlayer    = first,
            currentTurn     = if (first == ActivePlayer.AI) 0 else 1,
            playerWinTarget = enemy.winTarget,
            aiWinTarget     = enemy.aiWinTarget,
            playerMaxHand   = 7
        )
    }

    /** Volá se z onGameEnd v roguelike bitvě. */
    fun onRogueBattleEnd(win: Boolean) {
        val run = rogueRun.value ?: return
        RogueSaveManager.clearBattle()   // bitva skončila → snapshot už neplatí
        val diff = run.difficulty
        if (!win) {
            // Zlaťáky za bosse už jsou připsané – souhrn je jen ukáže
            rogueEndReward.value = RogueEndReward(gold = run.goldEarned)
            rogueVictory.value = false
            roguePhase.value   = RoguePhase.ENDED
            persistRogue()   // ENDED → save() smaže uložený run
            return
        }
        // Zastropování HP: přenes koncový hrad, cap na maxCastle, + léčení podle obtížnosti
        val endCastle = gameState.value.playerState.castleHP
        val newHp     = (minOf(run.maxCastle, endCastle) + diff.healOnWin)
                            .coerceIn(1, run.maxCastle)
        val nextIndex = run.battleIndex + 1

        if (nextIndex >= RogueConfig.TOTAL_BATTLES) {
            // Dokončený run: zlaťáky, balíčky a XP; první dokončení obtížnosti dá balíčky navíc
            // a odemkne další obtížnost. Připisuje se hned (save se při ENDED maže).
            val clearedBefore = PlayerProfileManager.rogueCleared()
            val firstClear    = diff.name !in clearedBefore
            val bonusPacks    = if (firstClear) diff.firstClearPacks else 0
            val packs         = diff.finalPacks + bonusPacks
            PlayerProfileManager.grantRogueReward(gold = diff.finalGold, packs = packs, xp = diff.finalXp, cleared = diff)
            rogueEndReward.value = RogueEndReward(
                gold            = run.goldEarned + diff.finalGold,
                packs           = packs,
                xp              = diff.finalXp,
                firstClearPacks = bonusPacks,
                unlocked        = diff.unlocks?.takeIf { !it.isUnlocked(clearedBefore) }
            )
            rogueRun.value     = run.copy(hp = newHp, battleIndex = nextIndex, enemy = null,
                                          goldEarned = run.goldEarned + diff.finalGold)
            rogueVictory.value = true
            roguePhase.value   = RoguePhase.ENDED
            persistRogue()
            return
        }
        val wasBoss = run.isBoss   // musí se přečíst PŘED battleIndex++ (run.isBoss se počítá z aktuálního indexu)
        // Boss aktu: zlaťáky hned na účet (prohra v dalším aktu je už nevezme)
        val bossGold = if (wasBoss) diff.actBossGold(run.act) else 0
        if (bossGold > 0) PlayerProfileManager.grantRogueReward(gold = bossGold, packs = 0, xp = 0)
        rogueRun.value   = run.copy(
            hp = newHp, battleIndex = nextIndex, enemy = null, goldEarned = run.goldEarned + bossGold,
            rewardCards = generateRogueRewardCards(
                run, RogueConfig.REWARD_CARD_OFFERS
            ),
            rewardCardPicksLeft  = if (wasBoss) RogueConfig.REWARD_CARD_PICKS_BOSS else RogueConfig.REWARD_CARD_PICKS,
            rewardBonusAvailable = wasBoss
        )
        roguePhase.value = RoguePhase.REWARD
        persistRogue()
    }

    /**
     * Kartové nabídky do odměny – z HRÁČOVY KOLEKCE, respektuje vlastněné kopie.
     * Přednostně jen Rare+ (odměna má být citelný skok síly), Common jen jako
     * záchranná síť, kdyby hráč měl vykoupené skoro všechny Rare+ karty.
     */
    private fun generateRogueRewardCards(run: RogueRun, offerCount: Int): List<Card> {
        val counts = run.deck.groupingBy { it.baseId }.eachCount()
        fun poolFrom(minRarity: Rarity) = allCards.filter {
            val owned = CardCollectionManager.usableCopies(it)
            !it.isPlaceholder && !it.isGenerated && owned > 0 &&
            (counts[it.baseId] ?: 0) < owned && it.rarity >= minRarity
        }
        val rarePlus = poolFrom(Rarity.RARE)
        val pool = if (rarePlus.size >= offerCount) rarePlus else poolFrom(Rarity.COMMON)
        return pool.shuffled().take(offerCount)
    }

    /**
     * Povinný krok odměny: vybere 1 z nabízených karet. NELZE přeskočit – dokud
     * [RogueRun.rewardCardPicksLeft] neklesne na 0, hra nejde dál. Teprve pak
     * (jen po bossovi) přijde volitelný bonus, jinak rovnou další bitva.
     * Po každém výběru se nabídka celá OBNOVÍ (ne jen zmizí vybraná karta) –
     * další pick tak vidí čerstvý náhodný výběr, ne zbytek toho původního.
     */
    fun pickRewardCard(card: Card) {
        val run = rogueRun.value ?: return
        if (run.rewardCardPicksLeft <= 0) return
        val picksLeft = run.rewardCardPicksLeft - 1
        val updated = run.copy(deck = run.deck + card, rewardCardPicksLeft = picksLeft)
        if (picksLeft <= 0 && !updated.rewardBonusAvailable) {
            rogueRun.value = updated.copy(rewardCards = emptyList())
            startRogueBattle()
        } else {
            val offerCount = RogueConfig.REWARD_CARD_OFFERS
            rogueRun.value = updated.copy(rewardCards = generateRogueRewardCards(updated, offerCount))
            persistRogue()
        }
    }

    /** Zahodí aktuální nabídku a vylosuje novou – stojí 1 z omezené zásoby rerollů na CELÝ run. */
    fun rerollRewardCards() {
        val run = rogueRun.value ?: return
        if (run.rewardCardPicksLeft <= 0 || run.rerollsLeft <= 0) return
        val offerCount = RogueConfig.REWARD_CARD_OFFERS
        rogueRun.value = run.copy(
            rewardCards = generateRogueRewardCards(run, offerCount),
            rerollsLeft = run.rerollsLeft - 1
        )
        persistRogue()
    }

    /** Volitelný bonus navíc – jen po zabití bosse a jen když jsou povinné karty už vybrané. */
    fun pickRewardBonus(reward: RogueReward) {
        val run = rogueRun.value ?: return
        if (!run.rewardBonusAvailable || run.rewardCardPicksLeft > 0) return
        val updated = when (reward) {
            RogueReward.MaxCastle -> run.copy(
                maxCastle = run.maxCastle + RogueConfig.REWARD_MAX_CASTLE,
                hp        = run.hp + RogueConfig.REWARD_MAX_CASTLE
            )
            RogueReward.Wall      -> run.copy(wall = run.wall + RogueConfig.REWARD_WALL)
            RogueReward.Repair    -> run.copy(
                hp = (run.hp + RogueConfig.REWARD_REPAIR).coerceAtMost(run.maxCastle)
            )
            is RogueReward.Mine   -> run.copy(
                bonusMines = run.bonusMines +
                    (reward.type to ((run.bonusMines[reward.type] ?: 0) + 1))
            )
        }
        rogueRun.value = updated.copy(rewardBonusAvailable = false, rewardCards = emptyList())
        startRogueBattle()
    }

    /** Přeskočí jen bonus (povinné karty už musí být hotové – jinak no-op). */
    fun skipRewardBonus() {
        val run = rogueRun.value ?: return
        if (run.rewardCardPicksLeft > 0) return
        rogueRun.value = run.copy(rewardBonusAvailable = false, rewardCards = emptyList())
        startRogueBattle()
    }

    fun exitRoguelike() {
        cancelGameJobs()
        roguePhase.value = null
        rogueRun.value   = null
        rogueEndReward.value = null
        rogueDraft.clear()
        activeCampaignOpponent.value = null
        RogueSaveManager.clear()
    }

    // ── Generování soupeře podle hloubky ────────────────────────────────────────
    /**
     * Soupeř pro aktuální bitvu runu a jeho archetyp. Balíček i staty počítá
     * [RogueEnemyGen] (kvalita balíčku roste po bitvách, obtížnost ji posouvá);
     * archetyp se nikdy neopakuje dvakrát za sebou.
     * Cíl výhry stavbou viz [RogueEnemyGen.winTarget].
     */
    private fun generateRogueEnemy(run: RogueRun): Pair<CampaignOpponent, RogueArchetype> {
        val battleIndex = run.battleIndex
        val act       = run.act
        val isBoss    = run.isBoss
        val diff      = run.difficulty
        val winTarget = RogueEnemyGen.winTarget(run.maxCastle)
        val q         = RogueEnemyGen.quality(battleIndex, isBoss, diff)
        val archetype = RogueEnemyGen.pickArchetype(q, avoid = run.lastArchetype)
        val st        = RogueEnemyGen.stats(battleIndex, diff)
        val baseName  = archetype.enemyName(act)

        val castleSet = randomCastleSet()
        return CampaignOpponent(
            id             = "rogue_$battleIndex",
            name           = if (isBoss) "$baseName ★" else baseName,
            title          = RogueConfig.ACT_TITLES.getOrElse(act) { "" },
            avatar         = randomEnemyAvatar(),
            description    = archetype.enemyDescription(),
            isBoss         = isBoss,
            aiCastle       = st.castle,
            aiWall         = st.wall,
            // Roguelike soupeři jsou procedurální, ne vázaní na konkrétní lokaci → náhodný skin
            // (bez toho by defaultovali na castle_player/wall_player, viz aiCastleSkin výchozí hodnota).
            aiCastleSkin   = castleSet.castle,
            aiWallSkin     = castleSet.wall,
            aiStartMagic   = st.startMagic,
            aiStartAttack  = st.startAttack,
            aiStartStones  = st.startStones,
            aiExtraMines   = st.extraMines,
            deckCardCounts = RogueEnemyGen.buildDeck(archetype, q, allCards, size = RogueEnemyGen.deckSize(run.deck.size)),
            winTarget      = winTarget,
            aiWinTarget    = winTarget,
            aiStartHandSize = st.handSize,
            playerStartHandSize = 4
        ) to archetype
    }

    private fun playSoundForCard(card: Card) = playSoundForCardGlobal(card)
}

/**
 * Určí zvuk karty BEZ přehrání: explicitní card.sound, jinak auto-detekce z efektů.
 * Používá se i k „zapečení" zvuku zdrojové karty do Klonu/Zrcadla (jejich vlastní
 * efekty [Clone]/[Mirror] by se auto-detekcí vyhodnotily na generický zvuk).
 */
fun detectCardSound(card: Card): CardSound {
    card.sound?.let { return it }
    fun CardEffect.flatten(): List<CardEffect> =
        if (this is CardEffect.ConditionalEffect) listOf(this) + effect.flatten()
        else listOf(this)
    val allEffects = card.effects.flatMap { it.flatten() }
    val hasMineDestroy = allEffects.any { it is CardEffect.DestroyMine }
    val hasAttack = allEffects.any { e ->
        e is CardEffect.AttackPlayer        || e is CardEffect.AttackCastle  ||
        e is CardEffect.AttackWall          || e is CardEffect.StealResource ||
        e is CardEffect.DrainResource       || (e is CardEffect.AddAura && e.kind in MINE_BLOCK_AURAS) ||
        e is CardEffect.BurnCard            || e is CardEffect.StealCard     ||
        e is CardEffect.StealCastle         ||
        e is CardEffect.XScaledAttackPlayer || e is CardEffect.XScaledAttackCastle
    }
    val hasBuild = allEffects.any { e ->
        e is CardEffect.BuildCastle || e is CardEffect.BuildWall ||
        e is CardEffect.AddMine     || e is CardEffect.XScaledBuildCastle ||
        e is CardEffect.ConvertWallToCastle || e is CardEffect.ResetCastleWall
    }
    val hasResource = allEffects.any { e ->
        e is CardEffect.AddResource        || e is CardEffect.AddResourceDelayed ||
        e is CardEffect.AddCardsToDeck     || e is CardEffect.XScaledDualResource ||
        e is CardEffect.DrawCard
    }
    return when {
        hasMineDestroy -> CardSound.MINE_DESTROY
        hasAttack      -> CardSound.ATTACK
        hasBuild       -> CardSound.BUILD
        hasResource    -> CardSound.RESOURCE
        else           -> CardSound.CARD_PLAY
    }
}

/**
 * Top-level funkce pro přehrání zvuku karty – sdílena mezi offline i online hrou.
 * Priorita: soundResId > card.sound > auto-detekce z efektů.
 */
fun playSoundForCardGlobal(card: Card) {
    if (CardSoundSync.take(card)) return   // pustí bojiště ve chvíli výstřelu / úderu
    if (card.soundResId != null) {
        SoundManager.playCustom(card.soundResId)
        return
    }
    when (detectCardSound(card)) {
        CardSound.ATTACK       -> SoundManager.playAttack()
        CardSound.MINE_DESTROY -> SoundManager.playMineDestroy()
        CardSound.BUILD        -> SoundManager.playBuild()
        CardSound.RESOURCE     -> SoundManager.playResource()
        CardSound.DRAW         -> SoundManager.playCardDraw()
        CardSound.CARD_PLAY    -> SoundManager.playCardPlay()
    }
}

// Extension pro čitelné názvy zdrojů v logu
val ResourceType.label get() = when (this) {
    ResourceType.MAGIC  -> "magie"
    ResourceType.ATTACK -> "útoku"
    ResourceType.STONES -> "kamene"
    ResourceType.CHAOS  -> "chaosu"
}
