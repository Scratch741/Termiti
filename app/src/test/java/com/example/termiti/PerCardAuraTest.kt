package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Test

/** Aury „za zahranou kartu typu X surovina“ (Válečné bubny, Válečný zápal, Magický proud). */
class PerCardAuraTest {
    @Test fun auraGivesGainForCastTurnAndTwoFullTurns() {
        val p = PlayerState()
        p.addAura(AURA_ZEAL, 2, 2)
        assertEquals(listOf(CardEffect.GainResourcePerCardPlayed(ResourceType.CHAOS, 2, "Útok")), p.perCardGains())
        p.generateResources()                       // začátek dalšího tahu: aura ještě platí
        assertEquals(1, p.perCardGains().size)
        p.generateResources()                       // druhý další tah: „0“, platí do konce tahu
        assertEquals(0, p.auras.single().turnsLeft)
        assertEquals(1, p.perCardGains().size)
        p.expireAuras()                             // konec tahu: pryč
        assertEquals(0, p.perCardGains().size)
    }

    @Test fun kindsMapToResourceAndCardType() {
        assertEquals(ResourceType.ATTACK to "Útok", PER_CARD_AURAS[AURA_DRUMS])
        assertEquals(ResourceType.CHAOS to "Magie", PER_CARD_AURAS[AURA_FLOW])
    }

    @Test fun thisTurnGainsAndAuraGainsAdd() {
        val p = PlayerState()
        p.gainResourcePerCardPlayed.add(CardEffect.GainResourcePerCardPlayed(ResourceType.MAGIC, 1, null))
        p.addAura(AURA_DRUMS, 2, 2)
        assertEquals(2, p.perCardGains().size)
        assertEquals(1, p.auraCardGains().size)
    }
}
