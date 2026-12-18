package app.huecord.manager.domain.manager

import android.content.Context
import java.io.File

class PathManager(private val context: Context) {

    private val patchingDir = context.filesDir.resolve("patching")

    private val downloadsDir = patchingDir.resolve("downloads")

    val discordDownloadsDir = downloadsDir.resolve("discord")

    val moduleApk: File = downloadsDir.resolve("xposed.apk")

    val patchedDir = patchingDir.resolve("patched")

    val signedDir = patchingDir.resolve("signed")

    val updateApk = context.filesDir.resolve("update.apk")

    fun discordDownloads(versionCode: String) = discordDownloadsDir.resolve(versionCode)

    fun freeBytes(): Long = context.filesDir.usableSpace

    fun clearCache() {
        for (dir in listOfNotNull(patchingDir, updateApk, context.externalCacheDir)) dir.deleteRecursively()
    }
}
