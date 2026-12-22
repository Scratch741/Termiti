package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Test

/** Popisek odznaku aury: jen část karty od klíčového slova. */
class AuraPartTest {
    @Test fun keepsOnlyAuraOrCurse() {
        assertEquals("**Aura (2):** zaútočí za 5.", auraPart("Zaútočí za 5.\n**Aura (2):** zaútočí za 5."))
        assertEquals("**Aura (2):** za každou zahranou kartu **ÚTOK** útok +2.", auraPart("Zaútočí za 3. **Aura (2):** za každou zahranou kartu **ÚTOK** útok +2."))
        assertEquals("**Aura (∞):** tvé kletby jsou 2× silnější.", auraPart("Sešle na soupeře kletbu.\n**Aura (∞):** tvé kletby jsou 2× silnější."))
        assertEquals("**Curse (3):** castle −3.", auraPart("Attack for 4. **Curse (3):** castle −3."))
        assertEquals("Nemůžeš přijít o hrad.", auraPart("Nemůžeš přijít o hrad."))
    }
}
