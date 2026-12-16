package app.huecord.manager

import app.huecord.manager.ui.screen.about.BASED_ON
import app.huecord.manager.ui.screen.about.SPECIAL_THANKS
import app.huecord.manager.ui.screen.about.hasLink
import app.huecord.manager.utils.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CreditsTest {
    @Test
    fun blankInviteIsHidden() = assertFalse(hasLink(""))

    @Test
    fun inviteIsShownWhenProvided() = assertTrue(hasLink("https://discord.gg/example"))

    @Test
    fun basedOnListsEveryUpstreamProject() = assertEquals(
        listOf("Valenced Manager", "Valenced", "Revenge", "Kettu", "Vendetta"),
        BASED_ON.map { it.name },
    )

    @Test
    fun everyProjectHasLicenseAndUrl() = BASED_ON.forEach {
        assertTrue(it.license.isNotBlank())
        assertTrue(it.url.startsWith("https://github.com/"))
    }

    @Test
    fun hueCordTeam() = assertEquals(listOf("DarkModeBR"), Constants.TEAM_MEMBERS.map { it.username })

    @Test
    fun specialThanksKept() = assertEquals(7, SPECIAL_THANKS.size)
}
