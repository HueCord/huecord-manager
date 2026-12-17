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
    TeamMember("Pylix", "Desenvolveu o Bunny", "pylixonly"),
    TeamMember("Fiery", "Desenvolveu o tweak para iOS", "FieryFlames"),
    TeamMember("Maisy", "Desenvolveu o Vendetta", "maisymoe"),
    TeamMember("Wing", "Desenvolveu o Manager", "wingio"),
    TeamMember("Kasi", "Desenvolveu o módulo Xposed", "redstonekasi"),
    TeamMember("rushii", "Desenvolveu o instalador, a biblioteca zip e partes do sistema de patches", "rushiiMachine"),
    TeamMember("Xinto", "Desenvolveu o gerenciador de preferências", "X1nto"),
)

fun hasLink(link: String) = link.isNotBlank()
