package app.huecord.manager.ui.screen.about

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
    TeamMember("Pylix", "Past developer of Bunny", "pylixonly"),
    TeamMember("Fiery", "Past developer of the iOS tweak", "FieryFlames"),
    TeamMember("Maisy", "Past developer of Vendetta", "maisymoe"),
    TeamMember("Wing", "Past developer of Manager", "wingio"),
    TeamMember("Kasi", "Past developer of the Xposed Module", "redstonekasi"),
    TeamMember("rushii", "Developer of the installer, zip library, and a portions of patching", "rushiiMachine"),
    TeamMember("Xinto", "Developer of the preference manager", "X1nto"),
)

fun hasLink(link: String) = link.isNotBlank()
