package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Test

class CardValueTest {
    @Test fun valueStaysWithPlayEffect() {
        assertEquals("Zaútočí za ně. **(17)**\n**Zahození:** hradby −8.", withValue("Zaútočí za ně.\n**Zahození:** hradby −8.", " **(17)**"))
        assertEquals("Attacks. **(5)** | **Discard:** walls −8.", withValue("Attacks. | **Discard:** walls −8.", " **(5)**"))
        assertEquals("Poškodí hrad −X/2. **(7)**", withValue("Poškodí hrad −X/2.", " **(7)**"))
        assertEquals("Bez hodnoty.", withValue("Bez hodnoty.", ""))
    }
}
