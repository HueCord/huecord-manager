package app.huecord.manager

import app.huecord.manager.installer.InstallOutcome
import app.huecord.manager.installer.InstallResults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstallResultsTest {

    @Test
    fun deliversToWaitingInstall() {
        val result = InstallResults.register(101)
        assertTrue(InstallResults.isPending(101))
        assertTrue(InstallResults.complete(101, InstallOutcome.Success))
        assertEquals(InstallOutcome.Success, result.getCompleted())
        assertFalse(InstallResults.isPending(101))
    }

    @Test
    fun abandonedSessionIsSilent() {
        InstallResults.register(102)
        InstallResults.forget(102)
        assertTrue(InstallResults.complete(102, InstallOutcome.Aborted))
        assertFalse(InstallResults.complete(102, InstallOutcome.Aborted))
    }

    @Test
    fun unknownSessionIsNotHandled() = assertFalse(InstallResults.complete(103, InstallOutcome.Success))
}
