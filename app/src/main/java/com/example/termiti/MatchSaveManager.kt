package com.example.termiti

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** Druh rozehrané offline hry (roguelike má vlastní ukládání, viz [RogueSaveManager]). */
enum class MatchMode { GAME, GAME_RANDOM, GAME_SUPER, CAMPAIGN, ARENA }

/** Rozehraná offline hra na disku: herní stav ([battle]) + vzhled a souvislosti obrazovky. */
data class MatchSave(
    val mode       : MatchMode,
    val battle     : String,             // RogueBattleCodec JSON
    val opponentId : String?,            // soupeř kampaně
    val arenaDraft : List<String>,
    val arenaWins  : Int,
    val avatar     : String,
    val passives   : List<String>,
    // vzhled soupeře a bojiště – jména drawable (čísla zdrojů se mezi buildy mění)
    val background : String,
    val castle     : String,
    val wall       : String,
    val cardBack   : String
)

/**
 * Rozehraná offline hra (rychlá hra, kampaň, aréna). ViewModel nepřežije zabití procesu –
 * systém hru na pozadí vypne, když mu dochází paměť – a hráč se dřív probudil v menu.
 */
object MatchSaveManager {
    private const val KEY = "match_json"
    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        prefs = context.getSharedPreferences("termiti_match", Context.MODE_PRIVATE)
    }

    fun hasSave(): Boolean = prefs?.contains(KEY) == true

    fun clear() { prefs?.edit()?.remove(KEY)?.apply() }

    fun save(m: MatchSave) {
        val o = JSONObject().apply {
            put("mode", m.mode.name)
            put("battle", m.battle)
            m.opponentId?.let { put("opp", it) }
            put("draft", JSONArray(m.arenaDraft))
            put("wins", m.arenaWins)
            put("avatar", m.avatar)
            put("passives", JSONArray(m.passives))
            put("bg", m.background); put("castle", m.castle); put("wall", m.wall); put("back", m.cardBack)
        }
        prefs?.edit()?.putString(KEY, o.toString())?.apply()
    }

    fun load(): MatchSave? {
        val raw = prefs?.getString(KEY, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            fun strings(k: String) = o.optJSONArray(k)?.let { a -> List(a.length()) { a.getString(it) } } ?: emptyList()
            MatchSave(
                mode       = MatchMode.valueOf(o.getString("mode")),
                battle     = o.getString("battle"),
                opponentId = if (o.has("opp")) o.getString("opp") else null,
                arenaDraft = strings("draft"),
                arenaWins  = o.optInt("wins", 0),
                avatar     = o.optString("avatar", "enemy_icon_1"),
                passives   = strings("passives"),
                background = o.optString("bg"),
                castle     = o.optString("castle"),
                wall       = o.optString("wall"),
                cardBack   = o.optString("back")
            )
        }.onFailure { android.util.Log.w("MatchSave", "Nečitelný záznam", it) }.getOrNull()
    }
}
