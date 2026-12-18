package app.huecord.manager

import app.huecord.manager.utils.hasRoomFor
import app.huecord.manager.utils.isNewer
import app.huecord.manager.utils.neededBytes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionTest {

    @Test
    fun newerTagIsOffered() {
        assertTrue(isNewer("v1.0.2", "1.0.1"))
        assertTrue(isNewer("v1.1.0", "1.0.9"))
        assertTrue(isNewer("2.0", "1.9.9"))
    }

    @Test
    fun sameOrOlderTagIsNotOffered() {
        assertFalse(isNewer("v1.0.1", "1.0.1"))
        assertFalse(isNewer("v1.0.0", "1.0.1"))
        assertFalse(isNewer("v1.0.1", "1.0.1-debug"))
        assertFalse(isNewer("lixo", "1.0.1"))
    }

    @Test
    fun spaceCheck() {
        assertTrue(hasRoomFor(usable = 800L * 1024 * 1024))
        assertFalse(hasRoomFor(usable = 300L * 1024 * 1024))
    }

    @Test
    fun cachedDownloadsLowerTheSpaceNeeded() {
        val mb = 1024L * 1024
        assertEquals(700 * mb, neededBytes(cached = 0))
        assertEquals(400 * mb, neededBytes(cached = 300 * mb))
        assertEquals(250 * mb, neededBytes(cached = 600 * mb))
    }
}
