package blbl.cat3399.feature.player.engine

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import blbl.cat3399.feature.player.AudioBalanceLevel
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs

/** PCM normalization on the audio thread; no vendor AudioEffect implementation required. */
@UnstableApi
internal class VolumeBalanceAudioProcessor(level: AudioBalanceLevel = AudioBalanceLevel.Off) : BaseAudioProcessor() {
    @Volatile private var requestedLevel = level
    private var appliedLevel = level
    private val balancer = AdaptiveVolumeBalancer()
    private var encoding = C.ENCODING_PCM_16BIT
    private var channels = 2
    private var sampleRate = 48_000
    private var frameSamples = DoubleArray(2)
    private val resetGeneration = AtomicInteger(1)
    private var appliedResetGeneration = 0

    fun setLevel(level: AudioBalanceLevel) { requestedLevel = level }
    fun resetForNewMedia() { resetGeneration.incrementAndGet() }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT && inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        if (encoding != inputAudioFormat.encoding || channels != inputAudioFormat.channelCount || sampleRate != inputAudioFormat.sampleRate) {
            resetGeneration.incrementAndGet()
        }
        encoding = inputAudioFormat.encoding
        channels = inputAudioFormat.channelCount
        sampleRate = inputAudioFormat.sampleRate
        if (frameSamples.size < channels) {
            frameSamples = DoubleArray(channels)
        }
        return inputAudioFormat
    }

    // Seeking flushes PCM buffers; retain the same program gain to avoid a volume jump.
    override fun onFlush() {}
    override fun onReset() { resetGeneration.incrementAndGet() }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        val nextLevel = requestedLevel
        val reset = resetGeneration.get()
        if (nextLevel != appliedLevel || reset != appliedResetGeneration) {
            appliedResetGeneration = reset
            appliedLevel = nextLevel
            val boost = when (nextLevel) {
                AudioBalanceLevel.High -> 8.0
                AudioBalanceLevel.Medium -> 6.0
                AudioBalanceLevel.Low -> 3.0
                AudioBalanceLevel.Off -> 0.0
            }
            balancer.configure(sampleRate, boost)
        }
        val output = replaceOutputBuffer(inputBuffer.remaining()).order(ByteOrder.nativeOrder())
        if (nextLevel == AudioBalanceLevel.Off) {
            output.put(inputBuffer).flip()
            return
        }
        inputBuffer.order(ByteOrder.nativeOrder())
        val isFloat = encoding == C.ENCODING_PCM_FLOAT
        val bytesPerSample = if (isFloat) 4 else 2
        val chCount = channels
        val invChannels = 1.0 / chCount
        val frameBytes = bytesPerSample * chCount
        val samples = frameSamples
        while (inputBuffer.remaining() >= frameBytes) {
            var sumSquares = 0.0
            var peak = 0.0
            for (ch in 0 until chCount) {
                val sample =
                    if (isFloat) {
                        val f = inputBuffer.float
                        if (f.isFinite()) f.toDouble() else 0.0
                    } else {
                        inputBuffer.short * INV_SHORT_SCALE
                    }
                samples[ch] = sample
                sumSquares += sample * sample
                val magnitude = abs(sample)
                if (magnitude > peak) peak = magnitude
            }
            val gain = balancer.frameGain(sumSquares * invChannels, peak)
            for (ch in 0 until chCount) {
                val scaled = (samples[ch] * gain).coerceIn(-1.0, 1.0)
                if (isFloat) {
                    output.putFloat(scaled.toFloat())
                } else {
                    output.putShort((scaled * 32768.0).toInt().coerceIn(-32768, 32767).toShort())
                }
            }
        }
        // Media3 feeds complete PCM frames. Preserve unexpected trailing bytes.
        output.put(inputBuffer).flip()
    }

    private companion object {
        const val INV_SHORT_SCALE = 1.0 / 32768.0
    }
}
