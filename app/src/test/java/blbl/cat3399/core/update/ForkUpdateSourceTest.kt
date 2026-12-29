package blbl.cat3399.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ForkUpdateSourceTest {
    private val root = "https://github.com/linckr/blbl/releases/download/v0.1.30/"

    @Test fun eachInstallChannelSelectsOnlyItsOwnForkAsset() {
        val assets = listOf(
            "blbl-android-0.1.30-release.apk" to root + "release.apk",
            "app-debug.apk" to root + "app-debug.apk",
        )
        assertEquals(root + "app-debug.apk", ApkUpdater.selectForkApkAsset(assets, true))
        assertEquals(root + "release.apk", ApkUpdater.selectForkApkAsset(assets, false))
    }

    @Test fun foreignUnsignedAndLegacyAssetsAreRejected() {
        assertNull(ApkUpdater.selectForkApkAsset(listOf("app-debug.apk" to "https://github.com/cat3399/blbl/releases/download/v1/app-debug.apk"), true))
        assertNull(ApkUpdater.selectForkApkAsset(listOf("app-release-unsigned.apk" to root + "unsigned.apk", "blbl-api19-release.apk" to root + "api19.apk"), false))
        assertNull(ApkUpdater.selectForkApkAsset(emptyList(), true))
    }
}
