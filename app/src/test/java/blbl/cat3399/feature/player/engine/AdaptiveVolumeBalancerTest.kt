package blbl.cat3399.feature.player.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class AdaptiveVolumeBalancerTest {
    private val sampleRate = 8000

    private fun outputRms(amplitude: Double): Double {
        val balance = AdaptiveVolumeBalancer().apply { configure(sampleRate, 8.0) }
        var sum = 0.0
        repeat(sampleRate * 18) { index ->
            val sample = amplitude * sin(2 * Math.PI * 440 * index / sampleRate)
            val output = sample * balance.frameGain(sample * sample, abs(sample))
            if (index >= sampleRate * 17) sum += output * output
        }
        return sqrt(sum / sampleRate)
    }

    @Test fun quietAndLoudProgramsConverge() {
        val quiet = outputRms(0.06)
        val loud = outputRms(0.6)
        assertEquals(0.1, quiet, 0.005)
        assertEquals(0.1, loud, 0.005)
        assertTrue(loud / quiet < 1.1)
    }

    @Test fun silenceDoesNotAccumulateBoost() {
        val balance = AdaptiveVolumeBalancer().apply { configure(sampleRate, 8.0) }
        repeat(sampleRate * 30) { assertEquals(1.0, balance.frameGain(0.0, 0.0), 0.0) }
    }

    @Test fun suddenFullScalePeakIsLimitedAndGainRecovers() {
        val balance = AdaptiveVolumeBalancer().apply { configure(sampleRate, 8.0) }
        repeat(sampleRate * 15) { balance.frameGain(0.0025, 0.05) }
        val peakGain = balance.frameGain(1.0, 1.0)
        assertTrue(peakGain <= 0.891251)
        var recovered = peakGain
        repeat(sampleRate) { recovered = balance.frameGain(0.0025, 0.05) }
        assertTrue(recovered > peakGain * 2)
    }

    @Test fun newMediaResetsPreviousGain() {
        val balance = AdaptiveVolumeBalancer().apply { configure(sampleRate, 8.0) }
        repeat(sampleRate * 15) { balance.frameGain(0.0025, 0.05) }
        balance.configure(sampleRate, 8.0)
        assertEquals(1.0, balance.frameGain(0.0025, 0.05), 1e-9)
    }
}
