package com.example.termiti

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Vibrace při zásahu hradu/hradby a při větší stavbě. Síla roste s poškozením; zásah do mého hradu
 * je silnější než do soupeřova. Vypíná se v nastavení ([GameSettings.haptics]), sílu násobí
 * [GameSettings.hapticsStrength] (posuvník 0–200 %).
 */
object Haptics {
    private var vibrator: Vibrator? = null
    private var last = 0L
    private val main by lazy { Handler(Looper.getMainLooper()) }

    /** Stavba (hrad + hradby jednoho kroku) od této hodnoty zavibruje – jen významnější karty. */
    const val BUILD_MIN = 8

    fun init(context: Context) {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        else @Suppress("DEPRECATION") (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
    }

    /** Násobek síly z nastavení (posuvník 0–1 → 0–2×, výchozí 0,5 = 1×). */
    private val gain get() = (GameSettings.hapticsStrength * 2f).toDouble().coerceIn(0.05, 2.0)

    /** Délka (ms) a síla (1–255) vibrace pro [damage]; [mine] = zásah mě; [g] = násobek síly. Veřejné kvůli testu. */
    fun pulse(damage: Int, mine: Boolean, g: Double = 1.0): Pair<Long, Int> {
        val k = if (mine) 1.0 else 0.6
        val ms = (((18 + damage * 7) * k).coerceIn(12.0, 180.0) * (0.4 + 0.6 * g)).toLong().coerceAtLeast(8)
        val amp = ((50 + damage * 14) * k * g).toInt().coerceIn(1, 255)
        return ms to amp
    }

    private fun play(times: LongArray, amps: IntArray) {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        // Android 7 (jen testovací build perf) nezná VibrationEffect
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) { @Suppress("DEPRECATION") runCatching { v.vibrate(times, -1) }; return }
        val effect = if (v.hasAmplitudeControl()) VibrationEffect.createWaveform(times, amps, -1)
                     else VibrationEffect.createWaveform(times, -1)
        runCatching { v.vibrate(effect) }
    }

    /** „Ne“: kartu nejde zahrát (dvě krátká ťuknutí). */
    fun deny() {
        if (!GameSettings.haptics) return
        val a = (140 * gain).toInt().coerceIn(1, 255)
        play(longArrayOf(0, 28, 70, 28), intArrayOf(0, a, 0, a))
    }

    /** Zásah za [damage] (součet hradu a hradby jednoho kroku animace); [delayMs] = až s dopadem animace. */
    fun hit(damage: Int, mine: Boolean, delayMs: Long = 0) {
        if (damage <= 0 || !GameSettings.haptics) return
        if (delayMs > 0) { main.postDelayed({ hit(damage, mine) }, delayMs); return }
        // Víc dopadů ve stejném okamžiku (hrad + hradba, obě strany) → jedna vibrace
        val now = SystemClock.uptimeMillis()
        if (now - last < 40) return
        last = now
        val (ms, amp) = pulse(damage, mine, gain)
        // Velký zásah: úder + dozvuk
        if (damage >= 15) play(longArrayOf(0, ms, 60, (ms * 0.8).toLong()), intArrayOf(0, amp, 0, amp / 2))
        else play(longArrayOf(0, ms), intArrayOf(0, amp))
    }

    /**
     * Dopad stavebního efektu (štít Pevnosti dosedne, kvádr dopadne…) – úder jako zásah, síla podle
     * přírůstku [amount] (slabší karta = slabší), u velké stavby s dozvukem.
     */
    fun impact(amount: Int) {
        if (amount <= 0 || !GameSettings.haptics) return
        val now = SystemClock.uptimeMillis()
        if (now - last < 40) return
        last = now
        val (ms, amp) = pulse(amount, mine = true, g = gain * 0.85)
        if (amount >= 12) play(longArrayOf(0, ms, 40, (ms * 1.2).toLong()), intArrayOf(0, amp, 0, amp / 3))
        else play(longArrayOf(0, ms), intArrayOf(0, amp))
    }

    /**
     * Zničený hrad soupeře se rozpadá: lehké doznívající chvění (~0,9 s). Začne až po vibraci
     * posledního zásahu (ta by ho jinak přerušila).
     */
    fun crumble() {
        if (!GameSettings.haptics) return
        main.postDelayed({
            val g = gain
            val amps = intArrayOf(0, 90, 20, 70, 15, 55, 10, 40, 0, 25).map { (it * g).toInt().coerceIn(0, 255) }.toIntArray()
            play(longArrayOf(0, 70, 40, 90, 40, 110, 50, 120, 60, 140), amps)
            last = SystemClock.uptimeMillis()
        }, 260)
    }

    /**
     * Šimrání: přibyla mi surovina (každý dopadlý žeton / přírůstek na začátku tahu). Nejslabší možné
     * ťuknutí; nepřeruší silnější vibraci, která právě běží.
     */
    fun tickle() {
        if (!GameSettings.haptics) return
        val now = SystemClock.uptimeMillis()
        if (now - last < 160 || now - lastTickle < 45) return
        lastTickle = now
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val g = gain
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK))
            VibrationEffect.startComposition().addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (0.3f * g.toFloat()).coerceIn(0.02f, 1f)).compose()
        else if (v.hasAmplitudeControl()) VibrationEffect.createOneShot(12, (30 * g).toInt().coerceIn(3, 60))
        else return   // bez řízení síly by „šimrání“ bylo plné bzučení
        runCatching { v.vibrate(effect) }
    }
    private var lastTickle = 0L

    /** Stavba za [amount] (od [BUILD_MIN]): tři krátká stoupající ťuknutí jako kladené kameny. */
    fun build(amount: Int, delayMs: Long = 0) {
        if (amount < BUILD_MIN || !GameSettings.haptics) return
        if (delayMs > 0) { main.postDelayed({ build(amount) }, delayMs); return }
        val now = SystemClock.uptimeMillis()
        if (now - last < 40) return
        last = now
        val g = gain
        val base = ((30 + amount * 4) * g).toInt().coerceIn(1, 200)
        val ms = (22 * (0.5 + 0.5 * g)).toLong().coerceAtLeast(10)
        play(longArrayOf(0, ms, 55, ms, 55, ms + 8),
             intArrayOf(0, (base * .6).toInt().coerceAtLeast(1), 0, (base * .8).toInt().coerceAtLeast(1), 0, base))
    }
}
