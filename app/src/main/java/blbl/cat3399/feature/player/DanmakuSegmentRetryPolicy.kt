package blbl.cat3399.feature.player

internal class DanmakuSegmentRetryPolicy(
    private val maxFailures: Int = DEFAULT_MAX_FAILURES,
    private val backoffMs: LongArray = DEFAULT_BACKOFF_MS,
) {
    private data class FailureState(
        val count: Int,
        val nextRetryAtUptimeMs: Long,
    )

    private val failures = HashMap<Int, FailureState>()

    fun canAttempt(segmentIndex: Int, nowUptimeMs: Long): Boolean {
        val state = failures[segmentIndex] ?: return true
        if (state.count >= maxFailures) return false
        return nowUptimeMs >= state.nextRetryAtUptimeMs
    }

    fun recordSuccess(segmentIndex: Int) {
        failures.remove(segmentIndex)
    }

    /**
     * Records a transient fetch failure for [segmentIndex].
     * Returns true when retries are exhausted and the segment will not be retried again.
     */
    fun recordFailure(segmentIndex: Int, nowUptimeMs: Long): Boolean {
        val nextCount = (failures[segmentIndex]?.count ?: 0) + 1
        if (nextCount >= maxFailures) {
            failures[segmentIndex] = FailureState(count = nextCount, nextRetryAtUptimeMs = Long.MAX_VALUE)
            return true
        }
        val delayMs = backoffMs.getOrElse(nextCount - 1) { backoffMs.lastOrNull() ?: 0L }.coerceAtLeast(0L)
        failures[segmentIndex] = FailureState(count = nextCount, nextRetryAtUptimeMs = nowUptimeMs + delayMs)
        return false
    }

    fun retainRange(minSegment: Int, maxSegment: Int) {
        val it = failures.keys.iterator()
        while (it.hasNext()) {
            val seg = it.next()
            if (seg !in minSegment..maxSegment) it.remove()
        }
    }

    fun clear() {
        failures.clear()
    }

    companion object {
        internal const val DEFAULT_MAX_FAILURES = 3
        internal val DEFAULT_BACKOFF_MS = longArrayOf(5_000L, 15_000L)
    }
}
