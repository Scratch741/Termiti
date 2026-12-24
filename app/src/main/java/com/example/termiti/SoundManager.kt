package com.example.termiti

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.SoundPool
import kotlin.math.*
import kotlin.random.Random

/**
 * Procedurálně generované zvuky bez audio assetů + správa hudby na pozadí.
 */
object SoundManager {

    var enabled = true
    private var bgPlayer: MediaPlayer? = null
    private var currentTrackIndex = 0
    private var appContext: Context? = null
    private var prefs: SharedPreferences? = null

    // ── Hlasitost (0f–1f) ───────────────────────────────────────────────────
    var musicVolume: Float = 1.0f
        private set
    var sfxVolume: Float = 1.0f
        private set

    /**
     * Pod touto hodnotou se hudba bere jako vypnutá. Posuvník ukazuje zaokrouhlená
     * procenta, takže "0 %" může reálně být 0,4 % – a to je ve sluchátkách slyšet.
     */
    private const val MUSIC_MUTE_THRESHOLD = 0.01f

    /** True pokud má hudba nenulovou hlasitost, tj. má vůbec hrát. */
    private val musicAudible: Boolean get() = musicVolume > 0f

    fun setMusicVolume(v: Float) {
        musicVolume = v.coerceIn(0f, 1f).let { if (it < MUSIC_MUTE_THRESHOLD) 0f else it }
        prefs?.edit()?.putFloat("music_volume", musicVolume)?.apply()
        // Vypnutá hudba se skutečně zastaví – nehraje dál s nulovou hlasitostí, kde by ji
        // mohlo cokoli (resume, obnovení hlasitosti systémem po změně audio výstupu)
        // znovu zesílit. Zvednutí z nuly ji naopak znovu spustí.
        when {
            !musicAudible     -> stopBackgroundMusic()
            bgPlayer == null  -> appContext?.let { startBackgroundMusic(it) }
            else              -> bgPlayer?.setVolume(0.4f * musicVolume, 0.4f * musicVolume)
        }
    }

    fun setSfxVolume(v: Float) {
        sfxVolume = v.coerceIn(0f, 1f)
        prefs?.edit()?.putFloat("sfx_volume", sfxVolume)?.apply()
    }

    private fun sfx(v: Float) = (v * sfxVolume).coerceIn(0f, 1f)

    // ── SoundPool pro nízko-latentní SFX ────────────────────────────────────

    private var soundPool: SoundPool? = null
    private var sndCardDraw1: Int = 0
    private var sndCardDraw2: Int = 0
    // Otevírání balíčků (nahrávky, viz tools/zvuk_balicky.py)
    private var sndPackBuy = 0; private var sndPackCharge = 0; private var sndPackCrack = IntArray(3); private var sndPackBurst = 0; private var sndPackOpen = 0
    private var sndPackFlip = IntArray(3); private var sndPackTensionShort = 0; private var sndPackTensionLong = 0
    private var sndPackRare = 0; private var sndPackEpic = 0; private var sndPackLegend = 0; private var sndPackDust = 0
    private var sndCardPlayFile: Int = 0
    private var sndCardAttack1: Int = 0
    private var sndCardAttack2: Int = 0
    private var sndCardAttack3: Int = 0
    private var sndCardAttack4: Int = 0
    private var sndCardDiscard: Int = 0
    private var sndMineDestroy: Int = 0
    private var sndMenuTap: Int = 0
    private var sndDeckSelect: Int = 0
    private var sndBuild: Int = 0
    private var sndWinBattle: Int = 0
    private var sndLostBattle: Int = 0
    private var sndResource: Int = 0
    // Začátek mého tahu a stisk „Ukončit tah“ (tools/zvuk_tah.py)
    private var sndTurnStart = 0; private var sndTurnEnd = 0

    fun initSounds(context: Context) {
        appContext = context.applicationContext
        prefs = context.getSharedPreferences("termiti_settings", Context.MODE_PRIVATE)
        // Stejné prahování jako v setMusicVolume – starší uložené hodnoty typu 0,003
        // ("0 %" na posuvníku) se berou jako vypnutá hudba.
        musicVolume = prefs!!.getFloat("music_volume", 0.5f).let { if (it < MUSIC_MUTE_THRESHOLD) 0f else it }
        sfxVolume   = prefs!!.getFloat("sfx_volume",   1.0f)
        if (soundPool != null) return
        soundPool = SoundPool.Builder()
            .setMaxStreams(16)
            .setAudioAttributes(SFX_ATTRS)
            .build()
        sndCardDraw1    = soundPool!!.load(context, R.raw.card_draw,            1)
        sndCardDraw2    = soundPool!!.load(context, R.raw.card_draw_2,          1)
        sndCardPlayFile = soundPool!!.load(context, R.raw.card_play,            1)
        sndCardAttack1  = soundPool!!.load(context, R.raw.card_attack,          1)
        sndCardAttack2  = soundPool!!.load(context, R.raw.card_attack_2,        1)
        sndCardAttack3  = soundPool!!.load(context, R.raw.card_attack_3,        1)
        sndCardAttack4  = soundPool!!.load(context, R.raw.card_attack_4,        1)
        sndCardDiscard  = soundPool!!.load(context, R.raw.card_discard,         1)
        sndMineDestroy  = soundPool!!.load(context, R.raw.mine_destroy,            1)
        sndMenuTap      = soundPool!!.load(context, R.raw.menu_tap,               1)
        sndDeckSelect   = soundPool!!.load(context, R.raw.deckbuilder_card_select, 1)
        sndBuild        = soundPool!!.load(context, R.raw.build,                   1)
        sndWinBattle    = soundPool!!.load(context, R.raw.win_battle,              1)
        sndLostBattle   = soundPool!!.load(context, R.raw.lost_battle,             1)
        sndResource     = soundPool!!.load(context, R.raw.card_resource,           1)
        sndTurnStart    = soundPool!!.load(context, R.raw.turn_start,              1)
        sndTurnEnd      = soundPool!!.load(context, R.raw.turn_end,                1)
        soundPool!!.let { sp ->
            sndPackBuy          = sp.load(context, R.raw.pack_buy, 1)
            sndPackCharge       = sp.load(context, R.raw.pack_charge, 1)
            sndPackBurst        = sp.load(context, R.raw.pack_burst, 1)
            sndPackOpen         = sp.load(context, R.raw.pack_open, 1)
            sndPackCrack        = intArrayOf(sp.load(context, R.raw.pack_crack_1, 1), sp.load(context, R.raw.pack_crack_2, 1), sp.load(context, R.raw.pack_crack_3, 1))
            sndPackFlip         = intArrayOf(sp.load(context, R.raw.pack_flip_1, 1), sp.load(context, R.raw.pack_flip_2, 1), sp.load(context, R.raw.pack_flip_3, 1))
            sndPackTensionShort = sp.load(context, R.raw.pack_tension_short, 1)
            sndPackTensionLong  = sp.load(context, R.raw.pack_tension_long, 1)
            sndPackRare         = sp.load(context, R.raw.pack_reveal_rare, 1)
            sndPackEpic         = sp.load(context, R.raw.pack_reveal_epic, 1)
            sndPackLegend       = sp.load(context, R.raw.pack_reveal_legend, 1)
            sndPackDust         = sp.load(context, R.raw.pack_dust, 1)
        }
    }

    // ── Zvuky dopadů v efektech karet (tools/fx_sounds.py) ───────────────────
    private var fxIds: IntArray? = null
    private val fxLast = LongArray(FxSnd.entries.size)
    private val fxNext = IntArray(FxSnd.entries.size)

    /** Nahraje zvuky dopadů (volá bojiště, když má efekty zapnuté). */
    internal fun loadFx() {
        val pool = soundPool ?: return
        val ctx = appContext ?: return
        if (fxIds == null) fxIds = IntArray(FxSnd.entries.size) { pool.load(ctx, FxSnd.entries[it].res, 1) }
    }

    /** Stejný dopad hned po sobě (déšť šípů) se vynechá, výška se střídá, ať to nezní jako kulomet. */
    internal fun playFx(s: FxSnd, vol: Float) {
        if (!enabled) return
        val id = fxIds?.get(s.ordinal) ?: return
        val now = android.os.SystemClock.uptimeMillis()
        if (now - fxLast[s.ordinal] < s.gapMs) return
        fxLast[s.ordinal] = now
        val n = fxNext[s.ordinal]++
        soundPool?.play(id, sfx(0.75f * vol), sfx(0.75f * vol), 1, 0, floatArrayOf(1f, .93f, 1.07f, .97f, 1.11f)[n % 5])
    }

    /** Připravený zvuk karty: nahraje se předem, spustí se až [fire] (nástup pak nezdrží načítání). */
    class Clip internal constructor(private val resId: Int) {
        private var mp: MediaPlayer? = null
        private var fired = false
        private var dead = false
        init {
            val ctx = appContext
            if (enabled && ctx != null) Thread {
                val p = runCatching { MediaPlayer.create(ctx, resId, SFX_ATTRS, AudioManager.AUDIO_SESSION_ID_GENERATE) }.getOrNull()
                if (p != null) synchronized(this) {
                    if (dead) p.release() else { mp = p; if (fired) begin(p) }
                }
            }.start()
        }
        fun fire() {
            synchronized(this) {
                if (fired || dead) return
                fired = true
                mp?.let { begin(it) }
            }
        }
        /** Zahodí zvuk, který ještě nezačal. */
        fun release() {
            synchronized(this) { if (!fired) { dead = true; mp?.release(); mp = null } }
        }
        private fun begin(p: MediaPlayer) {
            runCatching {
                p.setVolume(sfx(0.75f), sfx(0.75f))
                synchronized(activePlayers) { activePlayers.add(p) }
                p.setOnCompletionListener { synchronized(activePlayers) { activePlayers.remove(it) }; it.release() }
                p.start()
            }
        }
    }
    fun prepare(resId: Int) = Clip(resId)

    fun releaseSounds() {
        fxIds = null
        soundPool?.release()
        soundPool = null
        synchronized(activePlayers) {
            activePlayers.forEach { runCatching { it.release() } }
            activePlayers.clear()
        }
    }

    private val trackIds = listOf(
        R.raw.bg_music,
        R.raw.bg_music_2,
        R.raw.bg_music_3,
        R.raw.bg_music_4,
        R.raw.bg_music_5,
        R.raw.bg_music_6,
        R.raw.bg_music_7,
        R.raw.bg_music_8
    )

    // ── Zvuk jiných aplikací ─────────────────────────────────────────────────
    // Všechny zvuky hry mají USAGE_GAME: podle USAGE_MEDIA se pozná hudba nebo video jiné aplikace
    // (AudioManager.isMusicActive by hlásil i naše vlastní zvuky).

    private fun gameAttrs(content: Int) = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(content).build()
    private val SFX_ATTRS by lazy { gameAttrs(AudioAttributes.CONTENT_TYPE_SONIFICATION) }
    private val MUSIC_ATTRS by lazy { gameAttrs(AudioAttributes.CONTENT_TYPE_MUSIC) }

    private val audioManager get() = appContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focused = false
    /** Aplikace je v popředí – po hovoru se hudba nesmí rozehrát na pozadí. */
    private var foreground = false

    /** Krátké oznámení (navigace, zpráva) hudbu jen ztiší – to dělá systém sám, sem nedorazí. */
    private val focusRequest by lazy {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(MUSIC_ATTRS)
            .setOnAudioFocusChangeListener { change ->
                when (change) {
                    AudioManager.AUDIOFOCUS_GAIN -> { focused = true; if (foreground) resumeBackgroundMusic() }
                    AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> { focused = false; pausePlayer() }
                }
            }
            .build()
    }

    /** Smí hrát naše hudba? Hudbu nebo video jiné aplikace nikdy nepřerušíme. */
    private fun acquireFocus(): Boolean {
        if (focused) return true
        val am = audioManager ?: return true
        if (am.activePlaybackConfigurations.any { it.audioAttributes.usage == AudioAttributes.USAGE_MEDIA }) return false
        focused = am.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return focused
    }

    private fun abandonFocus() {
        focused = false
        audioManager?.abandonAudioFocusRequest(focusRequest)
    }

    // ── Hudba na pozadí ──────────────────────────────────────────────────────

    fun startBackgroundMusic(context: Context) {
        if (!enabled || !musicAudible) return
        if (bgPlayer != null) return
        if (!acquireFocus()) return

        // Začni náhodnou skladbou
        currentTrackIndex = trackIds.indices.random()
        playTrack(context, trackIds[currentTrackIndex])
    }

    private fun playTrack(context: Context, resId: Int) {
        try {
            releasePlayer()
            if (!musicAudible) return
            // appContext, ne Activity: completion listener drží context po celou dobu
            // hraní a přežije i zničení Activity.
            bgPlayer = MediaPlayer.create(appContext ?: context, resId, MUSIC_ATTRS, AudioManager.AUDIO_SESSION_ID_GENERATE)?.apply {
                setVolume(0.4f * musicVolume, 0.4f * musicVolume)
                setOnCompletionListener {
                    // Po skončení pusť další v pořadí
                    playNextTrack(context)
                }
                start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun playNextTrack(context: Context) {
        currentTrackIndex = (currentTrackIndex + 1) % trackIds.size
        playTrack(context, trackIds[currentTrackIndex])
    }

    fun stopBackgroundMusic() {
        releasePlayer()
        abandonFocus()
    }

    private fun releasePlayer() {
        bgPlayer?.apply {
            if (isPlaying) stop()
            release()
        }
        bgPlayer = null
    }

    /** Dočasně ztlumí hudbu (duck) na [duckFrac] jejího objemu po dobu [durationMs] ms. */
    fun duckMusic(duckFrac: Float = 0.12f, durationMs: Long = 5000L) {
        val player = bgPlayer ?: return
        val ducked = 0.4f * musicVolume * duckFrac
        player.setVolume(ducked, ducked)
        Thread {
            Thread.sleep(durationMs)
            // Obnov jen ten přehrávač, který jsme ztlumili – mezitím mohla hudba skončit
            // nebo přejít na další skladbu (ta už má správnou hlasitost sama).
            if (bgPlayer === player) {
                val restored = 0.4f * musicVolume
                runCatching { player.setVolume(restored, restored) }
            }
        }.start()
    }

    /** Aplikace jde do pozadí. */
    fun pauseBackgroundMusic() {
        foreground = false
        pausePlayer()
        abandonFocus()
    }

    private fun pausePlayer() {
        try {
            if (bgPlayer?.isPlaying == true) {
                bgPlayer?.pause()
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    /** Návrat do popředí. Když při startu hry hrála jiná aplikace, hudba se spustí až tady. */
    fun resumeBackgroundMusic() {
        foreground = true
        try {
            if (!enabled || !musicAudible) return
            if (bgPlayer == null) appContext?.let { startBackgroundMusic(it) }
            else if (acquireFocus()) bgPlayer?.start()
        } catch (e: Exception) { e.printStackTrace() }
    }

    // ── Veřejné API ──────────────────────────────────────────────────────────

    /** Líz karty – náhodně vybere card_draw nebo card_draw_2. */
    fun playCardDraw() {
        if (!enabled) return
        val pool = soundPool ?: return
        val id = if (Random.nextBoolean()) sndCardDraw1 else sndCardDraw2
        pool.play(id, sfx(0.75f), sfx(0.75f), 1, 0, 1.0f)
    }

    /** Zahrání karty – file-based (card_play), fallback na procedurální zvuk. */
    fun playCardPlay() {
        if (!enabled) return
        val pool = soundPool
        if (pool != null && sndCardPlayFile != 0) {
            pool.play(sndCardPlayFile, sfx(0.65f), sfx(0.65f), 1, 0, 1.0f)
        } else {
            playAsync { toneEnv(freq = 520f, dur = 0.12f, vol = 0.35f) }
        }
    }
    /** Útočná karta – náhodně vybere jeden z card_attack … card_attack_4. */
    fun playAttack() {
        if (!enabled) return
        val pool = soundPool
        val ids = listOf(sndCardAttack1, sndCardAttack2, sndCardAttack3, sndCardAttack4).filter { it != 0 }
        if (pool != null && ids.isNotEmpty()) {
            pool.play(ids.random(), sfx(0.70f), sfx(0.70f), 1, 0, 1.0f)
        } else {
            playAsync { sweep(freqFrom = 280f, freqTo = 90f, dur = 0.14f, vol = 0.40f) +
                        toneEnv(freq = 95f, dur = 0.10f, vol = 0.30f) }
        }
    }
    /** Stavba hradu/hradeb – file-based (build). */
    fun playBuild() {
        if (!enabled) return
        val pool = soundPool
        if (pool != null && sndBuild != 0) {
            pool.play(sndBuild, sfx(0.70f), sfx(0.70f), 1, 0, 1.0f)
        } else {
            playAsync { toneEnv(freq = 260f, dur = 0.18f, vol = 0.30f) }
        }
    }
    /**
     * Karta se zdroji / lízáním bez vlastního zvuku (Rychlá magie, Tržiště…) – card_resource.
     * Dřív tu byl jen krátký generovaný tón 660 Hz („pop“); ten zůstává jako záloha,
     * kdyby se soubor nenačetl.
     */
    fun playResource() {
        if (!enabled) return
        val pool = soundPool
        if (pool != null && sndResource != 0) {
            pool.play(sndResource, sfx(0.70f), sfx(0.70f), 1, 0, 1.0f)
        } else {
            playAsync { toneEnv(freq = 660f, dur = 0.09f, vol = 0.20f) }
        }
    }

    /** Zničení dolu – mine_destroy. */
    fun playMineDestroy() {
        if (!enabled) return
        val pool = soundPool ?: return
        if (sndMineDestroy != 0) pool.play(sndMineDestroy, sfx(0.80f), sfx(0.80f), 1, 0, 1.0f)
    }

    /** Klik na tlačítko v menu. */
    fun playMenuTap() {
        if (!enabled) return
        val pool = soundPool ?: return
        if (sndMenuTap != 0) pool.play(sndMenuTap, sfx(0.65f), sfx(0.65f), 1, 0, 1.0f)
    }

    /** Nápis „Tvůj tah“ na začátku mého tahu. */
    fun playTurnStart() { if (enabled && sndTurnStart != 0) soundPool?.play(sndTurnStart, sfx(0.7f), sfx(0.7f), 2, 0, 1f) }
    /** Stisk tlačítka „Ukončit tah“. */
    fun playTurnEnd() { if (enabled && sndTurnEnd != 0) soundPool?.play(sndTurnEnd, sfx(0.7f), sfx(0.7f), 2, 0, 1f) }

    /** Přidání/odebrání karty v deck builderu. */
    fun playDeckSelect() {
        if (!enabled) return
        val pool = soundPool ?: return
        if (sndDeckSelect != 0) pool.play(sndDeckSelect, sfx(0.60f), sfx(0.60f), 1, 0, 1.0f)
    }
    /** Zahozená karta – file-based (card_discard). */
    fun playDiscard() {
        if (!enabled) return
        val pool = soundPool
        if (pool != null && sndCardDiscard != 0) {
            pool.play(sndCardDiscard, sfx(0.65f), sfx(0.65f), 1, 0, 1.0f)
        } else {
            playAsync { sweep(freqFrom = 440f, freqTo = 220f, dur = 0.12f, vol = 0.25f) }
        }
    }
    fun playWin() {
        if (!enabled) return
        duckMusic()
        val pool = soundPool
        if (pool != null && sndWinBattle != 0) {
            pool.play(sndWinBattle, sfx(0.90f), sfx(0.90f), 1, 0, 1.0f)
        } else {
            playAsync { fanfare(ascending = true) }
        }
    }
    fun playLose() {
        if (!enabled) return
        duckMusic()
        val pool = soundPool
        if (pool != null && sndLostBattle != 0) {
            pool.play(sndLostBattle, sfx(0.90f), sfx(0.90f), 1, 0, 1.0f)
        } else {
            playAsync { fanfare(ascending = false) }
        }
    }
    fun playAiTurn()    = playAsync { toneEnv(freq = 330f,  dur = 0.08f, vol = 0.15f) }

    /**
     * Přehraje libovolný zvukový soubor z res/raw (R.raw.xxx) jako one-shot.
     * Používá se pro karty s [Card.soundResId].
     */
    private val activePlayers = mutableListOf<MediaPlayer>()

    fun playCustom(resId: Int) {
        if (!enabled) return
        val ctx = appContext ?: return
        Thread {
            runCatching {
                val mp = MediaPlayer.create(ctx, resId, SFX_ATTRS, AudioManager.AUDIO_SESSION_ID_GENERATE) ?: return@runCatching
                mp.setVolume(sfx(0.75f), sfx(0.75f))
                synchronized(activePlayers) { activePlayers.add(mp) }
                mp.setOnCompletionListener {
                    synchronized(activePlayers) { activePlayers.remove(it) }
                    it.release()
                }
                mp.start()
            }
        }.start()
    }

    // ── Otevírání balíčků ────────────────────────────────────────────────────
    // Nahrávky (Sonniss GDC + RPG Sound Pack), sestavené skriptem tools/zvuk_balicky.py
    // (wiki/systems/card-sounds.md). Dřív syntetické zvonky a šum, které do hry neseděly.

    private fun packPlay(id: Int, vol: Float = 1f, rate: Float = 1f) {
        if (!enabled || id == 0) return
        val pool = soundPool ?: return
        pool.play(id, sfx(vol), sfx(vol), 1, 0, rate)
    }

    /** Koupě balíčku – cinknutí mincí. */
    fun playPackBuy() = packPlay(sndPackBuy)

    /** Kov pod tlakem, dokud hráč balíček drží; [from] 0..1 = jak daleko už je (navázání po krátkém puštění). */
    fun startPackCharge(from: Float) {
        stopPackCharge()
        // SoundPool neumí začít uprostřed: při navázání hraje rychleji, ať vrchol vyjde na roztržení
        if (enabled && sndPackCharge != 0) packChargeStream = soundPool?.play(sndPackCharge, sfx(1f), sfx(1f), 1, 0, (1f / (1f - from.coerceIn(0f, 0.5f)))) ?: 0
    }
    fun stopPackCharge() { if (packChargeStream != 0) { soundPool?.stop(packChargeStream); packChargeStream = 0 } }
    private var packChargeStream = 0

    /** Obal puká – [step] 1..3, pokaždé větší kus. */
    fun playPackCrack(step: Int) = packPlay(sndPackCrack[step.coerceIn(1, 3) - 1], rate = 0.95f + Random.nextFloat() * 0.1f)

    /** Roztržení balíčku – puklý kov a kámen, tlaková vlna, padající úlomky a uvolněné kouzlo. */
    fun playPackBurst() = packPlay(sndPackBurst)
    /** Balíček pukne a rozdrolí se – bez výbuchu ([playPackBurst] zůstává úvodu online zápasu). */
    fun playPackOpen() = packPlay(sndPackOpen)

    /** Otočení tlusté karty, náhodně jedna ze tří nahrávek. */
    fun playPackFlip() = packPlay(sndPackFlip[Random.nextInt(sndPackFlip.size)], rate = 0.96f + Random.nextFloat() * 0.08f)

    /** Napětí před epickou (0,78 s) / legendární (1,07 s) kartou – končí přesně s odhalením. */
    fun playPackAnticipation(legendary: Boolean) = packPlay(if (legendary) sndPackTensionLong else sndPackTensionShort)

    /**
     * Odhalení karty podle vzácnosti ([Rarity.ordinal]): běžná jen zvuk otočení, vzácná kouzlo,
     * epická úder s dlouhým dozvukem, legendární gong, žestě a zvon (a ztlumená hudba).
     */
    fun playPackReveal(rarityOrdinal: Int) {
        when (rarityOrdinal) {
            0 -> {}
            1 -> packPlay(sndPackRare)
            2 -> packPlay(sndPackEpic)
            else -> { duckMusic(duckFrac = 0.25f, durationMs = 3000L); packPlay(sndPackLegend) }
        }
    }

    /** Duplikát se rozpadl na prach – tiché třpytivé rozsypání. */
    fun playPackDust() = packPlay(sndPackDust)

    // ── Interní generátory ───────────────────────────────────────────────────

    private const val SAMPLE_RATE = 22050

    /** Sinus s obálkou (attack+decay). */
    private fun toneEnv(freq: Float, dur: Float, vol: Float): ShortArray {
        val n = (SAMPLE_RATE * dur).toInt()
        val buf = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = envelope(i, n)
            buf[i] = (sin(2 * PI * freq * t) * env * vol * Short.MAX_VALUE).toInt().toShort()
        }
        return buf
    }

    /** Bílý šum s obálkou. */
    private fun noise(dur: Float, vol: Float): ShortArray {
        val n = (SAMPLE_RATE * dur).toInt()
        val rng = java.util.Random(42)
        return ShortArray(n) { i ->
            (rng.nextGaussian() * envelope(i, n) * vol * Short.MAX_VALUE).toInt().toShort()
        }
    }

    /** Glissando (přejezd frekvence). */
    private fun sweep(freqFrom: Float, freqTo: Float, dur: Float, vol: Float): ShortArray {
        val n = (SAMPLE_RATE * dur).toInt()
        val buf = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val frac = i.toDouble() / n
            val freq = freqFrom + (freqTo - freqFrom) * frac
            phase += 2 * PI * freq / SAMPLE_RATE
            buf[i] = (sin(phase) * envelope(i, n) * vol * Short.MAX_VALUE).toInt().toShort()
        }
        return buf
    }

    /**
     * Zvonek: základní tón se dvěma alikvoty a exponenciálním dozvukem – zní čistěji
     * než sinus s lineární obálkou ([toneEnv]). [decay] = rychlost útlumu (vyšší = kratší).
     */
    private fun bell(freq: Float, dur: Float, vol: Float, decay: Float = 6f): ShortArray {
        val n = (SAMPLE_RATE * dur).toInt()
        val fadeOut = minOf(n, SAMPLE_RATE / 50)          // 20 ms na konci proti lupnutí
        return ShortArray(n) { i ->
            val t      = i.toDouble() / SAMPLE_RATE
            val attack = minOf(1.0, i / (SAMPLE_RATE * 0.004))
            val tail   = if (i > n - fadeOut) (n - i).toDouble() / fadeOut else 1.0
            val wave   = sin(2 * PI * freq * t) + 0.45 * sin(2 * PI * freq * 2 * t) + 0.20 * sin(2 * PI * freq * 3.01 * t)
            (wave / 1.65 * attack * exp(-decay * t) * tail * vol * Short.MAX_VALUE).toInt().toShort()
        }
    }

    /** Šum s exponenciálním útlumem (roztržení, záblesk, sypání prachu). */
    private fun noiseBurst(dur: Float, vol: Float, decay: Float): ShortArray {
        val n   = (SAMPLE_RATE * dur).toInt()
        val rng = java.util.Random()
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            (rng.nextGaussian() * 0.5 * exp(-decay * t) * vol * Short.MAX_VALUE)
                .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /** Smíchá zvuky přes sebe; každý začíná ve svém čase (v sekundách). Součet se ořízne. */
    private fun mix(vararg parts: Pair<Float, ShortArray>): ShortArray {
        val total = parts.maxOfOrNull { (at, a) -> (at * SAMPLE_RATE).toInt() + a.size } ?: 0
        val sum = IntArray(total)
        for ((at, a) in parts) {
            val off = (at * SAMPLE_RATE).toInt()
            for (i in a.indices) sum[off + i] += a[i]
        }
        return ShortArray(total) { sum[it].coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort() }
    }

    /** Jednoduché vítězné / porážkové fanfáry. */
    private fun fanfare(ascending: Boolean): ShortArray {
        val notes = if (ascending)
            listOf(523f, 659f, 784f, 1047f)
        else
            listOf(440f, 370f, 294f, 220f)
        return notes.map { f -> toneEnv(f, dur = 0.12f, vol = 0.35f) }.concat()
    }

    /** Krátkodobá obálka: lineární nástup 10 %, útlum posledních 30 %. */
    private fun envelope(i: Int, n: Int): Double {
        val attack  = n * 0.10
        val release = n * 0.30
        return when {
            i < attack       -> i / attack
            i > n - release  -> (n - i) / release
            else             -> 1.0
        }.coerceIn(0.0, 1.0)
    }

    /** Složí více ShortArray za sebou. */
    private operator fun ShortArray.plus(other: ShortArray): ShortArray {
        val result = ShortArray(size + other.size)
        copyInto(result)
        other.copyInto(result, size)
        return result
    }

    private fun List<ShortArray>.concat(): ShortArray {
        val total = sumOf { it.size }
        val result = ShortArray(total)
        var offset = 0
        forEach { arr -> arr.copyInto(result, offset); offset += arr.size }
        return result
    }

    // ── Přehrání na pozadí ───────────────────────────────────────────────────

    private fun playAsync(generate: () -> ShortArray) {
        if (!enabled) return
        Thread {
            runCatching {
                val samples = generate()
                val minBuf  = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val track = AudioTrack.Builder()
                    .setAudioAttributes(SFX_ATTRS)
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, samples.size * 2))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                // Čekáme, než se přehraje, pak uvolníme
                Thread.sleep((samples.size * 1000L / SAMPLE_RATE) + 50)
                track.stop()
                track.release()
            }
        }.start()
    }
}
