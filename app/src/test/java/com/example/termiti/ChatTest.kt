package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

class ChatTest {
    private val prague = TimeZone.getTimeZone("Europe/Prague")

    /** Dnešní zpráva má jen hodiny, starší i datum; den se mění o půlnoci hráče, ne světového času. */
    @Test fun messageTime() {
        val now = 1_798_761_600_000L   // 1. 1. 2027 0:00 UTC = 1:00 v Praze
        assertEquals("1:00", chatTime(now, now, prague))
        assertEquals("0:10", chatTime(now - 50 * 60_000L, now, prague))
        assertEquals("31. 12. 23:30", chatTime(now - 90 * 60_000L, now, prague))
    }
}
