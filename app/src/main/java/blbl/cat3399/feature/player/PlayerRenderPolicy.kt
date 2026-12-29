package blbl.cat3399.feature.player

import blbl.cat3399.core.prefs.AppPrefs
import java.util.Locale

internal data class DeviceRenderQuirk(
    val deviceIds: Set<String>,
    val autoVodDefaultRenderView: String,
    val autoGenericRenderView: String,
    val landscapeSurfaceMinQn: Int? = null,
    val note: String,
)

/**
 * Centralized registry of verified device-specific render view quirks used ONLY when the user
 * selects AUTO render mode. Explicit SurfaceView/TextureView preferences always bypass this table.
 */
internal object DevicePlaybackQuirks {
    private val renderQuirks: List<DeviceRenderQuirk> =
        listOf(
            DeviceRenderQuirk(
                deviceIds = setOf("ak30a5"),
                autoVodDefaultRenderView = AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW,
                autoGenericRenderView = AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW,
                landscapeSurfaceMinQn = 120,
                note = "TCL ak30a5 (Amlogic t5, Android 9): landscape 4K/HDR (qn>=120) uses SurfaceView for hardware plane & BT.2020 PQ; portrait/non-4K stay on TextureView.",
            ),
            DeviceRenderQuirk(
                deviceIds = setOf("tcl_m7642"),
                autoVodDefaultRenderView = AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW,
                autoGenericRenderView = AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW,
                landscapeSurfaceMinQn = null,
                note = "TCL tcl_m7642 (Android 9): portrait 2160x3840 HEVC turns green on SurfaceView; TextureView renders normally.",
            ),
        )

    fun renderQuirkFor(device: String): DeviceRenderQuirk? {
        val normalized = device.trim().lowercase(Locale.US)
        if (normalized.isBlank()) return null
        return renderQuirks.firstOrNull { normalized in it.deviceIds }
    }
}

internal fun resolveVodExoRenderView(preference: String, device: String, qn: Int, isLandscape: Boolean): String {
    // Explicit user preference must always win so manual SurfaceView/TextureView remains a
    // reliable rollback escape hatch on any device.
    if (preference == AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW) return AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW
    if (preference == AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW) return AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW

    val quirk = DevicePlaybackQuirks.renderQuirkFor(device)
    if (quirk != null) {
        val minQn = quirk.landscapeSurfaceMinQn
        if (minQn != null && qn >= minQn && isLandscape) {
            return AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW
        }
        return quirk.autoVodDefaultRenderView
    }
    return AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW
}

internal fun resolvePlayerRenderView(preference: String, device: String): String = when (preference) {
    AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW -> AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW
    AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW -> AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW
    else -> DevicePlaybackQuirks.renderQuirkFor(device)?.autoGenericRenderView
        ?: AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW
}
