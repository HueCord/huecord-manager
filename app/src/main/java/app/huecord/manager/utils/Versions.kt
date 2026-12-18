package app.huecord.manager.utils

private fun partsOf(version: String): List<Int>? {
    val core = version.removePrefix("v").substringBefore('-')
    return core.split('.').map { it.toIntOrNull() ?: return null }
}

fun isNewer(tag: String, current: String): Boolean {
    val latest = partsOf(tag) ?: return false
    val installed = partsOf(current) ?: return false
    for (i in 0 until maxOf(latest.size, installed.size)) {
        val a = latest.getOrElse(i) { 0 }
        val b = installed.getOrElse(i) { 0 }
        if (a != b) return a > b
    }
    return false
}

const val REQUIRED_FREE_BYTES = 700L * 1024 * 1024

private const val MINIMUM_FREE_BYTES = 250L * 1024 * 1024

fun neededBytes(cached: Long): Long = (REQUIRED_FREE_BYTES - cached).coerceAtLeast(MINIMUM_FREE_BYTES)

fun hasRoomFor(usable: Long, needed: Long = REQUIRED_FREE_BYTES) = usable >= needed
