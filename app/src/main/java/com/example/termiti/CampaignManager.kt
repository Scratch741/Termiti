package com.example.termiti

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Správa postupu hráče v kampani – kdo je poražen, které odměny byly vyzvednuty.
 * Singleton; inicializuj přes [init] v MainActivity.
 */
object CampaignManager {

    private const val PREFS_NAME    = "termiti_campaign"
    private const val KEY_DEFEATED  = "defeated_v2"          // nová kampaň 2026-12: postup od začátku; JSONArray stringů
    private const val KEY_REWARDED  = "rewarded_opponents"   // JSONArray stringů
    private const val KEY_UNLOCKALL = "debug_unlock_all"     // Boolean
    private const val KEY_SEEN      = "seen_scenes"          // Set<String>: scénky (id soupeře) a mezihry (mz_<klíč>)

    private var prefs: SharedPreferences? = null

    /** Množina ID soupeřů, které hráč již porazil. */
    private val _defeated  = mutableSetOf<String>()
    /** Množina ID soupeřů, jejichž odměna byla již vyplacena. */
    private val _rewarded  = mutableSetOf<String>()
    /** DEBUG přepínač: zpřístupní všechny lokace i soupeře bez ohledu na postup. */
    private var _allUnlocked = false

    // ── Inicializace ─────────────────────────────────────────────────────────

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        load()
    }

    // ── Dotazy ───────────────────────────────────────────────────────────────

    fun isDefeated(opponentId: String): Boolean = opponentId in _defeated
    fun isRewarded(opponentId: String): Boolean = opponentId in _rewarded

    /** Scénku nebo mezihru už hráč viděl (sama se ukáže jen jednou). */
    fun isSeen(key: String): Boolean = prefs?.getStringSet(KEY_SEEN, emptySet())?.contains(key) ?: true
    fun markSeen(key: String) {
        val p = prefs ?: return
        p.edit().putStringSet(KEY_SEEN, p.getStringSet(KEY_SEEN, emptySet()).orEmpty() + key).apply()
    }
    /** Mezihra po výhře nad [opponentId], kterou hráč ještě neviděl. */
    internal fun pendingInterlude(opponentId: String): Interlude? =
        CAMPAIGN_INTERLUDES.firstOrNull { it.after == opponentId && !isSeen("mz_${it.id}") }

    /** Lokace, do které se jde po vyčištění [location]; null = ještě zbývá soupeř nebo tady příběh končí. */
    fun nextLocation(location: CampaignLocation): CampaignLocation? =
        if (!isLocationCleared(location) || location.boss.id == CampaignData.FINAL_BOSS) null
        else CampaignData.locations.getOrNull(CampaignData.locations.indexOf(location) + 1)

    /**
     * DEBUG: true pokud je aktivní přepínač "vše odemčeno".
     * Obchází POUZE zámky ([isUnlocked], [isLocationUnlocked]); [isDefeated] ani
     * odměny se nemění, takže počitadla "X/10" i výplata odměn dál sledují
     * skutečný postup a vypnutím přepínače se nic neztratí.
     */
    val allUnlocked: Boolean get() = _allUnlocked

    /** DEBUG: zapne/vypne odemčení celé kampaně. Persistováno spolu s postupem. */
    fun setAllUnlocked(value: Boolean) {
        _allUnlocked = value
        save()
    }

    /**
     * Vrátí true pokud jsou všichni soupeři v lokaci poraženi.
     */
    fun isLocationCleared(location: CampaignLocation): Boolean =
        location.opponents.all { isDefeated(it.id) }

    /**
     * Vrátí true pokud je soupeř přístupný (hráčelný).
     * Pravidlo: první soupeř v lokaci vždy dostupný;
     * ostatní pouze pokud byl poražen předchozí.
     */
    fun isUnlocked(location: CampaignLocation, opponent: CampaignOpponent): Boolean {
        if (_allUnlocked) return true
        val idx = location.opponents.indexOf(opponent)
        if (idx <= 0) return true
        return isDefeated(location.opponents[idx - 1].id)
    }

    /**
     * Vrátí true pokud je daná lokace odemčena (přístupná).
     * První lokace vždy dostupná; ostatní pouze pokud předchozí lokace je
     * zcela vyčištěna (boss poražen).
     */
    fun isLocationUnlocked(location: CampaignLocation): Boolean {
        if (_allUnlocked) return true
        val idx = CampaignData.locations.indexOf(location)
        if (idx <= 0) return true
        return isLocationCleared(CampaignData.locations[idx - 1])
    }

    // ── Aktualizace ──────────────────────────────────────────────────────────

    /** Okamžitá výhra nad soupeřem kampaně – jen v testovací aplikaci (balíček .debug), ve verzi pro hráče nikdy. */
    val debugWin: Boolean = BuildConfig.APPLICATION_ID.endsWith(".debug")

    /** DEBUG: zapomene výhry, zhlédnuté scénky, mezihry i úvody lokací. Vyplacené odměny zůstávají, ať se nedají brát znovu. */
    fun debugForget() {
        _defeated.clear()
        prefs?.edit()?.remove(KEY_SEEN)?.apply()
        save()
    }

    /** Označí soupeře jako poraženého. */
    fun markDefeated(opponentId: String) {
        val first = _defeated.add(opponentId)
        save()
        // Vzhled za první výhru: bublina, ať hráč ví, že ho má
        val look = if (first) looksFor(opponentId).firstOrNull() else null
        if (look != null) LanguageManager.currentStrings.let {
            RewardNotifier.emit(RewardNotifier.RewardEvent(source = it.lookNew, note = it.lookNewNote, iconRes = R.drawable.star_icon))
        }
    }

    /**
     * Vyplatí odměnu za první poražení soupeře (neopakovatelné).
     * Vrátí true pokud odměna nebyla dosud vyplacena a byla nyní vyplacena.
     */
    fun claimReward(opponent: CampaignOpponent): Boolean {
        if (isRewarded(opponent.id)) return false
        _rewarded.add(opponent.id)
        save()
        PlayerProfileManager.addRewards(
            xp   = opponent.rewardXp,
            gold = opponent.rewardGold,
            gems = opponent.rewardGems
        )
        return true
    }

    // ── Persistance ──────────────────────────────────────────────────────────

    private fun save() {
        val defeatedArr = JSONArray().also { arr -> _defeated.forEach { arr.put(it) } }
        val rewardedArr = JSONArray().also { arr -> _rewarded.forEach { arr.put(it) } }
        prefs?.edit()
            ?.putString(KEY_DEFEATED, defeatedArr.toString())
            ?.putString(KEY_REWARDED, rewardedArr.toString())
            ?.putBoolean(KEY_UNLOCKALL, _allUnlocked)
            ?.apply()
    }

    private fun load() {
        _defeated.clear()
        _rewarded.clear()
        _allUnlocked = prefs?.getBoolean(KEY_UNLOCKALL, false) ?: false
        prefs?.getString(KEY_DEFEATED, null)?.let { json ->
            runCatching {
                val arr = JSONArray(json)
                for (i in 0 until arr.length()) _defeated.add(arr.getString(i))
            }
        }
        prefs?.getString(KEY_REWARDED, null)?.let { json ->
            runCatching {
                val arr = JSONArray(json)
                for (i in 0 until arr.length()) _rewarded.add(arr.getString(i))
            }
        }
    }
}
