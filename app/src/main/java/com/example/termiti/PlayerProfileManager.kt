package com.example.termiti

import android.content.Context
import android.content.SharedPreferences
import kotlinx.serialization.json.Json

/**
 * Správa hráčského profilu – čtení, ukládání, odměňování.
 * Singleton; inicializuj přes [init] v MainActivity.
 */
object PlayerProfileManager {

    private const val PREFS_NAME = "termiti_profile"
    private const val KEY_PROFILE = "profile_json"

    private var prefs: SharedPreferences? = null
    private var _profile: PlayerProfile? = null

    // ── Inicializace ─────────────────────────────────────────────────────────

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _profile = loadFromPrefs()
    }

    /** True pokud ještě nebyl vytvořen žádný profil (první spuštění). */
    fun isFirstLaunch(): Boolean = _profile == null

    /** Aktuální profil – null před [init] nebo při prvním spuštění. */
    val profile: PlayerProfile? get() = _profile

    // ── Vytvoření / uložení ──────────────────────────────────────────────────

    /** Vytvoří nový profil se zadaným jménem a uloží ho. */
    fun createProfile(name: String) {
        save(PlayerProfile(name = name.trim(), gold = 500))
    }

    fun save(profile: PlayerProfile) {
        _profile = profile
        prefs?.edit()?.putString(KEY_PROFILE, toJson(profile))?.apply()
    }

    /** Pravidla pro přezdívku – stejná při založení profilu i při změně. */
    val NAME_LENGTH = 2..16

    fun rename(name: String): Boolean {
        val p = _profile ?: return false
        val n = name.trim()
        if (n.length !in NAME_LENGTH) return false
        if (n != p.name) save(p.copy(name = n))
        return true
    }

    // ── Odměny ───────────────────────────────────────────────────────────────

    /**
     * Přidá XP, zlato a drahokamy.
     * Automaticky provede level-up (i vícenásobný).
     * Vrátí aktualizovaný profil.
     */
    fun addRewards(xp: Int, gold: Int, gems: Int): PlayerProfile {
        var p = _profile ?: return PlayerProfile("?")
        p = p.copy(gold = p.gold + gold, gems = p.gems + gems, totalGames = p.totalGames)
        p = applyXp(p, xp)
        save(p)
        return p
    }

    /**
     * Odměna z roguelike: zlaťáky, neotevřené balíčky a XP. S [cleared] zapíše dokončení
     * runu na té obtížnosti; vrací true, když je to PRVNÍ dokončení (bonus za první průchod
     * si volající připočte do [packs] předem – viz GameViewModel.onRogueBattleEnd).
     */
    fun grantRogueReward(gold: Int, packs: Int, xp: Int, cleared: RogueDifficulty? = null) {
        var p = _profile ?: return
        p = p.copy(
            gold          = p.gold + gold,
            unopenedPacks = p.unopenedPacks + packs,
            rogueCleared  = if (cleared != null) p.rogueCleared + cleared.name else p.rogueCleared
        )
        p = applyXp(p, xp)
        val before = _profile ?: p
        save(p)
        announceChallenges(before, p)
    }

    /** Obtížnosti roguelike, na kterých hráč už run dokončil. */
    fun rogueCleared(): Set<String> = _profile?.rogueCleared ?: emptySet()

    /**
     * Zaregistruje výsledek hry a přidá odpovídající odměny.
     * @param draw remíza (win = false): odměna je stejná jako za prohru, jen bublina má svůj nadpis a ikonu.
     * @param campaign true pro kampaňové hry – sledují se statistiky a questy,
     *                 ale žádná obecná herní odměna (XP/zlato) se nedává;
     *                 kampaň má vlastní systém odměn přes CampaignManager.claimReward.
     * @param mode MODE_CONSTRUCTED / MODE_SUPER_RANDOM pro výzvy, null = jiný mód.
     */
    fun recordGameResult(win: Boolean, online: Boolean, campaign: Boolean = false, draw: Boolean = false, gameId: String? = null, mode: String? = null): ProfileReward {
        // Stejný výsledek podruhé (návrat po výpadku, restart appky): nic nepřidávej
        if (alreadyRewarded(gameId)) return ProfileReward(0, 0, 0, false, _profile?.level ?: 1)
        // Kampaňové hry nemají obecnou herní odměnu – ta je řešena přes claimReward
        val (xp, gold, gems) = if (campaign) Triple(0, 0, 0)
                               else PlayerProfile.rewardForResult(win, online)
        val before = _profile ?: PlayerProfile("?")
        val levelBefore = before.level
        var p = before.copy(
            winsOffline = before.winsOffline + if (win && !online && !campaign) 1 else 0,
            winsOnline  = before.winsOnline  + if (win && online)               1 else 0,
            recentOnline = if (!online) before.recentOnline else (before.recentOnline + if (win) 'W' else if (draw) 'D' else 'L').takeLast(5),
            totalGames  = before.totalGames  + if (!campaign) 1 else 0,
            modeWins    = if (!win || mode == null) before.modeWins else before.modeWins + (mode to (before.modeWins[mode] ?: 0) + 1),
            gold        = before.gold  + gold,
            gems        = before.gems  + gems,
            rewardedGames = rememberGame(before.rewardedGames, gameId)
        )
        p = applyXp(p, xp)
        save(p)
        // Notifikace za odměnu z hry (level-up toast se posílá zvlášť z applyXp)
        if (!campaign && (xp > 0 || gold > 0)) {
            RewardNotifier.emit(RewardNotifier.RewardEvent(
                xp     = xp,
                gold   = gold,
                gems   = gems,
                source = LanguageManager.currentStrings.let { s -> when { win -> if (online) s.rewardOnlineWin else s.rewardWin; draw -> s.rewardDraw; else -> s.rewardLoss } },
                iconRes = when { win -> R.drawable.trophy_icon; draw -> R.drawable.castle_icon; else -> R.drawable.skull_icon }
            ))
        }
        announceChallenges(before, p)
        // Quest tracking
        QuestManager.onGameEnd(win, online)
        return ProfileReward(
            xpGained    = xp,
            goldGained  = gold,
            gemsGained  = gems,
            leveledUp   = p.level > levelBefore,
            newLevel    = p.level
        )
    }

    /** Odměna za tuhle online hru už je připsaná (uložená spolu s ní v profilu). */
    fun alreadyRewarded(gameId: String?): Boolean = !gameId.isNullOrEmpty() && gameId in _profile?.rewardedGames.orEmpty()

    internal fun rememberGame(games: List<String>, gameId: String?): List<String> =
        if (gameId.isNullOrEmpty()) games else (games + gameId).takeLast(REWARDED_GAMES_KEPT)

    private const val REWARDED_GAMES_KEPT = 20

    // ── Interní ──────────────────────────────────────────────────────────────

    private fun applyXp(p: PlayerProfile, xp: Int): PlayerProfile {
        var current   = p
        var remaining = current.xp + xp
        var goldBonus = 0
        var gemsBonus = 0
        var lastLevel = current.level
        while (remaining >= current.xpNeeded()) {
            remaining -= current.xpNeeded()
            current    = current.copy(level = current.level + 1)
            lastLevel  = current.level
            goldBonus += 50 + current.level * 5          // 50+5×level zlatých za level
            if (current.level % 5 == 0) gemsBonus += 3  // +3 drahokamy každý 5. level
        }
        if (goldBonus > 0 || gemsBonus > 0) {
            current = current.copy(
                gold = current.gold + goldBonus,
                gems = current.gems + gemsBonus
            )
            RewardNotifier.emit(RewardNotifier.RewardEvent(
                gold     = goldBonus,
                gems     = gemsBonus,
                levelUp  = true,
                newLevel = lastLevel,
                source   = "Level $lastLevel!"
            ))
        }
        return current.copy(xp = remaining)
    }

    // ── Viděné karty (new badge) ─────────────────────────────────────────────

    /**
     * Označí karty jako viděné (odstraní badge "NOVÉ").
     * Volá se při prvním kliknutí na kartu v deck builderu.
     */
    fun markCardsSeen(ids: Set<String>) {
        val p = _profile ?: return
        if (ids.isEmpty()) return
        save(p.copy(seenCards = p.seenCards + ids))
    }

    // ── Vzhledy ──────────────────────────────────────────────────────────────

    /** Koupí vzhled za zlato / krystaly; false = nejde koupit nebo chybí peníze. */
    fun buyLook(id: String): Boolean {
        save(boughtLook(id, _profile ?: return false) ?: return false)
        return true
    }

    /** Po spuštění (až je načtená i kampaň): sundá vzhledy, které hráč nemá odemčené. */
    fun dropLockedLooks() {
        val p = _profile ?: return
        val fixed = withoutLockedLooks(p)
        if (fixed != p) save(fixed)
    }

    // ── Pasivní schopnosti ───────────────────────────────────────────────────

    /**
     * Koupí schopnost za zlato. Vrátí true při úspěchu, false pokud
     * nemá dost zlata, nemá level nebo ji již vlastní.
     */
    fun buyAbility(abilityId: String): Boolean {
        val p = _profile ?: return false
        val ability = PassiveAbility.fromId(abilityId) ?: return false
        if (ability.id in p.unlockedAbilities) return false
        if (p.level < ability.unlockLevel) return false
        if (p.gold < ability.goldCost) return false
        save(p.copy(
            gold               = p.gold - ability.goldCost,
            unlockedAbilities  = p.unlockedAbilities + ability.id
        ))
        return true
    }

    /**
     * Nastaví seznam aktivních schopností (max [PassiveAbility.MAX_ACTIVE]).
     * Lze předat prázdný seznam pro deaktivaci všech.
     */
    fun setActiveAbilities(ids: List<String>) {
        val p = _profile ?: return
        val valid = ids.filter { it in p.unlockedAbilities }
            .take(PassiveAbility.MAX_ACTIVE)
        save(p.copy(activeAbilities = valid))
    }

    // ── Serializace (kotlinx.serialization) ─────────────────────────────────

    private val json = Json {
        ignoreUnknownKeys = true   // stará data bez nových polí → výchozí hodnota z data class
        coerceInputValues = true   // chybný typ v JSON → výchozí hodnota
    }

    private fun toJson(p: PlayerProfile): String = json.encodeToString(PlayerProfile.serializer(), p)

    private fun loadFromPrefs(): PlayerProfile? {
        val raw = prefs?.getString(KEY_PROFILE, null) ?: return null
        return parse(raw)?.let(::migrate)
    }

    /** Přečte uložený profil; null = nečitelný. */
    internal fun parse(raw: String): PlayerProfile? = runCatching { json.decodeFromString(PlayerProfile.serializer(), raw) }.getOrNull()

    /**
     * Úpravy profilů uložených starší verzí hry.
     * castle_player_4 (Tábor psanců) šel dřív vybrat v Profilu, než se z něj stal
     * výhradně kampaňový hrad goblinů – kdo ho má uložený, dostane zpět klasiku.
     */
    private fun migrate(p: PlayerProfile): PlayerProfile =
        if (p.castleSkin == "castle_player_4") p.copy(castleSkin = "castle_player") else p
}

/** Výsledek přidání odměn – pro zobrazení hráči po hře. */
data class ProfileReward(
    val xpGained: Int,
    val goldGained: Int,
    val gemsGained: Int,
    val leveledUp: Boolean,
    val newLevel: Int
)
