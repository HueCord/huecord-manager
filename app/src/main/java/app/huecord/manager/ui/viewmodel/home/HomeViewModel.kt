package app.huecord.manager.ui.viewmodel.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import app.huecord.manager.BuildConfig
import app.huecord.manager.R
import app.huecord.manager.domain.manager.BundleManager
import app.huecord.manager.domain.manager.DownloadManager
import app.huecord.manager.domain.manager.DownloadResult
import app.huecord.manager.domain.manager.InstallManager
import app.huecord.manager.domain.manager.InstallMethod
import app.huecord.manager.domain.manager.PathManager
import app.huecord.manager.domain.manager.PreferenceManager
import app.huecord.manager.domain.repository.RestRepository
import app.huecord.manager.installer.InstallOutcome
import app.huecord.manager.installer.Installer
import app.huecord.manager.installer.session.SessionInstaller
import app.huecord.manager.installer.shizuku.ShizukuInstaller
import app.huecord.manager.installer.shizuku.ShizukuPermissions
import app.huecord.manager.network.dto.Release
import app.huecord.manager.network.utils.CommitCache
import app.huecord.manager.network.utils.CommitsPagingSource
import app.huecord.manager.utils.DiscordVersion
import app.huecord.manager.utils.isMiui
import app.huecord.manager.utils.isNewer
import app.huecord.manager.utils.isValidApk
import app.huecord.manager.utils.showToast
import app.huecord.manager.utils.staleDownloads
import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class HomeViewModel(
    private val repo: RestRepository,
    val context: Context,
    val prefs: PreferenceManager,
    val installManager: InstallManager,
    val bundleManager: BundleManager,
    private val downloadManager: DownloadManager,
    private val paths: PathManager,
) : ScreenModel {

    var release by mutableStateOf<Release?>(null)
        private set

    private var updateDownloadUrl by mutableStateOf<String?>(null)
    var showUpdateDialog by mutableStateOf(false)
    var isUpdating by mutableStateOf(false)
    private val commitCache = CommitCache(context.filesDir.resolve("commits.json"), Json { ignoreUnknownKeys = true })
    val commits = Pager(PagingConfig(pageSize = 30, initialLoadSize = 30)) { CommitsPagingSource(repo, commitCache) }
        .flow
        .cachedIn(screenModelScope)

    init {
        screenModelScope.launch {
            if (runCatching { bundleManager.load(refresh = true) }.isSuccess && prefs.autoClearCache) autoClearCache()
        }
        checkForUpdate()
    }

    fun launchMod() {
        installManager.launch()
    }

    fun refreshInstalled() {
        installManager.getInstalled()
    }

    fun uninstallMod() {
        installManager.uninstall()
    }

    fun launchModInfo() {
        installManager.current?.let {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                data = Uri.parse("package:${it.packageName}")
                context.startActivity(this)
            }
        }
    }

    private fun autoClearCache() {
        val currentVersion =
            DiscordVersion.fromVersionCode(installManager.current?.versionCode.toString()) ?: return
        val targetVersion = bundleManager.discordVersion ?: return

        if (targetVersion > currentVersion) {
            val dirs = paths.discordDownloadsDir.listFiles()?.toList().orEmpty()
            staleDownloads(dirs, keep = targetVersion.toVersionCode()).forEach { it.deleteRecursively() }
        }
    }

    private fun checkForUpdate() {
        screenModelScope.launch {
            release = repo.getLatestRelease(MANAGER_REPO, listOf(MANAGER_ASSET))
            release?.let {
                updateDownloadUrl = it.assets.single().browserDownloadUrl
                showUpdateDialog = isNewer(it.tagName, BuildConfig.VERSION_NAME)
            }
        }
    }

    fun downloadAndInstallUpdate(onProgressUpdate: (Float?) -> Unit) {
        val url = updateDownloadUrl ?: return
        screenModelScope.launch {
            isUpdating = true
            val outcome = runCatching {
                withContext(Dispatchers.IO) {
                    val update = paths.updateApk
                    update.delete()
                    val download = downloadManager.download(listOf(url), update, ::isValidApk, onProgressUpdate)
                    when (download) {
                        is DownloadResult.Success -> {}

                        DownloadResult.Cancelled -> return@withContext InstallOutcome.Aborted

                        is DownloadResult.Error -> {
                            Log.e("HomeViewModel", "Download failed: ${download.debugReason}")
                            return@withContext InstallOutcome.Failure(
                                R.string.msg_download_failed,
                                download.debugReason,
                            )
                        }
                    }

                    val installer: Installer = if (prefs.installMethod == InstallMethod.SHIZUKU &&
                        ShizukuPermissions.waitShizukuPermissions()
                    ) {
                        ShizukuInstaller(context)
                    } else {
                        SessionInstaller(context)
                    }
                    installer.installApks(silent = !isMiui, update)
                }
            }.getOrElse {
                if (it is CancellationException) throw it
                InstallOutcome.Failure(R.string.install_fail_generic, it.message)
            }
            isUpdating = false

            when (outcome) {
                InstallOutcome.Success, InstallOutcome.Aborted -> {}
                is InstallOutcome.Failure -> context.showToast(outcome.messageRes, short = false)
            }
        }
    }

    private companion object {
        const val MANAGER_REPO = "HueCord/huecord-manager"
        const val MANAGER_ASSET = "HueCord-Manager.apk"
    }
}
