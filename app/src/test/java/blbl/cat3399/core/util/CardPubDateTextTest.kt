package blbl.cat3399.core.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class CardPubDateTextTest {
    private val now = Calendar.getInstance().apply {
        clear()
        set(2026, Calendar.OCTOBER, 5, 12, 0, 0)
    }.timeInMillis

    @Test fun recentDatesUseRelativeTime() {
        assertEquals("刚刚", Format.cardPubDateText((now - 30_000) / 1000, now))
        assertEquals("23分钟前", Format.cardPubDateText((now - 23 * 60_000) / 1000, now))
        assertEquals("3小时前", Format.cardPubDateText((now - 3 * 3_600_000) / 1000, now))
    }

    @Test fun olderDatesAreCompactButRetainYearAcrossYears() {
        assertEquals("10-01", Format.cardPubDateText((now - 4 * 86_400_000L) / 1000, now))
        val lastYear = Calendar.getInstance().apply {
            clear()
            set(2025, Calendar.DECEMBER, 31, 12, 0, 0)
        }.timeInMillis
        assertEquals("2025-12-31", Format.cardPubDateText(lastYear / 1000, now))
    }

    @Test fun missingOrOverflowDatesStayEmpty() {
        assertEquals("", Format.cardPubDateText(0, now))
        assertEquals("", Format.cardPubDateText(-1, now))
        assertEquals("", Format.cardPubDateText(Long.MAX_VALUE, now))
    }
}
