package app.huecord.manager.ui.screen.about

import app.huecord.manager.R
import app.huecord.manager.utils.TeamMember

data class Project(val name: String, val license: String, val url: String)

val BASED_ON = listOf(
    Project("Valenced Manager", "OSL-3.0", "https://github.com/Valenced/valenced-manager"),
    Project("Valenced", "GPL-3.0", "https://github.com/Valenced/valenced"),
    Project("Revenge", "BSD-3-Clause", "https://github.com/revenge-mod/revenge-bundle"),
    Project("Kettu", "BSD-3-Clause", "https://github.com/C0C0B01/Kettu"),
    Project("Vendetta", "BSD-3-Clause", "https://github.com/vendetta-mod/Vendetta"),
)

val SPECIAL_THANKS = listOf(
    TeamMember("Pylix", R.string.role_project, "pylixonly", "Bunny"),
    TeamMember("Fiery", R.string.role_ios, "FieryFlames"),
    TeamMember("Maisy", R.string.role_project, "maisymoe", "Vendetta"),
    TeamMember("Wing", R.string.role_project, "wingio", "Manager"),
    TeamMember("Kasi", R.string.role_xposed, "redstonekasi"),
    TeamMember("rushii", R.string.role_installer, "rushiiMachine"),
    TeamMember("Xinto", R.string.role_preferences, "X1nto"),
)

fun hasLink(link: String) = link.isNotBlank()
