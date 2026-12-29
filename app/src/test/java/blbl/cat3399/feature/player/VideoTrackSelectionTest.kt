package blbl.cat3399.feature.player

import blbl.cat3399.core.api.video.VideoTrack
import blbl.cat3399.core.api.video.VideoTrackInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideoTrackSelectionTest {
    private fun track(qn: Int, codec: Int, height: Int = 2160) = VideoTrack(
        qn, codec, listOf("https://example.invalid/video"),
        VideoTrackInfo(null, null, 1_000_000, height * 16 / 9, height, "60", null), false,
    )

    @Test fun autoUsesSupportedHevcFor4k() {
        val tracks = listOf(track(120, 7), track(120, 12), track(80, 7, 1080))
        assertEquals(12, selectVideoTrack(playableVideoTracks(tracks, PlaybackConstraints()) { true }, 120, "AUTO")?.codecid)
    }

    @Test fun unsupported4kFallsBackTo1080p() {
        val tracks = listOf(track(120, 7), track(120, 12), track(80, 7, 1080))
        val supported = playableVideoTracks(tracks, PlaybackConstraints()) { it.info.height!! <= 1080 }
        assertEquals(80, selectVideoTrack(supported, 120, "AUTO")?.qn)
    }

    @Test fun failedTrackIsExcludedBeforeQualityIsReduced() {
        val tracks = listOf(track(120, 12), track(120, 7), track(80, 7, 1080))
        var constraints = PlaybackConstraints(excludedVideoTracks = setOf(120 to 12))
        assertEquals(7, selectVideoTrack(playableVideoTracks(tracks, constraints) { true }, 120, "AUTO")?.codecid)
        constraints = constraints.copy(excludedVideoTracks = constraints.excludedVideoTracks + (120 to 7))
        assertEquals(80, selectVideoTrack(playableVideoTracks(tracks, constraints) { true }, 120, "AUTO")?.qn)
    }

    @Test fun noSupportedTracksReturnsNoSelection() {
        val tracks = playableVideoTracks(listOf(track(120, 12)), PlaybackConstraints()) { false }
        assertNull(selectVideoTrack(tracks, 120, "AUTO"))
    }
}
