package io.appfactory.solararc

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.appfactory.solararc.data.local.db.SolarArcDatabase
import io.appfactory.solararc.data.model.NotificationRule
import io.appfactory.solararc.data.model.SavedLocation
import io.appfactory.solararc.data.model.ShootPlan
import io.appfactory.solararc.data.model.SolarArcBackup
import io.appfactory.solararc.data.repository.BackupRepository
import io.appfactory.solararc.domain.math.ArCameraConfig
import io.appfactory.solararc.domain.math.ArCameraPose
import io.appfactory.solararc.domain.math.ArSkyProjectionEngine
import io.appfactory.solararc.domain.math.CelestialBodyFilter
import io.appfactory.solararc.domain.math.CompassMath
import io.appfactory.solararc.domain.math.GeomagneticDeclinationEngine
import io.appfactory.solararc.domain.math.LunarEphemerisEngine
import io.appfactory.solararc.domain.math.ShadowAndPanelCalculator
import io.appfactory.solararc.domain.math.SolarEphemerisEngine
import io.appfactory.solararc.domain.model.GeoCoordinate
import io.appfactory.solararc.domain.model.SolarEventType
import io.appfactory.solararc.ui.components.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class AdversarialEdgeCasesTest {
    @Test
    fun extremePolarAndDateLineCoordinates_neverProduceNanOrCrash() {
        val extremePoints =
            listOf(
                GeoCoordinate(89.5, 0.0) to ZoneId.of("UTC"),
                GeoCoordinate(-89.5, 180.0) to ZoneId.of("Antarctica/McMurdo"),
                GeoCoordinate(0.0, -180.0) to ZoneId.of("Pacific/Apia"),
                GeoCoordinate(0.0, 180.0) to ZoneId.of("Pacific/Fiji"),
            )
        val dates = listOf(LocalDate.of(2024, 2, 29), LocalDate.of(1900, 1, 1), LocalDate.of(2100, 12, 31))

        for ((coord, zone) in extremePoints) {
            for (date in dates) {
                val solar = SolarEphemerisEngine.calculateDay(date, coord, zone)
                val lunar = LunarEphemerisEngine.calculateDay(date, coord, zone)
                assertTrue(solar.solarNoonElevationDeg.isFinite())
                assertTrue(lunar.currentPosition.elevationDeg.isFinite())
                assertTrue(lunar.currentPosition.illuminationFraction in 0.0..1.0)
                val decl = GeomagneticDeclinationEngine.declinationDegrees(coord.latitudeDeg, coord.longitudeDeg)
                assertTrue(decl.isFinite())
            }
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun geoCoordinate_rejectsOutOfRangeLatitude() {
        GeoCoordinate(95.0, 0.0)
    }

    @Test
    fun grazingHorizonAndZeroHeightShadows_areFiniteAndSafe() {
        val grazing = ShadowAndPanelCalculator.calculateShadow(2.0, 0.05, 90.0)
        assertTrue(grazing.isSunAboveHorizon)
        assertTrue(grazing.isGrazingHorizon)
        assertNotNull(grazing.shadowLengthMeters)
        assertTrue(grazing.shadowLengthMeters!!.isFinite())

        val zeroHeight = ShadowAndPanelCalculator.calculateShadow(0.0, 45.0, 180.0)
        assertTrue(zeroHeight.shadowLengthMeters!!.isFinite())
        assertEquals(0.0, zeroHeight.shadowLengthMeters!!, 0.001)
    }

    @Test
    fun zeroVectorSensorsAndExtremeRoll_handleGracefully() {
        val zeroVec = floatArrayOf(0f, 0f, 0f)
        val zeroOrient = CompassMath.computeTiltCompensatedOrientation(zeroVec, zeroVec)
        assertEquals(0.0, zeroOrient.magneticAzimuthDeg, 0.01)

        val projected =
            ArSkyProjectionEngine.projectTarget(
                targetAzimuthDeg = 180.0,
                targetElevationDeg = 45.0,
                pose = ArCameraPose(headingDeg = 180.0, pitchDeg = 45.0, rollDeg = 90.0),
                config = ArCameraConfig(hfovDeg = 60.0, vfovDeg = 45.0),
            )
        assertTrue(projected.isInFront)
        assertEquals(0.5, projected.xNorm, 0.02)
        assertEquals(0.5, projected.yNorm, 0.02)
    }

    @Test
    fun corruptedBackupJson_returnsFailureWithoutCrashing() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db =
            Room.inMemoryDatabaseBuilder(context, SolarArcDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        try {
            val repo =
                BackupRepository(
                    database = db,
                    locationDao = db.savedLocationDao(),
                    shootPlanDao = db.shootPlanDao(),
                    notificationRuleDao = db.notificationRuleDao(),
                    ioDispatcher = Dispatchers.Unconfined,
                )
            val res = repo.importBackupJson("{corrupted json")
            assertTrue(res.isFailure)
        } finally {
            db.close()
        }
    }

    @Test
    fun backupImport_rejectsInvalidSchemaAndRollsBackTransaction() = runTest {
        val db = newInMemoryDb()
        try {
            val repo = newBackupRepo(db)
            val validLoc = sampleLocation("loc-1", "San Francisco", isActive = true)
            val badSchemaJson =
                Json.encodeToString(
                    SolarArcBackup(
                        schemaVersion = 99,
                        exportedAtEpochMs = 1L,
                        locations = listOf(validLoc),
                        shootPlans = emptyList(),
                        notificationRules = emptyList(),
                    ),
                )
            assertTrue(repo.importBackupJson(badSchemaJson).isFailure)
            assertTrue(db.savedLocationDao().getAllOnce().isEmpty())

            val badPlan = sampleShootPlan("plan-bad", latitudeDeg = 120.0)
            val partialBadJson =
                Json.encodeToString(
                    SolarArcBackup(
                        schemaVersion = 1,
                        exportedAtEpochMs = 1L,
                        locations = listOf(validLoc),
                        shootPlans = listOf(badPlan),
                        notificationRules = emptyList(),
                    ),
                )
            assertTrue(repo.importBackupJson(partialBadJson).isFailure)
            assertTrue(db.savedLocationDao().getAllOnce().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun backupImport_enforcesSingleActiveLocationAndClampsFields() = runTest {
        val db = newInMemoryDb()
        try {
            val repo = newBackupRepo(db)
            val firstActive = sampleLocation("loc-1", "San Francisco", isActive = true)
            val secondActive = sampleLocation("loc-2", "Tokyo", isActive = true)
            val unclampedPlan = sampleShootPlan("plan-ok", latitudeDeg = 35.6762, daysToSearch = 9999)
            val unclampedRule =
                NotificationRule(
                    id = "rule-ok",
                    locationId = "loc-1",
                    locationName = "SF",
                    latitudeDeg = 37.7749,
                    longitudeDeg = -122.4194,
                    timezoneId = "America/Los_Angeles",
                    eventType = SolarEventType.SUNRISE,
                    leadMinutes = 900,
                    enabled = true,
                    createdAtEpochMs = 1L,
                )
            val jsonPayload =
                Json.encodeToString(
                    SolarArcBackup(
                        schemaVersion = 1,
                        exportedAtEpochMs = 1L,
                        locations = listOf(firstActive, secondActive),
                        shootPlans = listOf(unclampedPlan),
                        notificationRules = listOf(unclampedRule),
                    ),
                )
            val count = repo.importBackupJson(jsonPayload).getOrThrow()
            assertEquals(4, count)
            assertEquals(1, db.savedLocationDao().getAllOnce().count { it.isActive })
            assertEquals(366, db.shootPlanDao().getAllOnce().first().daysToSearch)
            assertEquals(180, db.notificationRuleDao().getAllOnce().first().leadMinutes)
        } finally {
            db.close()
        }
    }

    private fun newInMemoryDb(): SolarArcDatabase {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return Room.inMemoryDatabaseBuilder(context, SolarArcDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    private fun newBackupRepo(db: SolarArcDatabase): BackupRepository = BackupRepository(
        database = db,
        locationDao = db.savedLocationDao(),
        shootPlanDao = db.shootPlanDao(),
        notificationRuleDao = db.notificationRuleDao(),
        ioDispatcher = Dispatchers.Unconfined,
    )

    private fun sampleLocation(id: String, name: String, isActive: Boolean) = SavedLocation(
        id = id,
        name = name,
        subtitle = "USA",
        latitudeDeg = 37.7749,
        longitudeDeg = -122.4194,
        elevationMeters = 10.0,
        timezoneId = "America/Los_Angeles",
        isActive = isActive,
        isDefaultSeed = false,
    )

    private fun sampleShootPlan(id: String, latitudeDeg: Double, daysToSearch: Int = 30) = ShootPlan(
        id = id,
        title = "Alignment",
        locationId = "loc-1",
        locationName = "SF",
        latitudeDeg = latitudeDeg,
        longitudeDeg = -122.0,
        timezoneId = "UTC",
        targetAzimuthDeg = 270.0,
        toleranceDeg = 2.0,
        minElevationDeg = 0.0,
        maxElevationDeg = 8.0,
        bodyFilter = CelestialBodyFilter.SUN,
        startDateIso = "2026-06-01",
        daysToSearch = daysToSearch,
        minMoonIlluminationPercent = 0,
        nextMatchSummary = "",
        createdAtEpochMs = 1L,
    )

    @Test
    fun formatters_handleMidnightNoonMetricImperialAndNulls() {
        assertEquals("12:00 AM", Formatters.formatMinuteOfDay(0, use24Hour = false))
        assertEquals("00:00", Formatters.formatMinuteOfDay(0, use24Hour = true))
        assertEquals("12:00 PM", Formatters.formatMinuteOfDay(720, use24Hour = false))
        assertEquals("12:00", Formatters.formatMinuteOfDay(720, use24Hour = true))
        assertEquals("--:--", Formatters.formatTime(null, use24Hour = true))
        assertEquals("—", Formatters.formatLength(null, useMetric = true))
        assertEquals("10.00 m", Formatters.formatLength(10.0, useMetric = true))
        assertTrue(Formatters.formatLength(10.0, useMetric = false).endsWith(" ft"))
        assertFalse(Formatters.formatCountdown(3700L).isBlank())
    }

    @Test
    fun backupCodec_escapesCsvFormulasAndEnforcesJsonBounds() = runTest {
        val db = newInMemoryDb()
        try {
            val repo = newBackupRepo(db)
            assertEquals("'=CMD()", repo.sanitizeCsvCell("=CMD()"))
            assertEquals("'+1+1", repo.sanitizeCsvCell("+1+1"))
            assertEquals("'-2+3", repo.sanitizeCsvCell("-2+3"))
            assertEquals("'@SUM(A1)", repo.sanitizeCsvCell("@SUM(A1)"))
            assertEquals("\"a,b\"", repo.sanitizeCsvCell("a,b"))

            val oversized = "x".repeat(2 * 1024 * 1024 + 10)
            assertTrue(repo.importBackupJson(oversized).isFailure)

            val blankNameLoc = sampleLocation("loc-blank", "   ", isActive = true)
            val blankJson =
                Json.encodeToString(
                    SolarArcBackup(
                        schemaVersion = 1,
                        exportedAtEpochMs = 1L,
                        locations = listOf(blankNameLoc),
                        shootPlans = emptyList(),
                        notificationRules = emptyList(),
                    ),
                )
            assertTrue(repo.importBackupJson(blankJson).isFailure)
        } finally {
            db.close()
        }
    }
}
