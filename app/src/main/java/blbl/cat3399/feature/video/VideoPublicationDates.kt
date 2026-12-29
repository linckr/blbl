package blbl.cat3399.feature.video

import blbl.cat3399.core.api.BiliApi
import blbl.cat3399.core.model.VideoCard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** APP recommendation cards may omit pubdate. Fill visible cards without delaying the feed. */
internal class VideoPublicationDateRepository(
    private val fetch: suspend (VideoCard) -> Long?,
    private val nowMs: () -> Long = System::currentTimeMillis,
) {
    private data class Cached(val date: Long?, val atMs: Long)
    private val cache = LinkedHashMap<Long, Cached>(256, 0.75f, true)
    private val requests = Semaphore(3)

    suspend fun get(card: VideoCard): Long? {
        card.pubDate?.takeIf { it > 0L }?.let { return it }
        val aid = card.aid?.takeIf { it > 0L } ?: return null
        return requests.withPermit {
            val cached = synchronized(cache) { cache[aid] }
            if (cached != null && (cached.date != null || nowMs() - cached.atMs < 300_000L)) {
                return@withPermit cached.date
            }
            val date = try {
                fetch(card)?.takeIf { it > 0L }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null // A missing date must not break video browsing.
            }
            synchronized(cache) {
                cache[aid] = Cached(date, nowMs())
                while (cache.size > 256) cache.remove(cache.keys.first())
            }
            date
        }
    }
}

internal val videoPublicationDates = VideoPublicationDateRepository(fetch = { card ->
    BiliApi.videoDetail(card.aid ?: 0L).pubDateSec
})
