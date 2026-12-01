package io.appfactory.solararc

import android.app.Application
import io.appfactory.solararc.platform.alerts.SolarAlertScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SolarArcApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        SolarAlertScheduler.ensureNotificationChannel(this)
        appScope.launch {
            container.locationRepository.ensureSeeded()
        }
    }
}
