package com.example.termiti

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Vibrace při zásahu hradu/hradby. Síla roste s poškozením; zásah do mého hradu je silnější než
 * do soupeřova. Vypíná se v nastavení ([GameSettings.haptics]).
 */
object Haptics {
    private var vibrator: Vibrator? = null
    private var last = 0L

    fun init(context: Context) {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        else @Suppress("DEPRECATION") (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
    }

    /** Délka (ms) a síla (1–255) vibrace pro [damage]; [mine] = zásah mě. Veřejné kvůli testu. */
    fun pulse(damage: Int, mine: Boolean): Pair<Long, Int> {
        val k = if (mine) 1.0 else 0.6
        val ms = ((18 + damage * 7) * k).toLong().coerceIn(12, 180)
        val amp = ((50 + damage * 14) * k).toInt().coerceIn(30, 255)
        return ms to amp
    }

    /** „Ne“: kartu nejde zahrát (dvě krátká ťuknutí). */
    fun deny() {
        if (!GameSettings.haptics) return
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        val t = longArrayOf(0, 28, 70, 28)
        val effect = if (v.hasAmplitudeControl()) VibrationEffect.createWaveform(t, intArrayOf(0, 140, 0, 140), -1)
                     else VibrationEffect.createWaveform(t, -1)
        runCatching { v.vibrate(effect) }
    }

    /** Zásah za [damage] (součet hradu a hradby jednoho kroku animace). */
    fun hit(damage: Int, mine: Boolean) {
        if (damage <= 0 || !GameSettings.haptics) return
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        // Víc dopadů ve stejném okamžiku (hrad + hradba, obě strany) → jedna vibrace
        val now = SystemClock.uptimeMillis()
        if (now - last < 40) return
        last = now
        val (ms, amp) = pulse(damage, mine)
        val effect = if (damage >= 15) {
            // Velký zásah: úder + dozvuk
            val tail = (ms * 0.8).toLong()
            if (v.hasAmplitudeControl()) VibrationEffect.createWaveform(longArrayOf(0, ms, 60, tail), intArrayOf(0, amp, 0, amp / 2), -1)
            else VibrationEffect.createWaveform(longArrayOf(0, ms, 60, tail), -1)
        } else VibrationEffect.createOneShot(ms, if (v.hasAmplitudeControl()) amp else VibrationEffect.DEFAULT_AMPLITUDE)
        runCatching { v.vibrate(effect) }
    }
}
