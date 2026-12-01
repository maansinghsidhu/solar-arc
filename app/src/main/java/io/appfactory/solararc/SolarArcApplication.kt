package io.appfactory.solararc

import android.app.Application
import io.appfactory.solararc.platform.alerts.SolarAlertScheduler

class SolarArcApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        SolarAlertScheduler.ensureNotificationChannel(this)
    }
}
