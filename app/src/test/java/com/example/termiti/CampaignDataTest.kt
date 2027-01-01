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
    private val allCards: List<Card> by lazy {
        val f = listOf("src/main/assets/cards.json", "app/src/main/assets/cards.json").map(::File).first { it.exists() }
        CardRepository.parseCardsJson(f.readText())
    }
    private fun lang(code: String) = JSONObject(File("src/main/assets/lang/$code.json").readText())

    @Test fun `souperi s jedinecnym id`() {
        assertEquals(75, all.size); assertEquals(75, all.map { it.id }.toSet().size)
        // Za posledním bossem příběhu je už jen výzva navíc
        assertEquals(listOf(CampaignData.FINAL_BOSS, "vyz_shadowbeast"), all.takeLast(2).map { it.id })
        assertTrue(all.any { it.id == CampaignData.HIDDEN_AFTER })
    }

    /** Věty pod obrázky: žádná prázdná a žádné dvě slepené do jedné (v angličtině to tak bylo u sedmi soupeřů). */
    @Test
    fun sceneTextsAreNotGluedTogether() {
        for (code in listOf("cs", "en")) for (part in listOf("campaignOpponents", "campaignInterludes")) {
            val o = lang(code).getJSONObject(part)
            for (id in o.keys()) {
                val s = o.getJSONObject(id).optJSONArray("scene") ?: continue
                for (i in 0 until s.length()) assertTrue("$code $id ${i + 1}: ${s.getString(i)}", s.getString(i).isNotBlank() && "\"\"" !in s.getString(i) && "“„" !in s.getString(i))
            }
        }
    }

    /** Každá stránka příběhu („||“ = další stránka se stejným obrazem) má text, který se dá přečíst najednou, a uzavřené uvozovky. */
    @Test fun storyPagesAreShortAndQuoted() {
        for (code in listOf("cs", "en")) { val o = lang(code).getJSONObject("campaignInterludes")
            for (id in o.keys()) { val s = o.getJSONObject(id).getJSONArray("scene")
                for (i in 0 until s.length()) for (p in s.getString(i).split("||")) {
                    assertTrue("$code $id: ${p.length} znaků: $p", p.trim().length in 15..420)
                    if (code == "cs") assertEquals("$id: uvozovky: $p", p.count { it == '„' }, p.count { it == '“' }) else assertEquals("$id: $p", 0, p.count { it == '"' } % 2)
                }
            }
        }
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

    /** Karty, které vznikají jen během hry (Hlava hydry, bomby…), soupeř v balíčku mít nesmí; výjimka jsou vlastní karty bossů B... */
    @Test
    fun opponentsHaveOnlyCollectibleCards() {
        val byId = allCards.associateBy { it.id }
        for (o in CampaignData.locations.flatMap { it.opponents }) for (id in o.deckCardCounts.keys)
            assertTrue("${o.name}: $id", id.startsWith("B") || !byId.getValue(id).isPlaceholder)
    }

    /** Lidé z Thodosu proti hráči neposílají gobliny ani ogry. */
    @Test
    fun villagersOfThodosHaveNoGoblins() {
        for (o in CampaignData.locations.first().opponents.filter { it.id == "gob_guard" || it.id == "gob_priest" })
            assertTrue(o.name, o.deckCardCounts.keys.none { it in setOf("046", "047", "113") })
    }

    /** Startovní balíček: 30 karet, nejvýš 4 stejné, nic, co by nový hráč nemohl vlastnit. */
    @Test
    fun starterDeckIsValid() {
        assertEquals(30, STARTER_DECK.values.sum())
        assertTrue(STARTER_DECK.all { (id, n) -> n in 1..4 && !allCards.first { it.id == id }.isPlaceholder })
    }

    /** Mapa světa má pro každou lokaci právě jeden bod uvnitř malby; Jiná dimenze jeden na soupeře. */
    @Test
    fun mapsHaveAPointForEachStop() {
        assertEquals(CampaignData.locations.size, WORLD_MAP.points.size)
        assertEquals(CampaignData.locations.first { it.id == "loc_portal" }.opponents.size, PORTAL_MAP.points.size)
        // Od kraje aspoň desetina výšky mapy, ať se vejde kroužek i jméno
        for ((m, ratio) in listOf(WORLD_MAP to WORLD_TILE * 3, PORTAL_MAP to 2.2f)) for (p in m.points) assertTrue("$p", p.x * ratio > .1f && (1 - p.x) * ratio > .1f && p.y in .2f..0.85f)
    }
}
