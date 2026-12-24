package com.example.termiti

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Vysvětlivky u velkého náhledu karty musí sedět s tím, co má karta napsané v textu. */
class CardKeywordsTest {
    private fun file(p: String) = listOf("src/main/assets/$p", "app/src/main/assets/$p").map(::File).first { it.exists() }.readText()

    @Test
    fun everyWrittenKeywordIsExplained() {
        val cards = CardRepository.parseCardsJson(file("cards.json"))
        val pack = LanguagePack.fromJson(JSONObject(file("lang/cs.json")))
        val texts = JSONObject(file("lang/cs.json")).getJSONObject("cards")
        val s = pack.strings
        var checked = 0
        val wrong = mutableListOf<String>()
        for (c in cards) {
            val desc = texts.optJSONObject(c.id)?.optString("desc") ?: continue
            // Bez textu: klíčová slova musí poznat samy efekty karty (jiný jazyk, vlastní překlad)
            val got = cardKeywords(c, "", s)
            fun has(k: CardKeyword, written: Boolean) { if (written) { checked++; if (k !in got) wrong += "${c.id} chybí $k: $desc" } }
            has(CardKeyword.COMBO, "[Combo]" in desc)
            has(CardKeyword.DISCARD, "**Zahození" in desc); has(CardKeyword.DECISION, "**Rozhodnutí" in desc)
            has(CardKeyword.THIS_TURN, "**Toto kolo" in desc)
            has(CardKeyword.AURA, Regex("\\baur[auy]?\\b|\\baurou\\b", RegexOption.IGNORE_CASE).containsMatchIn(desc))
            has(CardKeyword.CURSE, Regex("\\bklet(ba|bu|by|eb)\\b", RegexOption.IGNORE_CASE).containsMatchIn(desc))
            val withText = cardKeywords(c, desc, s)
            if (withText != got) wrong += "${c.id} text dává $withText, efekty $got: $desc"
        }
        assertEquals("", wrong.joinToString("\n"))
        assertTrue("prověřeno jen $checked", checked > 80)
    }
}
