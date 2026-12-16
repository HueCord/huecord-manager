package app.huecord.manager.di

import app.huecord.manager.ui.viewmodel.home.HomeViewModel
import app.huecord.manager.ui.viewmodel.installer.InstallerViewModel
import app.huecord.manager.ui.viewmodel.installer.LogViewerViewModel
import app.huecord.manager.ui.viewmodel.libraries.LibrariesViewModel
import app.huecord.manager.ui.viewmodel.settings.AdvancedSettingsViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val viewModelModule = module {
    factoryOf(::InstallerViewModel)
    factoryOf(::AdvancedSettingsViewModel)
    factoryOf(::HomeViewModel)
    factoryOf(::LogViewerViewModel)
    factoryOf(::LibrariesViewModel)
}
