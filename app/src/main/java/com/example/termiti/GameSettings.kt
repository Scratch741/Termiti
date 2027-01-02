package com.example.termiti

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Herní nastavení mimo zvuk a jazyk (ukládá se do stejného souboru „termiti_settings“
 * jako hlasitosti v [SoundManager]).
 */
const val FX_QUALITY_AUTO = 0
const val FX_QUALITY_FULL = 1
const val FX_QUALITY_LOW  = 2

/** Výchozí síla vibrací: 0,35 = 70 % na posuvníku. */
const val HAPTICS_DEFAULT = 0.35f

object GameSettings {
    private const val KEY_CARD_EFFECTS = "card_effects"
    private const val KEY_FX_QUALITY   = "fx_quality"
    private const val KEY_HAPTICS      = "haptics"
    private const val KEY_HAPTICS_STR  = "haptics_strength"
    private const val KEY_COST_ICONS   = "cost_icons"
    private const val KEY_REDUCE_MOTION = "reduce_motion"
    private const val KEY_MASTER_AI    = "master_ai"
    private const val KEY_MATCH_CHAT   = "match_chat"
    private const val KEY_MATURE       = "mature_filter"
    private const val KEY_SHOW_AS      = "friends_show_as"
    private var prefs: SharedPreferences? = null

    /** Ikona suroviny vedle ceny karty (pro hráče, kteří hůř rozlišují barvy rámů). Viz CostTypeIcon. */
    var costIcons by mutableStateOf(false)
        private set

    /**
     * Méně pohybu: obrazovka ani stavby se neotřásají, chybí celoobrazovkové záblesky,
     * pozadí menu a pochodně stojí a záře karet nepulzuje. Efekty karet běží dál.
     */
    var reduceMotion by mutableStateOf(false)
        private set

    /** Soupeř v offline hře (vlastní balíček, super náhodný): true = Mistr ([AiSearch]), false = běžná AI. */
    var masterAi by mutableStateOf(false)
        private set

    /** Bubliny se zprávami od přátel i během zápasu; vypnuté = jen číslo u tlačítka zpráv. */
    var matchChat by mutableStateOf(true)
        private set

    /** Filtr sprostých slov ve zprávách od přátel: zapnutý = hvězdičky. Přezdívky hlídá server vždy. */
    var matureFilter by mutableStateOf(true)
        private set

    /** Jak mě vidí přátelé: "online", "dnd" (nerušit) nebo "offline". Mění se přes [FriendsLink.showAs]. */
    var showAs by mutableStateOf("online")
        private set

    fun updateShowAs(value: String) {
        showAs = value
        prefs?.edit()?.putString(KEY_SHOW_AS, value)?.apply()
    }

    fun updateMatureFilter(value: Boolean) {
        matureFilter = value
        prefs?.edit()?.putBoolean(KEY_MATURE, value)?.apply()
    }

    fun updateMatchChat(value: Boolean) {
        matchChat = value
        prefs?.edit()?.putBoolean(KEY_MATCH_CHAT, value)?.apply()
    }

    fun updateMasterAi(value: Boolean) {
        masterAi = value
        prefs?.edit()?.putBoolean(KEY_MASTER_AI, value)?.apply()
    }

    fun updateCostIcons(value: Boolean) {
        costIcons = value
        prefs?.edit()?.putBoolean(KEY_COST_ICONS, value)?.apply()
    }

    fun updateReduceMotion(value: Boolean) {
        reduceMotion = value
        prefs?.edit()?.putBoolean(KEY_REDUCE_MOTION, value)?.apply()
    }

    /** Efekty karet na bojišti (viz BattleFxOverlay). Kvalitu určuje [fxQuality]. */
    var cardEffects by mutableStateOf(true)
        private set

    /** Kvalita efektů: [FX_QUALITY_AUTO] (úsporná na slabém zařízení), [FX_QUALITY_FULL], [FX_QUALITY_LOW]. */
    var fxQuality by mutableStateOf(FX_QUALITY_AUTO)
        private set

    /** Vibrace při zásahu hradu/hradby (viz [Haptics]). */
    var haptics by mutableStateOf(true)
        private set

    /** Síla vibrací – posuvník 0–1, ukazuje se jako 0–200 %; 0,5 = 100 % (původní síla). Výchozí 70 % (od 2026-12-24, předtím 35 %). */
    var hapticsStrength by mutableStateOf(HAPTICS_DEFAULT)
        private set

    fun updateHapticsStrength(value: Float) {
        hapticsStrength = value.coerceIn(0f, 1f)
        prefs?.edit()?.putFloat(KEY_HAPTICS_STR, hapticsStrength)?.apply()
    }

    fun updateHaptics(value: Boolean) {
        haptics = value
        prefs?.edit()?.putBoolean(KEY_HAPTICS, value)?.apply()
    }

    fun updateFxQuality(value: Int) {
        fxQuality = value
        prefs?.edit()?.putInt(KEY_FX_QUALITY, value)?.apply()
    }

    fun init(context: Context) {
        prefs = context.getSharedPreferences("termiti_settings", Context.MODE_PRIVATE)
        cardEffects = prefs!!.getBoolean(KEY_CARD_EFFECTS, true)
        fxQuality = prefs!!.getInt(KEY_FX_QUALITY, FX_QUALITY_AUTO)
        costIcons = prefs!!.getBoolean(KEY_COST_ICONS, false)
        reduceMotion = prefs!!.getBoolean(KEY_REDUCE_MOTION, false)
        masterAi = prefs!!.getBoolean(KEY_MASTER_AI, false)
        matchChat = prefs!!.getBoolean(KEY_MATCH_CHAT, true)
        matureFilter = prefs!!.getBoolean(KEY_MATURE, true)
        showAs = prefs!!.getString(KEY_SHOW_AS, "online") ?: "online"
        haptics = prefs!!.getBoolean(KEY_HAPTICS, true)
        hapticsStrength = prefs!!.getFloat(KEY_HAPTICS_STR, HAPTICS_DEFAULT)
        Haptics.init(context)
    }

    fun updateCardEffects(value: Boolean) {
        cardEffects = value
        prefs?.edit()?.putBoolean(KEY_CARD_EFFECTS, value)?.apply()
    }
}
