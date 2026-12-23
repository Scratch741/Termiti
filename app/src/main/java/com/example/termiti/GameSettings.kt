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

/** Výchozí síla vibrací: 0,175 = 35 % na posuvníku. */
const val HAPTICS_DEFAULT = 0.175f

object GameSettings {
    private const val KEY_DRAG_TO_PLAY = "drag_to_play"
    private const val KEY_ARENA_LAYOUT = "arena_layout"
    private const val KEY_BADGES_LEFT  = "card_badges_left"
    private const val KEY_CARD_EFFECTS = "card_effects"
    private const val KEY_FX_QUALITY   = "fx_quality"
    private const val KEY_HAPTICS      = "haptics"
    private const val KEY_HAPTICS_STR  = "haptics_strength"
    private const val KEY_COST_ICONS   = "cost_icons"
    private const val KEY_REDUCE_MOTION = "reduce_motion"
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

    fun updateCostIcons(value: Boolean) {
        costIcons = value
        prefs?.edit()?.putBoolean(KEY_COST_ICONS, value)?.apply()
    }

    fun updateReduceMotion(value: Boolean) {
        reduceMotion = value
        prefs?.edit()?.putBoolean(KEY_REDUCE_MOTION, value)?.apply()
    }

    /**
     * Způsob hraní karet z ruky.
     * false = klepnutím zahrát, tahem nahoru zahodit.
     * true (výchozí od 2026-12-03) = kartu přetáhnout nad bojiště a pustit (zahrát), zahodit tahem dolů za spodní okraj.
     */
    var dragToPlay by mutableStateOf(true)
        private set

    /**
     * Rozložení bojiště „Aréna“ (návrh design/ui_redesign/bojiste2/navrh_A2.png) – malba přes celou
     * obrazovku, rohové panely hráčů, ruka v oblouku. Výchozí od 2026-12-03 (i v tutoriálu a online);
     * false = klasické rozložení.
     */
    var arenaLayout by mutableStateOf(true)
        private set

    /**
     * Ikony stavu na kartě (kladívko = vytvořená, combo, podmínka, lebka) vlevo místo vpravo.
     * V ruce kartu zprava překrývá další karta, vlevo zůstanou vidět. Výchozí vlevo (od 2026-12-03).
     */
    var cardBadgesLeft by mutableStateOf(true)
        private set

    /** Efekty karet na bojišti (viz BattleFxOverlay). Kvalitu určuje [fxQuality]. */
    var cardEffects by mutableStateOf(true)
        private set

    /** Kvalita efektů: [FX_QUALITY_AUTO] (úsporná na slabém zařízení), [FX_QUALITY_FULL], [FX_QUALITY_LOW]. */
    var fxQuality by mutableStateOf(FX_QUALITY_AUTO)
        private set

    /** Vibrace při zásahu hradu/hradby (viz [Haptics]). */
    var haptics by mutableStateOf(true)
        private set

    /** Síla vibrací – posuvník 0–1, ukazuje se jako 0–200 %; 0,5 = 100 % (původní síla). Výchozí 35 % (odladěno na telefonu 2026-12-09). */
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
        dragToPlay = prefs!!.getBoolean(KEY_DRAG_TO_PLAY, true)
        arenaLayout = prefs!!.getBoolean(KEY_ARENA_LAYOUT, true)
        cardEffects = prefs!!.getBoolean(KEY_CARD_EFFECTS, true)
        fxQuality = prefs!!.getInt(KEY_FX_QUALITY, FX_QUALITY_AUTO)
        cardBadgesLeft = prefs!!.getBoolean(KEY_BADGES_LEFT, true)
        costIcons = prefs!!.getBoolean(KEY_COST_ICONS, false)
        reduceMotion = prefs!!.getBoolean(KEY_REDUCE_MOTION, false)
        haptics = prefs!!.getBoolean(KEY_HAPTICS, true)
        hapticsStrength = prefs!!.getFloat(KEY_HAPTICS_STR, HAPTICS_DEFAULT)
        Haptics.init(context)
    }

    fun updateArenaLayout(value: Boolean) {
        arenaLayout = value
        prefs?.edit()?.putBoolean(KEY_ARENA_LAYOUT, value)?.apply()
    }

    fun updateCardBadgesLeft(value: Boolean) {
        cardBadgesLeft = value
        prefs?.edit()?.putBoolean(KEY_BADGES_LEFT, value)?.apply()
    }

    fun updateCardEffects(value: Boolean) {
        cardEffects = value
        prefs?.edit()?.putBoolean(KEY_CARD_EFFECTS, value)?.apply()
    }

    fun updateDragToPlay(value: Boolean) {
        dragToPlay = value
        prefs?.edit()?.putBoolean(KEY_DRAG_TO_PLAY, value)?.apply()
    }
}
