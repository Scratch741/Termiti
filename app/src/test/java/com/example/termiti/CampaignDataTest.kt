package com.example.termiti

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Hlídá, že kampaň drží pohromadě: obrazy, texty v obou jazycích, karty v balíčcích a mezihry. */
class CampaignDataTest {
    private val all = CampaignData.locations.flatMap { it.opponents }
    private fun lang(code: String) = JSONObject(File("src/main/assets/lang/$code.json").readText())

    @Test fun `souperi s jedinecnym id`() {
        assertEquals(77, all.size); assertEquals(77, all.map { it.id }.toSet().size)
        // Za posledním bossem příběhu je už jen výzva navíc
        assertEquals(listOf(CampaignData.FINAL_BOSS, "vyz_shadowbeast"), all.takeLast(2).map { it.id })
        assertTrue(all.any { it.id == CampaignData.HIDDEN_AFTER })
    }

    @Test fun `kazdy souper ma portret a texty`() {
        for (o in all) assertNotNull("${o.id}: portrét ${o.portrait}", avatarDrawableRes(o.portrait))
        for (code in listOf("cs", "en")) {
            val t = lang(code).getJSONObject("campaignOpponents")
            assertEquals("$code: jiní soupeři než v datech", all.map { it.id }.toSet(), t.keys().asSequence().toSet())
            for (o in all) for (k in listOf("name", "title", "desc", "before", "after"))
                assertTrue("$code ${o.id}.$k", t.getJSONObject(o.id).optString(k).isNotBlank())
        }
    }

    @Test fun `scenky a mezihry maji text ke kazdemu obrazu`() {
        assertTrue(all.map { it.id }.containsAll(CAMPAIGN_SCENES.keys + CAMPAIGN_INTERLUDES.map { it.after }))
        for (code in listOf("cs", "en")) {
            val r = lang(code)
            for (o in all) assertEquals("$code scénka ${o.id}", (CAMPAIGN_SCENES[o.id]?.let { it.art.size + it.end.size } ?: 0) + (if (o.id in BOSS_RISES) 1 else 0),
                r.getJSONObject("campaignOpponents").getJSONObject(o.id).optJSONArray("scene")?.length() ?: 0)
            for (i in CAMPAIGN_INTERLUDES + LOCATION_INTROS.values) assertEquals("$code mezihra ${i.id}", i.art.size,
                r.getJSONObject("campaignInterludes").getJSONObject(i.id).getJSONArray("scene").length())
        }
    }

    @Test fun `uvod lokace patri existujici lokaci`() {
        assertTrue(CampaignData.locations.map { it.id }.containsAll(LOCATION_INTROS.keys))
    }

    @Test fun `souper nezacina na svem cili`() {
        for (o in all) assertTrue("${o.id}: hrad ${o.aiCastle}, cíl ${o.aiWinTarget}", o.aiWinTarget > o.aiCastle)
    }

    @Test fun `balicky souperu maji jen existujici karty`() {
        val a = org.json.JSONArray(File("src/main/assets/cards.json").readText())
        val cards = (0 until a.length()).map { a.getJSONObject(it).getString("id") }.toSet()
        for (o in all) for (id in o.deckCardCounts.keys) assertTrue("${o.id}: karta $id", id in cards)
    }

    @Test fun everyOpponentHasTwoIntroPictures() {
        for (o in CampaignData.locations.flatMap { it.opponents })
            assertTrue("úvodní scénka ${o.id}", (CAMPAIGN_SCENES[o.id]?.art?.size ?: 0) >= 2)
    }
}
