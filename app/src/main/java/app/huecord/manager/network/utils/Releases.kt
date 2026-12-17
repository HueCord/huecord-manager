package app.huecord.manager.network.utils

import app.huecord.manager.network.dto.Asset
import app.huecord.manager.network.dto.Release

private val TAG_URL = Regex("/releases/tag/([^/?#]+)/?$")

fun tagOfReleaseUrl(url: String): String? = TAG_URL.find(url)?.groupValues?.get(1)

fun releaseOf(repo: String, tag: String, assets: List<String>) = Release(
    tagName = tag,
    versionName = tag,
    assets = assets.map { Asset(it, "https://github.com/$repo/releases/download/$tag/$it") },
)
