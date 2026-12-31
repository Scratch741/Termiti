package com.example.termiti

import com.example.termiti.CloudCodec.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CloudSaveTest {
    private val data: SaveData = mapOf(
        "termiti_profile" to mapOf("profile_json" to """{"name":"Žluťoučký","level":7}"""),
        "termiti_quests"  to mapOf("quest_reset_wall_ms" to 1_798_735_659_172L, "rerolled_today" to true, "n" to 3, "f" to 0.35f),
        "termiti_campaign" to mapOf("seen_scenes" to setOf("mz_sesit", "cit_lord"))
    )

    @Test fun `zaloha se nacte presne tak, jak se ulozila`() {
        val b = CloudCodec.decode(CloudCodec.encode(CloudBackup(55, "r1", 123L, data)))
        assertEquals(data, b.data)
        assertEquals(CloudCodec.hash(data), CloudCodec.hash(b.data))
        assertEquals(listOf<Any>(55, "r1", 123L), listOf<Any>(b.app, b.rev, b.savedAt))
    }

    @Test fun `otisk nezavisi na poradi, ale pozna kazdou zmenu`() {
        val jinak = data.entries.reversed().associate { it.key to it.value.entries.reversed().associate { e -> e.key to e.value } } +
            ("termiti_campaign" to mapOf("seen_scenes" to linkedSetOf("cit_lord", "mz_sesit")))
        assertEquals(CloudCodec.hash(data), CloudCodec.hash(jinak))
        assertNotEquals(CloudCodec.hash(data), CloudCodec.hash(data + ("termiti_quests" to data.getValue("termiti_quests") + ("n" to 4))))
        assertNotEquals(CloudCodec.hash(mapOf("a" to mapOf("k" to 1))), CloudCodec.hash(mapOf("a" to mapOf("k" to "1"))))
    }

    @Test fun `poskozena zaloha se nepouzije`() {
        val bytes = CloudCodec.encode(CloudBackup(55, "r1", 123L, data))
        assertThrows(Exception::class.java) { CloudCodec.decode(bytes.copyOf(bytes.size / 2)) }
        assertThrows(Exception::class.java) { CloudCodec.decode("nesmysl".toByteArray()) }
    }

    @Test fun `rozhodovani o zaloze`() {
        // první záloha, prázdný telefon bez zálohy
        assertEquals(Step.UPLOAD,  CloudCodec.decide("a", null, null, null, null))
        assertEquals(Step.NOTHING, CloudCodec.decide(null, null, null, null, null))
        // tenhle telefon: beze změny a po dalším hraní
        assertEquals(Step.NOTHING, CloudCodec.decide("a", "r1", "a", "r1", "a"))
        assertEquals(Step.UPLOAD,  CloudCodec.decide("b", "r1", "a", "r1", "a"))
        // nový telefon, jiný telefon mezitím hrál, jiný účet
        assertEquals(Step.ASK,     CloudCodec.decide(null, null, null, "r1", "a"))
        assertEquals(Step.ASK,     CloudCodec.decide("b", "r1", "b", "r2", "c"))
        assertEquals(Step.ASK,     CloudCodec.decide("b", null, null, "r1", "a"))
        // stejný obsah pod jinou značkou se jen převezme
        assertEquals(Step.ADOPT,   CloudCodec.decide("a", null, null, "r1", "a"))
        // hráč zvolil „Nechat telefon“ / „Začít znovu“ (značka bez otisku)
        assertEquals(Step.UPLOAD,  CloudCodec.decide("b", "r1", "", "r1", "a"))
        assertEquals(Step.NOTHING, CloudCodec.decide(null, "r1", "", "r1", "a"))
    }
}
