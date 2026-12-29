package blbl.cat3399.feature.player

import blbl.cat3399.core.prefs.AppPrefs

internal fun resolveVodExoRenderView(preference: String, device: String, qn: Int, isLandscape: Boolean): String {
    // On this TCL firmware, 4K HDR (qn 125) fails on TextureView but plays on SurfaceView as
    // BT.2020 PQ. We extend SurfaceView to all landscape 4K (qn>=120): SurfaceView lets the codec
    // feed a hardware video plane instead of a per-frame GPU YUV/scale into a TextureView, which
    // is the main cost at 4K. Non-4K/portrait keep the safe TextureView route.
    if (device.equals("ak30a5", ignoreCase = true)) {
        if (qn >= 120 && isLandscape) return AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW
        // Automatic VOD playback also needs the portrait-safe route on this firmware.
        if (preference == AppPrefs.PLAYER_RENDER_VIEW_AUTO) return AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW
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

