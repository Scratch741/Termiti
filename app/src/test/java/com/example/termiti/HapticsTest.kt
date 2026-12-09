package com.example.termiti

import org.junit.Assert.assertTrue
import org.junit.Test

class HapticsTest {
    @Test fun biggerHitVibratesLongerAndStronger() {
        val (ms2, a2) = Haptics.pulse(2, mine = true)
        val (ms10, a10) = Haptics.pulse(10, mine = true)
        assertTrue(ms10 > ms2 && a10 > a2)
    }
    @Test fun hitOnOpponentIsWeakerThanOnMe() {
        val (msO, aO) = Haptics.pulse(8, mine = false)
        val (msM, aM) = Haptics.pulse(8, mine = true)
        assertTrue(msO < msM && aO < aM)
    }
    @Test fun hugeHitIsCapped() {
        val (ms, a) = Haptics.pulse(60, mine = true)
        assertTrue(ms <= 180 && a <= 255)
    }
    @Test fun strengthScalesPulse() {
        val (msW, aW) = Haptics.pulse(8, mine = true, g = 0.5)
        val (msS, aS) = Haptics.pulse(8, mine = true, g = 1.5)
        assertTrue(msW < msS && aW < aS)
    }
}
