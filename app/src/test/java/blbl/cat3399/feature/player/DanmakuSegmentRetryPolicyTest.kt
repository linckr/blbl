package blbl.cat3399.feature.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DanmakuSegmentRetryPolicyTest {
    @Test
    fun backsOffTransientFailuresAndStopsAfterMaxAttempts() {
        val policy = DanmakuSegmentRetryPolicy(maxFailures = 3, backoffMs = longArrayOf(5_000L, 15_000L))
        assertTrue(policy.canAttempt(segmentIndex = 2, nowUptimeMs = 1_000L))

        assertFalse(policy.recordFailure(segmentIndex = 2, nowUptimeMs = 1_000L))
        assertFalse(policy.canAttempt(segmentIndex = 2, nowUptimeMs = 5_999L))
        assertTrue(policy.canAttempt(segmentIndex = 2, nowUptimeMs = 6_000L))

        assertFalse(policy.recordFailure(segmentIndex = 2, nowUptimeMs = 6_000L))
        assertFalse(policy.canAttempt(segmentIndex = 2, nowUptimeMs = 20_999L))
        assertTrue(policy.canAttempt(segmentIndex = 2, nowUptimeMs = 21_000L))

        assertTrue(policy.recordFailure(segmentIndex = 2, nowUptimeMs = 21_000L))
        assertFalse(policy.canAttempt(segmentIndex = 2, nowUptimeMs = Long.MAX_VALUE / 2))
    }

    @Test
    fun clearsFailureStateOnSuccessOrReset() {
        val policy = DanmakuSegmentRetryPolicy()
        assertFalse(policy.recordFailure(segmentIndex = 1, nowUptimeMs = 1_000L))
        assertFalse(policy.canAttempt(segmentIndex = 1, nowUptimeMs = 2_000L))

        policy.recordSuccess(segmentIndex = 1)
        assertTrue(policy.canAttempt(segmentIndex = 1, nowUptimeMs = 2_000L))

        policy.recordFailure(segmentIndex = 3, nowUptimeMs = 1_000L)
        policy.clear()
        assertTrue(policy.canAttempt(segmentIndex = 3, nowUptimeMs = 1_000L))
    }
}
