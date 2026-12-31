package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

class FriendsTest {
    private val s = LanguageManager.currentStrings
    private val utc = TimeZone.getTimeZone("UTC")
    private val day = 86_400_000L
    private val now = 20_000 * day + 3_600_000L   // jedna hodina po půlnoci

    @Test fun lastSeenCountsCalendarDays() {
        fun seen(at: Long) = lastSeenText(s, at, now, utc)
        assertEquals(s.frSeenToday, seen(now - 1_800_000L))
        assertEquals(s.frSeenYesterday, seen(now - 2 * 3_600_000L))   // před 2 hodinami, ale už včera
        assertEquals(s.frSeenDays.format(5), seen(now - 5 * day))
        assertEquals(s.frSeenLong, seen(now - 40 * day))
        assertEquals(s.frOfflineState, seen(0L))
        assertEquals(s.frSeenToday, seen(now + day))   // hodiny telefonu jdou pozadu
    }
}
