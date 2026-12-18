package app.huecord.manager.installer.step.download

import androidx.compose.runtime.Stable
import app.huecord.manager.BuildConfig
import app.huecord.manager.R
import app.huecord.manager.domain.manager.BundleManager
import app.huecord.manager.installer.step.download.base.DownloadStep
import app.huecord.manager.utils.moduleSources
import org.koin.core.component.inject
import java.io.File

@Stable
class DownloadModStep(workingDir: File) : DownloadStep() {

    private val bundleManager: BundleManager by inject()

    override val nameRes = R.string.step_dl_mod

    override suspend fun sources(): List<String> {
        val bundle = bundleManager.bundle ?: bundleManager.load()
        return moduleSources(BuildConfig.REPO, bundle.release)
    }

    override val destination = preferenceManager.moduleLocation
    override val workingCopy = workingDir.resolve("xposed.apk")
}
