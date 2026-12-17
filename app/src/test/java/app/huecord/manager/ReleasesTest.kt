package app.huecord.manager

import app.huecord.manager.network.dto.Asset
import app.huecord.manager.network.utils.releaseOf
import app.huecord.manager.network.utils.tagOfReleaseUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleasesTest {
    @Test
    fun tagOfLatestRedirect() {
        assertEquals("1.0.1", tagOfReleaseUrl("$GITHUB/huecord/releases/tag/1.0.1"))
    }

    @Test
    fun tagWithPrefix() {
        assertEquals("v1.0.1", tagOfReleaseUrl("$GITHUB/huecord-manager/releases/tag/v1.0.1"))
    }

    @Test
    fun noTagWhenThereIsNoRelease() = assertNull(tagOfReleaseUrl("$GITHUB/huecord/releases"))

    @Test
    fun assetsPointAtTheTag() {
        val release = releaseOf("HueCord/huecord", "1.0.1", listOf("huecord.reseam"))
        assertEquals("1.0.1", release.tagName)
        assertEquals(
            listOf(Asset("huecord.reseam", "$GITHUB/huecord/releases/download/1.0.1/huecord.reseam")),
            release.assets,
        )
    }

    private companion object {
        const val GITHUB = "https://github.com/HueCord"
    }
}
