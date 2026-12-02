package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Test

/** Typografie popisů karet: číslovky a jednopísmenné předložky drží pevnou mezerou u sousedního slova. */
class GlueNumbersTest {
    private val N = " "

    @Test fun numberStaysWithFollowingWord() =
        assertEquals("Vyber si${N}1${N}kartu z${N}horních${N}4${N}karet.", glueNumbers("Vyber si 1 kartu z horních 4 karet."))

    @Test fun numberStaysWithPrecedingWord() =
        assertEquals("Zaútočí za${N}6. Hradby${N}+3, hrad${N}+5.", glueNumbers("Zaútočí za 6. Hradby +3, hrad +5."))

    @Test fun boldMarkersAndManualBreaksSurvive() =
        assertEquals("**Zahození:** útok${N}+3.\nLízni${N}2${N}karty.", glueNumbers("**Zahození:** útok +3.\nLízni 2 karty."))

    @Test fun shortPrepositionsAndConjunctions() =
        assertEquals("Hrad v${N}ohni a${N}hradby i${N}věž.", glueNumbers("Hrad v ohni a hradby i věž."))
}
