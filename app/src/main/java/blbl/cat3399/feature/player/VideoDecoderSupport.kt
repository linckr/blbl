@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package blbl.cat3399.feature.player

import androidx.media3.common.Format
import androidx.media3.exoplayer.mediacodec.MediaCodecUtil
import blbl.cat3399.core.api.video.VideoTrack
import blbl.cat3399.core.log.AppLog

internal object VideoDecoderSupport {
    fun isSupported(track: VideoTrack): Boolean {
        val mime = when {
            track.isDolbyVision -> "video/dolby-vision"
            track.codecid == 12 -> "video/hevc"
            track.codecid == 13 -> "video/av01"
            else -> track.info.mimeType ?: "video/avc"
        }
        val info = track.info
        val format = Format.Builder()
            .setSampleMimeType(mime)
            .setCodecs(info.codecs)
            .setWidth(info.width ?: Format.NO_VALUE)
            .setHeight(info.height ?: Format.NO_VALUE)
            .setFrameRate(parseVideoFrameRate(info.frameRate))
            .build()
        return runCatching {
            MediaCodecUtil.getDecoderInfos(mime, false, false).any { decoder ->
                // Software 4K decoding on a TV is not a useful fallback.
                (decoder.hardwareAccelerated || ((info.width ?: Int.MAX_VALUE).toLong() * (info.height ?: Int.MAX_VALUE) <= 1920L * 1080)) &&
                    decoder.isFormatSupported(format)
            }
        }.onFailure { AppLog.w("Player", "decoder capability query failed mime=$mime", it) }.getOrDefault(false)
    }
}

internal fun parseVideoFrameRate(value: String?): Float {
    val parts = value.orEmpty().split('/')
    val numerator = parts.firstOrNull()?.toFloatOrNull() ?: return Format.NO_VALUE.toFloat()
    val fps = if (parts.size == 2) numerator / (parts[1].toFloatOrNull() ?: return Format.NO_VALUE.toFloat()) else numerator
    return fps.takeIf { it.isFinite() && it > 0 } ?: Format.NO_VALUE.toFloat()
}

internal fun preferredVideoCodecid(preference: String, highResolution: Boolean): Int = when (preference) {
    "HEVC" -> 12
    "AV1" -> 13
    "AVC" -> 7
    else -> if (highResolution) 12 else 7
}
