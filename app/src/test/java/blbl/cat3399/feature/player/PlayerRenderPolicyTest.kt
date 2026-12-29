package blbl.cat3399.feature.player

import blbl.cat3399.core.prefs.AppPrefs
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerRenderPolicyTest {
    @Test fun ak30a5AutoModeUsesSurfaceOnlyForLandscape4kAndHdr() {
        val auto = AppPrefs.PLAYER_RENDER_VIEW_AUTO
        val texture = AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW
        val surface = AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW
        assertEquals(surface, resolveVodExoRenderView(auto, "ak30a5", 125, isLandscape = true))
        assertEquals(surface, resolveVodExoRenderView(auto, "ak30a5", 120, isLandscape = true))
        assertEquals(texture, resolveVodExoRenderView(auto, "ak30a5", 125, isLandscape = false))
        assertEquals(texture, resolveVodExoRenderView(auto, "ak30a5", 120, isLandscape = false))
        assertEquals(texture, resolveVodExoRenderView(auto, "ak30a5", 80, isLandscape = true))
        assertEquals(texture, resolveVodExoRenderView(auto, "ak30a5", 0, isLandscape = false))
        assertEquals(texture, resolveVodExoRenderView(auto, "tcl_m7642", 125, isLandscape = true))
        assertEquals(surface, resolveVodExoRenderView(auto, "other_tv", 80, isLandscape = true))
    }

    @Test fun automaticModeUsesVerifiedTclOutputPath() {
        assertEquals(
            AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW,
            resolvePlayerRenderView(AppPrefs.PLAYER_RENDER_VIEW_AUTO, "tcl_m7642"),
        )
        assertEquals(
            AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW,
            resolvePlayerRenderView(AppPrefs.PLAYER_RENDER_VIEW_AUTO, "other_tv"),
        )
    }

    @Test fun explicitRenderChoicesSurviveDeviceWorkaround() {
        val texture = AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW
        val surface = AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW
        assertEquals(surface, resolvePlayerRenderView(surface, "tcl_m7642"))
        assertEquals(texture, resolvePlayerRenderView(texture, "other_tv"))
        assertEquals(texture, resolveVodExoRenderView(texture, "ak30a5", 125, isLandscape = true))
        assertEquals(texture, resolveVodExoRenderView(texture, "ak30a5", 120, isLandscape = true))
        assertEquals(surface, resolveVodExoRenderView(surface, "ak30a5", 80, isLandscape = false))
        assertEquals(surface, resolveVodExoRenderView(surface, "tcl_m7642", 120, isLandscape = false))
    }

    @Test fun quirkLookupNormalizesCaseAndWhitespace() {
        assertEquals(
            AppPrefs.PLAYER_RENDER_VIEW_SURFACE_VIEW,
            resolveVodExoRenderView(AppPrefs.PLAYER_RENDER_VIEW_AUTO, " AK30A5 ", 120, isLandscape = true),
        )
        assertEquals(
            AppPrefs.PLAYER_RENDER_VIEW_TEXTURE_VIEW,
            resolvePlayerRenderView(AppPrefs.PLAYER_RENDER_VIEW_AUTO, " TCL_M7642 "),
        )
    }

    @Test fun danmakuOpacityLabelMarksSixtyPercentRecommendationOnly() {
        assertEquals("0.60（建议大于0.6）", PlaybackSettingChoices.formatDanmakuOpacityLabel(0.6f))
        assertEquals("0.80", PlaybackSettingChoices.formatDanmakuOpacityLabel(0.8f))
        assertEquals("0.20", PlaybackSettingChoices.formatDanmakuOpacityLabel(0.2f))
    }
}
