package app.huecord.manager

import app.huecord.manager.utils.bundleSources
import app.huecord.manager.utils.isValidApk
import app.huecord.manager.utils.mirrorBase
import app.huecord.manager.utils.moduleSources
import app.huecord.manager.utils.staleDownloads
import app.huecord.manager.utils.tagOfLatestJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class SourcesTest {

    private fun zip(vararg entries: String): File {
        val file = Files.createTempFile("apk", ".apk").toFile()
        ZipOutputStream(file.outputStream()).use { zip ->
            for (entry in entries) {
                zip.putNextEntry(ZipEntry(entry))
                zip.write(ByteArray(64) { 1 })
                zip.closeEntry()
            }
        }
        return file
    }

    @Test
    fun mirrorIsTheOrgPagesSite() =
        assertEquals("https://huecord.github.io/huecord/releases", mirrorBase("HueCord/huecord"))

    @Test
    fun moduleComesFromGitHubThenMirror() = assertEquals(
        listOf(
            "https://github.com/HueCord/huecord/releases/download/1.0.8/app-release.apk",
            "https://huecord.github.io/huecord/releases/1.0.8/app-release.apk",
        ),
        moduleSources("HueCord/huecord", "1.0.8"),
    )

    @Test
    fun customBundleUsesLatestModule() = assertEquals(
        listOf("https://github.com/HueCord/huecord/releases/latest/download/app-release.apk"),
        moduleSources("HueCord/huecord", null),
    )

    @Test
    fun bundleComesFromGitHubThenMirror() = assertEquals(
        listOf(
            "https://github.com/HueCord/huecord/releases/download/1.0.8/huecord.reseam",
            "https://huecord.github.io/huecord/releases/1.0.8/huecord.reseam",
        ),
        bundleSources("HueCord/huecord", "1.0.8"),
    )

    @Test
    fun readsTagFromLatestJson() {
        assertEquals("1.0.8", tagOfLatestJson("{\"tag\": \"1.0.8\"}\n"))
        assertNull(tagOfLatestJson("<html>404</html>"))
    }

    @Test
    fun validApkHasManifest() {
        assertTrue(isValidApk(zip("AndroidManifest.xml", "classes.dex")))
        assertFalse(isValidApk(zip("classes.dex")))
    }

    @Test
    fun truncatedApkIsInvalid() {
        val file = zip("AndroidManifest.xml", "classes.dex")
        val bytes = file.readBytes()
        file.writeBytes(bytes.copyOf(bytes.size - 30))
        assertFalse(isValidApk(file))
        assertFalse(isValidApk(File("nao-existe.apk")))
    }

    @Test
    fun keepsOnlyTargetVersionDownloads() = assertEquals(
        listOf("326000", "327000"),
        staleDownloads(listOf(File("326000"), File("328000"), File("327000")), keep = "328000").map { it.name },
    )
}
