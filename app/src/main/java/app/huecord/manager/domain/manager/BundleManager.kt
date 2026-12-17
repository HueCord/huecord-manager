package app.huecord.manager.domain.manager

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.huecord.manager.BuildConfig
import app.huecord.manager.domain.repository.RestRepository
import app.huecord.manager.network.dto.Release
import app.huecord.manager.network.utils.dataOrNull
import app.huecord.manager.utils.DiscordVersion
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
            check(file.isFile) { "Nenhum pacote de patches em $custom" }
            return read(file, release = null)
        }

        val release = repo.getLatestRelease(BuildConfig.REPO).dataOrNull
        if (release == null || (release.tagName == prefs.moduleVersion && file.exists())) return cached()
        return runCatching { download(release) }.getOrElse { error ->
            Log.w(TAG, "Can't use HueCord ${release.tagName}", error)
            runCatching { cached() }.getOrNull() ?: throw error
        }
    }

    private fun cached(): PatchBundle {
        check(file.exists() && prefs.moduleVersion.isNotEmpty()) { "Não foi possível baixar os patches do HueCord" }
        return read(file, prefs.moduleVersion)
    }

    private suspend fun download(release: Release): PatchBundle {
        val url = release.assets.find { it.name == BUNDLE_ASSET }?.browserDownloadUrl
            ?: error("O HueCord ${release.tagName} não tem pacote de patches")
        val download = file.resolveSibling("$BUNDLE_ASSET.download")
        try {
            when (val result = downloadManager.download(url, download) {}) {
                is DownloadResult.Error -> error("Não foi possível baixar os patches do HueCord: ${result.debugReason}")
                DownloadResult.Cancelled -> error("O download dos patches do HueCord foi cancelado")
                DownloadResult.Success -> {}
            }
            val bundle = read(download, release.tagName)
            download.copyTo(file, overwrite = true)
            paths.moduleApk.delete()
            prefs.moduleVersion = release.tagName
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
                error("$name foi feito para o Reseam ${problem.built}, mas este Manager usa o ${problem.running}")

            is Problem.EngineTooOld ->
                error("$name precisa do Reseam ${problem.built}, atualize o HueCord Manager")

            else -> error("Não foi possível ler os patches de $name: $problem")
        }
        check(metadata.trusted || release == null) {
            "Os patches de $name foram assinados por uma chave desconhecida: ${metadata.publicKey}"
        }

        val versions = inspection.patches
            .flatMap { (it.spec.compatibility as? Compatibility.Packages)?.packages.orEmpty() }
            .filter { it.`package` == DISCORD_PACKAGE }
            .flatMap { it.versions }
            .toSet()
        val version = versions.singleOrNull()
            ?: error("O pacote precisa fixar uma única versão do Discord, mas foram encontradas: $versions")
        return PatchBundle(
            file = file,
            signer = metadata.publicKey,
            release = release,
            discordVersion = DiscordVersion.fromVersionName(version)
                ?: error("O pacote fixa uma versão desconhecida do Discord: $version"),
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

    val moduleUrl get() = "https://github.com/${BuildConfig.REPO}/releases/" +
        (release?.let { "download/$it" } ?: "latest/download") + "/${BundleManager.MODULE_ASSET}"
}
