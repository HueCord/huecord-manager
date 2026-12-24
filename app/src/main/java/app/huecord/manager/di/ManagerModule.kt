package app.huecord.manager.di

import app.huecord.manager.domain.manager.BundleManager
import app.huecord.manager.domain.manager.DownloadManager
import app.huecord.manager.domain.manager.InstallManager
import app.huecord.manager.domain.manager.LanguageManager
import app.huecord.manager.domain.manager.PathManager
import app.huecord.manager.domain.manager.PreferenceManager
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val managerModule = module {
    singleOf(::PathManager)
    single { DownloadManager(get()) }
    singleOf(::PreferenceManager)
    singleOf(::LanguageManager)
    singleOf(::InstallManager)
    singleOf(::BundleManager)
}
