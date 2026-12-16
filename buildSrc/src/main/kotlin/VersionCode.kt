fun versionCodeOf(versionName: String): Int {
    val parts = versionName.removePrefix("v").substringBefore('-').split('.').map(String::toInt)
    require(
        parts.size == 3 && parts.all {
            it in 0..99
        },
    ) { "Version must be MAJOR.MINOR.PATCH with parts 0-99: $versionName" }
    val (major, minor, patch) = parts
    return major * 10_000 + minor * 100 + patch
}
