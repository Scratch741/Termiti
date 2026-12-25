package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetNameTest {
    @Test fun `sablony nemaji v nazvu emoji`() =
        PRESET_DECKS.forEach { (name, _) -> assertTrue(name, name.first().isLetterOrDigit()) }

    @Test fun `ulozeny nazev ze sablony prijde o emoji, vlastni zustane`() {
        assertEquals("Útočník", withoutPresetEmoji("⚔️ Útočník"))
        assertEquals("Pekelný nájezd", withoutPresetEmoji("🔥 Pekelný nájezd"))
        assertEquals("Útočník", withoutPresetEmoji("Útočník"))
        assertEquals("🔥 Můj balíček", withoutPresetEmoji("🔥 Můj balíček"))
        assertEquals("!!!", withoutPresetEmoji("!!!"))
    }
}
