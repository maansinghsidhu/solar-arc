package io.appfactory.solararc.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.appfactory.solararc.data.local.db.SolarArcDatabase
import io.appfactory.solararc.data.local.prefs.UserPreferencesDataStore
import io.appfactory.solararc.data.model.ThemeMode
import io.appfactory.solararc.data.model.WorldCity
import io.appfactory.solararc.data.repository.BackupRepository
import io.appfactory.solararc.data.repository.EphemerisRepository
import io.appfactory.solararc.data.repository.LocationRepository
import io.appfactory.solararc.data.repository.NotificationRuleRepository
import io.appfactory.solararc.data.repository.ProEntitlementRequiredException
import io.appfactory.solararc.data.repository.ShootPlanInput
import io.appfactory.solararc.data.repository.ShootPlanRepository
import io.appfactory.solararc.domain.math.CelestialBodyFilter
import io.appfactory.solararc.domain.model.GeoCoordinate
import io.appfactory.solararc.domain.model.SolarEventType
import io.appfactory.solararc.platform.AppTier
import io.appfactory.solararc.platform.EntitlementSource
import io.appfactory.solararc.platform.LocalPreviewEntitlementRepository
import io.appfactory.solararc.platform.ProFeature
import io.appfactory.solararc.platform.ProFeatureGate
import io.appfactory.solararc.platform.SimulatedCompassDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.file.Files
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class DataLayerAndEntitlementsTest {
    private lateinit var db: SolarArcDatabase
    private lateinit var tempDir: File
    private lateinit var dsScope: CoroutineScope

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db =
            Room.inMemoryDatabaseBuilder(context, SolarArcDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        tempDir = Files.createTempDirectory("solararc_test").toFile()
        dsScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        db.close()
        dsScope.cancel()
        tempDir.deleteRecursively()
    }

    @Test
    fun entitlementRepository_persistsPreviewToggleAndGatesProFeatures() = runTest {
        val dsFile = File(tempDir, "entitlements.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(scope = dsScope) { dsFile }
        val repo = LocalPreviewEntitlementRepository(dataStore = dataStore, scope = dsScope)

        assertEquals(AppTier.FREE, repo.tier.value)
        assertEquals(EntitlementSource.DEFAULT_FREE, repo.source.value)
        assertFalse(repo.isBillingLive)
        assertFalse(ProFeatureGate.isUnlocked(repo.tier.value, ProFeature.SHADOW_OPTIMIZER))

        repo.setPreviewTier(AppTier.PRO)
        assertEquals(AppTier.PRO, repo.tier.value)
        assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, repo.source.value)
        assertTrue(ProFeatureGate.isUnlocked(repo.tier.value, ProFeature.AR_SKY_OVERLAY))
        assertTrue(ProFeatureGate.isUnlocked(repo.tier.value, ProFeature.SHADOW_OPTIMIZER))

        val reloaded = LocalPreviewEntitlementRepository(dataStore = dataStore, scope = dsScope)
        reloaded.refreshEntitlements()
        assertEquals(AppTier.PRO, reloaded.tier.value)

        reloaded.setPreviewTier(AppTier.FREE)
        assertEquals(AppTier.FREE, reloaded.tier.value)
        assertFalse(ProFeatureGate.isUnlocked(reloaded.tier.value, ProFeature.ALIGNMENT_PLANNER))
    }

    @Test
    fun userPreferencesDataStore_updatesAndPersistsSettings() = runTest {
        val prefsFile = File(tempDir, "user_prefs.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(scope = dsScope) { prefsFile }
        val store = UserPreferencesDataStore(dataStore)

        val initial = store.preferences.first()
        assertTrue(initial.useMetricUnits)
        assertFalse(initial.dynamicColorEnabled)
        assertEquals(ThemeMode.SYSTEM, initial.themeMode)

        store.setMetricUnits(false)
        store.setDynamicColor(true)
        store.setThemeMode(ThemeMode.DARK)
        store.setDefaultObjectHeightMeters(12.5)

        val updated = store.preferences.first()
        assertFalse(updated.useMetricUnits)
        assertTrue(updated.dynamicColorEnabled)
        assertEquals(ThemeMode.DARK, updated.themeMode)
        assertEquals(12.5, updated.defaultObjectHeightMeters, 0.01)
    }

    @Test
    fun locationRepository_seedsPinsUpdatesActiveAndDeletesSafely() = runTest {
        val locationRepo = LocationRepository(db.savedLocationDao(), Dispatchers.Unconfined)
        locationRepo.ensureSeeded()

        val seeded = locationRepo.locations.first()
        assertTrue(seeded.size >= 5)
        val firstActive = locationRepo.activeLocation.first()
        assertNotNull(firstActive)

        val kyoto =
            WorldCity(
                id = "jp-kyoto",
                name = "Kyoto",
                countryCode = "JP",
                countryName = "Japan",
                region = "Asia",
                latitude = 35.0116,
                longitude = 135.7681,
                timezoneId = "Asia/Tokyo",
                elevationMeters = 50,
            )
        val pinned = locationRepo.pinWorldCity(kyoto, makeActive = true)
        assertEquals("Kyoto", pinned.name)
        assertEquals(pinned.id, locationRepo.activeLocation.first()?.id)

        val custom =
            locationRepo.addCustomLocation(
                name = "Golden Gate Overlook",
                coordinate = GeoCoordinate(37.8270, -122.4994, 90.0),
                timezoneId = "America/Los_Angeles",
                makeActive = true,
            )
        assertEquals("Golden Gate Overlook", locationRepo.activeLocation.first()?.name)

        locationRepo.deleteLocation(custom.id)
        val fallbackActive = locationRepo.activeLocation.first()
        assertNotNull("Deleting active location should fall back to another saved pin", fallbackActive)
    }

    @Test
    fun proRepositories_requireProTierAndPersistWithIcsAndAlerts() = runTest {
        val dsFile = File(tempDir, "pro_gate.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(scope = dsScope) { dsFile }
        val entitlements = LocalPreviewEntitlementRepository(dataStore = dataStore, scope = dsScope)
        val ephemerisRepo = EphemerisRepository(Dispatchers.Unconfined)
        val shootRepo = ShootPlanRepository(db.shootPlanDao(), entitlements, ephemerisRepo, Dispatchers.Unconfined)
        val alertRepo = NotificationRuleRepository(db.notificationRuleDao(), entitlements, Dispatchers.Unconfined)
        val locationRepo = LocationRepository(db.savedLocationDao(), Dispatchers.Unconfined)
        locationRepo.ensureSeeded()
        val activeLoc = locationRepo.activeLocation.first()!!

        val blockedPlan =
            shootRepo.createShootPlan(
                ShootPlanInput(
                    title = "Bridge Sunset",
                    location = activeLoc,
                    targetAzimuthDeg = 270.0,
                    toleranceDeg = 2.0,
                    minElevationDeg = 0.0,
                    maxElevationDeg = 8.0,
                    bodyFilter = CelestialBodyFilter.SUN,
                    startDate = LocalDate.of(2025, 6, 1),
                    daysToSearch = 30,
                ),
            )
        assertTrue(blockedPlan.exceptionOrNull() is ProEntitlementRequiredException)

        val blockedAlert =
            alertRepo.createRule(
                location = activeLoc,
                eventType = SolarEventType.GOLDEN_HOUR_EVENING_START,
                leadMinutes = 20,
            )
        assertTrue(blockedAlert.exceptionOrNull() is ProEntitlementRequiredException)

        entitlements.setPreviewTier(AppTier.PRO)
        val savedPlan =
            shootRepo.createShootPlan(
                ShootPlanInput(
                    title = "Equinox Alignment",
                    location = activeLoc,
                    targetAzimuthDeg = 270.0,
                    toleranceDeg = 2.5,
                    minElevationDeg = 0.0,
                    maxElevationDeg = 8.0,
                    bodyFilter = CelestialBodyFilter.SUN,
                    startDate = LocalDate.of(2025, 3, 15),
                    daysToSearch = 15,
                ),
            ).getOrThrow()

        assertTrue(shootRepo.plans.first().any { it.id == savedPlan.id })
        val ics = shootRepo.exportPlanToIcs(savedPlan)
        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("BEGIN:VEVENT"))

        val savedRule =
            alertRepo.createRule(
                location = activeLoc,
                eventType = SolarEventType.GOLDEN_HOUR_EVENING_START,
                leadMinutes = 20,
            ).getOrThrow()
        assertTrue(alertRepo.rules.first().any { it.id == savedRule.id })
    }

    @Test
    fun backupRepository_roundTripsLocationsAndPlans() = runTest {
        val dsFile = File(tempDir, "backup_gate.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(scope = dsScope) { dsFile }
        val entitlements = LocalPreviewEntitlementRepository(dataStore = dataStore, scope = dsScope)
        entitlements.setPreviewTier(AppTier.PRO)

        val locationRepo = LocationRepository(db.savedLocationDao(), Dispatchers.Unconfined)
        locationRepo.ensureSeeded()
        val loc =
            locationRepo.addCustomLocation(
                name = "Test Peak",
                coordinate = GeoCoordinate(45.0, -121.7, 1800.0),
                timezoneId = "America/Los_Angeles",
                makeActive = true,
            )

        val backupRepo =
            BackupRepository(
                database = db,
                locationDao = db.savedLocationDao(),
                shootPlanDao = db.shootPlanDao(),
                notificationRuleDao = db.notificationRuleDao(),
                ioDispatcher = Dispatchers.Unconfined,
            )
        val json = backupRepo.exportBackupJson()
        assertTrue(json.contains("Test Peak"))

        db.savedLocationDao().deleteById(loc.id)
        val restored = backupRepo.importBackupJson(json).getOrThrow()
        assertTrue(restored >= 1)
        assertTrue(db.savedLocationDao().getAllOnce().any { it.name == "Test Peak" })
    }

    @Test
    fun simulatedCompassDataSource_appliesDeclinationCorrectly() = runTest {
        val compass = SimulatedCompassDataSource()
        compass.setSimulatedPose(magneticHeadingDeg = 100.0, pitchDeg = 15.0, rollDeg = 0.0)
        compass.updateCoordinates(latitudeDeg = 40.7128, longitudeDeg = -74.0060)
        val reading = compass.readings.first()
        assertTrue(reading.isSimulated)
        assertEquals(100.0, reading.magneticAzimuthDeg, 0.1)
        assertTrue(reading.declinationDeg < 0.0)
        assertTrue(reading.trueAzimuthDeg < 100.0)
    }
}
