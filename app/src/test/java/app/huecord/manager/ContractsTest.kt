package app.huecord.manager

import app.huecord.manager.domain.manager.BundleManager
import org.junit.Assert.assertEquals
import org.junit.Test

class ContractsTest {
    @Test
    fun releasesComeFromTheModRepository() = assertEquals("HueCord/huecord", BuildConfig.REPO)

    @Test
    fun moddedDiscordUsesTheModPackage() = assertEquals("app.huecord", BuildConfig.MODDED_APP_PACKAGE_NAME)

    @Test
    fun patchBundleAssetMatchesTheModRelease() = assertEquals("huecord.reseam", BundleManager.BUNDLE_ASSET)

    @Test
    fun managerPackage() = assertEquals("app.huecord.manager", BuildConfig.APPLICATION_ID)

    @Test
    fun discordInviteIsHiddenUntilProvided() = assertEquals("", BuildConfig.INVITE_LINK)

    @Test
    fun moddedIconUsesTheHueCordColor() = assertEquals(0xFF8B5CF6.toInt(), BuildConfig.MODDED_APP_ICON)
}
