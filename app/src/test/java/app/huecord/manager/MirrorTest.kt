package app.huecord.manager

import app.huecord.manager.domain.manager.Mirror
import app.huecord.manager.utils.enumOrDefault
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MirrorTest {
    @Test
    fun mirrorUrlsAreKept() = assertEquals(
        listOf("https://proxy.vd.ushie.dev", "https://tracker.vendetta.rocks"),
        Mirror.entries.map { it.baseUrl },
    )

    @Test
    fun mirrorNamesAreNeutral() = Mirror.entries.forEach { assertFalse(it.name.contains("VENDETTA")) }

    @Test
    fun unknownStoredMirrorFallsBackToDefault() =
        assertEquals(Mirror.DEFAULT, enumOrDefault("VENDETTA", Mirror.DEFAULT))

    @Test
    fun missingStoredMirrorFallsBackToDefault() = assertEquals(Mirror.DEFAULT, enumOrDefault(null, Mirror.DEFAULT))

    @Test
    fun storedMirrorIsRead() = assertEquals(Mirror.ALTERNATIVE, enumOrDefault("ALTERNATIVE", Mirror.DEFAULT))
}
