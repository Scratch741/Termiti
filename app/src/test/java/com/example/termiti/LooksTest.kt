package com.example.termiti

import org.junit.Assert.*
import org.junit.Test

class LooksTest {
    private val all = AVATARS + CARD_BACK_SKINS + BANNER_SKINS + CASTLE_SETS.map { it.castle }
    private val base = PlayerProfile("Test")

    @Test fun `od zacatku jsou volne jen zakladni vzhledy`() {
        val free = all.filter { lookOwned(it, base) { false } }.toSet()
        assertEquals(setOf("player_icon_19", "player_icon_1", "player_icon_7", "card_back_frame", "banner_blue", "banner_red", "banner_green",
            "castle_player", "castle_player_10", "castle_player_12"), free)
        assertTrue(listOf(base.avatar, base.cardBackSkin, base.bannerSkin, base.castleSkin).all { it in free })
    }

    @Test fun `zamky patri existujicim vzhledum a souperum`() {
        val foes = CampaignData.locations.flatMap { it.opponents }.map { it.id }.toSet()
        LOOK_LOCKS.forEach { (id, l) ->
            assertTrue(id, id in all)
            if (l.boss != null) assertTrue("$id: ${l.boss}", l.boss in foes) else assertTrue(id, l.gold > 0 || l.gems > 0)
        }
    }

    @Test fun `nakup odecte cenu a odmena koupit nejde`() {
        val rich = base.copy(gold = 450, gems = 3)
        val p = boughtLook("player_icon_8", rich)!!   // 400 zlata a 3 krystaly
        assertEquals(50 to 0, p.gold to p.gems)
        assertTrue(lookOwned("player_icon_8", p) { false })
        assertNull(boughtLook("player_icon_8", p))
        assertNull(boughtLook("player_icon_8", rich.copy(gems = 2)))
        assertNull(boughtLook("player_icon_10", rich.copy(gold = 9999)))
        assertTrue(lookOwned("player_icon_10", base) { it == "gob_king" })
    }

    @Test fun `zamceny nasazeny vzhled se vrati na vychozi`() {
        val p = withoutLockedLooks(base.copy(avatar = "player_icon_34", cardBackSkin = "card_back_mesic", bannerSkin = "banner_red")) { it == "dra_werewolf" }
        assertEquals(listOf("player_icon_19", "card_back_mesic", "banner_red"), listOf(p.avatar, p.cardBackSkin, p.bannerSkin))
        assertEquals("card_back_frame", withoutLockedLooks(base.copy(cardBackSkin = "card_back_vlk")) { true }.cardBackSkin)   // zrušený rub
        val c = withoutLockedLooks(base.copy(castleSkin = "castle_player_27", wallSkin = "wall_player20")) { false }
        assertEquals("castle_player" to "wall_player5", c.castleSkin to c.wallSkin)
    }

    @Test fun `kazda ikona a kazdy rub bez vlastniho textu ma nazev`() {
        for (lang in listOf("cs", "en")) {
            val text = java.io.File("src/main/assets/lang/$lang.json").readText()
            val names = Regex("\"lookNames\": \"(.*)\"").find(text)!!.groupValues[1]
            val ids = AVATARS + (2..8).map { "card_back_frame_$it" } + listOf("duch", "brana", "drak_vejce", "lucerna", "mura").map { "card_back_$it" }
            assertEquals(emptyList<String>(), ids.filter { lookName(names, it).isBlank() })
            assertEquals(ids.size, ids.map { lookName(names, it) }.toSet().size)
        }
    }

    @Test fun `schopnosti se odemykaji postupne`() {
        val levels = PassiveAbility.entries.map { it.unlockLevel }
        assertEquals(levels.size, levels.toSet().size)
        assertEquals(2 to 20, levels.min() to levels.max())
    }
}
