package app.huecord.manager

import app.huecord.manager.domain.manager.BundleManager
import app.huecord.manager.installer.step.patching.PatchStep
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
    fun discordInvite() = assertEquals("https://discord.gg/AutoQuest", BuildConfig.INVITE_LINK)

    @Test
    fun donateLink() = assertEquals("https://zpaysolution.com/donate/darkmode", BuildConfig.DONATE_LINK)

    @Test
    fun moddedIconUsesTheHueCordColor() = assertEquals(0xFF8B5CF6.toInt(), BuildConfig.MODDED_APP_ICON)

    @Test
    fun discordIconUsesTheDiscordColor() = assertEquals(0xFF5865F2.toInt(), BuildConfig.DISCORD_APP_ICON)

    @Test
    fun discordIconByDefault() = assertEquals(listOf(PatchStep.ICON), PatchStep.disabledIcons(patchIcon = false))

    @Test
    fun huecordIconWhenChosen() = assertEquals(listOf(PatchStep.DISCORD_ICON), PatchStep.disabledIcons(patchIcon = true))

    @Test
    fun moduleAsset() = assertEquals("app-release.apk", BundleManager.MODULE_ASSET)

    @Test
    fun patchNames() = assertEquals(
        listOf("huecord", "changePackageName", "changeAppName", "enableDebugging", "huecordIcon", "discordIcon")
            .map { "app.huecord.patches.discord.$it" },
        listOf(
            PatchStep.HUECORD,
            PatchStep.PACKAGE_NAME,
            PatchStep.APP_NAME,
            PatchStep.DEBUGGABLE,
            PatchStep.ICON,
            PatchStep.DISCORD_ICON,
        ),
    )

    @Test
    fun bundlePublicKey() = assertEquals("6e1a3b1d1b7cf8bee1c2e21e42cb9a0f2e5cc6e41854c0871eaeb04bf4e02518", BuildConfig.BUNDLE_PUBLIC_KEY)
}
