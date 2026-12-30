package app.huecord.manager

import app.huecord.manager.installer.util.LogEntry
import app.huecord.manager.ui.screen.installer.InstallerScreen
import app.huecord.manager.ui.screen.installer.LogViewerScreen
import app.huecord.manager.utils.DiscordVersion
import kotlinx.collections.immutable.toImmutableList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream

class ScreenStateTest {
    private inline fun <reified T> saveAndRestore(value: T): T {
        val bytes = ByteArrayOutputStream().also { ObjectOutputStream(it).writeObject(value) }.toByteArray()
        return ObjectInputStream(ByteArrayInputStream(bytes)).readObject() as T
    }

    @Test
    fun logViewerSurvivesGoingToTheBackground() {
        val logs = List(100) { LogEntry("linha $it", LogEntry.Level.INFO, it.toLong()) }
        assertEquals(logs, saveAndRestore(LogViewerScreen(logs.toImmutableList())).logs)
    }

    @Test
    fun installerSurvivesGoingToTheBackground() {
        val screen = InstallerScreen(DiscordVersion(352, 6, DiscordVersion.Type.STABLE))
        val restored = saveAndRestore(screen)
        assertEquals(screen.version, restored.version)
        assertEquals(screen.key, restored.key)
        assertFalse(restored.finishedBefore)
    }

    @Test
    fun finishedInstallDoesNotRunAgainInANewProcess() {
        val screen = InstallerScreen(DiscordVersion(352, 6, DiscordVersion.Type.STABLE))
        screen.finish()
        assertFalse(saveAndRestore(screen).finishedBefore)
        screen.finish("outro processo")
        assertTrue(saveAndRestore(screen).finishedBefore)
    }
}
