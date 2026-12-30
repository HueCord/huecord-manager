package app.huecord.manager.domain.manager

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.huecord.manager.BuildConfig
import app.huecord.manager.R
import app.huecord.manager.domain.repository.RestRepository
import app.huecord.manager.utils.DiscordVersion
import app.huecord.manager.utils.bundleSources
import app.huecord.manager.utils.deviceAbis
import app.reseam.sdk.Compatibility
import app.reseam.sdk.InspectRequest
import app.reseam.sdk.Problem
import app.reseam.sdk.Trust
import app.reseam.sdk.inspect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

class BundleManager(
    private val context: Context,
    private val repo: RestRepository,
    private val downloadManager: DownloadManager,
    private val prefs: PreferenceManager,
    private val paths: PathManager,
) {

    private val mutex = Mutex()

    var bundle: PatchBundle? = null
        private set

    private val file get() = context.filesDir.resolve(BUNDLE_ASSET)

    var discordVersion by mutableStateOf<DiscordVersion?>(null)
        private set

    var problem by mutableStateOf<String?>(null)
        private set

    suspend fun load(refresh: Boolean = false): PatchBundle = mutex.withLock {
        bundle?.takeUnless { refresh } ?: withContext(Dispatchers.IO) { runCatching { update() } }
            .onSuccess {
                bundle = it
                discordVersion = it.discordVersion
                problem = null
            }
            .onFailure { problem = it.message ?: it.toString() }
            .getOrThrow()
    }

    private suspend fun update(): PatchBundle {
        val custom = prefs.patchBundleLocation.takeIf { prefs.isDeveloper && it.isNotBlank() }
        if (custom != null) {
            val file = File(custom)
            check(file.isFile) { context.getString(R.string.bundle_missing, custom) }
            return read(file, release = null)
        }

        val tag = repo.getLatestRelease(BuildConfig.REPO, listOf(BUNDLE_ASSET))?.tagName
            ?: repo.getMirrorTag(BuildConfig.REPO)
        if (tag == null) return cached()
        val saved = if (tag == prefs.moduleVersion && file.exists()) runCatching { cached() } else null
        return saved?.getOrNull() ?: runCatching { download(tag) }.getOrElse { error ->
            Log.w(TAG, "Can't use HueCord $tag", error)
            runCatching { cached() }.getOrNull() ?: throw saved?.exceptionOrNull() ?: error
        }
    }

    private fun cached(): PatchBundle {
        check(file.exists() && prefs.moduleVersion.isNotEmpty()) { context.getString(R.string.bundle_download_failed) }
        return read(file, prefs.moduleVersion)
    }

    private suspend fun download(tag: String): PatchBundle {
        val download = file.resolveSibling("$BUNDLE_ASSET.download")
        try {
            when (
                val result = downloadManager.download(
                    bundleSources(BuildConfig.REPO, tag),
                    download,
                    validate = { runCatching { read(it, tag) }.isSuccess },
                )
            ) {
                is DownloadResult.Error -> {
                    Log.w(TAG, "Can't download HueCord $tag: ${result.debugReason}")
                    error(context.getString(R.string.bundle_download_failed))
                }

                DownloadResult.Cancelled -> error(context.getString(R.string.bundle_download_cancelled))

                is DownloadResult.Success -> {}
            }
            val bundle = read(download, tag)
            download.copyTo(file, overwrite = true)
            paths.moduleApk.delete()
            prefs.moduleVersion = tag
            return bundle.copy(file = file)
        } finally {
            download.delete()
        }
    }

    private fun read(file: File, release: String?): PatchBundle {
        val name = release?.let { "HueCord $it" } ?: file.name
        val inspection = inspect(
            InspectRequest(
                splitPaths = emptyList(),
                bundlePaths = listOf(file.absolutePath),
                deviceAbis = deviceAbis(),
                trust = Trust(keys = listOfNotNull(BuildConfig.BUNDLE_PUBLIC_KEY.takeIf { release != null })),
            ),
        )
        val metadata = inspection.bundles.single()
        when (val problem = metadata.problem) {
            null -> {}

            is Problem.BundleTooOld ->
                error(context.getString(R.string.bundle_too_old, name, problem.built, problem.running))

            is Problem.EngineTooOld ->
                error(context.getString(R.string.bundle_needs_update, name, problem.built))

            else -> error(context.getString(R.string.bundle_unreadable, name, problem))
        }
        check(metadata.trusted || release == null) {
            context.getString(R.string.bundle_unknown_key, name, metadata.publicKey)
        }

        val versions = inspection.patches
            .flatMap { (it.spec.compatibility as? Compatibility.Packages)?.packages.orEmpty() }
            .filter { it.`package` == DISCORD_PACKAGE }
            .flatMap { it.versions }
            .toSet()
        val version = versions.singleOrNull()
            ?: error(context.getString(R.string.bundle_versions, versions))
        return PatchBundle(
            file = file,
            signer = metadata.publicKey,
            release = release,
            discordVersion = DiscordVersion.fromVersionName(version)
                ?: error(context.getString(R.string.bundle_unknown_version, version)),
        )
    }

    companion object {
        private const val TAG = "BundleManager"
        internal const val BUNDLE_ASSET = "huecord.reseam"
        private const val DISCORD_PACKAGE = "com.discord"
        internal const val MODULE_ASSET = "app-release.apk"
    }
}

data class PatchBundle(val file: File, val signer: String, val release: String?, val discordVersion: DiscordVersion) {
    val custom get() = release == null
}
