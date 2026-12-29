package blbl.cat3399.feature.player

import blbl.cat3399.core.api.video.VideoTrack

internal fun playableVideoTracks(
    tracks: List<VideoTrack>,
    constraints: PlaybackConstraints,
    isSupported: (VideoTrack) -> Boolean,
): List<VideoTrack> = tracks.filter { track ->
    track.urls.isNotEmpty() && track.qn > 0 &&
        (!track.isDolbyVision || constraints.allowDolbyVision) &&
        (track.qn to track.codecid) !in constraints.excludedVideoTracks && isSupported(track)
}

internal fun selectVideoTrack(tracks: List<VideoTrack>, desiredQn: Int, preference: String): VideoTrack? {
    val selectedQn = pickQnByQualityOrder(tracks.map { it.qn }.distinct(), desiredQn)
    return tracks.filter { it.qn == selectedQn }.maxWithOrNull(
        compareBy<VideoTrack> {
            val highResolution = (it.info.width ?: 0) > 1920 || (it.info.height ?: 0) > 1080
            if (it.codecid == preferredVideoCodecid(preference, highResolution)) 1 else 0
        }.thenBy { it.info.bandwidth ?: 0L },
    )
}
