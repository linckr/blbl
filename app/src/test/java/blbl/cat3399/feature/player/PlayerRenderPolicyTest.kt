package blbl.cat3399.feature.player

import blbl.cat3399.core.prefs.AppPrefs
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerRenderPolicyTest {
    @Test fun ak30a5UsesSurfaceOnlyForVerifiedLandscapeHdr() {
        val texture = AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW
        val surface = AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW
        assertEquals(surface, resolveVodExoRenderView(texture, "ak30a5", 125, isLandscape = true))
        assertEquals(texture, resolveVodExoRenderView(texture, "ak30a5", 125, isLandscape = false))
        assertEquals(texture, resolveVodExoRenderView(texture, "ak30a5", 120, isLandscape = true))
        assertEquals(texture, resolveVodExoRenderView(texture, "tcl_m7642", 125, isLandscape = true))
        assertEquals(texture, resolveVodExoRenderView(AppPrefs.PLAYER_RENDER_VIEW_AUTO, "ak30a5", 120, isLandscape = false))
    }

    @Test fun automaticModeUsesVerifiedTclOutputPath() {
        assertEquals(AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW,
            resolvePlayerRenderView(AppPrefs.PLAYER_RENDER_VIEW_AUTO, "tcl_m7642"))
        assertEquals(AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW,
            resolvePlayerRenderView(AppPrefs.PLAYER_RENDER_VIEW_AUTO, "other_tv"))
    }

    @Test fun explicitRenderChoicesSurviveDeviceWorkaround() {
        assertEquals(AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW,
            resolvePlayerRenderView(AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW, "tcl_m7642"))
        assertEquals(AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW,
            resolvePlayerRenderView(AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW, "other_tv"))
    }
}
