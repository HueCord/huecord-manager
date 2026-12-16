package app.huecord.manager

import app.huecord.manager.domain.manager.PreferenceManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class DefaultsTest {
    @Test
    fun moddedAppKeepsDiscordName() = assertEquals("Discord", PreferenceManager.DEFAULT_APP_NAME)

    @Test
    fun moddedAppKeepsDiscordIcon() = assertFalse(PreferenceManager.DEFAULT_PATCH_ICON)
}
