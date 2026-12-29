package blbl.cat3399.feature.player

import blbl.cat3399.core.prefs.AppPrefs

internal fun resolveVodExoRenderView(preference: String, device: String, qn: Int, isLandscape: Boolean): String {
    // Explicit user preference must always win so manual SurfaceView/TextureView remains a
    // reliable rollback escape hatch on any device.
    if (preference == AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW) return AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW
    if (preference == AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW) return AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW

    // AUTO mode device quirks:
    // On TCL ak30a5 (Amlogic t5 / Android 9), landscape 4K/HDR (qn>=120) uses SurfaceView so the
    // codec feeds the hardware video plane (and BT.2020 PQ for HDR) instead of per-frame GPU
    // YUV/scale into TextureView; non-4K and portrait stay on the safe TextureView route.
    if (device.equals("ak30a5", ignoreCase = true)) {
        return if (qn >= 120 && isLandscape) {
            AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW
        } else {
            AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW
        }
    }
    return resolvePlayerRenderView(preference, device)
}

internal fun resolvePlayerRenderView(preference: String, device: String): String = when (preference) {
    AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW -> AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW
    AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW -> AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW
    // Verified on TCL tcl_m7642: portrait 2160x3840 turns green on SurfaceView,
    // while the same HEVC track plays normally on TextureView.
    else -> if (device.equals("tcl_m7642", ignoreCase = true)) {
        AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW
    } else {
        AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW
    }
}

