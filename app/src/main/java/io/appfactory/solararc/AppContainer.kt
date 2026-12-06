package io.appfactory.solararc

import android.content.Context
import io.appfactory.solararc.data.catalog.WorldCityCatalog
import io.appfactory.solararc.data.local.db.SolarArcDatabase
import io.appfactory.solararc.data.local.prefs.UserPreferencesDataStore
import io.appfactory.solararc.data.repository.BackupRepository
import io.appfactory.solararc.data.repository.EphemerisRepository
import io.appfactory.solararc.data.repository.LocationRepository
import io.appfactory.solararc.data.repository.NotificationRuleRepository
import io.appfactory.solararc.data.repository.ShootPlanRepository
import io.appfactory.solararc.platform.AccountAuthRepository
import io.appfactory.solararc.platform.AndroidCompassSensorDataSource
import io.appfactory.solararc.platform.CompassSensorDataSource
import io.appfactory.solararc.platform.EntitlementRepository
import io.appfactory.solararc.platform.InAppReviewHelper
import io.appfactory.solararc.platform.LocalPreviewEntitlementRepository
import io.appfactory.solararc.platform.PlatformAccountAuthRepository
import io.appfactory.solararc.platform.PlatformInAppReviewHelper

class AppContainer(context: Context, private val authRepositoryOverride: AccountAuthRepository? = null) {
    private val appContext = context.applicationContext

    val database: SolarArcDatabase by lazy { SolarArcDatabase.create(appContext) }
    val userPreferences: UserPreferencesDataStore by lazy { UserPreferencesDataStore(appContext) }
    val entitlementRepository: EntitlementRepository by lazy { LocalPreviewEntitlementRepository(appContext) }
    val inAppReviewHelper: InAppReviewHelper by lazy { PlatformInAppReviewHelper() }
    val accountAuthRepository: AccountAuthRepository by lazy {
        authRepositoryOverride ?: PlatformAccountAuthRepository(appContext)
    }
    val worldCityCatalog: WorldCityCatalog by lazy { WorldCityCatalog(appContext) }
    val locationRepository: LocationRepository by lazy { LocationRepository(database.savedLocationDao()) }
    val ephemerisRepository: EphemerisRepository by lazy { EphemerisRepository() }
    val shootPlanRepository: ShootPlanRepository by lazy {
        ShootPlanRepository(
            dao = database.shootPlanDao(),
            entitlements = entitlementRepository,
            ephemerisRepository = ephemerisRepository,
            appContext = appContext,
        )
    }
    val notificationRuleRepository: NotificationRuleRepository by lazy {
        NotificationRuleRepository(
            dao = database.notificationRuleDao(),
            entitlements = entitlementRepository,
        )
    }
    val backupRepository: BackupRepository by lazy {
        BackupRepository(
            database = database,
            locationDao = database.savedLocationDao(),
            shootPlanDao = database.shootPlanDao(),
            notificationRuleDao = database.notificationRuleDao(),
        )
    }
    val compassSensorDataSource: CompassSensorDataSource by lazy {
        AndroidCompassSensorDataSource(appContext)
    }
}
