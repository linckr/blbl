@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package blbl.cat3399.feature.player.engine

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import blbl.cat3399.feature.player.AudioBalanceLevel
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VolumeBalanceAudioProcessorTest {
    private fun processor(level: AudioBalanceLevel, encoding: Int = C.ENCODING_PCM_16BIT): VolumeBalanceAudioProcessor =
        VolumeBalanceAudioProcessor(level).apply {
            configure(AudioProcessor.AudioFormat(8000, 2, encoding))
            flush()
        }

    private fun pcm(frames: Int, left: Short, right: Short): ByteBuffer =
        ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.nativeOrder()).apply {
            repeat(frames) { putShort(left); putShort(right) }
            flip()
        }

    @Test fun offIsByteExact() {
        val input = pcm(16, Short.MIN_VALUE, Short.MAX_VALUE)
        val expected = ByteArray(input.remaining()).also { input.duplicate().get(it) }
        val balance = processor(AudioBalanceLevel.Off)
        balance.queueInput(input)
        val output = balance.output
        val actual = ByteArray(output.remaining()).also { output.get(it) }
        assertArrayEquals(expected, actual)
        assertEquals(0, input.remaining())
    }

    @Test fun stereoRatioSurvivesAndSeekDoesNotResetGain() {
        val balance = processor(AudioBalanceLevel.Medium)
        balance.queueInput(pcm(8000 * 15, 1000, 2000))
        val output = balance.output.order(ByteOrder.nativeOrder())
        val left = output.getShort(output.limit() - 4).toInt()
        val right = output.getShort(output.limit() - 2).toInt()
        assertTrue(left > 1500)
        assertEquals(2.0, right.toDouble() / left, 0.002)
        balance.flush()
        balance.queueInput(pcm(1, 1000, 2000))
        assertTrue(kotlin.math.abs(left - balance.output.order(ByteOrder.nativeOrder()).short.toInt()) <= 1)
        balance.resetForNewMedia()
        balance.queueInput(pcm(1, 1000, 2000))
        assertEquals(1000, balance.output.order(ByteOrder.nativeOrder()).short.toInt())
    }

    @Test fun nonFiniteFloatSamplesDoNotPoisonFutureAudio() {
        val balance = processor(AudioBalanceLevel.Medium, C.ENCODING_PCM_FLOAT)
        val input = ByteBuffer.allocateDirect(16).order(ByteOrder.nativeOrder()).apply {
            putFloat(Float.NaN); putFloat(Float.POSITIVE_INFINITY)
            putFloat(0.1f); putFloat(0.2f); flip()
        }
        balance.queueInput(input)
        val output = balance.output.order(ByteOrder.nativeOrder())
        assertEquals(0f, output.float, 0f)
        assertEquals(0f, output.float, 0f)
        assertEquals(0.1f, output.float, 0.001f)
        assertEquals(0.2f, output.float, 0.001f)
    }
}
