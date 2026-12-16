rootProject.name = "huecord-manager"

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

include(":app")

(System.getenv("RESEAM_WORKSPACE") ?: providers.gradleProperty("reseam.workspace").orNull)
    ?.takeIf { it.isNotBlank() }
    ?.let { includeBuild(it) }
