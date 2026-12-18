package app.huecord.manager.network.utils

import app.huecord.manager.network.dto.Commit
import app.huecord.manager.network.dto.User
import kotlinx.datetime.Instant
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

private val ENTRY = Regex("<entry>(.*?)</entry>", RegexOption.DOT_MATCHES_ALL)
private val SHA = Regex("Grit::Commit/([0-9a-f]{40})")
private val LINK = Regex("<link[^>]*href=\"([^\"]+)\"")
private val TITLE = Regex("<title>(.*?)</title>", RegexOption.DOT_MATCHES_ALL)
private val CONTENT = Regex("<content[^>]*>(.*?)</content>", RegexOption.DOT_MATCHES_ALL)
private val UPDATED = Regex("<updated>([^<]+)</updated>")
private val AUTHOR = Regex("<author>\\s*<name>([^<]+)</name>")
private val AVATAR = Regex("<media:thumbnail[^>]*url=\"([^\"]+)\"")
private val TAGS = Regex("<[^>]+>")

private const val GHOST_AVATAR = "https://github.com/ghost.png"

private fun unescape(text: String) = text
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    .replace("&quot;", "\"")
    .replace("&#39;", "'")
    .replace("&amp;", "&")

private fun messageOf(entry: String): String {
    val content = CONTENT.find(entry)?.groupValues?.get(1)
        ?.let { unescape(TAGS.replace(unescape(it), "")).trim() }
    return content?.takeIf { it.isNotEmpty() }
        ?: TITLE.find(entry)?.groupValues?.get(1)?.let(::unescape)?.trim().orEmpty()
}

fun parseAtom(xml: String): List<Commit> = ENTRY.findAll(xml).mapNotNull { match ->
    val entry = match.groupValues[1]
    val sha = SHA.find(entry)?.groupValues?.get(1) ?: return@mapNotNull null
    val date = UPDATED.find(entry)?.groupValues?.get(1)?.let { runCatching { Instant.parse(it) }.getOrNull() }
        ?: return@mapNotNull null
    Commit(
        sha = sha,
        info = Commit.Info(messageOf(entry), Commit.Committer(date)),
        url = LINK.find(entry)?.groupValues?.get(1) ?: "https://github.com",
        author = AUTHOR.find(entry)?.groupValues?.get(1)?.trim()?.let { name ->
            User(name, AVATAR.find(entry)?.groupValues?.get(1)?.let(::unescape) ?: GHOST_AVATAR)
        },
    )
}.toList()

class CommitCache(private val file: File, private val json: Json) {

    fun load(): List<Commit> =
        runCatching { json.decodeFromString(ListSerializer(Commit.serializer()), file.readText()) }.getOrDefault(
            emptyList(),
        )

    fun save(commits: List<Commit>) {
        runCatching {
            val temp = file.resolveSibling("${file.name}.tmp")
            temp.writeText(json.encodeToString(ListSerializer(Commit.serializer()), commits))
            temp.renameTo(file) || run {
                temp.copyTo(file, overwrite = true)
                temp.delete()
            }
        }
    }
}
