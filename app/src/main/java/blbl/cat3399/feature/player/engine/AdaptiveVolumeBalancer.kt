package blbl.cat3399.feature.player.engine

import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.pow

/** RMS approximation, not BS.1770 LUFS. Channels share gain to preserve stereo balance. */
internal class AdaptiveVolumeBalancer {
    private var windowFrames = 4800
    private var frames = 0
    private var energy = 0.0
    private var programEnergy: Double? = null
    private var maxBoostDb = 6.0
    private var targetDb = 0.0
    private var gainDb = 0.0
    private var limiterGain = 1.0
    private var attackAlpha = 0.0
    private var releaseAlpha = 0.0
    private var limiterReleaseAlpha = 0.0

    fun configure(sampleRate: Int, maxBoostDb: Double) {
        val rate = sampleRate.coerceAtLeast(8000)
        windowFrames = maxOf(1, rate / 10)
        this.maxBoostDb = maxBoostDb
        attackAlpha = 1.0 - exp(-1.0 / (rate * 0.4))
        releaseAlpha = 1.0 - exp(-1.0 / (rate * 3.0))
        limiterReleaseAlpha = 1.0 - exp(-1.0 / (rate * 0.15))
        frames = 0
        energy = 0.0
        programEnergy = null
        targetDb = 0.0
        gainDb = 0.0
        limiterGain = 1.0
    }

    fun frameGain(meanSquare: Double, peak: Double): Double {
        energy += meanSquare
        if (++frames >= windowFrames) {
            val average = energy / frames
            // Silence must not train the controller to amplify the noise floor.
            if (average > 1e-5) {
                val previous = programEnergy
                val integrationAlpha = 1.0 - exp(-0.1 / 3.0)
                val measured = if (previous == null) average else previous + integrationAlpha * (average - previous)
                programEnergy = measured
                targetDb = (-20.0 - 10.0 * log10(measured)).coerceIn(-16.0, maxBoostDb)
            }
            frames = 0
            energy = 0.0
        }
        val alpha = if (targetDb < gainDb) attackAlpha else releaseAlpha
        gainDb += alpha * (targetDb - gainDb)
        val gain = 10.0.pow(gainDb / 20.0)
        val boostedPeak = peak * gain
        // Linked fast compressor above -6 dBFS; recover smoothly after transient peaks.
        val required = if (boostedPeak > KNEE) {
            minOf(CEILING, KNEE * (boostedPeak / KNEE).pow(0.25)) / boostedPeak
        } else 1.0
        limiterGain = if (required < limiterGain) required else limiterGain + limiterReleaseAlpha * (required - limiterGain)
        return gain * limiterGain
    }

    private companion object {
        const val KNEE = 0.5011872336 // -6 dBFS
        const val CEILING = 0.8912509381 // -1 dBFS sample peak, not true peak
    }
}
