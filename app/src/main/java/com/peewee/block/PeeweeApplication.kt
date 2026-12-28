package com.peewee.block

import android.app.Application
import com.peewee.block.core.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PeeweeApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.domainRepository.ensureSeeded()
            val settings = container.preferences.settingsFlow.first()
            container.updateManager.schedulePeriodicSync(settings.autoUpdateEnabled)
        }
    }
}
