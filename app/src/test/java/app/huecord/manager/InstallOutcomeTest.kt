package app.huecord.manager

import android.content.pm.PackageInstaller
import app.huecord.manager.installer.InstallOutcome
import app.huecord.manager.installer.apksIn
import app.huecord.manager.installer.outcomeOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.nio.file.Files

class InstallOutcomeTest {

    @Test
    fun successAndCancel() {
        assertEquals(InstallOutcome.Success, outcomeOf(PackageInstaller.STATUS_SUCCESS, null))
        assertEquals(InstallOutcome.Aborted, outcomeOf(PackageInstaller.STATUS_FAILURE_ABORTED, null))
    }

    @Test
    fun pendingUserActionIsNotAnOutcome() = assertNull(outcomeOf(PackageInstaller.STATUS_PENDING_USER_ACTION, null))

    @Test
    fun failuresHaveClearMessages() {
        assertEquals(
            InstallOutcome.Failure(R.string.install_fail_conflict, "INSTALL_FAILED_UPDATE_INCOMPATIBLE"),
            outcomeOf(PackageInstaller.STATUS_FAILURE_CONFLICT, "INSTALL_FAILED_UPDATE_INCOMPATIBLE"),
        )
        assertEquals(
            InstallOutcome.Failure(R.string.install_fail_blocked, null),
            outcomeOf(PackageInstaller.STATUS_FAILURE_BLOCKED, null),
        )
        assertEquals(
            InstallOutcome.Failure(R.string.install_fail_storage, null),
            outcomeOf(PackageInstaller.STATUS_FAILURE_STORAGE, null),
        )
        assertEquals(
            InstallOutcome.Failure(R.string.install_fail_generic, "x"),
            outcomeOf(12345, "x"),
        )
    }

    @Test
    fun installsOnlyApkFiles() {
        val dir = Files.createTempDirectory("signed").toFile()
        listOf("base.apk", "split_config.arm64_v8a.apk", "base.apk.tmp", "notes.txt").forEach {
            dir.resolve(it).writeText("x")
        }
        dir.resolve("sub.apk").mkdir()
        assertEquals(
            listOf("base.apk", "split_config.arm64_v8a.apk"),
            apksIn(dir).map { it.name },
        )
        assertEquals(emptyList<String>(), apksIn(dir.resolve("nao-existe")).map { it.name })
    }
}
