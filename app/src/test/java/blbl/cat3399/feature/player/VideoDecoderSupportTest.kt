package blbl.cat3399.feature.player

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoDecoderSupportTest {
    @Test fun fractionalFrameRatesAreParsedWithoutRoundingToZero() {
        assertEquals(59.94f, parseVideoFrameRate("60000/1001"), 0.01f)
        assertEquals(30f, parseVideoFrameRate("30"), 0f)
        assertEquals(-1f, parseVideoFrameRate("1/0"), 0f)
        assertEquals(-1f, parseVideoFrameRate(null), 0f)
    }

    @Test fun autoPreferenceChangesWithResolutionAndManualPreferenceSurvives() {
        assertEquals(7, preferredVideoCodecid("AUTO", false))
        assertEquals(12, preferredVideoCodecid("AUTO", true))
        assertEquals(13, preferredVideoCodecid("AV1", true))
        assertEquals(7, preferredVideoCodecid("AVC", true))
    }
}
