package app.huecord.manager.installer

import kotlinx.coroutines.sync.Mutex

object InstallLock {
    val mutex = Mutex()
}
