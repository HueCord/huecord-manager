package app.huecord.manager.utils

import app.huecord.manager.domain.manager.BundleManager
import java.io.File
import java.util.zip.ZipFile

private val LATEST_TAG = Regex("\"tag\"\\s*:\\s*\"([^\"]+)\"")

fun mirrorBase(repo: String): String {
    val (owner, name) = repo.split('/', limit = 2)
    return "https://${owner.lowercase()}.github.io/$name/releases"
}

fun mirrorLatest(repo: String) = "${mirrorBase(repo)}/latest.json"

fun tagOfLatestJson(json: String): String? = LATEST_TAG.find(json)?.groupValues?.get(1)

private fun releaseAsset(repo: String, tag: String?, asset: String): List<String> = if (tag == null) {
    listOf("https://github.com/$repo/releases/latest/download/$asset")
} else {
    listOf(
        "https://github.com/$repo/releases/download/$tag/$asset",
        "${mirrorBase(repo)}/$tag/$asset",
    )
}

fun moduleSources(repo: String, tag: String?) = releaseAsset(repo, tag, BundleManager.MODULE_ASSET)

fun bundleSources(repo: String, tag: String) = releaseAsset(repo, tag, BundleManager.BUNDLE_ASSET)

fun isValidApk(file: File): Boolean = runCatching {
    ZipFile(file).use { zip ->
        zip.getEntry("AndroidManifest.xml") != null &&
            zip.entries().asSequence().all { entry ->
                entry.isDirectory || zip.getInputStream(entry).use { it.skip(Long.MAX_VALUE) >= 0 }
            }
    }
}.getOrDefault(false)

fun staleDownloads(dirs: List<File>, keep: String) = dirs.filter { it.name != keep }
