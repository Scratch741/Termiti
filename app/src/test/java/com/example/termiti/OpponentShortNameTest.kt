package com.example.termiti

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Cedulka pod portrétem na bojišti unese zhruba 13 znaků (písmo se zmenší nejvýš na 70 %). */
class OpponentShortNameTest {
    private fun lang(code: String) = JSONObject(File("src/main/assets/lang/$code.json").readText())

    @Test fun `jmena souperu kampane se vejdou do cedulky`() {
        for (code in listOf("cs", "en")) {
            val all = lang(code).getJSONObject("campaignOpponents")
            for (id in all.keys()) {
                val o = all.getJSONObject(id); val n = o.optString("short").ifBlank { o.getString("name") }
                assertTrue("$code $id: $n", n.length <= 13)
            }
        }
    }

    @Test fun `jmena souperu roguelike se vejdou do cedulky`() {
        for (code in listOf("cs", "en")) {
            val s = lang(code).getJSONObject("strings")
            val short = s.getString("rogueShortNames").split("|").associate { it.substringBefore("=") to it.substringAfter("=") }
            val names = s.keys().asSequence().filter { it.startsWith("rogueArch") }.flatMap { s.getString(it).split("|") }.toList()
            assertEquals("$code: krátké jméno bez soupeře", emptySet<String>(), short.keys - names.toSet())
            names.forEach { n -> assertTrue("$code: $n", (short[n] ?: n).length <= 13) }
        }
    }
}
