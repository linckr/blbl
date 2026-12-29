package blbl.cat3399.feature.video

import blbl.cat3399.core.model.VideoCard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoPublicationDatesTest {
    private fun card(aid: Long = 1, date: Long? = null) = VideoCard(
        bvid = "", cid = 1, aid = aid, title = "Test", coverUrl = "", durationSec = 1,
        ownerName = "", ownerFace = null, view = null, danmaku = null, pubDate = date, pubDateText = null,
    )

    @Test fun existingDatesAvoidRequestsAndFetchedDatesAreCached() = runTest {
        var calls = 0
        val repository = VideoPublicationDateRepository(fetch = { calls++; 123L })
        assertEquals(456L, repository.get(card(date = 456)))
        assertEquals(0, calls)
        assertEquals(123L, repository.get(card()))
        assertEquals(123L, repository.get(card()))
        assertEquals(1, calls)
    }

    @Test fun failuresAreThrottledButRetriedAfterFiveMinutes() = runTest {
        var calls = 0
        var now = 0L
        val repository = VideoPublicationDateRepository(fetch = { calls++; null }, nowMs = { now })
        assertNull(repository.get(card()))
        assertNull(repository.get(card()))
        assertEquals(1, calls)
        now = 300_001L
        assertNull(repository.get(card()))
        assertEquals(2, calls)
    }

    @Test fun cancelledLoadsAreNotCachedAsFailures() = runTest {
        var calls = 0
        val repository = VideoPublicationDateRepository(fetch = {
            if (++calls == 1) throw CancellationException("recycled")
            123L
        })
        try { repository.get(card()) } catch (_: CancellationException) {}
        assertEquals(123L, repository.get(card()))
        assertEquals(2, calls)
    }

    @Test fun requestConcurrencyIsLimited() = runTest {
        var active = 0
        var maxActive = 0
        val repository = VideoPublicationDateRepository(fetch = {
            active++
            maxActive = maxOf(maxActive, active)
            delay(100)
            active--
            123L
        })
        (1L..12L).map { aid -> async { repository.get(card(aid)) } }.awaitAll()
        assertTrue(maxActive <= 3)
        assertEquals(3, maxActive)
    }
}
