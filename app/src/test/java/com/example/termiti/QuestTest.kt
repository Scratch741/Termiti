package com.example.termiti

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class QuestTest {

    @Test fun `trojice ma z kazde skupiny jeden ukol`() {
        repeat(500) { seed ->
            val day = rollDailyQuests(Random(seed))
            assertEquals(QuestGroup.entries, day.map { it.type.group })
        }
    }

    @Test fun `vymena vzdy da jiny druh ze stejne skupiny`() {
        QuestType.entries.forEach { type ->
            repeat(200) { seed ->
                val new = rollQuest(type.group, not = type, Random(seed))
                assertEquals(type.group, new.type.group)
                assertNotEquals(type, new.type)
            }
        }
    }

    @Test fun `kazdy druh ma sablonu a odmenu`() {
        QuestType.entries.forEach { type ->
            val pool = QUEST_POOL.filter { it.type == type }.sortedBy { it.target }
            assertTrue("$type nemá šablonu", pool.isNotEmpty())
            pool.zipWithNext { a, b -> assertTrue("$type: těžší má dát víc", b.rewardGold > a.rewardGold && b.rewardXp > a.rewardXp && b.rewardGems >= a.rewardGems) }
        }
    }

    @Test fun `za vyhry jsou vzdy diamanty a ulozeny ukol dostane nove odmeny`() {
        assertTrue(QUEST_POOL.filter { it.type.group == QuestGroup.WIN }.all { it.rewardGems > 0 })
        val t = QUEST_POOL.first { it.type == QuestType.WIN_GAMES && it.target == 3 }
        val old = t.copy(id = "x", progress = 2, rewardGems = 0)
        assertEquals(t.copy(id = "x", progress = 2), old.withCurrentReward())
        val paid = old.copy(progress = 3, claimed = true)
        assertEquals(paid, paid.withCurrentReward())
    }

    @Test fun `tvary podle poctu`() {
        val cs = "Vyhraj %d hru|Vyhraj %d hry|Vyhraj %d her"
        assertEquals("Vyhraj 1 hru", pluralText(cs, 1))
        assertEquals("Vyhraj 3 hry", pluralText(cs, 3))
        assertEquals("Vyhraj 5 her", pluralText(cs, 5))
        assertEquals("Win 1 game", pluralText("Win %d game|Win %d games", 1))
        assertEquals("Win 3 games", pluralText("Win %d game|Win %d games", 3))
        assertEquals("Postav 60 hradu", pluralText("Postav %d hradu", 60))
    }
}
